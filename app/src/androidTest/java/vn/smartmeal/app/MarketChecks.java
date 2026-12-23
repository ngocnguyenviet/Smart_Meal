package vn.smartmeal.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Build the app and test APK with ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest.
 * Run via Gradle (connectedDebugAndroidTest) or directly with:
 * adb shell am instrument -w vn.smartmeal.app.test/vn.smartmeal.app.MarketChecks
 * Emits standard instrumentation status events per test case and prints the legacy pass markers.
 */
public final class MarketChecks extends Instrumentation {
    static final String RUNNER_ID = "MarketChecks";
    static final int STATUS_START = 1;
    static final int STATUS_OK = 0;
    static final int STATUS_ERROR = -1;
    static final int STATUS_FAILURE = -2;

    private Bundle arguments;

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        this.arguments = arguments == null ? new Bundle() : new Bundle(arguments);
        start();
    }

    @Override
    public void onStart() {
        Context context = getTargetContext();
        List<TestCase> allCases = buildSuite(context);
        String classFilter = arguments == null ? null : arguments.getString("class");
        boolean filtered = classFilter != null && !classFilter.trim().isEmpty();
        List<TestCase> selected = filterCases(allCases, classFilter);
        Bundle result = new Bundle();
        if (selected.isEmpty()) {
            result.putString("shortMsg", "No tests matched filter");
            result.putString("stream", "\nNo tests matched filter.\n");
            finish(Activity.RESULT_CANCELED, result);
            return;
        }

        RunSummary summary = runCases(selected, this::sendStatus);
        boolean fullSuite = !filtered && selected.size() == allCases.size();
        result.putString("stream", formatResultStream(summary, fullSuite));
        finish(summary.failed == 0 ? Activity.RESULT_OK : Activity.RESULT_CANCELED, result);
    }

    static String formatResultStream(RunSummary summary, boolean fullSuite) {
        String elapsed = String.format(Locale.US, "%.3f", summary.elapsedMillis / 1000.0);
        if (summary.failed == 0) {
            StringBuilder out = new StringBuilder();
            out.append("\nTime: ").append(elapsed)
                    .append("\n\nOK (").append(summary.total)
                    .append(summary.total == 1 ? " test" : " tests").append(")\n");
            if (fullSuite) {
                out.append("SmartMeal market, recipe, account and profile checks passed.\n")
                        .append("SmartMeal pantry checks passed.\n");
            }
            return out.toString();
        }
        return "\nTime: " + elapsed + "\n\nFAILURES!!!\n"
                + "Tests run: " + summary.total + ",  Failures: " + summary.failed + "\n"
                + summary.failureDetails;
    }

    private static List<TestCase> buildSuite(Context context) {
        String marketClass = MarketChecks.class.getName();
        String accountClass = AccountChecks.class.getName();
        String pantryClass = PantryChecks.class.getName();
        String stabilityClass = StabilityChecks.class.getName();
        String interactionClass = InteractionChecks.class.getName();

        List<TestCase> cases = new ArrayList<>();
        cases.add(new TestCase(marketClass, "recipeCoverage",
                () -> withTempPrefs(context, prefs -> checkRecipeCoverage(new Market(prefs)))));
        cases.add(new TestCase(marketClass, "cartAndOrders",
                () -> withTempPrefs(context, MarketChecks::checkCartAndOrders)));
        cases.add(new TestCase(marketClass, "cartBatchValidationCapacityAndAtomicity",
                () -> withTempPrefs(context, MarketChecks::checkCartBatchValidationAndAtomicity)));
        cases.add(new TestCase(marketClass, "mealPlannerBudgetTimeSlotAndSwap",
                MarketChecks::checkMealPlannerConstraints));
        cases.add(new TestCase(marketClass, "profiles",
                () -> withTempPrefs(context, MarketChecks::checkProfiles)));
        cases.add(new TestCase(marketClass, "runnerReportsStartedPassedAndFailedCases",
                MarketChecks::checkRunnerReporting));

        cases.add(new TestCase(accountClass, "accountLifecycleAndIsolation",
                () -> AccountChecks.checkAccountLifecycleAndIsolation(context)));
        cases.add(new TestCase(accountClass, "corruptedAccountRecordsFallBackToGuest",
                () -> AccountChecks.checkCorruptedAccountRecords(context)));
        cases.add(new TestCase(accountClass, "sessionConsistencyAcrossAuthAndSignOut",
                () -> AccountChecks.checkSessionConsistencyAndRecreation(context)));

        cases.add(new TestCase(pantryClass, "persistence",
                () -> PantryChecks.checkPersistence(context)));
        cases.add(new TestCase(pantryClass, "missingAndCart",
                () -> PantryChecks.checkMissingAndCart(context)));
        cases.add(new TestCase(pantryClass, "suggestions",
                () -> PantryChecks.checkSuggestions(context)));
        cases.add(new TestCase(pantryClass, "suggestionsRespectTimeAndPriceLimits",
                () -> PantryChecks.checkSuggestionsWithLimits(context)));
        cases.add(new TestCase(pantryClass, "kitchenSelectionIsolationAndSavedState",
                PantryChecks::checkKitchenSelectionIsolation));

        cases.add(new TestCase(stabilityClass, "malformedPreferencesDoNotCrashStartup",
                () -> StabilityChecks.checkMalformedPreferencesStartup(context)));
        cases.add(new TestCase(stabilityClass, "validProfileIdsAndJournalSurviveMalformedSettings",
                () -> StabilityChecks.checkValidDataSurvivesMalformedSettings(context)));
        cases.add(new TestCase(stabilityClass, "legacyValidDataReloadsCleanly",
                () -> StabilityChecks.checkLegacyReloadsAndIsolation(context)));
        cases.add(new TestCase(stabilityClass, "userProfileRejectsWrongTypesAndExtremeDates",
                () -> StabilityChecks.checkUserProfileValidationAndWrongTypes(context)));
        cases.add(new TestCase(stabilityClass, "journalUnknownOnlyEntryVisibleAndDeletable",
                () -> StabilityChecks.checkJournalUnknownOnlyAndDeletion(context)));
        cases.add(new TestCase(stabilityClass, "journalMixedKnownAndUnknownTotalsAndDeletion",
                () -> StabilityChecks.checkJournalMixedKnownAndUnknown(context)));
        cases.add(new TestCase(stabilityClass, "journalCorruptedEntriesSkipOnlyDamagedRecords",
                () -> StabilityChecks.checkJournalCorruptedEntriesSkipped(context)));

        cases.add(new TestCase(interactionClass, "settingsDraftRestoresRawValuesAndIsolatesSessions",
                InteractionChecks::checkSettingsDraftRestoreAndIsolation));
        cases.add(new TestCase(interactionClass, "photoUriValidationAndBoundedDecode",
                () -> InteractionChecks.checkPhotoValidationAndBoundedDecode(context)));
        return cases;
    }

    static List<TestCase> filterCases(List<TestCase> all, String classFilter) {
        if (classFilter == null || classFilter.trim().isEmpty()) {
            return all;
        }
        String[] entries = classFilter.split(",");
        List<TestCase> filtered = new ArrayList<>();
        for (TestCase test : all) {
            for (String raw : entries) {
                String token = raw.trim();
                if (token.isEmpty()) {
                    continue;
                }
                int hash = token.indexOf('#');
                boolean matches;
                if (hash >= 0) {
                    String cls = token.substring(0, hash);
                    String method = token.substring(hash + 1);
                    matches = test.className.equals(cls) && test.methodName.equals(method);
                } else {
                    matches = test.className.equals(token);
                }
                if (matches) {
                    filtered.add(test);
                    break;
                }
            }
        }
        return filtered;
    }

    static RunSummary runCases(List<TestCase> cases, Reporter reporter) {
        long startMillis = System.currentTimeMillis();
        int total = cases.size();
        int passed = 0;
        int failed = 0;
        String lastClass = null;
        StringBuilder failures = new StringBuilder();

        for (int index = 0; index < total; index++) {
            TestCase test = cases.get(index);
            int current = index + 1;
            String startStream = test.className.equals(lastClass) ? "" : "\n" + test.className + ":";
            lastClass = test.className;
            reporter.sendStatus(STATUS_START, statusBundle(test, current, total, startStream, null));
            try {
                test.body.run();
                passed++;
                reporter.sendStatus(STATUS_OK, statusBundle(test, current, total, ".", null));
            } catch (Throwable failure) {
                failed++;
                int code = failure instanceof AssertionError ? STATUS_FAILURE : STATUS_ERROR;
                String trace = Log.getStackTraceString(failure);
                String errorStream = "\nError in " + test.methodName + "(" + test.className + "):\n" + trace;
                reporter.sendStatus(code, statusBundle(test, current, total, errorStream, trace));
                failures.append("\n").append(failed).append(") ")
                        .append(test.methodName).append("(").append(test.className).append(")\n")
                        .append(trace);
            }
        }
        return new RunSummary(total, passed, failed,
                Math.max(0L, System.currentTimeMillis() - startMillis), failures.toString());
    }

    private static Bundle statusBundle(TestCase test, int current, int total, String stream, String stack) {
        Bundle bundle = new Bundle();
        bundle.putString("id", RUNNER_ID);
        bundle.putInt("numtests", total);
        bundle.putInt("current", current);
        bundle.putString("class", test.className);
        bundle.putString("test", test.methodName);
        bundle.putString("stream", stream);
        if (stack != null) {
            bundle.putString("stack", stack);
        }
        return bundle;
    }

    private static void checkRunnerReporting() {
        List<TestCase> sample = Arrays.asList(
                new TestCase("vn.smartmeal.app.SampleChecks", "passesCleanly", () -> { }),
                new TestCase("vn.smartmeal.app.SampleChecks", "failsAssertion", () -> {
                    throw new AssertionError("expected failure detail");
                }),
                new TestCase("vn.smartmeal.app.SampleChecks", "throwsRuntimeError", () -> {
                    throw new IllegalStateException("unexpected runtime detail");
                }));

        List<Integer> codes = new ArrayList<>();
        List<Bundle> bundles = new ArrayList<>();
        RunSummary summary = runCases(sample, (code, bundle) -> {
            codes.add(code);
            bundles.add(new Bundle(bundle));
        });

        require(summary.total == 3 && summary.passed == 1 && summary.failed == 2,
                "Runner must count total, passed and failed cases");
        require(codes.size() == 6, "Each test must emit start and end status events");
        require(codes.get(0) == STATUS_START && codes.get(1) == STATUS_OK,
                "Passing test must emit START then OK");
        require(codes.get(2) == STATUS_START && codes.get(3) == STATUS_FAILURE,
                "Assertion failure must emit START then FAILURE");
        require(codes.get(4) == STATUS_START && codes.get(5) == STATUS_ERROR,
                "Runtime exception must emit START then ERROR");

        require("passesCleanly".equals(bundles.get(0).getString("test"))
                && bundles.get(0).getInt("numtests") == 3
                && bundles.get(0).getInt("current") == 1,
                "Start bundle must include test name, current index and numtests");
        require("failsAssertion".equals(bundles.get(3).getString("test"))
                && bundles.get(3).getString("stack", "").contains("expected failure detail"),
                "Failure bundle must include assertion stack trace");
        require("throwsRuntimeError".equals(bundles.get(5).getString("test"))
                && bundles.get(5).getString("stack", "").contains("unexpected runtime detail"),
                "Error bundle must include exception stack trace");
        require(summary.failureDetails.contains("failsAssertion")
                && summary.failureDetails.contains("throwsRuntimeError"),
                "Summary failure details must list every failed test");

        List<TestCase> filteredByMethod = filterCases(sample, "vn.smartmeal.app.SampleChecks#failsAssertion");
        require(filteredByMethod.size() == 1 && filteredByMethod.get(0).methodName.equals("failsAssertion"),
                "Filter should select a specific class#method");

        List<TestCase> singlePass = filterCases(sample, "vn.smartmeal.app.SampleChecks#passesCleanly");
        RunSummary filteredSummary = runCases(singlePass, (code, bundle) -> { });
        String filteredStream = formatResultStream(filteredSummary, false);
        require(filteredStream.contains("OK (1 test)")
                && !filteredStream.contains("pantry checks passed")
                && !filteredStream.contains("account and profile checks passed"),
                "Filtered pass output must not print full-suite banners");

        String fullPassStream = formatResultStream(filteredSummary, true);
        require(fullPassStream.contains("SmartMeal market, recipe, account and profile checks passed.")
                && fullPassStream.contains("SmartMeal pantry checks passed."),
                "Complete suite pass output must include both legacy pass banners");

        String failedStream = formatResultStream(summary, true);
        require(failedStream.contains("FAILURES!!!")
                && failedStream.contains("Tests run: 3,  Failures: 2")
                && !failedStream.contains("pantry checks passed")
                && !failedStream.contains("account and profile checks passed"),
                "Failed run output must report failures without legacy pass banners");
    }

    private static void withTempPrefs(Context context, java.util.function.Consumer<SharedPreferences> test) {
        String file = "market-check-" + UUID.randomUUID();
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        try {
            test.accept(prefs);
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(file);
        }
    }

    private static void checkRecipeCoverage(Market market) {
        Recipes.Recipe tofu = Recipes.forMeal(MealPlanner.findById("rice-tofu-tomato"));
        require(tofu.step(1, 2).contains("4 thìa canh nước") && tofu.step(1, 2).contains("5 phút"),
                "Only scale water, not cooking time");
        require(Recipes.forMeal(MealPlanner.findById("rice-ginger-chicken")).step(1, 3).contains("180 ml"),
                "Scale water in milliliters");
        Map<Integer, String> images = new HashMap<>();
        Map<String, String> units = new HashMap<>();
        for (MealPlanner.Meal meal : MealPlanner.catalog()) {
            Recipes.Recipe recipe = Recipes.forMeal(meal);
            require(recipe != null, "Missing recipe: " + meal.id);
            require(recipe.minutes > 0 && !recipe.ingredients.isEmpty() && !recipe.steps.isEmpty(),
                    "Incomplete recipe: " + meal.id);
            for (Recipes.Ingredient ingredient : recipe.ingredients) {
                require(ingredient.amount > 0, "Nonpositive recipe amount: " + ingredient.name);
                String previous = units.putIfAbsent(ingredient.name, ingredient.unit);
                require(previous == null || previous.equals(ingredient.unit),
                        "Unit mismatch: " + ingredient.name);
                int image = Ui.ingredientImage(ingredient.name);
                require(image != 0, "Missing ingredient photo " + ingredient.name);
                String first = images.putIfAbsent(image, ingredient.name);
                require(first == null || first.equals(ingredient.name), "Repeated ingredient photo");
                Market.Product product = product(market, ingredient.name);
                require(product.unit.equals(ingredient.unit) && product.packAmount > 0
                        && product.price > 0, "Invalid pack: " + ingredient.name);
            }
        }
    }

    private static void checkProfiles(SharedPreferences prefs) {
        UserProfile profile = new UserProfile();
        require(!profile.valid(), "Incomplete draft was accepted");
        profile.sex = 0;
        profile.birth = java.time.LocalDate.now().minusYears(25);
        profile.height = 165;
        profile.weight = 600;
        profile.goal = 1;
        profile.frequency = 1;
        profile.activity = 1;
        profile.sport = 1;
        profile.activeDays = 0b0101010;
        require(profile.valid() && profile.maintenance() == 2220, "Adult maintenance estimate");
        profile.estimate = false;
        require(profile.maintenance() == 0, "Opt out of estimate");
        profile.estimate = true;
        prefs.edit().putString("profile_v1", profile.encode()).apply();
        UserProfile restored = UserProfile.read(prefs);
        require(restored != null && restored.age() == 25 && restored.activeDays == profile.activeDays,
                "Profile data lost on reload");
        java.time.LocalDate start = java.time.LocalDate.of(2026, 12, 7);
        require(!profile.trainingDay(start) && profile.trainingDay(start.plusDays(1)), "Monday-based schedule");
        boolean[] bought = {false, true, false, true, false, true, false};
        MealPlanner.Plan original = MealPlanner.generate(70000, 20, bought, null, profile, start);
        profile.goal = 0;
        require(!profile.valid(), "Invalid loss target");
        profile.target = 580;
        profile.protein = 2;
        profile.diet = 1;
        MealPlanner.Plan revised = MealPlanner.generate(70000, 20, bought, null, profile, start);
        boolean changed = false;
        for (int i = 0; i < 7; i++) {
            MealPlanner.Day a = original.days.get(i), b = revised.days.get(i);
            require(b.isAvailable() && b.totalPrice() <= 70000 && b.lunch.bought == bought[i]
                    && !b.dinner.bought && b.lunch.minutes <= 20 && b.dinner.minutes <= 20,
                    "Profile must respect meal settings");
            changed |= a.lunch != b.lunch || a.dinner != b.dinner;
        }
        require(changed, "Preferences should influence meal suggestions");
        profile.birth = java.time.LocalDate.now().minusYears(17);
        require(profile.maintenance() == 0, "Adult formula used for a minor");
    }

    private static void checkMealPlannerConstraints() {
        boolean[] mixedLunch = {false, true, false, true, false, true, false};
        boolean[] mixedDinner = {false, false, true, true, false, false, true};
        MealPlanner.Plan plan = MealPlanner.generate(70_000, 15, mixedLunch, mixedDinner);
        for (int i = 0; i < MealPlanner.DAYS; i++) {
            MealPlanner.Day day = plan.days.get(i);
            require(day.isAvailable() && day.totalPrice() <= 70_000,
                    "7-day plan must enforce daily pair budget on day " + i);
            require(day.lunch.bought == mixedLunch[i] && day.dinner.bought == mixedDinner[i],
                    "Meal slots must match home/bought schedule on day " + i);
            require((day.lunch.bought || day.lunch.minutes <= 15)
                    && (day.dinner.bought || day.dinner.minutes <= 15),
                    "Home meals must stay within cooking time limit on day " + i);
        }

        // Empty states for impossible cooking time and impossible budget.
        boolean[] allHome = new boolean[MealPlanner.DAYS];
        boolean[] allBought = {true, true, true, true, true, true, true};
        MealPlanner.Plan tooFast = MealPlanner.generate(90_000, 5, allHome, allHome);
        for (MealPlanner.Day day : tooFast.days) {
            require(!day.isAvailable() && day.unavailableReason == MealPlanner.UnavailableReason.COOKING_TIME
                    && day.minimumPrice == 0, "5-minute home plan must report COOKING_TIME empty state");
        }
        MealPlanner.Plan boughtOnlyFast = MealPlanner.generate(90_000, 5, allBought, allBought);
        for (MealPlanner.Day day : boughtOnlyFast.days) {
            require(day.isAvailable() && day.lunch.bought && day.dinner.bought && day.totalPrice() <= 90_000,
                    "Cooking time limit must not block bought-only days");
        }
        MealPlanner.Plan tooCheap = MealPlanner.generate(20_000, 30, allHome, allHome);
        for (MealPlanner.Day day : tooCheap.days) {
            require(!day.isAvailable() && day.unavailableReason == MealPlanner.UnavailableReason.BUDGET
                    && day.minimumPrice > 20_000, "20k daily budget must report BUDGET empty state");
        }

        // Restore preserves valid saved slots and replaces slots that violate budget, time, or bought mode.
        String[] savedLunch = {
                "tofu-sandwich", "rice-beef-greens", "rice-ginger-chicken", "egg-sandwich", "", "", ""
        };
        String[] savedDinner = {
                "rice-omelet", "rice-omelet", "tofu-sandwich", "tofu-sandwich", "", "", ""
        };
        MealPlanner.Plan restored = MealPlanner.restore(45_000, 15, allHome, allHome, savedLunch, savedDinner);
        require(restored.days.get(0).lunch.id.equals("tofu-sandwich")
                && restored.days.get(0).dinner.id.equals("rice-omelet"),
                "Restore must preserve saved meals that satisfy budget, time and slot");
        for (int i = 1; i <= 3; i++) {
            MealPlanner.Day day = restored.days.get(i);
            require(day.isAvailable() && day.totalPrice() <= 45_000
                    && !day.lunch.bought && !day.dinner.bought
                    && day.lunch.minutes <= 15 && day.dinner.minutes <= 15,
                    "Restore must replace violating saved meals with valid fallback on day " + i);
        }
        require(!restored.days.get(1).lunch.id.equals("rice-beef-greens")
                && !restored.days.get(2).lunch.id.equals("rice-ginger-chicken")
                && !restored.days.get(3).lunch.id.equals("egg-sandwich"),
                "Violating saved meals must not survive restore");

        // Swap keeps the other meal fixed, respects constraints, and returns same plan when infeasible.
        MealPlanner.Day beforeSwap = restored.days.get(0);
        MealPlanner.Plan swapped = MealPlanner.swap(restored, 0, false);
        MealPlanner.Day afterSwap = swapped.days.get(0);
        require(swapped != restored && afterSwap.dinner == beforeSwap.dinner
                && afterSwap.lunch != beforeSwap.lunch && !afterSwap.lunch.bought
                && afterSwap.lunch.minutes <= 15 && afterSwap.totalPrice() <= 45_000,
                "Swap must keep other meal fixed and obey budget, time and slot limits");
        require(MealPlanner.swap(tooFast, 0, false) == tooFast,
                "Swap on unavailable day must return original plan");
        MealPlanner.Plan tight = MealPlanner.generate(32_000, 10, allHome, allHome);
        require(tight.days.get(0).isAvailable() && MealPlanner.swap(tight, 0, false) == tight,
                "Swap with no qualifying alternative must return original plan");
    }

    private static void checkCartBatchValidationAndAtomicity(SharedPreferences prefs) {
        Market market = new Market(prefs);
        Pantry pantry = new Pantry(prefs);
        Recipes.Ingredient riceStock = new Recipes.Ingredient("Gạo", 1, "g");
        pantry.setAmount(riceStock, 250);

        Market.Product rice = product(market, "Gạo");
        Market.Product eggs = product(market, "Trứng gà");
        Market.Product tomato = product(market, "Cà chua");

        // Exact capacity: 97 + 2 = 99 packs succeeds and persists.
        market.setQuantity(rice.id, 97);
        int exact = market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(rice.name, rice.packAmount, rice.unit),
                new Recipes.Ingredient(rice.name, rice.packAmount, rice.unit)));
        require(exact == 2 && market.quantity(rice.id) == 99,
                "Batch reaching exact 99-pack capacity must succeed");
        require(new Market(prefs).quantity(rice.id) == 99, "Exact capacity cart must persist");

        // Overflow at 99 packs must reject whole batch without adding other valid items.
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(eggs.name, 2, eggs.unit),
                new Recipes.Ingredient(rice.name, 1, rice.unit))),
                "Overflowing a 99-pack item must reject the entire batch");
        require(market.quantity(rice.id) == 99 && market.quantity(eggs.id) == 0,
                "Rejected overflow batch must not mutate any cart line");

        // Reset rice, verify duplicate aggregation before rounding and repeated intentional adds.
        market.setQuantity(rice.id, 0);
        int halfRice = rice.packAmount / 2;
        int combined = market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(rice.name, halfRice, rice.unit),
                new Recipes.Ingredient(rice.name, rice.packAmount - halfRice, rice.unit),
                new Recipes.Ingredient(eggs.name, 2, eggs.unit)));
        require(combined == 2 && market.quantity(rice.id) == 1 && market.quantity(eggs.id) == 1,
                "Duplicate ingredients in one batch must aggregate before rounding");
        int repeat = market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(rice.name, halfRice, rice.unit)));
        require(repeat == 1 && market.quantity(rice.id) == 2 && market.quantity(eggs.id) == 1,
                "Repeated intentional add must accumulate packs");

        // Atomic rejection for negative, offsetting negative, zero, incompatible unit, unknown product, and >99 overflow.
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(tomato.name, 100, tomato.unit),
                new Recipes.Ingredient(rice.name, -100, rice.unit))),
                "Negative ingredient amount must reject batch");
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(tomato.name, 100, tomato.unit),
                new Recipes.Ingredient(rice.name, 600, rice.unit),
                new Recipes.Ingredient(rice.name, -500, rice.unit))),
                "Negative line must not offset valid positive amount");
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(tomato.name, 100, tomato.unit),
                new Recipes.Ingredient(rice.name, 0, rice.unit))),
                "Zero ingredient amount must reject batch");
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(tomato.name, 100, tomato.unit),
                new Recipes.Ingredient(rice.name, 1, "kg"))),
                "Incompatible unit must reject batch");
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(tomato.name, 100, tomato.unit),
                new Recipes.Ingredient("Nguyên liệu không tồn tại", 100, "g"))),
                "Unknown product must reject batch");
        expectRejected(() -> market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(tomato.name, 100, tomato.unit),
                new Recipes.Ingredient(rice.name, 98 * rice.packAmount, rice.unit))),
                "Total exceeding 99 packs including existing cart must reject batch");

        // Reload both Market and Pantry from SharedPreferences to confirm complete atomicity.
        Market reloadedMarket = new Market(prefs);
        require(reloadedMarket.quantity(rice.id) == 2 && reloadedMarket.quantity(eggs.id) == 1
                && reloadedMarket.quantity(tomato.id) == 0 && reloadedMarket.cart().size() == 2,
                "Failed batches must leave persisted cart completely unchanged");
        require(new Pantry(prefs).amount(riceStock) == 250,
                "Cart operations must never modify pantry stock");
    }

    private static void expectRejected(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage() != null && !expected.getMessage().trim().isEmpty(),
                    "Rejected batch must provide user-facing feedback");
            return;
        }
        throw new AssertionError(message);
    }

    private static void checkCartAndOrders(SharedPreferences prefs) {
        Market market = new Market(prefs);
        require(market.shops().size() == 3 && market.cart().isEmpty() && market.total() == 0,
                "Unexpected initial shop or cart state");
        Market.Shop first = market.selectedShop();
        Market.Shop second = market.shops().get(1);
        Market.Product rice = product(market, "Gạo");
        int added = market.addIngredients(Arrays.asList(
                new Recipes.Ingredient(rice.name, rice.packAmount / 2, rice.unit),
                new Recipes.Ingredient(rice.name, rice.packAmount / 2, rice.unit),
                new Recipes.Ingredient(rice.name, 2, rice.unit)));
        require(added == 2 && market.quantity(rice.id) == 2,
                "Combine ingredient amounts and round once per product");

        Market.Product custom = market.addListing(first.id, " Rau demo ", 200, " g ", 10_000);
        require(custom.name.equals("Rau demo") && custom.unit.equals("g"), "Normalize listing");
        market.setQuantity(custom.id, 2);
        market.setQuantity(rice.id, 3);
        market = new Market(prefs);
        require(market.quantity(custom.id) == 2 && market.quantity(rice.id) == 3,
                "Load cart and custom listing from stored JSON");

        require(market.quote(first).total == market.total() && market.quote(first).missing == 0,
                "Current quote includes shipping");
        Market.Quote alternative = market.quote(second);
        require(alternative.missing == 2 && market.quantity(custom.id) == 2 && market.selectedShop() == first,
                "Preview price and missing packs without changing the cart");
        require(market.selectShop(second.id) == 2 && market.quantity(custom.id) == 0
                && market.quantity(rice.id) == 3, "Shop switch must drop only unavailable packs");
        Market.Product newRice = product(market, rice.name);
        require(market.products().stream().noneMatch(product -> product.id.equals(custom.id))
                && newRice.price != rice.price
                && market.total() == 3L * newRice.price + second.deliveryFee,
                "Shop switch must reprice common items and shipping");
        market = new Market(prefs);
        require(market.selectedShop().id.equals(second.id) && market.quantity(rice.id) == 3,
                "Load selected shop and retained quantity");

        try {
            market.checkout("  ");
            throw new AssertionError("Blank delivery address was accepted");
        } catch (IllegalArgumentException expected) {
            require(market.quantity(rice.id) == 3, "Invalid checkout changed the cart");
        }
        long total = market.total();
        require(alternative.total == total, "Price after changing shops matches quote");
        require(Market.commission(200_000) == 10_000, "Commission on merchandise");
        Market.Order order = market.checkout(" Bách Khoa, Hà Nội ");
        require(order.status == Market.Status.RECEIVED && order.address.equals("Bách Khoa, Hà Nội")
                && order.total == total && order.shipping == second.deliveryFee
                && order.items.size() == 1 && order.items.get(0).quantity == 3,
                "Checkout must snapshot address, items, shipping and total");
        market = new Market(prefs);
        require(market.cart().isEmpty() && market.total() == 0 && market.orders().size() == 1,
                "Checkout must clear the cart and store the order together");
        require(market.advanceOrder(order.id).status == Market.Status.ON_THE_WAY,
                "First advance must mark order as en route");
        market = new Market(prefs);
        require(market.orders().get(0).status == Market.Status.ON_THE_WAY,
                "En-route status must survive reload");
        require(market.advanceOrder(order.id).status == Market.Status.DELIVERED,
                "Second advance must mark order delivered");
        market = new Market(prefs);
        market.selectShop(first.id);
        require(product(market, custom.name).id.equals(custom.id), "Custom listing survives reload");
        Market.Order delivered = market.advanceOrder(order.id);
        require(delivered.status == Market.Status.DELIVERED && delivered.total == total
                && delivered.shopId.equals(second.id), "Delivered order must keep its original total");
    }

    private static Market.Product product(Market market, String name) {
        for (Market.Product product : market.products()) {
            if (product.name.equals(name)) {
                return product;
            }
        }
        throw new AssertionError("Missing marketplace listing: " + name);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    interface Reporter {
        void sendStatus(int resultCode, Bundle results);
    }

    static final class TestCase {
        final String className;
        final String methodName;
        final Runnable body;

        TestCase(String className, String methodName, Runnable body) {
            this.className = className;
            this.methodName = methodName;
            this.body = body;
        }
    }

    static final class RunSummary {
        final int total;
        final int passed;
        final int failed;
        final long elapsedMillis;
        final String failureDetails;

        RunSummary(int total, int passed, int failed, long elapsedMillis, String failureDetails) {
            this.total = total;
            this.passed = passed;
            this.failed = failed;
            this.elapsedMillis = elapsedMillis;
            this.failureDetails = failureDetails;
        }
    }
}
