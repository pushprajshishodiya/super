# Contributing

Thanks for looking at this project. It's currently a scaffold — module
structure and DI wiring are in place, most feature logic is not (see the
"What's real vs. stubbed" table in `README.md`).

## Before you start

1. Read `README.md` for the module map and suggested build order.
2. Read `docs/API.md` for the contracts you'll be implementing against
   (`FeatureApi`, `PeerTransport`, `SuperResult`, etc.).
3. Check open issues before starting a feature, so two people don't build
   the same `TODO` at once.

## Setting up

1. Android Studio (Koala/2024.1+), SDK 34, JDK 17.
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir`.
3. Open the project; let Gradle sync (and regenerate the wrapper jar if
   prompted).

## Workflow

1. Branch off `main`: `feature/<short-name>` or `fix/<short-name>`.
2. Keep changes scoped to one module where possible — the module
   boundaries exist so features can be built independently.
3. Add unit tests for anything in a `core:*` module's public API. Add
   Compose UI tests for new screens where practical.
4. Run `./gradlew testDebugUnitTest lint` locally before opening a PR —
   the same checks run in CI (`.github/workflows/android-ci.yml`).
5. Open a PR against `main` using the PR template. Link the issue it
   closes, if any.

## Code style

- Kotlin official style (`kotlin.code.style=official` is already set in
  `gradle.properties`).
- Favor constructor injection + `@Inject` over field injection.
- Every feature module's public surface should stay to exactly the
  `<Name>Feature` object — don't let other modules reach into a feature's
  internal `ViewModel` or repository classes directly.
- Comment `TODO`s with what real API/library should replace the stub
  (see `core/network/TransportBackends.kt` for the pattern), not just
  `// TODO: implement`.
- XML comments (`AndroidManifest.xml`, resource files) can never contain
  `--` anywhere in the body, only as the `<!--`/`-->` delimiters
  themselves -- an em dash written as `--` inside a comment breaks the
  manifest merger with a parse error, not a lint warning. Use `:`, `;`,
  or a real em dash character (`—`) instead. Run
  `python3 -c "import xml.etree.ElementTree as ET; ET.parse('path/to/file.xml')"`
  on any manifest/resource file you hand-edit if you're unsure.

## Security-sensitive changes

Anything touching `core:security`, `core:network`'s handshake, or a
feature that requests a sensitive permission (SMS, call log, camera,
notifications) should be checked against
`docs/SECURITY_CHECKLIST.md` before merging.
