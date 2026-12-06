# MyMy — Project Brief v2 (updated, both apps)

Companion to the source files, in the same spirit as your original brief (2026-11-14), updated
with everything built since: notifications, wallet ledger, rate limiting, server-driven home
content + settings + live pricing editing, and the MymyManager staff/owner app.

## 0. How to use this

The owner is sharing the real Android Studio projects and PHP files. **Files are the source of
truth for code** — if this brief and a file disagree, the file wins. Never invent file contents
you weren't given; ask the owner to paste them.

## 1. Product and stack (unchanged)

Android home-services marketplace (ServiceMarket-style UI), Bangladesh (Chattogram/Dhaka), ৳.
Two apps, one backend:
- **Customer app** — package `com.example.mymy`, applicationId `com.ghorfix.app`.
- **MymyManager** — package `com.example.mymymanager`, for owner/managers/workers.
- **Backend** — PHP 7.4-compatible (no 8.0-only syntax — arrow functions and `str_contains` have
  both caused syntax errors on the live server), MySQL/PDO, `https://academy.geniuszoo.com/API/`.
Both apps use their own `ApiClient.post(ctx, endpoint, body, callback)` (Volley), auto-attaching
a token and redirecting to `AuthActivity`/login on 401.

## 2. Conventions (unchanged, still true)

- `ApiClient.body("key", value, ...)` builds the JSON body; `ApiClient.body()` sends `{}`.
- Always check `isFinishing()` in callbacks.
- Server uses HTTP 400/403/404/409/429 for expected errors, **never 401** — 401 means "logged
  out" to the app and triggers a forced logout. Rate-limit responses are 429.
- `config.php` contract: `respond(array)`, `fail(string $msg, int $code = 400)`, `db(): PDO`,
  `input(): array`, `auth_user(array $in): int`, `new_token()`, `normalize_phone(string): ?string`,
  `user_json(...)`, `const ADMIN_KEY`. Staff backend adds `staff_lib.php`'s
  `staff_auth($in, ['owner'|'manager'|'worker'])`.
- Inner views with `clickable="true"` swallow taps on their parent card — use
  `makeCardTappable()` (disables child clicks, makes the card itself clickable).
- **The server decides price — the app never does.** (This was TODO in the original brief;
  it's now done — see §6.)

## 3. File map

### 3.1 Customer app (`mymy`) — unchanged files not re-listed; new/changed since 11-14:
| File | Purpose |
|---|---|
| `AppNotification`, `NotificationStore`, `NotificationAdapter`, `NotificationsActivity` | Real server-backed notifications (was local-only) |
| `WalletActivity`, `WalletAdapter`, `WalletEntry` | Reads real `wallet_history.php` ledger (dropped the old fake gift-card model) |
| `ServiceCatalog` | `build()`/`acUnits()`/`propertySize()` unchanged (AC/Pest screens); **new** `fromJson()` builds a `Config` from the server's live pricing JSON |
| `ServiceBookingActivity` | Named services now fetch pricing from `service_catalog_get.php` async; AC/Pest kind still local |
| `CheckoutActivity` | Sends the customer's option **selections** to `bookings_create.php`, not a price; quotes the real price via `service_price.php` before showing it |
| `AllServicesActivity` | New: full A-Z service list + client-side search, opened from the Home screen's former "Smiles Points" box |
| `BookingsFragment` | Unchanged except refreshes notifications on resume |

### 3.2 MymyManager (new app, full list)
| File | Purpose |
|---|---|
| `ApiClient`, `Session`, `BaseActivity`, `Ui` | Same conventions as customer app; `Session.role(ctx)` / `Session.ROLE_OWNER` gate owner-only screens |
| `DashboardActivity` | Tile grid (dynamic `GridLayout`, not fixed buttons) — Settings, Home Content, Service Catalog, Prices (legacy/unused), Payments, Bookings, Worker Jobs |
| `SettingsActivity` | Owner-only: reward %/cap/min-order, bKash/Nagad numbers |
| `HomeContentActivity` | Owner-only: banners/promos/sections/cards editor (replace-all-per-type save) |
| `PricesActivity` | Owner-only: flat `services` table editor — **currently orphaned/unused**, kept from an earlier iteration |
| `CatalogActivity` / `CatalogEditActivity` | Owner-only: the real, live pricing editor — per-service sections/options (add/mult/discount/badge) |
| `PaymentsActivity` | Verify/reject bKash/Nagad transaction IDs |

### 3.3 PHP (all in `/API/`)
Unchanged from the original brief: `config.php`, `login.php`, `register.php`, `logout.php`,
`bookings_list.php`, `referral_*.php`, `payment_methods/instructions/submit/due.php`,
`admin_payments.php`, `admin_resets.php`, `forgot_request/reset.php`, `delete_account.php`,
`privacy.html`.

New/changed since 11-14:
| File | Purpose |
|---|---|
| `rate_limit.php` | `rate_guard()`/`rate_hit()`/`rate_clear()` — login/register brute-force guard, 429 |
| `notify_lib.php`, `notifications_list.php`, `notifications_read.php` | Real notifications, idempotent via `ref_key` |
| `wallet_history.php` | Real ledger read for `WalletActivity` |
| `booking_rate.php` | Customer rating submission |
| `home_content.php`, `staff_home_get.php`, `staff_home_save.php` | Server-driven Home content + owner editor |
| `staff_settings_get.php`, `staff_settings_update.php` | Reward/payment settings editor |
| `staff_prices_get.php`, `staff_prices_save.php` | Legacy flat price editor — unused by any pricing logic now |
| `service_catalog.php` | **The pricing engine** — `sc_build()`/`sc_total()`, AC/Pest whitelist + DB-driven sections |
| `service_catalog_get.php` | Customer app: fetch one service's live sections |
| `staff_catalog_get.php`, `staff_catalog_save_one.php` | Owner editor backend for the above |
| `bookings_create.php` | Rewritten: recomputes price server-side from the customer's selections, never trusts a client price |
| `service_price.php` | Live price quote (same engine as `bookings_create.php`), used by checkout to display the real total |

## 4. Database — new tables since 11-14

```sql
CREATE TABLE rate_limits (...);          -- see rate_limit.php for exact columns
CREATE TABLE notifications (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL,
  type VARCHAR(30) NOT NULL,
  title VARCHAR(120) NOT NULL,
  body VARCHAR(255) NOT NULL,
  ref_key VARCHAR(80) NULL UNIQUE,
  read_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE home_banners(...), home_promos(...), home_sections(...), home_cards(...);
-- (unchanged from 11-14 brief, now also owner-editable via staff_home_*.php)

CREATE TABLE app_settings (k VARCHAR(40) PRIMARY KEY, v VARCHAR(255) NOT NULL)
  ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;   -- reward rules, now also owner-editable
CREATE TABLE payment_methods (...);         -- unchanged, now also owner-editable

CREATE TABLE services (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL UNIQUE,
  category VARCHAR(60) NOT NULL DEFAULT '',
  price INT UNSIGNED NOT NULL DEFAULT 0,
  active TINYINT(1) NOT NULL DEFAULT 1,
  sort_order INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;   -- legacy, currently unused by any live pricing logic

CREATE TABLE service_pricing (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL UNIQUE,
  base INT NOT NULL DEFAULT 0,
  sections JSON NOT NULL,                 -- [{title,hint,cards,options:[{label,add,mult,discountPct,badge}]}]
  active TINYINT(1) NOT NULL DEFAULT 1,
  sort_order INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;   -- THE real, live, owner-editable pricing source
```

## 5. Pricing architecture (the single most important change since 11-14)

The original brief's #1 roadmap item — "Server-side prices (Step 2): the app currently sends
`price` (tamperable)" — is done, in two layers:

1. **Security**: `bookings_create.php` never trusts a client-sent price. It recomputes the total
   itself from the customer's option selections (`sc_build()` + `sc_total()` in
   `service_catalog.php`), the same way the Android UI computes it.
2. **Live editing**: for the 35 "named" services (everything except the AC Cleaning and Pest
   Control item lists), every section/option/price/discount/badge is stored in
   `service_pricing` and editable live from MymyManager's **Service Catalog** screen — no app
   rebuild needed. The customer app fetches this same data via `service_catalog_get.php`.

**Still hardcoded (disclosed, not hidden):** `AcServiceActivity`/`PestGardeningActivity`'s 12+17
item prices. Validated server-side against a fixed whitelist, but not live-editable yet.

## 6. Setup checklist (order)

1. Run all SQL from §4 (new tables), then `sql/seed_service_pricing.sql` once (fills
   `service_pricing` with the 35 services' current real prices).
2. Upload all PHP files to `/API/`, including the rewritten `bookings_create.php` and
   `service_price.php` — **after** step 1, never before (empty `service_pricing` = every booking
   fails with "service not available").
3. Add MymyManager's new activities to its manifest (`CatalogActivity`, `CatalogEditActivity`,
   `SettingsActivity`, `HomeContentActivity`, `PricesActivity`), each `android:exported="false"`.
4. Test order: log in to MymyManager as owner → Service Catalog → edit one option's price →
   Save → in the customer app, book that exact service, pick that option, confirm the checkout
   total and the created booking both reflect the new price.

## 7. Known open issues (carried over + new)
- Legacy teal color remnants possibly still in `ServiceIcons.TEAL`/old XML (per 11-14 brief).
- AC/Pest item prices not yet live-editable (see §5).
- Cancel/refund flow for paid online bookings; auto-expiry of unpaid online bookings — not built.
- Wallet top-up — explicitly deferred by the owner, not built.
- `services` table / `PricesActivity` are orphaned — safe to ignore or repurpose later.

## 8. Renaming the app
`applicationId` (`com.ghorfix.app`) is already separate from the Java package
(`com.example.mymy`/`com.example.mymymanager`) — that's normal and needs no further change.
To change the **visible** name: edit `<string name="app_name">` in each app's
`res/values/strings.xml`. Only rename the Java package itself via Android Studio's
**Refactor → Rename** on the package (never by hand) if you also want the source folders renamed.

## 9. Preparing for GitHub (secrets to remove first)
Known secrets that must **never** be committed: `config.php` (DB credentials + `ADMIN_KEY`),
`mymy-firebase-key.json` (Firebase service-account key), `.my.cnf` (DB password file — these two
were previously found sitting inside the public `/API/` folder and should already be moved above
`public_html` and rotated). See the accompanying `.gitignore` and `config.sample.php`.

*End of brief.*
