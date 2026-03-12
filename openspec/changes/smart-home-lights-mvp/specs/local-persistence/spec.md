## ADDED Requirements

### Requirement: Cache last-known smart-home state locally
The system SHALL cache structures, rooms, lights, and last-known light state in a local Room database so the app can render recent data when provider connectivity is unavailable.

#### Scenario: Provider data arrives successfully
- **WHEN** the active provider emits updated structures, rooms, or lights
- **THEN** the repository layer persists the last-known values to the local cache

#### Scenario: Provider becomes unavailable after prior sync
- **WHEN** the provider cannot return fresh data
- **THEN** the app can still read and render last-known cached data while indicating that it may be stale

### Requirement: Persist app settings and preferences
The system SHALL store the selected provider, selected structure, and relevant UI preferences in DataStore so those values survive app restarts.

#### Scenario: User restarts the app
- **WHEN** the app launches after a prior session
- **THEN** the previously selected provider mode, structure selection, and offline-visibility preference are restored from DataStore

### Requirement: Provider remains the source of truth
The system MUST treat provider data as authoritative when it is available and MUST NOT let cached data override fresher provider state.

#### Scenario: Cached state conflicts with provider state
- **WHEN** a provider emits state that differs from the cached version
- **THEN** the provider state replaces the cache-backed state in the user-visible UI

#### Scenario: Cached data is shown during outage
- **WHEN** the app renders from cache because the provider is unavailable
- **THEN** the UI identifies the state as last-known or stale rather than presenting it as confirmed live data
