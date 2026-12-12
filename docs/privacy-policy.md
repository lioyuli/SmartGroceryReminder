# CartWayfinder — Privacy Policy

**Last updated:** 5 December 2026
**App:** CartWayfinder (`com.smartgrocery.reminder`)
**Developer:** Elevate360
**Contact:** https://github.com/lioyuli/SmartGroceryReminder/issues

CartWayfinder is an offline-first grocery list app that can remind you about items when you are near a shop. This policy explains exactly what the app handles and what leaves your phone.

## Summary

- No account, sign-in, advertising, analytics or crash-reporting service is used.
- Your grocery lists, shops, settings and notification history are stored only on your device.
- Your location is used on the device to find shops and to trigger reminders. Coordinates are sent to OpenStreetMap services to look up shops near you; they are not stored by us and are not sold.
- You can stop all location use at any time in Settings, or by uninstalling the app.

## Information the app handles

**Grocery content.** List names, item names, quantities, notes, categories, selected shops and purchase state. Stored in a local database on your device.

**Shops you save.** Shop names, addresses, coordinates, categories and favourite status, including shops you add yourself. Stored locally.

**Location.** With your permission, the app reads your device location (approximate and precise) to:
1. search for shops near you;
2. create geofences around shops that match your list;
3. send a reminder when you enter one of those geofences.

While reminders are enabled, location is also read in the background (when the app is closed or not in use), because a geofence can only fire if Android is allowed to check your position. The last successful coordinates are cached on your device so distances can be shown at launch; they are overwritten on the next refresh.

**Notification history.** A local record of reminders already shown for each shop, used to avoid repeating the same reminder within your cooldown window. Stored locally and cleared from Settings.

**Settings.** Reminder on/off, pause state, trigger radius, cooldown, theme and appearance. Stored locally in app preferences.

## What leaves your device

CartWayfinder has no backend and no user accounts. Data leaves the device only in these cases:

| Destination | What is sent | Why |
| :--- | :--- | :--- |
| OpenStreetMap Overpass mirrors (`overpass-api.de`, `overpass.kumi.systems`) | A bounding box around your position (derived coordinates) and shop-type filters | To find supermarkets, pharmacies, bakeries and similar shops near you |
| Photon (`photon.komoot.io`) | Your search text and/or a position bias | Fallback shop search and "find real location" for custom shops |
| Android `Geocoder` (provided by your device's Google Play services or OEM) | An address or place name | Fallback coordinate lookup |
| Google Maps / your browser | A shop's coordinates or name | Only when you tap **Map**, **Search on Google** or **Open in Maps** |

These requests are made over HTTPS. We do not operate the servers above and do not receive a copy of your requests or location. Each provider handles data under its own privacy policy (OpenStreetMap Foundation, Komoot, Google).

We do **not** sell, rent, or share your data for advertising, and we do not use third-party analytics or advertising SDKs.

## Map data and attribution

Shop and place information is derived from **OpenStreetMap**, © OpenStreetMap contributors, made available under the [Open Database License (ODbL)](https://opendatacommons.org/licenses/odbl/). NearCart displays the attribution "Shop data © OpenStreetMap contributors" in the Nearby screen and in Settings, and links to https://www.openstreetmap.org/copyright.

Place search uses **Photon** (open source, Komoot). Photon's public demo server is used on a best-effort basis; if that service is unavailable, the app falls back to other OpenStreetMap Overpass mirrors or Android's geocoder.

## Permissions and why they are needed

- **Precise and approximate location** — find shops near you and measure distance.
- **Background location** — deliver reminders while the app is closed. Requested only after an in-app explanation and your explicit choice; you may continue with "While using the app" only.
- **Notifications** — show shop reminders. Optional; without it the app still works as a list.
- **Internet** — reach the shop-lookup services above. The app otherwise works offline with saved shops.

You can revoke any permission in Android Settings. Revoking location stops shop discovery and reminders but leaves your lists intact.

## Storage, retention and deletion

All app data is stored locally on your device. There is no server-side account or backup operated by us.

- **Delete an item or list** inside the app; **Clear purchased** removes bought items after confirmation.
- **Clear history** in Settings removes the local notification log.
- **Uninstall CartWayfinder** to remove all local data, including the database and preferences.
- Android's own backup may copy app data if you have device backup enabled; that copy is controlled by your Google account, not by us.

Because we hold no data about you, there is nothing for us to delete on request; uninstalling is the complete deletion path.

## Children

CartWayfinder is a general-audience shopping utility and is not directed to children under 13. We do not knowingly collect personal information from children.

## Security

Network requests use HTTPS. Local data is protected by Android's app sandbox. No method of storage or transmission is completely secure, so keep your device lock enabled.

## Changes

If this policy changes, the "last updated" date above changes and the new version is published at the same URL. Material changes will be noted in the app's release notes.

## Contact

Questions about this policy or the app's data handling: **https://github.com/lioyuli/SmartGroceryReminder/issues**.
