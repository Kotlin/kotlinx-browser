/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.*

/**
 * A `Promise<T>` argument also takes a `T`: `Promise<T>` becomes `(T or Promise<T>)` in the arguments of operations
 * and constructors.
 *
 * Web IDL converts any JS value to a `Promise<T>` by resolving a new promise with it, so `respondWith(response)` and
 * `new ClipboardItem({"image/png": blob})` are valid calls. [expandUnionOverloads] then gives `respondWith(Response)`
 * next to `respondWith(Promise<Response>)`; inside a type argument the union is `JsAny`, so `ClipboardItem` takes a
 * `JsRecord<JsAny>` (a string, a `Blob` or a promise of one).
 *
 *  - The conversion also applies to what a sequence or record argument holds, so their element types are rewritten
 *    too; the `T` of a promise is not: what a promise resolves to is not converted again.
 *  - `Promise<any>` becomes `any`, which already includes a promise (Web IDL does not allow `any` in a union).
 *  - Only arguments the browser receives: callback interfaces and callbacks are called by the browser, which passes
 *    their arguments. Dictionaries are left as they are, since a dictionary can also be returned
 *    (`NavigationResult`), where a promise is a promise.
 *
 * Runs after [resolveTypedefs], so `ClipboardItemData` is the promise itself, and before [UnionMarkers].
 */
fun IdlIR.acceptValuesForPromises(): IdlIR {
    fun accept(type: IdlType): IdlType = when (type) {
        is IdlNamedType -> type

        is IdlUnionType -> type.copy(
            members = type.members.flatMap { m ->
                val accepted = accept(m)
                // A promise in a union adds its value type as a member: `(A or Promise<B>)` → `(A or B or Promise<B>)`.
                if (m is IdlGenericType && m.generic == PROMISE && accepted is IdlUnionType) {
                    accepted.members
                } else {
                    listOf(accepted)
                }
            }.distinct()
        )

        is IdlGenericType -> when (type.generic) {
            PROMISE -> {
                val value = type.arguments.single()

                when {
                    // `any` includes `null` too.
                    value is IdlNamedType && value.name == ANY -> value

                    else -> IdlUnionType(
                        members = (if (value is IdlUnionType) value.members else listOf(value)) + type.copy(nullable = false),
                        nullable = type.nullable,
                    )
                }
            }

            "sequence", "record" -> type.copy(
                arguments = type.arguments.dropLast(1) + accept(type.arguments.last())
            )

            else -> type
        }
    }

    fun accept(arguments: List<IdlArgument>) = arguments.map { it.copy(type = accept(it.type)) }

    fun accept(members: List<IdlMember>) = members.map { m ->
        when (m) {
            is IdlOperation -> m.copy(arguments = accept(m.arguments))
            is IdlConstructor -> m.copy(arguments = accept(m.arguments))
            else -> m
        }
    }

    return IdlIR(
        specs.map { spec ->
            spec.copy(
                definitions = spec.definitions.map { d ->
                    when {
                        d is IdlInterface && d.kind != IdlInterfaceKind.CALLBACK_INTERFACE -> d.copy(members = accept(d.members))
                        d is IdlNamespace -> d.copy(members = accept(d.members))
                        else -> d
                    }
                }
            )
        }
    )
}

private const val PROMISE = "Promise"
private const val ANY = "any"
