/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.backend

import org.jetbrains.kotlin.tools.idl.Variance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PositionTest {
    /** `out` keeps, `in` flips, `invariant` absorbs: the rule the backend projects type arguments by. */
    @Test
    fun slotsChangeThePosition() {
        assertEquals(Position.OUT, Position.OUT.inside(Variance.OUT), "a result's covariant type argument is produced")
        assertEquals(Position.IN, Position.OUT.inside(Variance.IN), "a result's contravariant type argument is taken")
        assertEquals(Position.IN, Position.IN.inside(Variance.OUT), "an argument's covariant type argument is taken")
        assertEquals(Position.OUT, Position.IN.inside(Variance.IN), "pipeTo(WritableStream<R>) produces R")
        for (v in Variance.entries) assertEquals(Position.INVARIANT, Position.INVARIANT.inside(v))
        for (p in Position.entries) assertEquals(Position.INVARIANT, p.inside(Variance.INVARIANT))
    }

    @Test
    fun positionsAllowTheirVariance() {
        assertTrue(Position.OUT.allows(Variance.OUT))
        assertFalse(Position.OUT.allows(Variance.IN))
        assertTrue(Position.IN.allows(Variance.IN))
        assertFalse(Position.INVARIANT.allows(Variance.OUT))
        assertFalse(Position.INVARIANT.allows(Variance.IN))
        for (p in Position.entries) assertTrue(p.allows(Variance.INVARIANT))
    }
}
