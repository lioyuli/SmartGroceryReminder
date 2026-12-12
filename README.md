# CartWayfinder

An offline-first Android grocery list app that reminds you when you pass near a shop that carries the items you still need to buy.

## Features

- **Multiple Grocery Lists** — Organize items across separate lists with quick add/edit and purchased-item tracking.
- **Smart Shop Matching** — Automatically matches grocery items to shop categories using built-in rules, or lets you pin specific shops and mute notifications per item.
- **Nearby Shop Discovery** — Finds nearby shops using the OpenStreetMap Overpass API with Photon fallback, cached locally (24 hours / 2 km) and grouped by nearby branches.
- **Custom & Favourite Shops** — Add custom shops via GPS or address lookup, star favourites, and prioritize them for reminders.
- **Battery-Conscious Geofencing** — Registers up to 25 active geofences prioritized by favourites and proximity for shops with unpurchased matching items, refreshed in the background via WorkManager.
- **Duplicate Reminder Prevention** — Enforces per-shop cooldowns and checks remaining unpurchased items before notifying.
- **Material 3 Light & Dark Themes** — Supports Phone Default, Light, and Dark appearance modes.

## Screenshots

| Home | Lists | Nearby | Settings |
| :---: | :---: | :---: | :---: |
| <img src="design/screenshot/Xiaomi%2011T/Screenshot_20261205_193029.png" width="200" alt="Home screen" /> | <img src="design/screenshot/Xiaomi%2011T/Screenshot_20261205_193042.png" width="200" alt="Lists screen" /> | <img src="design/screenshot/Xiaomi%2011T/Screenshot_20261205_193047.png" width="200" alt="Nearby shops screen" /> | <img src="design/screenshot/Xiaomi%2011T/Screenshot_20261205_193053.png" width="200" alt="Settings screen" /> |

## Tech Stack

- **Language:** Kotlin (`2.0.21`), Java 17 target
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Local Storage:** Room (`2.6.1`) with KSP + `SharedPreferences`
- **Location & Background Work:** Google Play Services Location (`21.3.0`), AndroidX WorkManager (`2.10.0`)
- **Shop Data:** OpenStreetMap Overpass API & Photon geocoding (no API keys required)
- **Android SDK:** Min SDK `26` (Android 8.0) | Target & Compile SDK `35`

## Getting Started

### Prerequisites

- Android Studio (with AGP `8.13.2` / Gradle `8.14.8` support)
- JDK 17
- Android SDK Platform 35

### Build from Source

1. Clone the repository:

   ```bash
   git clone https://github.com/lioyuli/SmartGroceryRemider.git
   cd SmartGroceryRemider
   ```

2. Build the debug APK:

   ```bash
   # Linux / macOS
   ./gradlew assembleDebug

   # Windows
   .\gradlew.bat assembleDebug
   ```

   Or open the project root (`SmartGroceryReminder`) in Android Studio and run the `app` configuration on an emulator or physical device.

> **Note:** No API keys or `.env` configuration are needed. Shop discovery uses public OpenStreetMap Overpass and Photon endpoints.

## Project Structure

```text
app/src/main/java/com/smartgrocery/reminder/
├── MainActivity.kt
├── data/
│   ├── database/       # Room entities, DAOs, migrations, converters
│   ├── models/         # Default catalog and shop-matching engine
│   └── repositories/   # Grocery, shop, and preference repositories
├── location/
│   ├── geofencing/     # GeofenceManager, BroadcastReceiver, WorkManager refresh
│   └── shops/          # ShopDiscoverySource & OverpassShopClient
├── notifications/      # ReminderNotificationManager
└── ui/
    ├── grocery/        # Grocery lists & add/edit item screens
    ├── home/           # Home dashboard
    ├── navigation/     # Bottom navigation & routes
    ├── nearby/         # Nearby shops & custom shop screens
    ├── settings/       # Settings, categories, and location disclosure
    └── theme/          # Material 3 colors, typography, and theme
```

## Permissions & Privacy

CartWayfinder stores your grocery lists, custom shops, and reminder history locally on your device. It has no user accounts, analytics, or ad SDKs.

- `INTERNET` — Queries OpenStreetMap Overpass / Photon for nearby shops or custom shop address lookup.
- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` — Used to discover nearby shops and trigger geofence reminders when you pass a matching shop.
- `POST_NOTIFICATIONS` — Displays shop reminder notifications.

See [docs/privacy-policy.md](docs/privacy-policy.md) for full details.

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
