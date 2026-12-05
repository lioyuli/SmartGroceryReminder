# CartWayfinder — Google Play Data safety answers

Use these answers in **Play Console → App content → Data safety**. They match the code and the privacy policy; if either changes, update this sheet first.

## Section 1: Data collection and security

| Question | Answer | Why |
| :--- | :--- | :--- |
| Does your app collect or share any of the required user data types? | **Yes** | Location is transmitted to shop-lookup services |
| Is all of the user data collected by your app encrypted in transit? | **Yes** | All endpoints use HTTPS |
| Do you provide a way for users to request that their data is deleted? | **No account data exists** — answer "No" and explain: all data is local; uninstall deletes it | No backend, no accounts |

## Section 2: Data types

Only one category applies.

### Location → Approximate location and Precise location

| Field | Answer |
| :--- | :--- |
| Collected | **Yes** |
| Shared | **Yes** |
| Processed ephemerally | **Yes** |
| Required or optional | **Required** for the core reminder feature (a list-only mode exists with foreground permission only) |
| Purpose | **App functionality** |
| Who receives it | OpenStreetMap Overpass mirrors, Photon (Komoot), Android Geocoder |

Explanation to paste in the "Shared" description:

> Coordinates (or a bounding box derived from them) are sent over HTTPS to OpenStreetMap-based services to find shops near the user: overpass-api.de, overpass.kumi.systems, maps.mail.ru, and photon.komoot.io. The developer receives no copy and stores nothing on a server. The data is used only to answer that request and is not used for advertising or analytics.

### Everything else

Answer **No** for: personal info (name, email, phone, address, user IDs), financial info, health and fitness, messages, photos and videos, audio, files and docs, calendar, contacts, app activity (in-app search history, installed apps, other actions), web browsing, app info and performance (crash logs, diagnostics), device or other IDs.

Justification if reviewed: the app has no account system, no analytics SDK, no ads, and no crash reporter. Grocery lists, shops, settings and notification history never leave the device.

## Section 3: Other Play Console declarations

| Form | Answer |
| :--- | :--- |
| Ads | No ads |
| In-app purchases | No |
| Government app | No |
| Financial features | None |
| Health apps | No |
| News app | No |
| Data deletion | No account; uninstall removes all data (state this in the privacy policy) |
| Target audience | 18+ |
| Content rating questionnaire | Utility; no violence, sex, language, drugs, gambling, user content or sharing |

## Background location declaration

Play requires a separate declaration plus a video for `ACCESS_BACKGROUND_LOCATION`.

**Core feature affected:** location-based grocery reminders.

**Justification text (paste into the declaration):**

> CartWayfinder's core function is to remind the user about grocery items when they arrive at a shop that sells them. That requires detecting geofence transitions while the app is not open — a user cannot be expected to keep the app on screen while shopping. The app asks for "While using the app" first and shows an in-app disclosure explaining why background access is needed before requesting "Allow all the time". If background access is denied, the app continues to work as a grocery list with foreground-only location. No location data is stored on a server, sold, or used for advertising.

**Checklist before submitting the declaration:**

- [x] In-app prominent disclosure exists (`LocationSettingsScreen.kt`, dialog "Background location").
- [x] Disclosure names the feature, explains background use, and offers a lesser option.
- [ ] Record the video described in `screenshots-and-video.md` and upload it unlisted.
- [ ] Privacy policy URL publicly reachable and mentions background location (it does).
