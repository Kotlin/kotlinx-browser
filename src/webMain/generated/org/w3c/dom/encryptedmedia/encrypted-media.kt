/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 *
 * The documentation comments adapted from MDN Web Docs are © Mozilla Contributors and licensed separately, under
 * CC BY-SA 2.5, not Apache 2.0. See the NOTICE file.
 */

// NOTE: THIS FILE IS AUTO-GENERATED FROM THE WEB IDL OF 'encrypted-media', DO NOT EDIT!
// See generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt for details.

package org.w3c.dom.encryptedmedia

import kotlin.js.*
import kotlinx.browser.*
import kotlinx.browser.typedarrays.*
import org.w3c.dom.*

@JsName("Object")
public external interface MediaKeysRequirement : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val MediaKeysRequirement.Companion.REQUIRED: MediaKeysRequirement get() = "required".toJsString().unsafeCast<MediaKeysRequirement>()
public inline val MediaKeysRequirement.Companion.OPTIONAL: MediaKeysRequirement get() = "optional".toJsString().unsafeCast<MediaKeysRequirement>()
public inline val MediaKeysRequirement.Companion.NOT_ALLOWED: MediaKeysRequirement get() = "not-allowed".toJsString().unsafeCast<MediaKeysRequirement>()

public external interface MediaKeySystemConfiguration : JsAny {
    public var label: String?
    public var initDataTypes: JsArray<JsString>?
    public var audioCapabilities: JsArray<MediaKeySystemMediaCapability>?
    public var videoCapabilities: JsArray<MediaKeySystemMediaCapability>?
    public var distinctiveIdentifier: MediaKeysRequirement?
    public var persistentState: MediaKeysRequirement?
    public var sessionTypes: JsArray<JsString>?
}

public fun MediaKeySystemConfiguration(label: String? = null, initDataTypes: JsArray<JsString>? = null, audioCapabilities: JsArray<MediaKeySystemMediaCapability>? = null, videoCapabilities: JsArray<MediaKeySystemMediaCapability>? = null, distinctiveIdentifier: MediaKeysRequirement? = null, persistentState: MediaKeysRequirement? = null, sessionTypes: JsArray<JsString>? = null): MediaKeySystemConfiguration {
    val dictionary = newJsObject<MediaKeySystemConfiguration>()
    if (label != null) dictionary.label = label
    if (initDataTypes != null) dictionary.initDataTypes = initDataTypes
    if (audioCapabilities != null) dictionary.audioCapabilities = audioCapabilities
    if (videoCapabilities != null) dictionary.videoCapabilities = videoCapabilities
    if (distinctiveIdentifier != null) dictionary.distinctiveIdentifier = distinctiveIdentifier
    if (persistentState != null) dictionary.persistentState = persistentState
    if (sessionTypes != null) dictionary.sessionTypes = sessionTypes
    return dictionary
}

public external interface MediaKeySystemMediaCapability : JsAny {
    public var contentType: String?
    public var encryptionScheme: String?
    public var robustness: String?
}

public fun MediaKeySystemMediaCapability(contentType: String? = null, encryptionScheme: String? = null, robustness: String? = null): MediaKeySystemMediaCapability {
    val dictionary = newJsObject<MediaKeySystemMediaCapability>()
    if (contentType != null) dictionary.contentType = contentType
    if (encryptionScheme != null) dictionary.encryptionScheme = encryptionScheme
    if (robustness != null) dictionary.robustness = robustness
    return dictionary
}

/**
 * The MediaKeySystemAccess interface of the Encrypted Media Extensions API provides access to a Key System for
 * decryption and/or a content protection provider. You can request an instance of this object using the
 * Navigator.requestMediaKeySystemAccess() method.
 *
 * Available only in secure contexts.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySystemAccess)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class MediaKeySystemAccess : JsAny {
    /**
     * The keySystem read-only property of the MediaKeySystemAccess interface returns a string identifying the key
     * system being used.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySystemAccess/keySystem)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val keySystem: String

    /**
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySystemAccess/getConfiguration)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun getConfiguration(): MediaKeySystemConfiguration

    /**
     * The MediaKeySystemAccess.createMediaKeys() method returns a Promise that resolves to a new MediaKeys object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySystemAccess/createMediaKeys)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun createMediaKeys(): Promise<MediaKeys>
}

@JsName("Object")
public external interface MediaKeySessionType : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val MediaKeySessionType.Companion.TEMPORARY: MediaKeySessionType get() = "temporary".toJsString().unsafeCast<MediaKeySessionType>()
public inline val MediaKeySessionType.Companion.PERSISTENT_LICENSE: MediaKeySessionType get() = "persistent-license".toJsString().unsafeCast<MediaKeySessionType>()

/**
 * The MediaKeys interface of Encrypted Media Extensions API represents a set of keys that an associated
 * HTMLMediaElement can use for decryption of media data during playback.
 *
 * Available only in secure contexts.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeys)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class MediaKeys : JsAny {
    /**
     * The createSession() method of the MediaKeys interface returns a new MediaKeySession object, which represents a
     * context for message exchange with a content decryption module (CDM).
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeys/createSession)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun createSession(sessionType: MediaKeySessionType = definedExternally): MediaKeySession

    /**
     * The getStatusForPolicy() method of the MediaKeys interface is used to check whether the Content Decryption Module
     * (CDM) would allow the presentation of encrypted media data using the keys, based on the specified policy
     * requirements.
     *
     * Experimental: not available in Safari, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeys/getStatusForPolicy)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.SAFARI])
    public open fun getStatusForPolicy(policy: MediaKeysPolicy = definedExternally): Promise<MediaKeyStatus>

    /**
     * The setServerCertificate() method of the MediaKeys interface provides a server certificate to be used to encrypt
     * messages to the license server.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeys/setServerCertificate)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun setServerCertificate(serverCertificate: BufferDataSource): Promise<JsBoolean>
}

public external interface MediaKeysPolicy : JsAny {
    public var minHdcpVersion: String?
}

public fun MediaKeysPolicy(minHdcpVersion: String? = null): MediaKeysPolicy {
    val dictionary = newJsObject<MediaKeysPolicy>()
    if (minHdcpVersion != null) dictionary.minHdcpVersion = minHdcpVersion
    return dictionary
}

@JsName("Object")
public external interface MediaKeySessionClosedReason : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val MediaKeySessionClosedReason.Companion.INTERNAL_ERROR: MediaKeySessionClosedReason get() = "internal-error".toJsString().unsafeCast<MediaKeySessionClosedReason>()
public inline val MediaKeySessionClosedReason.Companion.CLOSED_BY_APPLICATION: MediaKeySessionClosedReason get() = "closed-by-application".toJsString().unsafeCast<MediaKeySessionClosedReason>()
public inline val MediaKeySessionClosedReason.Companion.RELEASE_ACKNOWLEDGED: MediaKeySessionClosedReason get() = "release-acknowledged".toJsString().unsafeCast<MediaKeySessionClosedReason>()
public inline val MediaKeySessionClosedReason.Companion.HARDWARE_CONTEXT_RESET: MediaKeySessionClosedReason get() = "hardware-context-reset".toJsString().unsafeCast<MediaKeySessionClosedReason>()
public inline val MediaKeySessionClosedReason.Companion.RESOURCE_EVICTED: MediaKeySessionClosedReason get() = "resource-evicted".toJsString().unsafeCast<MediaKeySessionClosedReason>()

/**
 * The MediaKeySession interface of the Encrypted Media Extensions API represents a context for message exchange with a
 * content decryption module (CDM).
 *
 * Available only in secure contexts.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class MediaKeySession : EventTarget {
    /**
     * The sessionId read-only property of the MediaKeySession interface contains a unique string generated by the
     * content decryption module (CDM) for the current media object and its associated keys or licenses.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/sessionId)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val sessionId: String

    /**
     * The expiration read-only property of the MediaKeySession interface returns the time after which the keys in the
     * current session can no longer be used to decrypt media data, or NaN if no such time exists.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/expiration)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val expiration: Double

    /**
     * The closed read-only property of the MediaKeySession interface returns a Promise signaling when a MediaKeySession
     * closes. This promise can only be fulfilled and is never rejected. Closing a session means that licenses and keys
     * associated with it are no longer valid for decrypting media data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/closed)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val closed: Promise<MediaKeySessionClosedReason>

    /**
     * The keyStatuses read-only property of the MediaKeySession interface returns a reference to a read-only
     * MediaKeyStatusMap of the current session's keys and their statuses.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/keyStatuses)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val keyStatuses: MediaKeyStatusMap

    /**
     * The keystatuseschange event of the MediaKeySession API fires when there has been a change in the keys or their
     * statuses within a session.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/keystatuseschange_event)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open var onkeystatuseschange: ((Event) -> Unit)?

    /**
     * The message event of the MediaKeySession interface fires when a message is generated by the content decryption
     * module.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/message_event)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open var onmessage: ((MediaKeyMessageEvent) -> Unit)?

    /**
     * The generateRequest() method of the MediaKeySession interface returns a Promise after generating a license
     * request based on initialization data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/generateRequest)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun generateRequest(initDataType: String, initData: BufferDataSource): Promise<JsAny?>

    /**
     * The load() method of the MediaKeySession interface returns a Promise that resolves to a boolean value after
     * loading data for a specified session object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/load)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun load(sessionId: String): Promise<JsBoolean>

    /**
     * The update() method of the MediaKeySession interface loads messages and licenses to the CDM, and then returns a
     * Promise.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/update)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun update(response: BufferDataSource): Promise<JsAny?>

    /**
     * The close() method of the MediaKeySession interface notifies that the current media session is no longer needed,
     * and that the content decryption module should release any resources associated with this object and close it.
     * Then, it returns a Promise.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/close)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun close(): Promise<JsAny?>

    /**
     * The remove() method of the MediaKeySession interface returns a Promise after removing any session data associated
     * with the current object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeySession/remove)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun remove(): Promise<JsAny?>
}

/**
 * The MediaKeyStatusMap interface of the Encrypted Media Extensions API is a read-only map of media key statuses by key
 * IDs.
 *
 * Available only in secure contexts.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyStatusMap)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class MediaKeyStatusMap : JsAny {
    // not printed yet: iterable

    /**
     * The size read-only property of the MediaKeyStatusMap interface returns the number of key/value paIrs in the
     * status map.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyStatusMap/size)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val size: Int

    /**
     * The has() method of the MediaKeyStatusMap interface returns a Boolean, asserting whether a value has been
     * associated with the given key.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyStatusMap/has)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun has(keyId: BufferDataSource): Boolean

    /**
     * The get() method of the MediaKeyStatusMap interface returns the status value associated with the given key, or
     * undefined if there is none.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyStatusMap/get)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open fun get(keyId: BufferDataSource): MediaKeyStatus?
}

@JsName("Object")
public external interface MediaKeyStatus : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val MediaKeyStatus.Companion.USABLE: MediaKeyStatus get() = "usable".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.EXPIRED: MediaKeyStatus get() = "expired".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.RELEASED: MediaKeyStatus get() = "released".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.OUTPUT_RESTRICTED: MediaKeyStatus get() = "output-restricted".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.OUTPUT_DOWNSCALED: MediaKeyStatus get() = "output-downscaled".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.USABLE_IN_FUTURE: MediaKeyStatus get() = "usable-in-future".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.STATUS_PENDING: MediaKeyStatus get() = "status-pending".toJsString().unsafeCast<MediaKeyStatus>()
public inline val MediaKeyStatus.Companion.INTERNAL_ERROR: MediaKeyStatus get() = "internal-error".toJsString().unsafeCast<MediaKeyStatus>()

@JsName("Object")
public external interface MediaKeyMessageType : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val MediaKeyMessageType.Companion.LICENSE_REQUEST: MediaKeyMessageType get() = "license-request".toJsString().unsafeCast<MediaKeyMessageType>()
public inline val MediaKeyMessageType.Companion.LICENSE_RENEWAL: MediaKeyMessageType get() = "license-renewal".toJsString().unsafeCast<MediaKeyMessageType>()
public inline val MediaKeyMessageType.Companion.LICENSE_RELEASE: MediaKeyMessageType get() = "license-release".toJsString().unsafeCast<MediaKeyMessageType>()
public inline val MediaKeyMessageType.Companion.INDIVIDUALIZATION_REQUEST: MediaKeyMessageType get() = "individualization-request".toJsString().unsafeCast<MediaKeyMessageType>()

/**
 * The MediaKeyMessageEvent interface of the Encrypted Media Extensions API contains the content and related data when
 * the content decryption module generates a message for the session.
 *
 * Available only in secure contexts.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyMessageEvent)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class MediaKeyMessageEvent : Event {
    /**
     * The MediaKeyMessageEvent constructor creates a new MediaKeyMessageEvent object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyMessageEvent/MediaKeyMessageEvent)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(type: String, eventInitDict: MediaKeyMessageEventInit)

    /**
     * The MediaKeyMessageEvent.messageType read-only property indicates the type of message. It may be one of
     * license-request, license-renewal, license-release, or individualization-request.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyMessageEvent/messageType)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val messageType: MediaKeyMessageType

    /**
     * The MediaKeyMessageEvent.message read-only property returns an ArrayBuffer with a message from the content
     * decryption module. Messages vary by key system.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaKeyMessageEvent/message)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val message: ArrayBuffer

    public companion object {
        public val NONE: Short
        public val CAPTURING_PHASE: Short
        public val AT_TARGET: Short
        public val BUBBLING_PHASE: Short
    }
}

public external interface MediaKeyMessageEventInit : EventInit {
    public var messageType: MediaKeyMessageType
    public var message: ArrayBuffer
}

public fun MediaKeyMessageEventInit(messageType: MediaKeyMessageType, message: ArrayBuffer, bubbles: Boolean? = null, cancelable: Boolean? = null, composed: Boolean? = null): MediaKeyMessageEventInit {
    val dictionary = newJsObject<MediaKeyMessageEventInit>()
    dictionary.messageType = messageType
    dictionary.message = message
    if (bubbles != null) dictionary.bubbles = bubbles
    if (cancelable != null) dictionary.cancelable = cancelable
    if (composed != null) dictionary.composed = composed
    return dictionary
}

/**
 * The MediaEncryptedEvent interface of the Encrypted Media Extensions API contains the information associated with an
 * encrypted event sent to a HTMLMediaElement when some initialization data is encountered in the media.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaEncryptedEvent)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class MediaEncryptedEvent : Event {
    /**
     * The MediaEncryptedEvent constructor creates a new MediaEncryptedEvent object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaEncryptedEvent/MediaEncryptedEvent)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(type: String, eventInitDict: MediaEncryptedEventInit = definedExternally)

    /**
     * The read-only initDataType property of the MediaKeyMessageEvent returns a case-sensitive string describing the
     * type of the initialization data associated with this event.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaEncryptedEvent/initDataType)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val initDataType: String

    /**
     * The read-only initData property of the MediaKeyMessageEvent returns the initialization data contained in this
     * event, if any.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/MediaEncryptedEvent/initData)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val initData: ArrayBuffer?

    public companion object {
        public val NONE: Short
        public val CAPTURING_PHASE: Short
        public val AT_TARGET: Short
        public val BUBBLING_PHASE: Short
    }
}

public external interface MediaEncryptedEventInit : EventInit {
    public var initDataType: String?
    public var initData: ArrayBuffer?
}

public fun MediaEncryptedEventInit(bubbles: Boolean? = null, cancelable: Boolean? = null, composed: Boolean? = null, initDataType: String? = null, initData: ArrayBuffer? = null): MediaEncryptedEventInit {
    val dictionary = newJsObject<MediaEncryptedEventInit>()
    if (bubbles != null) dictionary.bubbles = bubbles
    if (cancelable != null) dictionary.cancelable = cancelable
    if (composed != null) dictionary.composed = composed
    if (initDataType != null) dictionary.initDataType = initDataType
    if (initData != null) dictionary.initData = initData
    return dictionary
}
