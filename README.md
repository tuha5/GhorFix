# GhorFix

GhorFix is a home-services marketplace for Bangladesh, made up of two linked Android apps and a shared backend: customers book services like cleaning, AC repair, pest control, laundry, and more, while staff and owners manage bookings, pricing, and workers from a separate management app.

## Project Structure

```
GhorFix/
├── customer-app/     Android app customers use to browse and book services
├── manager-app/      Android app for staff, managers, and the owner
└── backend-api/      Shared PHP/MySQL backend powering both apps
```

## Apps

### Customer App (`customer-app/`)
- Package: `com.example.mymy`
- Browse services by category or search the full catalog
- Book a service with live, server-verified pricing
- Track bookings, manage addresses, payment methods, and wallet
- Push notifications, referrals, ratings, and more

### Manager App (`manager-app/`)
- Package: `com.example.mymymanager`
- Role-based access: Owner / Manager / Worker
- Assign and track bookings and worker jobs
- Live pricing & catalog editor — owners can edit every service's sections, options, and prices in real time, with changes reflected instantly in the customer app
- Staff management, payment approvals, dashboard overview

## Backend (`backend-api/`)
- PHP 7.4-compatible REST API, MySQL database
- Token-based authentication, role-based staff endpoints
- Server-side pricing engine — the server (not the app) computes every booking's final price, validated against the live catalog, closing off client-side price tampering
- See `backend-api/config.sample.php` for the required configuration template

## Getting Started

1. **Backend**: copy `backend-api/config.sample.php` to `config.php` and fill in your own database credentials and keys. Import the SQL schema (see project docs) into MySQL, then deploy the `backend-api/` folder to a PHP-enabled server.
2. **Customer app**: open `customer-app/` in Android Studio, point it at your backend's base URL, and run.
3. **Manager app**: open `manager-app/` in Android Studio the same way. Log in with an owner/manager/worker account to access role-specific features.

## Security Notes

- `config.php` (real database credentials) and any Firebase Admin SDK service-account key are **excluded from this repository** via `.gitignore` and must be created locally from the provided samples.
- `google-services.json` in the Android projects is Firebase's public client configuration (not a secret) and is safe to keep committed.

## Tech Stack

- **Android**: Java, RecyclerView, Volley-based networking
- **Backend**: PHP, MySQL (PDO)
- **Notifications**: Firebase Cloud Messaging

## Status

Actively built as a personal/portfolio project. Core booking, pricing, and catalog-management flows are functional end-to-end; see in-app TODOs for smaller open items (e.g. category-specific pricing for a few AC/Pest items).

## License

No license has been set yet — all rights reserved by the author unless stated otherwise.
