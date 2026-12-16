# IsabiCare AI

**Health, wellness, emergency response, and medical wallet companion app for Nigeria.**

IsabiCare AI is a native Android application built with **Kotlin** and **Jetpack Compose (Material Design 3)**. It brings together AI-powered health guidance, automatic background sleep and movement tracking, verified Nigerian healthcare facility discovery, rapid emergency SOS tools, and an NGN + Solana emergency medical wallet with offline-first local persistence and Firebase cloud sync.

---

## Downloads

| Package | Purpose | Download Link |
|---|---|---|
| **Android APK** | Direct installation on Android devices | [Download Latest APK](https://github.com/iamspezekiel/isabicare-ai-mobile/releases/latest/download/isabicare-ai.apk) |
| **Android App Bundle (AAB)** | Google Play Console release & `bundletool` | [Download Latest AAB](https://github.com/iamspezekiel/isabicare-ai-mobile/releases/latest/download/isabicare-ai.aab) |
| **All Releases** | Browse release notes and version history | [View Releases](https://github.com/iamspezekiel/isabicare-ai-mobile/releases) |

> **Release Asset Names:** Upload the built APK and AAB as `isabicare-ai.apk` and `isabicare-ai.aab` in [GitHub Releases](https://github.com/iamspezekiel/isabicare-ai-mobile/releases) (local builds are output to `app/build/outputs/apk/debug/app-debug.apk` and `app/build/outputs/bundle/debug/app-debug.aab`).

---

## Key Features

### 1. AI Health Assistant & Activity Coach
- **Conversational Health Companion (`AiAssistantScreen`)**: Powered by **Firebase AI Logic (Gemini)** with App Check protection for wellness Q&A, symptom guidance, and localized health context.
- **Voice Playback (`AiVoicePlayer`)**: On-device speech synthesis for hands-free listening to AI responses.
- **AI Weekly Activity Coach (`AiActivityCoachScreen`)**: Analyzes weekly movement and sleep trends to deliver actionable coaching insights.

### 2. Automatic Background Activity & Sleep Tracking
- **Immediate Background Recording (`ActivityTrackingService`, `AutoActivityDetector`)**:
  - Automatically detects possible **sleep** using configurable inactivity thresholds (`30s`–`60 mins`), screen state, accelerometer stillness, and ambient light signals—with GPS turned off during sleep.
  - Automatically detects **movement** (walking, running, cycling) using fused location displacement, speed, accelerometer motion, and step counters, recording distance, duration, speed, and optional GPS routes.
  - Automatically ends movement sessions after a configurable stationary period (`1`–`10 mins`).
- **Non-Blocking Confirmation & Activity Review (`ActivityReviewScreen`)**:
  - Preserves auto-detected sessions as **Unconfirmed** if the user does not respond immediately so no data is lost.
  - Dedicated review screen to confirm, reclassify (Walking / Running / Cycling / Sleep), or discard sessions.
- **Loud Continuous Alert & Sound Test (`SleepChimePlayer`, `ActivityNotificationBuilder`)**:
  - High-presence custom looping alert sound (`res/raw/isabicare_loud_notification.wav`) enhanced with Android `LoudnessEnhancer` and continuous full-strength vibration until explicitly stopped or dismissed.
  - Built-in interactive sound & vibration test button directly on the **Automatic Activity Tracking** screen.
- **Privacy & Battery Controls (`AutoActivityTrackingScreen`, `AutoTrackingSettingsCards`)**:
  - Independent toggles for automatic sleep detection, automatic movement detection, GPS route path recording, cloud activity sync, and adaptive battery saver.
  - One-tap actions to clear stored GPS route coordinates or pending unconfirmed sessions.

### 3. Healthcare Facility Directory & Interactive Map
- **Offline Bundled Directory (`FacilityRepository`, `ExploreScreen`)**:
  - Pre-bundled regional JSON datasets in `app/src/main/assets/` covering **Lagos**, **Cross River (Calabar)**, **Rivers**, and **Akwa Ibom** hospitals, clinics, pharmacies, diagnostics centers, and laboratories.
  - Interactive **Google Maps Compose** view, search, filtering, turn-by-turn navigation launch, direct phone dialing, and community facility submission (`facility_submissions`).

### 4. Emergency SOS & Medical Profile
- **Rapid Emergency Response (`SosScreen`)**: Quick access to emergency actions, primary hospital contact, emergency contact calling/SMS, and optional GPS location sharing.
- **Medical ID & Health Profile (`AuthAndProfileScreens`)**: Stores blood group, genotype (`AA`, `AS`, `SS`, `AC`, `SC`), allergies, medical conditions, current medications, primary doctor, HMO/insurance details, and organ donor preference.

### 5. Emergency Medical Wallet (NGN & Solana)
- **NGN Wallet (`WalletScreen`, `FlutterwaveClient`)**: Dedicated virtual account details, NGN deposits/withdrawals, P2P `@handle` transfers (`wallet_handles`, `p2p_transfers`), and full transaction history with receipts.
- **Solana Wallet (`SolanaMainnetRpcClient`, `SolanaMwaCoordinator`)**: SOL and USDC balances and transfers via **sol4k** and **Solana Mobile Wallet Adapter (MWA)**.
- **Security**: Salted SHA-256 4-digit PIN protection, biometric unlock (`androidx.biometric`), encrypted backup flows, and login activity tracking.

### 6. Multilingual Localization & Notifications
- **5 Built-In Languages (`ui/localization/AppStrings.kt`)**: English, Nigerian Pidgin, Yoruba, Igbo, and Hausa.
- **Push & Local Alerts (`IsabiNotificationHelper`, `IsabiFirebaseMessagingService`, `PushNotificationManager`)**: Categorized channels for Emergency/SOS, Wallet, Health Updates, App Updates, and Activity Confirmations.
- **Monetization & Updates**: Google Play Billing (`data/billing`) and Play In-App Updates (`data/update`).

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Language & UI** | Kotlin `2.4.21`, Jetpack Compose (`compose-bom 2024.09.00`), Material Design 3, Navigation Compose |
| **Architecture** | MVVM + Repository Pattern (`ViewModel`, `StateFlow`, Kotlin Coroutines & Flow) |
| **Local Storage** | Room (`2.7.0` with KSP), Jetpack DataStore Preferences (`1.1.7`), `androidx.security:security-crypto` |
| **Cloud & AI** | Firebase BoM (`35.1.0`), Firebase AI Logic (`firebase-ai`), Firebase Auth (Google Sign-In via Credential Manager), Cloud Firestore, Firebase Cloud Messaging, Firebase App Check |
| **Location & Maps** | Google Play Services Location (`21.3.0`), Maps Compose (`6.4.1`), Play Services Maps (`19.0.0`) |
| **Networking** | Retrofit (`2.12.0`), OkHttp (`4.10.0`), Moshi (`1.15.2` with KSP) |
| **Payments & Web3** | Flutterwave v3 API, Solana `sol4k` (`0.9.0`), Solana Mobile Wallet Adapter (`2.2.0-agp9-beta1`), Google Play Billing (`7.1.1`) |
| **Testing** | JUnit 4, Kotlinx Coroutines Test, Robolectric (`4.16.1`), Compose UI Test, Firebase Emulator Rules Tests (`firestore.test.js`) |

- **Application ID**: `com.isabi.care.app`
- **Minimum SDK**: Android 7.0 (API 24)
- **Target / Compile SDK**: API 36

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts                  # App Gradle config, Secrets plugin, dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       # Permissions, Activities, Services, Receivers, FCM metadata
│       │   ├── assets/                   # Bundled Nigerian healthcare facility JSON datasets
│       │   │   ├── AkwaIbomFacilities.json
│       │   │   ├── CrossRiverFacilities.json
│       │   │   ├── LagosFacilities.json
│       │   │   └── RiversFacilities.json
│       │   ├── res/
│       │   │   ├── raw/isabicare_loud_notification.wav
│       │   │   └── ...
│       │   └── java/com/example/
│       │       ├── MainActivity.kt       # Single-activity Compose entry point & navigation host
│       │       ├── data/
│       │       │   ├── billing/          # Google Play Billing manager
│       │       │   ├── local/            # Room database (IsabiCareDatabase) & DataStore (PreferencesManager)
│       │       │   ├── notifications/    # PushNotificationManager & FCM topic sync
│       │       │   ├── remote/           # Repositories (Activity, AI, Auth, Facility, User, Wallet), Flutterwave & Solana clients
│       │       │   └── update/           # Play In-App Update manager
│       │       ├── di/                   # Dependency wiring helpers
│       │       ├── domain/               # Domain models & enums
│       │       ├── service/              # Background tracking foreground service, detector engine, audio/vibration & notifications
│       │       ├── ui/
│       │       │   ├── components/       # Reusable Material 3 cards, dialogs, telemetry & route canvas
│       │       │   ├── localization/     # Multilingual string tables
│       │       │   ├── screens/          # Feature screens (Home, Explore, AI, Activities, AutoTracking, Review, Wallet, SOS, Profile)
│       │       │   ├── theme/            # Color, Typography, Shapes, and IsabiCareTheme
│       │       │   └── viewmodel/        # Main, Activities, AI, AuthProfile, and Wallet ViewModels
│       │       └── util/                 # Geo, distance, formatting, and helper utilities
│       └── test/java/com/example/        # Unit tests (ExampleUnitTest) & Robolectric tests
├── gradle/libs.versions.toml             # Centralized Gradle Version Catalog
├── firebase-blueprint.json               # Firestore schema specification
├── firestore.rules                       # Zero-trust Firestore security rules
├── firestore.test.js                     # Automated Firestore rules emulator test suite
├── .env.example                          # Secret/API key configuration template
└── metadata.json                         # Platform project metadata
```

---

## Firestore Data Model & Security

All Firestore collections are defined in `firebase-blueprint.json` and protected by owner-scoped zero-trust rules in `firestore.rules` (gated behind Google Sign-In via Jetpack Credential Manager):

- `/users/{userId}` — Private user health profile, emergency info, and preferences
- `/users/{userId}/login_activity/{activityId}` — Chronological device sign-in log
- `/activities/{userId}` — Cumulative fitness & sleep summary and live state
- `/activities/{userId}/daily/{dateKey}` — Rolling per-day metrics (`YYYY-MM-DD`)
- `/activities/{userId}/sessions/{sessionId}` — Recorded movement/sleep sessions, confirmation status, sensor signal summaries, and optional GPS routes
- `/wallets/{userId}` — NGN emergency wallet & linked Solana metadata
- `/wallet_transactions/{txId}` — Owner-scoped immutable transaction ledger
- `/wallet_handles/{handleKey}` — Exact-lookup `@handle` directory for P2P transfers
- `/p2p_transfers/{transferId}` — Claimable P2P NGN transfers
- `/facility_submissions/{submissionId}` — User-submitted healthcare facility suggestions

---

## Configuration & Secrets

Secrets are injected via the **Secrets Gradle Plugin** into `BuildConfig` and `AndroidManifest.xml` using `.env` (see `.env.example` for the full list). **Never commit real API keys or `.env` files to source control.**

| Variable | Purpose |
|---|---|
| `GOOGLE_MAPS_API_KEY` | Google Maps SDK for Android (facility map & route views) |
| `SOLANA_RPC_URL` | Solana Mainnet-Beta RPC endpoint (e.g. Helius) |
| `FLUTTERWAVE_PUBLIC_KEY` | Flutterwave v3 public key for NGN Emergency Wallet |
| `FLUTTERWAVE_SECRET_KEY` | Flutterwave v3 secret key |
| `FLUTTERWAVE_PROXY_URL` | Static-IP HTTPS proxy URL for Flutterwave IP whitelisting |
| `FLUTTERWAVE_PROXY_SECRET` | Shared secret header (`X-Proxy-Secret`) for proxy authorization |

### Setup Steps
1. **Configure Secrets**:
   - In **Google AI Studio**, enter the keys above in the **Secrets** panel.
   - For local Android Studio builds, copy `.env.example` to `.env` in the project root and populate your keys (do not commit `.env`).
2. **Firebase Configuration**:
   - Ensure `app/google-services.json` matches your Firebase project with Authentication (Google Sign-In), Cloud Firestore, Firebase Cloud Messaging, App Check, and Firebase AI Logic enabled.

---

## Permissions & Privacy

IsabiCare requests only least-privilege permissions required for active features:
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` & `FOREGROUND_SERVICE_LOCATION` — Movement route/distance tracking, nearby facilities, and optional SOS coordinates (does **not** request `ACCESS_BACKGROUND_LOCATION`).
- `ACTIVITY_RECOGNITION` — Step counting and physical movement classification.
- `POST_NOTIFICATIONS` — Ongoing tracking status, activity review prompts, emergency alerts, and wallet notices.
- `VIBRATE`, `WAKE_LOCK`, `USE_BIOMETRIC`, `INTERNET`, `ACCESS_NETWORK_STATE` — Alert feedback, biometric wallet lock, and cloud synchronization.

Users can disable automatic sleep detection, automatic movement detection, GPS route storage, or cloud activity sync at any time from **Automatic Activity Tracking**.

---

## Building & Testing

### Generating APK & AAB Builds

#### Debug APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

#### Debug Android App Bundle (AAB)
```bash
./gradlew :app:bundleDebug
```
Output: `app/build/outputs/bundle/debug/app-debug.aab`

#### Release APK & AAB (Signed)
Set your upload keystore environment variables (matching `app/build.gradle.kts` `signingConfigs.release`):
```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your_store_password"
export KEY_PASSWORD="your_key_password"
```
Then build the signed Release APK and/or AAB:
```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```
Outputs:
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- Release AAB: `app/build/outputs/bundle/release/app-release.aab`

---

## How to Install the App

### Option 1: Install APK Directly on an Android Phone
1. Download or transfer `app-debug.apk` (or `app-release.apk`) to your Android device.
2. Open your device's **Files** app and tap the `.apk` file.
3. If prompted, tap **Settings** and enable **Allow from this source** (*Install unknown apps*).
4. Tap **Install**, then tap **Open** once installation finishes.
5. On first launch, sign in with Google and grant **Location**, **Physical Activity**, and **Notification** permissions when prompted for automatic background tracking.

### Option 2: Install APK via USB (ADB)
1. Enable **Developer Options** and **USB Debugging** on your Android phone and connect it via USB.
2. Run:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

### Option 3: Install or Publish an AAB (Android App Bundle)
Android devices cannot install `.aab` files directly by tapping them—use one of the following methods:
- **Google Play Console (Recommended for Distribution)**: Upload `app-release.aab` to an internal testing, closed testing, or production track in **Google Play Console**, then install via Google Play.
- **Local Testing with `bundletool`**:
  ```bash
  bundletool build-apks --bundle=app/build/outputs/bundle/debug/app-debug.aab --output=isabicare.apks
  bundletool install-apks --apks=isabicare.apks
  ```

---

## Running Tests

### Unit Tests
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
```

### Firestore Security Rules Tests
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```
