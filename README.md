# HouseLights

HouseLights is a native Android MVP for viewing and controlling smart-home lights with a provider-agnostic architecture.

The app is designed to run in three modes:

- Demo mode with a realistic fake provider for emulator use, previews, and tests
- Google Home mode for real-device integration once local setup is complete
- Degraded mode when Google Home setup is missing, where the app still builds and runs without crashing

## Stack

- Kotlin
- Jetpack Compose
- Material 3
- Hilt
- Navigation Compose
- Room
- DataStore
- Gradle Kotlin DSL

## Module layout

- `:app` hosts the Compose app shell, navigation, feature screens, and ViewModels
- `:core:model` contains provider-neutral domain models
- `:core:data` contains repositories, Room cache, DataStore settings, and provider selection logic
- `:core:designsystem` contains the shared Compose theme and UI primitives
- `:core:testing` contains shared test helpers
- `:integration:provider-api` contains the provider contracts and provider metadata
- `:integration:provider-fake` contains the fully usable demo provider
- `:integration:provider-googlehome` contains the isolated Google Home seam and degraded fallback

## Current status

This repository now contains the initial Android project scaffold, fake-provider-first architecture, and an isolated Google Home provider seam.

The Google Home provider is intentionally degraded until a human supplies:

- Google Home Android SDK artifacts
- OAuth credentials
- a physical Android device with Google Play services
- a configured Google Home environment with supported light devices

## Prerequisites

To build and run the app locally you will need:

- JDK 17
- Android SDK Platform 35
- Android build tools compatible with Android Gradle Plugin 8.9.x
- an Android emulator or device

This workspace does not commit Google Home SDK binaries or credentials.

## Demo mode

Demo mode is the default usable path.

It includes:

- one home structure
- multiple rooms
- mixed-capability lights
- simulated command latency
- live state changes
- offline and degraded states

The settings screen lets you switch providers, choose the selected structure, and show or hide offline devices.

## Google Home mode

The provider module and mapping seam are in place, but real Google Home support still depends on local SDK setup.

See [docs/google-home-setup.md](/Users/anon/Projects/lights/docs/google-home-setup.md) for the expected manual setup path.

## Verification

The repository includes:

- unit tests for brightness mapping and fake-provider behavior
- app-layer tests and UI tests in the Android app module
- OpenSpec artifacts for the MVP change in `openspec/changes/smart-home-lights-mvp/`

Verification was limited in this environment because no JDK or Android SDK was installed in the current shell session.

## OpenSpec and task tracking

The MVP implementation is tracked in:

- OpenSpec change: `openspec/changes/smart-home-lights-mvp/`
- `br` issue graph inside `.beads/`

Useful commands:

```bash
PATH="$PWD/.tools/bin:$PATH" br ready
PATH="$PWD/.tools/bin:$PATH" openspec status --change smart-home-lights-mvp
```
