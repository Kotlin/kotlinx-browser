/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 *
 * The documentation comments adapted from MDN Web Docs are © Mozilla Contributors and licensed separately, under
 * CC BY-SA 2.5, not Apache 2.0. See the NOTICE file.
 */

// NOTE: THIS FILE IS AUTO-GENERATED FROM THE WEB IDL OF 'web-animations-2', DO NOT EDIT!
// See generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt for details.

package org.w3c.animations

import kotlin.js.*
import kotlinx.browser.*
import org.w3c.dom.*

/**
 * Experimental: browser-compat-data has no support data for it.
 */
@ExperimentalWebApi(noSupportData = true)
public open external class GroupEffect : JsAny {
    public constructor(children: JsArray<out AnimationEffect>?, timing: Double)
    public constructor(children: JsArray<out AnimationEffect>?, timing: EffectTiming)
    public constructor(children: JsArray<out AnimationEffect>?)
    public open val children: AnimationNodeList
    public open val firstChild: AnimationEffect?
    public open val lastChild: AnimationEffect?
    public open fun clone(): GroupEffect
    public open fun prepend(vararg effects: AnimationEffect)
    public open fun append(vararg effects: AnimationEffect)
}

/**
 * Experimental: browser-compat-data has no support data for it.
 */
@ExperimentalWebApi(noSupportData = true)
public abstract external class AnimationNodeList : ItemArrayLike<AnimationEffect> {
    override val length: Int
    override fun item(index: Int): AnimationEffect?
}

public operator fun AnimationNodeList.get(index: Int): AnimationEffect? = getProperty(this, index)

/**
 * Experimental: browser-compat-data has no support data for it.
 */
@ExperimentalWebApi(noSupportData = true)
public open external class SequenceEffect : GroupEffect {
    public constructor(children: JsArray<out AnimationEffect>?, timing: Double)
    public constructor(children: JsArray<out AnimationEffect>?, timing: EffectTiming)
    public constructor(children: JsArray<out AnimationEffect>?)
    override fun clone(): SequenceEffect
}

@JsName("Object")
public external interface IterationCompositeOperation : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val IterationCompositeOperation.Companion.REPLACE: IterationCompositeOperation get() = "replace".toJsString().unsafeCast<IterationCompositeOperation>()
public inline val IterationCompositeOperation.Companion.ACCUMULATE: IterationCompositeOperation get() = "accumulate".toJsString().unsafeCast<IterationCompositeOperation>()

public external interface TimelineRangeOffset : JsAny {
    public var rangeName: String?
}

public fun TimelineRangeOffset(rangeName: String? = null): TimelineRangeOffset {
    val dictionary = newJsObject<TimelineRangeOffset>()
    if (rangeName != null) dictionary.rangeName = rangeName
    return dictionary
}

/**
 * The AnimationPlaybackEvent interface of the Web Animations API represents animation events.
 *
 * [MDN Reference](https://developer.mozilla.org/docs/Web/API/AnimationPlaybackEvent)
 *
 * © Mozilla Contributors, licensed under CC BY-SA 2.5
 */
public open external class AnimationPlaybackEvent : Event {
    /**
     * The AnimationPlaybackEvent() constructor of the Web Animations API returns a new AnimationPlaybackEvent object
     * instance.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/AnimationPlaybackEvent/AnimationPlaybackEvent)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public constructor(type: String, eventInitDict: AnimationPlaybackEventInit = definedExternally)

    /**
     * The currentTime read-only property of the AnimationPlaybackEvent interface represents the current time of the
     * animation that generated the event at the moment the event is queued. For browser-generated cancel events, the
     * value is null.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/AnimationPlaybackEvent/currentTime)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val currentTime: Double?

    /**
     * The timelineTime read-only property of the AnimationPlaybackEvent interface represents the time value of the
     * animation's timeline at the moment the event is queued. This will be unresolved if the animation was not
     * associated with a timeline at the time the event was generated or if the associated timeline was inactive.
     *
     * [MDN Reference](https://developer.mozilla.org/docs/Web/API/AnimationPlaybackEvent/timelineTime)
     *
     * © Mozilla Contributors, licensed under CC BY-SA 2.5
     */
    public open val timelineTime: Double?

    public companion object {
        public val NONE: Short
        public val CAPTURING_PHASE: Short
        public val AT_TARGET: Short
        public val BUBBLING_PHASE: Short
    }
}

public external interface AnimationPlaybackEventInit : EventInit {
    public var currentTime: Double?
    public var timelineTime: Double?
}

public fun AnimationPlaybackEventInit(bubbles: Boolean? = null, cancelable: Boolean? = null, composed: Boolean? = null, currentTime: Double? = null, timelineTime: Double? = null): AnimationPlaybackEventInit {
    val dictionary = newJsObject<AnimationPlaybackEventInit>()
    if (bubbles != null) dictionary.bubbles = bubbles
    if (cancelable != null) dictionary.cancelable = cancelable
    if (composed != null) dictionary.composed = composed
    if (currentTime != null) dictionary.currentTime = currentTime
    if (timelineTime != null) dictionary.timelineTime = timelineTime
    return dictionary
}
