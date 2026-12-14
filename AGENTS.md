# AGENTS.md — Sakura

Instructions for AI coding and design agents working on **Sakura** (*Pocket + Plan* / *Saku + Rancangan*), a Kotlin Multiplatform personal finance app for Android and iOS.

---

## 1. Language & Repository Conventions

- **Codebase & Docs**: Write all Kotlin code, SQLDelight schemas/migrations, resource keys, tests, comments, and docs (`ERD.md`, `AGENTS.md`) in **English**.
- **Localization (`i18n`)**: Support **English** (`shared/src/commonMain/composeResources/values/strings.xml`) and **Indonesian** (`shared/src/commonMain/composeResources/values-in/strings.xml`). Resolve all UI copy via `stringResource(Res.string.*)` and `AppLanguage` (`id.rflihmmm.sakura.i18n`).
- **Design Source**: Keep [sakura.figcraft](file:///home/raflihamdani/Development/sakura/sakura.figcraft) as the visual source of truth (its existing Indonesian design copy is intentional unless asked otherwise).

---

## 2. Mandatory Skills Policy

Before executing specialized tasks, read the relevant local skill's `SKILL.md`:

- **FigCraft operations** (inspecting, designing, prototyping, exporting): read `figcraft`.
- **Missing capability / domain tooling**: if a required skill is not available locally, search for and discover one using `/find-skills` (`find-skills`) before proceeding.
- **UI & Visual polish**: consult `ui-ux-pro-max` / `design-system` / `antislop` when designing or reviewing UI components.
- **Testing & Debugging**: follow `tdd` or `diagnosing-bugs` when building features or investigating failures.

---

## 3. Kotlin Multiplatform & Database Standards

- **Shared-First Architecture**: Place domain logic, SQLDelight database, theme, i18n, and Compose UI inside `shared/src/commonMain`. Keep `androidApp` and `iosApp` thin platform entry points.
- **Exact Monetary Math**: Store and compute all currency amounts as `Long` whole/minor units (`INTEGER` in SQLite). Never use `Float` or `Double` for money.
- **SQLDelight & Migrations**:
  - Schema & queries: [SakuraDatabase.sq](file:///home/raflihamdani/Development/sakura/shared/src/commonMain/sqldelight/id/rflihmmm/sakura/db/SakuraDatabase.sq); entity diagram: [ERD.md](file:///home/raflihamdani/Development/sakura/ERD.md).
  - Keep compatibility with SQLite 3.18 (`android-minSdk = 24`): avoid `ON CONFLICT (...) DO UPDATE`; use `INSERT OR IGNORE` + `UPDATE` inside `database.transaction {}`.
  - When changing tables, snapshot the prior schema (`<v>.db` in `shared/src/commonMain/sqldelight/databases/`), write `<v>.sqm`, append new columns at the end of `CREATE TABLE` to match `ALTER TABLE ... ADD COLUMN` ordinal positions, and keep `verifyMigrations = true`.
  - Store user settings in the key-value `app_preferences` table via `PreferenceKeys` rather than adding schema columns per setting.
  - Execute balance-mutating writes (expenses, income, pocket transfers) atomically inside `database.transaction {}` with `PRAGMA foreign_keys = ON`.
- **Icons (`compose-material-symbols`)**:
  - Use `MaterialSymbol.Filled.Rounded` (active/selected) and `MaterialSymbol.Outlined.Rounded` (inactive) with `MaterialSymbols.*` constants and the `tint` parameter (not `color`).
  - Launcher icons belong in `androidApp/src/main/res/` and `iosApp/iosApp/Assets.xcassets/`; in-app UI assets belong in `shared/src/commonMain/composeResources/`.
- **Verification Gate**: After code, resource, or schema edits, run and pass:
  ```bash
  ./gradlew :shared:verifySqlDelightMigration :shared:compileAndroidMain :androidApp:compileDebugKotlin :shared:testAndroidHostTest
  ```

---

## 4. Material 3 Expressive Design System

Reference [SakuraTheme.kt](file:///home/raflihamdani/Development/sakura/shared/src/commonMain/kotlin/id/rflihmmm/sakura/ui/theme/SakuraTheme.kt) and the `Design System` page in `sakura.figcraft`:

- **Color Roles**: `primary` (`#C83E6B` Sakura Rose), `primaryContainer` (`#FFD9E2`), `secondary` (`#7A535D`), `tertiary` (`#256A4C` / `#C7F2DA` for positive cashflow & income), `surface` (`#FFF8F8`), `surfaceContainerLow` (`#FDF1F4`), `surfaceContainer` (`#F8E8EC`), `error` (`#BA1A1A` for expenses).
- **Expressive Shapes**: `32.dp` hero cards & bottom sheets, `24.dp`–`28.dp` content cards, `18.dp`–`20.dp` list rows/inputs, `CircleShape` (`999.dp`) for pills, badges, FABs, and active navigation indicators.
- **Navigation**: Keep the 5-tab `SakuraBottomNavBar` (`HOME`, `HISTORY`, `BUDGETS`, `ANALYTICS`, `POCKETS`). Place secondary utilities (Settings, About, Export/Backup) inside the top-bar menu dialog rather than adding extra navbar tabs.

---

## 5. FigCraft MCP Workflow

Use the `figcraft` MCP server (attached to running FigCraft on `127.0.0.1:7979`) for all design work in [sakura.figcraft](file:///home/raflihamdani/Development/sakura/sakura.figcraft):

- **Inspect Before Editing**: Call `inspect_document` / `get_node` to check existing pages (`Design System`, `Mobile Screens`, `App Icons`), frames (`390 × 844`), and node IDs.
- **Create & Update Designs**:
  - Build screens with `create_node` (using nested `children` and transparent wrapper frames `fill = "#00000000"`) or `file.import` for SVG vector artwork.
  - Group repeated UI into components/instances where appropriate and maintain consistent `450px` horizontal spacing between mobile frames.
- **Review Visually**: Always run `screenshot` on modified pages or frame `ids` and inspect the rendered PNG to confirm zero text clipping, zero FAB/card overlaps, and proper contrast.
- **Wire Interactive Prototypes**:
  - Configure viewport with `proto.settings` (`390 × 844`) and register flows with `proto.flow.add`.
  - Wire interactions via `batch` + `proto.interaction.add` (`dest` belongs inside `action: {"type": "navigate", "dest": <id>}`) using `dissolve`, `slideIn`/`slideOut`, or `moveIn`/`moveOut`.
  - Test or display live flows with `proto.preview` / `proto.present`.
- **Save & Export**: Always finish with `save_file` to `/home/raflihamdani/Development/sakura/sakura.figcraft`. When updating app icons, export SVG + multi-size PNGs (`48`–`1024`) to `design/icons/<variant>/` and sync `androidApp` / `iosApp` icon assets.
