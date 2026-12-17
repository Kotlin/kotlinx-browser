/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl

/**
 * The model of [GENERICS]: Kotlin type parameters, which Web IDL does not have, and the members that use them.
 *
 * A [GenericDefinition] names an IDL definition, the type parameters it gets (none for one that only uses those of
 * others, see [members]) and the types of its members that change. Any other reference to a generic definition gets
 * `JsAny?` for each type parameter, as Kotlin has no default type arguments.
 */
class GenericDefinition(
    val name: String,
    vararg typeParameters: TypeParameter,
    val reason: String,
    block: GenericMembers.(typeParameters: List<TypeParameter>) -> Unit = {},
) {
    val typeParameters: List<TypeParameter> = typeParameters.toList()

    private val built = GenericMembers().apply { block(this@GenericDefinition.typeParameters) }

    /** Attributes, dictionary fields and operations (their result, every overload) by name. */
    val members: Map<String, CuratedType> get() = built.members

    /** Arguments of the constructors by name. */
    val constructorArguments: Map<String, CuratedType> get() = built.constructorArguments

    /** The parent interface with its type arguments, if it is a generic definition. */
    val parent: CuratedType.Applied? get() = built.parent

    /** This definition with [arguments] for its type parameters: `IDBRequest<unsigned long>`. */
    fun of(vararg arguments: CuratedType): CuratedType.Applied {
        require(arguments.size == typeParameters.size) {
            "$name takes ${typeParameters.size} type arguments, not ${arguments.size}"
        }
        return CuratedType.Applied(this, arguments.toList())
    }
}

/** A definition with no type parameters of its own whose members use those of others (`IDBObjectStore.count`). */
fun members(name: String, reason: String, block: GenericMembers.() -> Unit): GenericDefinition =
    GenericDefinition(name, reason = reason) { block() }

class GenericMembers internal constructor() {
    internal val members = mutableMapOf<String, CuratedType>()
    internal val constructorArguments = mutableMapOf<String, CuratedType>()
    internal var parent: CuratedType.Applied? = null

    fun member(name: String, type: CuratedType) {
        check(members.put(name, type) == null) { "$name is given twice" }
    }

    fun constructorArgument(name: String, type: CuratedType) {
        check(constructorArguments.put(name, type) == null) { "constructor argument $name is given twice" }
    }

    fun parent(type: CuratedType.Applied) {
        check(parent == null) { "the parent is given twice" }
        parent = type
    }
}

/** A type in [GENERICS]: plain Web IDL, a type parameter, or a generic definition with type arguments. */
sealed interface CuratedType {
    /** Plain Web IDL, without generic definitions: `unsigned long`, `sequence<any>`, `IDBCursor?`. */
    data class Idl(val text: String) : CuratedType

    /** A generic definition with type arguments, made by [GenericDefinition.of]. */
    data class Applied(val definition: GenericDefinition, val arguments: List<CuratedType>) : CuratedType
}

/** Plain Web IDL, see [CuratedType.Idl]. */
fun idl(text: String): CuratedType.Idl = CuratedType.Idl(text)

enum class Variance(val keyword: String) { INVARIANT(""), OUT("out ") }

/**
 * A type parameter, bounded by the IDL definition [bound] (`NodeList<out T : Node>`), or by `JsAny?` if it is `null`.
 * The bound is also the type argument of a reference that gives none: a plain `NodeList` is a `NodeList<Node>`.
 */
data class TypeParameter(val name: String, val variance: Variance, val bound: String? = null) : CuratedType {
    /** As the lowered golden shows it: `out T : Node`. */
    override fun toString(): String = variance.keyword + name + if (bound == null) "" else " : $bound"
}

/** A type parameter for what the API only produces (`IDBRequest<out T>.result`). */
fun out(name: String, bound: String? = null): TypeParameter = TypeParameter(name, Variance.OUT, bound)

/** A type parameter the API both takes and produces (a dictionary field). */
fun invariant(name: String, bound: String? = null): TypeParameter = TypeParameter(name, Variance.INVARIANT, bound)

/**
 * The type parameters of each generic definition in [GENERICS], for the type mapping. Lazy: building [GENERICS] calls
 * the functions of this file, and an eager value here would read [GENERICS] before it is set.
 */
val GENERIC_TYPE_PARAMETERS: Map<String, List<TypeParameter>> by lazy {
    GENERICS.filter { it.typeParameters.isNotEmpty() }.associate { it.name to it.typeParameters }
}

/** The names of all type parameters (`T`): in a curated type, such a name is a type parameter, not a definition. */
val TYPE_PARAMETER_NAMES: Set<String> by lazy { GENERIC_TYPE_PARAMETERS.values.flatten().map { it.name }.toSet() }
