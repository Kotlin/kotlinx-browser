/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 *
 * The documentation comments adapted from MDN Web Docs are © Mozilla Contributors and licensed separately, under
 * CC BY-SA 2.5, not Apache 2.0. See the NOTICE file.
 */

// NOTE: THIS FILE IS AUTO-GENERATED FROM THE WEB IDL OF 'resource-timing', DO NOT EDIT!
// See generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt for details.

package org.w3c.performance

import kotlin.js.*
import kotlinx.browser.*

/**
 * The PerformanceResourceTiming interface enables retrieval and analysis of detailed network timing data regarding the
 * loading of an application's resources. An application can use the timing metrics to determine, for example, the
 * length of time it takes to fetch a specific resource, such as an XMLHttpRequest, &lt;SVG&gt;, image, or script.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class PerformanceResourceTiming : PerformanceEntry {
    /**
     * The initiatorType read-only property is a string representing web platform feature that initiated the resource
     * load.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/initiatorType)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val initiatorType: String

    /**
     * The deliveryType read-only property is a string indicating how the resource was delivered — for example from the
     * cache or from a navigational prefetch.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/deliveryType)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val deliveryType: String

    /**
     * The nextHopProtocol read-only property is a string representing the network protocol used to fetch the resource,
     * as identified by the ALPN Protocol ID (RFC7301).
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/nextHopProtocol)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val nextHopProtocol: String

    /**
     * The workerStart read-only property of the PerformanceResourceTiming interface returns a DOMHighResTimeStamp
     * immediately before dispatching the FetchEvent if a Service Worker thread is already running, or immediately
     * before starting the Service Worker thread if it is not already running. If the resource is not intercepted by a
     * Service Worker the property will always return 0.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/workerStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val workerStart: Double

    /**
     * The redirectStart read-only property returns a timestamp representing the start time of the fetch which that
     * initiates the redirect.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/redirectStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val redirectStart: Double

    /**
     * The redirectEnd read-only property returns a timestamp immediately after receiving the last byte of the response
     * of the last redirect.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/redirectEnd)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val redirectEnd: Double

    /**
     * The fetchStart read-only property represents a timestamp immediately before the browser starts to fetch the
     * resource.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/fetchStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val fetchStart: Double

    /**
     * The domainLookupStart read-only property returns the timestamp immediately before the browser starts the domain
     * name lookup for the resource.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/domainLookupStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val domainLookupStart: Double

    /**
     * The domainLookupEnd read-only property returns the timestamp immediately after the browser finishes the
     * domain-name lookup for the resource.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/domainLookupEnd)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val domainLookupEnd: Double

    /**
     * The connectStart read-only property returns the timestamp immediately before the user agent starts establishing
     * the connection to the server to retrieve the resource.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/connectStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val connectStart: Double

    /**
     * The connectEnd read-only property returns the timestamp immediately after the browser finishes establishing the
     * connection to the server to retrieve the resource. The timestamp value includes the time interval to establish
     * the transport connection, as well as other time intervals such as TLS handshake and SOCKS authentication.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/connectEnd)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val connectEnd: Double

    /**
     * The secureConnectionStart read-only property returns a timestamp immediately before the browser starts the
     * handshake process to secure the current connection. If a secure connection is not used, the property returns
     * zero.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/secureConnectionStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val secureConnectionStart: Double

    /**
     * The requestStart read-only property returns a timestamp of the time immediately before the browser starts
     * requesting the resource from the server, cache, or local resource. If the transport connection fails and the
     * browser retries the request, the value returned will be the start of the retry request.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/requestStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val requestStart: Double

    /**
     * The finalResponseHeadersStart read-only property returns a timestamp immediately after the browser receives the
     * first byte of the final document response (for example, 200 OK) from the server.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/finalResponseHeadersStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val finalResponseHeadersStart: Double

    /**
     * The firstInterimResponseStart read-only property returns a timestamp immediately after the browser receives the
     * first byte of the interim 1xx response (for example, 100 Continue or 103 Early Hints) from the server.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/firstInterimResponseStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val firstInterimResponseStart: Double

    /**
     * The responseStart read-only property returns a timestamp immediately after the browser receives the first byte of
     * the response from the server, cache, or local resource.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/responseStart)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val responseStart: Double

    /**
     * The responseEnd read-only property returns a timestamp immediately after the browser receives the last byte of
     * the resource or immediately before the transport connection is closed, whichever comes first.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/responseEnd)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val responseEnd: Double

    /**
     * Experimental: not available in Firefox, according to browser-compat-data.
     */
    @ExperimentalWebApi(missingIn = [Browser.FIREFOX])
    public open val workerRouterEvaluationStart: Double

    /**
     * Experimental: not available in Firefox, according to browser-compat-data.
     */
    @ExperimentalWebApi(missingIn = [Browser.FIREFOX])
    public open val workerCacheLookupStart: Double

    /**
     * Experimental: not available in Chrome and Firefox, according to browser-compat-data.
     */
    @ExperimentalWebApi(missingIn = [Browser.CHROME, Browser.FIREFOX])
    public open val workerMatchedRouterSource: String

    /**
     * Experimental: not available in Chrome and Firefox, according to browser-compat-data.
     */
    @ExperimentalWebApi(missingIn = [Browser.CHROME, Browser.FIREFOX])
    public open val workerFinalRouterSource: String

    /**
     * The transferSize read-only property represents the size (in octets) of the fetched resource. This is the size of
     * the response body plus a fixed value that stands in for the size of the response headers.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/transferSize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val transferSize: Double

    /**
     * The encodedBodySize read-only property represents the size (in octets) received from the fetch (HTTP or cache) of
     * the payload body before removing any applied content encodings (like gzip or Brotli).
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/encodedBodySize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val encodedBodySize: Double

    /**
     * The decodedBodySize read-only property returns the size (in octets) received from the fetch (HTTP or cache) of
     * the message body after removing any applied content encoding (like gzip or Brotli).
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/decodedBodySize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val decodedBodySize: Double

    /**
     * The responseStatus read-only property represents the HTTP response status code returned when fetching the
     * resource.
     *
     * Experimental: not available in Safari, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/responseStatus)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.SAFARI])
    public open val responseStatus: Short

    /**
     * The renderBlockingStatus read-only property returns the render-blocking status of the resource.
     *
     * Experimental: not available in Firefox and Safari, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/renderBlockingStatus)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.FIREFOX, Browser.SAFARI])
    public open val renderBlockingStatus: RenderBlockingStatusType

    /**
     * The contentType read-only property of the PerformanceResourceTiming interface is a string indicating the content
     * type of the fetched resource, formatted as a MIME type and subtype separated by a forward slash.
     *
     * Experimental: not available in Safari, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/contentType)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.SAFARI])
    public open val contentType: String

    /**
     * The contentEncoding read-only property of the PerformanceResourceTiming interface is a string indicating the
     * content encoding of the fetched resource.
     *
     * Experimental: not available in Firefox and Safari, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/contentEncoding)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.FIREFOX, Browser.SAFARI])
    public open val contentEncoding: String

    /**
     * The toJSON() method of the PerformanceResourceTiming interface returns a JSON-serializable plain object
     * representing the PerformanceResourceTiming object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/PerformanceResourceTiming/toJSON)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override fun toJSON(): JsAny
}

@JsName("Object")
public external interface RenderBlockingStatusType : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val RenderBlockingStatusType.Companion.BLOCKING: RenderBlockingStatusType get() = "blocking".toJsString().unsafeCast<RenderBlockingStatusType>()
public inline val RenderBlockingStatusType.Companion.NON_BLOCKING: RenderBlockingStatusType get() = "non-blocking".toJsString().unsafeCast<RenderBlockingStatusType>()
