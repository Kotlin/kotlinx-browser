/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.CuratedType
import org.jetbrains.kotlin.tools.idl.GENERICS
import org.jetbrains.kotlin.tools.idl.GenericDefinition
import org.jetbrains.kotlin.tools.idl.TypeParameter
import org.jetbrains.kotlin.tools.idl.ir.*

/**
 * The Kotlin type parameters Web IDL does not have, as a table beside the IR (like [EventHandlerTypes]): the IR stays
 * plain IDL, and the backend asks this for the types it prints. Built from [GENERICS], whose types become IDL types
 * the type mapping understands: a generic definition with type arguments is an [IdlGenericType]
 * (`IDBRequest<unsigned long>`), a type parameter an [IdlNamedType] (`T`).
 */
class GenericTypes private constructor(
    /** The curated definitions by name. */
    private val definitions: Map<String, GenericDefinition>,
    /** The parent interface of each interface, to find the type arguments a subclass gives a generic ancestor. */
    private val inheritance: Map<String, String>,
) {
    /** The type parameters [definition] declares; empty if it is not generic. */
    fun typeParameters(definition: String): List<TypeParameter> = definitions[definition]?.typeParameters.orEmpty()

    /** The type parameters the operation [operation] of [owner] declares itself (`pipeThrough<T>`). */
    fun typeParameters(owner: String, operation: String): List<TypeParameter> =
        definitions[owner]?.operations?.get(operation)?.typeParameters.orEmpty()

    /** The type of the attribute, dictionary field or operation result [member] of [owner], instead of [type]. */
    fun member(owner: String, member: String, type: IdlType): IdlType =
        curated(definitions[owner]?.members?.get(member), type)

    /**
     * As [member], for a member of [declaredIn] printed in [owner] (an override, or a member re-declared there):
     * [declaredIn]'s type parameters become the type arguments [owner] gives it through its supertypes, or their
     * bounds. `HTMLCollection.namedItem` in `HTMLOptionsCollection : HTMLCollection<HTMLOptionElement>` returns
     * `HTMLOptionElement?`, not `T?`.
     */
    fun inherited(owner: String, declaredIn: String, member: String, type: IdlType): IdlType =
        substituted(owner, declaredIn, member(declaredIn, member, type))

    /**
     * The type of the argument [argument] of the operation [operation], as [inherited]: the operation of a generic
     * mixin is printed in each class that includes it.
     */
    fun argument(owner: String, declaredIn: String, operation: String, argument: String, type: IdlType): IdlType =
        substituted(owner, declaredIn, curated(definitions[declaredIn]?.operations?.get(operation)?.arguments?.get(argument), type))

    /** The type of the constructor argument [argument] of [owner], instead of [type]. */
    fun constructorArgument(owner: String, argument: String, type: IdlType): IdlType =
        curated(definitions[owner]?.constructorArguments?.get(argument), type)

    /** The generic supertypes of [owner] with their type arguments: its parent (`IDBRequest<IDBDatabase>`), then mixins. */
    fun supertypes(owner: String): List<IdlGenericType> = definitions[owner]?.let { d ->
        buildList {
            addAll(listOfNotNull(d.parent))
            addAll(d.includes)
            addAll(d.implements)
        }.map { it.toIdl() as IdlGenericType }
    }.orEmpty()

    /** The mixins [owner] implements although the IDL does not include them, see [GenericDefinition.implements]. */
    fun implements(owner: String): List<String> = definitions[owner]?.implements.orEmpty().map { it.definition.name }

    /** [curated], nullable if [type] is, or [type] if nothing is curated. */
    private fun curated(curated: CuratedType?, type: IdlType): IdlType = curated?.toIdl()?.keepingNullability(type) ?: type

    private fun substituted(owner: String, declaredIn: String, type: IdlType): IdlType {
        val parameters = definitions[declaredIn]?.typeParameters.orEmpty()
        if (owner == declaredIn || parameters.isEmpty()) return type
        val arguments = argumentsOf(owner, declaredIn) ?: parameters.map { IdlNamedType(it.bound ?: "any") }
        return type.substitute(parameters.map { it.name }.zip(arguments).toMap())
    }

    /** The type arguments [owner] gives its ancestor [ancestor] through a curated supertype, if any. */
    private fun argumentsOf(owner: String, ancestor: String): List<IdlType>? {
        var current = owner
        while (current != ancestor) {
            supertypes(current).firstOrNull { it.generic == ancestor }?.let { return it.arguments }
            current = inheritance[current] ?: return null
        }
        return null
    }

    /** The curated facts about [definition], for the lowered golden. */
    fun render(definition: String): List<String> = buildList {
        val d = definitions[definition] ?: return@buildList
        if (d.typeParameters.isNotEmpty()) add("type parameters: ${d.typeParameters.joinToString(", ")}")
        fun supertype(how: String, type: CuratedType.Applied) =
            add("$how: ${type.definition.name}<${type.arguments.joinToString(", ") { it.toIdl().render() }}>")
        d.parent?.let { supertype("parent", it) }
        d.includes.forEach { supertype("includes", it) }
        d.implements.forEach { supertype("implements", it) }
        for ([name, type] in d.members) {
            val own = d.operations[name]?.typeParameters.orEmpty()
            add((if (own.isEmpty()) "" else own.joinToString(", ", "<", "> ")) + "$name: ${type.toIdl().render()}")
        }
        for ([name, operation] in d.operations) {
            operation.arguments.forEach { (argument, type) -> add("$name($argument): ${type.toIdl().render()}") }
        }
        d.constructorArguments.forEach { (argument, type) -> add("constructor($argument): ${type.toIdl().render()}") }
    }

    companion object {
        /**
         * Checks [generics] against [ir]: a definition, member, argument or supertype that is not there, and a type
         * that does not change, fail the build.
         */
        fun of(ir: IdlIR, generics: List<GenericDefinition> = GENERICS): GenericTypes {
            val problems = mutableListOf<String>()
            val definitions = ir.definitions.filterIsInstance<IdlNamedDefinition>().associateBy { it.name }
            val includes = ir.definitions.filterIsInstance<IdlIncludes>().map { it.target to it.mixin }.toSet()

            fun check(where: String, current: List<IdlType>, curated: CuratedType) {
                val type = curated.toIdl()
                when {
                    current.isEmpty() -> problems += "$where matches nothing; remove it from GENERICS"
                    current.all { type.keepingNullability(it) == it } ->
                        problems += "$where is already ${type.render()}; remove it from GENERICS"
                }
            }

            generics.groupBy { it.name }.filterValues { it.size > 1 }
                .forEach { [name, _] -> problems += "GENERICS: $name is given twice; merge the entries" }
            for (g in generics) {
                val owner = definitions[g.name]
                if (owner == null) {
                    problems += "GENERICS: ${g.name} is not a definition"
                    continue
                }
                val interfaceMembers = (owner as? IdlInterface)?.members.orEmpty()
                val operations = interfaceMembers.filterIsInstance<IdlOperation>()
                for ([name, curated] in g.members) {
                    val current = when (owner) {
                        is IdlInterface -> owner.members.mapNotNull {
                            when {
                                it is IdlAttribute && it.name == name -> it.type
                                it is IdlOperation && it.name == name -> it.returnType
                                else -> null
                            }
                        }

                        is IdlDictionary -> owner.members.filter { it.name == name }.map { it.type }
                        else -> emptyList()
                    }
                    check("${g.name}.$name", current, curated)
                }
                for ([name, operation] in g.operations) {
                    val overloads = operations.filter { it.name == name }
                    if (overloads.isEmpty()) problems += "${g.name}.$name is not an operation; fix GENERICS"
                    for ([argument, curated] in operation.arguments) {
                        val current = overloads.flatMap { o -> o.arguments.filter { it.name == argument }.map { it.type } }
                        check("${g.name}.$name($argument)", current, curated)
                    }
                }
                for ([argument, curated] in g.constructorArguments) {
                    val current = interfaceMembers.filterIsInstance<IdlConstructor>()
                        .flatMap { c -> c.arguments.filter { it.name == argument }.map { it.type } }
                    check("${g.name}.constructor($argument)", current, curated)
                }
                g.parent?.let { parent ->
                    if (owner !is IdlInterface || owner.inheritance != parent.definition.name) {
                        problems += "${g.name} does not inherit from ${parent.definition.name}; fix GENERICS"
                    }
                }
                for (mixin in g.includes) {
                    if (g.name to mixin.definition.name !in includes) {
                        problems += "${g.name} does not include ${mixin.definition.name}; fix GENERICS"
                    }
                }
                for (mixin in g.implements) {
                    val name = mixin.definition.name
                    when {
                        owner !is IdlDictionary && (owner !is IdlInterface || owner.kind != IdlInterfaceKind.INTERFACE) ->
                            problems += "${g.name} is not an interface or a dictionary; fix GENERICS"
                        (definitions[name] as? IdlInterface)?.kind != IdlInterfaceKind.MIXIN ->
                            problems += "${g.name} implements $name, which is not a mixin; fix GENERICS"
                        g.name to name in includes -> problems += "${g.name} includes $name already; use includes()"
                    }
                }
            }
            if (problems.isNotEmpty()) throw LoweringException(problems)
            val inheritance = ir.definitions.filterIsInstance<IdlInterface>()
                .mapNotNull { i -> i.inheritance?.let { i.name to it } }.toMap()
            return GenericTypes(generics.associateBy { it.name }, inheritance)
        }
    }
}

private fun CuratedType.toIdl(): IdlType = when (this) {
    is CuratedType.Idl -> parseCuratedType(text)
    is TypeParameter -> IdlNamedType(name)
    is CuratedType.Applied -> IdlGenericType(definition.name, arguments.map { it.toIdl() })
    is CuratedType.IdlGeneric -> IdlGenericType(name, arguments.map { it.toIdl() })
}

/** [this] with each type parameter named in [arguments] replaced, keeping the nullability written at the use. */
private fun IdlType.substitute(arguments: Map<String, IdlType>): IdlType = when (this) {
    is IdlNamedType -> arguments[name]?.keepingNullability(this) ?: this
    is IdlGenericType -> copy(arguments = this.arguments.map { it.substitute(arguments) })
    is IdlUnionType -> copy(members = members.map { it.substitute(arguments) })
}

/** This curated type, nullable if [original] is, with [original]'s type-level extended attributes. */
private fun IdlType.keepingNullability(original: IdlType): IdlType = when (this) {
    is IdlNamedType -> copy(nullable = nullable || original.nullable, extAttrs = original.extAttrs)
    is IdlGenericType -> copy(nullable = nullable || original.nullable, extAttrs = original.extAttrs)
    is IdlUnionType -> this
}

/**
 * Plain Web IDL as [CuratedType.Idl] spells it: a name (with spaces, `unsigned long`), optionally with type arguments
 * (`sequence<any>`) and a trailing `?`. A name with arguments is an [IdlGenericType].
 */
fun parseCuratedType(text: String): IdlType {
    var i = 0
    fun parse(): IdlType {
        val start = i
        while (i < text.length && text[i] !in "<>,?") i++
        val name = text.substring(start, i).trim()
        require(name.isNotEmpty()) { "'$text': a type name is missing at $start" }
        val arguments = mutableListOf<IdlType>()
        if (i < text.length && text[i] == '<') {
            do {
                i++
                arguments += parse()
            } while (i < text.length && text[i] == ',')
            require(i < text.length && text[i] == '>') { "'$text': '>' expected at $i" }
            i++
        }
        val nullable = i < text.length && text[i] == '?'
        if (nullable) i++
        while (i < text.length && text[i] == ' ') i++
        return if (arguments.isEmpty()) {
            IdlNamedType(name, nullable)
        } else {
            IdlGenericType(name, arguments, nullable)
        }
    }
    return parse().also { require(i == text.length) { "'$text': unexpected '${text.substring(i)}'" } }
}
