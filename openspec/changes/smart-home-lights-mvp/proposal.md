## Why

This repository does not yet contain the Android application described in [prompt.md](/Users/anon/Projects/lights/prompt.md). We need a compileable MVP that works in demo mode immediately, while preserving a clean provider abstraction so Google Home integration can be added without rewriting the UI and data layers.

## What Changes

- Create a native Android application scaffold using Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose, Room, and DataStore.
- Define provider-neutral domain models, repositories, and a `SmartHomeProvider` contract that isolates provider-specific behavior from the rest of the app.
- Implement a fake smart-home provider with realistic homes, rooms, lights, reactive updates, simulated latency, offline transitions, and controllable failures.
- Build onboarding, home, room detail, light detail, and settings flows that function end to end in demo mode.
- Add local persistence for cached structures, rooms, lights, and user settings, while keeping the provider as the source of truth.
- Add a Google Home provider module that compiles in degraded mode when local SDK setup is unavailable and documents the manual setup path for real integration.
- Add unit tests, fake-provider integration tests, Compose UI tests, previews, and project documentation for demo and real-provider workflows.

## Capabilities

### New Capabilities
- `provider-abstraction`: Provider-neutral smart-home models, repository contracts, runtime provider selection, and degraded operation when real setup is incomplete.
- `lights-ui`: Demo-first onboarding, home overview, room detail, light detail, and settings screens with capability-driven controls and accessible state rendering.
- `local-persistence`: Room-backed caches and DataStore-backed settings that preserve last-known state and selected app preferences.
- `google-home-provider`: Isolated Google Home provider adapters, capability/state mappers, command wrappers, and setup documentation for real-device use.

### Modified Capabilities
- None.

## Impact

- Adds the initial Android Gradle multi-module project and app runtime.
- Introduces AndroidX, Compose, Hilt, Navigation, Room, DataStore, WorkManager, and testing dependencies.
- Establishes the project’s provider abstraction and demo-first development mode.
- Adds documentation for Google Home setup, degraded-mode behavior, and project verification steps.
