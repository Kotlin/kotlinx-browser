/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

// NOTE: THIS FILE IS AUTO-GENERATED FROM THE WEB IDL OF 'fullscreen', DO NOT EDIT!
// See generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/generateWebApi.kt for details.

package org.w3c.fullscreen

import kotlin.js.*
import org.w3c.dom.*

@JsName("Object")
public external interface FullscreenNavigationUI : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val FullscreenNavigationUI.Companion.AUTO: FullscreenNavigationUI get() = "auto".toJsString().unsafeCast<FullscreenNavigationUI>()
public inline val FullscreenNavigationUI.Companion.SHOW: FullscreenNavigationUI get() = "show".toJsString().unsafeCast<FullscreenNavigationUI>()
public inline val FullscreenNavigationUI.Companion.HIDE: FullscreenNavigationUI get() = "hide".toJsString().unsafeCast<FullscreenNavigationUI>()

@JsName("Object")
public external interface FullscreenKeyboardLock : JsAny {
    @Suppress("COMPANION_OBJECT_IN_EXTERNAL_INTERFACE")
    public companion object
}

public inline val FullscreenKeyboardLock.Companion.BROWSER: FullscreenKeyboardLock get() = "browser".toJsString().unsafeCast<FullscreenKeyboardLock>()
public inline val FullscreenKeyboardLock.Companion.NONE: FullscreenKeyboardLock get() = "none".toJsString().unsafeCast<FullscreenKeyboardLock>()

public external interface FullscreenOptions : JsAny {
    public var keyboardLock: FullscreenKeyboardLock?
    public var navigationUI: FullscreenNavigationUI?
}

public fun FullscreenOptions(keyboardLock: FullscreenKeyboardLock? = null, navigationUI: FullscreenNavigationUI? = null): FullscreenOptions {
    val dictionary = newJsObject<FullscreenOptions>()
    if (keyboardLock != null) dictionary.keyboardLock = keyboardLock
    if (navigationUI != null) dictionary.navigationUI = navigationUI
    return dictionary
}
