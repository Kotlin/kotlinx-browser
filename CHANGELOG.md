# Changelog

## 0.7.0

The declarations are now generated from current Web IDL (the pinned [webref](https://github.com/w3c/webref)
packages) instead of the dukat-generated 2017–2019 snapshot, and one `webMain` source set serves both Kotlin/JS and
Kotlin/Wasm.

This release is **source- and binary-incompatible** with 0.6.0 and earlier. See the
[migration guide](docs/migration-guide.md). 0.6.0 keeps the old, dukat-generated declarations.

### Requirements

- Kotlin 2.5.0 or newer.
- Kotlin/JS: set `kotlin.js.stdlib.dom.api.included=false` in `gradle.properties`. Otherwise the Kotlin Gradle
  plugin's `kotlin-dom-api-compat`, which declares the same `org.w3c.*` names, silently takes precedence over this
  library for every name both declare.

### Highlights

- Kotlin/JS support: the same declarations for `js` and `wasmJs`, usable from `webMain`.
- Signatures follow today's specs: unions become overloads, `dynamic` is gone, `on…` handlers take the event that
  is actually fired (`onclick: ((PointerEvent) -> Unit)?`), and indexed and named getters and setters are operators.
- New APIs: Web Animations, Web Crypto, IndexedDB, Gamepad, Web Audio, Encoding and CSS Font Loading, each in its
  own package, plus about 200 newer declarations in the existing ones (Streams, `AbortController`,
  `OffscreenCanvas`, WebGL 2, the Navigation API, popovers, …).
- Typed arrays moved to `kotlinx.browser.typedarrays` (KT-57303), with a `TypedArray` supertype, unsigned element
  types, `UByte`-based `Uint8ClampedArray` conversions (KT-12815) and fixed `DataView` unsigned accessors.
- `setTimeout`/`setInterval` take `() -> Unit` (KT-60392); `MouseEvent` coordinates are `Double`.
- Members whose type conflicts with the inherited one (`SVGElement.className`, …) are deprecated with level `ERROR`
  instead of failing at runtime (KT-16008).
- Dictionary factories no longer go through `apply` (KT-90953).
- IndexedDB requests, `CustomEvent`, `MessageEvent`, `NodeList`, `HTMLCollection` and streams take a type
  parameter: `store.count()` is an `IDBRequest<JsNumber>`, `CustomEvent<T>.detail` is a `T`, `table.rows` is an
  `HTMLCollection<HTMLTableRowElement>`, `response.body` is a `ReadableStream<Uint8Array>`, and
  `pipeThrough(TextDecoderStream())` compiles.
- KDoc from MDN Web Docs summaries, licensed under CC BY-SA 2.5 (see `NOTICE`).
- APIs that not all of Chrome, Firefox and Safari ship, according to browser-compat-data, are marked
  `@ExperimentalWebApi`: using them is a warning until you opt in, and the annotation's `missingIn` and their KDoc
  say which browsers lack them.
