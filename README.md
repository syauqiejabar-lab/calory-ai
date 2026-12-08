# Calory AI

An Android calorie tracker where you snap a photo of your food and Claude (Anthropic's AI) identifies
each item and estimates calories, protein, carbs and fat. You review and edit the estimate, then log it.

## Features

- **Snap food**: take a photo with the camera or pick one from the gallery.
- **AI analysis**: Claude vision lists every food item with portion, calories and macros, plus a confidence level and a note on what affects accuracy.
- **Edit before saving**: change names, portions and numbers, add or remove items, add a hint ("fried in butter") and re-analyze.
- **Daily tracker**: calorie ring with kcal left, macro progress bars, today's meals.
- **History**: 7-day chart against your goal, every past day with totals, tap a day to see and edit its meals.
- **Manual entry** works without an API key.
- **Settings**: your own Claude API key (stored only on the phone), model choice (Opus 5.5 default, Sonnet 5.5, Haiku 5.5), daily calorie and macro goals.

## Get a Claude API key

1. Sign in at https://console.anthropic.com and add billing credit.
2. Go to **Settings → API keys → Create key** and copy it (starts with `sk-ant-`).
3. In the app, open **Settings**, paste the key, choose a model and tap **Save**.

Each photo costs roughly a cent or two on Opus 5.5, and less on Sonnet or Haiku.

## Build the APK

### Option A: GitHub (no installs needed)
1. Create a new GitHub repository and push this folder to it.
2. The included workflow (`.github/workflows/build-apk.yml`) builds on every push.
3. Open the repo's **Releases** page and download `CaloryAI-debug.apk` from the "latest" release (it is also kept as a zip under the **Actions** tab).

### Option B: Android Studio
1. Install Android Studio from https://developer.android.com/studio.
2. **File → Open** and pick this folder. Let Gradle sync (it downloads the Android SDK and libraries).
3. Plug in your phone with USB debugging on (or start an emulator) and press **Run ▶**.
   To get an APK file instead: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
   The file lands in `app/build/outputs/apk/debug/app-debug.apk`.

### Command line
With JDK 17 and the Android SDK installed (`ANDROID_HOME` set or a `local.properties` with `sdk.dir=...`):

```
./gradlew assembleDebug
```

## Install on your phone

Copy `app-debug.apk` to the phone and open it. Android will ask you to allow installs from that source the first time.
Requires Android 8.0 (API 26) or newer.

## Project layout

```
app/src/main/java/com/calory/app/
  MainActivity.kt          entry point
  ai/FoodAnalyzer.kt       Claude API call (official Anthropic Java SDK, structured JSON output)
  ai/ImageUtils.kt         photo loading, rotation fix, downscaling, camera file Uri
  data/Models.kt           MealEntry, FoodItem, totals
  data/MealRepository.kt   JSON file storage of the food log
  data/SettingsStore.kt    API key, model and goals
  ui/                      Compose screens: Today, Review, History, Day, Settings
```

## Notes

- The API key never leaves the device except in requests to `api.anthropic.com`. App backups are turned off so the key isn't copied to cloud backups.
- AI numbers are estimates. Hidden oils, sauces and portion size are the biggest sources of error, so check them.
- Requests use the Claude Messages API with JSON-schema structured output and server-side refusal fallbacks (Opus and Sonnet).
