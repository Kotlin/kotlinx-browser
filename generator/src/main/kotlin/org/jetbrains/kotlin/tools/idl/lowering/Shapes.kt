/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.*

/** The Kotlin declaration kind an IDL interface-like definition becomes. Target-independent. */
enum class ShapeKind {
    /**
     * `external interface`: mixins, callback interfaces and `[LegacyNoInterfaceObject]` interfaces. They have no JS
     * global, so a class would make `is`/`as` fail on Wasm (an `instanceof` check against the global).
     */
    INTERFACE,

    /** `abstract external class`: an interface without its own constructor ("Illegal constructor" in JS). */
    ABSTRACT_CLASS,

    /** `open external class`: an interface with its own `constructor(...)`. */
    OPEN_CLASS,

    /** `external object`: a namespace. */
    OBJECT,
}

/**
 * `[LegacyFactoryFunction=Image(...)]` on `HTMLImageElement`: a separate constructible class `Image` that extends the
 * host. The host itself keeps its own shape (usually abstract).
 */
class FactoryClass(name: String, val host: IdlInterface, val arguments: List<IdlArgument>) : ShapedDeclaration(name)

/** Where a constant shown on a class comes from: its own body, an ancestor, or an included mixin. */
data class ResolvedConstant(val constant: IdlConstant, val declaredIn: Declaration)

/** A member as seen from a subtype, with the interface or mixin that declares it. */
data class InheritedMember(val member: IdlMember, val declaredIn: Declaration)

data class Shape(
    val declaration: ShapedDeclaration,
    val kind: ShapeKind,
    /**
     * Parent interface first (if any), then included mixins in `includes` order, then the [UnionMarker]s the interface
     * is a member of and does not already get from an ancestor or a mixin.
     */
    val supertypes: List<Declaration>,
    /**
     * Constants a class exposes in its companion: own, then those of every ancestor and of every mixin included by
     * the class or an ancestor (Key Decision 13: copied, because a companion of an external interface is not usable
     * on wasm, and Kotlin companions are not inherited). Empty for [ShapeKind.INTERFACE]: the
     * backend prints an interface's own constants as extensions on its companion, with their IDL values.
     */
    val constants: List<ResolvedConstant>,
    /**
     * `T` when the interface also extends the hand-written `org.w3c.dom.ItemArrayLike<T>` (which gives `asList()`):
     * it has its own `readonly attribute unsigned long length` and `getter T? item(unsigned long index)`, e.g.
     * `NodeList` → `Node`. Not nullable. Port of dukat's `addItemArrayLike`.
     */
    val itemArrayLike: IdlType? = null,
    /**
     * Static attributes and operations of the ancestors a class re-declares in its companion, nearest first:
     * `XMLDocument.parseHTML` from `Document`. In JS a subclass constructor inherits its parent's statics, while Kotlin
     * companions are not inherited, so they are copied like [constants]. A static the class declares itself, or that a
     * nearer ancestor declares, hides it (matched by [memberKey]). Mixins cannot have statics. Empty for
     * [ShapeKind.INTERFACE].
     */
    val inheritedStatics: List<InheritedMember> = emptyList(),
) {
    val name: String get() = declaration.name
}

/**
 * Port of dukat's `markAbstractOrOpen`, plus the mixin decision and constant and static copying, as a pure analysis over the
 * merged IR (run [mergePartials] first). It does not rewrite the IR: shapes are facts the backend reads.
 *
 * Corrected rule (Step 3): a class is `open` only with an **own** `constructor`. Dukat also made it open when any
 * *ancestor* had one, which turned 143 classes such as `XMLHttpRequestUpload` open after `EventTarget` gained
 * `constructor()`. An `[HTMLConstructor] constructor()` does not count: it only works for custom-element subclasses
 * and throws "Illegal constructor" otherwise (`new HTMLImageElement()`). `[LegacyFactoryFunction]`
 * does not make the host open either; it yields a separate [FactoryClass].
 */
class Shapes private constructor(
    /** By the name of the declaration, to resolve references; see [resolve]. */
    internal val byName: Map<String, Shape>,
    val factoryClasses: List<FactoryClass>,
    private val markers: UnionMarkers,
) {
    val all: Collection<Shape> get() = byName.values

    private val byDeclaration: Map<ShapedDeclaration, Shape> = all.associateBy { it.declaration }

    private val byDefinition: Map<IdlPartialable, Shape> =
        all.mapNotNull { s -> (s.declaration as? DefinitionDeclaration)?.let { it.definition to s } }.toMap()

    private val factoriesByHost: Map<IdlInterface, List<FactoryClass>> = factoryClasses.groupBy { it.host }

    /** The shape of an interface, mixin or namespace; a dictionary, say, has none. */
    operator fun get(definition: IdlPartialable): Shape = byDefinition[definition] ?: error("no shape for '${definition.name}'")

    operator fun get(declaration: ShapedDeclaration): Shape = byDeclaration.getValue(declaration)

    /** The factory classes of [host], in `[LegacyFactoryFunction]` order. */
    fun factoriesOf(host: IdlInterface): List<FactoryClass> = factoriesByHost[host].orEmpty()

    /**
     * The declaration an IDL reference [name] (a type, a parent, an included mixin) resolves to: a definition with a
     * shape, a factory class, or a union marker; `null` for anything else (a dictionary, an enum).
     */
    fun resolve(name: String): Declaration? = byName[name]?.declaration ?: markers.byName[name]

    companion object {
        /**
         * [implements]: the mixins an interface implements although the IDL does not include them, see
         * [GenericTypes.implements]; they follow the included ones.
         */
        fun of(ir: IdlIR, markers: UnionMarkers, implements: (IdlInterface) -> List<IdlInterface> = { emptyList() }): Shapes {
            val interfaces = mutableMapOf<String, IdlInterface>()
            val namespaces = mutableListOf<IdlNamespace>()
            val problems = mutableListOf<String>()
            for (d in ir.definitions) {
                when (d) {
                    is IdlInterface -> {
                        if (d.partial) problems += "partial interface ${d.name} not merged; run mergePartials first"
                        interfaces[d.name] = d
                    }

                    is IdlNamespace -> namespaces += d
                    else -> {}
                }
            }
            val declarations: Map<IdlPartialable, DefinitionDeclaration> =
                (interfaces.values + namespaces).associateWith { DefinitionDeclaration(it) }

            /** The declaration of an interface or mixin an IDL reference (a parent, an included mixin) names. */
            fun declarationOf(name: String) = declarations.getValue(interfaces.getValue(name))

            val includes = ir.definitions
                .filterIsInstance<IdlIncludes>()
                .groupBy(
                    { it.target },
                    { it.mixin }
                )

            includes
                .forEach { [target, mixins] ->
                    if (interfaces[target]?.kind != IdlInterfaceKind.INTERFACE) {
                        problems += "'$target includes …': $target is not an interface"
                    }

                    mixins.forEach {
                        if (interfaces[it]?.kind != IdlInterfaceKind.MIXIN) {
                            problems += "'$target includes $it': $it is not a mixin"
                        }
                    }
                }

            fun kindOf(i: IdlInterface) = when {
                i.kind != IdlInterfaceKind.INTERFACE -> ShapeKind.INTERFACE

                i.extAttrs.has("LegacyNoInterfaceObject") -> ShapeKind.INTERFACE

                i.members
                    .any {
                        it is IdlConstructor && !it.extAttrs.has("HTMLConstructor")
                    } -> ShapeKind.OPEN_CLASS

                else -> ShapeKind.ABSTRACT_CLASS
            }

            val unsignedLong = IdlNamedType("unsigned long")
            fun itemArrayLikeOf(i: IdlInterface): IdlType? {
                val length = i.members
                    .any {
                        it is IdlAttribute &&
                                it.name == "length" &&
                                it.type == unsignedLong
                    }

                val item = i.members
                    .filterIsInstance<IdlOperation>()
                    .find {
                        it.special == IdlOperationSpecial.GETTER &&
                                it.name == "item" &&
                                it.arguments.singleOrNull()?.type == unsignedLong
                    }

                return if (length) {
                    item?.returnType?.withNullable(false)
                } else {
                    null
                }
            }

            /** Self and ancestors, nearest first; each followed by its mixins. */
            fun constantSources(i: IdlInterface): List<IdlInterface> {
                val chain = generateSequence(i) { c ->
                    c.inheritance?.let { interfaces[it] }
                }.toList()
                return chain.flatMap { c ->
                    listOf(c) + includes[c.name]
                        .orEmpty()
                        .mapNotNull { interfaces[it] }
                }
            }

            fun constantsOf(i: IdlInterface): List<ResolvedConstant> {
                val seen = mutableMapOf<String, ResolvedConstant>()

                constantSources(i)
                    .forEach { source ->
                        source.members
                            .filterIsInstance<IdlConstant>()
                            .forEach { c ->
                                val previous = seen[c.name]

                                when {
                                    previous == null -> seen[c.name] = ResolvedConstant(c, declarations.getValue(source))

                                    previous.constant.value != c.value -> problems +=
                                        "${i.name}: constant ${c.name} is ${previous.constant.value.render()} in ${previous.declaredIn} but " +
                                                "${c.value.render()} in ${source.name}"
                                }
                            }
                    }
                return seen.values.toList()
            }

            /** Statics of the ancestors of [i] (and of [i] itself if [includeSelf]) that [i] does not declare. */
            fun inheritedStaticsOf(i: IdlInterface, includeSelf: Boolean = false): List<InheritedMember> {
                val ancestors = generateSequence(i) { c ->
                    c.inheritance?.let { interfaces[it] }
                }.drop(if (includeSelf) 0 else 1)

                val own = if (includeSelf) {
                    emptySet()
                } else {
                    i.members
                        .filter { it.isStatic() }
                        .map { memberKey(it) }
                        .toSet()
                }

                return ancestors
                    .flatMap { ancestor ->
                        ancestor.members
                            .filter { it.isStatic() }
                            .map { InheritedMember(it, declarations.getValue(ancestor)) }
                    }
                    .filter { memberKey(it.member) !in own }
                    .distinctBy { memberKey(it.member) }
                    .toList()
            }

            /** Markers [i] does not inherit: those of its ancestors and of their and its own mixins are inherited. */
            fun ownMarkers(i: IdlInterface): List<UnionMarker> {
                val chain = generateSequence(i) { c ->
                    c.inheritance?.let { interfaces[it] }
                }.toList()

                val chainWithIncludes = chain.drop(1) +
                        chain.flatMap { includes[it.name].orEmpty().mapNotNull { m -> interfaces[m] } }

                val inherited = chainWithIncludes
                    .flatMap { markers.allOf(it) }
                    .toSet()

                return markers.of(i) - inherited
            }

            val shapes = mutableMapOf<String, Shape>()
            interfaces
                .values
                .forEach { i ->
                    val kind = kindOf(i)

                    shapes[i.name] = Shape(
                        declaration = declarations.getValue(i),
                        kind = kind,
                        supertypes = buildList {
                            // A parent outside the surface was pruned by the surface step, so each resolves.
                            i.inheritance?.let { add(declarationOf(it)) }
                            includes[i.name]
                                ?.map(::declarationOf)
                                ?.let {
                                    addAll(it)
                                }
                            addAll(implements(i).map { declarations.getValue(it) })
                            addAll(ownMarkers(i))
                        },
                        constants = if (kind == ShapeKind.INTERFACE) {
                            emptyList()
                        } else {
                            constantsOf(i)
                        },
                        itemArrayLike = itemArrayLikeOf(i),
                        inheritedStatics = if (kind == ShapeKind.INTERFACE) {
                            emptyList()
                        } else {
                            inheritedStaticsOf(i)
                        },
                    )
                }

            namespaces.forEach { n ->
                shapes[n.name] = Shape(
                    declarations.getValue(n),
                    ShapeKind.OBJECT,
                    emptyList(),
                    emptyList()
                )
            }

            val factories = interfaces
                .values
                .flatMap { i ->
                    i.extAttrs
                        .filter { it.name == "LegacyFactoryFunction" }
                        .mapNotNull { attr ->
                            val name = (attr.rhs as? IdlExtendedAttributeValue.Identifier)?.value
                            if (name == null) {
                                problems += "${i.name}: malformed ${attr.render()}"
                                null
                            } else {
                                FactoryClass(name, i, attr.arguments)
                            }
                        }
                }

            factories
                .filter { it.name in shapes }
                .forEach { problems += "factory class ${it.name} (of ${it.host.name}) clashes with a definition" }

            factories
                .forEach { factory ->
                    shapes[factory.name] = Shape(
                        factory,
                        ShapeKind.OPEN_CLASS,
                        listOf(declarations.getValue(factory.host)),
                        constantsOf(factory.host),
                        inheritedStatics = inheritedStaticsOf(factory.host, includeSelf = true),
                    )
                }

            if (problems.isNotEmpty()) throw LoweringException(problems)

            return Shapes(shapes, factories, markers)
        }
    }
}

internal fun IdlMember.isStatic() =
    (this as? IdlAttribute)?.special == IdlAttributeSpecial.STATIC ||
            (this as? IdlOperation)?.special == IdlOperationSpecial.STATIC
