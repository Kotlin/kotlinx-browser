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
    private val typeParameters: Map<String, List<TypeParameter>>,
    private val members: Map<Pair<String, String>, IdlType>,
    private val constructorArguments: Map<Pair<String, String>, IdlType>,
    private val parents: Map<String, IdlGenericType>,
    /** The parent interface of each interface, to find the type arguments a subclass gives a generic ancestor. */
    private val inheritance: Map<String, String>,
) {
    /** The type parameters [definition] declares; empty if it is not generic. */
    fun typeParameters(definition: String): List<TypeParameter> = typeParameters[definition].orEmpty()

    /** The type of the attribute, dictionary field or operation result [member] of [owner], instead of [type]. */
    fun member(owner: String, member: String, type: IdlType): IdlType =
        members[owner to member]?.keepingNullability(type) ?: type

    /**
     * As [member], for a member of [declaredIn] printed in [owner] (an override, or a member re-declared there):
     * [declaredIn]'s type parameters become the type arguments [owner] gives it through its parents, or their bounds.
     * `HTMLCollection.namedItem` in `HTMLOptionsCollection : HTMLCollection<HTMLOptionElement>` returns
     * `HTMLOptionElement?`, not `T?`.
     */
    fun inherited(owner: String, declaredIn: String, member: String, type: IdlType): IdlType {
        val result = member(declaredIn, member, type)
        val parameters = typeParameters[declaredIn]
        if (owner == declaredIn || parameters == null) return result
        val arguments = argumentsOf(owner, declaredIn) ?: parameters.map { IdlNamedType(it.bound ?: "any") }
        return result.substitute(parameters.map { it.name }.zip(arguments).toMap())
    }

    /** The type arguments [owner] gives its ancestor [ancestor] through a curated parent, if any. */
    private fun argumentsOf(owner: String, ancestor: String): List<IdlType>? {
        var current = owner
        while (current != ancestor) {
            parents[current]?.takeIf { it.generic == ancestor }?.let { return it.arguments }
            current = inheritance[current] ?: return null
        }
        return null
    }

    /** The type of the constructor argument [argument] of [owner], instead of [type]. */
    fun constructorArgument(owner: String, argument: String, type: IdlType): IdlType =
        constructorArguments[owner to argument]?.keepingNullability(type) ?: type

    /** The parent of [owner] with its type arguments (`IDBRequest<IDBDatabase>`), if it has curated ones. */
    fun parent(owner: String): IdlGenericType? = parents[owner]

    /** The curated facts about [definition], for the lowered golden. */
    fun render(definition: String): List<String> = buildList {
        typeParameters[definition]?.let { add("type parameters: ${it.joinToString(", ")}") }
        parents[definition]?.let { add("parent: ${it.generic}<${it.arguments.joinToString(", ") { a -> a.render() }}>") }
        members.filterKeys { it.first == definition }.forEach { [key, type] -> add("${key.second}: ${type.render()}") }
        constructorArguments.filterKeys { it.first == definition }
            .forEach { [key, type] -> add("constructor(${key.second}): ${type.render()}") }
    }

    companion object {
        /**
         * Checks [generics] against [ir]: a definition, member, constructor argument or parent that is not there, and
         * a type that does not change, fail the build.
         */
        fun of(ir: IdlIR, generics: List<GenericDefinition> = GENERICS): GenericTypes {
            val problems = mutableListOf<String>()
            val definitions = ir.definitions.filterIsInstance<IdlNamedDefinition>().associateBy { it.name }
            val members = mutableMapOf<Pair<String, String>, IdlType>()
            val constructorArguments = mutableMapOf<Pair<String, String>, IdlType>()
            val parents = mutableMapOf<String, IdlGenericType>()

            fun check(where: String, current: List<IdlType>, type: IdlType) = when {
                current.isEmpty() -> problems += "$where matches nothing; remove it from GENERICS"
                current.all { type.keepingNullability(it) == it } ->
                    problems += "$where is already ${type.render()}; remove it from GENERICS"
                else -> {}
            }

            for (g in generics) {
                val owner = definitions[g.name]
                if (owner == null) {
                    problems += "GENERICS: ${g.name} is not a definition"
                    continue
                }
                for ((name, curated) in g.members) {
                    val type = curated.toIdl()
                    members[g.name to name] = type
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
                    check("${g.name}.$name", current, type)
                }
                for ((name, curated) in g.constructorArguments) {
                    val type = curated.toIdl()
                    constructorArguments[g.name to name] = type
                    val current = (owner as? IdlInterface)?.members.orEmpty()
                        .filterIsInstance<IdlConstructor>()
                        .flatMap { c -> c.arguments.filter { it.name == name }.map { it.type } }
                    check("${g.name}.constructor($name)", current, type)
                }
                g.parent?.let { parent ->
                    if (owner !is IdlInterface || owner.inheritance != parent.definition.name) {
                        problems += "${g.name} does not inherit from ${parent.definition.name}; fix GENERICS"
                    } else {
                        parents[g.name] = parent.toIdl() as IdlGenericType
                    }
                }
            }
            if (problems.isNotEmpty()) throw LoweringException(problems)
            val typeParameters = generics.filter { it.typeParameters.isNotEmpty() }
                .associate { g -> g.name to g.typeParameters }
            val inheritance = ir.definitions.filterIsInstance<IdlInterface>()
                .mapNotNull { i -> i.inheritance?.let { i.name to it } }.toMap()
            return GenericTypes(typeParameters, members, constructorArguments, parents, inheritance)
        }
    }
}

private fun CuratedType.toIdl(): IdlType = when (this) {
    is CuratedType.Idl -> parseCuratedType(text)
    is TypeParameter -> IdlNamedType(name)
    is CuratedType.Applied -> IdlGenericType(definition.name, arguments.map { it.toIdl() })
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
