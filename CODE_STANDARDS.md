# Code standards

These rules apply to every change in this repository, by people and by agents. Reviewers check pull requests against them. `AGENTS.md` covers workflow, releases, security and performance; this file covers how the code itself is written.

"Must" rules always hold. "Should" rules hold unless the pull request explains why not.

Some existing code was written before these rules and does not follow them yet. The rules apply to all new and changed code. When a change touches code that breaks a rule, bring that code up to standard in the same pull request where it is in scope; otherwise leave it for a separate clean-up issue.

## What is enforced automatically

| Rule | Check |
| --- | --- |
| Kotlin compiles | `./gradlew compileDebugKotlin` |
| Unit tests pass | `./gradlew testDebugUnitTest` |
| Accessibility and security lint issues set to `error` in `app/lint.xml` (content descriptions, keyboard-inaccessible widgets, exported components, debug mode, JavaScript in web views) | `./gradlew lintDebug` |

There is no CI build for pull requests, so run these locally before pushing. Everything else here is checked in review. A rule that review keeps catching should become a check. The docs site in `site/` is a separate project and is not covered by these checks.

## Reuse and deduplication

Duplicated code is a defect. Two copies drift apart, and the next fix lands in only one of them.

- You must search for existing code before writing new code. Look in `components/` for Compose components, `activities/ui/theme/` and `theme/Dimens.kt` for colours, type, shapes and spacing, `utils/` and `service/utils/` for helpers, `backend/preferences/PreferenceManager.kt` for preference keys, and the package that already owns the behaviour (for example `service/scanning/`, `service/gestures/`, `pc/`).
- You must not copy and adapt a block of logic, a composable or test setup. When a second place needs the same behaviour, extract it into a shared function, composable, class or file and make both places use it, in the same pull request.
- Shared code lives where its callers can reach it:
  - Compose components and patterns used by more than one screen: `components/`.
  - Colours, typography, shapes and dimensions: the theme in `activities/ui/theme/` and `theme/Dimens.kt`. Screens must not hard-code a colour or a repeated size.
  - Preference keys: constants in `PreferenceManager`. Read and write preferences through it, not through a second `SharedPreferences` wrapper.
  - User-facing text: `res/values/strings.xml`, read with `stringResource` or `Context.getString`.
  - Telemetry and error reporting: `Logger` and `SentryReporter`, which apply the opt-in gate. Do not call Timberlogs or Sentry directly.
  - Logic shared by the accessibility service and the app screens: a plain Kotlin class or function that neither depends on, so it is written once.
- You should express repeated cases as data (an enum with properties, a map or a list of entries) and one piece of code that reads it, instead of repeating a `when` branch per case.
- Constants, limits, timeouts and defaults must be defined once and referenced. Do not repeat a magic number or a user-facing string in two places.
- When you replace code, delete the old version in the same pull request. Do not leave dead code, commented-out code, unused resources or unused parameters behind.
- Do not build an abstraction for a single caller "in case". Extract when the second caller arrives.

## General

- Names say what something is or does, in full words. Use the domain terms the app already uses (switch, scan, scan mode, technique, menu, gesture, profile, pairing).
- Functions do one thing. If a function needs a comment to separate its stages, split it.
- Code should explain itself through names and structure. Add a comment only to explain a non-obvious why: an invariant, an Android or OEM quirk, or a security reason, next to the code it protects.
- A `TODO` must link a GitHub issue.
- Handle errors where they can be handled; otherwise pass them up with context. Never silently swallow an exception.
- Keep each pull request to its issue. Unrelated clean-ups go in their own issue.

## Kotlin

### Types and null safety

- You must not use the `!!` operator outside tests. Use `?.`, `?:`, `let`, an early return, or `requireNotNull`/`checkNotNull` with a message where the value is guaranteed by an invariant the message states.
- You should avoid unchecked `as` casts. Use `as?` with handling, or `is` checks and smart casts.
- Model states with sealed interfaces or enums, not several nullable fields or booleans that can contradict each other. Use `when` as an expression over them without an `else` branch, so a new case fails to compile.
- Prefer enums or sealed types to boolean parameters and to strings or ints that hold a fixed set of values.
- Use value classes or distinct types for values that are easy to mix up, such as identifiers and units.
- Prefer `val` to `var`, and read-only `List`, `Map` and `Set` in public APIs. Expose a `StateFlow`, not a `MutableStateFlow`.
- Keep visibility as narrow as possible. Use `private` or `internal` unless another package needs the item.
- Avoid `lateinit` where the value can be passed into the constructor or made nullable with handling.
- Data from outside the type system (JSON, preferences, intents, Bluetooth, the network) is parsed into a declared type and checked before use where it can be wrong.

### Errors

- Code must not crash on input from the network, Bluetooth, the camera, the OS, preferences or the user. Catch the specific exception, or use `runCatching` and handle the failure.
- Do not catch `Exception` or `Throwable` and ignore it. If a failure is expected and safe to skip, say why in a comment. Otherwise log it through `Logger` or report it through `SentryReporter`.
- Do not catch `CancellationException` without rethrowing it. A `runCatching` around a suspend call must rethrow it.
- Error and log messages must not contain typed text, screen content, tokens, keys or other personal data (see `AGENTS.md`).
- Use `@Suppress` only on the smallest item, and only with a comment saying why.

### Coroutines and threading

- Launch coroutines in a scope tied to a lifecycle (`viewModelScope`, `lifecycleScope`, or a service scope that is cancelled in `onDestroy`). You must not use `GlobalScope`.
- Use `Dispatchers.Default` for CPU work and `Dispatchers.IO` for disk and network. Keep the main thread for UI and accessibility calls that require it.
- You must not use `runBlocking` on the main thread or inside the accessibility service.
- Put a timeout on work that waits on something outside the app (the network, Bluetooth, the camera, an accessibility tree walk).
- Collect flows with lifecycle awareness (`collectAsStateWithLifecycle`, `repeatOnLifecycle`).

### Accessibility service

- Keep work in `onAccessibilityEvent` and key handlers short. Move tree walks and heavy work off the main thread, debounce high-frequency events, and stop early on oversized trees.
- Do not keep `AccessibilityNodeInfo` objects in long-lived state. A node can go stale once the screen changes, so check or refresh it before acting on it.
- Release everything the service acquires (overlays, camera, listeners, wake locks, coroutines) in the shared teardown path, so `onUnbind` and `onDestroy` cannot drift apart.
- Do not hold a `Context`, `View` or `Activity` in a long-lived object. Use the application context or a weak reference.

### Dependencies

- A new library needs a reason in the pull request. Prefer the Android SDK, Kotlin standard library and libraries already in `gradle/libs.versions.toml`.
- Add versions to `gradle/libs.versions.toml`, not inline in `build.gradle.kts`.

## Compose

- Build screens from the components in `components/`. Add a missing pattern there rather than styling a one-off version in a screen.
- Use `MaterialTheme.colorScheme`, `MaterialTheme.typography` and the shared dimensions. Do not hard-code colours or text sizes.
- Composables take state and callbacks as parameters. Keep business logic in a ViewModel or a plain class, not in the composable.
- Derive values from state during composition (or with `derivedStateOf`). Do not store a value in state that can be computed from other state.
- Every interactive element must be reachable and usable by switch scanning, TalkBack and a keyboard: real clickable controls with the right role, a content description or label on every control, touch targets of at least 48 dp, and layouts that still work at large font sizes.
- Side effects go in `LaunchedEffect` or `DisposableEffect` with the right keys. A `DisposableEffect` that registers a listener must remove it in `onDispose`.
- External links open with `Intent.ACTION_VIEW` and `toUri()`.

## Tests

- Unit tests use JUnit and `kotlinx-coroutines-test` in `app/src/test/`. Instrumented tests go in `app/src/androidTest/`.
- Test behaviour through public functions, not private internals.
- Put logic that needs testing in plain Kotlin classes that do not need an Android device, and test those.
- Share fakes and fixtures through a file next to the tests (as `ForwardingFakes.kt` and `PcRemoteFixtures.kt` do) instead of repeating setup. Add one when two test files need the same setup.
- Keep each test to the minimum setup that shows the behaviour.

## Review checklist

Reviewers check each pull request for:

1. Duplicated logic, composables, constants, strings or test setup that should be shared, and existing helpers or components the change should have used.
2. Any `!!`, unchecked `as` cast, `when` with an `else` that hides a new case, or `@Suppress` without a reason.
3. Swallowed exceptions, `GlobalScope`, `runBlocking` on the main thread, or work in the accessibility service that could cause an ANR.
4. Hard-coded colours, sizes or user-facing text, and controls that switch, TalkBack or keyboard users cannot reach.
5. Dead code, commented-out code, unused resources, or a `TODO` without an issue link.
6. Every item in `AGENTS.md` under Review Readiness, Security Best Practices and Performance Considerations.

## Sources

These standards draw on:

- [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- [Android Kotlin style guide](https://developer.android.com/kotlin/style-guide)
- [Coroutines best practices on Android](https://developer.android.com/kotlin/coroutines/coroutines-best-practices)
- [Compose API guidelines](https://android.googlesource.com/platform/frameworks/support/+/androidx-main/compose/docs/compose-api-guidelines.md)
- [Thinking in Compose](https://developer.android.com/develop/ui/compose/mental-model) and [Side-effects in Compose](https://developer.android.com/develop/ui/compose/side-effects)
- [Accessibility in Compose](https://developer.android.com/develop/ui/compose/accessibility)
- [Android Lint checks](https://googlesamples.github.io/android-custom-lint-rules/checks/index.md.html)
