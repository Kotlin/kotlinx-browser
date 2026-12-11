/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 *
 * The documentation comments adapted from MDN Web Docs are © Mozilla Contributors and licensed separately, under
 * CC BY-SA 2.5, not Apache 2.0. See the NOTICE file.
 */

// NOTE: THIS FILE IS AUTO-GENERATED FROM THE WEB IDL OF 'touch-events', DO NOT EDIT!
// See generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt for details.

package org.w3c.dom

import kotlin.js.*
import kotlinx.browser.*
import org.w3c.dom.events.*

@JsName("Object")
public external interface TouchType : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val TouchType.Companion.DIRECT: TouchType get() = "direct".toJsString().unsafeCast<TouchType>()
public inline val TouchType.Companion.STYLUS: TouchType get() = "stylus".toJsString().unsafeCast<TouchType>()

public external interface TouchInit : JsAny {
    public var identifier: Int
    public var target: EventTarget
    public var clientX: Double?
    public var clientY: Double?
    public var screenX: Double?
    public var screenY: Double?
    public var pageX: Double?
    public var pageY: Double?
    public var radiusX: Float?
    public var radiusY: Float?
    public var rotationAngle: Float?
    public var force: Float?
    public var altitudeAngle: Double?
    public var azimuthAngle: Double?
    public var touchType: TouchType?
}

public fun TouchInit(identifier: Int, target: EventTarget, clientX: Double? = null, clientY: Double? = null, screenX: Double? = null, screenY: Double? = null, pageX: Double? = null, pageY: Double? = null, radiusX: Float? = null, radiusY: Float? = null, rotationAngle: Float? = null, force: Float? = null, altitudeAngle: Double? = null, azimuthAngle: Double? = null, touchType: TouchType? = null): TouchInit {
    val dictionary = newJsObject<TouchInit>()
    dictionary.identifier = identifier
    dictionary.target = target
    if (clientX != null) dictionary.clientX = clientX
    if (clientY != null) dictionary.clientY = clientY
    if (screenX != null) dictionary.screenX = screenX
    if (screenY != null) dictionary.screenY = screenY
    if (pageX != null) dictionary.pageX = pageX
    if (pageY != null) dictionary.pageY = pageY
    if (radiusX != null) dictionary.radiusX = radiusX
    if (radiusY != null) dictionary.radiusY = radiusY
    if (rotationAngle != null) dictionary.rotationAngle = rotationAngle
    if (force != null) dictionary.force = force
    if (altitudeAngle != null) dictionary.altitudeAngle = altitudeAngle
    if (azimuthAngle != null) dictionary.azimuthAngle = azimuthAngle
    if (touchType != null) dictionary.touchType = touchType
    return dictionary
}

/**
 * The Touch interface represents a single contact point on a touch-sensitive device. The contact point is commonly a
 * finger or stylus and the device may be a touchscreen or trackpad.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class Touch : JsAny {
    /**
     * The Touch() constructor creates a new Touch object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/Touch)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(touchInitDict: TouchInit)

    /**
     * The identifier read-only property of the Touch interface returns a value uniquely identifying this point of
     * contact with the touch surface. This value remains consistent for every event involving this finger's (or
     * stylus's) movement on the surface until it is lifted off the surface.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/identifier)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val identifier: Int

    /**
     * The read-only target property of the Touch interface returns the (EventTarget) on which the touch contact started
     * when it was first placed on the surface, even if the touch point has since moved outside the interactive area of
     * that element or even been removed from the document. Note that if the target element is removed from the
     * document, events will still be targeted at it, and hence won't necessarily bubble up to the window or document
     * anymore. If there is any risk of an element being removed while it is being touched, the best practice is to
     * attach the touch listeners directly to the target.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/target)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val target: EventTarget

    /**
     * The screenX read-only property of the Touch interface returns the X coordinate of the touch point relative to the
     * screen, not including any scroll offset.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/screenX)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val screenX: Double

    /**
     * The screenY read-only property of the Touch interface returns the Y coordinate of the touch point relative to the
     * screen, not including any scroll offset.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/screenY)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val screenY: Double

    /**
     * The Touch.clientX read-only property returns the X coordinate of the touch point relative to the viewport, not
     * including any scroll offset.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/clientX)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val clientX: Double

    /**
     * The Touch.clientY read-only property returns the Y coordinate of the touch point relative to the browser's
     * viewport, not including any scroll offset.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/clientY)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val clientY: Double

    /**
     * The Touch.pageX read-only property returns the X coordinate of the touch point relative to the viewport,
     * including any scroll offset.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/pageX)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val pageX: Double

    /**
     * The Touch.pageY read-only property returns the Y coordinate of the touch point relative to the viewport,
     * including any scroll offset.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/pageY)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val pageY: Double

    /**
     * The radiusX read-only property of the Touch interface returns the X radius of the ellipse that most closely
     * circumscribes the area of contact with the touch surface. The value is in CSS pixels of the same scale as
     * Touch.screenX.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/radiusX)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val radiusX: Float

    /**
     * The radiusY read-only property of the Touch interface returns the Y radius of the ellipse that most closely
     * circumscribes the area of contact with the touch surface. The value is in CSS pixels of the same scale as
     * Touch.screenX.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/radiusY)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val radiusY: Float

    /**
     * The rotationAngle read-only property of the Touch interface returns the rotation angle, in degrees, of the
     * contact area ellipse defined by Touch.radiusX and Touch.radiusY. The value may be between 0 and 90. Together,
     * these three values describe an ellipse that approximates the size and shape of the area of contact between the
     * user and the screen. This may be a relatively large ellipse representing the contact between a fingertip and the
     * screen or a small area representing the tip of a stylus, for example.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/rotationAngle)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val rotationAngle: Float

    /**
     * The Touch.force read-only property returns the amount of pressure the user is applying to the touch surface for a
     * Touch point.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/force)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val force: Float

    /**
     * The altitudeAngle read-only property of the Touch interface returns the angle between a transducer (a pointer or
     * stylus) axis and the X-Y plane of a device screen. The altitude angle describes whether the transducer is
     * perpendicular to the screen, parallel, or at some angle in between.
     *
     * Experimental: not available in Chrome and Firefox, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/altitudeAngle)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.CHROME, Browser.FIREFOX])
    public open val altitudeAngle: Float

    /**
     * The azimuthAngle read-only property of the Touch interface returns the angle between the Y-Z plane and the plane
     * containing both the transducer (pointer or stylus) axis and the Y axis. This represents the compass direction
     * that the transducer is pointing in relative to the device surface.
     *
     * Experimental: not available in Chrome and Firefox, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/azimuthAngle)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.CHROME, Browser.FIREFOX])
    public open val azimuthAngle: Float

    /**
     * The touchType read-only property of the Touch interface returns the type of device that triggered the touch, such
     * as a stylus, or direct touch from a finger.
     *
     * Experimental: not available in Chrome and Firefox, according to browser-compat-data.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/Touch/touchType)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    @ExperimentalWebApi(missingIn = [Browser.CHROME, Browser.FIREFOX])
    public open val touchType: TouchType
}

/**
 * The TouchList interface represents a list of contact points on a touch surface. For example, if the user has three
 * fingers on the touch surface (such as a screen or trackpad), the corresponding TouchList object would have one Touch
 * object for each finger, for a total of three entries.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchList)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public abstract external class TouchList : ItemArrayLike<Touch> {
    /**
     * The length read-only property indicates the number of items (touch points) in a given TouchList.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchList/length)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override val length: Int

    /**
     * The item() method returns the Touch object at the specified index in the TouchList.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchList/item)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    override fun item(index: Int): Touch?
}

public operator fun TouchList.get(index: Int): Touch? = getProperty(this, index)

public external interface TouchEventInit : EventModifierInit {
    public var touches: JsArray<Touch>?
    public var targetTouches: JsArray<Touch>?
    public var changedTouches: JsArray<Touch>?
}

public fun TouchEventInit(bubbles: Boolean? = null, cancelable: Boolean? = null, composed: Boolean? = null, view: Window? = null, detail: Int? = null, which: Int? = null, ctrlKey: Boolean? = null, shiftKey: Boolean? = null, altKey: Boolean? = null, metaKey: Boolean? = null, modifierAltGraph: Boolean? = null, modifierCapsLock: Boolean? = null, modifierFn: Boolean? = null, modifierFnLock: Boolean? = null, modifierHyper: Boolean? = null, modifierNumLock: Boolean? = null, modifierScrollLock: Boolean? = null, modifierSuper: Boolean? = null, modifierSymbol: Boolean? = null, modifierSymbolLock: Boolean? = null, touches: JsArray<Touch>? = null, targetTouches: JsArray<Touch>? = null, changedTouches: JsArray<Touch>? = null): TouchEventInit {
    val dictionary = newJsObject<TouchEventInit>()
    if (bubbles != null) dictionary.bubbles = bubbles
    if (cancelable != null) dictionary.cancelable = cancelable
    if (composed != null) dictionary.composed = composed
    if (view != null) dictionary.view = view
    if (detail != null) dictionary.detail = detail
    if (which != null) dictionary.which = which
    if (ctrlKey != null) dictionary.ctrlKey = ctrlKey
    if (shiftKey != null) dictionary.shiftKey = shiftKey
    if (altKey != null) dictionary.altKey = altKey
    if (metaKey != null) dictionary.metaKey = metaKey
    if (modifierAltGraph != null) dictionary.modifierAltGraph = modifierAltGraph
    if (modifierCapsLock != null) dictionary.modifierCapsLock = modifierCapsLock
    if (modifierFn != null) dictionary.modifierFn = modifierFn
    if (modifierFnLock != null) dictionary.modifierFnLock = modifierFnLock
    if (modifierHyper != null) dictionary.modifierHyper = modifierHyper
    if (modifierNumLock != null) dictionary.modifierNumLock = modifierNumLock
    if (modifierScrollLock != null) dictionary.modifierScrollLock = modifierScrollLock
    if (modifierSuper != null) dictionary.modifierSuper = modifierSuper
    if (modifierSymbol != null) dictionary.modifierSymbol = modifierSymbol
    if (modifierSymbolLock != null) dictionary.modifierSymbolLock = modifierSymbolLock
    if (touches != null) dictionary.touches = touches
    if (targetTouches != null) dictionary.targetTouches = targetTouches
    if (changedTouches != null) dictionary.changedTouches = changedTouches
    return dictionary
}

/**
 * The TouchEvent interface represents an UIEvent which is sent when the state of contacts with a touch-sensitive
 * surface changes. This surface can be a touch screen or trackpad, for example. The event can describe one or more
 * points of contact with the screen and includes support for detecting movement, addition and removal of contact
 * points, and so forth.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class TouchEvent : UIEvent {
    /**
     * The TouchEvent() constructor creates a new TouchEvent object.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/TouchEvent)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(type: String, eventInitDict: TouchEventInit = definedExternally)

    /**
     * touches is a read-only TouchList listing all the Touch objects for touch points that are currently in contact
     * with the touch surface, regardless of whether or not they've changed or what their target element was at
     * touchstart time.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/touches)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val touches: TouchList

    /**
     * The targetTouches read-only property is a TouchList listing all the Touch objects for touch points that are still
     * in contact with the touch surface and whose touchstart event occurred inside the same target element as the
     * current target element.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/targetTouches)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val targetTouches: TouchList

    /**
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/changedTouches)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val changedTouches: TouchList

    /**
     * The read-only altKey property of the TouchEvent interface returns a boolean value indicating whether or not the
     * alt (Alternate) key is enabled when the touch event is created. If the alt key is enabled, the attribute's value
     * is true. Otherwise, it is false.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/altKey)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val altKey: Boolean

    /**
     * The read-only metaKey property of the TouchEvent interface returns a boolean value indicating whether or not the
     * Meta key is enabled when the touch event is created. If this key is enabled, the attribute's value is true.
     * Otherwise, it is false.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/metaKey)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val metaKey: Boolean

    /**
     * The read-only ctrlKey property of the TouchEvent interface returns a boolean value indicating whether the control
     * (Control) key is enabled when the touch event is created. If this key is enabled, the attribute's value is true.
     * Otherwise, it is false.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/ctrlKey)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val ctrlKey: Boolean

    /**
     * The read-only shiftKey property of the TouchEvent interface returns a boolean value indicating whether or not the
     * shift key is enabled when the touch event is created. If this key is enabled, the attribute's value is true.
     * Otherwise, it is false.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/TouchEvent/shiftKey)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val shiftKey: Boolean

    /**
     * Experimental: browser-compat-data has no support data for it.
     */
    @ExperimentalWebApi(noSupportData = true)
    public open fun getModifierState(keyArg: String): Boolean

    public companion object {
        public val NONE: Short
        public val CAPTURING_PHASE: Short
        public val AT_TARGET: Short
        public val BUBBLING_PHASE: Short
    }
}
