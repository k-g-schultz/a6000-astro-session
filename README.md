# A6000 Astro Session

A guided astrophotography capture app that runs directly on Sony PlayMemories
Camera Apps (PMCA) bodies. The first target is the Sony **ILCE-6000 / a6000
running firmware 3.21**.

> [!WARNING]
> This is pre-alpha software built on reverse-engineered, undocumented camera
> APIs. The APK builds and the session logic is unit-tested, but this fork has
> **not yet been installed or field-tested on the a6000**. Do not install it on
> a camera containing irreplaceable images. CI artifacts are debug-signed test
> builds, not stable releases, and may not upgrade cleanly between workflow runs.

## Current milestone

The first usable slice guides one capture session through:

1. configure interval, light-frame count, dark-frame count and start delay;
2. capture the light frames with the existing fixed-grid engine;
3. wait for the final card write;
4. prompt the photographer to cap the lens without changing exposure or ISO;
5. capture the dark frames;
6. show separate light, dark and total stored-frame counts.

The app retains the upstream intervalometer's timed/BULB exposure controls,
ISO and aperture controls, busy-camera hold, power-saving mode, logging and
single-shot test action.

## Status

- [x] Reproducible Android build on JDK 17 / SDK 34
- [x] Unique app ID, so it can coexist with the upstream Intervalometer
- [x] Unit-tested light → dark → complete workflow
- [x] Configurable dark-frame count, including `OFF`
- [x] Guided on-camera light/dark prompts
- [x] Missing/aborted frames stop the workflow instead of claiming completion
- [x] Capture-generation fence rejects stale/duplicate store callbacks
- [x] Camera-awake heartbeat continues through the cap-lens prompt
- [x] Lint, dependency checksums and Gradle wrapper validation in CI
- [ ] Install and launch on the a6000
- [ ] Verify 10 RAW light frames reach the card
- [ ] Verify the light-to-dark transition on camera
- [ ] Verify 30-second and timed BULB sequences
- [x] Incremental per-session CSV manifest with `LIGHT` / `DARK` labels
- [ ] Add a6000-specific card-write fallback if the store callback lacks filenames
- [ ] Add focus magnification, night-view enhancement and histogram tools

## Camera controls

The camera has no touchscreen. Use:

- `LEFT` / `RIGHT`: select a category or change a value
- `DOWN`: open and move through category items
- `UP`: move back toward the category bar
- `ENTER`: edit custom values; hold for help
- `S1`: autofocus while live view is active
- `S2`: start the light run, then start darks at the prompt
- `TRASH`: stop a run or exit

After an abandoned capture, the next shot may wait up to 30 seconds while the
app quarantines late firmware store callbacks. This is deliberate: a stale
callback must never be counted as a frame in the next batch.

## Session manifests

Each guided session creates `/sdcard/ASTROSESSION/SESSION-<timestamp>.csv`.
Rows are flushed and synced immediately and include frame type/number, target count,
stored/cancelled/timeout status, fire time, store latency and sequence,
filename when the firmware supplies it, and the displayed exposure/ISO/F
values. Event rows mark light completion, dark start, final completion, abort,
or abandonment. The app never renames or moves image files.

The sky exposures are the **light frames**. Darks are captured afterward with
the lens capped and the same exposure and ISO. Turn the camera's Long Exposure
NR off before a session; otherwise the camera performs its own equally long
dark exposure after each light and blocks the next frame.

## Build

Requirements:

- JDK 17
- Android SDK platform 34 and build-tools 34.0.0

```sh
cd intervalometer
./gradlew test lintDebug assembleDebug
```

Output:

```text
app/build/outputs/apk/debug/AstroSession-0.1.0-alpha.1.apk
```

The app deliberately targets API 10 behavior and avoids AndroidX for PMCA
compatibility. That target is not the firmware version: the tested upstream
Sony runtime reported Android 4.1.2 (API 16). Sony Scalar API stubs and the
OpenMemories Framework are vendored under `intervalometer/third_party/`.

## Installing for a camera test

Installation uses [Sony-PMCA-RE](https://github.com/ma1co/Sony-PMCA-RE) over
USB. Treat installation as a deliberate test step, not part of the normal
build:

```sh
pmca-console info
pmca-console install -f app/build/outputs/apk/debug/AstroSession-0.1.0-alpha.1.apk
```

The package ID is `com.kgschultz.astrosession`, so it does not replace the
upstream `com.jpc.intervalometer` app. Logs are written to
`/sdcard/ASTROSESSION/LOG.TXT`.

## Project provenance

This project is a derivative of
[CheeseCube312/Sony-PMCA-Intervalometer](https://github.com/CheeseCube312/Sony-PMCA-Intervalometer),
which supplied the field-tested interval engine, PMCA camera integration,
exposure controls and legacy Android build. GitHub retains the complete fork
history. See [NOTICE.md](NOTICE.md) for attribution.

The first a6000 hardware test is intentionally a gate: the project will not
claim a6000 compatibility until exact file counts and logs have been checked
on the real camera. The reproducible procedure is in
[`docs/A6000-HARDWARE-TEST.md`](docs/A6000-HARDWARE-TEST.md).

## License

MIT. The original copyright notices and third-party licenses are retained.
