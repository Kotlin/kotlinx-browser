/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl

data class SpecEntry(
    val spec: String,
    val packageName: String,
)

/**
 * The specs the generator processes, mapped to Kotlin package names; a definition is generated into its spec's
 * package (no per-definition overrides).
 */
val SPEC_ALLOWLIST: List<SpecEntry> = listOf(
    SpecEntry("html", "org.w3c.dom"),
    SpecEntry("dom", "org.w3c.dom"),
    SpecEntry("geometry", "org.w3c.dom"),
    SpecEntry("cssom-view", "org.w3c.dom"),
    SpecEntry("touch-events", "org.w3c.dom"),
    SpecEntry("uievents", "org.w3c.dom.events"),
    SpecEntry("pointerevents", "org.w3c.dom.pointerevents"),
    SpecEntry("cssom", "org.w3c.dom.css"),
    SpecEntry("css-masking", "org.w3c.css.masking"),
    SpecEntry("mediacapture-streams", "org.w3c.dom.mediacapture"),
    SpecEntry("clipboard-apis", "org.w3c.dom.clipboard"),
    SpecEntry("url", "org.w3c.dom.url"),
    SpecEntry("SVG", "org.w3c.dom.svg"),
    SpecEntry("webgl1", "org.khronos.webgl"),
    SpecEntry("webgl2", "org.khronos.webgl"),
    SpecEntry("xhr", "org.w3c.xhr"),
    SpecEntry("fetch", "org.w3c.fetch"),
    SpecEntry("FileAPI", "org.w3c.files"),
    SpecEntry("notifications", "org.w3c.notifications"),
    SpecEntry("fullscreen", "org.w3c.fullscreen"),
    SpecEntry("vibration", "org.w3c.vibration"),
    SpecEntry("hr-time", "org.w3c.performance"),
    SpecEntry("navigation-timing", "org.w3c.performance"),
    SpecEntry("service-workers", "org.w3c.workers"),
    SpecEntry("media-source", "org.w3c.dom.mediasource"),
    SpecEntry("encrypted-media", "org.w3c.dom.encryptedmedia"),
    // Split out of html, SVG and cssom after the legacy IDL snapshot; generated into the packages they had there.
    SpecEntry("websockets", "org.w3c.dom"),
    SpecEntry("svg-paths", "org.w3c.dom.svg"),
    SpecEntry("css-conditional", "org.w3c.dom.css"),
    // Dependencies of the specs above, generated so references to them resolve.
    SpecEntry("webidl", "org.w3c.dom"),
    SpecEntry("wai-aria", "org.w3c.dom"),
    SpecEntry("streams", "org.w3c.streams"),
    SpecEntry("referrer-policy", "org.w3c.fetch"),
    SpecEntry("performance-timeline", "org.w3c.performance"),
    SpecEntry("resource-timing", "org.w3c.performance"),
    SpecEntry("web-animations", "org.w3c.animations"),
    // Level 2 holds the timing members (Animation.startTime/currentTime, EffectTiming.duration/delay) and
    // AnimationPlaybackEvent since webref moved them out of level 1.
    SpecEntry("web-animations-2", "org.w3c.animations"),
    SpecEntry("webcrypto", "org.w3c.webcrypto"),
    SpecEntry("IndexedDB", "org.w3c.indexeddb"),
    SpecEntry("gamepad", "org.w3c.gamepad"),
    SpecEntry("webaudio", "org.w3c.webaudio"),
    SpecEntry("encoding", "org.w3c.encoding"),
    SpecEntry("css-font-loading", "org.w3c.css.fonts"),
    // Defines webcrypto's KeyUsage and KeyFormat enums since webref moved them there.
    SpecEntry("webcrypto-modern-algos", "org.w3c.webcrypto"),
)

/** A spec that allowlisted specs reference but that is deliberately not generated. */
data class ExcludedSpec(
    val spec: String,
    val reason: String,
)

/**
 * Specs referenced by the allowlist but not generated. Every reference into them is pruned from the surface
 * (members removed, union alternatives dropped) and listed in `surface-report.txt`. An entry that no longer prunes
 * anything fails the build, so this list can only shrink as specs are moved into [SPEC_ALLOWLIST].
 */
val EXCLUDED_SPECS: List<ExcludedSpec> = listOf(
    ExcludedSpec(
        "trusted-types",
        "Trusted Types alternatives are dropped from unions so HTML sinks stay String-typed, as in the legacy API; revisit with BCD filtering."
    ),
    ExcludedSpec("css-view-transitions", "View Transitions are not part of the basic surface yet."),
    ExcludedSpec("css-pseudo", "CSSPseudoElement is experimental."),
    ExcludedSpec("webgpu", "WebGPU is not part of the basic surface."),
    ExcludedSpec("webcodecs", "WebCodecs is not part of the basic surface."),
    ExcludedSpec("permissions", "Permissions API is not part of the basic surface yet."),
    ExcludedSpec("urlpattern", "URLPattern is not part of the basic surface yet."),
    ExcludedSpec("mathml-core", "MathML is not part of the basic surface."),
    ExcludedSpec(
        "css-typed-om",
        "CSS Typed OM is not part of the basic surface yet; dropping CSSNumericValue makes web-animations-2's CSSNumberish times Double, as document timelines report them."
    ),
    ExcludedSpec("animation-triggers", "Animation triggers are a draft; Animation.trigger and the trigger option are left out."),
)

/** A type defined by no spec in the corpus (an ECMAScript built-in) that is deliberately not provided. */
data class ExcludedType(
    val name: String,
    val reason: String,
)

/** Like [EXCLUDED_SPECS], for single built-in types. Same pruning and self-pruning rules. */
val EXCLUDED_TYPES: List<ExcludedType> = listOf(
    ExcludedType(
        "Float16Array",
        "Not provided by the hand-written typed arrays yet; ImageData.data stays Uint8ClampedArray as in the legacy API."
    ),
)

/**
 * A member whose IDL type browsers do not follow: the attribute or dictionary field [member] of [owner] is generated
 * with the IDL type [type] instead. Each entry must change exactly one member, or the build fails.
 */
data class TypeCorrection(
    val owner: String,
    val member: String,
    val type: String,
    val reason: String,
)

/**
 * CSSOM View defines these as `double` (its `partial interface MouseEvent` and `partial dictionary MouseEventInit`),
 * UI Events as `long`. Webref's curated IDL drops the CSSOM View versions as duplicates
 * (`ed/idlpatches/cssom-view.idl.patch`, csswg-drafts#4084); browsers follow CSSOM View for pointer events.
 */
private const val FRACTIONAL_COORDINATES =
    "CSSOM View defines it as double; webref's curated IDL drops that as a duplicate of UI Events' long " +
            "(idlpatches/cssom-view.idl.patch, csswg-drafts#4084). Pointer events report sub-pixel values " +
            "(Chromium: clientX = 10.5), which an Int holds wrongly on JS and truncates on Wasm."

/** See [TypeCorrection]. Applied by `correctTypes`, right after partials are merged. */
val TYPE_CORRECTIONS: List<TypeCorrection> = listOf("screenX", "screenY", "clientX", "clientY")
    .flatMap {
        listOf(
            TypeCorrection("MouseEvent", it, "double", FRACTIONAL_COORDINATES),
            TypeCorrection("MouseEventInit", it, "double", FRACTIONAL_COORDINATES),
        )
    }

/**
 * A declaration that browser-compat-data does not list as shipped by all of Chrome, Firefox and Safari, generated
 * without `@ExperimentalWebApi` anyway: [name] is an interface (`CSSStyleProperties`) or a member
 * (`Interface.member`). Each entry must keep a declaration from being marked, or the build fails.
 */
data class SupportedDespiteBcd(
    val name: String,
    val reason: String,
)

/** See [SupportedDespiteBcd]. */
val SUPPORTED_DESPITE_BCD: List<SupportedDespiteBcd> = listOf(
    SupportedDespiteBcd(
        "CSSStyleProperties",
        "Chrome returns these properties on a CSSStyleDeclaration (element.style); only the interface name is missing."
    ),
)

private val idbRequest = GenericDefinition(
    "IDBRequest", out("T"),
    reason = "The type of result depends on the operation that made the request.",
) { [T] ->
    member("result", T)
}

/** The results of the IndexedDB operations that make a request, as TypeScript's DOM library types them. */
private fun GenericMembers.indexedDbResults() {
    member("getAll", idbRequest.of(idl("sequence<any>")))
    member("getAllKeys", idbRequest.of(idl("sequence<any>")))
    member("getAllRecords", idbRequest.of(idl("sequence<IDBRecord>")))
    member("count", idbRequest.of(idl("unsigned long")))
    member("openCursor", idbRequest.of(idl("IDBCursorWithValue?")))
    member("openKeyCursor", idbRequest.of(idl("IDBCursor?")))
}

private val customEventInit = GenericDefinition(
    "CustomEventInit", invariant("T"),
    reason = "The detail of the CustomEvent it initializes.",
) { [T] ->
    member("detail", T)
}

private val customEvent = GenericDefinition(
    "CustomEvent", out("T"),
    reason = "detail is whatever the code that dispatched it passed.",
) { [T] ->
    member("detail", T)
    constructorArgument("eventInitDict", customEventInit.of(T))
}

private val messageEventInit = GenericDefinition(
    "MessageEventInit", invariant("T"),
    reason = "The data of the MessageEvent it initializes.",
) { [T] ->
    member("data", T)
}

private val messageEvent = GenericDefinition(
    "MessageEvent", out("T"),
    reason = "data is whatever was posted.",
) { [T] ->
    member("data", T)
    constructorArgument("eventInitDict", messageEventInit.of(T))
}

/**
 * Kotlin type parameters, which Web IDL does not have, and the members that use them: see [GenericDefinition].
 * Curated after TypeScript's DOM library. Every definition, member and argument named must exist and every type
 * must change, or generation fails.
 */
val GENERICS: List<GenericDefinition> = listOf(
    idbRequest,
    members("IDBOpenDBRequest", reason = "Its result is the database.") {
        parent(idbRequest.of(idl("IDBDatabase")))
    },
    members("IDBObjectStore", reason = "Typed request results.") { indexedDbResults() },
    members("IDBIndex", reason = "Typed request results.") { indexedDbResults() },
    customEventInit,
    customEvent,
    messageEventInit,
    messageEvent,
)
