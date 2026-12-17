/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.backend

import org.jetbrains.kotlin.tools.idl.SupportedDespiteBcd
import org.jetbrains.kotlin.tools.idl.frontend.WebDocs
import org.jetbrains.kotlin.tools.idl.frontend.WebrefEvent
import org.jetbrains.kotlin.tools.idl.frontend.WebrefEventTarget
import org.jetbrains.kotlin.tools.idl.ir.IdlInterfaceKind
import org.jetbrains.kotlin.tools.idl.ir.IdlNamedDefinition
import org.jetbrains.kotlin.tools.idl.ir.IdlNamespace
import org.jetbrains.kotlin.tools.idl.lowering.Idl.attr
import org.jetbrains.kotlin.tools.idl.lowering.NamedDeclarations
import org.jetbrains.kotlin.tools.idl.lowering.definition
import org.jetbrains.kotlin.tools.idl.lowering.Idl.const
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface
import org.jetbrains.kotlin.tools.idl.lowering.Idl.includes
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ir
import org.jetbrains.kotlin.tools.idl.lowering.Idl.mixin
import org.jetbrains.kotlin.tools.idl.lowering.Idl.op
import org.jetbrains.kotlin.tools.idl.lowering.Idl.spec
import kotlin.test.*

class WebSupportTest {

    private val all = """["chrome", "firefox", "safari"]"""

    private val docs = WebDocs.fromStrings(
        bcd = """
            {
              "Element": {"browsers": $all, "members": {
                "shipped": {"browsers": $all},
                "chromeOnly": {"browsers": ["chrome"]},
                "nowhere": {"browsers": []},
                "click_event": {"browsers": $all}
              }},
              "HTMLElement": {"browsers": $all, "members": {}},
              "HTMLMediaElement": {"browsers": $all, "members": {"play_event": {"browsers": $all}}},
              "Sanitizer": {"browsers": ["chrome", "firefox"], "members": {}},
              "Window": {"browsers": $all, "members": {}},
              "setTimeout": {"browsers": $all, "members": {}},
              "CSS": {"browsers": $all, "members": {"escape_static": {"browsers": $all}}}
            }
        """,
        summaries = "{}",
    )

    private val corpus = ir(
        spec(
            "s",
            iface("Element", attr("shipped"), attr("chromeOnly"), attr("nowhere"), attr("unknown"), const("C", "1")),
            iface("HTMLElement", inheritance = "Element"),
            iface("HTMLMediaElement", inheritance = "HTMLElement"),
            iface("Sanitizer"),
            iface("GroupEffect"),
            iface("Window"),
            iface("NodeFilter", op("acceptNode"), kind = IdlInterfaceKind.CALLBACK_INTERFACE),
            mixin("GlobalEventHandlers", attr("onclick"), attr("onplay")),
            mixin("WindowOrWorkerGlobalScope", op("setTimeout")),
            includes("HTMLElement", "GlobalEventHandlers"),
            includes("Window", "WindowOrWorkerGlobalScope"),
            IdlNamespace("CSS", partial = false, members = listOf(op("escape")), extAttrs = emptyList()),
        ),
    )

    private val events = listOf(WebrefEvent("play", "Event", listOf(WebrefEventTarget("HTMLMediaElement"))))

    private fun support(exceptions: List<SupportedDespiteBcd> = emptyList(), webDocs: WebDocs = docs) =
        WebSupport(webDocs, DocLookup(webDocs, corpus), corpus, events, exceptions)

    private val declarations = NamedDeclarations(corpus)
    private fun definition(name: String) = corpus.definition(name)

    @Test
    fun interfacesShippedEverywhereAreStable() {
        val s = support()
        assertNull(s.ofDefinition(definition("Element")))
        assertEquals(Experimental(listOf("Safari")), s.ofDefinition(definition("Sanitizer")))
        assertEquals(Experimental(null), s.ofDefinition(definition("GroupEffect")), "not in BCD: a draft")
    }

    @Test
    fun mixinsAndCallbackInterfacesAreNotChecked() {
        val s = support()
        assertNull(s.ofDefinition(definition("GlobalEventHandlers")))
        assertNull(s.ofDefinition(definition("NodeFilter")))
        assertNull(s.ofMember(declarations["NodeFilter"], declarations["NodeFilter"], op("acceptNode")), "implemented by the user")
    }

    @Test
    fun members() {
        val s = support()
        assertNull(s.ofMember(declarations["Element"], declarations["Element"], attr("shipped")))
        assertEquals(Experimental(listOf("Firefox", "Safari")), s.ofMember(declarations["Element"], declarations["Element"], attr("chromeOnly")))
        assertEquals(Experimental(listOf("Chrome", "Firefox", "Safari")), s.ofMember(declarations["Element"], declarations["Element"], attr("nowhere")))
        assertEquals(Experimental(null), s.ofMember(declarations["Element"], declarations["Element"], attr("unknown")))
        assertNull(s.ofMember(declarations["Element"], declarations["Element"], const("C", "1")), "constants are not tracked")
    }

    @Test
    fun membersAreFoundWhereBcdListsThem() {
        val s = support()
        assertNull(s.ofMember(declarations["GlobalEventHandlers"], declarations["GlobalEventHandlers"], attr("onclick")), "Element.click_event")
        assertNull(s.ofMember(declarations["GlobalEventHandlers"], declarations["GlobalEventHandlers"], attr("onplay")), "where play is fired")
        assertNull(s.ofMember(declarations["WindowOrWorkerGlobalScope"], declarations["WindowOrWorkerGlobalScope"], op("setTimeout")), "global")
        assertNull(s.ofMember(declarations["CSS"], declarations["CSS"], op("escape")), "a namespace member is static in BCD")
    }

    @Test
    fun exceptionsKeepDeclarationsStableAndMustApply() {
        val s = support(listOf(SupportedDespiteBcd("Sanitizer", "r")))
        assertNull(s.ofDefinition(definition("Sanitizer")))

        val stale = assertFailsWith<IllegalStateException> {
            support(listOf(SupportedDespiteBcd("Element", "r"), SupportedDespiteBcd("Missing", "r")))
        }
        assertEquals(
            "SUPPORTED_DESPITE_BCD entries that keep nothing from being marked (remove them): [Element, Missing]",
            stale.message,
        )
    }

    @Test
    fun withoutBcdNothingIsMarked() {
        val s = support(webDocs = WebDocs.EMPTY)
        assertNull(s.ofDefinition(definition("GroupEffect")))
        assertNull(s.ofMember(declarations["Element"], declarations["Element"], attr("unknown")))
    }

    @Test
    fun notes() {
        assertEquals(
            "Experimental: not available in Safari, according to browser-compat-data.",
            Experimental(listOf("Safari")).note,
        )
        assertEquals(
            "Experimental: not available in Chrome, Firefox and Safari, according to browser-compat-data.",
            Experimental(listOf("Chrome", "Firefox", "Safari")).note,
        )
        assertEquals("Experimental: browser-compat-data has no support data for it.", Experimental(null).note)
    }

    @Test
    fun annotationArguments() {
        assertEquals("missingIn = [Browser.SAFARI]", Experimental(listOf("Safari")).arguments)
        assertEquals("missingIn = [Browser.FIREFOX, Browser.SAFARI]", Experimental(listOf("Firefox", "Safari")).arguments)
        assertEquals("noSupportData = true", Experimental(null).arguments)
    }
}
