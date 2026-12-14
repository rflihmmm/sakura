# Sakura — Entity Relationship Diagram (ERD)

Local-first **SQLite** database schema for **Sakura** (*Saku + Rancangan*), a Kotlin Multiplatform personal finance management app targeting Android and iOS.

## Design Principles

- **Exact Monetary Amounts (`INTEGER`)**: All monetary values (`balance`, `target_amount`, `amount`, `limit_amount`) are stored as `INTEGER` (`Long` in Kotlin) representing whole currency units (e.g., `85000` for `Rp 85.000`). Floating-point types are avoided to prevent rounding errors.
- **Atomic Transfers**: Pocket-to-pocket transfers (`TRANSFER`) and income/expense entries execute inside a single SQLite transaction so pocket balances never drift out of sync.
- **Time-Series Indexing**: `transactions` is indexed on `(occurred_at)` and `(pocket_id, occurred_at)` for fast Calendar dot indicators, History filtering, Budget progress, and Weekly/Monthly Analytics.
- **Schema Versioning & Migrations**: Managed via **SQLDelight** (`.sq` schema + `.sqm` migration scripts) with compile-time migration verification (`verifyMigrations = true`).

---

## Entity Relationship Diagram

```mermaid
erDiagram
    pockets {
        INTEGER id PK
        TEXT name
        TEXT description
        INTEGER balance
        INTEGER target_amount
        TEXT color_token
        TEXT icon_key
        INTEGER is_primary
        INTEGER is_archived
        INTEGER sort_order
        INTEGER created_at
        INTEGER updated_at
    }

    categories {
        INTEGER id PK
        INTEGER parent_id FK
        TEXT name
        TEXT type
        TEXT icon_key
        TEXT color_token
        INTEGER is_default
        INTEGER is_archived
        INTEGER sort_order
        INTEGER created_at
    }

    transactions {
        INTEGER id PK
        TEXT type
        INTEGER amount
        INTEGER pocket_id FK
        INTEGER to_pocket_id FK
        INTEGER category_id FK
        INTEGER occurred_at
        TEXT note
        INTEGER created_at
        INTEGER updated_at
    }

    budgets {
        INTEGER id PK
        INTEGER category_id FK
        TEXT month_key
        INTEGER limit_amount
        INTEGER alert_threshold_pct
        INTEGER created_at
        INTEGER updated_at
    }

    app_preferences {
        TEXT pref_key PK
        TEXT pref_value
        INTEGER updated_at
    }

    pockets ||--o{ transactions : "source (pocket_id)"
    pockets ||--o{ transactions : "destination (to_pocket_id)"
    categories ||--o{ categories : "has sub-categories"
    categories ||--o{ transactions : "classifies"
    categories ||--o{ budgets : "allocated in"
```

---

## Table Specifications

### 1. `pockets` (*Saku*)
Represents user wallets, cash accounts, emergency funds, and savings goals (e.g., *Saku Harian*, *Tabungan Sakura*, *Dana Darurat*, *Saku Liburan*).

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique pocket identifier |
| `name` | `TEXT` | `NOT NULL` | Display name |
| `description` | `TEXT` | `NOT NULL DEFAULT ''` | Short subtitle (e.g., `BCA & Cash`) |
| `balance` | `INTEGER` | `NOT NULL DEFAULT 0` | Current balance in whole units |
| `target_amount` | `INTEGER` | `NULL` | Optional savings goal target |
| `color_token` | `TEXT` | `NOT NULL DEFAULT 'primary'` | M3 Expressive token (`primary`, `tertiary`, `secondary`, `surface`) |
| `icon_key` | `TEXT` | `NOT NULL DEFAULT 'wallet'` | Icon identifier |
| `is_primary` | `INTEGER` | `NOT NULL DEFAULT 0` | `1` if default pocket for quick entry |
| `is_archived` | `INTEGER` | `NOT NULL DEFAULT 0` | Soft-archive flag (`0` = active, `1` = archived) |
| `sort_order` | `INTEGER` | `NOT NULL DEFAULT 0` | Display ordering |
| `created_at` | `INTEGER` | `NOT NULL` | Epoch milliseconds |
| `updated_at` | `INTEGER` | `NOT NULL` | Epoch milliseconds |

---

### 2. `categories` (*Kategori & Sub-Kategori*)
Classifies expenses and income (e.g., *Food & Coffee* -> *Dining Out*, *Coffee & Snacks*). Top-level categories have `parent_id = NULL`, while sub-categories reference their parent category.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique category identifier |
| `parent_id` | `INTEGER` | `NULL REFERENCES categories(id) ON DELETE CASCADE` | Parent category ID (`NULL` for top-level) |
| `name` | `TEXT` | `NOT NULL` | Category label |
| `type` | `TEXT` | `NOT NULL CHECK (type IN ('EXPENSE', 'INCOME'))` | Transaction direction |
| `icon_key` | `TEXT` | `NOT NULL` | Icon identifier |
| `color_token` | `TEXT` | `NOT NULL DEFAULT 'primary'` | M3 Expressive accent token |
| `is_default` | `INTEGER` | `NOT NULL DEFAULT 0` | `1` for seeded system categories |
| `is_archived` | `INTEGER` | `NOT NULL DEFAULT 0` | Soft-archive flag |
| `sort_order` | `INTEGER` | `NOT NULL DEFAULT 0` | Display ordering |
| `created_at` | `INTEGER` | `NOT NULL` | Epoch milliseconds |

**Indexes:**
- `idx_categories_parent` on `categories(parent_id)`

---

### 3. `transactions` (*Riwayat Transaksi*)
Stores all expenses, income, and pocket-to-pocket transfers, powering **Home**, **History & Calendar**, **Budgets**, and **Analytics**.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique transaction identifier |
| `type` | `TEXT` | `NOT NULL CHECK (type IN ('EXPENSE', 'INCOME', 'TRANSFER'))` | Entry kind |
| `amount` | `INTEGER` | `NOT NULL CHECK (amount > 0)` | Positive transaction amount |
| `pocket_id` | `INTEGER` | `NOT NULL REFERENCES pockets(id) ON DELETE RESTRICT` | Source pocket (or target for `INCOME`) |
| `to_pocket_id` | `INTEGER` | `NULL REFERENCES pockets(id) ON DELETE RESTRICT` | Destination pocket (required when `type = 'TRANSFER'`) |
| `category_id` | `INTEGER` | `NULL REFERENCES categories(id) ON DELETE SET NULL` | Category (`NULL` allowed for `TRANSFER`) |
| `occurred_at` | `INTEGER` | `NOT NULL` | User-selected transaction timestamp (epoch ms) |
| `note` | `TEXT` | `NOT NULL DEFAULT ''` | Optional user note |
| `created_at` | `INTEGER` | `NOT NULL` | Record creation epoch ms |
| `updated_at` | `INTEGER` | `NOT NULL` | Last update epoch ms |

**Indexes:**
- `idx_transactions_occurred_at` on `transactions(occurred_at DESC)`
- `idx_transactions_pocket_date` on `transactions(pocket_id, occurred_at DESC)`
- `idx_transactions_category_date` on `transactions(category_id, occurred_at DESC)`

---

### 4. `budgets` (*Rancangan*)
Stores monthly spending limits per expense category.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique budget identifier |
| `category_id` | `INTEGER` | `NOT NULL REFERENCES categories(id) ON DELETE CASCADE` | Target expense category |
| `month_key` | `TEXT` | `NOT NULL` | Billing period key (`YYYY-MM`, e.g., `2026-12`) |
| `limit_amount` | `INTEGER` | `NOT NULL CHECK (limit_amount >= 0)` | Monthly budget cap |
| `alert_threshold_pct` | `INTEGER` | `NOT NULL DEFAULT 85` | Warning badge threshold (`0–100`) |
| `created_at` | `INTEGER` | `NOT NULL` | Epoch milliseconds |
| `updated_at` | `INTEGER` | `NOT NULL` | Epoch milliseconds |

**Constraints & Indexes:**
- `UNIQUE (category_id, month_key)` — One budget rule per category per month.
- `idx_budgets_month` on `budgets(month_key)`.

---

### 5. `app_preferences` (*Pengaturan*)
Key-value configuration table for app-wide settings shown in **Settings**, allowing new preferences to be added without schema migrations.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `pref_key` | `TEXT` | `PRIMARY KEY NOT NULL` | Unique preference key |
| `pref_value` | `TEXT` | `NOT NULL` | String-encoded setting value |
| `updated_at` | `INTEGER` | `NOT NULL` | Epoch milliseconds |

**Standard Keys:**
- `theme_color`: `pink` \| `green` \| `violet` \| `blue` (default `pink`)
- `app_icon_variant`: `pink` \| `green` \| `violet` \| `blue` (default `pink`)
- `dark_mode`: `true` \| `false` (default `false`)
- `currency_code`: ISO currency code (default `IDR`)
- `cycle_start_day`: `1`–`28` (default `1`)
- `reminder_enabled`: `true` \| `false` (default `true`)
- `reminder_time`: 24h `HH:mm` (default `20:00`)
- `biometric_enabled`: `true` \| `false` (default `true`)
- `language`: `en` \| `id` (default `en`)

---

## Migration History

| Version | Migration File | Summary |
| :--- | :--- | :--- |
| `1` | Initial schema (`SakuraDatabase.sq`) | Core tables (`pockets`, `categories`, `transactions`, `budgets`), indexes, and default seed data |
| `2` | `1.sqm` (`1 -> 2`) | Adds key-value `app_preferences` table, `alert_threshold_pct` on `budgets`, and `idx_transactions_type_date` for faster History filtering |
| `3` | `2.sqm` (`2 -> 3`) | Adds self-referencing `parent_id` and `idx_categories_parent` to `categories` for sub-category support |
