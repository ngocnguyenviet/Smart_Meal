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

## M1 initial review · 2cf4d63 + worker diff

- Coordinator build and lint PASS, 0 errors and two baseline warnings, testDebugUnitTest NO-SOURCE.
- First instrumentation launch before Android user unlock was blocked by direct boot. Retried once fully booted. ADB 17/17 PASS, connectedDebugAndroidTest 17/17 PASS, 0 skipped, XML verified. AGP warned per-test logcat unavailable.
- adb install -r over original debug with obsolete journal ID and pantry fixture. [Guest journal after rotation](evidence/journal-upgrade.png) shows the missing recipe, date and 1.25 portions without zero kcal. Negative budget fixture now resumes MainActivity.
- FAIL reporting accuracy for am instrument -w -e class vn.smartmeal.app.MarketChecks#profiles. It ran one test but printed pantry and accounts pass messages too.

## M1-R1 · coordinator recheck

Airplane mode SmartMealQA, boot complete and user unlocked. Build PASS, lint 0 errors, 2 baseline warnings, local unit tests NO-SOURCE. Filtered profiles reported OK (1 test) with no unrelated success messages. Full ADB OK (17 tests) in 29.149 s. Gradle connected suite XML 17 tests, 0 failures/errors/skips. Per-test logcat unavailable to AGP. Includes dates in 1899, extreme LocalDate, mixed entries, malformed storage, auth detach/reattach and logout cancellation.

## M2 · coordinator verification at e079fb4 + worker diff

Build and test APK PASS, lint 0 errors with 2 baseline warnings, testDebugUnitTest NO-SOURCE. ADB 21/21 PASS in 27.287 s. Gradle connected XML 21 tests, 0 failures/errors/skips. AGP still lacks per-case logcat.

- Airplane mode, 80 g rice and 70,000 đ. [5-minute limit](evidence/pantry-limits.png) blocks suggestions. Changed time to 15 via UI, regenerated two 15-minute meals for 40,000 đ. [Suggestions](evidence/pantry-15.png) match time.
- [Day list](evidence/cart-limit.png) shows 40 g missing from 120 g. Seeded 99 rice packs produced a rejection, count unchanged. Weekly list has 14 meals, 23 items. Deselected rice, opened pantry and a recipe, rotated both ways and returned twice. [Weekly list](evidence/week-return.png) retained 22 selected with rice unchecked. Added 34 packs successfully, rice still at 99. Exact-capacity and unit rejection covered by automated tests.

## M3 initial verification

- Build PASS. Unit tests NO-SOURCE. Lint 0 errors and three warnings including the new platform ExifInterface warning. No AndroidX dependency added. ADB 23/23 in 28.407 s, connected Gradle XML 23 passed, 0 skipped/errors/failures. Per-case logcat unavailable to AGP.
- Offline API 34. Edited 90,000 to 70,000 and changed two meal modes. [After two rotations](evidence/settings-rotated.png) all edits remained. Back and reopening restored 90,000. Inspected [plan](evidence/plan-320.png) and [settings](evidence/settings-320.png) at 320 dp and 1.3 font scale. Reviewed photo draft at 360 and 600 dp.
- Cancelled camera at 1.25 servings, retained quantity. Captured synthetic emulator image, changed screen size twice and cancelled photo picker. Preview remained intact. Selected one serving of tofu and saved [photo entry with 445 kcal estimate](evidence/camera-log.png). Simulated camera pixels represent emulator input only. No physical device, no native camera permission request. API 26–27 EXIF and API 35+ keyboard paths not exercised on those versions. Emulator logged ColorBuffer warnings during display changes without visible corruption in reviewed shots.

## M3-R1 · coordinator verification

API 34 offline. Build PASS. Lint 0 errors, same three warnings. testDebugUnitTest NO-SOURCE. ADB 23/23 in 36.017 s including a lazy parcel failure reproduced in the test. Gradle connected 23/23 with no skipped or failed tests, per-case logcat warning unchanged. [Five-minute limit](evidence/pantry-final.png) and CTA visible at 360 dp. Searched gao, matched Gạo, Gạo nếp and Gạo tấm. Updated Gạo from 80 g to 125 g, force-stopped and relaunched. Correct single entry after restart. Removed via UI, empty state shown.

## M4 · 65341b936653355e8fd7b8731c3f31fcc2d473d1 · 2026-12-23

The independent reviewer built the same source, ran all 23 tests via ADB and inspected the earlier connected results. The following is the coordinator's separate final pass. Only SmartMealQA was connected.

| Check | Observed result |
|---|---|
| Combined offline build, lint and connected with two workers and --rerun-tasks | INTERRUPTED, exit 143. Partial XML with nine tests is inconclusive. Repeated serially. |
| `./gradlew --offline --max-workers=1 assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` | Build PASS. JVM tests NO-SOURCE. Lint 0 errors, 3 warnings, Gradle deprecations remain. |
| `./gradlew --offline --max-workers=1 connectedDebugAndroidTest` | PASS. XML at app/build/outputs/androidTest-results/connected/debug shows 23 tests, 0 failures, errors or skips in 31.509 s. AGP could not collect per-case logcat. |
| ADB full suite after the upgrade and account checks | PASS. OK (23 tests) in 32.088 s. Six market/recipe/planning/runner, three account, five pantry, seven stability and two interaction cases. These are the same tests as connected. |
| Final artifact checks | PASS. aapt metadata, apksigner verify (one v2 signer), zipalign -c 4 and unzip -t. Local build, delivery copy and installed base APK have the same SHA-256. See [release record](RELEASE_REPORT.md). |

### Same-signature upgrade and offline UI

1. After connected testing removed its temporary packages, installed the saved e9e7d68 debug APK on the empty API 34 emulator. Created local synthetic account A, completed the 14 setup screens, applied the plan and [logged 1.25 servings](evidence/baseline-account-log.png). Added 80 g of rice, observed 40 g still needed, then added nine packs to the simulated cart.
2. Stopped the app, hashed each private preferences XML without dumping its contents and used `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Cold launch succeeded. All three XML digests and filenames matched after launch. The selected account, profile, 59,000 đ day plan, 269,000 đ sample basket and [journal](evidence/upgraded-account-log.png) were present. Both APKs used version code 4 and the same debug key. This does not test a public demo signature upgrade.
3. Cancelled a height change and confirmed 165 cm remained. Applied 166 cm and confirmed persistence after logout and login with immediate landscape/portrait rotations. [Rice](evidence/pantry-after-login.png) and cart present. Swapped lunch on 26 December. Dinner stayed fixed and cost changed from 54,000 to 46,000 đ.
4. Created synthetic account B and skipped profile setup. [Empty pantry](evidence/second-pantry.png), no journal entries, no filled profile and no cart badge. Signed back into A and checked the [saved swap](evidence/return-to-plan.png), nine packs and 1.25-serving log.
5. Toggled lunch, pressed Home, stopped only the background synthetic app process and returned via Recents. A new PID displayed [the same draft](evidence/settings-process-restore.png) with identical screenshot bytes. A separate explicit launcher intent started a new Activity over an ADB-created task, so that cold launch was not counted as a restore.
6. Enabled the AVD camera privacy switch, declined Android's unblock prompt and returned to logging. Restored camera access, opened the emulator camera and cancelled. The 1.25-serving draft remained. SmartMeal itself requests no CAMERA permission. Opening WinMart in airplane mode showed ERR_INTERNET_DISCONNECTED in the browser. Back returned to the demo shop with nine packs. No order or network service was used.

### Limits

No separate JVM suite, physical device, Android 8.x or Android 15+ runtime. Did not reproduce a missing handler or a provider denying read access end to end. The privacy switch check covers device-level blocking. No production signing, clinical validation, live price verification, automatic unit conversion or real purchase. Lint warnings are OldTargetApi, AndroidGradlePluginVersion and ExifInterface. Review the framework EXIF warning on older devices before distribution. The isolated emulator was shut down after testing.
