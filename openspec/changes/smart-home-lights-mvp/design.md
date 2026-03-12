## Context

The repository is currently a bootstrap template with no Android application code. [prompt.md](/Users/anon/Projects/lights/prompt.md) defines a demo-first Android MVP that must support three operational modes: fake/demo, real Google Home, and degraded mode when real-provider setup is incomplete. The design has to keep provider-specific code out of the UI while still shipping a useful app shell, persistence, tests, and setup documentation from the first implementation pass.

The main constraint is that the Google Home integration cannot be assumed to exist locally during normal development or CI. That means the project structure, dependency graph, and runtime selection logic have to treat real-provider availability as optional, without blocking the rest of the app from compiling or running.

## Goals / Non-Goals

**Goals:**
- Build a compileable Android multi-module project that works end to end in demo mode on an emulator.
- Isolate smart-home operations behind provider-neutral interfaces and repository contracts.
- Provide realistic fake-provider behavior so UI, previews, tests, and CI exercise the real app flows.
- Persist settings and last-known device state while keeping provider streams as the source of truth.
- Keep Google Home integration isolated, optional, and documented.

**Non-Goals:**
- Full production-hardening for every edge case in the first pass.
- Direct integration with non-Google providers beyond the shared provider seam.
- Shipping actual Google Home SDK artifacts, credentials, or secrets in the repository.
- Building advanced features such as scenes, automations, widgets, Wear OS support, or room-level bulk controls beyond minimal hooks.

## Decisions

### 1. Use a moderate multi-module layout with feature packages inside `:app`

The project will use these modules:
- `:app`
- `:core:model`
- `:core:data`
- `:core:designsystem`
- `:core:testing`
- `:integration:provider-api`
- `:integration:provider-fake`
- `:integration:provider-googlehome`

This keeps provider code separated from UI and data concerns without exploding the number of Gradle modules for a greenfield project. Feature code will live in packages inside `:app` (`feature.onboarding`, `feature.home`, `feature.room`, `feature.lightdetail`, `feature.settings`) so navigation and app wiring remain straightforward.

Alternative considered:
- Separate Gradle module per feature. Rejected for the first pass because it would add build configuration and dependency churn before the app has any stable surface area.

### 2. Keep a single domain model shared by fake and real providers

`core:model` will define `HomeStructure`, `HomeRoom`, `LightDevice`, `LightCapabilities`, `LightState`, `ConnectivityStatus`, `CommandResult`, and `AppSettings`. `integration:provider-api` will define `SmartHomeProvider` and any provider-status abstractions needed by repositories.

All provider-specific types stay inside provider modules. The UI, repositories, Room entities, and tests depend only on domain models.

Alternative considered:
- Let the Google provider expose richer provider-specific types and adapt them in ViewModels. Rejected because it would leak provider complexity into app code and break the provider-agnostic requirement.

### 3. Route app behavior through repositories, not providers directly

`core:data` will own:
- repository implementations for structures, rooms, lights, settings, and provider status
- Room entities/DAOs for cached homes, rooms, lights, and last-known state
- DataStore-backed settings persistence
- mapper utilities such as brightness conversion and entity/domain translations

Repositories will merge provider streams with cache updates. Provider data remains authoritative when available; cached data is used as last-known fallback when the provider is unavailable or stale.

Alternative considered:
- Inject `SmartHomeProvider` directly into ViewModels. Rejected because it would duplicate caching, selection, and error-handling logic across screens.

### 4. Make fake provider the default runtime path

`integration:provider-fake` will implement the full provider contract with:
- one structure
- multiple rooms
- at least eight lights with mixed capabilities
- reactive flows backed by in-memory state
- simulated latency
- controllable offline transitions
- injectable failure behavior for tests

This provider will be the default selection for fresh installs and for environments where real setup is unavailable.

Alternative considered:
- Seed previews/tests with static fixture state only. Rejected because the fake provider needs to exercise reactive updates, command delays, and error paths that static fixtures cannot cover.

### 5. Keep Google Home integration optional at compile time and at runtime

`integration:provider-googlehome` will expose a provider implementation plus a small capability surface that reports whether the real provider is actually available. The module will compile with a degraded implementation seam if local SDK artifacts are absent from the developer machine.

At runtime:
- if Google Home support is configured and initialization succeeds, the app can select the real provider
- otherwise the app surfaces setup guidance and allows continuing in demo mode

The provider module will contain the mappers for:
- structure mapping
- room mapping
- light-type normalization
- capability derivation
- connectivity state
- command wrapping and error translation

Alternative considered:
- Hard dependency on local Google SDK artifacts in the main project build. Rejected because it would make the repo non-buildable in CI and on clean developer environments.

### 6. Build the app as a single-activity Compose shell with immutable UI state

`app` will host:
- Hilt application setup
- Navigation Compose graph
- screen-level ViewModels with immutable `UiState` data classes
- mostly stateless composables
- Material 3 theme and shared screen scaffolding

Each screen will expose one immutable state object and accept user events via ViewModel methods. Capability checks and provider behavior stay outside composables.

Alternative considered:
- Compose screen-level direct collection from repositories inside composables. Rejected because it makes event handling, testing, and preview state less deterministic.

### 7. Treat accessibility, error rendering, and previews as first-pass concerns

Every major screen will have Compose previews backed by fake or fixture state. Controls will expose semantics labels, textual slider values, offline badges, and readable loading/error states. Command failures become user-visible messages plus debug logging rather than crashes.

Alternative considered:
- Defer accessibility and previews until after Google integration. Rejected because demo mode is the primary development path and must be usable immediately.

## Risks / Trade-offs

- **[Android dependency surface is large for a greenfield project]** → Keep module count moderate, centralize versions in one place, and verify iteratively with targeted Gradle tasks.
- **[Google Home SDK setup may not exist locally]** → Keep the module isolated, document the expected local setup, and provide a degraded implementation seam so the project still compiles.
- **[Repository/cache logic can become overly complex]** → Keep provider flows authoritative, use simple cache write-through rules, and avoid speculative synchronization behavior.
- **[Fake provider may drift from real-provider behavior]** → Model the fake provider around the same domain contract, mixed capabilities, latency, and offline state so UI assumptions remain realistic.
- **[Compose UI can sprawl when all features live in `:app`]** → Enforce package boundaries by feature and centralize reusable UI components in `core:designsystem`.

## Migration Plan

1. Scaffold the Android project, Gradle settings, version catalog, and module graph.
2. Implement shared domain models, provider API, repository contracts, and fake provider.
3. Add Room/DataStore persistence and wire repositories to cache updates.
4. Build the Compose app shell, screens, navigation, and previews against fake data.
5. Add tests for mappers, provider behavior, repositories, ViewModels, and core UI flows.
6. Add the isolated Google Home provider module with degraded-mode compilation seam and setup docs.
7. Verify demo mode end to end and document the remaining steps for real-device validation.

Rollback is straightforward because the work is additive in a currently empty repo. If a later integration slice becomes unstable, the app can continue shipping with the fake provider as the default path.

## Open Questions

- Which exact local mechanism will be used to provide Google Home SDK artifacts: local Maven repo, flat file dependency, or included sample source? The docs can describe the supported path, but the first implementation should not depend on one being present.
- Whether the MVP should expose room-level bulk controls in the initial UI. The design leaves room for it, but it is not required for the first pass.
