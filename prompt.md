# Android Smart Home Lights App — Developer Onboarding for Codex

## How to use this document

Use this file as project context for Codex. The job is to build an Android MVP that lets a user see the lights in their smart home and control them reliably.

This document is intentionally opinionated so the project does not stall in ambiguity.

---

## Project summary

Build a native Android app for controlling smart-home lights.

### Primary target integration

Use **Google Home APIs for Android** as the first real provider.

### Architectural requirement

Keep the app **provider-agnostic**. All smart-home operations must go through a `SmartHomeProvider` abstraction so we can later swap or add providers such as:

- Home Assistant
- Philips Hue
- SmartThings
- a custom bridge/backend

### Development requirement

The app must remain usable in three modes:

1. **Fake/demo mode** for emulator, previews, UI tests, and CI
2. **Google Home mode** for real device integration
3. **Degraded mode** if real-provider setup is incomplete, where the app still compiles and runs with fake data

---

## Product goals

### MVP goals

The MVP must let a user:

- grant access to a home / structure
- see available rooms
- see all light devices in the selected structure
- filter or group lights by room
- toggle a light on or off
- adjust brightness when supported
- adjust color temperature when supported
- optionally adjust color when supported
- see live state updates
- see whether a device is offline / unavailable
- recover cleanly from permissions loss, empty homes, and connectivity problems

### Nice-to-have after MVP

- room-level bulk controls
- favorites
- scenes
- automations
- widgets / quick settings tiles
- Wear OS companion
- multi-provider support beyond Google Home

### Out of scope for initial MVP

- camera support
- locks / security devices
- onboarding Matter devices from scratch
- voice assistant features
- full automation editor
- account systems beyond provider auth
- cloud backend unless required later

---

## Default assumptions Codex should use

If not otherwise specified, use these defaults:

- **Package name:** `com.yikes.houselights`
- **Language:** Kotlin only
- **UI toolkit:** Jetpack Compose
- **Design system:** Material 3
- **Architecture:** single-activity, multi-screen app
- **State management:** ViewModel + `StateFlow` / Flow + unidirectional data flow
- **Dependency injection:** Hilt
- **Navigation:** Navigation Compose
- **Local structured cache:** Room
- **Local app settings:** DataStore
- **Background refresh / retry:** WorkManager only where actually needed
- **Minimum SDK:** 29
- **Build scripts:** Gradle Kotlin DSL
- **Testing:** unit tests + Compose UI tests + fake provider integration tests
- **Accessibility:** required, not optional
- **Phone support:** phone-first, but do not block future tablet / foldable adaptation

Do not create a giant monolith. Use a moderate multi-module layout that is easy to understand.

---

## Why this stack

We are defaulting to Google Home APIs because they give us a modern Android-native way to work with:

- structures (homes)
- rooms
- devices
- device traits / capabilities
- device state updates
- device control commands

But the real-world setup is not fully self-contained:

- the Google Home SDK has manual setup steps
- OAuth configuration is manual
- a physical Android phone is needed for real integration work
- local / fake development must still be first-class

This means Codex should **not** hardwire the entire app directly to Google Home classes in the UI layer.

---

## Human-supplied prerequisites

Some pieces must be supplied outside normal codegen. Codex should assume these will be provided later by a human, and design the app accordingly.

### Required for real Google Home integration

- Google Home developer setup
- locally available Home APIs Android SDK artifacts
- OAuth consent screen and OAuth credentials
- physical Android device with Google Play services
- Google Home app installed
- a Google account with a configured home / structure
- at least one supported light device, real or virtual

### Helpful for development and QA

- Google Home Playground or equivalent virtual-device setup
- official Google Home Android sample app cloned locally
- optional Google Home API knowledge-base file attached to Codex as additional context

### Important design consequence

The project must still:

- compile
- launch
- show functional UI
- pass most tests

even when the real provider is not yet wired.

That is why fake/demo mode is mandatory.

---

## Delivery strategy

Build this in phases.

### Phase 1 — scaffold a fully usable demo app

Deliver a compileable Android app that:

- runs on emulator
- uses a fake smart-home provider
- has the final navigation structure
- has realistic light/room models
- has working on/off + dimming in fake mode
- includes tests

### Phase 2 — wire in the real Google Home provider

Once the local SDK and credentials are present:

- implement provider initialization
- implement permissions flow
- implement structure / room / device observation
- implement device commands
- map real capabilities to UI

### Phase 3 — harden and polish

- offline / unavailable state handling
- retries and refresh behavior
- permission loss handling
- telemetry / logs
- performance cleanup
- accessibility pass

---

## Non-negotiable architectural rules

1. **UI must not depend directly on Google Home SDK types.**
2. **All provider-specific code lives behind interfaces.**
3. **The fake provider and real provider must share the same domain model.**
4. **Screens must render correctly using fake data alone.**
5. **Unsupported controls must be hidden or disabled based on capabilities.**
6. **State updates must be reactive. Do not rely only on optimistic UI.**
7. **Commands must be wrapped with proper error handling and user-visible failures.**
8. **Do not commit secrets, credential JSON, or local SDK binaries.**
9. **Keep module boundaries clear.**
10. **Prefer simple, boring, maintainable code over cleverness.**

---

## Recommended module layout

Use a moderate multi-module structure like this:

- `:app`
- `:core:model`
- `:core:designsystem`
- `:core:ui`
- `:core:data`
- `:core:testing`
- `:feature:onboarding`
- `:feature:home`
- `:feature:room`
- `:feature:lightdetail`
- `:feature:settings`
- `:integration:provider-api`
- `:integration:provider-fake`
- `:integration:provider-googlehome`

If this is too heavy for a first pass, collapse to:

- `:app`
- `:core:model`
- `:core:data`
- `:integration:provider-api`
- `:integration:provider-fake`
- `:integration:provider-googlehome`

but do **not** collapse provider code into the UI layer.

---

## Core domain model

Use a provider-neutral model similar to this.

```kotlin
package com.yikes.houselights.core.model

enum class ConnectivityStatus {
    ONLINE,
    OFFLINE,
    DEGRADED,
    UNKNOWN,
}

data class HomeStructure(
    val id: String,
    val name: String,
)

data class HomeRoom(
    val id: String,
    val structureId: String,
    val name: String,
)

data class LightCapabilities(
    val canOnOff: Boolean = true,
    val canDim: Boolean = false,
    val canColorTemperature: Boolean = false,
    val canColor: Boolean = false,
    val minColorTemperatureKelvin: Int? = null,
    val maxColorTemperatureKelvin: Int? = null,
)

data class LightState(
    val isOn: Boolean? = null,
    val brightnessPercent: Int? = null,
    val colorTemperatureKelvin: Int? = null,
    val hue: Float? = null,
    val saturation: Float? = null,
    val connectivity: ConnectivityStatus = ConnectivityStatus.UNKNOWN,
    val lastUpdatedEpochMs: Long? = null,
)

data class LightDevice(
    val id: String,
    val structureId: String,
    val roomId: String?,
    val name: String,
    val manufacturer: String? = null,
    val model: String? = null,
    val capabilities: LightCapabilities,
    val state: LightState,
)

sealed interface CommandResult {
    data object Success : CommandResult
    data class Failure(
        val message: String,
        val retryable: Boolean = false,
    ) : CommandResult
}

data class AppSettings(
    val selectedStructureId: String? = null,
    val selectedProvider: String = "fake",
    val showOfflineDevices: Boolean = true,
)
```

---

## Provider interface

Every provider must implement the same contract.

```kotlin
package com.yikes.houselights.integration.provider.api

import com.yikes.houselights.core.model.CommandResult
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightDevice
import kotlinx.coroutines.flow.Flow

interface SmartHomeProvider {
    val providerId: String

    suspend fun initialize(): Result<Unit>

    suspend fun requestPermissions(): Result<Unit>

    suspend fun revokeOrDisconnectIfSupported(): Result<Unit>

    fun observeStructures(): Flow<List<HomeStructure>>

    fun observeRooms(structureId: String): Flow<List<HomeRoom>>

    fun observeLights(
        structureId: String,
        roomId: String? = null,
    ): Flow<List<LightDevice>>

    fun observeLight(lightId: String): Flow<LightDevice?>

    suspend fun turnOn(lightId: String): CommandResult

    suspend fun turnOff(lightId: String): CommandResult

    suspend fun setBrightnessPercent(
        lightId: String,
        percent: Int,
    ): CommandResult

    suspend fun setColorTemperatureKelvin(
        lightId: String,
        kelvin: Int,
    ): CommandResult

    suspend fun setColor(
        lightId: String,
        hue: Float,
        saturation: Float,
    ): CommandResult

    suspend fun refresh(
        structureId: String? = null,
        lightId: String? = null,
    ): Result<Unit>
}
```

### Repository layer

Wrap the provider in repositories so the rest of the app depends on repositories, not raw provider implementations.

Suggested repositories:

- `StructureRepository`
- `RoomRepository`
- `LightRepository`
- `SettingsRepository`
- `ProviderStatusRepository`

---

## Fake provider requirements

The fake provider is not just for previews. It is a real development tool.

### Fake provider must support

- at least 1 structure
- at least 3 rooms
- at least 8 lights with mixed capabilities
- live state updates
- random but controllable online/offline transitions
- command delays to simulate network latency
- optional injected failures for tests

### Fake data mix

Include devices like:

- hallway lamp: on/off only
- living room lamp: dimmable
- office desk light: dimmable + color temperature
- bedroom strip: dimmable + full color
- patio light: sometimes offline

This gives the UI enough variety to exercise capability-based rendering.

---

## Google Home provider mapping rules

The Google Home provider should normalize several real Google Home device types into a single app-level `LightDevice`.

### Normalize all light-like device types into one light model

Treat these as light candidates:

- on/off light
- dimmable light
- color temperature light
- extended color light

### Capability mapping

Map traits / commands to app capabilities like this:

- On/Off trait -> `canOnOff`
- Level / brightness support -> `canDim`
- Color temperature support -> `canColorTemperature`
- color / hue / saturation support -> `canColor`

### UI rule

Never assume all lights support the same controls.
Capability checks must drive rendering.

### Connectivity rule

If the provider reports that a device or trait is offline, surface that in the domain model and disable controls.

### Refresh rule

If a state update looks stale or inconsistent, allow manual refresh / re-read pathways without forcing the whole app to restart.

---

## Brightness mapping rule

The UI should use **0–100 percent** brightness.

Internally, Google Home / Matter style APIs may use a level scale closer to **0/1–254**.

Implement a small mapper utility:

- percent `0` means the light should normally be treated as off
- percent `1..100` maps to an integer device level in the supported range
- clamp values safely
- round consistently
- never let UI widgets expose raw provider-specific scale

Suggested utility API:

```kotlin
package com.yikes.houselights.core.data.util

object BrightnessMapper {
    fun percentToProviderLevel(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        if (clamped == 0) return 0
        return ((clamped / 100.0) * 254.0).toInt().coerceIn(1, 254)
    }

    fun providerLevelToPercent(level: Int): Int {
        val clamped = level.coerceIn(0, 254)
        if (clamped == 0) return 0
        return ((clamped / 254.0) * 100.0).toInt().coerceIn(1, 100)
    }
}
```

If provider semantics demand explicit off/on commands separate from level changes, prefer:

- `turnOff()` for 0
- `turnOn()` or level-setting command for values above 0

---

## App screens

### 1. Launch / provider bootstrap

Purpose:

- initialize provider
- restore selected structure from settings
- detect whether real integration is available
- route user to onboarding or home

### 2. Onboarding / permissions

Purpose:

- explain supported mode
- request permissions
- show setup guidance if real integration is not ready
- offer "Continue in demo mode"

### 3. Home overview

Purpose:

- show current structure
- show rooms
- show counts of total / online / offline lights
- show favorites section if implemented later
- quick actions: all lights on / all lights off for MVP optional

### 4. Room detail

Purpose:

- show lights within a room
- allow quick per-light controls
- room-level bulk action optional

### 5. Light detail

Purpose:

- show detailed controls for a single light
- power toggle
- brightness slider
- color temperature slider when supported
- color picker when supported
- connectivity / metadata / last update time

### 6. Settings

Purpose:

- selected provider
- selected structure
- toggle show/hide offline devices
- refresh
- debug info
- reset demo data
- reconnect / re-run permissions flow

---

## UI state patterns

Each screen should expose a single immutable UI state object.

Example pattern:

```kotlin
package com.yikes.houselights.feature.home

import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightDevice

data class HomeUiState(
    val isLoading: Boolean = true,
    val structure: HomeStructure? = null,
    val rooms: List<HomeRoom> = emptyList(),
    val allLights: List<LightDevice> = emptyList(),
    val message: String? = null,
    val isDemoMode: Boolean = false,
)
```

### Event handling rule

User actions go up to the ViewModel.
State comes down to the UI.
Do not put provider logic directly in composables.

---

## Data storage rules

### Use Room for

- cached structures
- cached rooms
- cached lights
- cached last-known light state

### Use DataStore for

- selected structure id
- selected provider mode
- UI preferences
- debug flags

### Important cache rule

Cache is **not** the source of truth.
The source of truth is:

1. provider flow / provider result
2. cached last-known values when provider is unavailable

---

## Error-handling rules

Commands and provider operations must fail visibly and safely.

### Expected error categories

- provider not initialized
- missing permissions
- no structure selected
- device offline
- command unsupported
- timeout
- rate limit / transient provider errors
- stale state
- local setup missing (SDK / auth)

### UX rules

- show concise user-facing error text
- keep raw technical details for logs / debug screen
- do not crash on expected provider failures
- disable controls when unavailable
- allow retry

### Logging

Create a lightweight logging abstraction so provider-level failures are inspectable in debug builds.

---

## Accessibility and UX requirements

### Required

- semantic labels for all controls
- minimum touch target sizing
- sliders with textual value display
- high-contrast handling via Material 3 defaults
- loading and error states must be readable by screen readers
- offline state must be visible without relying on color alone

### Strong preference

Use a room card + light row pattern that is fast to scan:

- device name
- on/off state
- offline badge
- compact brightness control for supported devices

---

## Testing requirements

### Unit tests

Write unit tests for:

- brightness mapper
- capability mapping
- fake provider command behavior
- repositories
- ViewModel state transitions

### UI tests

Write Compose UI tests for:

- onboarding demo-mode path
- home screen rendering
- room detail rendering
- light detail control visibility by capability
- error state rendering

### Provider integration tests

Where possible:

- test fake provider end-to-end
- keep Google Home provider tests mostly at mapper / adapter level unless real SDK test environment exists

### Preview support

Every major screen should have Compose previews backed by fake state.

---

## Suggested package layout inside modules

A sane package shape:

- `core.model`
- `core.data`
- `core.data.local`
- `core.data.repository`
- `core.data.util`
- `core.ui`
- `integration.provider.api`
- `integration.provider.fake`
- `integration.provider.googlehome`
- `feature.onboarding`
- `feature.home`
- `feature.room`
- `feature.lightdetail`
- `feature.settings`

---

## Suggested first implementation order for Codex

### Step 1

Scaffold project, Gradle config, Hilt, Navigation Compose, Material 3 theme, and app shell.

### Step 2

Create domain models, provider interface, repositories, and fake provider.

### Step 3

Create Room entities / DAOs and DataStore settings repository.

### Step 4

Implement onboarding, home, room, light detail, and settings screens using fake provider.

### Step 5

Add unit tests and UI tests for fake mode.

### Step 6

Create Google Home provider module / package with:

- initialization entry point
- permission-request adapter
- structure mapper
- room mapper
- light/device mapper
- command adapter
- connectivity mapper

### Step 7

Wire runtime provider selection:

- if Google Home setup is available and enabled -> real provider
- else -> fake provider

### Step 8

Polish errors, accessibility, previews, and documentation.

---

## Google Home integration notes for Codex

When implementing the Google Home provider, follow these rules.

### Initialization

- initialize once at app start
- keep provider initialization out of composables
- expose provider readiness through repository / state

### Permissions

- the app must have a clear permission-request path
- if access is revoked or structure list becomes empty, return to recoverable onboarding state

### Structure handling

- support one selected structure in app settings
- if multiple structures exist, allow switching
- if structure list is empty, show setup help instead of blank broken UI

### Device observation

- subscribe reactively to structure / room / device updates
- map them into app domain models
- de-duplicate updates where helpful

### Commands

- wrap all commands in `try/catch`
- return domain-level `CommandResult`
- refresh state after command if provider behavior requires it

### Capability checks

Before showing or issuing a control:

- verify the command is supported
- verify the relevant attribute/state is supported
- gracefully degrade when partial support exists

### Connectivity

- if the trait or device is reported offline, disable command UI
- show last known state as stale if appropriate

---

## Manual setup checklist to document in the repo

Codex should generate a `README.md` and a `docs/google-home-setup.md` that explain:

1. how to obtain the Google Home Android SDK artifacts
2. where to place local SDK files or how to configure a local Maven source
3. how to add OAuth credentials safely
4. how to run the app in demo mode
5. how to run the app in real Google Home mode
6. how to use virtual test devices if available
7. known limitations of emulator vs physical device

Do not put real secrets in the repo.

---

## Definition of done for the MVP

The MVP is done when all of the following are true:

- app builds successfully
- app runs in demo mode on emulator
- demo mode has realistic room / light data
- home, room, and light-detail screens work
- per-device power toggle works
- brightness works for supported devices
- color temperature works when supported
- unsupported controls are hidden or disabled
- offline devices are visually distinguishable
- settings persist via DataStore
- cache persists via Room
- tests cover core logic
- README explains demo mode and real-integration setup
- Google Home provider code is isolated behind interfaces

### Stretch success criteria

On a physical Android device with valid setup:

- permissions flow works
- structures and rooms load
- supported lights show live state
- real commands can turn lights on/off
- dimming works where supported

---

## What Codex should produce first

The first substantial output should be:

1. project scaffold
2. module structure
3. domain model
4. provider API
5. fake provider
6. initial navigation shell
7. home screen in demo mode
8. README with setup instructions

Do not start by trying to perfect the real provider before the app shell exists.

---

## Coding style requirements

- Use full, explicit names
- Prefer small focused classes
- Avoid deep inheritance
- Prefer composition
- Keep Compose functions mostly stateless
- Hoist state
- Avoid magic numbers
- Centralize mapping logic
- Keep provider-specific conversions in one place
- Add KDoc only where it materially helps
- Do not generate placeholder comments like "TODO implement later" unless there is a real blocked dependency
- If blocked by missing SDK, create a documented seam, not a fake completed integration

---

## Direct instruction block for Codex

Read this whole file as the implementation brief.

Your task is to build a maintainable Android MVP for smart-home light control with a clean provider abstraction and a first provider targeting Google Home APIs. The project must compile and run in demo mode even when the real provider is not configured. Use Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose, Room, DataStore, and a single-activity architecture. Keep Google Home–specific code behind interfaces and map all supported light device variants into one app-level light model. Start with project scaffolding, provider abstraction, fake provider, repositories, UI shell, and tests. Then add the Google Home provider adapter in a clearly isolated module/package with setup documentation. Make capability-driven UI decisions, handle offline and missing-permission states gracefully, and avoid hardcoding secrets or embedding local SDK artifacts in the repository.

---

## Optional extra context to attach alongside this file

If available, also attach:

- the official Google Home Android sample app README
- the sample app's `tools/google-home-api-knowledge-base.txt`
- any local notes about the target home setup and test devices

These are optional helpers, not substitutes for the architecture above.
