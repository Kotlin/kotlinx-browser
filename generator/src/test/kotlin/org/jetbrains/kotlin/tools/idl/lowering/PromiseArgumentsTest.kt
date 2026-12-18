/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.ir.*
import org.jetbrains.kotlin.tools.idl.lowering.Idl.arg
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ctor
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ir
import org.jetbrains.kotlin.tools.idl.lowering.Idl.op
import org.jetbrains.kotlin.tools.idl.lowering.Idl.spec
import org.jetbrains.kotlin.tools.idl.lowering.Idl.t
import org.jetbrains.kotlin.tools.idl.lowering.Idl.union
import kotlin.test.*
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface as find

class PromiseArgumentsTest {

    private fun promise(value: IdlType, nullable: Boolean = false) = IdlGenericType("Promise", listOf(value), nullable)

    /** The members of `X` after the pass, rendered as Web IDL. */
    private fun accept(vararg members: IdlMember, kind: IdlInterfaceKind = IdlInterfaceKind.INTERFACE): List<String> =
        ir(spec("s", iface("X", *members, kind = kind))).acceptValuesForPromises().find("X").members.map { it.render() }

    /** `respondWith(response)`: Web IDL resolves a promise with any value it is given. */
    @Test
    fun aPromiseArgumentAlsoTakesItsValue() {
        assertEquals(
            listOf("undefined respondWith((Response or Promise<Response>) r);"),
            accept(op("respondWith", t("undefined"), arg("r", promise(t("Response"))))),
        )
        assertEquals(
            listOf("undefined f((Response or Promise<Response>)? r);"),
            accept(op("f", t("undefined"), arg("r", promise(t("Response"), nullable = true)))),
        )
    }

    @Test
    fun aPromiseOfAnyIsAny() {
        assertEquals(listOf("undefined waitUntil(any f);"), accept(op("waitUntil", t("undefined"), arg("f", promise(t("any"))))))
    }

    /** `ClipboardItem({"text/plain": "x"})`: the elements of a record or sequence are converted too. */
    @Test
    fun recordValuesAndSequenceElementsToo() {
        val data = promise(union(t("DOMString"), t("Blob")))
        assertEquals(
            listOf("constructor(record<DOMString, (DOMString or Blob or Promise<(DOMString or Blob)>)> items);"),
            accept(ctor(arg("items", IdlGenericType("record", listOf(t("DOMString"), data))))),
        )
        assertEquals(
            listOf("undefined f(sequence<(Blob or Promise<Blob>)> all);"),
            accept(op("f", t("undefined"), arg("all", IdlGenericType("sequence", listOf(promise(t("Blob"))))))),
        )
    }

    @Test
    fun aPromiseInAUnionAddsItsValue() {
        assertEquals(
            listOf("undefined f((DOMString or Blob or Promise<Blob>) x);"),
            accept(op("f", t("undefined"), arg("x", union(t("DOMString"), promise(t("Blob")))))),
        )
    }

    /** What a promise resolves to is not converted again, and nothing changes where the browser passes the value. */
    @Test
    fun notInsideAPromiseNorInCallbackInterfaces() {
        val nested = promise(IdlGenericType("sequence", listOf(promise(t("Blob")))))
        assertEquals(
            listOf("undefined f((sequence<Promise<Blob>> or Promise<sequence<Promise<Blob>>>) x);"),
            accept(op("f", t("undefined"), arg("x", nested))),
        )
        assertEquals(
            listOf("undefined handleEvent(Promise<Blob> x);"),
            accept(op("handleEvent", t("undefined"), arg("x", promise(t("Blob")))), kind = IdlInterfaceKind.CALLBACK_INTERFACE),
        )
    }
}
