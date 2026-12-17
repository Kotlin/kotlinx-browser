/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

/** The shape of the declaration named [name]: tests name declarations as the IDL they are written in does. */
internal operator fun Shapes.get(name: String): Shape = byName[name] ?: error("no shape for '$name'")

/** The overrides of the declaration named [name], found through [shapes]. */
internal fun Overrides.of(shapes: Shapes, name: String): InterfaceOverrides = this[shapes[name].declaration]

internal val List<Declaration>.names: List<String> get() = map { it.name }
