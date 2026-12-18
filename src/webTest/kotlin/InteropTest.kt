/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

import kotlinx.browser.typedarrays.*
import org.khronos.webgl.*
import org.w3c.dom.*
import org.w3c.dom.css.*
import org.w3c.dom.svg.*
import org.w3c.dom.url.*
import org.w3c.encoding.*
import org.w3c.fetch.*
import org.w3c.files.*
import org.w3c.streams.*
import kotlin.js.Promise
import kotlin.test.*

private fun keys(o: JsAny): String = js("Object.keys(o).join(',')")
private fun str(o: JsAny): String = js("String(o)")
private fun array(): JsAny = js("['a', 'b']")
private fun obj(): JsAny = js("({ x: 'y' })")
/** A timer host that calls a function handler at once, with the extra arguments the browser would pass. */
private fun timers(): JsAny = js("({ setTimeout: (h, t) => { h(1, 'x', {}); return t; } })")

/** The shapes the generator relies on, at runtime on both targets (Node: `EventTarget` and `Event` are global). */
class InteropTest {
    /**
     * The type argument of a generic event is erased: `detail` and `data` are what was passed, on both targets, and a
     * handler typed `MessageEvent<JsAny?>` takes an event made with another type argument.
     */
    @Test
    fun genericEventsCarryTheirPayload() {
        val target = EventTarget()
        var detail: String? = null
        target.addEventListener("x") { detail = str(it.unsafeCast<CustomEvent<JsString>>().detail) }
        target.dispatchEvent(CustomEvent("x", CustomEventInit(detail = "d".toJsString())))
        assertEquals("d", detail)

        val message = MessageEvent("message", MessageEventInit(data = 1.toJsNumber()))
        val handler: (MessageEvent<JsAny?>) -> Int = { it.data!!.unsafeCast<JsNumber>().toInt() }
        assertEquals(1, handler(message))
        assertNull(CustomEvent<JsAny?>("x").detail)
    }

    /**
     * A body's bytes through a `TextDecoderStream` (a `GenericTransformStream<BufferDataSource, JsString>`), an
     * identity `TransformStream` and a `ReadableWritablePair` of another one's ends, which `pipeThrough` all takes as
     * transforms, then read as typed chunks (Node: `Response`, `TextDecoderStream` and `TransformStream` are global).
     */
    @Test
    fun streamsPipeThroughTransforms(): Promise<JsAny?> {
        val bytes: ReadableStream<Uint8Array> = Response("héllo").body!!
        val text: ReadableStream<JsString> = bytes
            .pipeThrough(TextDecoderStream())
            .pipeThrough(TransformStream<JsString, JsString>())
            .pipeThrough(TransformStream<JsString, JsString>().let { ReadableWritablePair(it.readable, it.writable) })
        val [first, _] = text.tee().let { it[0]!! to it[1]!! }
        return ReadableStreamDefaultReader(first).read().then { result ->
            assertEquals(false, result.done)
            assertEquals("héllo", str(result.value!!))
            null
        }
    }

    @Test
    fun returnedFunctionRemoves() {
        val target = EventTarget()
        var count = 0
        val remove = target.addEventListener("x") { count++ }
        target.dispatchEvent(Event("x"))
        remove()
        target.dispatchEvent(Event("x"))
        assertEquals(1, count)
    }

    @Test
    fun returnedFunctionRemovesWithOptions() {
        val target = EventTarget()
        var count = 0
        // Not `true`: Node's EventTarget (22.0–26.2) does not remove capture listeners, also from plain JS.
        val remove = target.addEventListener("x", { count++ }, false)
        target.dispatchEvent(Event("x"))
        remove()
        target.dispatchEvent(Event("x"))
        assertEquals(1, count)
    }

    @Test
    fun memberTwinRemovesWhatTheExtensionAdded() {
        val target = EventTarget()
        var count = 0
        val handler: (Event) -> Unit = { count++ }
        target.addEventListener("x", handler)
        target.dispatchEvent(Event("x"))
        target.removeEventListener("x", handler)
        target.dispatchEvent(Event("x"))
        assertEquals(1, count, "the same Kotlin function is the same JS function")
    }

    @Test
    fun factoryOmitsAbsentMembers() {
        val init = EventInit(bubbles = true)
        assertEquals("bubbles", keys(init))
        val event = Event("x", init)
        assertTrue(event.bubbles)
        assertFalse(event.cancelable)
    }

    @Test
    fun enumValueIsItsString() {
        assertEquals("no-cors", str(RequestMode.NO_CORS))
        assertEquals("cors", str(RequestMode.CORS))
    }

    @Test
    fun indexerHelpers() {
        assertEquals("b", getStringProperty(array(), 1))
        assertEquals(null, getStringProperty(array(), 5))
        val o = obj()
        setStringProperty(o, "z", "w")
        assertEquals("w", getStringProperty(o, "z"))
        assertEquals("x,z", keys(o))
    }

    /** The `@webref/css` attributes are the camel-cased JS property names (Node has no DOM: a plain object stands in). */
    @Test
    fun cssPropertyNames() {
        val style = obj().unsafeCast<CSSStyleProperties>()
        style.color = "red"
        style.backgroundColor = "blue"
        style.cssFloat = "left"
        assertEquals("x,color,backgroundColor,cssFloat", keys(style))
        assertEquals("red", style.color)
    }

    /** Interface constants hold their IDL values: no JS object is read (Node has neither global). */
    @Test
    fun interfaceConstants() {
        assertEquals(1, NodeFilter.FILTER_ACCEPT.toInt())
        assertEquals(-1, NodeFilter.SHOW_ALL, "0xFFFFFFFF")
        assertEquals(0x4000, WebGLRenderingContextBase.COLOR_BUFFER_BIT)
        assertEquals(-1.0, WebGL2RenderingContextBase.TIMEOUT_IGNORED)
    }

    /**
     * The companion of an enum or of an interface with constants can be used as a value: on JS it would otherwise be
     * a reference to a missing global (`ReferenceError: RequestMode is not defined`), which `@JsName("Object")` avoids.
     * Node has none of these globals.
     */
    @Test
    fun companionsAreValues() {
        assertEquals("cors", RequestMode.describe(RequestMode.CORS))
        assertEquals(1, with(NodeFilter) { FILTER_ACCEPT.toInt() })
        assertEquals(0x4000, WebGLRenderingContextBase.describe())
    }

    /** A timer handler is a `() -> Unit` (KT-60392): JS may call it with arguments and ignores what it returns. */
    @Test
    fun timerHandlerIgnoresArguments() {
        val host = timers().unsafeCast<WindowOrWorkerGlobalScope>()
        var calls = 0
        assertEquals(5, host.setTimeout({ calls++ }, 5))
        assertEquals(1, calls)
    }

    /**
     * A nullable or skippable union argument has a fallback overload taking `JsAny?`: `null` resolves to it rather
     * than being ambiguous between the alternatives, and a later argument can be passed by name past it. JS gets
     * `null` for `null` and `undefined` for the skipped argument, which `Response` treats as "no body".
     */
    @Test
    fun nullAndSkippedUnionArgumentsReachJs() {
        val noContent = Response(null, ResponseInit(status = 204))
        assertEquals(204, noContent.status.toInt())
        assertNull(noContent.body)

        val created = Response(init = ResponseInit(status = 201))
        assertEquals(201, created.status.toInt())
        assertNull(created.body)

        // A nullable String is not a JsAny on Wasm: it is converted to reach the fallback.
        val empty: String? = null
        assertNull(Response(empty?.toJsString()).body)
        assertNotNull(Response("text").body, "a value of one alternative keeps its own overload")
    }

    /**
     * `[LegacyNoInterfaceObject]` interfaces have no JS global (`SVGPathSegment`), so they are external interfaces:
     * a class would make `as` an `instanceof` check against a missing global on Wasm. Browsers take a plain object as
     * a path segment, which is how it is built.
     */
    @Test
    fun interfacesWithoutAGlobalArePlainObjects() {
        val segment = pathSegment()
        assertEquals("M", segment.type)
        assertEquals(2, segment.values.length)
        segment.type = "L"
        assertEquals("L", segment.type)
    }

    /** A `record<K, V>` argument is a plain object; `jsRecordOf` sets one property per entry, the last one winning. */
    @Test
    fun recordsArePlainObjects() {
        val headers = Headers(jsRecordOf("Content-Type" to "text/plain".toJsString(), "X-Id" to "1".toJsString()))
        assertEquals("text/plain", headers.get("content-type"))
        assertEquals("1", headers.get("x-id"))

        val params = URLSearchParams(jsRecordOf("a" to "1".toJsString(), "b" to "2".toJsString(), "a" to "3".toJsString()))
        assertEquals("a=3&b=2", params.toString())
    }

    /**
     * Web IDL copies a `sequence` argument into a new list, so an argument's `JsArray` is `out`: an array of a narrower
     * type is accepted, and changing it after the call changes nothing.
     */
    @Test
    fun sequenceArgumentsAreCopied() {
        val parts: JsArray<JsString> = listOf("ab".toJsString(), "c".toJsString()).toJsArray()
        assertEquals(3.0, Blob(parts).size)

        val pair: JsArray<JsString> = listOf("X-Id".toJsString(), "1".toJsString()).toJsArray()
        val headers = Headers(listOf(pair).toJsArray())
        pair[1] = "2".toJsString()
        assertEquals("1", headers.get("x-id"))
    }
}

private fun pathSegment(): SVGPathSegment = js("({ type: 'M', values: [0, 0] })")

// Not inline, so the companion is passed as a value.
private fun RequestMode.Companion.describe(mode: RequestMode): String = mode.toString()
private fun WebGLRenderingContextBase.Companion.describe(): Int = COLOR_BUFFER_BIT
