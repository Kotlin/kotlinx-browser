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
    vararg typeParameters: CuratedType.TypeParameter,
    val reason: String,
    block: GenericMembers.(typeParameters: List<CuratedType.TypeParameter>) -> Unit = {},
) {
    val typeParameters: List<CuratedType.TypeParameter> = typeParameters.toList()

    /**
     * Lazy, so that definitions can refer to one another (`ReadableStream.pipeThrough` takes a
     * `GenericTransformStream`, whose `readable` is a `ReadableStream`): the block runs once all of them exist.
     */
    private val built by lazy { GenericMembers(this.typeParameters).apply { block(this@GenericDefinition.typeParameters) } }

    /** Attributes, dictionary fields and operations (their result, every overload) by name. */
    val members: Map<String, CuratedType> get() = built.members

    /** Operations with type parameters of their own or curated arguments, by name; their results are in [members]. */
    val operations: Map<String, CuratedOperation> get() = built.operations

    /** Arguments of the constructors by name. */
    val constructorArguments: Map<String, CuratedType> get() = built.constructorArguments

    /** The parent interface with its type arguments, if it is a generic definition. */
    val parent: CuratedType.Applied? get() = built.parent

    /** Included mixins that are generic definitions, with their type arguments. */
    val includes: List<CuratedType.Applied> get() = built.includes

    /**
     * Generic mixins this definition implements although the IDL does not include them: `TransformStream` is a
     * `GenericTransformStream`, which `ReadableStream.pipeThrough` takes. A dictionary can implement one too: its
     * fields override the mixin's attributes of the same name (a `var` can override a `val`), as
     * `ReadableWritablePair` does so that `pipeThrough` takes it.
     */
    val implements: List<CuratedType.Applied> get() = built.implements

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

class GenericMembers internal constructor(private val definitionTypeParameters: List<CuratedType.TypeParameter>) {
    internal val members = mutableMapOf<String, CuratedType>()
    internal val operations = mutableMapOf<String, CuratedOperation>()
    internal val constructorArguments = mutableMapOf<String, CuratedType>()
    internal var parent: CuratedType.Applied? = null
    internal val includes = mutableListOf<CuratedType.Applied>()
    internal val implements = mutableListOf<CuratedType.Applied>()

    fun member(name: String, type: CuratedType) {
        check(members.put(name, type) == null) { "$name is given twice" }
    }

    /**
     * The operation [name], with the type parameters it declares itself (`pipeThrough<T>`), its [OperationMembers.result]
     * and the types of its [OperationMembers.argument]s.
     */
    fun operation(
        name: String,
        vararg typeParameters: CuratedType.TypeParameter,
        block: OperationMembers.(typeParameters: List<CuratedType.TypeParameter>) -> Unit,
    ) {
        val own = typeParameters.toList()
        check(own.none { p -> definitionTypeParameters.any { it.name == p.name } }) {
            "$name: a type parameter of the operation hides one of the definition"
        }
        check(own.all { it.variance == Variance.INVARIANT }) { "$name: a function's type parameters have no variance" }
        check(name !in operations) { "operation $name is given twice" }
        val arguments = mutableMapOf<String, CuratedType>()
        OperationMembers(name, arguments).block(own)
        operations[name] = CuratedOperation(own, arguments)
    }

    inner class OperationMembers internal constructor(
        private val operation: String,
        private val arguments: MutableMap<String, CuratedType>,
    ) {
        fun result(type: CuratedType) = member(operation, type)

        fun argument(name: String, type: CuratedType) {
            check(arguments.put(name, type) == null) { "$operation($name) is given twice" }
        }
    }

    fun constructorArgument(name: String, type: CuratedType) {
        check(constructorArguments.put(name, type) == null) { "constructor argument $name is given twice" }
    }

    fun parent(type: CuratedType.Applied) {
        check(parent == null) { "the parent is given twice" }
        parent = type
    }

    /** A mixin the IDL includes, with type arguments. */
    fun includes(type: CuratedType.Applied) {
        includes += type
    }

    /** A mixin the IDL does not include, see [GenericDefinition.implements]. */
    fun implements(type: CuratedType.Applied) {
        implements += type
    }
}

/** An operation's own type parameters (`pipeThrough<T>`) and its curated arguments, by name, in every overload. */
class CuratedOperation(val typeParameters: List<CuratedType.TypeParameter>, val arguments: Map<String, CuratedType>)

/** A type in [GENERICS]: plain Web IDL, a type parameter, or a generic definition with type arguments. */
sealed interface CuratedType {
    /** Plain Web IDL, without generic definitions: `unsigned long`, `sequence<any>`, `IDBCursor?`. */
    data class Idl(val text: String) : CuratedType

    /** A generic definition with type arguments, made by [GenericDefinition.of]. */
    data class Applied(val definition: GenericDefinition, val arguments: List<CuratedType>) : CuratedType

    /** A Web IDL generic type (`sequence`, `Promise`) of curated types, made by [sequence] and [promise]. */
    data class IdlGeneric(val name: String, val arguments: List<CuratedType>) : CuratedType

    /**
     * A type parameter, bounded by the IDL definition [bound] (`NodeList<out T : Node>`), or by `JsAny?` if it is `null`.
     * The bound is also the type argument of a reference that gives none: a plain `NodeList` is a `NodeList<Node>`.
     */
    data class TypeParameter(val name: String, val variance: Variance, val bound: String? = null) : CuratedType {
        /** As the lowered golden shows it: `out T : Node`. */
        override fun toString(): String = variance.keyword + name + if (bound == null) "" else " : $bound"
    }
}

/** Plain Web IDL, see [CuratedType.Idl]. */
fun idl(text: String): CuratedType.Idl = CuratedType.Idl(text)

/** `sequence<T>` of a curated type: `sequence<ReadableStream<R>>`. */
fun sequence(of: CuratedType): CuratedType.IdlGeneric = CuratedType.IdlGeneric("sequence", listOf(of))

/** `Promise<T>` of a curated type: `Promise<ReadableStreamReadResult<R>>`. */
fun promise(of: CuratedType): CuratedType.IdlGeneric = CuratedType.IdlGeneric("Promise", listOf(of))

/** Where a type parameter may be used: [OUT] only where a value is produced, [IN] only where one is taken. */
enum class Variance(val keyword: String) { INVARIANT(""), OUT("out "), IN("in ") }

/** A type parameter for what the API only produces (`IDBRequest<out T>.result`). */
fun out(name: String, bound: String? = null): CuratedType.TypeParameter =
    CuratedType.TypeParameter(name, Variance.OUT, bound)

/** A type parameter for what the API only takes (`WritableStream<in W>.getWriter().write(chunk)`). */
fun `in`(name: String, bound: String? = null): CuratedType.TypeParameter = CuratedType.TypeParameter(name, Variance.IN, bound)

/** A type parameter the API both takes and produces (a dictionary field). */
fun invariant(name: String, bound: String? = null): CuratedType.TypeParameter = CuratedType.TypeParameter(name, Variance.INVARIANT, bound)

/**
 * The type parameters of each generic definition in [GENERICS], for the type mapping. Lazy: building [GENERICS] calls
 * the functions of this file, and an eager value here would read [GENERICS] before it is set.
 */
val GENERIC_TYPE_PARAMETERS: Map<String, List<CuratedType.TypeParameter>> by lazy {
    GENERICS.filter { it.typeParameters.isNotEmpty() }.associate { it.name to it.typeParameters }
}

/**
 * The names of all type parameters (`T`), of definitions and of operations: in a curated type, such a name is a type
 * parameter, not a definition.
 */
val TYPE_PARAMETER_NAMES: Set<String> by lazy {
    (GENERIC_TYPE_PARAMETERS.values.flatten() + GENERICS.flatMap { g -> g.operations.values.flatMap { it.typeParameters } })
        .map { it.name }.toSet()
}
