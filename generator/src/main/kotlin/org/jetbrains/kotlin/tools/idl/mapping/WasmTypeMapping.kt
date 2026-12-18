/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.mapping

import org.jetbrains.kotlin.tools.idl.GENERIC_TYPE_PARAMETERS
import org.jetbrains.kotlin.tools.idl.TYPE_PARAMETER_NAMES
import org.jetbrains.kotlin.tools.idl.ir.IdlGenericType
import org.jetbrains.kotlin.tools.idl.ir.IdlNamedType
import org.jetbrains.kotlin.tools.idl.ir.IdlType
import org.jetbrains.kotlin.tools.idl.ir.IdlUnionType
import org.jetbrains.kotlin.tools.idl.surface.Builtins

/** A Kotlin type as the Kotlin/Wasm backend will print it. */
sealed interface KotlinType {
    val nullable: Boolean

    /** A concrete Kotlin type with a fully-qualified name, e.g. `kotlin.js.JsArray<kotlin.js.JsString>`. */
    data class Named(
        val fqName: String,
        val typeArguments: List<KotlinType> = emptyList(),
        override val nullable: Boolean = false,
    ) : KotlinType

    /**
     * A reference to an IDL definition (interface, dictionary, enum, callback, typedef). Its Kotlin package and shape
     * are decided by the backend once lowerings have resolved typedefs, mixins and partials.
     */
    data class Reference(
        val idlName: String,
        override val nullable: Boolean = false,
        /** The type arguments of a generic definition (see `GENERICS`); empty means `JsAny?` for each. */
        val typeArguments: List<KotlinType> = emptyList(),
    ) : KotlinType

    /** A type parameter of a generic definition (`T` in `IDBRequest<out T>`), bounded by `JsAny?`. */
    data class TypeParameter(val name: String, override val nullable: Boolean = false) : KotlinType

    /**
     * A Web IDL union. In an argument, the lowerings expand it into overloads; anywhere else (an attribute, a result, a
     * type argument) the backend prints it as `JsAny`, with its alternatives in a comment.
     */
    data class Union(val alternatives: List<KotlinType>, override val nullable: Boolean = false) : KotlinType
}

/**
 * Where a type occurs. Kotlin/Wasm interop allows Kotlin primitives and `String` in signatures, but type arguments of
 * external generics (`JsArray<T>`, `Promise<T>`) are bounded by `JsAny?`, so the same IDL type maps differently.
 */
enum class TypePosition {
    /** Attribute, argument, dictionary member, constant. */
    VALUE,

    /** Operation/callback return type: additionally allows `undefined` → `Unit`. */
    RETURN,

    /** Type argument of a generic: must be a `JsAny?` subtype. */
    TYPE_ARGUMENT,
}

class UnmappableTypeException(message: String) : IllegalArgumentException(message)

/**
 * The Web IDL → Kotlin/Wasm type mapping. This is part of the generator's contract: the backend must not
 * post-process its result (no `ReplaceDynamics`-style passes), and `dynamic` cannot appear in it.
 *
 * | Web IDL                                   | VALUE / RETURN      | TYPE_ARGUMENT        |
 * |-------------------------------------------|---------------------|----------------------|
 * | `undefined`                               | `Unit` (RETURN only)| `JsAny?`             |
 * | `any`                                     | `JsAny?`            | `JsAny?`             |
 * | `object`, `DOMError`                      | `JsAny`             | `JsAny`              |
 * | `record<K, V>` (`K` is a string type)     | `JsRecord<V>` (`org.w3c.dom`, hand-written) | same |
 * | `boolean`                                 | `Boolean`           | `JsBoolean`          |
 * | `byte`, `octet`                           | `Byte`              | `JsNumber`           |
 * | `short`, `unsigned short`                 | `Short`             | `JsNumber`           |
 * | `long`, `unsigned long`                   | `Int`               | `JsNumber`           |
 * | `long long`, `unsigned long long`         | `Double`            | `JsNumber`           |
 * | `float`, `unrestricted float`             | `Float`             | `JsNumber`           |
 * | `double`, `unrestricted double`           | `Double`            | `JsNumber`           |
 * | `bigint`                                  | `JsBigInt`          | `JsBigInt`           |
 * | `DOMString`, `USVString`, `ByteString`, `CSSOMString` | `String` | `JsString`          |
 * | `sequence<T>`, `FrozenArray<T>`, `ObservableArray<T>` | `JsArray<T>` | same             |
 * | `Promise<T>`                              | `Promise<T>`        | same                 |
 * | `async_sequence<T>`                       | `JsAny`             | `JsAny`              |
 * | `ArrayBuffer`, `ArrayBufferView`, `DataView`, typed arrays | `kotlinx.browser.typedarrays.*` | same |
 * | `BufferSource`, `AllowSharedBufferSource` | `kotlinx.browser.typedarrays.BufferDataSource` | same |
 * | union                                     | [KotlinType.Union]  | [KotlinType.Union] of type arguments |
 * | `(undefined or T)`                        | `T?`                | `T?`                 |
 * | `WindowProxy`                              | `Window` reference  | same                 |
 * | union named by `unionName` (a marker)     | [KotlinType.Reference] to it | same        |
 * | a generic definition of `GENERICS` with type arguments | [KotlinType.Reference] with them | same |
 * | a type parameter of one (`T`)             | [KotlinType.TypeParameter] | same             |
 * | any other name                            | [KotlinType.Reference] | same              |
 *
 * `long long` deliberately maps to `Double`, not `JsBigInt`: per the Web IDL ECMAScript binding, `long long` and
 * `unsigned long long` values are JS Numbers (e.g. `Blob.size`). Only the IDL `bigint` type is a JS BigInt.
 * `Double` is exact up to 2^53, which is all a JS Number can carry anyway; Kotlin `Long` would be wrong too, because
 * Kotlin/Wasm marshals `Long` as BigInt.
 */
object WasmTypeMapping {

    /**
     * [unionName] names the unions that are Kotlin types of their own (the union markers of the lowered IR); such a
     * union maps to a reference to that name, in any position.
     */
    fun map(
        type: IdlType,
        position: TypePosition,
        unionName: (IdlUnionType) -> String? = { null },
    ): KotlinType = when (type) {
        is IdlNamedType -> mapNamed(type, position)
        is IdlGenericType -> mapGeneric(type, position, unionName)
        is IdlUnionType -> mapUnion(type, position, unionName)
    }

    /** `undefined` inside a union (`(undefined or CSSStyleValue)`) reads as "absent" and becomes nullability. */
    private fun mapUnion(
        type: IdlUnionType,
        position: TypePosition,
        unionName: (IdlUnionType) -> String?
    ): KotlinType {

        unionName(type)?.let { return KotlinType.Reference(it, type.nullable) }

        val [undefined, members] = type.members
            .partition { it is IdlNamedType && it.name == "undefined" }

        val nullable = type.nullable || undefined.isNotEmpty()

        return when {
            members.size == 1 -> map(members.single(), position, unionName)
                .withNullability(nullable || members.single().nullable)

            // A union inside a generic cannot become an overload set: the backend prints it as `JsAny`, with its
            // alternatives, as type arguments, in a comment (`JsArray<JsAny /* JsNumber | DOMPointInit */>`).
            position == TypePosition.TYPE_ARGUMENT ->
                KotlinType.Union(
                    members.map { map(it, TypePosition.TYPE_ARGUMENT, unionName) },
                    nullable = nullable || members.any { it.nullable }
                )

            else -> KotlinType.Union(
                members.map { map(it, TypePosition.VALUE, unionName) },
                nullable
            )
        }
    }

    private fun KotlinType.withNullability(nullable: Boolean): KotlinType = when (this) {
        is KotlinType.Named -> copy(nullable = nullable)
        is KotlinType.Reference -> copy(nullable = nullable)
        is KotlinType.Union -> copy(nullable = nullable)
        is KotlinType.TypeParameter -> copy(nullable = nullable)
    }

    private fun mapNamed(type: IdlNamedType, position: TypePosition): KotlinType {
        val name = type.name
        val typeArgument = position == TypePosition.TYPE_ARGUMENT
        fun named(fqName: String, nullable: Boolean = type.nullable) = KotlinType.Named(fqName, nullable = nullable)

        return when (name) {
            "undefined" -> when (position) {
                TypePosition.RETURN -> named("kotlin.Unit", nullable = false)
                TypePosition.TYPE_ARGUMENT -> named(JS_ANY, nullable = true)
                TypePosition.VALUE -> throw UnmappableTypeException("'undefined' is only valid as a return type or type argument")
            }

            "any" -> named(JS_ANY, nullable = true)
            "object", "DOMError" -> named(JS_ANY)
            "boolean" -> named(if (typeArgument) "kotlin.js.JsBoolean" else "kotlin.Boolean")
            "bigint" -> named("kotlin.js.JsBigInt")
            in STRING_TYPES -> named(if (typeArgument) "kotlin.js.JsString" else "kotlin.String")
            in NUMERIC_TYPES -> named(if (typeArgument) "kotlin.js.JsNumber" else NUMERIC_TYPES.getValue(name))
            in BUFFER_TYPES -> named(BUFFER_TYPES.getValue(name))
            in Builtins.ALIASES -> KotlinType.Reference(Builtins.ALIASES.getValue(name), type.nullable)
            in TYPE_PARAMETER_NAMES -> KotlinType.TypeParameter(name, type.nullable)
            else -> KotlinType.Reference(name, type.nullable)
        }
    }

    private fun mapGeneric(
        type: IdlGenericType,
        position: TypePosition,
        unionName: (IdlUnionType) -> String?
    ): KotlinType {
        fun arg(i: Int) = map(type.arguments[i], TypePosition.TYPE_ARGUMENT, unionName)
        return when (type.generic) {
            "sequence", "FrozenArray", "ObservableArray" ->
                KotlinType.Named("kotlin.js.JsArray", listOf(arg(0)), type.nullable)

            "Promise" -> KotlinType.Named("kotlin.js.Promise", listOf(arg(0)), type.nullable)
            "record" -> {
                val key = type.arguments[0]
                if (key !is IdlNamedType || key.name !in STRING_TYPES) {
                    throw UnmappableTypeException("record keys are strings in Web IDL, not '$key'")
                }
                KotlinType.Named(JS_RECORD, listOf(arg(1)), type.nullable)
            }

            "async_sequence" -> KotlinType.Named(JS_ANY, nullable = type.nullable)
            in GENERIC_TYPE_PARAMETERS -> {
                val expected = GENERIC_TYPE_PARAMETERS.getValue(type.generic).size
                if (type.arguments.size != expected) {
                    throw UnmappableTypeException("'${type.generic}' takes $expected type arguments, not ${type.arguments.size}")
                }
                KotlinType.Reference(type.generic, type.nullable, type.arguments.indices.map(::arg))
            }
            else -> throw UnmappableTypeException("unknown generic type '${type.generic}' in position $position")
        }
    }

    private const val JS_ANY = "kotlin.js.JsAny"

    /** Hand-written next to `JsObjects.kt`: an object literal used as a map, built with `jsRecordOf`. */
    const val JS_RECORD = "org.w3c.dom.JsRecord"

    val STRING_TYPES: Set<String> = setOf("DOMString", "USVString", "ByteString", "CSSOMString")

    val NUMERIC_TYPES: Map<String, String> = mapOf(
        "byte" to "kotlin.Byte",
        "octet" to "kotlin.Byte",
        "short" to "kotlin.Short",
        "unsigned short" to "kotlin.Short",
        "long" to "kotlin.Int",
        "unsigned long" to "kotlin.Int",
        "long long" to "kotlin.Double",
        "unsigned long long" to "kotlin.Double",
        "float" to "kotlin.Float",
        "unrestricted float" to "kotlin.Float",
        "double" to "kotlin.Double",
        "unrestricted double" to "kotlin.Double",
    )

    val BUFFER_TYPES: Map<String, String> = listOf(
        "ArrayBuffer", "ArrayBufferView", "DataView",
        "Int8Array", "Int16Array", "Int32Array",
        "Uint8Array", "Uint16Array", "Uint32Array", "Uint8ClampedArray",
        "Float32Array", "Float64Array",
    ).associateWith { "kotlinx.browser.typedarrays.$it" } + mapOf(
        "BufferSource" to "kotlinx.browser.typedarrays.BufferDataSource",
        "AllowSharedBufferSource" to "kotlinx.browser.typedarrays.BufferDataSource",
    )
}
