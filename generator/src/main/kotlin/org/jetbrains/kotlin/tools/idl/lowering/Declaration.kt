/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.IdlPartialable

/**
 * A Kotlin declaration the generated code has: what [Shape.supertypes] lists and what [InheritedMember]s are declared
 * in. Not only IDL definitions: a [UnionMarker], a [FactoryClass] (`Image`), and the hand-written [ItemArrayLike].
 *
 * Compared by identity: each is made once ([Shapes] makes those of definitions, [UnionMarkers] the markers), and
 * graph walks over them (ancestors, overrides) should not hash whole IDL definitions.
 */
sealed class Declaration(val name: String) {
    override fun toString(): String = name
}

/** A declaration with a [Shape]: an IR definition, or a factory class. [Shapes] makes every one of them. */
sealed class ShapedDeclaration(name: String) : Declaration(name)

/** An interface, mixin or namespace of the IR. */
class DefinitionDeclaration(val definition: IdlPartialable) : ShapedDeclaration(definition.name)

/** The hand-written `org.w3c.dom.ItemArrayLike<T>`, which interfaces with `length` and `item(index)` extend. */
object ItemArrayLike : Declaration("ItemArrayLike")
