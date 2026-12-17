/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.IdlIR
import org.jetbrains.kotlin.tools.idl.ir.IdlNamedDefinition
import org.jetbrains.kotlin.tools.idl.ir.IdlPartialable

/** The shape of the declaration named [name]: tests name declarations as the IDL they are written in does. */
internal operator fun Shapes.get(name: String): Shape = byName[name] ?: error("no shape for '$name'")

/** The overrides of the declaration named [name], found through [shapes]. */
internal fun Overrides.of(shapes: Shapes, name: String): InterfaceOverrides = this[shapes[name].declaration]

internal val List<Declaration>.names: List<String> get() = map { it.name }

/** The definition named [name]. */
internal fun IdlIR.definition(name: String): IdlNamedDefinition =
    definitions.filterIsInstance<IdlNamedDefinition>().single { it.name == name }

/**
 * The declarations of [ir]'s interfaces, mixins and namespaces by name, each made once, as [Shapes] makes them:
 * declarations compare by identity.
 */
internal class NamedDeclarations(private val ir: IdlIR) {
    private val made = mutableMapOf<String, DefinitionDeclaration>()

    operator fun get(name: String): DefinitionDeclaration =
        made.getOrPut(name) { DefinitionDeclaration(ir.definition(name) as IdlPartialable) }
}
