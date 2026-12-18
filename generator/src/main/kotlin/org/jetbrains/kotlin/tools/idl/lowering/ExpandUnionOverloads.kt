/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.*

/**
 * Port of dukat's `addOverloadsForUnions`. An operation or constructor argument whose type is a union without a
 * [UnionMarker] is replaced by one overload per union member: `send(optional (Document or XMLHttpRequestBodyInit)? body)`
 * becomes `send(Document body)`, `send(Blob body)`, …, and the fallback `send(optional (Document or …)? body)`.
 * Several such arguments give the cartesian product.
 *
 *  - An expanded argument is no longer optional and loses its default, and it is not nullable: the union's
 *    nullability (or an `undefined` member, which is dropped) goes to the fallback alone. With every alternative
 *    nullable, `send(null)` and `Response(null, init)` would be ambiguous; this way `null`, and a nullable value of any
 *    alternative, resolve to the fallback, and a value of one alternative to its own overload, the more specific.
 *  - The fallback keeps the union, which the backend prints as `JsAny? /* Document | Blob | … */`, with its
 *    optionality. It is added for a nullable union, and for an optional one that more arguments follow: Kotlin can
 *    only skip it by its default (`Cache.matchAll(options = …)`, `Response(init = …)`). (`Nothing?`, more specific than
 *    every alternative, would be the precise type for `null`, but Kotlin/Wasm does not allow it in JS interop.)
 *  - Any other optional union gives an overload that ends before it instead, as dukat did. So does a variadic one,
 *    unlike dukat: `append(Node... nodes)` and `append(DOMString... nodes)` alone make `append()` ambiguous in Kotlin
 *    (both candidates are `vararg`), so `append()` is added, and Kotlin prefers it over both (`replaceChildren()`
 *    clears the children).
 *  - The union's type-level extended attributes go to every member, before the member's own.
 *  - An overload equal to an earlier one of the same member (same name and argument types) is dropped, so a union
 *    member that duplicates a declared overload does not clash.
 *
 * Unlike dukat, constructors are expanded too (dukat left them as `JsAny`), and unions with a marker are kept.
 * Unions elsewhere (attributes, return types, dictionary members, type arguments) are not touched.
 */
fun IdlIR.expandUnionOverloads(markers: UnionMarkers): IdlIR {
    fun expandable(type: IdlType) = type is IdlUnionType && markers[type] == null

    /** The overloads for [arguments], expanding the unions from index [from] on. */
    fun expand(arguments: List<IdlArgument>, from: Int = 0): List<List<IdlArgument>> {
        val i = arguments
            .withIndex()
            .indexOfFirst { [index, a] -> index >= from && expandable(a.type) }

        if (i < 0) {
            return listOf(arguments)
        }

        val argument = arguments[i]

        val union = argument.type as IdlUnionType

        val members = union.members
            .filterNot { it is IdlNamedType && it.name == UNDEFINED }

        val nullable = union.nullable || members.size < union.members.size

        val variants = members
            .map { m ->
                val type = m
                    .withExtAttrs(
                        (union.extAttrs + m.extAttrs)
                            .distinct()
                    )

                arguments
                    .toMutableList()
                    .also {
                        it[i] = argument.copy(
                            type = type,
                            optional = false,
                            default = null
                        )
                    }
            }

        val fallback = when {
            // Even when nullable: with a `vararg JsAny?` instead of `append()`, Kotlin cannot pick among the varargs
            // for a call without arguments (there are no parameter types to compare).
            argument.variadic -> listOf(arguments.subList(0, i))

            nullable || (argument.optional && i < arguments.lastIndex) -> listOf(
                arguments
                    .toMutableList()
                    .also {
                        // `(DOMString or undefined)` is just a nullable `DOMString`.
                        val type = members
                            .singleOrNull()
                            ?.withNullable(nullable)
                            ?: union.copy(members = members, nullable = nullable)
                        it[i] = argument.copy(type = type)
                    }
            )

            argument.optional -> listOf(arguments.subList(0, i))

            else -> emptyList()
        }

        return (variants + fallback).flatMap { expand(it, from = i + 1) }
    }

    fun expandMembers(members: List<IdlMember>): List<IdlMember> = members
        .flatMap { m ->
            when (m) {
                is IdlOperation -> expand(m.arguments)
                    .map { m.copy(arguments = it) }

                is IdlConstructor -> expand(m.arguments)
                    .map { m.copy(arguments = it) }

                else -> listOf(m)
            }
        }
        .distinctBy { if (it is IdlOperation || it is IdlConstructor) memberKey(it) else it }

    return IdlIR(
        specs
            .map { spec ->
                spec.copy(
                    definitions = spec
                        .definitions
                        .map { d ->
                            when (d) {
                                is IdlInterface -> d.copy(members = expandMembers(d.members))
                                is IdlNamespace -> d.copy(members = expandMembers(d.members))
                                else -> d
                            }
                        }
                )
            }
    )
}

private const val UNDEFINED = "undefined"
