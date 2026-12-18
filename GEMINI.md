---
description: Global project conventions and architecture for poi-nav
---

# poi-nav Project Conventions

`poi-nav` (`com.andycr15.poinav`) is a Hammerhead Karoo extension built with Kotlin, Jetpack Compose, and `io.hammerhead:karoo-ext` (`minSdk = 23`, `compileSdk = 34`, `targetSdk = 34`, Java 8 bytecode).

## Architecture

- `app/src/main/kotlin/com/andycr15/poinav/extension/`: Karoo extension entry point (`PoiNavExtension`) and graphical `RemoteViews` data types (`NextPoiDataType` for `next-poi`, `NextPoiEtaDataType` for `next-poi-eta`).
- `app/src/main/kotlin/com/andycr15/poinav/ride/`: Pure Kotlin domain logic and Karoo system client (`KarooRideClient`, `RideSnapshotStore`, `RideNavigation`, `RouteGeometry`, `NextPoiEta`, `EtaSpeedResolver`, `EtaRideSampler`, `EtaLearnedProfile`, `PoiFilterCategory`, `DiagnosticLog`/`DiagnosticReport`).
- `app/src/main/kotlin/com/andycr15/poinav/screens/`: Jetpack Compose UI (`MainScreen`, `EtaSettingsSection`, `SavedPoisActivity`, `SavedPoisList`).
- `app/src/test/kotlin/com/andycr15/poinav/`: JUnit 4 unit tests covering navigation, geometry, ETA pacing, filtering, and formatting.

## Build & Test

- Build debug APK: `.\gradlew.bat :app:assembleDebug`
- Run unit tests: `.\gradlew.bat testDebugUnitTest`
- `io.hammerhead:karoo-ext` is resolved from GitHub Packages using `gpr.user` / `gpr.key` in `local.properties` (or `USERNAME` / `TOKEN` env vars). Never commit `local.properties` or signing credentials.

## Coding & UI Guidelines

- Keep navigation, geometry, and ETA calculations in pure Kotlin under `ride/` so they remain unit-testable without Android framework dependencies.
- Store user-facing copy in `app/src/main/res/values/strings.xml`. Keep text on Karoo screens concise and scannable for small displays.
- Respect Karoo unit preferences (`UnitSystem.METRIC` / `UnitSystem.IMPERIAL`) and tap-interception rules during active/paused rides.
