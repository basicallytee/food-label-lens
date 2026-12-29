# FoodLabelLens — Project Handover & Roadmap Notes

Quick context for continuing development locally in Android Studio / Antigravity Desktop.

## Architecture Overview

- **100% Offline Android App** (Kotlin + Jetpack Compose Material 3, `compileSdk = 35`, `minSdk = 26`).
- **No `INTERNET` permission** in `app/src/main/AndroidManifest.xml` — all OCR, scoring, recipe matching, and JSON storage run strictly on-device.
- **Bundled Japanese + English OCR**: `com.google.mlkit:text-recognition-japanese:16.0.1` (`ocr/JapaneseLabelOcr.kt`).

## Codebase Map

| File | Responsibility |
| --- | --- |
| `model/Models.kt` | Serializable models: `ScannedProduct`, `NutritionFacts` (with `per100g()` normalizer), `HealthFocus`, `NutritionAssessment`, `ScoreFactor`, `SavedRecipe`, `TdeeProfile`, `AppDataSnapshot`. |
| `ocr/JapaneseLabelOcr.kt` | Offline bundled ML Kit Japanese + Latin text recognition wrapper. |
| `parser/NutritionLabelParser.kt` | Pure-Kotlin parser for full-width Japanese digits, `栄養成分表示`, serving sizes, `食塩相当量` / `ナトリウム` → salt conversion, Japanese `/` additive delimiter, fat/oil source detection, and category inference. |
| `engine/NutritionScoringEngine.kt` | Deterministic 0–100 / A–F health scorer with `HealthFocus` weights (`LDL_MANAGEMENT`, `HIGH_FIBER`, `LOW_SODIUM`, `HIGH_PROTEIN`), NOVA 1–4 triggers, `ScoreFactor` breakdown, `DietCheckItem` list, and category comparator/ranker. |
| `engine/RecipeAndTdeeEngine.kt` | Built-in offline recipe suggestions, per-serving recipe macro evaluator (with ±15% meal target range and per-ingredient contributions), and recipe ingredient-swap TDEE comparison. |
| `data/LocalJsonRepository.kt` | Offline JSON persistence (`food_label_lens_data.json`), local image archiving (`files/images/`), JSON import/export (supports full `AppDataSnapshot` or standalone `List<SavedRecipe>`), and starter demo data. |
| `ui/MainViewModel.kt` | StateFlow UI state, two-image scan pipeline, sample Japanese scans, pantry/recipe CRUD, Health Plan updates, and JSON import/export. |
| `ui/ScanScreen.kt` | Two-photo capture (Camera / Gallery), offline analysis, score card with "Why this grade?" sheet, category comparison card, recipe swap TDEE impact, suggested recipes, and quick OCR edit. |
| `ui/PantryScreen.kt` | Category-grouped ranked product list (`#1, #2...`), Current Staple (`★`) toggle, and tap-to-open `ProductDetailSheet`. |
| `ui/RecipesScreen.kt` | Saved recipes with 3-zone `CalorieRangeBar`, tap-to-open `RecipeDetailSheet`, custom recipe dialog, and JSON Import/Export via Android Storage Access Framework (supports Google Drive picker). |
| `ui/GoalsScreen.kt` | **Plan** tab: BMR (default `1653.5`), Activity Level, Calorie Goal, Meals/day, live On-Target meal range, and toggleable `HealthFocus` chips. |
| `ui/DetailSheets.kt` | Reusable `CalorieRangeBar`, `RecipeDetailSheet`, and `ProductDetailSheet` modal bottom sheets. |
| `app/src/test/.../FoodLabelLensUnitTest.kt` | JUnit tests covering Japanese full-width OCR parsing, ham comparison ranking, spaghetti recipe swaps vs TDEE, and LDL/High-Fiber scoring breakdowns. |
| `.github/workflows/android-ci.yml` | Runs `gradle testDebugUnitTest assembleDebug` and publishes `FoodLabelLens-debug.apk` to the `latest` GitHub Release. |

## Local Commands (Android Studio / Terminal)

```bash
# Pull latest changes
git pull origin main

# Run unit tests locally
./gradlew testDebugUnitTest   # or `gradle testDebugUnitTest`

# Build & install directly on connected Android phone
./gradlew installDebug        # or click Run ▶ in Android Studio
```

## Suggested Next Improvements

1. **Real-world Japanese OCR tuning**: Collect tricky supermarket labels (curved bags, vertical text, multi-column nutrition tables) and add regression test cases to `FoodLabelLensUnitTest.kt` + tune `NutritionLabelParser.kt`.
2. **Edit existing Pantry items & Recipes**: Allow editing saved recipes (adding/removing/adjusting individual ingredients or linking scanned products directly from Pantry).
3. **Side-by-side Pantry Compare**: Pick any two saved products in the same category to compare side-by-side (not just against the starred staple).
4. **Expanded offline Japanese recipe catalog**: Add more quick Japanese home-cooking templates (natto/tofu bowls, soba/udon, yakisoba, curry, miso soup, bentos).
5. **Optional Barcode (JAN code) lookup / tagging**: Store JAN barcodes locally on scanned products so re-scanning a known item in the store recognizes it instantaneously without re-running OCR.
6. **CameraX live viewfinder**: Replace the system camera intent with an in-app CameraX viewfinder with an alignment guide box for `栄養成分表示`.
