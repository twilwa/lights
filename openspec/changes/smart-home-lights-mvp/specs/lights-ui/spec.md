## ADDED Requirements

### Requirement: Demo-first onboarding and recovery flow
The system SHALL provide an onboarding/bootstrap experience that initializes the selected provider, explains the current mode, requests permissions when supported, and allows the user to continue in demo mode when real-provider setup is unavailable or incomplete.

#### Scenario: Real setup is incomplete during onboarding
- **WHEN** provider initialization reports missing setup, missing permissions, or empty home data
- **THEN** the onboarding screen shows setup guidance and a clear action to continue in demo mode

#### Scenario: Permissions are lost after initial setup
- **WHEN** a previously selected real provider loses permission or access to structures
- **THEN** the app returns the user to a recoverable onboarding state instead of leaving them on a broken blank screen

### Requirement: Core lighting screens render the MVP workflow
The system SHALL provide a home overview, room detail, light detail, and settings experience that works end to end in demo mode. The home overview MUST show the selected structure, rooms, light counts, and current light list grouped or filterable by room.

#### Scenario: User opens the home overview
- **WHEN** the user has a selected structure
- **THEN** the home screen shows rooms, the available lights, and summary counts for total, online, and offline devices

#### Scenario: User drills into a room
- **WHEN** the user selects a room from the home overview
- **THEN** the room detail screen shows only lights assigned to that room and preserves quick per-light controls

#### Scenario: User opens a single light
- **WHEN** the user selects a light from the home or room list
- **THEN** the light detail screen shows metadata, connectivity state, and detailed controls relevant to that light

### Requirement: Light controls are capability-driven and connectivity-aware
The system SHALL show or enable controls only when the selected light supports them and is available for interaction. Unsupported controls MUST be hidden or disabled, and offline state MUST be visually distinguishable without relying on color alone.

#### Scenario: Light supports only on/off
- **WHEN** a light does not support brightness, color temperature, or color
- **THEN** the UI shows only the applicable power controls and omits unsupported controls

#### Scenario: Light is offline
- **WHEN** a light reports offline, degraded, or otherwise unavailable connectivity
- **THEN** command UI is disabled and the screen shows an explicit offline or unavailable indicator

### Requirement: Screen states are accessible and readable
The system SHALL expose semantic labels, readable loading/error states, textual control values, and minimum-touch-target interactions across the MVP screens.

#### Scenario: Screen reader user encounters a slider
- **WHEN** a brightness or color-temperature slider is shown
- **THEN** the screen also exposes a textual value and an accessible semantic description of the control state

#### Scenario: Provider operation fails
- **WHEN** a screen enters an error or retry state
- **THEN** the user sees concise readable text that explains the failure and available retry path
