/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.w3c.dom

import kotlin.js.JsAny

/**
 * A JS object used as a map from string keys to values of type [V]: Web IDL's `record<K, V>`, whose keys are always
 * strings. The browser only reads it, so it is covariant. Build one with [jsRecordOf]:
 *
 * ```kotlin
 * Headers(jsRecordOf("Content-Type" to "text/plain".toJsString()))
 * ```
 */
public external interface JsRecord<out V : JsAny?> : JsAny

/**
 * A [JsRecord] with [entries] as its properties, in order. A later entry with the same key replaces an earlier one,
 * as in a JS object literal.
 */
public fun <V : JsAny?> jsRecordOf(vararg entries: Pair<String, V>): JsRecord<V> {
    // A local variable, not `apply`: KT-90953.
    val record = newJsObject<JsRecord<V>>()
    for ([key, value] in entries) {
        setProperty(record, key, value)
    }
    return record
}
