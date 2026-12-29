# SmartMeal for Android

SmartMeal helps students and busy professionals plan Vietnamese meals around their budget and cooking time. Demo 0.4.0 adds a personal pantry, recipe suggestions based on ingredients on hand, and automatic calculation of the quantities still needed when shopping.

<img src="docs/demo/chao-mung.png" alt="Sign in or continue as a guest" width="214"> <img src="docs/demo/muc-tieu.png" alt="Choose a goal" width="214"> <img src="docs/demo/tong-ket.png" alt="Seven-day nutrition chart" width="214">

<img src="docs/demo/thuc-don.png" alt="Daily meal plan" width="214"> <img src="docs/demo/cong-thuc.png" alt="Recipe" width="214"> <img src="docs/demo/nguyen-lieu.png" alt="Product images in the shopping tab" width="214">

## Fixes under testing

The current source uses version 0.4.0 (version code 4) and the package name `vn.smartmeal.app`. See the [changelog](CHANGELOG.md), [test results](docs/ai-workflow/TEST_REPORT.md), and [release verification report](docs/ai-workflow/RELEASE_REPORT.md) for the local debug build. The download below points to the demo released before these fixes.

- Meal preferences retain unsaved input when the screen rotates. Tap **Update meal plan** to save, or go back to discard the changes.
- Pantry suggestions use the recipe's home cooking time, even for dishes normally eaten out. A dish's estimated price per serving is compared with the daily budget. For a meal plan, the combined cost of both meals is compared with that budget. Increasing the number of servings only scales the ingredient quantities.
- If an item exceeds 99 packages or uses the wrong unit, the entire add-to-cart operation is rejected. Change the package count or deselect the item, then retry. The weekly shopping list keeps its own selection when you open a recipe from the pantry.
- The journal still shows meals whose dishes have been removed from the catalog. Nutrition totals include meals with available data and indicate when information is missing.

## Run the demo

[Download SmartMeal-demo.apk](https://github.com/ngocnguyenviet/Smart_Meal/releases/download/v0.4.0-demo/SmartMeal-demo.apk) · [Version 0.4.0 release notes](https://github.com/ngocnguyenviet/Smart_Meal/releases/tag/v0.4.0-demo)

The demo supports Android 8.0 and later. The main features and mock storefronts work offline. Opening WinMart or searching for supermarkets on Google Maps requires an internet connection and a suitable app on the device.

**Install 0.4.0 on a fresh device.** The release APK uses a new demo signing key. Use a different device or emulator to keep the data in your 0.3.0 installation. Uninstalling the existing app deletes its on-device profile and journal.

**Build from source.** Install JDK 17 or later, Android SDK 36, and Build Tools 36.0.0. Use an Android device with a camera to try taking a photo. The first sync or build may require an internet connection to download Gradle and the Android tools.

**Android Studio**

1. Open the SmartMeal directory containing the Gradle configuration and wait for Gradle Sync to finish.
2. Select the `app` run configuration and an Android device. Enable USB debugging if you are connecting a physical phone by cable.
3. Select **Run** to install and open the app.

**Terminal**

From the project root, set `ANDROID_HOME` to your Android SDK directory and add `$ANDROID_HOME/platform-tools` to `PATH`. Use a dedicated test emulator. Install over an existing app only if both builds use the same debug signing key. If the signatures differ, leave the app installed and use another emulator.

```bash
./gradlew assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n vn.smartmeal.app/.MainActivity
```

If more than one device is connected, add `-s SERIAL` immediately after `adb` in the install and launch commands. On an emulator, wait for `adb shell getprop sys.boot_completed` to return `1` before installing. You can configure a simulated camera or webcam in the emulator settings.

## Accounts and profiles

[Sign in](docs/demo/dang-nhap.png) · [Date of birth](docs/demo/ngay-sinh.png) · [Weight](docs/demo/can-nang.png) · [Activity](docs/demo/van-dong.png) · [Profile](docs/demo/ho-so.png) · [Measurements and training schedule](docs/demo/ho-so-chi-tiet.png) · [Quick edit](docs/demo/chinh-sua.png)

**Local accounts.** Choose **Create account**, set a display name, and enter an email address and a password of 8 to 128 characters. Use fictional data for the demo. Passwords are hashed with PBKDF2-HMAC-SHA256 and a unique salt. The app remembers the session until you sign out at the bottom of the **Profile** tab. Accounts work locally, without email, cloud sync, or password recovery. Profiles and journals are stored in the app's private data directory. Uninstalling the app or clearing its data deletes its local accounts.

**Data from an earlier version.** Choose **Continue as guest** to view meal plans, carts, and journal entries already stored on the same device. The guest profile is separate from newly created accounts. If you chose **Later**, go to **Profile → Set up profile**.

### Three setup steps

1. Choose or skip sex, then select your date of birth, height, and weight. Enter waist circumference and body fat percentage if you know them. Choose an exercise frequency and activity level.
2. Choose whether to lose, maintain, or gain weight and confirm your target weight. The app uses this target to track your progress.
3. Choose a dietary pattern, exercise type, training experience, protein priority, and training days. Preview two meals per day, then choose **Apply meal plan**. For a quick edit, go to **Profile → Edit profile**, select a setting, tap **View results**, and apply. Applying the changes regenerates suggestions for the current week and keeps the cost limit, cooking time limit, and dining-out schedule.

### Understand the figures

The daily maintenance energy estimate uses [Health Canada's DRI equations for adults aged 19 and over](https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/dietary-reference-intakes/tables/equations-estimate-energy-requirement.html), based on age, sex, height, weight, and self-reported activity level. You can turn it off under **Additional measurements**. Skip the estimate if you are pregnant, breastfeeding, or following a medically prescribed diet. The app skips this calculation for anyone under 19 or who did not select a sex.

The chart totals protein, fat, carbohydrates, and energy for the two dishes on the lunch and dinner plan. The journal totals the portions actually recorded. Meal selection respects cost and time limits, considers variety, and then prioritizes preferences, training schedules, and goals. The demo ranks a pair of meals against a rough target of half the daily maintenance energy estimate. The app does not set a calorie deficit automatically. Waist circumference, body fat percentage, weight history, and training experience are kept for reference.

## Demo walkthrough

The demo interface is in Vietnamese. The steps below use English names for controls and give the Vietnamese labels for key navigation.

### What's in the pantry?

1. In **Meal plan** or **Shopping**, open **What's in the pantry?** (`Có gì trong tủ lạnh?`) Choose **Add ingredient**, search for `gao` or `gạo`, and enter 80 g. You can add eggs by count, add cooking oil in ml, or choose **Edit** to update a quantity.
2. Choose the number of servings to see up to three dishes from the recipe catalog. The app prioritizes dishes you can already make, then ranks the others by the quantities and types of ingredients on hand. Tap a dish for the full recipe and the quantities you still need for the selected servings.
3. Open **Shopping → Shopping list** (`Đi chợ → Danh sách đi chợ`) and choose a day or **Whole week**. The app totals the ingredients for home-cooked dishes and deducts the pantry stock once. If you need 120 g of rice and have 80 g, the list shows 40 g. The mock store still sells ingredients in packaging units when you add them to the cart.

Pantry inventory is stored separately for guests and each local account. Viewing suggestions, copying the shopping list, and adding to the cart leave inventory quantities unchanged. Use **Edit** to update them after cooking.

### Meal plan, journal, and cart

1. Open **Preferences** (`Tuỳ chỉnh`). Enter VND 70,000 per day for two meals for one person, with at most 20 minutes of cooking time per meal.
2. Set one lunch to **Eat out** and keep dinner set to **Cook at home**. Tap **Update meal plan**, pick a day, and try **Swap dish**.
3. Tap the photo or **Instructions**. Increase the recipe to two servings, check how quantities change, and tap **View instructions**. Tap each step as you complete it. Dishes marked for eating out include a recipe you can use at home. The calories and cost on each meal card are per serving.
4. Check the quantities still needed after subtracting your pantry stock and tap **Add to demo cart**. To shop for several meals, use **Shopping → Shopping list → Whole week**. The list counts home-cooked meals for one person and skips restaurant meals and days without a plan. Each addition increases the number of packages in the cart.
5. Compare the total cart cost across three stores, choose a store, and adjust the number of packages. A meal's cost covers the ingredients it uses. Cart totals include full packages and delivery.
6. Choose **Continue to checkout**, enter a fictional address such as “Dormitory A”, and choose **Place demo order** (`Đặt đơn demo`). Tap **Simulate next step** twice to move from accepted to out for delivery, then delivered. Review the result under **Shopping → Orders**.
7. In **Shopping**, select the store that just delivered the order and tap **List a product**. Review the merchandise total, commission, and store payout. Try listing “Cherry tomatoes”, 250 g, at VND 20,000. The product is available only in that storefront on this device.
8. In **Log meal** (`Ghi bữa`), take a photo, choose a dish and portion, and save. Open **Journal** (`Nhật ký`) to see recorded calories. Go to **Profile → View SmartMeal Plus**, tap **Enable Plus preview**, and return to **Journal** to see protein, carbohydrates, and fat.

## Shopping and integrations

[Cooking steps](docs/demo/cach-lam.png) · [Storefronts](docs/demo/di-cho.png) · [Delivered order](docs/demo/giao-hang.png) · [Sample revenue](docs/demo/doanh-thu.png)

**Shopping with real stores.** Tap **Copy** or **Share list** to send the selected ingredient names and quantities to a store yourself. SmartMeal opens the Android share sheet so you can choose a recipient. Under **Shopping**, you can open [WinMart](https://winmart.vn/) or look for nearby supermarkets in Google Maps. You choose the products and complete any transaction outside SmartMeal.

**Simulated data.** Storefront names, areas in Hanoi, prices, delivery fees, times, and order statuses are for demonstration. SmartMeal does not sync inventory, accept payments, send orders to partners, or dispatch drivers. Carts, user-listed products, and order history are stored locally. Use fictional personal information for demos. The app does not request location permission.

For a live ordering pilot, the team could work with a store near campus and agree on packaging sizes, prices, delivery radius, and order confirmation. After establishing an agreement and an integration channel, the app would need seller accounts, an inventory and order server, price confirmation before submission, delivery tracking, cancellations, and reconciliation.

The camera captures a real photo on the device. You select the dish and serving size, and the app uses local sample data to calculate calories. The demo uses local data and simulates Plus. Automatic dish recognition through an API is an option for future testing. If the team tries it, they should measure accuracy on Vietnamese dishes, cost per successfully saved meal, and the ability to log meals manually during network outages.

## Validation milestones

| Milestone | What to validate |
| --- | --- |
| Offline demo | Run the full walkthrough with network access disabled. Take a photo on a phone, confirm the serving size, and verify that the meal remains in the journal after reopening the app. |
| Seven-day pilot | Recruit students who rent off campus and working adults. Track how many days they use the meal plan, the share of photos that become saved meals, and why they change dishes or portion sizes. Compare the results across the two groups. |
| Revenue pilot | Show trial users a Plus offer at VND 19,000 or VND 29,000 per month and measure how many register their interest. Make clear that sign-up is for updates. If testing an API, measure the cost of retries and use the results to choose a monthly capture allowance. |

## Revenue hypotheses

- **Free.** A seven-day meal plan, manual meal logging, and local photo storage. If automatic recognition is added, let users try it a few times.
- **SmartMeal Plus.** View macronutrients, weekly trends, and meal plans that adapt to a schedule. If testing confirms demand for automatic recognition, add an allowance to the plan. Test VND 19,000 and VND 29,000 per month based on the team's Business Model Canvas, then measure the cost per successfully logged meal before setting prices and limits.
- **One-time recognition credit packs.** Test this option with occasional meal loggers who show little interest in a subscription.
- **Commission on delivered orders.** Test a 5% store-paid commission on merchandise with free product listings. For example, the customer pays VND 141,000 for VND 129,000 of goods and VND 12,000 of delivery. SmartMeal receives VND 6,450 and the store receives VND 122,550 before other costs. This is a demo hypothesis. In a pilot with partners, measure conversion from shopping lists to delivered orders, repeat purchases, cancellations, and support cost per order.

The suggested Plus prices come from the customer analysis and Business Model Canvas for the SmartMeal project in CH2021. The sample commission has yet to be agreed with retailers.

## Emulator testing

Run these commands on a booted test emulator. The test suite uses isolated storage and covers sign-up, incorrect passwords, account isolation, profiles, ingredient images, personalized meal plans, recipes, package conversion, switching stores, carts, product listings, commission, and orders.

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w vn.smartmeal.app.test/vn.smartmeal.app.MarketChecks
```

For the full suite, look for `OK (23 tests)` and `SmartMeal pantry checks passed.`. Add `-e class vn.smartmeal.app.InteractionChecks` after `-w` to test only forms and photos.

If the test emulator is the only device listed by `adb devices`, you can run `./gradlew --max-workers=2 connectedDebugAndroidTest`. Gradle may uninstall the app after testing. Run this command only on an emulator whose data can be discarded. Find the XML results in `app/build/outputs/androidTest-results/connected/debug/`. The `testDebugUnitTest` task currently has no JVM tests.

## Images and credits

[Browse and search all 65 images by name](docs/nguyen-lieu.html) in your browser. The images are in [drawable-nodpi](app/src/main/res/drawable-nodpi). See the sources and licenses for [images 01–32](docs/nguon-anh-1.md) and [images 33–65](docs/nguon-anh-2.md). Redistribution rights for 18 images still need to be verified. Verify or replace them before a public release. A newly listed product reuses a matching ingredient image only if its name exactly matches a default ingredient. Other products use initials to avoid showing the wrong ingredient.

ImageGen generated 33 dish and shopping-cart illustrations. See the [image generation notes](docs/anh-mon-an.md). The [vietnamese_lunch.webp](app/src/main/res/drawable-nodpi/vietnamese_lunch.webp) image is kept as a fallback.

> Use case: photorealistic-natural. Create a landscape photographic banner for the Vietnamese SmartMeal Android app. An overhead home-cooked Vietnamese lunch on a warm ivory matte tabletop, large ceramic plate of white rice with charred lemongrass chicken, fresh cucumber slices, pickled carrots, green herbs, and a little ceramic dipping bowl to the right. Place the food and most visual detail in the right two thirds of the image; leave clean ivory tabletop in left third. Realistic authentic ingredients, soft afternoon sunlight, clean editorial food photography, rich green and orange accents, youthful Vietnamese home kitchen. No text, no branding, no typography. Wide 3:2 horizontal composition, retain enough room for a shorter horizontal crop.
