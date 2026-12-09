# AKI FILES

**AKI FILES** is a privacy-first, intelligent native Android file-management platform by **Aki Tech PLC**.

**Tagline:** Your Files. Your Privacy. Your Intelligence.

## Product baseline

- Native Android application built with Kotlin, Jetpack Compose, and Material 3.
- Premium light and dark themes.
- Smart file management, organization, search, and storage intelligence.
- Encrypted private vault with Android Keystore-backed key protection.
- Document scanning, PDF and media processing, and format conversion.
- Hybrid AI: on-device first, optional cloud processing with explicit user consent.
- Optional sharing, backup, and cloud integrations.
- Free, Pro, and Business editions.

Core file management and vault capabilities are designed to work offline. AI is advisory and cannot autonomously delete, move, share, or upload user files. Cloud processing and backup are opt-in.

## Project status

- **A1 — Product and architecture baseline:** frozen at v1.0.
- **A2 — Repository foundation assessment:** complete.
- **A3 — Android foundation:** initial native Compose scaffold committed; clean CI verification pending.

## Build

The CI workflow provisions JDK 17, Gradle 9.6.0, and Android SDK API 37 on a hosted runner. Run:

```bash
gradle assembleDebug
gradle testDebugUnitTest
gradle lintDebug
```

A Gradle wrapper is a follow-up foundation task; the initial CI uses a pinned Gradle distribution until the wrapper binary can be generated and verified.

## Project documents

- [Product Requirements Document](docs/product/PRD.md)
- [Architecture Baseline](docs/architecture/ARCHITECTURE.md)
- [Delivery Plan and Evidence Gates](docs/delivery/PHASE-GATES.md)
- [A2 Foundation Assessment](docs/assessment/A2-FOUNDATION-ASSESSMENT.md)

## Engineering principles

Privacy by default. Local-first core. Android-native storage permissions. No silent file mutations. No unconsented uploads. Every implementation phase must include exact commit SHA, build and test evidence, known limitations, and a readiness decision.

**Owner:** Aki Tech PLC  
**Repository:** https://github.com/akefadaka-git/aki-files
