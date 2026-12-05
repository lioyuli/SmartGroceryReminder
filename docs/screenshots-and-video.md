# CartWayfinder — store screenshots and background-location video

## Screenshot specs

Play Console accepts 2–8 phone screenshots per device type.

| Rule | Value |
| :--- | :--- |
| Format | PNG or JPEG, 24-bit, no alpha |
| Minimum | 320 px on the short side |
| Maximum | 3840 px on the long side |
| Aspect ratio | No more than 2:1 |

Your Vivo X90 Pro+ is 20:9 (2.22:1), which is **outside** Play's 2:1 limit. Export at **1080 × 2160** (exactly 2:1) or **1080 × 1920** (16:9), not the raw 1080 × 2400 capture. In Android Studio's screenshot tool, crop before export; alternatively capture, then crop the status bar area of the image.

Keep the status bar clean: full battery, 5G/Wi-Fi, and a plausible time (09:41 or similar). Turn on light mode for consistency across the set.

## Shot list (capture in this order)

| # | Screen | Setup | Caption to overlay (short) |
| :--- | :--- | :--- | :--- |
| 1 | Home | 3–5 unpurchased items, monitoring active, 20 shops | "Reminders, when you're near." |
| 2 | Lists — unpurchased items | A realistic weekly list (milk, bread, eggs, detergent) | "Everything you need, off your head." |
| 3 | Add item — "Where can you buy this?" | Supermarket + Pharmacy selected, one specific shop, Do-not-notify card visible | "Choose the shops that sell it." |
| 4 | Nearby — grouped shop card expanded | A card with branches open, map/search/edit row visible | "See which shops have your items." |
| 5 | Notification shade / reminder | Trigger a reminder (Settings → Notification preview) | "A nudge as you walk in." |
| 6 | Nearby — filter chips + favourites | All / Favourites / Custom visible, a starred shop at top | "Favourites first." |
| 7 | Settings — Appearance + location radius | Dark mode selected to show the neutral theme | "Light or dark, your choice." |
| 8 | Add shop — Use GPS / Find location | Real coordinates filled, feedback line visible | "Add any shop, with a real location." |

Captions are optional; if you overlay text, use the app's serif face at ~64 px on a bone band, keep it under 6 words, and never put text over the status bar or navigation bar.

## Background-location video (required for the declaration)

Play reviewers need to see **why** background location is core, not just that it is requested.

| Rule | Value |
| :--- | :--- |
| Length | 30–90 seconds |
| Content | Real screen recording; no stock footage, no slides |
| Upload | YouTube, **Unlisted**; paste the link into the Location permissions declaration |

### Script

1. **0:00–0:08 — context.** Open CartWayfinder on Home with a list already containing items. Say: "CartWayfinder reminds you what to buy when you reach a shop that sells it."
2. **0:08–0:20 — the list.** Show Lists and the "Where can you buy this?" chips on an item. Say: "Each item is matched to shop types, or to one exact shop."
3. **0:20–0:32 — the disclosure.** Open Settings → Location & reminder radius, tap the background-location button so the in-app disclosure appears. Read the key line: "It is used while the app is closed so the reminder can fire when you arrive." Show that a lesser option ("Only while using") exists.
4. **0:32–0:45 — grant + map.** Allow "All the time", return to Nearby, tap Refresh, show shops loading with distances.
5. **0:45–1:05 — the moment.** With the app backgrounded (press Home), walk or simulate arrival at a matched shop. Show the notification arriving with the matching items.
6. **1:05–1:20 — close.** Open Settings → history to show the logged reminder, then say: "Location stays on the device; coordinates are only sent to OpenStreetMap to find shops."

### Recording tips

- Record at 1080p/30; do not add music that could trigger a copyright claim.
- If you cannot physically walk to a shop, use a mock-location app on a test device and note in the video description that the location was simulated for demonstration.
- Keep the notification visible for at least 4 seconds so reviewers can read it.
- Show the app's package name once (`Settings → About phone → Apps → CartWayfinder`) if the reviewer needs to confirm it is the same app.

## After capture

Drop the final images in `design/screenshots/` with numbered names (`01-home.png` … `08-add-shop.png`) and I can review framing, contrast and caption legibility before you upload.
