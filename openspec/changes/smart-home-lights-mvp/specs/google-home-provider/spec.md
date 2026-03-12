## ADDED Requirements

### Requirement: Google Home provider is isolated behind the shared contract
The system SHALL implement Google Home support inside a dedicated provider module that conforms to the shared smart-home provider contract. Google Home SDK types MUST NOT leak into UI, repository, or app-level domain APIs.

#### Scenario: App uses Google Home provider
- **WHEN** Google Home mode is selected and initialization succeeds
- **THEN** the rest of the app interacts with it through the shared provider and repository abstractions only

### Requirement: Google Home devices normalize into app light models
The system SHALL map Google Home light-like device types and traits into the shared `LightDevice`, `LightCapabilities`, and `LightState` models. Capability availability MUST drive control availability in the app.

#### Scenario: Provider reports a dimmable light
- **WHEN** Google Home reports a light with on/off and level support
- **THEN** the mapped app light supports on/off and dimming while leaving unsupported features disabled

#### Scenario: Provider reports a color-temperature light
- **WHEN** Google Home reports a light with color-temperature support
- **THEN** the mapped app light exposes the appropriate color-temperature capability and state bounds in the shared domain model

### Requirement: Google Home command and connectivity handling is recoverable
The system SHALL wrap Google Home initialization, permission requests, state observation, and commands with recoverable error handling. Offline or unavailable device state MUST be reflected in connectivity and control availability.

#### Scenario: Google Home command throws or fails
- **WHEN** a Google Home command encounters an SDK or provider-level failure
- **THEN** the provider returns a domain command failure and the app remains operational

#### Scenario: Google Home device is offline
- **WHEN** the provider reports a device or trait as offline or unavailable
- **THEN** the mapped light state marks that connectivity and the UI can disable controls accordingly

### Requirement: Real-provider setup is documented and optional
The system SHALL include repository documentation for obtaining Google Home SDK artifacts, configuring local credentials safely, running demo mode, and enabling real-provider mode on supported devices.

#### Scenario: Developer without real setup reads the docs
- **WHEN** a developer follows the repository setup documentation without local Google Home artifacts
- **THEN** they can still build and run the application in demo mode and understand what extra steps are required for real-provider validation
