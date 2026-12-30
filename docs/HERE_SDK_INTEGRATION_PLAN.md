# HERE SDK Integration Plan

## Goal

Add HERE-powered navigation as an optional navigation engine inside Albatros, without installing or launching the HERE WeGo application and without removing the current MapLibre/OpenStreetMap/OSRM implementation.

## Current Albatros baseline

- Android application, Kotlin, Gradle Kotlin DSL, Java 17.
- Current map renderer: MapLibre Android SDK.
- Current map data/style: OpenStreetMap-derived OpenFreeMap style.
- Current geocoding: Nominatim.
- Current route calculation: OSRM.
- Current location tracking and Turkish voice prompts: implemented in MapActivity.
- Existing route selection, travel-mode preference, roadwork alerts and route-generation guards must remain functional.

## HERE product choice

Use the HERE SDK for Android, not the HERE WeGo app.

- HERE SDK Explore can provide HERE map rendering, online search and multi-mode routing.
- HERE SDK Navigate is required for HERE turn-by-turn guidance and offline map/routing features.
- Navigate access requires HERE commercial onboarding/contract and Navigate credentials. Explore credentials do not unlock Navigate-only features.

Official references:
- https://docs.here.com/here-sdk/docs/android-get-started
- https://docs.here.com/here-sdk/docs/android-introduction-editions
- https://docs.here.com/here-sdk/docs/android-integrate-here-sdk
- https://docs.here.com/here-sdk/docs/android-navigation

## Integration constraints

The HERE Android SDK is distributed as a vendor AAR package with a corresponding HERE notice file and credentials. It is not currently present in this repository. Do not invent a Maven coordinate or commit vendor binaries, access-key secrets, or credentials to Git.

Before enabling the SDK in a build:
1. Obtain the correct Android SDK package from the HERE platform portal.
2. Confirm whether the project will use Explore first or Navigate.
3. Store the AAR in a controlled local/CI dependency location and include HERE_NOTICE as required by HERE.
4. Supply credentials through CI secrets or a local untracked properties file; never hard-code them.
5. Verify the SDK version, minimum Android/API requirements, supported ABIs, license terms and billing plan against the actual downloaded package.

## Proposed architecture

Keep MapActivity as the navigation entry point and introduce a small provider boundary before adding vendor-specific code:

- Existing provider: current MapLibre + Nominatim + OSRM path; remains the default and fallback.
- HERE provider: separate implementation owning HERE SDK initialization, map view, route calculation and (with Navigate) turn-by-turn guidance.
- Shared app-facing concepts: destination, travel mode, route summary, route selection, current location, maneuver text and navigation state.
- Keep location permission handling and the existing road-hazard alert preference independent from the map provider.
- Guard asynchronous route responses with generation/request IDs so an older provider response cannot replace a newer destination or travel-mode choice.
- Do not run two active guidance engines at once. Stop the inactive provider before starting the selected one.
- Add a user-visible provider selector only after the HERE build and runtime smoke tests pass.

## Delivery phases

1. **Dependency and credential readiness:** obtain the actual HERE package, license and credentials; verify a clean build with the vendor AAR.
2. **HERE map proof of concept:** initialize HERE SDK and render a map in an isolated activity. Confirm authentication and lifecycle behavior.
3. **Routing integration:** add online route calculation and route summaries; preserve the current provider as fallback.
4. **Navigate guidance:** only with a Navigate license, wire route progress, off-route/re-routing events and Turkish TTS guidance.
5. **Offline capability:** only with Navigate entitlement, implement explicit map-region downloads, storage controls and offline route tests.
6. **Regression and release:** test permissions, app lifecycle, route cancellation, travel modes, low GPS accuracy, network loss and existing map features.

## Current status

Planning and repository inspection complete. HERE SDK code is intentionally not compiled or enabled yet because the vendor AAR, license selection and credentials are not present. No claim of HERE runtime support should be made until the corresponding build and device tests pass.
