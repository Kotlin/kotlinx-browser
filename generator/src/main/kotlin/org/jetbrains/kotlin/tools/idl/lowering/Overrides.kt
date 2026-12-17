/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.*
import org.jetbrains.kotlin.tools.idl.mapping.KotlinType
import org.jetbrains.kotlin.tools.idl.mapping.TypePosition
import org.jetbrains.kotlin.tools.idl.mapping.WasmTypeMapping

/**
 * How the members of one interface relate to the members of its supertypes in Kotlin.
 *
 * @property overriding own members printed with `override` (`DOMPoint.x` over `DOMPointReadOnly.x`, `NodeList.length`
 *   over `ItemArrayLike.length`).
 * @property dropped own members that cannot override an inherited member, each with the inherited member it conflicts
 *   with: a different type for a `var`, a type that is not a subtype for a `val` or a return type, or a `val` over a
 *   `var` (`SVGElement.className` is an `SVGAnimatedString`, `Element.className` a `String`). They are not generated,
 *   as dukat did; the backend re-declares the inherited member as deprecated instead (KT-16008).
 * @property added members an open class must implement because it inherits them abstract: each member of an interface
 *   ancestor (mixin) that no class above it implements (`Document.onclick` from `GlobalEventHandlers`). Re-declared
 *   with `override`, printed as the declaring interface prints it, e.g. with that interface's narrowed event handler
 *   type. Statics are not inherited members in Kotlin; their copies are [Shape.inheritedStatics].
 */
data class InterfaceOverrides(
    val overriding: Set<IdlMember> = emptySet(),
    val dropped: Map<IdlMember, InheritedMember> = emptyMap(),
    val added: List<InheritedMember> = emptyList(),
) {
    fun isOverride(member: IdlMember): Boolean = member in overriding

    fun isDropped(member: IdlMember): Boolean = member in dropped

    companion object {
        val NONE = InterfaceOverrides()
    }
}

/**
 * Port of dukat's `addMissingMembers` and `OverrideHelper`: [InterfaceOverrides] for each interface, against its
 * supertypes ([Shape.supertypes], transitively: parent, mixins, union markers, and `ItemArrayLike`). Members are
 * matched by name, operations also by their Kotlin/Wasm parameter types ([WasmTypeMapping]), because that is what
 * Kotlin overrides by.
 *
 * Inheriting one member from two supertypes that do not inherit it from each other, without redeclaring it, is an
 * error (none on today's surface): Kotlin would require an explicit override with a type both accept.
 *
 * Like [Shapes], an analysis the backend reads; it needs [Shapes] and [UnionMarkers] for supertypes and subtyping.
 */
class Overrides
private constructor(
    /** Only declarations with something to say; see [get]. */
    private val byDeclaration: Map<ShapedDeclaration, InterfaceOverrides>,
) {
    operator fun get(declaration: ShapedDeclaration): InterfaceOverrides =
        byDeclaration[declaration] ?: InterfaceOverrides.NONE

    /** The declarations with something to say, for tests. */
    internal val declarations: Set<ShapedDeclaration> get() = byDeclaration.keys

    companion object {
        fun of(
            shapes: Shapes,
            markers: UnionMarkers
        ): Overrides {
            val analysis = OverrideAnalysis(shapes, markers)

            val byDeclaration = shapes.all
                .filter { it.kind != ShapeKind.OBJECT }
                .associate { it.declaration to analysis.overridesOf(it) }
                .filterValues { it != InterfaceOverrides.NONE }

            if (analysis.problems.isNotEmpty()) {
                throw LoweringException(analysis.problems)
            }

            return Overrides(byDeclaration)
        }
    }
}

/** The facts [Overrides] is computed from, for one lowered IR. */
private class OverrideAnalysis(
    private val shapes: Shapes,
    private val markers: UnionMarkers,
) {
    val problems = mutableListOf<String>()

    private val ancestorsCache = mutableMapOf<Declaration, Set<Declaration>>()
    private val implementedCache = mutableMapOf<Declaration, Set<String>>()

    fun overridesOf(shape: Shape): InterfaceOverrides {
        checkInheritedOnce(shape)
        return ownOverrides(shape).copy(added = membersToAdd(shape))
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The three questions, per interface or class: each has a shape

    /**
     * The own members of [shape] that redeclare an inherited member: those that can override it
     * ([InterfaceOverrides.overriding]), and those that cannot ([InterfaceOverrides.dropped]).
     */
    private fun ownOverrides(shape: Shape): InterfaceOverrides {
        val inheritedByKey = inheritedByKey(shape.declaration)
        val overriding = mutableSetOf<IdlMember>()
        val conflicting = mutableMapOf<IdlMember, InheritedMember>()

        declared(shape.declaration)
            .filter { !it.member.isStatic() }
            .forEach { m ->
                val parents = inheritedByKey[key(m.member)]
                    .orEmpty()
                    .filter { !it.member.isStatic() }

                if (parents.isEmpty()) return@forEach

                when (val conflict = parents.firstOrNull { !canOverride(m.member, it.member) }) {
                    null -> overriding += m.member
                    else -> conflicting[m.member] = conflict
                }
            }

        return InterfaceOverrides(overriding, conflicting)
    }

    /** Reports a member [shape] inherits from supertypes that do not inherit it from one another, unless redeclared. */
    private fun checkInheritedOnce(shape: Shape) {
        val ownKeys = ownKeys(shape.declaration)
        for ([k, from] in inheritedByKey(shape.declaration)) {
            if (k in ownKeys) {
                continue
            }

            val owners = from
                .filter { !it.member.isStatic() }
                .map { it.declaredIn }
                .distinct()

            val nearest = owners
                .filter { o ->
                    owners.none { it != o && o in ancestors(it) }
                }

            if (nearest.size > 1) {
                problems += "${shape.name} inherits '$k' from both ${nearest.joinToString(" and ")}"
            }
        }
    }

    /**
     * What open class [shape] re-declares: the abstract members no class above it implements.
     */
    private fun membersToAdd(shape: Shape): List<InheritedMember> {
        if (shape.kind != ShapeKind.OPEN_CLASS) {
            return emptyList()
        }

        val ownKeys = ownKeys(shape.declaration)
        val alreadyImplemented = parentClass(shape)
            ?.let { implemented(it) }
            .orEmpty()

        return inherited(shape.declaration)
            .filter {
                isAbstractMember(it) &&
                        key(it.member) !in alreadyImplemented &&
                        key(it.member) !in ownKeys
            }
            .distinctBy { key(it.member) }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Members, of any declaration in the supertype graph: one without a shape (a union marker, ItemArrayLike) has
    // none of its own

    /** The members [declaration] declares that are functions or properties in Kotlin. */
    private fun declared(declaration: Declaration): List<InheritedMember> {
        if (declaration !is DefinitionDeclaration) return emptyList()

        if (declaration.definition !is IdlInterface) return emptyList()

        return declaration
            .definition
            .members
            .filter { key(it) != null }
            .map { InheritedMember(it, declaration) }
    }

    /** `ItemArrayLike<T>`'s members if [declaration] extends it, as the IDL members that override them are written. */
    private fun itemArrayLike(declaration: Declaration): List<InheritedMember> {
        if (declaration !is ShapedDeclaration) return emptyList()
        val itemType = shapes[declaration].itemArrayLike ?: return emptyList()

        val index = IdlArgument(
            name = "index",
            type = UNSIGNED_LONG,
            optional = false,
            variadic = false,
            default = null,
            extAttrs = emptyList()
        )

        return listOf(
            InheritedMember(
                IdlAttribute(
                    "length",
                    UNSIGNED_LONG,
                    true,
                    null,
                    emptyList()
                ),
                ItemArrayLike
            ),
            InheritedMember(
                IdlOperation(
                    "item",
                    itemType.withNullable(true),
                    listOf(index),
                    null,
                    emptyList()
                ),
                ItemArrayLike
            ),
        )
    }

    private fun ownKeys(declaration: Declaration): Set<String> =
        declared(declaration)
            .mapNotNull { key(it.member) }
            .toSet()

    /** Every member of every supertype of [declaration], including `ItemArrayLike`'s. */
    private fun inherited(declaration: Declaration): List<InheritedMember> =
        ancestors(declaration).flatMap {
            declared(it) + itemArrayLike(it)
        } + itemArrayLike(declaration)

    private fun inheritedByKey(declaration: Declaration): Map<String, List<InheritedMember>> =
        inherited(declaration).groupBy { key(it.member)!! }

    /** The key Kotlin overrides by; `null` for members that are not functions or properties in Kotlin. */
    private fun key(m: IdlMember): String? = when (m) {
        is IdlAttribute -> "val ${m.name}"

        // A named special operation (`getter Node? item(unsigned long index)`) is a function in Kotlin too.
        is IdlOperation -> m.name
            ?.let { name ->
                "fun $name" + m.arguments
                    .joinToString(", ", "(", ")") { (val type, val variadic) ->
                        kotlin(type, TypePosition.VALUE).toString() + if (variadic) "..." else ""
                    }
            }

        else -> null
    }

    private fun isAbstractMember(m: InheritedMember) = !isClass(m.declaredIn) && !m.member.isStatic()

    /** Keys of the non-static members class [shape] has an implementation of: declared or added by it or a class above. */
    private fun implemented(shape: Shape): Set<String> = implementedCache.getOrPut(shape.declaration) {
        val own = ownKeys(shape.declaration)
        val addedHere = if (shape.kind == ShapeKind.OPEN_CLASS) {
            inherited(shape.declaration)
                .filter(::isAbstractMember)
                .mapNotNull { key(it.member) }
        } else {
            emptyList()
        }
        buildSet {
            addAll(own)
            addAll(addedHere)
            parentClass(shape)?.let {
                addAll(implemented(it))
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Supertypes

    /** Direct supertypes: [Shape.supertypes] plus `ItemArrayLike`, or a marker's supertypes; none for `ItemArrayLike`. */
    private fun supertypes(declaration: Declaration): List<Declaration> = when (declaration) {
        is UnionMarker -> declaration.supertypes
        ItemArrayLike -> emptyList()
        is ShapedDeclaration -> {
            (val supertypes, val itemArrayLike) = shapes[declaration]
            supertypes + listOfNotNull(ItemArrayLike.takeIf { itemArrayLike != null })
        }
    }

    /** All supertypes of [declaration], nearest first. */
    private fun ancestors(declaration: Declaration): Set<Declaration> = ancestorsCache.getOrPut(declaration) {
        val result = mutableSetOf<Declaration>()

        fun visit(n: Declaration): Unit = supertypes(n)
            .forEach {
                if (result.add(it)) {
                    visit(it)
                }
            }

        visit(declaration)

        result
    }

    /** Whether [declaration] is a Kotlin class; a mixin, a marker or `ItemArrayLike` is an interface. */
    private fun isClass(declaration: Declaration) = declaration is ShapedDeclaration && shapes[declaration].isClass

    private fun parentClass(shape: Shape): Shape? =
        (shape.supertypes.firstOrNull() as? ShapedDeclaration)
            ?.let { shapes[it] }
            ?.takeIf { it.isClass }

    private val Shape.isClass get() = kind == ShapeKind.OPEN_CLASS || kind == ShapeKind.ABSTRACT_CLASS

    // ---------------------------------------------------------------------------------------------------------------
    // Kotlin types

    /** Whether [member] can override [parent] in Kotlin. */
    private fun canOverride(member: IdlMember, parent: IdlMember): Boolean =
        when {
            member is IdlAttribute && parent is IdlAttribute -> {
                val type = kotlin(member.type, TypePosition.VALUE)

                val parentType = kotlin(parent.type, TypePosition.VALUE)

                when {
                    parent.readonly -> isSubtype(type, parentType)

                    member.readonly && !parent.readonly -> false

                    else -> isSubtype(type, parentType) && isSubtype(parentType, type)
                }
            }

            member is IdlOperation && parent is IdlOperation -> isSubtype(
                kotlin(member.returnType!!, TypePosition.RETURN),
                kotlin(parent.returnType!!, TypePosition.RETURN),
            )

            else -> false
        }

    /** The Kotlin type of [type], with a union that has a marker as the marker. */
    private fun kotlin(type: IdlType, position: TypePosition): KotlinType =
        WasmTypeMapping.map(type, position) { markers[it]?.name }

    private fun isSubtype(a: KotlinType, b: KotlinType): Boolean = when {
        a.nullable && !b.nullable -> false

        b is KotlinType.Named && b.fqName == JS_ANY -> true

        a is KotlinType.Reference && b is KotlinType.Reference ->
            isSubtype(a, b)

        else -> a.withNullable(false) == b.withNullable(false)
    }

    private fun isSubtype(a: KotlinType.Reference, b: KotlinType.Reference): Boolean {
        if (a.idlName == b.idlName) return true

        val shapeDefinitionA = shapes.resolve(a.idlName) ?: return false
        val shapeDefinitionB = shapes.resolve(b.idlName) ?: return false

        return shapeDefinitionB in ancestors(shapeDefinitionA)
    }
}

private fun KotlinType.withNullable(nullable: Boolean): KotlinType =
    when (this) {
        is KotlinType.Named -> copy(nullable = nullable)
        is KotlinType.Reference -> copy(nullable = nullable)
        is KotlinType.Union -> copy(nullable = nullable)
        is KotlinType.TypeParameter -> copy(nullable = nullable)
    }

private const val JS_ANY = "kotlin.js.JsAny"
private val UNSIGNED_LONG = IdlNamedType("unsigned long")
