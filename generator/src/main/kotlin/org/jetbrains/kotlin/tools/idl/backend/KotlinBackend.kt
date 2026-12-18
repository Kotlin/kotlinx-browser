/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.backend

import org.jetbrains.kotlin.generators.helpers.generatedFileHeader
import org.jetbrains.kotlin.tools.idl.CuratedType
import org.jetbrains.kotlin.tools.idl.MemberRef
import org.jetbrains.kotlin.tools.idl.SUPPORTED_DESPITE_BCD
import org.jetbrains.kotlin.tools.idl.Variance
import org.jetbrains.kotlin.tools.idl.frontend.WebDoc
import org.jetbrains.kotlin.tools.idl.frontend.WebDocs
import org.jetbrains.kotlin.tools.idl.frontend.WebrefEvent
import org.jetbrains.kotlin.tools.idl.ir.*
import org.jetbrains.kotlin.tools.idl.lowering.*
import org.jetbrains.kotlin.tools.idl.mapping.KotlinType
import org.jetbrains.kotlin.tools.idl.mapping.TypePosition
import org.jetbrains.kotlin.tools.idl.mapping.WasmTypeMapping

/**
 * The Kotlin backend: prints one `webMain` source file per spec from the [LoweredIR], with `external` declarations
 * only and no suppressions (Key Decision 3: one copy for both Kotlin/JS and Kotlin/Wasm).
 *
 * Every type goes through [WasmTypeMapping], unchanged; the backend only decides how a [KotlinType] is spelled.
 *
 * Printed so far: interfaces, mixins and callback interfaces (by [Shape]), `[LegacyFactoryFunction]` classes,
 * namespaces, union markers, dictionaries (with factory functions), enums, special getters and setters (as
 * `operator` extensions), function-typed twins of operations taking callback interfaces, and their attributes, operations, constructors, constants and statics, with `override` and
 * `open` from [LoweredIR.overrides]. `iterable`/`maplike`/`setlike` and deleters are not printed yet; each leaves a
 * `// not printed yet:` line, so the golden file shows what is missing.
 */
/** [events] is `@webref/events`, for the support of event handlers (see [WebSupport]). */
class KotlinBackend(
    internal val lowered: LoweredIR,
    docs: WebDocs = WebDocs.EMPTY,
    events: List<WebrefEvent> = emptyList(),
) {

    /** The KDoc of the declarations: MDN summaries and links (see [DocLookup]). */
    internal val docs = DocLookup(docs, lowered.ir)

    /** What is marked `@ExperimentalWebApi` (see [WebSupport]). */
    internal val support = WebSupport(
        docs,
        this@KotlinBackend.docs,
        lowered.ir,
        events,
        SUPPORTED_DESPITE_BCD
    )

    val definitions: Map<String, IdlNamedDefinition> = lowered.ir.definitions
        .filterIsInstance<IdlNamedDefinition>()
        .associateBy { it.name }

    /** The package of every name a type can refer to. */
    val packageOf: Map<String, String> = buildMap {
        for ((val packageName, val definitions) in lowered.ir.specs) {
            for (d in definitions) {
                if (d is IdlNamedDefinition) {
                    put(d.name, packageName)
                }
            }
        }

        val packageOfSpec = lowered.ir.specs
            .associate { (val name, val packageName) ->
                name to packageName
            }

        for (marker in lowered.unionMarkers.byName.values) {
            put(marker.name, packageOfSpec.getValue(marker.spec))
        }

        for (factory in lowered.shapes.factoryClasses) {
            put(factory.name, getValue(factory.host.name))
        }

        put(ITEM_ARRAY_LIKE, "org.w3c.dom")
        put(EXPERIMENTAL_WEB_API, "kotlinx.browser")
        put(BROWSER_ENUM, "kotlinx.browser")
        listOf(
            NEW_JS_OBJECT,
            "getProperty",
            "getStringProperty",
            "setProperty",
            "setStringProperty"
        ).forEach { helper ->
            put(helper, "org.w3c.dom")
        }
    }

    /** The Kotlin source of [spec]: its union markers, then its definitions in order. To be written to [path]. */
    fun file(spec: IdlSpec): String = SpecFile(this, spec).print()

    /** Where [file] of [spec] goes, relative to the source root: `org/w3c/dom/events/pointerevents.kt`. */
    fun path(spec: IdlSpec): String = spec.packageName.replace('.', '/') + "/" + spec.name + ".kt"

    /** The fields of [d] and of the dictionaries it inherits from, the least derived first. */
    fun fieldsWithInherited(d: IdlDictionary): List<IdlField> {
        val parent = d.inheritance
            ?.let { definitions[it] as? IdlDictionary ?: error("${d.name}: '$it' is not a dictionary") }

        return parent?.let(::fieldsWithInherited).orEmpty() + d.members
    }
}

/**
 * The Kotlin name of the enum value [value]: words split at non-alphanumerics and at camel-case humps, upper-cased
 * (`same-origin` → `SAME_ORIGIN`, `flipY` → `FLIP_Y`); `EMPTY` for `""`, and a `_` before a leading digit (`2d` →
 * `_2D`).
 */
internal fun enumValueName(value: String): String {
    val words = value
        .replace(Regex("([a-z])([A-Z])"), "$1_$2")
        .replace(Regex("[^A-Za-z0-9]+"), "_")
        .trim('_')
        .uppercase()
    return when {
        words.isEmpty() -> "EMPTY"
        words[0].isDigit() -> "_$words"
        else -> words
    }
}

/** A name as a Kotlin identifier: hard keywords are escaped with backticks. */
private fun name(name: String): String =
    if (name in KOTLIN_HARD_KEYWORDS) {
        "`$name`"
    } else name

private val KOTLIN_HARD_KEYWORDS = setOf(
    "as",
    "break",
    "class",
    "continue",
    "do",
    "else",
    "false",
    "for",
    "fun",
    "if",
    "in",
    "interface",
    "is",
    "null",
    "object",
    "package",
    "return",
    "super",
    "this",
    "throw",
    "true",
    "try",
    "typealias",
    "typeof",
    "val",
    "var",
    "when",
    "while",
)

/** Callbacks returning `any` that are only used as event handlers. */
private val EVENT_HANDLER_CALLBACKS = setOf("EventHandlerNonNull", "OnErrorEventHandlerNonNull")

private const val ITEM_ARRAY_LIKE = "ItemArrayLike"

private val INDEXERS = setOf(IdlOperationSpecial.GETTER, IdlOperationSpecial.SETTER)

/** Operations adding a listener, and the operation removing it: printed as extensions returning the removal. */
internal val LISTENER_REGISTRATIONS: Map<MemberRef, String> = mapOf(
    MemberRef("EventTarget", "addEventListener") to "removeEventListener",
    MemberRef("MediaQueryList", "addListener") to "removeListener",
)

/**
 * Special operations that are specified as getters but are not ones in browsers; printed as plain members only.
 *
 * - `TouchEvent.getModifierState`: Touch Events declares `getter boolean getModifierState(DOMString keyArg)`, but no
 *   engine exposes modifier keys as named properties (`touchEvent["Shift"]` is `undefined`). `UIEvent`-style
 *   `getModifierState` elsewhere is a regular operation.
 */
internal val NOT_INDEXERS: Set<MemberRef> = setOf(MemberRef("TouchEvent", "getModifierState"))

/** `internal fun <T : JsAny> newJsObject(): T = js("({})")`, in `JsObjects.kt` next to [ITEM_ARRAY_LIKE]. */
private const val NEW_JS_OBJECT = "newJsObject"
private const val JS_ANY = "kotlin.js.JsAny"
private val JS_ANY_NULLABLE = KotlinType.Named(JS_ANY, nullable = true)

/** The Kotlin types of the type mapping whose type parameter is `out`; any other is invariant (`JsArray`). */
private val COVARIANT_TYPES = setOf("kotlin.js.Promise", WasmTypeMapping.JS_RECORD)

/**
 * The Kotlin types whose contents Web IDL only reads when it converts an argument (`sequence`, `FrozenArray`,
 * `record`): it reads the elements into a new list, converting each, so a callee never writes into the caller's
 * array. An argument's `JsArray` is therefore `out` (`Blob(blobParts: JsArray<out JsAny>)` takes a
 * `JsArray<JsString>`). A `Promise` is not here: Web IDL does not read its value when it converts the argument.
 */
private val READ_ONLY_TYPES = setOf("kotlin.js.JsArray", WasmTypeMapping.JS_RECORD)
private const val UNIT = "kotlin.Unit"
private const val STRING = "kotlin.String"
private val INDEXER_KEY_TYPES = setOf("kotlin.Int", STRING)

private class SpecFile(
    private val kotlinBackend: KotlinBackend,
    private val spec: IdlSpec
) {
    private val imports = sortedSetOf<String>()

    /** Callback interfaces whose private lambda converter is already printed in this file. */
    private val converters = mutableSetOf<String>()
    private val out = StringBuilder()
    private var indent = 0

    private val support
        get() = kotlinBackend.support

    fun print(): String {
        val markers = kotlinBackend.lowered.unionMarkers.byName.values
            .filter { it.spec == spec.name }
        for (marker in markers) {
            line("public external interface ${marker.name} : ${supertypes(marker.supertypes.map { it.name })}")
            line()
        }

        for (d in spec.definitions) {
            when (d) {
                is IdlInterface -> {
                    printInterface(d)
                    kotlinBackend.lowered.shapes.factoriesOf(d).forEach(::printFactory)
                    printIndexers(d)
                    printListenerRegistrations(d)
                }

                is IdlNamespace -> printNamespace(d)
                is IdlDictionary -> printDictionary(d)
                is IdlEnum -> printEnum(d)
                // Printed as function types where used.
                is IdlCallback -> continue
                is IdlTypedef, is IdlIncludes -> continue
            }
        }

        return buildString {
            append(
                generatedFileHeader(
                    seeDetailsAt = "generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt",
                    generatedFrom = "THE WEB IDL OF '${spec.name}'",
                    mdnExcerpts = hasMdnDocs
                )
            )
            append("package ").append(spec.packageName).append("\n\n")
            imports.forEach { append("import ").append(it).append(".*\n") }
            if (imports.isNotEmpty()) append('\n')
            append(out.trimEnd()).append('\n')
        }
    }

    // -------------------------------------------------------------------------------------------------------------
    // Declarations

    private fun printInterface(i: IdlInterface) {
        val shape = kotlinBackend.lowered.shapes[i]
        val types = TypesIn(shape.declaration)

        val keyword = when (shape.kind) {
            ShapeKind.INTERFACE -> "interface"
            ShapeKind.ABSTRACT_CLASS, ShapeKind.OPEN_CLASS -> "class"
            ShapeKind.OBJECT -> error("${i.name} is an interface")
        }

        val modifier = when (shape.kind) {
            ShapeKind.INTERFACE -> ""
            ShapeKind.ABSTRACT_CLASS -> "abstract "
            ShapeKind.OPEN_CLASS -> "open "
        }

        val overrides = kotlinBackend.lowered.overrides[shape.declaration]
        val isClass = shape.kind != ShapeKind.INTERFACE

        val experimental = support.ofDefinition(i)
        kdoc(docs.ofDefinition(i), i.extAttrs, experimental)
        annotate(experimental)
        if (!isClass && i.members.any { it is IdlConstant }) line(JS_NAME_FOR_COMPANION)
        block(
            "public ${modifier}external $keyword ${i.name}${typeParameters(i)} : ${supertypes(shape)}",
            experimental
        ) {
            if (shape.kind == ShapeKind.OPEN_CLASS) {
                i.members
                    .filterIsInstance<IdlConstructor>()
                    .filter { !it.extAttrs.has("HTMLConstructor") }
                    .forEach {
                        val constructor = memberSupport(shape.declaration, shape.declaration, it)
                        kdoc(docs.ofMember(shape.declaration, it), it.extAttrs, constructor)
                        annotate(constructor)
                        val arguments = it.arguments.map { a ->
                            a.copy(type = generics.constructorArgument(i, a.name, a.type))
                        }
                        line("public constructor(${parameters(arguments, defaults = true)})")
                    }
            }

            for (m in i.members) {
                if (m is IdlConstructor || m is IdlConstant || m.isStatic()) continue
                val conflict = overrides.dropped[m]
                if (conflict != null) {
                    deprecatedConflict(shape.declaration, types, m, conflict, shape)
                    continue
                }
                member(
                    InheritedMember(m, shape.declaration),
                    owner = shape.declaration,
                    types = types,
                    modifier = when {
                        overrides.isOverride(m) -> "override "
                        isClass -> "open "
                        else -> ""
                    },
                    shape = shape,
                )
            }

            for (added in overrides.added) {
                member(added, owner = shape.declaration, types = types, modifier = "override ", shape = shape)
            }

            when {
                isClass -> {
                    val statics = i.members.filter { it.isStatic() }.map { InheritedMember(it, shape.declaration) } +
                            shape.inheritedStatics
                    companion(shape.declaration, types, shape.constants.map { it.constant }, statics)
                }

                i.members.any { it is IdlConstant } -> {
                    line()
                    line("@Suppress(\"COMPANION_OBJECT_IN_EXTERNAL_INTERFACE\")")
                    line("public companion object")
                }
            }
        }
        if (!isClass) printInterfaceConstants(i)
    }

    /**
     * The constants of an interface (a mixin such as `WebGLRenderingContextBase`, or a callback interface such as
     * `NodeFilter`), as `inline` extensions on its empty companion holding the IDL value:
     * `public inline val NodeFilter.Companion.FILTER_ACCEPT: Short get() = 1`.
     *
     * Not `external` companion members as on classes: on Wasm a member of an external interface's companion is not
     * read from JS at all (it is `0`), and on JS it is read from a global of the interface's name, which a mixin does
     * not have. The value is known from the IDL, so it needs no JS object.
     */
    private fun printInterfaceConstants(i: IdlInterface) {
        val constants = i.members.filterIsInstance<IdlConstant>()
        if (constants.isEmpty()) return
        val declaration = kotlinBackend.lowered.shapes[i].declaration
        for (c in constants) {
            kdoc(docs.ofMember(declaration, c), c.extAttrs)
            val type = map(c.type, TypePosition.VALUE)
            val literal =
                constantLiteral(c, type) ?: error("${i.name}.${c.name}: no Kotlin literal for ${c.value} as $type")
            line("public inline val ${i.name}.Companion.${name(c.name)}: ${type(type)} get() = $literal")
        }
        line()
    }

    /** The Kotlin expression of [c]'s value as [type]: `1`, `0x8D48`, `0xFFFFFFFF.toInt()` (above `Int.MAX_VALUE`), `-1.0`. */
    private fun constantLiteral(c: IdlConstant, type: KotlinType): String? {
        val literal = (c.value as? IdlValue.Num)?.literal ?: return null
        val integer = literal.removePrefix("-").let { digits ->
            when {
                digits.startsWith("0x") || digits.startsWith("0X") -> digits.drop(2).toBigIntegerOrNull(16)
                else -> digits.toBigIntegerOrNull()
            }
        }?.let { if (literal.startsWith("-")) it.negate() else it }

        fun fits(min: Long, max: Long) =
            integer != null && integer >= min.toBigInteger() && integer <= max.toBigInteger()
        return when ((type as? KotlinType.Named)?.fqName) {
            "kotlin.Int" -> when {
                fits(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()) -> literal
                fits(0, 0xFFFFFFFFL) -> "$literal.toInt()"
                else -> null
            }

            "kotlin.Short" -> when {
                fits(Short.MIN_VALUE.toLong(), Short.MAX_VALUE.toLong()) -> literal
                fits(0, 0xFFFFL) -> "$literal.toShort()"
                else -> null
            }

            "kotlin.Double" -> integer?.let { "$it.0" } ?: literal
            else -> null
        }
    }

    private fun printFactory(factory: FactoryClass) {
        val shape = kotlinBackend.lowered.shapes[factory]
        // `new Image()` ships where its interface does: BCD has it as the constructor `HTMLImageElement.Image`.
        val experimental = support.ofDefinition(factory.host)
        kdoc(null, emptyList(), experimental)
        annotate(experimental)
        block("public open external class ${factory.name} : ${supertypes(shape)}", experimental) {
            line("public constructor(${parameters(factory.arguments, defaults = true)})")
            val types = TypesIn(factory)
            for (added in kotlinBackend.lowered.overrides[factory].added) {
                member(added, owner = factory, types = types, modifier = "override ", shape = shape)
            }
            companion(factory, types, shape.constants.map { it.constant }, shape.inheritedStatics)
        }
    }

    private fun printNamespace(n: IdlNamespace) {
        val experimental = support.ofDefinition(n)
        kdoc(docs.ofDefinition(n), n.extAttrs, experimental)
        annotate(experimental)
        val declaration = kotlinBackend.lowered.shapes[n].declaration
        val types = TypesIn(declaration)
        block("public external object ${n.name}", experimental) {
            for (m in n.members) {
                if (m is IdlConstant) {
                    constant(declaration, m)
                } else {
                    member(
                        InheritedMember(m, declaration),
                        owner = declaration,
                        types = types,
                        modifier = "",
                        shape = null
                    )
                }
            }
        }
    }

    /**
     * A dictionary: an `external interface` with a `var` per field, and a factory function of the same name taking
     * every field, inherited ones included. Required fields come first, without defaults. An optional field is
     * nullable, defaults to `null`, and is only set when it is not `null`: an absent member must stay absent, or JS
     * converts `null` instead of applying the member's default (`{cancelable: null}` is not `{}`).
     *
     * The factory fills a local rather than using `apply`: on Wasm an external value passed through an inlined scope
     * function is converted to `Any` and back (KT-90953), which costs more than the object itself.
     */
    private fun printDictionary(d: IdlDictionary) {
        kdoc(docs.ofDefinition(d), d.extAttrs)
        // Generic mixins a dictionary implements (`ReadableWritablePair<R, W> : GenericTransformStream<W, R>`), whose
        // attributes its fields override.
        val implements = generics.implements(d)
        val arguments = generics.supertypes(d)
            .associate { it.generic to it.arguments.map { a -> map(a, TypePosition.TYPE_ARGUMENT) } }
        val overridden = implements.flatMap { mixin ->
            mixin.members.filterIsInstance<IdlAttribute>().map { it.name }
        }.toSet()
        val supertypes = listOfNotNull(d.inheritance) + implements.map { it.name }
        block(
            "public external interface ${d.name}${typeParameters(d)} : ${
                supertypes(
                    supertypes,
                    typeArguments = arguments
                )
            }"
        ) {
            for (f in d.members) {
                val modifier = if (f.name in overridden) "override" else "public"
                line("$modifier var ${name(f.name)}: ${fieldType(d, f)}")
            }
        }

        val fields = kotlinBackend.fieldsWithInherited(d).sortedBy { !it.required }
        val chain = generateSequence(d) { it.inheritance?.let { n -> kotlinBackend.definitions[n] as? IdlDictionary } }
        val parameters = fields.joinToString(", ") { f ->
            val owner = chain.first { f in it.members }
            "${name(f.name)}: ${fieldType(owner, f)}" + if (f.required) "" else " = null"
        }
        // A generic dictionary gets a generic factory: `fun <T : JsAny?> CustomEventInit(detail: T? = null, …)`.
        val typeParameters = generics.typeParameters(d)

        val self = d.name + if (typeParameters.isEmpty()) {
            ""
        } else {
            typeParameters.joinToString(", ", "<", ">") { it.name }
        }

        val generic = if (typeParameters.isEmpty()) "" else typeParameters(typeParameters, variance = false) + " "

        val header = "public fun $generic${d.name}($parameters): $self"
        val newObject = "${reference(NEW_JS_OBJECT)}<$self>()"
        if (fields.isEmpty()) {
            line("$header = $newObject")
            line()
            return
        }
        val parameterNames = fields.map { name(it.name) }.toSet()
        val local = generateSequence("dictionary") { "_$it" }.first { it !in parameterNames }
        block(header) {
            line("val $local = $newObject")
            for (f in fields) {
                val n = name(f.name)
                line(if (f.required) "$local.$n = $n" else "if ($n != null) $local.$n = $n")
            }
            line("return $local")
        }
    }

    private fun fieldType(owner: IdlDictionary, f: IdlField): String {
        val kotlin = map(generics.member(owner, f.name, f.type), TypePosition.VALUE)
        return type(if (f.required) kotlin else kotlin.withNullable())
    }

    /**
     * An enum: an `external interface` whose values are `JsString`s, each an extension `val` on its companion
     * (`RequestMode.CORS`). The companion of an external interface needs `COMPANION_OBJECT_IN_EXTERNAL_INTERFACE`
     * suppressed (Key Decision 13), and [JS_NAME_FOR_COMPANION].
     */
    private fun printEnum(e: IdlEnum) {
        kdoc(docs.ofDefinition(e), e.extAttrs)
        line(JS_NAME_FOR_COMPANION)
        block("public external interface ${e.name} : ${type(KotlinType.Named(JS_ANY))}") {
            line("@Suppress(\"COMPANION_OBJECT_IN_EXTERNAL_INTERFACE\")")
            line("public companion object")
        }

        val byName = e.values.groupBy(::enumValueName)
        byName.values.firstOrNull { it.size > 1 }?.let { error("enum ${e.name}: values $it have the same Kotlin name") }
        for (entry in byName) {
            val n = entry.key
            val literal = entry.value.single().replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")
            line("public inline val ${e.name}.Companion.$n: ${e.name} get() = \"$literal\".toJsString().unsafeCast<${e.name}>()")
        }
        line()
    }

    /**
     * Special getters and setters, named or anonymous, as `operator get`/`set` extensions (`nodeList[0]`,
     * `dataset["x"] = "y"`), because an external declaration cannot declare them: `obj[key]` is not a call. Each calls
     * a shared `js("…")` helper next to `ItemArrayLike` (`getProperty`, `getStringProperty`, `setProperty`,
     * `setStringProperty`), chosen by the Kotlin types at the boundary: on Wasm they decide the conversion. A getter
     * returns a nullable type: a missing index or name is `undefined`. Named ones keep their member too
     * (`item(index)`). An inherited one applies through the receiver type.
     */
    private fun printIndexers(i: IdlInterface) {
        val indexers = i.members
            .filterIsInstance<IdlOperation>()
            .filter { it.special in INDEXERS && MemberRef(i.name, it.name.orEmpty()) !in NOT_INDEXERS }
            .distinctBy { memberKey(it.copy(name = null)) }
        // On a generic interface the extensions are generic too: `fun <T : Node> NodeList<T>.get(index: Int): T?`.
        val typeParameters = generics.typeParameters(i)
        val generic = if (typeParameters.isEmpty()) "" else typeParameters(typeParameters, variance = false) + " "
        val receiver =
            i.name + if (typeParameters.isEmpty()) "" else typeParameters.joinToString(", ", "<", ">") { it.name }
        for (op in indexers) {
            val key = op.arguments[0]
            val keyName = name(key.name)
            val keyType = indexerKeyType(i, key)
            if (op.special == IdlOperationSpecial.GETTER) {
                val returnType =
                    map(generics.member(i, op.name.orEmpty(), op.returnType!!), TypePosition.RETURN).withNullable()
                val helper = reference(if (isString(returnType, i)) "getStringProperty" else "getProperty")
                line("public operator fun $generic$receiver.get($keyName: $keyType): ${type(returnType)} = $helper(this, $keyName)")
            } else {
                val value = op.arguments[1]
                val valueName = name(value.name)
                val valueType = map(value.type, TypePosition.VALUE)
                val helper = reference(if (isString(valueType, i)) "setStringProperty" else "setProperty")
                line("public operator fun $generic$receiver.set($keyName: $keyType, $valueName: ${type(valueType)}) { $helper(this, $keyName, $valueName) }")
            }
            line()
        }
    }

    /**
     * The operations in [LISTENER_REGISTRATIONS] as extensions taking a Kotlin function and returning a function that
     * removes the listener again, one per overload:
     * ```
     * val remove = target.addEventListener("click") { event -> … }
     * remove()
     * ```
     * An external member cannot have a body, hence extensions; a member twin taking a function would shadow them.
     * The function is converted to the callback interface once, so the removal passes the same JS function. Removing
     * by the same Kotlin function (`removeEventListener(type, f)`) works too: its twin is a member.
     */
    private fun printListenerRegistrations(i: IdlInterface) {
        for (op in i.members.filterIsInstance<IdlOperation>()) {
            val remove = LISTENER_REGISTRATIONS[MemberRef(i.name, op.name ?: continue)] ?: continue
            val callback = op.arguments.single { callbackInterface(it.type) != null }
            val callbackInterface = callbackInterface(callback.type)!!
            check(op.arguments.none { it.optional || it.variadic } && op.arguments.none { it.name == "listener" }) {
                "${i.name}.${op.name}: cannot print a listener registration for ${memberKey(op)}"
            }
            check(i.members.any { it is IdlOperation && it.name == remove && it.arguments.size == op.arguments.size }) {
                "${i.name}.${op.name}: no $remove(${op.arguments.size} arguments) to remove the listener"
            }

            val converter = "to${callbackInterface.name}"
            if (converters.add(callbackInterface.name)) {
                line("private fun $converter(callback: ${lambdaType(callbackInterface)}): ${reference(callbackInterface.name)} = js(\"callback\")")
                line()
            }

            val arguments = op.arguments.joinToString(", ") { if (it == callback) "listener" else name(it.name) }
            // On an experimental interface the receiver type already warns.
            val declaration = kotlinBackend.lowered.shapes[i].declaration
            val experimental =
                if (support.ofDefinition(i) != null) null else support.ofMember(declaration, declaration, op)
            kdoc(docs.ofMember(declaration, op), op.extAttrs, experimental)
            annotate(experimental)
            block(
                "public fun ${i.name}.${op.name}(${
                    parameters(
                        op.arguments,
                        defaults = false,
                        lambdas = true
                    )
                }): () -> Unit"
            ) {
                line("val listener = $converter(${name(callback.name)})")
                line("${op.name}($arguments)")
                line("return { $remove($arguments) }")
            }
        }
    }

    /** `Int` (an index) or `String` (a name): the key types the shared helpers take. */
    private fun indexerKeyType(i: IdlInterface, key: IdlArgument): String {
        val kotlin = map(key.type, TypePosition.VALUE)
        check(kotlin is KotlinType.Named && kotlin.fqName in INDEXER_KEY_TYPES && !kotlin.nullable) {
            "${i.name}: indexer key $kotlin has no helper"
        }
        return type(kotlin)
    }

    /**
     * Whether an indexer value is a `String`, which needs the string helper; otherwise it must be a `JsAny` (an
     * external type), which the generic one passes as is.
     */
    private fun isString(value: KotlinType, i: IdlInterface): Boolean = when {
        value is KotlinType.Named && value.fqName == STRING -> true
        value is KotlinType.Named && value.fqName == JS_ANY -> false
        value is KotlinType.Reference && kotlinBackend.definitions[value.idlName] !is IdlCallback -> false
        value is KotlinType.TypeParameter -> false
        else -> error("${i.name}: indexer value $value has no helper")
    }

    /** The companion of a class: its constants and static members, read from the JS class. */
    private fun companion(
        owner: ShapedDeclaration,
        types: TypesIn,
        constants: List<IdlConstant>,
        statics: List<InheritedMember>
    ) {
        if (constants.isEmpty() && statics.isEmpty()) return
        line()
        block("public companion object") {
            constants.forEach { constant(owner, it) }
            statics.forEach { member(it, owner = owner, types = types, modifier = "", shape = null) }
        }
    }

    // -------------------------------------------------------------------------------------------------------------
    // Members
    /**
     * [own] cannot override the inherited [conflict], so it is not generated, and [conflict] is re-declared on [owner]
     * as a deprecated override: on [owner] it has the wrong type (KT-16008), e.g. `svg.className` is an
     * `SVGAnimatedString` at runtime, which traps on Wasm when read as a `String`.
     */
    private fun deprecatedConflict(
        owner: ShapedDeclaration,
        types: TypesIn,
        own: IdlMember,
        conflict: InheritedMember,
        shape: Shape
    ) {
        val [name, type] = when (own) {
            is IdlAttribute -> own.name to own.type
            is IdlOperation -> own.name to own.returnType!!
            else -> error("$owner: ${memberKey(own)} is not a property or function")
        }
        val message =
            "On $owner, Web IDL types $name as `${type.render()}`, which this inherited member does not match."
        member(
            conflict, owner, types, "override ", shape,
            annotations = listOf("@Deprecated(", "    \"$message\",", "    level = DeprecationLevel.ERROR,", ")"),
            withDoc = false,
        )
    }

    /**
     * [m] as a member of the declaration being printed. An inherited member is printed as [m]'s declaring
     * interface prints it: its event handler type is the one narrowed for that interface. Its KDoc is the one of
     * [owner], the declaration being printed, if MDN documents it there, else the one of the declaring interface.
     */
    private fun member(
        m: InheritedMember,
        owner: ShapedDeclaration,
        types: TypesIn,
        modifier: String,
        shape: Shape?,
        annotations: List<String> = emptyList(),
        withDoc: Boolean = true,
    ) {
        // Explicit API mode: every member is `public`, except an override, which keeps the overridden visibility.
        val visibility = if (modifier == "override ") "" else "public "
        // CSS property attributes have a dashed twin of each camel-case name (`margin-top` of `marginTop`), which
        // is not a Kotlin identifier; the camel-case one is enough.
        if (m.member is IdlAttribute && '-' in m.member.name) return
        val doc = if (withDoc) docs.ofMember(owner, m.member) ?: docs.ofMember(m.declaredIn, m.member) else null
        val experimental = memberSupport(owner, m.declaredIn, m.member)
        fun header(extAttrs: List<IdlExtendedAttribute>) {
            kdoc(doc, extAttrs, experimental)
            annotations.forEach { line(it) }
            annotate(experimental)
        }

        when (val member = m.member) {
            is IdlAttribute -> {
                val keyword = if (member.readonly) "val" else "var"
                header(member.extAttrs)
                line(
                    "$visibility$modifier$keyword ${name(member.name)}: ${
                        attributeType(
                            member,
                            owner,
                            m.declaredIn,
                            types
                        )
                    }"
                )
            }

            is IdlOperation -> when {
                // Printed by printIndexers.
                member.name == null && member.special in INDEXERS -> {}
                // `stringifier;` is JS `toString()`, which Kotlin's `toString()` already calls.
                member.name == null && member.special == IdlOperationSpecial.STRINGIFIER -> {}
                member.name == null -> notPrinted(memberKey(member))
                else -> {
                    val returnType = if (shape?.itemArrayLike != null && isItemGetter(member)) {
                        // Must match ItemArrayLike<T>.item(): T?, where T is a type argument (JsString, not String).
                        ": " + type(
                            map(
                                generics.inherited(owner, m.declaredIn, member.name, member.returnType!!),
                                TypePosition.TYPE_ARGUMENT
                            )
                        )
                    } else {
                        returnType(generics.inherited(owner, m.declaredIn, member.name, member.returnType!!), types)
                    }
                    val arguments = member.arguments.map { a ->
                        a.copy(type = generics.argument(owner, m.declaredIn, member.name, a.name, a.type))
                    }
                    val defaults = modifier != "override "
                    // A generic operation: `fun <T : JsAny?> pipeThrough(…)`.
                    val own = generics.typeParameters(m.declaredIn, member.name)
                    val generic = if (own.isEmpty()) "" else typeParameters(own, variance = false) + " "
                    val signature = "$visibility${modifier}fun $generic${name(member.name)}"
                    header(member.extAttrs)
                    line("$signature(${parameters(arguments, defaults, types = types)})$returnType")
                    if (member.arguments.any { callbackInterface(it.type) != null } &&
                        MemberRef(m.declaredIn.name, member.name) !in LISTENER_REGISTRATIONS
                    ) {
                        header(member.extAttrs)
                        line("$signature(${parameters(arguments, defaults, lambdas = true, types = types)})$returnType")
                    }
                }
            }

            is IdlDeclarationMember -> notPrinted(memberKey(member))
            is IdlConstant, is IdlConstructor -> error("printed elsewhere: ${memberKey(member)}")
        }
    }

    private fun constant(owner: ShapedDeclaration, c: IdlConstant) {
        kdoc(docs.ofMember(owner, c), c.extAttrs)
        line("public val ${name(c.name)}: ${type(map(c.type, TypePosition.VALUE))}")
    }

    private fun isItemGetter(op: IdlOperation) = op.special == IdlOperationSpecial.GETTER && op.name == "item"

    /**
     * Kotlin does not allow an overriding function to declare default values, so [defaults] is false for
     * `override`s; the overridden declaration has them.
     *
     * [lambdas]: the twin of an operation taking a callback interface, which takes a Kotlin function instead (a JS
     * function is a valid callback interface value). The function is required and not nullable, so a call that omits
     * it, or passes `null`, still resolves to the original (`createNodeIterator(root)`).
     */
    private fun parameters(
        arguments: List<IdlArgument>,
        defaults: Boolean,
        lambdas: Boolean = false,
        types: TypesIn? = null,
    ): String =
        arguments.joinToString(", ") { a ->
            buildString {
                if (a.variadic) append("vararg ")
                val callbackInterface = callbackInterface(a.type).takeIf { lambdas }
                if (callbackInterface != null) {
                    append(name(a.name)).append(": ").append(lambdaType(callbackInterface))
                    return@buildString
                }
                append(name(a.name)).append(": ").append(
                    types?.type(
                        map(
                            a.type,
                            TypePosition.VALUE
                        ), position = Position.IN, readOnly = true
                    ) ?: type(map(a.type, TypePosition.VALUE), readOnly = true)
                )
                if (a.optional && !a.variadic && defaults) {
                    append(" = definedExternally")
                }
            }
        }

    /** The callback interface [t] refers to, if any (`EventListener`, `NodeFilter`, `XPathNSResolver`). */
    private fun callbackInterface(t: IdlType): IdlInterface? =
        ((t as? IdlNamedType)?.let { kotlinBackend.definitions[it.name] } as? IdlInterface)
            ?.takeIf { it.kind == IdlInterfaceKind.CALLBACK_INTERFACE }

    /** The Kotlin function type of a callback interface: the signature of its single operation. */
    private fun lambdaType(i: IdlInterface): String {
        val op = i.members.filterIsInstance<IdlOperation>().singleOrNull { it.special == null }
            ?: error("${i.name}: a callback interface without exactly one operation")
        return functionType(
            IdlCallback(i.name, op.returnType!!, op.arguments, emptyList()),
            nullable = false,
            eventType = null
        )
    }

    private fun returnType(t: IdlType, types: TypesIn): String {
        val kotlin = map(t, TypePosition.RETURN)
        return if (kotlin is KotlinType.Named && kotlin.fqName == UNIT) "" else ": ${
            types.type(
                kotlin,
                position = Position.OUT
            )
        }"
    }

    private fun attributeType(a: IdlAttribute, owner: Declaration, declaredIn: Declaration, types: TypesIn): String {
        // Only an interface or mixin has event handlers; ItemArrayLike's `length` is not one.
        val eventType = ((declaredIn as? DefinitionDeclaration)?.definition as? IdlInterface)
            ?.let { kotlinBackend.lowered.eventHandlerTypes[it, a] }
        val callback = (a.type as? IdlNamedType)?.let { kotlinBackend.definitions[it.name] as? IdlCallback }
        return if (eventType != null && callback != null) {
            functionType(callback, a.type.nullable, eventType)
        } else {
            // A `val` only produces its value; a `var` also takes it.
            types.type(
                map(generics.inherited(owner, declaredIn, a.name, a.type), TypePosition.VALUE),
                position = if (a.readonly) Position.OUT else Position.INVARIANT,
            )
        }
    }

    private fun notPrinted(what: String) {
        line("// not printed yet: $what")
    }

    // -------------------------------------------------------------------------------------------------------------
    // Types

    private fun map(t: IdlType, position: TypePosition): KotlinType =
        WasmTypeMapping.map(t, position) { kotlinBackend.lowered.unionMarkers[it]?.name }

    private fun supertypes(shape: Shape): String {
        // A factory class is not generic itself.
        val definition = (shape.declaration as? DefinitionDeclaration)?.definition
        val itemArrayLike = shape.itemArrayLike?.let { item ->
            val type = definition?.let { generics.member(it, "item", item) } ?: item
            "${reference(ITEM_ARRAY_LIKE)}<${type(map(type, TypePosition.TYPE_ARGUMENT))}>"
        }
        // Generic supertypes with their type arguments (`IDBOpenDBRequest : IDBRequest<IDBDatabase>`).
        val arguments = definition?.let { generics.supertypes(it) }.orEmpty()
            .associate { it.generic to it.arguments.map { a -> map(a, TypePosition.TYPE_ARGUMENT) } }
        return supertypes(shape.supertypes.map { it.name }, listOfNotNull(itemArrayLike), arguments)
    }

    /** [names] (references, with [typeArguments] if any), then [printed] (already spelled); `JsAny` if there are none. */
    private fun supertypes(
        names: List<String>,
        printed: List<String> = emptyList(),
        typeArguments: Map<String, List<KotlinType>> = emptyMap(),
    ): String {
        val all = names.map { type(KotlinType.Reference(it, typeArguments = typeArguments[it].orEmpty())) } + printed
        return if (all.isEmpty()) {
            type(KotlinType.Named(JS_ANY))
        } else {
            all.joinToString(", ")
        }
    }

    /** Types outside the members of a generic class: there is no variance to keep. */
    private val unchecked = TypesIn(null)

    private fun type(t: KotlinType, typeArgument: Boolean = false, readOnly: Boolean = false): String =
        unchecked.type(t, typeArgument, readOnly = readOnly)

    /**
     * Prints the types used in the members of [owner] (`null`: outside any) so that they keep its type parameters'
     * variances, which Kotlin checks: an `out R` only at an [Position.OUT] (a result, a `val`), an `in W` only at an
     * [Position.IN] (an argument). TypeScript does not check variance, so where its DOM lib uses a type parameter
     * where its variance does not allow, the invariant slot around it is projected: in `ReadableStream<out R>`,
     * `tee()` returns `JsArray<out ReadableStream<R>>` (a `JsArray` is invariant). See [projections].
     */
    private inner class TypesIn(owner: Declaration?) {
        private val variances: Map<String, Variance> = (owner as? DefinitionDeclaration)
            ?.let { generics.typeParameters(it.definition) }
            .orEmpty()
            .associate { it.name to it.variance }

        /**
         * [typeArgument]: [t] is a type argument, bounded by `JsAny?`. A function type is not a `JsAny`, so a
         * callback there is a `JsAny` (`Promise<CustomElementConstructor>` → `Promise<JsAny>`). [position]: where [t]
         * is used; `null` where Kotlin does not check variance (a constructor). [readOnly]: [t] is an argument Web IDL
         * converts, so its arrays are only read (see [READ_ONLY_TYPES]).
         */
        fun type(
            t: KotlinType,
            typeArgument: Boolean = false,
            position: Position? = null,
            readOnly: Boolean = false,
        ): String = when (t) {
            is KotlinType.Named -> {
                val packageName = t.fqName.substringBeforeLast('.')
                if (packageName != "kotlin") use(packageName)
                val arguments = if (t.typeArguments.isEmpty()) {
                    ""
                } else {
                    val slot = if (t.fqName in COVARIANT_TYPES) Variance.OUT else Variance.INVARIANT
                    val readOnlyArguments = readOnly && t.fqName in READ_ONLY_TYPES
                    t.typeArguments.joinToString(", ", "<", ">") { argument(it, slot, position, readOnlyArguments) }
                }
                t.fqName.substringAfterLast('.') + arguments + nullability(t)
            }

            is KotlinType.Reference -> {
                val callback = kotlinBackend.definitions[t.idlName] as? IdlCallback
                when {
                    callback == null -> reference(t.idlName) + typeArguments(t, position) + nullability(t)
                    typeArgument -> type(KotlinType.Named(JS_ANY, nullable = t.nullable))
                    else -> functionType(callback, t.nullable, eventType = null)
                }
            }

            // A union without a marker outside an argument (an attribute, a return type, a type argument): the
            // overload expansion does not apply, and JsAny is the closest common supertype. The comment says what it
            // can be.
            is KotlinType.Union -> type(KotlinType.Named(JS_ANY, nullable = t.nullable)) + " /* ${alternatives(t)} */"

            is KotlinType.TypeParameter -> t.name + nullability(t)
        }

        /**
         * The type arguments of a reference to a generic definition: its own, or `JsAny?` for each, as Kotlin has no
         * default type arguments (`onmessage: ((MessageEvent<JsAny?>) -> Unit)?`).
         */
        private fun typeArguments(t: KotlinType.Reference, position: Position?): String {
            val parameters = typeParametersOf(t).ifEmpty { return "" }
            val arguments = t.typeArguments.ifEmpty { parameters.map(::bound) }
            return arguments.zip(parameters)
                .joinToString(", ", "<", ">") { [a, p] -> argument(a, p.variance, position) }
        }

        /**
         * The type argument [t] for a type parameter of variance [slot], at [position]; projected if it must be, or
         * `out` if it is [readOnly] and nothing else is needed (an `out R` of the owner in an argument still needs
         * `in`).
         */
        private fun argument(t: KotlinType, slot: Variance, position: Position?, readOnly: Boolean = false): String {
            if (slot != Variance.INVARIANT) {
                return type(t, typeArgument = true, position = position?.inside(slot), readOnly = readOnly)
            }
            val projection = position?.let { projection(t, it) }
                ?: Variance.OUT.takeIf { readOnly }
                ?: return type(t, typeArgument = true)
            return projection.keyword +
                type(t, typeArgument = true, position = position?.inside(projection), readOnly = readOnly)
        }

        /**
         * The projection [t] needs as the argument of an invariant slot at [position], to keep [variances]; `null` if
         * it needs none. A projection makes the slot variant at the use site (`JsArray<out X>` is only read,
         * `JsArray<in X>` only written). Each variant type parameter in [t] asks for the one whose position allows it
         * ([Position.inside]): `out`, which keeps the position, or `in`, which flips it. A nested variant slot moves
         * the position as [Position.inside] does; a nested invariant slot keeps it, as [argument] projects it in
         * turn. Fails if a parameter fits neither (a `var`), or if two need different ones. In `ReadableStream<out R>`
         * (only `tee` is on the surface):
         *
         * | Member                                | At          | Projection     | Printed                          |
         * |---------------------------------------|-------------|----------------|----------------------------------|
         * | `tee(): JsArray<ReadableStream<R>>`   | `OUT`       | `out`          | `JsArray<out ReadableStream<R>>` |
         * | `f(): JsArray<JsArray<R>>`            | `OUT`       | `out`          | `JsArray<out JsArray<out R>>`    |
         * | `g(p: JsArray<R>)`                    | `IN`        | `in`           | `JsArray<in R>`                  |
         * | `var x: JsArray<R>`                   | `INVARIANT` | none works     | fails                            |
         * | `h(): JsArray<TransformStream<R, R>>` | `OUT`       | `in` and `out` | fails                            |
         *
         * `At` is where the `JsArray` is used. In `f`, the inner `JsArray` keeps `OUT` and is projected when [argument]
         * reaches it. In `g`, `R` is only allowed at the flipped position. In `h`, `R` sits in `TransformStream`'s
         * `in I` slot (needs `in`) and its `out O` slot (needs `out`).
         */
        private fun projection(t: KotlinType, position: Position): Variance? = when (t) {
            is KotlinType.TypeParameter -> {
                val variance = variances[t.name]
                when {
                    variance == null || variance == Variance.INVARIANT -> null
                    position.inside(Variance.OUT).allows(variance) -> Variance.OUT
                    position.inside(Variance.IN).allows(variance) -> Variance.IN
                    else -> error("${t.name} is `${variance.keyword.trim()}`, but a `var` both produces and takes it")
                }
            }

            // Promise is covariant; a JsArray is invariant, which keeps the position.
            is KotlinType.Named -> common(t, t.typeArguments.map { projection(it, position) })
            is KotlinType.Reference -> common(
                t,
                t.typeArguments.zip(typeParametersOf(t)).map { [a, p] ->
                    projection(a, if (p.variance == Variance.INVARIANT) position else position.inside(p.variance))
                },
            )

            is KotlinType.Union -> common(t, t.alternatives.map { projection(it, position) })
        }

        /** The projection all [parts] of [t] agree on; `null` if none needs one. */
        private fun common(t: KotlinType, parts: List<Variance?>): Variance? {
            val needed = parts.filterNotNull().toSet()
            check(needed.size <= 1) { "${type(t, typeArgument = true)}: cannot project, it needs both `out` and `in`" }
            return needed.singleOrNull()
        }
    }

    /** The bound of [p]: the IDL definition it names, or `JsAny?`. */
    private fun bound(p: CuratedType.TypeParameter): KotlinType =
        p.bound?.let { KotlinType.Reference(it) } ?: JS_ANY_NULLABLE

    /** The type parameters a generic definition declares (`<out T : Node>`); empty for any other. */
    private fun typeParameters(definition: IdlNamedDefinition): String =
        generics.typeParameters(definition).ifEmpty { return "" }.let { typeParameters(it, variance = true) }

    /** The type parameters of the definition [reference] names; none for a union marker or a factory class. */
    private fun typeParametersOf(reference: KotlinType.Reference): List<CuratedType.TypeParameter> =
        kotlinBackend.definitions[reference.idlName]?.let { generics.typeParameters(it) }.orEmpty()

    /** [parameters] with their bounds, and with their variance on a class (not on a function). */
    private fun typeParameters(parameters: List<CuratedType.TypeParameter>, variance: Boolean): String =
        parameters.joinToString(", ", "<", ">") {
            (if (variance) it.variance.keyword else "") + it.name + " : " + type(bound(it), typeArgument = true)
        }

    private val generics get() = kotlinBackend.lowered.genericTypes

    /**
     * The alternatives of [union] as Kotlin types, by simple name and without nullability (`Double | String`), for the
     * comment after `JsAny`. Only a comment, so nothing is imported for it.
     */
    private fun alternatives(union: KotlinType.Union): String {
        fun name(t: KotlinType): String = when (t) {
            is KotlinType.Named -> t.fqName.substringAfterLast('.') +
                    if (t.typeArguments.isEmpty()) "" else t.typeArguments.joinToString(", ", "<", ">") { name(it) }

            is KotlinType.Reference -> t.idlName +
                    if (t.typeArguments.isEmpty()) {
                        ""
                    } else {
                        t.typeArguments.joinToString(", ", "<", ">") { name(it) }
                    }

            is KotlinType.Union -> alternatives(t)
            is KotlinType.TypeParameter -> t.name
        }
        return union.alternatives.map(::name).distinct().joinToString(" | ")
    }

    /**
     * A callback as a Kotlin function type. [eventType], for an event handler, replaces the type of its first
     * parameter. An optional argument is nullable: the browser calls the function and may leave it out
     * (`img.onerror` gets only the event). Event handler callbacks return `Unit` rather than `any`, as in the legacy API, so a Kotlin lambda
     * whose last expression is not a `JsAny?` can be assigned.
     */
    private fun functionType(callback: IdlCallback, nullable: Boolean, eventType: IdlInterface?): String {
        val parameters = callback.arguments
            .mapIndexed { i, a ->
                when {
                    i == 0 && eventType != null -> type(KotlinType.Reference(eventType.name))
                    // JS calls the callback: an optional argument it does not pass arrives as `undefined`.
                    a.optional -> type(map(a.type, TypePosition.VALUE).withNullable())
                    else -> type(map(a.type, TypePosition.VALUE))
                }
            }

        val returnType = if (callback.name in EVENT_HANDLER_CALLBACKS) {
            "Unit"
        } else {
            type(
                map(
                    callback.returnType,
                    TypePosition.RETURN
                )
            )
        }

        val function = parameters.joinToString(", ", "(", ") -> $returnType")
        return if (nullable) "($function)?" else function
    }

    private fun reference(name: String): String {
        use(kotlinBackend.packageOf[name] ?: error("no package for '$name'"))
        return name
    }

    private fun nullability(t: KotlinType) = if (t.nullable) "?" else ""

    private fun KotlinType.withNullable(): KotlinType = when (this) {
        is KotlinType.Named -> copy(nullable = true)
        is KotlinType.Reference -> copy(nullable = true)
        is KotlinType.Union -> copy(nullable = true)
        is KotlinType.TypeParameter -> copy(nullable = true)
    }

    private fun use(packageName: String) {
        if (packageName != spec.packageName) imports += packageName
    }

    // -------------------------------------------------------------------------------------------------------------
    // Text

    private val docs get() = kotlinBackend.docs

    /** Whether any KDoc in this file is from MDN, so the header must say it is licensed separately. */
    private var hasMdnDocs = false

    /** The KDoc of the next declaration, if there is anything to say: see [kdocLines]. */
    /** Whether the declaration being printed is `@ExperimentalWebApi`: its members then need no mark of their own. */
    private var insideExperimental = false

    private fun memberSupport(owner: Declaration, declaredIn: Declaration, member: IdlMember): Experimental? =
        if (insideExperimental) null else support.ofMember(owner, declaredIn, member)

    private fun annotate(experimental: Experimental?) {
        if (experimental != null) line("@${reference(EXPERIMENTAL_WEB_API)}(${experimental.arguments})")
    }

    private fun kdoc(doc: WebDoc?, extAttrs: List<IdlExtendedAttribute>, experimental: Experimental? = null) {
        val lines = kdocLines(doc, secureContext = extAttrs.has("SecureContext"), indent = indent * 4, experimental)
        if (lines.isEmpty()) return
        if (doc != null) hasMdnDocs = true
        // A documented declaration is set apart from the one before it, unless it opens a block.
        if (!out.endsWith("{\n") && !out.endsWith("\n\n") && out.isNotEmpty()) line()
        lines.forEach(::line)
    }

    private fun line(text: String = "") {
        if (text.isNotEmpty()) repeat(indent) { out.append("    ") }
        out.append(text).append('\n')
    }

    /** [header] `{` [body] `}`; [experimental]: the declaration is `@ExperimentalWebApi`, so its members need no mark. */
    private fun block(header: String, experimental: Experimental? = null, body: () -> Unit) {
        val start = out.length
        line("$header {")
        val bodyStart = out.length
        val outer = insideExperimental
        insideExperimental = outer || experimental != null
        indent++
        body()
        indent--
        insideExperimental = outer
        if (out.length == bodyStart) {
            // Nothing inside: drop the braces.
            out.setLength(start)
            line(header)
        } else {
            // A nested block ends with an empty line; not before the closing brace.
            if (out.endsWith("\n\n")) out.setLength(out.length - 1)
            line("}")
        }
        line()
    }
}

/**
 * Printed on every external interface with a companion (enums, and interfaces with constants). On JS such a companion
 * is a reference to a JS global named after the interface, which enums and mixins do not have, so code that uses the
 * companion as a value (a user's own non-inline `fun RequestMode.Companion.parse(...)`, `with(RequestMode) { … }`)
 * throws `ReferenceError`. Renaming the interface for JS makes the companion `Object`, which always exists; nothing
 * reads members from it, since every value is an inline extension. Wasm ignores it. Verified by `InteropTest`.
 */
private const val JS_NAME_FOR_COMPANION = "@JsName(\"Object\")"

/**
 * Where a type is used, as Kotlin checks variance: [OUT] where a value is produced (a result, a `val`), [IN] where one
 * is taken (an argument), [INVARIANT] where both (a `var`).
 */
internal enum class Position {
    OUT, IN, INVARIANT;

    /**
     * Where a type argument is used, when the type it is an argument of is used here and the argument sits in a slot
     * of variance [slot] (declared, or a projection). It follows the values: an `out` slot (`Promise<out T>`) hands
     * its values in the direction the container goes, so it keeps the position; an `in` slot (`WritableStream<in W>`)
     * takes them against it, so it flips the position; an invariant slot (`JsArray<T>`) does both, so it is invariant.
     *
     * Like multiplying signs, `OUT` being `+` and `IN` being `-`. In `ReadableStream<out R>`, where `R` must be `OUT`:
     *
     * | Member                                   | Here  | Slot              | `R` is at               | Legal |
     * |------------------------------------------|-------|-------------------|-------------------------|-------|
     * | `read(): Promise<R>`                     | `OUT` | `out`             | `OUT.inside(OUT) = OUT` | yes   |
     * | `pipeTo(destination: WritableStream<R>)` | `IN`  | `in`              | `IN.inside(IN) = OUT`   | yes   |
     * | `f(p: Promise<R>)`                       | `IN`  | `out`             | `IN.inside(OUT) = IN`   | no    |
     * | `g(): WritableStream<R>`                 | `OUT` | `in`              | `OUT.inside(IN) = IN`   | no    |
     * | `tee(): JsArray<ReadableStream<R>>`      | `OUT` | invariant         | `INVARIANT`             | no    |
     * | `tee(): JsArray<out ReadableStream<R>>`  | `OUT` | `out` (projected) | `OUT.inside(OUT) = OUT` | yes   |
     *
     * `pipeTo` is legal although `R` is inside an argument: we write our `R`s into the stream it is given, two flips.
     * The last row is how the backend fixes the one before it.
     */
    fun inside(slot: Variance): Position = when {
        this == INVARIANT || slot == Variance.INVARIANT -> INVARIANT
        slot == Variance.OUT -> this
        slot == Variance.IN && this == OUT -> IN
        else -> OUT
    }

    /** Whether a type parameter of variance [variance] may be used here. */
    fun allows(variance: Variance): Boolean = when (variance) {
        Variance.INVARIANT -> true
        Variance.OUT -> this == OUT
        Variance.IN -> this == IN
    }
}
