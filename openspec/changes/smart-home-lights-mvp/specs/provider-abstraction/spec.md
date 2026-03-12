## ADDED Requirements

### Requirement: Provider-neutral smart-home contract
The system SHALL represent structures, rooms, lights, capabilities, connectivity, and command results using provider-neutral domain models. All smart-home operations MUST be executed through a shared provider contract so UI and repositories do not depend on provider-specific SDK types.

#### Scenario: UI consumes provider-neutral models
- **WHEN** a screen renders structures, rooms, or light devices
- **THEN** it receives only app domain models and not provider-specific classes

#### Scenario: Provider-specific code stays isolated
- **WHEN** a new provider is added or an existing provider changes its SDK usage
- **THEN** the app-level UI state, repositories, and navigation code do not require provider-specific type changes

### Requirement: Runtime provider selection supports demo and degraded modes
The system SHALL support at least three provider modes: fake/demo, Google Home, and degraded operation when real-provider setup is unavailable or incomplete. The application MUST compile and run even when the real provider cannot initialize.

#### Scenario: App starts without real provider setup
- **WHEN** the Google Home provider is unavailable because local setup is missing or initialization fails
- **THEN** the app remains launchable and offers a usable demo-mode path instead of crashing

#### Scenario: User selects a provider mode
- **WHEN** the user changes the selected provider in app settings
- **THEN** the application routes structure, room, and light operations through the selected provider implementation

### Requirement: Smart-home observation and commands are reactive
The system SHALL expose structures, rooms, lights, and individual light state through reactive observation APIs. Commands MUST return domain-level success or failure results and MUST surface retryable failures without terminating the app.

#### Scenario: Light state changes after a command
- **WHEN** a provider accepts a command such as turning on a light or changing brightness
- **THEN** downstream observers receive an updated light state through reactive flows

#### Scenario: Command fails for an expected provider reason
- **WHEN** a light is offline, unsupported, or temporarily unavailable
- **THEN** the command returns a domain failure result with user-displayable context and the app remains responsive
