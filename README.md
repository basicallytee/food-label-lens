# FoodLabelLens

An **offline-first Android app** (Kotlin + Jetpack Compose) for scanning food and nutrition labels in **Japanese (日本語)** and **English** — inspired by quick care-tag label readers, built for supermarket aisles.

## Key Features

- **100% Offline (No `INTERNET` permission)**: Uses bundled **Google ML Kit Japanese Text Recognition** (`com.google.mlkit:text-recognition-japanese`) so it works inside supermarkets with zero network access.
- **Two-Photo Scan Flow**:
  1. **Product Name / Front** — extracts product name and infers food category.
  2. **Nutrition Label (`栄養成分表示` / `原材料名`)** — parses full-width Japanese digits, serving size (auto-normalized to per-100g), calories, protein, fat, saturated/trans fat, fiber (`食物繊維`), salt (`食塩相当量` or `ナトリウム` auto-converted), and Japanese Food Labeling Act `/` additives.
- **Health Score, Breakdown & Category Ranking**:
  - Evaluates **salt content**, **dietary fiber**, **fat quality & oil sources**, **NOVA 1–4 processing level**, and **diet suitability**.
  - Compares scanned items against your saved **"Current Staple"** in the same category (e.g., comparing a new ham at the supermarket against the ham you currently buy) and ranks them `#1, #2, #3...`.
- **Offline Recipe Suggestions & Local JSON Recipe Log**:
  - Suggests common simple recipes for scanned ingredients (e.g., scanning spaghetti recommends *Aglio e Olio*, *Tomato Basil Pasta*, *Wafu Mushroom Pasta*).
  - Saves past recipes locally as JSON (`food_label_lens_data.json`) linked to your scanned products & local image paths, with **JSON Import / Export**.
  - **Recipe Ingredient Swap**: Automatically checks if a newly scanned product improves calories/macros in your saved recipes (e.g., swapping in whole-wheat spaghetti for your saved *Aglio e Olio*).
- **BMR & TDEE Goal Tracking**:
  - Configure your exact **BMR** (defaults to `1653.5 kcal`), activity multiplier, diet goal (Fat Loss / Mild Cut / Maintain / Lean Bulk), and meals/day.
  - Flags every saved recipe as **Under / On Target / Over** and shows whether a supermarket swap improves calories toward your TDEE goal.

## Build & Run

Requires Android Studio (or JDK 17+ and Android SDK 35):

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
