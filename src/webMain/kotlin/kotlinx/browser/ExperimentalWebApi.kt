/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package kotlinx.browser

/**
 * Marks a browser API that is not available in all of Chrome, Firefox and Safari (desktop or mobile), according to
 * the browser-compat-data release the declarations were generated from. [missingIn] lists the browsers that lack
 * it; [noSupportData] is set instead when browser-compat-data has no data for it (drafts, old aliases). The KDoc of
 * each marked declaration says the same.
 *
 * Using it is a warning unless opted in with `@OptIn(ExperimentalWebApi::class)`, or for a whole module with
 * `compilerOptions { optIn.add("kotlinx.browser.ExperimentalWebApi") }`. The mark goes away when every browser
 * ships the API, so opting in never has to be undone.
 */
@RequiresOptIn(
    message = "This browser API is not available in all of Chrome, Firefox and Safari: see its documentation.",
    level = RequiresOptIn.Level.WARNING,
)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.CONSTRUCTOR,
)
@MustBeDocumented
public annotation class ExperimentalWebApi(
    val missingIn: Array<Browser> = [],
    val noSupportData: Boolean = false,
)

/** A browser [ExperimentalWebApi] checks, with its mobile version (Chrome for Android, Firefox for Android, iOS Safari). */
public enum class Browser {
    CHROME,
    FIREFOX,
    SAFARI,
}
