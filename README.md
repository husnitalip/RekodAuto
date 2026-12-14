# RekodAuto

**RekodAuto** is a premium Android logbook for car servicing, built for Malaysian drivers.
Record every service with its **location, odometer, price and items**, and never miss the
**next service, road tax, insurance or PUSPAKOM** date.

Kotlin · Jetpack Compose (Material 3) · Room · Hilt · WorkManager · DataStore · Google Play Billing 8 · AdMob + UMP

---

## Features

### Free
- **Service records**: date, odometer, title, service types (engine oil, filters, brakes, tyres, ATF, battery, aircond, road tax, insurance, PUSPAKOM, …)
- **Workshop & location**: workshop name, address, *use current GPS location*, open in Google Maps, one-tap reuse of past workshops
- **Price breakdown**: line items (oil, filter, labour…) with an auto total, or a single total in RM
- **Upcoming service**: when you save a service, a reminder is created automatically for *+X km or +Y months, whichever comes first*. Category defaults are pre-filled (e.g. engine oil 10,000 km / 6 months).
- **Manual reminders** for road tax, insurance, PUSPAKOM, tyres, battery and more
- **Notifications**: a daily background check alerts when something is due soon (14 days / 1,000 km) or overdue
- **Dashboard**: big odometer hero card, next-service progress bar, spending this year and all time, recent services
- **History**: grouped by year with yearly totals, search, filter by service type
- Ads: adaptive banner on the main tabs, plus an interstitial after every 3rd new service saved (never mid-task)

### Pro (Google Play Billing)
| Perk | Why users pay |
|---|---|
| No ads | Clean experience |
| Unlimited vehicles | Free plan allows 1 vehicle; families have several |
| **Service history PDF** | Professional report to show buyers, so the car sells at a better price |
| Receipt photos | Proof of service attached to each record |
| Cost insights | 12-month spending chart, cost per km, average interval, spend by category, top workshops |
| Backup / restore & CSV export | Move phones without losing history; open in Excel |

Products to create in **Play Console → Monetize**:

| Product ID | Type | Price (Malaysia) |
|---|---|---|
| `rekodauto_pro_monthly` | Subscription (monthly base plan) | RM 2.45 |
| `rekodauto_pro_yearly` | Subscription (yearly base plan) | RM 19.95 |
| `rekodauto_pro_lifetime` | One-time product | RM 39.95 |

Products only appear after the app is uploaded to a testing track (internal testing is enough) and the products are active.
Debug builds also have a **"Simulate Pro"** switch (Settings and paywall) for testing without buying.

---

## Setup

1. Open the project in Android Studio (Narwhal or newer; JDK 17+).
2. **AdMob**: debug builds always use Google's test ads. For release, create `admob.properties` in the project root (it is git-ignored):
   ```properties
   ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
   ADMOB_BANNER_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
   ADMOB_INTERSTITIAL_ID=ca-app-pub-xxxxxxxxxxxxxxxx/wwwwwwwwww
   ```
   Add `app-ads.txt` to husnitalip.github.io (same as the other apps).
3. **Signing**: create `keystore.properties` in the project root (git-ignored):
   ```properties
   storeFile=../keystores/rekodauto.jks
   storePassword=...
   keyAlias=rekodauto
   keyPassword=...
   ```
4. **Privacy policy**: copy `docs/privacy.html` to your GitHub Pages repo at `rekodauto/privacy.html`
   (the app links to `https://husnitalip.github.io/rekodauto/privacy.html`).
5. Build: `./gradlew bundleRelease` → upload `app/build/outputs/bundle/release/app-release.aab`.

Package name: `com.husnitalip.rekodauto` (debug builds install side-by-side as `.debug`). Target SDK 36, min SDK 26.

### Play Console declarations
- **Ads**: yes. **In-app purchases**: yes.
- **Data safety**: location (approximate and precise, optional, used only to fill in the workshop address, stored on device); photos (optional receipts, stored on device); purchase history (Google Play); device or other IDs (advertising ID, used by AdMob). No account and no server: service data stays on the phone, plus Android's own backup.
- **Permissions**: `POST_NOTIFICATIONS` for reminders; location only when the user taps "use current location".

---

## Project structure
```
app/src/main/java/com/husnitalip/rekodauto/
├── data/db        Room entities (Vehicle, ServiceRecord, ServiceItem, Reminder) + DAOs
├── data/repo      GarageRepository (business rules), SettingsRepository (DataStore)
├── domain         ServiceCategory (with default intervals), ReminderStatus (due logic)
├── billing        BillingManager (Play Billing 8: subs + lifetime, acknowledge, restore)
├── ads            AdsManager (UMP consent, interstitial), BannerAd composable
├── export         PDF report, CSV, JSON backup/restore
├── notify         ReminderWorker (daily WorkManager check + notifications)
├── location       Fused location + reverse geocoding, open in Maps
└── ui             Compose screens: home, history, record, reminders, insights, vehicles, settings, pro
```

## Ideas for v1.1
- Malay language (`values-ms`) — the UI strings are ready to extract
- Fuel log (litres, RM/L, km/L)
- Home-screen widget showing the next service
- Scan a receipt with on-device ML Kit text recognition to pre-fill items
- Google Drive auto-backup for Pro
