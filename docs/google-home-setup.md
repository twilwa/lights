# Google Home Setup

This repository keeps Google Home support isolated behind the shared `SmartHomeProvider` contract. The committed code path is intentionally safe to build without any local Google Home SDK artifacts or credentials.

## What this document covers

This document explains the expected manual setup path for enabling real Google Home mode on a developer machine.

It does not commit or embed:

- SDK binaries
- OAuth client secrets
- developer account credentials
- physical-device-specific configuration

## Required inputs

Real Google Home integration needs all of the following:

1. Google Home developer setup
2. Locally available Google Home Android SDK artifacts
3. OAuth consent configuration and client credentials
4. A physical Android device with Google Play services
5. The Google Home app installed on that device
6. A Google account with at least one configured structure or home
7. One or more supported light devices, real or virtual

## Repository expectations

The repository currently assumes:

- demo mode is always available
- Google Home mode may be unavailable on clean checkouts
- the app must still compile and run when Google Home setup is missing

Because of that, the committed Google Home module only contains:

- the provider contract implementation seam
- provider availability reporting
- mapping helpers for capability/state normalization
- recoverable degraded behavior

## Local SDK strategy

Use one local-only approach for the Google Home Android SDK artifacts:

- a developer-local Maven repository
- a local composite build
- a manually installed artifact source referenced only from an uncommitted machine-specific Gradle configuration

Do not commit SDK binaries into this repository.

## OAuth and secrets

Keep OAuth credentials out of git.

Recommended options:

- Android Studio local properties
- uncommitted Gradle properties
- environment variables provided only on the developer machine
- secret-management tooling external to the repo

Do not place credential JSON files under the project tree unless they are gitignored and intentionally local-only.

## Enabling real mode

Once local artifacts and credentials are ready, the next integration step should:

1. Replace the degraded provider behavior in `:integration:provider-googlehome`
2. Wire real initialization and permission requests into the provider
3. Map Google Home device types and traits into the app-level `LightDevice` model
4. Expose reactive structures, rooms, lights, and connectivity updates
5. Wrap commands in domain-level `CommandResult` handling

The rest of the app should not need architecture changes when this happens.

## Testing recommendations

Use the following progression:

1. Emulator verification in demo mode
2. Local mapper and adapter tests for Google Home normalization logic
3. Physical-device validation for permissions, live state, and device commands

Keep CI focused on:

- unit tests
- fake-provider integration tests
- UI tests that rely on demo mode

## Current limitation

In the current committed scaffold, selecting Google Home mode will surface a recoverable unavailable state until local setup is supplied. That behavior is deliberate and prevents broken builds on clean environments.
