# CartWayfinder — Project Status & Handoff Guide

_Formerly "Smart Grocery Reminder". Package stays `com.smartgrocery.reminder`._

**Last Updated:** 2026-12-05  
**Current Status:** **Phases 1–7 Complete & Verified** → **Phase 8 (Privacy & Play Compliance) In Progress**  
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
| **Phase 7** | Real-World Testing & Optimisation (Walking/driving near shops, Xiaomi battery-saver check, bug fixes) | **Done** — device testing on Xiaomi 11T & Vivo X90 Pro+, UI/branding, duplicate grouping |
| **Phase 8** | Privacy & Google Play Compliance (Privacy Policy hosting, Data Safety, App Icon, Store Screenshots, Background Location Video) | **In Progress** — policy, data safety, listing, icon & feature graphic drafted; hosting, screenshots and video outstanding |
| **Phase 9** | Google Play Publication (Signed AAB, Play Console setup, 14-day Closed Test, Production Release) | **Pending** |
| **Phase 10** | Future Improvements (Dark mode, cloud sync, barcode scanner, etc.) | **Postponed to v2.0+** |

---

## 2. Phase 7 Progress Log (UI Polish)

| Date | Change | File |
| :--- | :--- | :--- |
| 2026-12-05 | Map & Google Search converted to compact `FilledTonalIconButton`s in the expanded shop card, freeing space for **Save Custom / Edit Custom** | `ui/nearby/NearbyShopsScreen.kt` |
| 2026-12-05 | Refresh button converted to a fixed `40.dp` `FilledTonalIconButton` (icon ⇄ `20.dp` spinner, no text), matching the Map/Search icon buttons and freeing header width. Title kept `weight(1f)` + `maxLines = 1` ellipsis so no device can squeeze or reflow the button | `ui/nearby/NearbyShopsScreen.kt` |
| 2026-12-05 | **Renamed to CartWayfinder** (from NearCart; launcher label `strings.xml`, Home masthead + tagline). Package/application ID stays `com.smartgrocery.reminder` (only the label changed). Launcher icon (final): adaptive `ic_launcher` / `ic_launcher_round`, **citrus gradient** (`#FFD166`→`#EFA12E`) with a **forest map pin containing a cream cart** — chosen to avoid looking like the green cart icons already on Play (`Мій улюблений магазин` etc.). `ic_launcher_monochrome` + `mipmap-anydpi-v33` cover Android 13 themed icons. Play 512×512 PNG at `design/cartwayfinder-icon-512.png`; rejected directions in `design/icon-concepts-v2.svg` and `design/icon-concepts-v3.svg` | `strings.xml`, `AndroidManifest.xml`, `res/drawable`, `res/mipmap-anydpi-v26`, `design/icon-concepts.svg` |
| 2026-12-05 | **Provider migration prep**: `ShopDiscoverySource` interface (`findNearbyShops(lat, lng)`) with `OverpassShopClient` as the default implementation injected into `ShopRepository` — swapping to Geoapify/self-hosted is a new class plus one constructor argument. Provider failures are now typed (`ShopDiscoveryException.NoConnection / RateLimited / Unavailable`) and logged per mirror, with distinct UI messages so "no internet", "service busy" and "service unavailable" are no longer one generic map error | `ShopDiscoverySource.kt`, `OverpassShopClient.kt`, `ShopRepository.kt`, `ShopViewModel.kt` |
| 2026-12-05 | Battery note moved from a stray paragraph under the Nearby card into the **Status card**, directly under the monitoring line, and reworded to say what happens and why: "Android may hold an alert for a minute or two to save battery, so reminders can arrive just after you pass the shop." | `HomeScreen.kt` |
| 2026-12-05 | **Home hybrid layout**: divider-only "newspaper" Home replaced with editorial **sheets** — flat cards, 1dp hairlines, 14dp radius — for Status, Shopping and Nearby, keeping the eyebrow + serif masthead and the paper palette. Lists/Nearby/Settings keep the same sheet treatment | `HomeScreen.kt` |
| 2026-12-05 | **Editorial-minimal redesign**: warm bone paper (#F7F6F1), white sheets, forest ink (#1F3D2B, 11:1) and bronze accent (#8A5A2B, 5.4:1); system **serif** for screen headings, sans for body; uppercase letter-spaced eyebrows; flat cards with 1dp hairlines instead of elevation; 24dp margins; corners reduced to 4/8/10/14/20. Home rebuilt from card stack into divider-separated sections (Status / Shopping / Nearby / footnote); Lists, Nearby and Settings adopt the same sheet + eyebrow treatment | `ui/theme/*`, `HomeScreen.kt`, `GroceryListScreen.kt`, `NearbyShopsScreen.kt`, `SettingsScreen.kt` |
| 2026-12-05 | **Dark theme fully neutralised**: dark scheme no longer contains any green. Buttons, selected chips, nav-bar indicator, cards and surfaces now use neutral greys (`#E4E4DF` primary on `#121212`, containers `#2F2F2C`/`#31312E`), with amber tertiary kept for favourites only. All pairs ≥ 5.8:1 (body 14.69:1, secondary 8.75:1). Light theme keeps the forest-green brand | `ui/theme/Color.kt`, `ui/theme/Theme.kt` |
| 2026-12-05 | **Dark-mode typography**: screen titles, the Home summary count and section headers use a new `ColorScheme.headingColor` (brand green in light, plain foreground in dark) so headings no longer render mint-green; dark body greys neutralised (`#E9E9E6` / `#B5B8B3`, 14.25:1 and 8.64:1) to remove the green cast; secondary accent text moved to `onSurfaceVariant` | `Theme.kt`, `Color.kt`, all four tab screens |
| 2026-12-05 | **Faster page transitions**: `NavHost` overrides the default 700 ms fade with a 180/140 ms cross-fade (enter/exit, including pop), so tab switches feel immediate | `AppNavigation.kt` |
| 2026-12-05 | **Design pass (Apple HIG principles, crafted Material 3)**: full semantic palette in `Color.kt` (all body text ≥ 7:1, icons ≥ 3:1 — the old amber star at 2.7:1 moved to the `tertiary` role), complete type scale in `Type.kt` (11sp floor, consistent weights), shape tokens in `Theme.kt` (8/12/16/24). Fixed status-card contrast pairs on Home, pluralised counts, added a confirmation for **Clear purchased**, made Nearby and Settings chips wrap with `FlowRow` (no clipping at 360dp/large font), and updated empty-state copy | `ui/theme/*`, `HomeScreen.kt`, `GroceryListScreen.kt`, `NearbyShopsScreen.kt`, `SettingsScreen.kt` |
| 2026-12-05 | **Duplicate shop grouping**: same-named shops within 50 m (`ShopRepository.DUPLICATE_SHOP_RADIUS_METERS`) collapse into one Nearby card showing "N branches • nearest X". Tapping the card lists every branch with its own distance, address, **map** and **favourite** buttons (plus delete for manual branches), so the 2nd/3rd nearest branch is still reachable; header Map/Search/Edit act on the highest-priority branch. Geofence planning applies the same 50 m/name dedupe so one visit can't fire two notifications for the same place | `NearbyShopsScreen.kt`, `GeofenceManager.kt`, `ShopRepository.kt` |
| 2026-12-05 | Shop distances now available immediately after launch: `ShopViewModel` seeds `userLat/userLng` from `AppPreferences.lastRefresh*`, so cards show **m/km away** instead of falling back to a label. Fallback is now "Distance unavailable" (or "Your custom shop") when no position has ever been recorded | `ShopViewModel.kt`, `NearbyShopsScreen.kt` |
| 2026-12-05 | Nearby shop cards: fallback subtitle changed from "Saved shop"/"Manual shop" to **"Found nearby"** / **"Your custom shop"**. The old wording wrongly implied the user saved OSM shops; the label only appears when no distance is known yet | `ui/nearby/NearbyShopsScreen.kt` |
| 2026-12-05 | **+ Add new shop** inside the Choose-shops picker: quick form (name, address, Use GPS, Find location via Photon/Geocoder, lat/lng, favourite) saves a manual shop without leaving the item form; the new shop is auto-selected for the item and inherits the item's shop categories. Picker labels now distinguish **Your custom shop** from **Found nearby** (OSM shops auto-cached by the app) instead of the ambiguous "Saved shop" | `AddEditItemScreen.kt` |
| 2026-12-05 | Per-item **Do not notify** card (Room `notifyEnabled`, DB v3). Muted items keep their shop choices and still show as matches in Nearby, but are excluded from notification item lists and from geofence priority selection (`includeMuted = false`) | `Entities.kt`, `AppDatabase.kt`, `ShopMatcher.kt`, `AddEditItemScreen.kt`, `GeofenceManager.kt`, `GeofenceBroadcastReceiver.kt` |
| 2026-12-05 | **Specific shops** picker in the item form (Room `shopNames`, DB v3): any saved shop (custom, favourite, or OSM) can be selected. Picker always lists **favourites first**, then custom shops, then the rest alphabetically, and each row has a **tappable star** (40dp target) to favourite/unfavourite without leaving the picker; the row never jumps — order is snapshotted when the picker opens and only re-sorts on reopen; `ShopMatcher` matches shops by exact name (case-insensitive) in addition to category. Muted indicator and shop chips shown on grocery list cards | `ShopMatcher.kt`, `AddEditItemScreen.kt`, `GroceryListScreen.kt`, `AppNavigation.kt` |

---

## 3. Phase 8 — Privacy & Play Compliance

Everything needed for **App content** and the store listing is drafted in `docs/`. Developer identity is set to **Elevate360** / `https://github.com/lioyuli/SmartGroceryReminder/issues`; only the hosted privacy URL and the new GitHub repo URL remain to be filled.

| Deliverable | File | Status |
| :--- | :--- | :--- |
| Privacy policy (source) | `docs/privacy-policy.md` | Draft complete |
| Privacy policy (hostable page) | `docs/privacy-policy.html` | **Published** at `https://elevateha360-ai.github.io/CartWayfinder-legal/privacy-policy.html` (public legal repo; app source stays private) |
| Play listing copy | `docs/play-store-listing.md` | Complete |
| Data safety answers + background-location justification | `docs/data-safety.md` | Complete |
| Screenshot list + video script | `docs/screenshots-and-video.md` | Complete |
| App icon 512 | `design/cartwayfinder-icon-512.png` | Done |
| Feature graphic 1024×500 | `design/feature-graphic-1024x500.png` | Done |
| In-app background location disclosure | `LocationSettingsScreen.kt` | Done (CartWayfinder wording, accurate data statement) |

**Outstanding for Phase 8**

- [x] Policy live at `https://elevateha360-ai.github.io/CartWayfinder-legal/privacy-policy.html`; paste it into Play Console. App source repo can remain private.
- [ ] Fill developer name / contact email in policy, listing and console.
- [ ] Capture 6–8 phone screenshots at 1080 × 2160 (raw 1080 × 2400 exceeds Play's 2:1 limit).
- [ ] Record the 30–90 s background-location video, upload unlisted, attach to the Location declaration.
- [ ] Complete every **App content** form in Play Console using `docs/data-safety.md`.
- [ ] Confirm the privacy policy URL is reachable before submitting the declaration.

---

## 4. Locked-In Architecture & Key Decisions

- **Offline-First Local Storage:** Room Database (`smart_grocery_db`, version 3 with `MIGRATION_1_2` + `MIGRATION_2_3` to preserve user data across upgrades) + `SharedPreferences` (`AppPreferences`). No backend or user login required for v1.0.
- **UI & Theme:** Jetpack Compose + Material 3 Light & Dark Themes (Forest Green `#1B5E20` / Soft Mint Green `#A5D6A7`), user-selectable **Appearance** in Settings (**Phone Default**, **Light**, **Dark**), and 4-tab bottom navigation (`Home`, `Lists`, `Nearby`, `Settings`).
- **Shop Discovery:** Free OpenStreetMap Overpass API (`overpass-api.de`, `overpass.kumi.systems`) using fast exact-tag queries (4 km), with automatic fallback to Photon (`photon.komoot.io`, `limit=25`). Results are strictly filtered within **10 km** and cached locally for 24h / 2 km.
- **Geofencing Strategy:** Maximum **25 active geofences** (well below Android's 100 limit), prioritized by **Favourite shops first**, then **closest shops** that match at least 1 unpurchased grocery item. `WorkManager` refreshes the shop list/geofences every 6 hours.
- **Duplicate Prevention:** Checks `Shop ID` + configurable **cooldown hours** (default 6h) + **remaining unpurchased matching items**.
- **Custom & Manual Shops:** Users can add custom shops directly from the Nearby tab (`+ Custom Shop` or **Save Custom** on any discovered shop), look up real coordinates via **`Find Real Loc`** (Photon + Android `Geocoder`) or **Use GPS**, filter by **Custom**, pin **Favourites**, and verify pins via **Open in Map**.

---

## 5. Project File Structure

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

## 6. How to Continue in a New Chat

To continue in a new chat, share this file (`PROJECT_STATUS.md`) and say:
> *"We are at **Phase 8: Privacy & Play Compliance** of **CartWayfinder** (`com.smartgrocery.reminder`). The policy, data-safety answers, listing copy, icon and feature graphic are in `docs/` and `design/`. Please help me host the privacy policy, capture screenshots, record the background-location video, complete Play Console App content, and then move to Phase 9 (signed AAB and publication)."*
