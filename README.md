<p align="center">
  <img src="design/icons/main/sakura-icon-main-192.png" width="96" alt="Sakura App Icon" />
</p>

<h1 align="center">Sakura</h1>

<p align="center">
  <strong>Pocket + Plan (<em>Saku + Rancangan</em>)</strong> — A Kotlin Multiplatform personal finance app for Android and iOS.
</p>

<p align="center">
  <a href="https://github.com/rflihmmm/sakura/releases/latest">
    <img src="https://img.shields.io/github/v/release/rflihmmm/sakura?include_prereleases&logo=github&style=for-the-badge&label=Latest%20Release" alt="Latest release">
  </a>
  <img src="https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Multiplatform" />
  <img src="https://img.shields.io/badge/Compose-Multiplatform-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform" />
  <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" alt="GPLv3 license">
</p>

---

**Sakura** combines **Saku** (*pocket*) and **Rancangan** (*plan*) into one focused personal finance workspace—helping you record daily transactions, organize pockets, stay on top of monthly budgets, and review spending habits without clutter.

## Features

- **Home Dashboard**: Total pocket balance with a persistent hide/unhide privacy toggle, remaining monthly budget pill, quick transaction entry, and recent activity.
- **Activity & Calendar**: Interactive monthly calendar with daily summaries, transaction search (with auto-hiding calendar when typing), and multi-criteria filtering.
- **Pockets (Wallets)**: Manage cash, bank, e-wallet, and foreign-currency (*valas*) pockets, archive/restore pockets, and transfer balances atomically.
- **Monthly Budgets**: Set category spending limits, track warning/over-budget progress, and copy budgets from previous months.
- **Analytics**: Income vs. expense comparison, category & sub-category donut breakdown, multi-currency summary, and a customizable **Analysis Start Date** (e.g., payday cycle starting on the 25th).
- **Personalization & Localization**: Material 3 Expressive themes, light/dark mode, English & Indonesian (`EN` / `ID`) language switching, and customizable number formatting.
- **Backup, Reminders & Updates**: Daily transaction reminders, local JSON backup/restore, and built-in GitHub Release update checking & Android APK installation from **About App**.

## Screenshots

| Home | Activity | Budgets | Analytics | Pockets |
| :---: | :---: | :---: | :---: | :---: |
| <img src="design/screenshots/home.png" width="160" alt="Home Screen" /> | <img src="design/screenshots/activity.png" width="160" alt="Activity Screen" /> | <img src="design/screenshots/budgets.png" width="160" alt="Budgets Screen" /> | <img src="design/screenshots/analytics.png" width="160" alt="Analytics Screen" /> | <img src="design/screenshots/pockets.png" width="160" alt="Pockets Screen" /> |

## Download

Pre-built Android APKs are published on the [GitHub Releases](https://github.com/rflihmmm/sakura/releases/latest) page.

1. Download the latest `.apk` asset from [Releases](https://github.com/rflihmmm/sakura/releases/latest).
2. Install it on your Android device (allow **Install unknown apps** if prompted).
3. Future updates can be checked and installed directly inside **Settings → About App**.

## Requirements

- **JDK**: 11 or newer
- **Android**: Android SDK (minSdk `24`, compileSdk/targetSdk `37`)
- **iOS** *(optional)*: macOS with Xcode

## Build From Source

1. **Clone the repository**
   ```bash
   git clone https://github.com/rflihmmm/sakura.git
   cd sakura
   ```

2. **Build & run Android (Debug)**
   ```bash
   # Build debug APK (androidApp/build/outputs/apk/debug/androidApp-debug.apk)
   make build
   # or: ./gradlew :androidApp:assembleDebug

   # Install directly to a connected device
   make install
   ```

3. **Build signed Android Release APK**
   Create `keystore.properties` in the project root (ignored by Git):
   ```properties
   storeFile=../sakura-release.jks
   storePassword=your_store_password
   keyAlias=sakura
   keyPassword=your_key_password
   ```
   Then run:
   ```bash
   make build-release
   # or: ./gradlew :androidApp:assembleRelease
   ```
   Output: `androidApp/build/outputs/apk/release/androidApp-release.apk`

4. **Run iOS**
   Open [`iosApp/`](./iosApp) in Xcode and run on an iOS simulator or device.

5. **Run verification & unit tests**
   ```bash
   ./gradlew :shared:verifySqlDelightMigration :shared:compileAndroidMain :androidApp:compileDebugKotlin :shared:testAndroidHostTest
   ```

## Supports

### Project Structure

```text
sakura/
├── androidApp/                 # Android entry point, manifest, launcher icons, signing config
├── iosApp/                     # iOS Xcode project and SwiftUI wrapper
├── shared/                     # Shared KMP module
│   └── src/
│       ├── commonMain/         # Compose UI, domain repositories, SQLDelight schema, i18n, theme
│       ├── androidMain/        # Android drivers, reminders, backup & APK update controllers
│       ├── iosMain/            # iOS drivers, reminders, backup & GitHub client implementations
│       └── androidHostTest/    # Unit & database migration tests
├── design/                     # Exported app & notification icon assets
├── sakura.figcraft             # Visual design source of truth
├── ERD.md                      # SQLite / SQLDelight entity-relationship documentation
├── AGENTS.md                   # Coding, architecture, and design guidelines
└── Makefile                    # Convenience targets for Android build & device testing
```

### Contributing Guide

Contributions are welcome! Please follow these steps:

1. Fork the repository and create a feature branch from `staging` (or `main` for hotfixes).
2. Keep shared logic, UI, and SQLDelight schemas in `shared/src/commonMain` using `Long` minor/whole units for monetary amounts (never `Float`/`Double`).
3. Provide both English and Indonesian copy in [`AppLanguage.kt`](./shared/src/commonMain/kotlin/id/rflihmmm/sakura/i18n/AppLanguage.kt).
4. Ensure the verification gate passes before opening a Pull Request:
   ```bash
   ./gradlew :shared:verifySqlDelightMigration :shared:compileAndroidMain :androidApp:compileDebugKotlin :shared:testAndroidHostTest
   ```
5. Open a Pull Request describing your changes clearly.

For bug reports or feature requests, please open an issue on [GitHub Issues](https://github.com/rflihmmm/sakura/issues).

## License

This project is licensed under the terms of the [LICENSE](LICENSE) file.
