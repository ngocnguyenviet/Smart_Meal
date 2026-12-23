# Issue backlog at e9e7d68

Source paths are relative to app/src/main/java/vn/smartmeal/app unless marked androidTest. Status and review outcomes live in [progress](PROGRESS.md).

| ID / priority | Area and files | Evidence and cause | Correction and acceptance |
|---|---|---|---|
| SM01 P0 confirmed | Startup · MainActivity, Accounts, UserProfile | Seed synthetic guest budget=-1 and launch. readPlan passes it to generate and crashes before auth. Wrong preference types can also throw. Extreme week_start can overflow plusDays. | Check types, dates and valid UI limits on read, safely ignore invalid fields. Preserve valid IDs, profiles, journal and account isolation. Reopen malformed and legacy samples without crash. |
| SM02 P1 confirmed | Journal · MainActivity, MealJournal | Load one obsolete mealId, valid date and 1.25 servings. showJournal skips it and claims 0 kcal and no meals. | Show unavailable entry and portion, keep deletion possible, label partial totals and suppress unknown-only energy/macros. Test mixed, all unknown and valid reloads. |
| SM03 P1 confirmed | Recommendations · Pantry, PantryScreen, MainActivity | 80 g rice and five-minute limit still recommend 20-minute recipes. Ranking never receives limits. | Apply actual recipe time, including bought dishes, and a per-person daily ceiling for each standalone price estimate before ranking. Explain scope and empty state. Keep 7-day pair budgets strict. |
| SM04 P1 confirmed | Cart · Market, MainActivity | Add multiple ingredients with one at 99 packs. Clamping or skipping hides an incomplete basket. Negative lines offset valid amounts. | Prevalidate batch, reject unsupported unit, negative amount and overflow of capacity with no mutations and clear feedback. Test exact capacity, duplicates, failure and reload. |
| SM05 P1 confirmed | Settings · MainActivity | Toggle lunch in Tuỳ chỉnh and rotate twice. Re-render initializes form from saved plan. | Keep raw budget, time and both masks for recreation only, discard on cancel/account change. Apply once after validation. |
| SM06 P2 confirmed | Test reporting · androidTest/MarketChecks | connectedDebugAndroidTest reports 0 tests while am instrument prints pass. Runner only finishes with aggregate output. | Emit instrumentation status events with actual assertions and failure details. Verify nonempty Gradle results. |
| SM07 P2 confirmed | Shopping · KitchenScreen | Deselect rice in weekly list, open pantry recipe, return. openRecipe clears shared exclusions. | Separate recipe/list selections by name and unit, retain across recreation, reset on range change. |
| SM08 P2 suspected | External actions · MainActivity, KitchenScreen | Deny camera/chooser launch or return malformed picker data. Some launch paths only catch missing handlers. API 26–27 decode ignores orientation. | Guard denied intents, malformed images and cancellation. Preserve draft and manual logging. Exercise available handlers, document untested cases. |
| SM09 P2 suspected | Lifecycle · Accounts, AccountScreen, MainActivity | Rotate during slow authentication. Old host callback can be dropped after credential activation. | Check session consistency during recreation, guest entry and sign-out. Prevent stale account UI or cross-account writes. |
| SM10 P2 confirmed | Access · Ui, PlanScreen, PantryScreen, MainActivity | 42–46 dp controls and tight rows. Inspect 320/360 dp and large text. | Target at least 48 dp for changed controls, maintain readable labels, clear estimates and navigation. |
| SM11 P2 suspected | Photos · MainActivity | Select large local image and change servings repeatedly. Decoding and encoding run synchronously. | Bound resource use and avoid repeated full decoding. Measure before larger refactoring. |
| SM12 P3 distribution gate | Images · docs/nguon-anh-*.md | Count 18 ingredients with no confirmed redistribution terms. | Verify rights or replace before public distribution. Local demo only. |
| SM13 P3 optional | Inventory · PantryScreen, MarketScreen | Catalog provides one base unit per ingredient, no manual unit switching or automatic purchase sync. | Preserve explicit units and manual stock workflow. New conversion rules and automated deductions require a separate product decision. |

## Disposition at 65341b9

- SM01–SM05 closed for the tested scope. See [evidence and test boundaries](TEST_REPORT.md).
- SM06, SM07 and SM09 verified. SM08 hardened and tested for malformed results, cancellation and device camera blocking. Provider-specific denial and missing handlers still require platform coverage.
- SM10 improved, with a residual 38 dp day-cell width at 320 dp. SM11 bounds decoding and caches previews. Initial photo processing can still block rendering. Check frame time with large local images before further changes.
- SM12 remains open for public distribution. SM13 is a separate product decision. No automatic inventory changes were introduced.
