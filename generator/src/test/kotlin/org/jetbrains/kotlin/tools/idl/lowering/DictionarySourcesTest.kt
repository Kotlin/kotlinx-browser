/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.DictionarySource
import org.jetbrains.kotlin.tools.idl.ir.*
import org.jetbrains.kotlin.tools.idl.lowering.Idl.arg
import org.jetbrains.kotlin.tools.idl.lowering.Idl.attr
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ctor
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ir
import org.jetbrains.kotlin.tools.idl.lowering.Idl.op
import org.jetbrains.kotlin.tools.idl.lowering.Idl.seq
import org.jetbrains.kotlin.tools.idl.lowering.Idl.spec
import org.jetbrains.kotlin.tools.idl.lowering.Idl.t
import org.jetbrains.kotlin.tools.idl.lowering.Idl.union
import kotlin.test.*
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface as find

class DictionarySourcesTest {

    private val sources = listOf(DictionarySource("PointInit", "Point", reason = "test"))

    private fun dictionary(name: String, vararg fields: String, inheritance: String? = null) = IdlDictionary(
        name, partial = false, inheritance,
        fields.map { IdlField(it, t("double"), required = false, default = null, extAttrs = emptyList()) },
        extAttrs = emptyList(),
    )

    private val point = iface("Point", attr("x", t("double")), attr("y", t("double")))

    /** The members of `X` after the pass, rendered as Web IDL. */
    private fun accept(vararg members: IdlMember): List<String> =
        ir(spec("s", dictionary("PointInit", "x", "y"), point, iface("X", *members)))
            .acceptSourcesForDictionaries(sources)
            .find("X").members.map { it.render() }

    /** `matrix.multiply(other)`: one more overload, where the dictionary argument is the interface and is required. */
    @Test
    fun aDictionaryArgumentGetsAnOverloadTakingTheInterface() {
        assertEquals(
            listOf("undefined f(optional PointInit p, long n);", "undefined f(Point p, long n);"),
            accept(op("f", t("undefined"), arg("p", t("PointInit"), optional = true), arg("n", t("long")))),
        )
    }

    /** `new DOMQuad(p1, p2, p3, p4)`: every dictionary argument at once, not one overload per argument. */
    @Test
    fun oneOverloadForAllDictionaryArguments() {
        assertEquals(
            listOf("constructor(optional PointInit a, optional PointInit b);", "constructor(Point a, Point b);"),
            accept(ctor(arg("a", t("PointInit"), optional = true), arg("b", t("PointInit"), optional = true))),
        )
    }

    /** `roundRect(…, radii)`: in a union, or what a sequence holds, the interface is one more member. */
    @Test
    fun inAUnionOrASequenceTheInterfaceIsAMember() {
        assertEquals(
            listOf("undefined f((double or PointInit or Point or sequence<(double or PointInit or Point)>) r);"),
            accept(op("f", t("undefined"), arg("r", union(t("double"), t("PointInit"), seq(union(t("double"), t("PointInit"))))))),
        )
    }

    /** The browser calls a callback interface: it passes the dictionary. */
    @Test
    fun notInCallbackInterfaces() {
        val listener = iface("L", op("handleEvent", t("undefined"), arg("p", t("PointInit"))), kind = IdlInterfaceKind.CALLBACK_INTERFACE)
        val user = iface("X", op("f", t("undefined"), arg("p", t("PointInit"))))
        assertEquals(
            listOf("undefined handleEvent(PointInit p);"),
            ir(spec("s", dictionary("PointInit", "x", "y"), point, listener, user))
                .acceptSourcesForDictionaries(sources)
                .find("L").members.map { it.render() },
        )
    }

    /** The table stays accurate: the interface must have every field, and the entry must be used. */
    @Test
    fun aWrongOrUnusedEntryFails() {
        val missing = assertFailsWith<IllegalStateException> {
            ir(spec("s", dictionary("Base", "w"), dictionary("PointInit", "x", inheritance = "Base"), point,
                iface("X", op("f", t("undefined"), arg("p", t("PointInit"))))))
                .acceptSourcesForDictionaries(sources)
        }
        assertEquals("DICTIONARY_SOURCES: Point has no w of PointInit", missing.message)

        val unused = assertFailsWith<IllegalStateException> {
            ir(spec("s", dictionary("PointInit", "x"), point)).acceptSourcesForDictionaries(sources)
        }
        assertEquals("DICTIONARY_SOURCES: no argument takes PointInit; remove the entries", unused.message)
    }
}
