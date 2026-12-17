/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 *
 * The documentation comments adapted from MDN Web Docs are © Mozilla Contributors and licensed separately, under
 * CC BY-SA 2.5, not Apache 2.0. See the NOTICE file.
 */

// NOTE: THIS FILE IS AUTO-GENERATED FROM THE WEB IDL OF 'streams', DO NOT EDIT!
// See generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt for details.

package org.w3c.streams

import kotlin.js.*
import kotlinx.browser.*
import kotlinx.browser.typedarrays.*
import org.w3c.dom.*

public external interface ReadableStreamReader : JsAny

public external interface ReadableStreamController : JsAny

/**
 * The ReadableStream interface of the Streams API represents a readable stream of byte data. The Fetch API offers a
 * concrete instance of a ReadableStream through the body property of a Response object.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class ReadableStream<out R : JsAny?> : JsAny {
    /**
     * The ReadableStream() constructor creates and returns a readable stream object from the given handlers.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/ReadableStream)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(underlyingSource: JsAny = definedExternally, strategy: QueuingStrategy = definedExternally)

    /**
     * The locked read-only property of the ReadableStream interface returns whether or not the readable stream is
     * locked to a reader.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/locked)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val locked: Boolean

    /**
     * The cancel() method of the ReadableStream interface returns a Promise that resolves when the stream is canceled.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/cancel)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun cancel(reason: JsAny? = definedExternally): Promise<JsAny?>

    /**
     * The getReader() method of the ReadableStream interface creates a reader and locks the stream to it. While the
     * stream is locked, no other reader can be acquired until this one is released.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/getReader)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun getReader(options: ReadableStreamGetReaderOptions = definedExternally): ReadableStreamReader

    /**
     * The pipeThrough() method of the ReadableStream interface provides a chainable way of piping the current stream
     * through a transform stream or any other writable/readable pair.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/pipeThrough)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun <T : JsAny?> pipeThrough(transform: GenericTransformStream<R, T>, options: StreamPipeOptions = definedExternally): ReadableStream<T>

    /**
     * The pipeTo() method of the ReadableStream interface pipes the current ReadableStream to a given WritableStream
     * and returns a Promise that fulfills when the piping process completes successfully, or rejects if any errors were
     * encountered.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/pipeTo)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun pipeTo(destination: WritableStream<R>, options: StreamPipeOptions = definedExternally): Promise<JsAny?>

    /**
     * The tee() method of the ReadableStream interface tees the current readable stream, returning a two-element array
     * containing the two resulting branches as new ReadableStream instances.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/tee)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun tee(): JsArray<out ReadableStream<R>>
    // not printed yet: async_iterable

    public companion object {
        /**
         * The ReadableStream.from() static method returns a ReadableStream from a provided iterable or async iterable
         * object.
         *
         * Experimental: not available in Chrome, according to browser-compat-data.
         *
         * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStream/from_static)
         *
         * © Mozilla Contributors, licensed under CC BY-SA 2.5
         */
        @ExperimentalWebApi(missingIn = [Browser.CHROME])
        public fun from(asyncIterable: JsAny): ReadableStream<JsAny?>
    }
}

@JsName("Object")
public external interface ReadableStreamReaderMode : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val ReadableStreamReaderMode.Companion.BYOB: ReadableStreamReaderMode get() = "byob".toJsString().unsafeCast<ReadableStreamReaderMode>()

public external interface ReadableStreamGetReaderOptions : JsAny {
    public var mode: ReadableStreamReaderMode?
}

public fun ReadableStreamGetReaderOptions(mode: ReadableStreamReaderMode? = null): ReadableStreamGetReaderOptions {
    val dictionary = newJsObject<ReadableStreamGetReaderOptions>()
    if (mode != null) dictionary.mode = mode
    return dictionary
}

public external interface ReadableStreamIteratorOptions : JsAny {
    public var preventCancel: Boolean?
}

public fun ReadableStreamIteratorOptions(preventCancel: Boolean? = null): ReadableStreamIteratorOptions {
    val dictionary = newJsObject<ReadableStreamIteratorOptions>()
    if (preventCancel != null) dictionary.preventCancel = preventCancel
    return dictionary
}

public external interface ReadableWritablePair<R : JsAny?, W : JsAny?> : GenericTransformStream<W, R> {
    override var readable: ReadableStream<R>
    override var writable: WritableStream<W>
}

public fun <R : JsAny?, W : JsAny?> ReadableWritablePair(readable: ReadableStream<R>, writable: WritableStream<W>): ReadableWritablePair<R, W> {
    val dictionary = newJsObject<ReadableWritablePair<R, W>>()
    dictionary.readable = readable
    dictionary.writable = writable
    return dictionary
}

public external interface StreamPipeOptions : JsAny {
    public var preventClose: Boolean?
    public var preventAbort: Boolean?
    public var preventCancel: Boolean?
    public var signal: AbortSignal?
}

public fun StreamPipeOptions(preventClose: Boolean? = null, preventAbort: Boolean? = null, preventCancel: Boolean? = null, signal: AbortSignal? = null): StreamPipeOptions {
    val dictionary = newJsObject<StreamPipeOptions>()
    if (preventClose != null) dictionary.preventClose = preventClose
    if (preventAbort != null) dictionary.preventAbort = preventAbort
    if (preventCancel != null) dictionary.preventCancel = preventCancel
    if (signal != null) dictionary.signal = signal
    return dictionary
}

public external interface UnderlyingSource : JsAny {
    public var start: ((ReadableStreamController) -> JsAny?)?
    public var pull: ((ReadableStreamController) -> Promise<JsAny?>)?
    public var cancel: ((JsAny?) -> Promise<JsAny?>)?
    public var type: ReadableStreamType?
    public var autoAllocateChunkSize: Double?
}

public fun UnderlyingSource(start: ((ReadableStreamController) -> JsAny?)? = null, pull: ((ReadableStreamController) -> Promise<JsAny?>)? = null, cancel: ((JsAny?) -> Promise<JsAny?>)? = null, type: ReadableStreamType? = null, autoAllocateChunkSize: Double? = null): UnderlyingSource {
    val dictionary = newJsObject<UnderlyingSource>()
    if (start != null) dictionary.start = start
    if (pull != null) dictionary.pull = pull
    if (cancel != null) dictionary.cancel = cancel
    if (type != null) dictionary.type = type
    if (autoAllocateChunkSize != null) dictionary.autoAllocateChunkSize = autoAllocateChunkSize
    return dictionary
}

@JsName("Object")
public external interface ReadableStreamType : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val ReadableStreamType.Companion.BYTES: ReadableStreamType get() = "bytes".toJsString().unsafeCast<ReadableStreamType>()

public external interface ReadableStreamGenericReader : JsAny {
    /**
     * The closed read-only property of the ReadableStreamDefaultReader interface returns a Promise that fulfills when
     * the stream closes, or rejects if the stream throws an error or the reader's lock is released. This property
     * enables you to write code that responds to an end to the streaming process.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/closed)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public val closed: Promise<JsAny?>

    /**
     * The cancel() method of the ReadableStreamDefaultReader interface returns a Promise that resolves when the stream
     * is canceled. Calling this method signals a loss of interest in the stream by a consumer.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/cancel)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public fun cancel(reason: JsAny? = definedExternally): Promise<JsAny?>
}

/**
 * The ReadableStreamDefaultReader interface of the Streams API represents a default reader that can be used to read
 * stream data supplied from a network (such as a fetch request).
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class ReadableStreamDefaultReader<out R : JsAny?> : ReadableStreamGenericReader, ReadableStreamReader {
    /**
     * The ReadableStreamDefaultReader() constructor creates and returns a ReadableStreamDefaultReader object instance.
     *
     * [MDN
     * Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/ReadableStreamDefaultReader)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(stream: ReadableStream<R>)

    /**
     * The read() method of the ReadableStreamDefaultReader interface returns a Promise providing access to the next
     * chunk in the stream's internal queue.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/read)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun read(): Promise<ReadableStreamReadResult<out R>>

    /**
     * The releaseLock() method of the ReadableStreamDefaultReader interface releases the reader's lock on the stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/releaseLock)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun releaseLock()

    /**
     * The closed read-only property of the ReadableStreamDefaultReader interface returns a Promise that fulfills when
     * the stream closes, or rejects if the stream throws an error or the reader's lock is released. This property
     * enables you to write code that responds to an end to the streaming process.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/closed)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override val closed: Promise<JsAny?>

    /**
     * The cancel() method of the ReadableStreamDefaultReader interface returns a Promise that resolves when the stream
     * is canceled. Calling this method signals a loss of interest in the stream by a consumer.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultReader/cancel)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override fun cancel(reason: JsAny?): Promise<JsAny?>
}

public external interface ReadableStreamReadResult<T : JsAny?> : JsAny {
    public var value: T?
    public var done: Boolean?
}

public fun <T : JsAny?> ReadableStreamReadResult(value: T? = null, done: Boolean? = null): ReadableStreamReadResult<T> {
    val dictionary = newJsObject<ReadableStreamReadResult<T>>()
    if (value != null) dictionary.value = value
    if (done != null) dictionary.done = done
    return dictionary
}

/**
 * The ReadableStreamBYOBReader interface of the Streams API defines a reader for a ReadableStream that supports
 * zero-copy reading from an underlying byte source. It is used for efficient copying from underlying sources where the
 * data is delivered as an "anonymous" sequence of bytes, such as files.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBReader)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class ReadableStreamBYOBReader : ReadableStreamGenericReader, ReadableStreamReader {
    /**
     * The ReadableStreamBYOBReader() constructor creates and returns a ReadableStreamBYOBReader object instance.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBReader/ReadableStreamBYOBReader)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(stream: ReadableStream<JsAny?>)

    /**
     * The read() method of the ReadableStreamBYOBReader interface is used to read data into a view on a user-supplied
     * buffer from an associated readable byte stream. A request for data will be satisfied from the stream's internal
     * queues if there is any data present. If the stream queues are empty, the request may be supplied as a zero-copy
     * transfer from the underlying byte source.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBReader/read)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun read(view: ArrayBufferView, options: ReadableStreamBYOBReaderReadOptions = definedExternally): Promise<ReadableStreamReadResult<ArrayBufferView>>

    /**
     * The releaseLock() method of the ReadableStreamBYOBReader interface releases the reader's lock on the stream.
     * After the lock is released, the reader is no longer active.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBReader/releaseLock)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun releaseLock()

    /**
     * The closed read-only property of the ReadableStreamBYOBReader interface returns a Promise that fulfills when the
     * stream closes, or rejects if the stream throws an error or the reader's lock is released.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBReader/closed)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override val closed: Promise<JsAny?>

    /**
     * The cancel() method of the ReadableStreamBYOBReader interface returns a Promise that resolves when the stream is
     * canceled. Calling this method signals a loss of interest in the stream by a consumer.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBReader/cancel)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override fun cancel(reason: JsAny?): Promise<JsAny?>
}

public external interface ReadableStreamBYOBReaderReadOptions : JsAny {
    public var min: Double?
}

public fun ReadableStreamBYOBReaderReadOptions(min: Double? = null): ReadableStreamBYOBReaderReadOptions {
    val dictionary = newJsObject<ReadableStreamBYOBReaderReadOptions>()
    if (min != null) dictionary.min = min
    return dictionary
}

/**
 * The ReadableStreamDefaultController interface of the Streams API represents a controller allowing control of a
 * ReadableStream's state and internal queue. Default controllers are for streams that are not byte streams.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultController)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class ReadableStreamDefaultController : ReadableStreamController {
    /**
     * The desiredSize read-only property of the ReadableStreamDefaultController interface returns the desired size
     * required to fill the stream's internal queue.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultController/desiredSize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val desiredSize: Double?

    /**
     * The close() method of the ReadableStreamDefaultController interface closes the associated stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultController/close)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun close()

    /**
     * The enqueue() method of the ReadableStreamDefaultController interface enqueues a given chunk in the associated
     * stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultController/enqueue)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun enqueue(chunk: JsAny? = definedExternally)

    /**
     * The error() method of the ReadableStreamDefaultController interface causes any future interactions with the
     * associated stream to error.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamDefaultController/error)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun error(e: JsAny? = definedExternally)
}

/**
 * The ReadableByteStreamController interface of the Streams API represents a controller for a readable byte stream. It
 * allows control of the state and internal queue of a ReadableStream with an underlying byte source, and enables
 * efficient zero-copy transfer of data from the underlying source to a consumer when the stream's internal queue is
 * empty.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableByteStreamController)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class ReadableByteStreamController : ReadableStreamController {
    /**
     * The byobRequest read-only property of the ReadableByteStreamController interface returns the current BYOB
     * request, or null if there are no pending requests.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableByteStreamController/byobRequest)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val byobRequest: ReadableStreamBYOBRequest?

    /**
     * The desiredSize read-only property of the ReadableByteStreamController interface returns the number of bytes
     * required to fill the stream's internal queue to its "desired size".
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableByteStreamController/desiredSize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val desiredSize: Double?

    /**
     * The close() method of the ReadableByteStreamController interface closes the associated stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableByteStreamController/close)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun close()

    /**
     * The enqueue() method of the ReadableByteStreamController interface enqueues a given chunk on the associated
     * readable byte stream (the chunk is transferred into the stream's internal queues).
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableByteStreamController/enqueue)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun enqueue(chunk: ArrayBufferView)

    /**
     * The error() method of the ReadableByteStreamController interface causes any future interactions with the
     * associated stream to error with the specified reason.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableByteStreamController/error)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun error(e: JsAny? = definedExternally)
}

/**
 * The ReadableStreamBYOBRequest interface of the Streams API represents a "pull request" for data from an underlying
 * source that will be made as a zero-copy transfer to a consumer (bypassing the stream's internal queues).
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBRequest)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class ReadableStreamBYOBRequest : JsAny {
    /**
     * The view getter property of the ReadableStreamBYOBRequest interface returns the current view.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBRequest/view)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val view: Uint8Array?

    /**
     * The respond() method of the ReadableStreamBYOBRequest interface is used to signal to the associated readable byte
     * stream that the specified number of bytes were written into the ReadableStreamBYOBRequest.view.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBRequest/respond)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun respond(bytesWritten: Double)

    /**
     * The respondWithNewView() method of the ReadableStreamBYOBRequest interface specifies a new view that the consumer
     * of the associated readable byte stream should write to instead of ReadableStreamBYOBRequest.view.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ReadableStreamBYOBRequest/respondWithNewView)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun respondWithNewView(view: ArrayBufferView)
}

/**
 * The WritableStream interface of the Streams API provides a standard abstraction for writing streaming data to a
 * destination, known as a sink. This object comes with built-in backpressure and queuing.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStream)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class WritableStream<in W : JsAny?> : JsAny {
    /**
     * The WritableStream() constructor creates a new WritableStream object instance.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStream/WritableStream)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(underlyingSink: JsAny = definedExternally, strategy: QueuingStrategy = definedExternally)

    /**
     * The locked read-only property of the WritableStream interface returns a boolean indicating whether the
     * WritableStream is locked to a writer.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStream/locked)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val locked: Boolean

    /**
     * The abort() method of the WritableStream interface aborts the stream, signaling that the producer can no longer
     * successfully write to the stream and it is to be immediately moved to an error state, with any queued writes
     * discarded.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStream/abort)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun abort(reason: JsAny? = definedExternally): Promise<JsAny?>

    /**
     * The close() method of the WritableStream interface closes the associated stream. All chunks written before this
     * method is called are sent before the returned promise is fulfilled.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStream/close)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun close(): Promise<JsAny?>

    /**
     * The getWriter() method of the WritableStream interface returns a new instance of WritableStreamDefaultWriter and
     * locks the stream to that instance. While the stream is locked, no other writer can be acquired until this one is
     * released.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStream/getWriter)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun getWriter(): WritableStreamDefaultWriter<W>
}

public external interface UnderlyingSink : JsAny {
    public var start: ((WritableStreamDefaultController) -> JsAny?)?
    public var write: ((JsAny?, WritableStreamDefaultController) -> Promise<JsAny?>)?
    public var close: (() -> Promise<JsAny?>)?
    public var abort: ((JsAny?) -> Promise<JsAny?>)?
    public var type: JsAny?
}

public fun UnderlyingSink(start: ((WritableStreamDefaultController) -> JsAny?)? = null, write: ((JsAny?, WritableStreamDefaultController) -> Promise<JsAny?>)? = null, close: (() -> Promise<JsAny?>)? = null, abort: ((JsAny?) -> Promise<JsAny?>)? = null, type: JsAny? = null): UnderlyingSink {
    val dictionary = newJsObject<UnderlyingSink>()
    if (start != null) dictionary.start = start
    if (write != null) dictionary.write = write
    if (close != null) dictionary.close = close
    if (abort != null) dictionary.abort = abort
    if (type != null) dictionary.type = type
    return dictionary
}

/**
 * The WritableStreamDefaultWriter interface of the Streams API is the object returned by WritableStream.getWriter() and
 * once created locks the writer to the WritableStream ensuring that no other streams can write to the underlying sink.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class WritableStreamDefaultWriter<in W : JsAny?> : JsAny {
    /**
     * The WritableStreamDefaultWriter() constructor creates a new WritableStreamDefaultWriter object instance.
     *
     * [MDN
     * Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/WritableStreamDefaultWriter)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(stream: WritableStream<W>)

    /**
     * The closed read-only property of the WritableStreamDefaultWriter interface returns a Promise that fulfills if the
     * stream becomes closed, or rejects if the stream errors or the writer's lock is released.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/closed)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val closed: Promise<JsAny?>

    /**
     * The desiredSize read-only property of the WritableStreamDefaultWriter interface returns the desired size required
     * to fill the stream's internal queue.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/desiredSize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val desiredSize: Double?

    /**
     * The ready read-only property of the WritableStreamDefaultWriter interface returns a Promise that resolves when
     * the desired size of the stream's internal queue transitions from non-positive to positive, signaling that it is
     * no longer applying backpressure.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/ready)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val ready: Promise<JsAny?>

    /**
     * The abort() method of the WritableStreamDefaultWriter interface aborts the stream, signaling that the producer
     * can no longer successfully write to the stream and it is to be immediately moved to an error state, with any
     * queued writes discarded.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/abort)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun abort(reason: JsAny? = definedExternally): Promise<JsAny?>

    /**
     * The close() method of the WritableStreamDefaultWriter interface closes the associated writable stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/close)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun close(): Promise<JsAny?>

    /**
     * The releaseLock() method of the WritableStreamDefaultWriter interface releases the writer's lock on the
     * corresponding stream. After the lock is released, the writer is no longer active. If the associated stream is
     * errored when the lock is released, the writer will appear errored in the same way from now on; otherwise, the
     * writer will appear closed.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/releaseLock)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun releaseLock()

    /**
     * The write() method of the WritableStreamDefaultWriter interface writes a passed chunk of data to a WritableStream
     * and its underlying sink, then returns a Promise that resolves to indicate the success or failure of the write
     * operation.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultWriter/write)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun write(chunk: W = definedExternally): Promise<JsAny?>
}

/**
 * The WritableStreamDefaultController interface of the Streams API represents a controller allowing control of a
 * WritableStream's state. When constructing a WritableStream, the underlying sink is given a corresponding
 * WritableStreamDefaultController instance to manipulate.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultController)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class WritableStreamDefaultController : JsAny {
    /**
     * The read-only signal property of the WritableStreamDefaultController interface returns the AbortSignal associated
     * with the controller.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultController/signal)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val signal: AbortSignal

    /**
     * The error() method of the WritableStreamDefaultController interface causes any future interactions with the
     * associated stream to error.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/WritableStreamDefaultController/error)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun error(e: JsAny? = definedExternally)
}

/**
 * The TransformStream interface of the Streams API represents a concrete implementation of the pipe chain transform
 * stream concept.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStream)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class TransformStream<in I : JsAny?, out O : JsAny?> : GenericTransformStream<I, O> {
    /**
     * The TransformStream() constructor creates a new TransformStream object which represents a pair of streams: a
     * WritableStream representing the writable side, and a ReadableStream representing the readable side.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStream/TransformStream)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(transformer: JsAny = definedExternally, writableStrategy: QueuingStrategy = definedExternally, readableStrategy: QueuingStrategy = definedExternally)

    /**
     * The readable read-only property of the TransformStream interface returns the ReadableStream instance controlled
     * by this TransformStream. This stream emits the transformed output data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStream/readable)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override val readable: ReadableStream<O>

    /**
     * The writable read-only property of the TransformStream interface returns the WritableStream instance controlled
     * by this TransformStream. This stream accepts input data that will be transformed and emitted to the readable
     * stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStream/writable)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override val writable: WritableStream<I>
}

public external interface Transformer : JsAny {
    public var start: ((TransformStreamDefaultController) -> JsAny?)?
    public var transform: ((JsAny?, TransformStreamDefaultController) -> Promise<JsAny?>)?
    public var flush: ((TransformStreamDefaultController) -> Promise<JsAny?>)?
    public var cancel: ((JsAny?) -> Promise<JsAny?>)?
    public var readableType: JsAny?
    public var writableType: JsAny?
}

public fun Transformer(start: ((TransformStreamDefaultController) -> JsAny?)? = null, transform: ((JsAny?, TransformStreamDefaultController) -> Promise<JsAny?>)? = null, flush: ((TransformStreamDefaultController) -> Promise<JsAny?>)? = null, cancel: ((JsAny?) -> Promise<JsAny?>)? = null, readableType: JsAny? = null, writableType: JsAny? = null): Transformer {
    val dictionary = newJsObject<Transformer>()
    if (start != null) dictionary.start = start
    if (transform != null) dictionary.transform = transform
    if (flush != null) dictionary.flush = flush
    if (cancel != null) dictionary.cancel = cancel
    if (readableType != null) dictionary.readableType = readableType
    if (writableType != null) dictionary.writableType = writableType
    return dictionary
}

/**
 * The TransformStreamDefaultController interface of the Streams API provides methods to manipulate the associated
 * ReadableStream and WritableStream.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStreamDefaultController)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class TransformStreamDefaultController : JsAny {
    /**
     * The desiredSize read-only property of the TransformStreamDefaultController interface returns the desired size to
     * fill the queue of the associated ReadableStream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStreamDefaultController/desiredSize)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val desiredSize: Double?

    /**
     * The enqueue() method of the TransformStreamDefaultController interface enqueues the given chunk in the readable
     * side of the stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStreamDefaultController/enqueue)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun enqueue(chunk: JsAny? = definedExternally)

    /**
     * The error() method of the TransformStreamDefaultController interface errors both sides of the stream. Any further
     * interactions with it will fail with the given error message, and any chunks in the queue will be discarded.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStreamDefaultController/error)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun error(reason: JsAny? = definedExternally)

    /**
     * The terminate() method of the TransformStreamDefaultController interface closes the readable side and errors the
     * writable side of the stream.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TransformStreamDefaultController/terminate)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun terminate()
}

public external interface QueuingStrategy : JsAny {
    public var highWaterMark: Double?
    public var size: ((JsAny?) -> Double)?
}

public fun QueuingStrategy(highWaterMark: Double? = null, size: ((JsAny?) -> Double)? = null): QueuingStrategy {
    val dictionary = newJsObject<QueuingStrategy>()
    if (highWaterMark != null) dictionary.highWaterMark = highWaterMark
    if (size != null) dictionary.size = size
    return dictionary
}

public external interface QueuingStrategyInit : JsAny {
    public var highWaterMark: Double
}

public fun QueuingStrategyInit(highWaterMark: Double): QueuingStrategyInit {
    val dictionary = newJsObject<QueuingStrategyInit>()
    dictionary.highWaterMark = highWaterMark
    return dictionary
}

/**
 * The ByteLengthQueuingStrategy interface of the Streams API provides a built-in byte length queuing strategy that can
 * be used when constructing streams.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ByteLengthQueuingStrategy)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class ByteLengthQueuingStrategy : JsAny {
    /**
     * The ByteLengthQueuingStrategy() constructor creates and returns a ByteLengthQueuingStrategy object instance.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ByteLengthQueuingStrategy/ByteLengthQueuingStrategy)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(init: QueuingStrategyInit)

    /**
     * The read-only ByteLengthQueuingStrategy.highWaterMark property returns the total number of bytes that can be
     * contained in the internal queue before backpressure is applied.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ByteLengthQueuingStrategy/highWaterMark)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val highWaterMark: Double

    /**
     * The size() method of the ByteLengthQueuingStrategy interface returns the given chunk's byteLength property.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/ByteLengthQueuingStrategy/size)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val size: (JsAny?) -> JsAny?
}

/**
 * The CountQueuingStrategy interface of the Streams API provides a built-in chunk counting queuing strategy that can be
 * used when constructing streams.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/CountQueuingStrategy)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class CountQueuingStrategy : JsAny {
    /**
     * The CountQueuingStrategy() constructor creates and returns a CountQueuingStrategy object instance.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/CountQueuingStrategy/CountQueuingStrategy)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(init: QueuingStrategyInit)

    /**
     * The read-only CountQueuingStrategy.highWaterMark property returns the total number of chunks that can be
     * contained in the internal queue before backpressure is applied.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/CountQueuingStrategy/highWaterMark)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val highWaterMark: Double

    /**
     * The size() method of the CountQueuingStrategy interface always returns 1, so that the total queue size is a count
     * of the number of chunks in the queue.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/CountQueuingStrategy/size)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val size: (JsAny?) -> JsAny?
}

public external interface GenericTransformStream<in I : JsAny?, out O : JsAny?> : JsAny {
    /**
     * The readable read-only property of the TextDecoderStream interface returns a ReadableStream that emits decoded
     * strings.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TextDecoderStream/readable)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public val readable: ReadableStream<O>

    /**
     * The writable read-only property of the TextDecoderStream interface returns a WritableStream that accepts binary
     * data, in the form of ArrayBuffer, TypedArray, or DataView chunks (SharedArrayBuffer and its views are also
     * allowed), to be decoded into strings.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TextDecoderStream/writable)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public val writable: WritableStream<I>
}
