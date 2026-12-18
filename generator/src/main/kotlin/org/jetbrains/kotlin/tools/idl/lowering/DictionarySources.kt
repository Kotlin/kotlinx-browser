/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.DICTIONARY_SOURCES
import org.jetbrains.kotlin.tools.idl.DictionarySource
import org.jetbrains.kotlin.tools.idl.ir.*

/**
 * A dictionary argument also takes the interface of its [DictionarySource]. An operation or constructor with such
 * arguments gets one more overload, where each of them is the interface: `multiply(other: DOMMatrixReadOnly)` next to
 * `multiply(other: DOMMatrixInit = definedExternally)`. One overload, not one per argument: `DOMQuad`'s four points
 * would make 81 constructors. In a union, also one a sequence or record holds, the interface is one more member, which
 * [expandUnionOverloads] expands as any other (`roundRect(…, radii: DOMPointReadOnly)`). A sequence or record of the
 * dictionary itself keeps it: as a union, its elements would be `JsAny` (`JsArray<out JsAny /* … */>`), a worse type
 * for whoever builds dictionaries.
 *
 * Like [acceptValuesForPromises], only in arguments the browser receives. Dictionary fields keep their type: a
 * dictionary can also be returned.
 *
 * Fails if an entry names no dictionary or no interface, if the interface (or an ancestor) lacks an attribute for a
 * field of the dictionary (or of its ancestors), or if the entry changes no argument.
 *
 * Runs after [resolveTypedefs] and before [UnionMarkers].
 */
fun IdlIR.acceptSourcesForDictionaries(sources: List<DictionarySource> = DICTIONARY_SOURCES): IdlIR {
    if (sources.isEmpty()) return this
    val definitions = specs
        .flatMap { it.definitions }
        .filterIsInstance<IdlNamedDefinition>()
        .associateBy { it.name }
    val problems = mutableListOf<String>()

    fun dictionaries(name: String?): Sequence<IdlDictionary> =
        generateSequence(definitions[name] as? IdlDictionary) { definitions[it.inheritance] as? IdlDictionary }

    fun interfaces(name: String?): Sequence<IdlInterface> =
        generateSequence(definitions[name] as? IdlInterface) { definitions[it.inheritance] as? IdlInterface }

    for (s in sources) {
        if (definitions[s.dictionary] !is IdlDictionary || definitions[s.source] !is IdlInterface) {
            problems += "DICTIONARY_SOURCES: ${s.dictionary} must be a dictionary and ${s.source} an interface"
            continue
        }
        val attributes = interfaces(s.source).flatMap { i -> i.members.filterIsInstance<IdlAttribute>() }
            .map { it.name }
            .toSet()
        val missing = dictionaries(s.dictionary)
            .flatMap { d -> d.members }
            .map { it.name }
            .filterNot { it in attributes }
        if (missing.any()) {
            problems += "DICTIONARY_SOURCES: ${s.source} has no ${missing.joinToString()} of ${s.dictionary}"
        }
    }
    check(problems.isEmpty()) { problems.joinToString("\n") }

    val sourceOf = sources.associate { it.dictionary to it.source }
    val used = mutableSetOf<String>()

    fun source(type: IdlType): String? = (type as? IdlNamedType)?.let { sourceOf[it.name] }?.also { used += type.name }

    // In a union, also one a sequence or record holds, the source is one more member: `(double or DOMPointInit)` →
    // `(double or DOMPointInit or DOMPointReadOnly)`. A bare dictionary element (`sequence<DOMPointInit>`) is kept.
    fun accept(type: IdlType): IdlType = when (type) {
        is IdlNamedType -> type

        is IdlUnionType -> type.copy(
            members = type.members.flatMap { m ->
                listOf(accept(m)) + listOfNotNull(source(m)?.let(::IdlNamedType))
            }.distinct()
        )

        is IdlGenericType -> when (type.generic) {
            "sequence", "record" -> type.copy(arguments = type.arguments.dropLast(1) + accept(type.arguments.last()))
            else -> type
        }
    }

    // A dictionary argument: one more overload, with every such argument the source. Required, or a call without
    // them (`multiply()`) would match both; not nullable, or `null` would.
    fun sourced(arguments: List<IdlArgument>): List<IdlArgument>? =
        arguments.takeIf { it.any { a -> source(a.type) != null } }
            ?.map { a ->
                when (val source = source(a.type)) {
                    null -> a
                    else -> a.copy(type = IdlNamedType(source), optional = false, default = null)
                }
            }

    fun accept(arguments: List<IdlArgument>): List<List<IdlArgument>> =
        listOfNotNull(arguments, sourced(arguments))
            .map { overload -> overload.map { it.copy(type = accept(it.type)) } }

    fun accept(members: List<IdlMember>) = members.flatMap { m ->
        when (m) {
            is IdlOperation -> accept(m.arguments).map { m.copy(arguments = it) }
            is IdlConstructor -> accept(m.arguments).map { m.copy(arguments = it) }
            else -> listOf(m)
        }
    }

    val result = IdlIR(
        specs.map { spec ->
            spec.copy(
                definitions = spec.definitions.map { d ->
                    when {
                        d is IdlInterface && d.kind != IdlInterfaceKind.CALLBACK_INTERFACE ->
                            d.copy(members = accept(d.members))

                        d is IdlNamespace -> d.copy(members = accept(d.members))
                        else -> d
                    }
                }
            )
        }
    )
    val unused = sources.map { it.dictionary }.filterNot { it in used }
    check(unused.isEmpty()) { "DICTIONARY_SOURCES: no argument takes ${unused.joinToString()}; remove the entries" }
    return result
}
