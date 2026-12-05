# Smart Grocery Reminder — Project Status & Handoff Guide

**Last Updated:** 2026-12-05  
**Current Status:** **Phases 1–6 Complete & Verified** → Ready for **Phase 7 (Real-World Testing & Optimisation)**  
**Environment:** Windows 11 (16 GB RAM), Android Studio (AGP 8.13.2 / Gradle 8.14.8), Tested on Xiaomi 11T and Vivo X90 Pro+  
**Package / Application ID:** `com.smartgrocery.reminder`  
**Minimum SDK:** API 26 (Android 8.0) | **Target / Compile SDK:** API 35  

---

## 1. Phase Progress Overview

| Phase | Description | Status |
| :--- | :--- | :--- |
| **Phase 1** | Planning, Feasibility, Tech Stack & Architecture | **Done** |
| **Phase 2** | UI/UX Design (4-Tab Navigation, Forest Green & Soft Mint Green Material 3) | **Done** |
| **Phase 3** | Basic App: Android Studio Setup, Room Database, Multiple Lists, Add/Edit Items, Home Dashboard | **Done & Tested** |
| **Phase 4** | Smart Shop-Category Matching Engine, Starter Rules, Category & Rule Manager, Matching Tester | **Done & Tested** |
| **Phase 5** | Location Integration: Permissions, OpenStreetMap Overpass (+ Photon Fallback) with 24h/2km Cache, Favourite & Manual Shops, 25-Shop Priority Geofencing, WorkManager Refresh | **Done & Tested** (Found 12 shops on Xiaomi 11T) |
| **Phase 6** | Notification System: Shop Reminder Channel, Notification Preview, Cooldown + Remaining-Item Duplicate Prevention, Recent Reminder History | **Done** |
| **Phase 7** | Real-World Testing & Optimisation (Walking/driving near shops, Xiaomi battery-saver check, bug fixes) | **Next Up** |
| **Phase 8** | Privacy & Google Play Compliance (Privacy Policy hosting, Data Safety, App Icon, Store Screenshots, Background Location Video) | **Pending** |
| **Phase 9** | Google Play Publication (Signed AAB, Play Console setup, 14-day Closed Test, Production Release) | **Pending** |
| **Phase 10** | Future Improvements (Dark mode, cloud sync, barcode scanner, etc.) | **Postponed to v2.0+** |

---

## 2. Phase 7 Progress Log (UI Polish)

| Date | Change | File |
| :--- | :--- | :--- |
| 2026-12-05 | Map & Google Search converted to compact `FilledTonalIconButton`s in the expanded shop card, freeing space for **Save Custom / Edit Custom** | `ui/nearby/NearbyShopsScreen.kt` |
| 2026-12-05 | Refresh button converted to a fixed `40.dp` `FilledTonalIconButton` (icon ⇄ `20.dp` spinner, no text), matching the Map/Search icon buttons and freeing header width. Title kept `weight(1f)` + `maxLines = 1` ellipsis so no device can squeeze or reflow the button | `ui/nearby/NearbyShopsScreen.kt` |
| 2026-12-05 | **Duplicate shop grouping**: same-named shops within 50 m (`ShopRepository.DUPLICATE_SHOP_RADIUS_METERS`) collapse into one Nearby card showing "N branches • nearest X". Tapping the card lists every branch with its own distance, address, **map** and **favourite** buttons (plus delete for manual branches), so the 2nd/3rd nearest branch is still reachable; header Map/Search/Edit act on the highest-priority branch. Geofence planning applies the same 50 m/name dedupe so one visit can't fire two notifications for the same place | `NearbyShopsScreen.kt`, `GeofenceManager.kt`, `ShopRepository.kt` |
| 2026-12-05 | Shop distances now available immediately after launch: `ShopViewModel` seeds `userLat/userLng` from `AppPreferences.lastRefresh*`, so cards show **m/km away** instead of falling back to a label. Fallback is now "Distance unavailable" (or "Your custom shop") when no position has ever been recorded | `ShopViewModel.kt`, `NearbyShopsScreen.kt` |
| 2026-12-05 | Nearby shop cards: fallback subtitle changed from "Saved shop"/"Manual shop" to **"Found nearby"** / **"Your custom shop"**. The old wording wrongly implied the user saved OSM shops; the label only appears when no distance is known yet | `ui/nearby/NearbyShopsScreen.kt` |
| 2026-12-05 | **+ Add new shop** inside the Choose-shops picker: quick form (name, address, Use GPS, Find location via Photon/Geocoder, lat/lng, favourite) saves a manual shop without leaving the item form; the new shop is auto-selected for the item and inherits the item's shop categories. Picker labels now distinguish **Your custom shop** from **Found nearby** (OSM shops auto-cached by the app) instead of the ambiguous "Saved shop" | `AddEditItemScreen.kt` |
| 2026-12-05 | Per-item **Do not notify** card (Room `notifyEnabled`, DB v3). Muted items keep their shop choices and still show as matches in Nearby, but are excluded from notification item lists and from geofence priority selection (`includeMuted = false`) | `Entities.kt`, `AppDatabase.kt`, `ShopMatcher.kt`, `AddEditItemScreen.kt`, `GeofenceManager.kt`, `GeofenceBroadcastReceiver.kt` |
| 2026-12-05 | **Specific shops** picker in the item form (Room `shopNames`, DB v3): any saved shop (custom, favourite, or OSM) can be selected. Picker always lists **favourites first**, then custom shops, then the rest alphabetically, and each row has a **tappable star** (40dp target) to favourite/unfavourite without leaving the picker; the row never jumps — order is snapshotted when the picker opens and only re-sorts on reopen; `ShopMatcher` matches shops by exact name (case-insensitive) in addition to category. Muted indicator and shop chips shown on grocery list cards | `ShopMatcher.kt`, `AddEditItemScreen.kt`, `GroceryListScreen.kt`, `AppNavigation.kt` |

---

## 3. Locked-In Architecture & Key Decisions

- **Offline-First Local Storage:** Room Database (`smart_grocery_db`, version 3 with `MIGRATION_1_2` + `MIGRATION_2_3` to preserve user data across upgrades) + `SharedPreferences` (`AppPreferences`). No backend or user login required for v1.0.
- **UI & Theme:** Jetpack Compose + Material 3 Light & Dark Themes (Forest Green `#1B5E20` / Soft Mint Green `#A5D6A7`), user-selectable **Appearance** in Settings (**Phone Default**, **Light**, **Dark**), and 4-tab bottom navigation (`Home`, `Lists`, `Nearby`, `Settings`).
- **Shop Discovery:** Free OpenStreetMap Overpass API (`overpass-api.de`, `overpass.kumi.systems`, `maps.mail.ru`) using fast exact-tag queries (4 km), with automatic fallback to Photon (`photon.komoot.io`, `limit=25`). Results are strictly filtered within **10 km** and cached locally for 24h / 2 km.
- **Geofencing Strategy:** Maximum **25 active geofences** (well below Android's 100 limit), prioritized by **Favourite shops first**, then **closest shops** that match at least 1 unpurchased grocery item. `WorkManager` refreshes the shop list/geofences every 6 hours.
- **Duplicate Prevention:** Checks `Shop ID` + configurable **cooldown hours** (default 6h) + **remaining unpurchased matching items**.
- **Custom & Manual Shops:** Users can add custom shops directly from the Nearby tab (`+ Custom Shop` or **Save Custom** on any discovered shop), look up real coordinates via **`Find Real Loc`** (Photon + Android `Geocoder`) or **Use GPS**, filter by **Custom**, pin **Favourites**, and verify pins via **Open in Map**.

---

## 4. Project File Structure

```text
SmartGroceryReminder/app/src/main/
├── AndroidManifest.xml
└── java/com/smartgrocery/reminder/
    ├── MainActivity.kt
    ├── data/
    │   ├── database/
    │   │   ├── AppDatabase.kt
    │   │   ├── Converters.kt
    │   │   ├── Entities.kt          (GroceryListEntity, GroceryItemEntity, ShopCategoryEntity, DefaultItemRuleEntity, ShopEntity, NotificationHistoryEntity)
    │   │   ├── GroceryDao.kt
    │   │   └── ShopDao.kt
    │   ├── models/
    │   │   ├── DefaultCatalog.kt    (ProductCategories, DefaultShopData)
    │   │   └── ShopMatcher.kt       (Item-to-shop matching & OSM tag mapping)
    │   └── repositories/
    │       ├── AppPreferences.kt
    │       ├── GroceryRepository.kt
    │       └── ShopRepository.kt
    ├── location/
    │   ├── geofencing/
    │   │   ├── GeofenceBroadcastReceiver.kt
    │   │   ├── GeofenceManager.kt
    │   │   └── GeofenceRefreshWorker.kt
    │   └── shops/
    │       └── OverpassShopClient.kt
    ├── notifications/
    │   └── ReminderNotificationManager.kt
    └── ui/
        ├── grocery/
        │   ├── AddEditItemScreen.kt
        │   ├── GroceryListScreen.kt
        │   └── GroceryViewModel.kt
        ├── home/
        │   └── HomeScreen.kt
        ├── navigation/
        │   └── AppNavigation.kt
        ├── nearby/
        │   ├── AddEditShopScreen.kt
        │   ├── NearbyShopsScreen.kt
        │   └── ShopViewModel.kt
        ├── settings/
        │   ├── CategoryManagementScreen.kt
        │   ├── LocationSettingsScreen.kt
        │   └── SettingsScreen.kt
        └── theme/
            ├── Color.kt
            ├── Theme.kt
            └── Type.kt
```

---

## 5. How to Continue in a New Chat

To continue in a new chat, share this file (`PROJECT_STATUS.md`) and say:
> *"We are at **Phase 7: Real-World Testing & Optimisation** of `SmartGroceryReminder`. Please guide me through testing background geofence notifications on my Xiaomi 11T (including battery settings), and then move to Phase 8 (Privacy Policy & Store Assets) and Phase 9 (Google Play Publication)."*
