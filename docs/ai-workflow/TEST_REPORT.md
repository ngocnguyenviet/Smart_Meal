# Android verification

## M0 · e9e7d68 · 2026-12-23

OpenJDK 21.0.13.1, ANDROID_HOME=$HOME/Android/Sdk, emulator-5572 SmartMealQA API 34 x86_64 720×1520 320 dpi. Airplane mode enabled and Wi-Fi/mobile data disabled. No physical device or existing installation used.

| Check | Result |
|---|---|
| ./gradlew --max-workers=2 :app:tasks --all | PASS, relevant tasks present |
| ./gradlew --max-workers=2 assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug | Build PASS. Unit tests NO-SOURCE. Lint 0 errors, 2 warnings OldTargetApi and AndroidGradlePluginVersion. Gradle deprecation notice. |
| adb shell am instrument -w vn.smartmeal.app.test/vn.smartmeal.app.MarketChecks | PASS. Both success messages observed for market/recipe/accounts/profile and pantry. |
| ./gradlew --max-workers=2 connectedDebugAndroidTest | Build succeeded but **0 tests reported**. Runner output included both success markers and INSTRUMENTATION_CODE -1. SM06. Only run on disposable emulator, Gradle removes packages. |
| Offline startup and guest plan | PASS. First measured cold launch 862 ms, single observation. |
| Malformed guest budget | FAIL. Synthetic smartmeal.xml budget=-1 caused IllegalArgumentException "Budget and cooking limit must be non-negative" at MealPlanner.generate:168 → restore:213 → MainActivity.readPlan:270 → loadSession:168 → onCreate:140. |
| Settings rotation | FAIL. [Edited lunch](evidence/glassfish-rotate0.png) reverted to [home](evidence/glassfish-rotate1.png). |
| 70,000 đ, 5 minutes, 80 g rice | Correct [infeasible plan](evidence/glassfish-repro0.png), FAIL [20-minute pantry results](evidence/glassfish-repro1.png). |
| Unknown old-meal ID with 1.25 portions today | FAIL. [Hidden log and zero total](evidence/glassfish-repro2.png). |

Saved original debug APK in ignored .gradle/smartmeal-baseline.apk for same-signature upgrade checks, SHA-256 42d88d1aa598826775eb0474dd3ceff94d569ca01145d39ff1ee3f90bd17c23b. Test-only fixture remains in the stopped isolated AVD. No real patient or account data used.
