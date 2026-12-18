# Development guide

How kotlinx-browser is built: where the declarations come from, how to regenerate them, and what the checks protect.
For the decision to read Web IDL through `webidl2.js`, see [front-end-decision.md](front-end-decision.md). For
the changes users see coming from the dukat-generated versions, see [migration-guide.md](migration-guide.md).

## What the library is

The library is Kotlin `external` declarations for the browser APIs (`org.w3c.*`, `org.khronos.webgl`), plus the
hand-written `kotlinx.browser` globals and typed arrays (`kotlinx.browser.typedarrays`), for **Kotlin/JS and Kotlin/Wasm from one source set**. The
declarations are generated from the specifications' Web IDL. There is one copy in `webMain`, with no `expect`/`actual`.

## Repository layout

| Path | What it is | Edit by hand? |
|---|---|---|
| `src/webMain/generated/` | Generated declarations, one file per spec, at `<package path>/<spec>.kt` | **No.** Regenerate |
| `src/webMain/kotlin/kotlinx/browser/declarations.kt` | `window`, `document`, `localStorage`, `sessionStorage` | Yes |
| `src/webMain/kotlin/org/w3c/dom/` | `ItemArrayLike` and `asList()`, `JsRecord` and `jsRecordOf` (Web IDL `record<K, V>`), `JsObjects.kt` (internal helpers the generated code calls) | Yes |
| `src/webMain/kotlin/kotlinx/browser/typedarrays/TypedArrays.kt` | ECMAScript built-ins Web IDL refers to (`ArrayBuffer`, typed arrays, `DataView`), external declarations for both targets | Yes |
| `src/jsMain/kotlin/kotlinx/browser/typedarrays/TypedArrays.js.kt` | JS-only factories and `set` overloads taking a Kotlin array (`Int8Array(arrayOf<Byte>(1))`), kept from the Kotlin/JS declarations | Yes |
| `src/{web,js,wasmJs}Main/kotlin/kotlinx/browser/typedarrays/arrayCopy*.kt`, `src/webTest/kotlin/arrayCopyTest.kt` | Typed-array ↔ Kotlin-array conversions and their test | **No.** `./gradlew :generator:generateUtils` |
| `src/webTest/kotlin/` | Runtime tests for both targets, on Node and in Playwright Chromium (`InteropTest`, `DomTest`, `SmokeTest`) | Yes |
| `api/kotlinx-browser.klib.api` | ABI dump for both targets in one file | **No.** `./gradlew updateKotlinAbi` |
| `generator/` | The generator (Kotlin/JVM, Gradle subproject `:generator`) | Yes |
| `package.json`, `package-lock.json` | The pinned generator inputs: `@webref/idl`, `@webref/events`, `@webref/css`, `webidl2`, `@mdn/browser-compat-data` | Only to bump them (see [Bumping webref](#bumping-webref)) |
| `mdn/summaries.json`, `mdn/commit` | MDN's summary of each Web API page, for the KDoc, and the `mdn/content` commit it is from. CC-BY-SA 2.5, see `NOTICE` | **No.** `./gradlew :generator:updateMdnSummaries` (see [KDoc](#kdoc)) |
| `NOTICE` | Attribution of the MDN content in the KDoc; packed into every published jar | When an attributed input changes |
| `scripts/` | `prepare-webref.js` (parses the pinned packages into JSON), `check-ir-roundtrip.js`, run by Gradle; `fetch-mdn.js`, run by `updateMdnSummaries` | Yes |
| `surface-report.txt` | Everything pruned from the allowlisted specs, and why | **No.** Regenerate |
| `docs/` | This guide, the migration guide, decision records | Yes |

The webref inputs are not committed. Before the generator runs, Gradle installs the packages pinned in
`package-lock.json` (`npmInstall`, which runs `npm ci`) and parses them into `generator/build/webref/`
(`prepareWebref`). Both tasks come from [gradle-node-plugin](https://github.com/node-gradle/gradle-node-plugin), which
downloads the Node.js version pinned in `generator/build.gradle.kts` into `generator/.gradle/nodejs/`, so no separate
Node installation is needed. A first build needs the npm registry; after that, the tasks are up to date until `package-lock.json` or the scripts
change.

## Commands

| Task | Command |
|---|---|
| Everything: compile, Node tests on both targets, generator tests, ABI check | `./gradlew check` |
| Library tests only | `./gradlew jsNodeTest wasmJsNodeTest jsBrowserTest wasmJsBrowserTest` |
| Generator tests only | `./gradlew :generator:test` |
| Regenerate the declarations and `surface-report.txt` | `./gradlew :generator:generateWebApi` |
| Regenerate the typed-array conversions | `./gradlew :generator:generateUtils` |
| Update the golden files after an intended generator change | `./gradlew :generator:test -PupdateGolden=true` |
| Update the ABI dump after an intended API change | `./gradlew updateKotlinAbi` |
| Install and parse the pinned webref packages into `generator/build/webref` | `./gradlew :generator:prepareWebref` (run automatically) |
| Render the IR back as Web IDL into `generator/build/idl-ir` | `./gradlew :generator:dumpIdlIr` |
| Check that the IR is lossless (part of `check`) | `./gradlew :generator:checkIrRoundTrip` |

`check` fails when anything committed is stale:

- **`GeneratedSourcesTest`:** `src/webMain/generated` differs from what the generator prints.
- **`GeneratedUtilsTest`:** the `arrayCopy*` files differ.
- **Golden tests:** a golden file in `generator/src/test/resources/golden/` differs.
- **`checkKotlinAbi`:** the ABI dump differs from the compiled library.
- **`checkIrRoundTrip`:** the IR, rendered back as Web IDL, no longer re-parses into the same webidl2 output.

The generator gets every location it reads or writes as a system property (`kotlinx.browser.webrefIdl`,
`…generatedSources`, `…surfaceReport`, …; see `GeneratorPaths` and `generator/build.gradle.kts`), so it does not
depend on the working directory. Run it and its tests through Gradle; outside Gradle, pass the properties with
`-D`. The committed files the generator tests read are declared as inputs of `:generator:test`, so a hand edit to any
of them reruns the tests instead of being skipped as up to date.

### After changing the generator

```shell
./gradlew :generator:generateWebApi
./gradlew :generator:generateUtils
./gradlew :generator:test -PupdateGolden=true
./gradlew updateKotlinAbi
./gradlew check
```

Then review the diffs of `src/webMain/generated`, the goldens, `surface-report.txt` and `api/kotlinx-browser.klib.api`.
The ABI diff is the user-visible change.

## The pipeline

```
@webref/idl, @webref/events, @webref/css, webidl2, BCD   (package-lock.json: exact versions and integrity hashes)
        │  :generator:npmInstall, :generator:prepareWebref   (gradle-node-plugin)
        ▼
generator/build/webref/webref-idl.json (parsed by webidl2.js), webref-events.json, webref-css.json, bcd-api.json
        │                                                    (not committed)    + mdn/summaries.json (committed)
        │  :generator:generateWebApi   (JVM)
        ▼
frontend ─► surface ─► lowering ─► backend ─► src/webMain/generated/**/*.kt, surface-report.txt   (committed)
```

All generator code is under `generator/src/main/kotlin/org/jetbrains/kotlin/tools/idl/`.

| Stage | Code | What it does |
|---|---|---|
| Inputs | `IdlInput.kt`, `Specs.kt` | `GeneratorPaths` (locations from system properties); `SPEC_ALLOWLIST` (spec → Kotlin package), `EXCLUDED_SPECS`, `EXCLUDED_TYPES`, `TYPE_CORRECTIONS`, `DICTIONARY_SOURCES`, `SUPPORTED_DESPITE_BCD` |
| Front-end | `frontend/WebIdl2JsonFrontend.kt` | Reads `webref-idl.json` into the IR (`ir/IdlIR.kt`). The IR is lossless: `checkIrRoundTrip` prints it back and compares |
| | `frontend/WebrefEvents.kt` | Which event each `on…` handler receives |
| | `frontend/WebDocs.kt` | The KDoc inputs: MDN page, deprecation and supporting browsers per declaration (BCD), MDN summaries |
| | `frontend/WebrefCss.kt` | Adds the CSS property attributes of `CSSStyleProperties`, which CSSOM defines in prose rather than IDL, as a partial interface |
| Surface | `surface/Surface.kt`, `surface/Builtins.kt` | Starts from the whole corpus. Keeps the allowlisted specs and prunes references into excluded specs and types (recorded in `surface-report.txt`). Any reference left unresolved fails generation |
| Lowering | `lowering/Lowering.kt` | In order: `mergePartials`, `correctTypes`, `simplifyTimerHandlers`, `resolveTypedefs`, `acceptValuesForPromises`, `acceptSourcesForDictionaries`, `UnionMarkers`, `expandUnionOverloads`, `GenericTypes`, `Shapes`, `EventHandlerTypes`, `Overrides` |
| Type mapping | `mapping/WasmTypeMapping.kt` | IDL type → Kotlin type, depending on position (`String` in a signature, `JsString` as a type argument) |
| Backend | `backend/KotlinBackend.kt` | Prints one Kotlin file per spec |

The lowerings, briefly:

- **`mergePartials`:** folds `partial interface`/`partial dictionary` declarations into the main definition.
- **`correctTypes`:** gives the members listed in `TYPE_CORRECTIONS` the type browsers actually use. Today these
  restore CSSOM View's `double` for `MouseEvent.clientX` and the like, which webref's curated IDL drops as duplicates
  of UI Events' `long`.
- **`simplifyTimerHandlers`:** `setTimeout`/`setInterval` take a `() -> Unit` handler and no `arguments` (KT-60392).
- **`resolveTypedefs`:** replaces every typedef with its type.
- **`acceptValuesForPromises`:** a `Promise<T>` argument becomes `(T or Promise<T>)`, also inside the sequences and
  records an argument holds, because Web IDL resolves a promise with any value it is given (`respondWith(response)`,
  `ClipboardItem(jsRecordOf("text/plain" to text))`). `Promise<any>` becomes `any`. Callback arguments and
  dictionary members keep the promise: the browser passes those, or may return the dictionary.
- **`acceptSourcesForDictionaries`:** an operation or constructor taking a dictionary of `DICTIONARY_SOURCES` gets
  one more overload where each such argument is the interface listed for it, required: `multiply(other:
  DOMMatrixReadOnly)` next to `multiply(other: DOMMatrixInit = definedExternally)`. Web IDL reads a dictionary
  argument's fields from any object, and a `DOMMatrix` has them all, but Kotlin cannot make the class implement the
  dictionary (`val a: Double` against `var a: Double?`). One overload per operation, not per argument (`DOMQuad`'s four
  points would make 81); in a union, also one a sequence holds, the interface is one more member. A sequence or
  record of the dictionary itself keeps it, rather than becoming `JsArray<out JsAny /* … */>`.
- **`UnionMarkers`:** a union whose members are all interfaces becomes an empty marker interface that every member
  extends. It is named after its typedef (`CanvasImageSource`) or after its members (`UnionElementOrText`).
- **`expandUnionOverloads`:** any other union in an argument becomes a set of overloads, one per alternative, none of
  them nullable. A nullable union, and an optional one followed by more arguments, also keeps a fallback overload
  taking the union itself: `null` resolves to it without ambiguity, and named arguments can skip it
  (`Response(init = …)`). Elsewhere a union becomes `JsAny`, followed by a comment with its alternatives as Kotlin
  types (`JsAny? /* Double | String */`), inside a type argument too (`JsArray<JsAny /* JsNumber | DOMPointInit */>`).
- **`Shapes`:** decides each Kotlin shape:
  - an interface with its own constructor → `open class`, without one → `abstract class`
  - mixins, callback interfaces and `[LegacyNoInterfaceObject]` interfaces (`SVGPathSegment`, no JS global) →
    `interface`
  - namespaces → `object`
  - `[LegacyFactoryFunction]` → its own `open class` (`Image`, `Audio`, `Option`)

  It also copies constants and statics into class companions, because Kotlin companions are not inherited.
- **`EventHandlerTypes`:** narrows `on…: ((Event) -> Unit)?` to the event actually fired, for example
  `(PointerEvent) -> Unit`.
- **`Overrides`:** marks what must be `override`, adds members a class inherits through more than one path, and drops
  members that clash with a supertype.
- **`GenericTypes`:** Web IDL has no generics, so which definitions take Kotlin type parameters
  (`IDBRequest<out T>`, `CustomEvent<out T>`, `MessageEvent<out T>` and their inits) and the member types that use
  them (`IDBObjectStore.count` returns `IDBRequest<unsigned long>`) are curated in `GENERICS`, after TypeScript's DOM library. Like `EventHandlerTypes`, it is a table beside the IR, which stays plain
  IDL; the backend asks it for the types it prints, and the lowered golden shows it as `// generic` comments. Any
  other reference to a generic definition gets `JsAny?` for each type parameter, as Kotlin has no default type
  arguments. It is built before `Shapes`, which adds the generic mixins an interface implements although the IDL
  does not include them (`TransformStream : GenericTransformStream<I, O>`).

### What the backend prints

| IDL | Kotlin |
|---|---|
| interface | `external open/abstract class`, or `external interface` for mixins, callback interfaces and `[LegacyNoInterfaceObject]` interfaces |
| dictionary | `external interface X : Parent` with a `var` per field, plus a factory `fun X(...)`. Required fields come first and have no default, then the optional ones; within each group, inherited fields come first, least derived first. The factory only sets the arguments that are not `null`, so absent members stay absent |
| enum | `@JsName("Object") external interface X : JsAny` with an empty companion; each value is `inline val X.Companion.V: X` (`RequestMode.CORS`). The `@JsName` points the companion at the JS global `Object`, because enums have no global of their own |
| constant on a class | `val` in the class companion, read from the JS class |
| constant on an interface | `inline val X.Companion.NAME: T get() = <IDL value>`, because an external interface's companion is not usable on Wasm |
| special getter/setter | `operator fun X.get/set` extension over the helpers in `JsObjects.kt` |
| operation taking a callback interface | An extra overload taking a Kotlin function. `addEventListener` and `MediaQueryList.addListener` are instead extensions that return `() -> Unit`, which removes the listener |
| namespace | `external object` |
| `sequence<T>`, `FrozenArray<T>` argument | `JsArray<out T>`, nested arrays too (`Headers(init: JsArray<out JsArray<out JsString>>)`): Web IDL copies an argument's array into a new list, so the callee only reads it, and an array of a narrower type is accepted (`Blob(parts)` with a `JsArray<JsString>`). Elsewhere `JsArray<T>` stays invariant: a result or a dictionary field is the caller's to change. In a generic class an `out R` still projects it with `in` (see `GENERICS` below) |
| `record<K, V>` | `JsRecord<V>`, hand-written: an object used as a map, with string keys. `out`, because the browser only reads it; nothing in the specs returns one, so it has no `get` |

Not printed yet: `iterable`/`maplike`/`setlike` declarations and deleters. Each leaves a `// not printed yet:` line in
the golden file.

## Changing what is generated

- **Add a spec:** add a `SpecEntry(spec, package)` to `SPEC_ALLOWLIST` in `Specs.kt`, then regenerate. Specs only
  referenced by allowlisted ones go into the "dependencies" part of the list.
- **Leave out a spec or a built-in type that an allowlisted spec references:** add it to `EXCLUDED_SPECS` or
  `EXCLUDED_TYPES` with a reason. References into it are pruned and listed in `surface-report.txt`: a union loses
  the excluded alternatives, and a member or definition that cannot be expressed without them is removed. A typedef
  of an excluded spec is expanded first, so `CSSNumberish` (`double or CSSNumericValue`, CSS Typed OM) becomes
  `double`. An entry that no longer prunes anything fails generation, so the lists can only shrink.
- **A member whose IDL type browsers don't follow:** add a `TypeCorrection` to `TYPE_CORRECTIONS` with the reason,
  and a `DomTest` showing the runtime value. An entry that no longer changes anything fails generation.
- **An interface that scripts pass for a dictionary** (`DOMMatrix` for `DOMMatrixInit`): add a `DictionarySource` to
  `DICTIONARY_SOURCES`. The interface must have an attribute for every field, and some argument must take the
  dictionary, or generation fails.
- **Type parameters:** add a `GenericDefinition` to `GENERICS` in `Specs.kt` (model in `Generics.kt`), with the
  members that use its type parameters; a definition that only uses those of others is `members(name) { … }`:
  ```kotlin
  private val idbRequest = GenericDefinition("IDBRequest", out("T"), reason = "…") { (T) -> member("result", T) }
  members("IDBObjectStore", reason = "…") { member("count", idbRequest.of(idl("unsigned long"))) }
  ```
  Prefer `out` for what the API only produces. A type parameter can have a bound (`out("T", bound = "Node")`); a
  reference without type arguments then gets the bound (`NodeList` is `NodeList<Node>`), and a member inherited from
  the generic definition gets the subclass's type argument (`HTMLFormControlsCollection.namedItem` returns
  `Element?`). Use `` `in` `` for what it only takes (`WritableStream<in W>`). An operation can take type arguments
  and type parameters of its own, and a class can give type arguments to a generic mixin it includes, or implement
  one the IDL does not include (a dictionary too, its fields overriding the mixin's attributes):
  ```kotlin
  operation("pipeThrough", invariant("T")) { (T) ->
      result(readableStream.of(T))
      argument("transform", genericTransformStream.of(R, T))
  }
  members("TextDecoderStream", reason = "…") { includes(genericTransformStream.of(idl("BufferSource"), idl("DOMString"))) }
  ```
  Kotlin checks that a type parameter is only used where its variance allows, which TypeScript does not; where an
  invariant type (a `JsArray`, a dictionary) holds one, the backend projects it (`tee(): JsArray<out
  ReadableStream<R>>`). A type parameter costs callers inference: a constructor
  call that passes nothing of type `T` needs it spelled (`CustomEvent<JsAny?>("x")`). An entry that matches nothing,
  or no longer changes a type, fails generation.
- **Packages:** every definition goes into its spec's package; there are no per-definition overrides.
- **A spec bug the backend must work around:** keep the workaround narrow, named and tested so that it fails once
  the spec is fixed. Example: `NOT_INDEXERS` in the backend, guarded by `notIndexersAreStillSpecial`.

## Bumping webref

```shell
# 1. Set the new exact versions in package.json. @webref/idl, @webref/events and @webref/css must come from the
#    same crawl: compare their publish times with `npm view @webref/idl time` (and the same for the others).
# 2. Update package-lock.json; any npm works:
npm install --package-lock-only
# 3. Regenerate and check; prepareWebref reruns because package-lock.json changed:
./gradlew :generator:generateWebApi
./gradlew :generator:test -PupdateGolden=true
./gradlew updateKotlinAbi
./gradlew check                   # includes checkIrRoundTrip: the IR still reads every spec losslessly
```

Review in this order:
1. `src/webMain/generated` and `surface-report.txt`: what changed upstream, and what is pruned now.
2. The ABI diff: what users get.
3. For a `@mdn/browser-compat-data` bump, the `@ExperimentalWebApi` lines in the generated diff (and the count
   pinned in `DocCommentsTest`): what browsers now ship or dropped. The ABI dump does not show them. A failing
   `SUPPORTED_DESPITE_BCD` entry means BCD caught up; remove it.

To see the raw upstream change, compare `generator/build/webref/` before and after the bump.

## CI and releases

The builds run on [TeamCity](https://teamcity.jetbrains.com/project/KotlinTools_KotlinxBrowser). The configuration
lives on the server, not in this repository.

| Configuration | Starts on | Does |
|---|---|---|
| **Build** | Every push to a branch | `./gradlew clean build`, which includes `check` |
| **Publish dev** | The Run button, on any branch | Publishes `<version>-dev-<N>` to `https://packages.jetbrains.team/maven/p/kt/kotlinx-dev` |
| **Publish to Central / Release** | The Run button, on a `vX.Y.Z` tag | Builds, signs and uploads to Maven Central, then publishes after approval |

Both publishing configurations depend on **Build** for the same commit: a red commit can't be published, and a
green one isn't tested twice.

**Why the CI build runs in Docker.** Build runs in `mcr.microsoft.com/playwright/java:v<playwright>-noble`, because
the agents lack Chromium's system libraries (`libatk` and others) and the browser tests can't start without them.
- Keep the image tag equal to the `playwright@` version in `kotlin-js-store/yarn.lock`. When a Kotlin upgrade
  changes it, update the image in Build.
- The image ships Java 25, so the Gradle wrapper must be 9.1 or newer. Gradle 9 also removed `-b`, so the Gradle
  step's "build file" field must stay empty.

### Dev builds

Open **Publish dev**, click **Run…**, pick the branch and run it. The version is `version` from `gradle.properties`
plus `-dev-<counter>`, for example `0.8.0-dev-12`. To use another suffix for a one-off build, change `versionSuffix`
in the Run dialog.

### Stable releases

1. **Prepare master.** In a PR:
   - set `version=X.Y.Z` in `gradle.properties`
   - complete `CHANGELOG.md`
   - add any user-visible breaks to the migration guide
   
   Merge it, and wait for a green **Build** on master.
2. **Tag the merge commit:**
   ```shell
   git tag vX.Y.Z && git push origin vX.Y.Z
   ```
   Release candidates use a suffix: `vX.Y.Z-RC1`.
3. **Run the release.** Open **Publish to Central / Release**, click **Run…**, and on the **Changes** tab pick the
   branch `vX.Y.Z`.
   - The first step fails unless the tag is `v<version>` or `v<version>-<suffix>` for the `version` in
     `gradle.properties`.
   - A new tag on an already-built commit has no pending changes, so no trigger fires for it. That's why the
     release starts with a click.
4. **Approve.**
   - The chain builds the signed artifacts, validates them against `artifacts/kotlinx-browser.txt`, and uploads
     them to the Central Portal. Up to this point you can drop the deployment on central.sonatype.com.
   - **Publish deployment** then waits for an approver. Publishing is irreversible: a version on Central can't be
     deleted or replaced.
5. **After publishing:**
   - Create the GitHub release from the tag.
   - Bump master to the next version, for example `0.7.1`. Gradle orders `0.7.1-dev-N` above `0.7.0`; if master
     stays at `0.7.0`, later dev builds would sort below the release.

**To test the release chain without publishing:**
1. Push a tag such as `vX.Y.Z-test1` and run Release on it.
2. Reject the approval and drop the deployment on central.sonatype.com.
3. Delete the tag with `git push origin :refs/tags/vX.Y.Z-test1`.

## KDoc

Every generated declaration that MDN documents gets KDoc: MDN's summary of the page, a deprecation note if BCD marks
it deprecated, the browsers that lack it if it is `@ExperimentalWebApi` (see
[Browser support](#browser-support-experimentalwebapi); such a declaration gets this note even without an MDN page),
"Available only in secure contexts." for `[SecureContext]`, and a link to the page.

- **Links and deprecation** come from `@mdn/browser-compat-data` (BCD, CC0), pinned in `package-lock.json` and
  extracted by `prepareWebref` into `bcd-api.json`. BCD keys are IDL names: `Element.getAttribute`, `URL.URL` for the
  constructor, `URL.canParse_static`, `Element.click_event` (used for `onclick`).
- **Summaries** come from MDN's `metadata.json`, which has no versioned release. `updateMdnSummaries` fetches it and
  writes the Web API summaries to `mdn/summaries.json` and the `mdn/content` commit to `mdn/commit`; both are
  committed, so the text is pinned and its changes are reviewed. Run it deliberately, then regenerate:
  ```shell
  ./gradlew :generator:updateMdnSummaries
  ./gradlew :generator:generateWebApi
  ./gradlew :generator:test -PupdateGolden=true
  ```
- **Licence.** The summaries are MDN prose under CC BY-SA 2.5 by Mozilla Contributors, not Apache 2.0.
  `NOTICE` covers `mdn/summaries.json` and the KDoc. Every MDN comment ends with its link and
  "© Mozilla Contributors, licensed under CC BY-SA 2.5"; the header of every generated file that has one says the
  comments are licensed separately; every published jar and klib contains `META-INF/NOTICE` and `META-INF/LICENSE`.
  Don't copy MDN text anywhere else in the repository.
- **Lookup** (`backend/DocComments.kt`): an interface by name; a member on its own interface, else, for a mixin member,
  on the interfaces that include the mixin and their ancestors, in `includes` order. So `ParentNode.append` is
  documented with MDN's page of `Document.append`. Dictionaries, enums and typedefs have no BCD entries.
- **Text:** a summary ending in a sentence that introduces a list (`…the following values:`) loses that sentence;
  `[`, `]`, `<`, `>`, `&`, `*/` and a leading `@` are escaped; lines are wrapped at 120 columns.

## Browser support: `@ExperimentalWebApi`

A declaration that not all of Chrome, Firefox and Safari ship is generated with `@ExperimentalWebApi`, a hand-written
`@RequiresOptIn` marker (warning level) in `kotlinx.browser`. Its arguments say why (`missingIn = [Browser.SAFARI]`,
or `noSupportData = true`), and so does its KDoc; the compiler's warning cannot, its text is fixed per marker. Nothing is
left out for lack of support: when the last browser ships an API, a BCD bump removes the mark, which breaks no one.
The library opts in for its own sources in `build.gradle.kts`.

- **Data.** `prepareWebref` adds to each `bcd-api.json` entry the browsers that ship it: in a release (not
  `preview`), not removed, not only behind a flag, with a prefix or under another name. A browser's mobile version
  counts for it (Firefox has touch events only on Android). A feature shipped under another name gets an entry of
  that name (`Window.pageXOffset` from `Window.scrollX`), and each CSS property's support (`css.properties.*`) is
  added as the member of `CSSStyleProperties` named after its camel-cased attribute; these entries have no MDN page,
  so the KDoc does not change.
- **Rule** (`backend/WebSupport.kt`): an interface or namespace, and each of its members, is marked unless one of its
  BCD entries lists all three browsers. A member is looked up as for the KDoc, then as a static (`CSS.escape_static`),
  as a global (`api.setTimeout`) for members of `Window` and worker scopes, and for an `on…` handler as its event on
  the interfaces `@webref/events` says fire it (`onplay`: `HTMLMediaElement.play_event`). No entry at all (drafts,
  old aliases) also marks it. Not checked: mixins, callback interfaces and their members, dictionaries, enums,
  callbacks and constants. Members of a marked declaration are not marked again; an `override` is checked on its
  own, because Kotlin does not carry the mark of the overridden member to it. Kotlin warns users of any declaration
  whose signature uses a marked type, so those need no mark of their own.
- **Exceptions.** `SUPPORTED_DESPITE_BCD` in `Specs.kt` names declarations that are marked by the data but work in
  every browser, each with its reason (`CSSStyleProperties`: Chrome returns the same properties on a
  `CSSStyleDeclaration`). An entry that keeps nothing from being marked fails generation.

Generation fails on anything unresolved or ambiguous, for example a new reference into a spec that isn't allowlisted,
or two enum values with the same Kotlin name. Resolve these explicitly; don't silence them.

## Tests

| Test | Where | Checks |
|---|---|---|
| Unit tests per stage | `generator/src/test/kotlin/org/jetbrains/kotlin/tools/idl/{frontend,surface,lowering,mapping,backend}` | Each pass on small IR built with `LoweringTestDsl`, and facts about the real corpus (`Real*Test`) |
| Golden slice | `GoldenSliceTest`, `RealLoweringTest`, `KotlinBackendTest` with `golden/*.idl`, `golden/kotlin-slice.kt` | A fixed set of definitions (`GOLDEN_SLICE`) as parsed IDL, as lowered IDL and as Kotlin |
| Up to date | `GeneratedSourcesTest`, `GeneratedUtilsTest` | Committed generated files equal fresh output |
| Runtime | `src/webTest/kotlin/InteropTest.kt` | The shapes the generator relies on actually work on JS and Wasm (Node and Chromium) |
| Browser | `src/webTest/kotlin/DomTest.kt` | The same against real DOM objects: casts to DOM classes, collections, events, dictionaries, CSS, enums (Chromium only) |
| ABI | `checkKotlinAbi` | `api/kotlinx-browser.klib.api` |

When adding a generated shape, add a runtime test if the shape depends on interop behavior: to `InteropTest` when
plain objects (`js("({})")`) or globals you install yourself can show it, to `DomTest` when it needs the real DOM.
The browser tests run in headless Chromium through Playwright (`browser { test { chromium(...) } }` of the Kotlin
Gradle plugin, no Karma); `kotlinInstallPlaywrightChromium` downloads the browser on first use, so a CI agent needs
network access or a cached Gradle user home.

## Platform behavior to know

These were all found by runtime tests; check them before relying on similar constructs.

- **Interface companions on Wasm:** a `val` in the companion of an `external interface` is not read from JS at all
  (it is `0`). On JS it is read from a global named after the interface. This is why interface constants are inline
  extensions holding the IDL value.
- **Casts on Wasm:** casting to an external *class* (`as`, or a generic `T` bound to one) is an `instanceof` check
  against the class's JS global. It throws if the global does not exist, for example `CSSStyleProperties` on Node or
  in browsers that have not shipped that name. Use `unsafeCast` where the object is known to be right.
- **`js()` on Wasm:** the declared parameter and return types decide the conversion at the boundary. That is why
  `JsObjects.kt` has one helper per key and value kind. In an expression-bodied function, a `js()` call must be a
  single expression: `= js("a; b;")` is a JS syntax error on Wasm.
- **Same function, same listener:** a Kotlin function passed twice is the same JS function on both targets, so the
  member `removeEventListener(type, f)` removes what `addEventListener(type, f)` added.
- **Node's `EventTarget` (22.0–26.2) does not remove capture listeners.** This is a Node bug, reproducible in plain
  JS. Tests use `capture = false`.
- **`COMPANION_OBJECT_IN_EXTERNAL_INTERFACE`:** the generated enums and interfaces with constants suppress it on the
  companion only. The compiler warns that this behavior is unspecified (172 warnings: 86 companions × 2 targets).

## Conventions

- Never edit generated files. Change the generator or its inputs and regenerate.
- Every generated file starts with `generatedFileHeader` (`generator/src/main/kotlin/org/jetbrains/kotlin/generators/helpers/header.kt`): fixed text
  and `\n`, so output is byte-identical on every date and OS.
- Source files carry the Apache 2.0 header pointing to "the LICENSE file" at the repository root.
- The library compiles in explicit API mode (`explicitApi()`): public declarations and members, generated or not,
  state `public` and their return types. Overrides are exempt, so the backend prints `public` on everything else.
- Generator failures list every problem at once (`LoweringException`, `SurfaceException`) instead of stopping at the
  first.
