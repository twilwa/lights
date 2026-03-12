## 1. Project Scaffold

- [ ] 1.1 Configure the Gradle settings, version catalog, and Android build logic for the app, core, and provider modules
- [ ] 1.2 Create the `:app`, `:core:model`, `:core:data`, `:core:designsystem`, `:core:testing`, `:integration:provider-api`, `:integration:provider-fake`, and `:integration:provider-googlehome` modules
- [ ] 1.3 Wire the app shell with Hilt, Material 3 theme, Navigation Compose, and a single-activity entry point

## 2. Core Domain And Data

- [ ] 2.1 Add the provider-neutral domain models, repository contracts, and `SmartHomeProvider` API
- [ ] 2.2 Implement brightness/capability mapping utilities plus Room and DataStore persistence for cached state and settings
- [ ] 2.3 Implement repository flows that combine provider state, cached last-known values, and provider selection

## 3. Demo Mode Experience

- [ ] 3.1 Implement the fake provider with realistic homes, rooms, mixed-capability lights, simulated latency, offline transitions, and injectable failures
- [ ] 3.2 Build onboarding, home, room detail, light detail, and settings ViewModels/screens against the shared repositories
- [ ] 3.3 Add previews, accessibility semantics, capability-driven control states, and offline/error rendering across the MVP screens

## 4. Real Provider Seam, Docs, And Verification

- [ ] 4.1 Add the Google Home provider module scaffold with degraded-mode compilation seam, mapper placeholders, and provider-status integration
- [ ] 4.2 Update the repository documentation with demo-mode usage and Google Home setup instructions
- [ ] 4.3 Add unit tests, fake-provider integration tests, and Compose UI tests, then run the relevant verification tasks
