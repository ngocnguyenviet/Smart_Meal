package vn.smartmeal.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.Collections;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.function.Consumer;

/** Regression checks for SM01 malformed preferences/legacy reloads and SM02 journal continuity. */
final class StabilityChecks {
    private StabilityChecks() {
    }

    static void checkMalformedPreferencesStartup(Context context) {
        LocalDate today = LocalDate.of(2026, 12, 23);

        // Reproduce M0 startup crash: synthetic guest budget = -1 without week_start.
        withTempPrefs(context, prefs -> {
            require(prefs.edit().putInt("budget", -1).commit(), "Seed negative budget");
            MainActivity.PlanState state = MainActivity.readPlanState(prefs, null, today);
            require(state.plan.dailyBudget == MainActivity.DEFAULT_BUDGET
                    && state.plan.maxCookingMinutes == MainActivity.DEFAULT_TIME
                    && state.weekStart.equals(today) && state.selectedDay == 0 && state.needsSave,
                    "Negative budget must safely fall back to default budget");
        });

        // Out-of-range limits for budget and cooking minutes.
        withTempPrefs(context, prefs -> {
            require(prefs.edit()
                    .putInt("budget", 0)
                    .putInt("minutes", -5)
                    .putString("week_start", today.toString())
                    .commit(), "Seed out-of-range limits");
            MainActivity.PlanState low = MainActivity.readPlanState(prefs, null, today);
            require(low.plan.dailyBudget == MainActivity.DEFAULT_BUDGET
                    && low.plan.maxCookingMinutes == MainActivity.DEFAULT_TIME,
                    "Below-minimum limits must fall back to defaults");

            require(prefs.edit()
                    .putInt("budget", MainActivity.MAX_BUDGET + 1)
                    .putInt("minutes", MainActivity.MAX_TIME + 1)
                    .commit(), "Seed above-max limits");
            MainActivity.PlanState high = MainActivity.readPlanState(prefs, null, today);
            require(high.plan.dailyBudget == MainActivity.DEFAULT_BUDGET
                    && high.plan.maxCookingMinutes == MainActivity.DEFAULT_TIME,
                    "Above-maximum limits must fall back to defaults");
        });

        // Wrong preference types for every single MainActivity / UserProfile / Market / Pantry key.
        withTempPrefs(context, prefs -> {
            require(prefs.edit()
                    .putInt("week_start", 20261223)
                    .putString("budget", "90000")
                    .putBoolean("minutes", true)
                    .putInt("lunch_bought", 1010101)
                    .putLong("dinner_bought", 0L)
                    .putBoolean("lunch_ids", false)
                    .putFloat("dinner_ids", 1.5f)
                    .putInt("profile_v1", 42)
                    .putInt("journal", 99)
                    .putString("plus_preview", "true")
                    .putInt("profile_skipped", 1)
                    .putInt("market_state_v1", 7)
                    .putString("pantry_v1:Gạo|g", "200")
                    .commit(), "Seed wrong-type preferences");

            require(UserProfile.read(prefs) == null, "Wrong-type profile_v1 must return null");
            MainActivity.PlanState state = MainActivity.readPlanState(prefs, null, today);
            require(state.plan.dailyBudget == MainActivity.DEFAULT_BUDGET
                    && state.plan.maxCookingMinutes == MainActivity.DEFAULT_TIME
                    && state.plan.days.size() == MealPlanner.DAYS
                    && state.weekStart.equals(today) && state.selectedDay == 0,
                    "Wrong-type plan preferences must recover cleanly");
            require(MealJournal.load(MainActivity.readString(prefs, "journal", null)).entries().isEmpty(),
                    "Wrong-type journal must fall back to empty journal");
            require(!MainActivity.readBoolean(prefs, "plus_preview", false)
                    && !MainActivity.readBoolean(prefs, "profile_skipped", false),
                    "Wrong-type booleans must fall back safely");
            require(new Market(prefs).cart().isEmpty(), "Wrong-type market_state_v1 must recover cleanly");
            require(new Pantry(prefs).stock().isEmpty(), "Wrong-type pantry entry must be ignored");
        });

        // Extreme week_start dates must not overflow plusDays or throw DateTimeException.
        withTempPrefs(context, prefs -> {
            String[] extremeDates = {
                    LocalDate.MAX.toString(),
                    LocalDate.MIN.toString(),
                    "+999999999-12-28",
                    "-999999999-01-02",
                    "not-a-date"
            };
            for (String rawDate : extremeDates) {
                require(prefs.edit().putString("week_start", rawDate).commit(), "Seed extreme date " + rawDate);
                MainActivity.PlanState state = MainActivity.readPlanState(prefs, null, today);
                require(state.weekStart.equals(today) && state.selectedDay == 0 && state.needsSave,
                        "Extreme or malformed week_start must reset safely to today: " + rawDate);
            }
            require(!MainActivity.isWithinWeek(LocalDate.MAX, today)
                    && !MainActivity.isWithinWeek(LocalDate.MIN, today),
                    "Extreme dates must be outside the current week without overflow");
            require(MainActivity.stepDay(LocalDate.MIN, -1).equals(LocalDate.MIN)
                    && MainActivity.stepDay(LocalDate.MAX, 1).equals(LocalDate.MAX),
                    "Day stepping must guard against LocalDate overflow");
            LocalDate pickerFallback = MainActivity.pickerInitialDate(LocalDate.of(1899, 12, 31));
            require(pickerFallback.getYear() >= 1900 && pickerFallback.getYear() <= 2100,
                    "Date picker boundary must clamp extreme/pre-1900 initial date safely");
        });
    }

    static void checkValidDataSurvivesMalformedSettings(Context context) {
        LocalDate today = LocalDate.of(2026, 12, 23);
        LocalDate weekStart = today.minusDays(2);
        withTempPrefs(context, prefs -> {
            UserProfile profile = validProfile();
            MealPlanner.Plan baseline = MealPlanner.generate(
                    90_000, 25,
                    new boolean[]{false, true, false, false, true, false, false},
                    new boolean[]{false, false, false, true, false, false, false},
                    profile, weekStart);

            StringJoiner lunchIds = new StringJoiner(",");
            StringJoiner dinnerIds = new StringJoiner(",");
            StringBuilder lunchMask = new StringBuilder();
            StringBuilder dinnerMask = new StringBuilder();
            for (MealPlanner.Day day : baseline.days) {
                lunchMask.append(day.lunchBought ? '1' : '0');
                dinnerMask.append(day.dinnerBought ? '1' : '0');
                lunchIds.add(day.lunch.id);
                dinnerIds.add(day.dinner.id);
            }

            MealJournal journal = MealJournal.load(null);
            journal.add("rice-tofu-tomato", 1.5, today, "Bữa trưa", null);
            journal.add("legacy-dish-id", 1.25, today, "Bữa tối", null);

            require(prefs.edit()
                    .putString("profile_v1", profile.encode())
                    .putString("week_start", weekStart.toString())
                    .putInt("budget", -1)
                    .putString("minutes", "bad-type")
                    .putString("lunch_bought", lunchMask.toString())
                    .putString("dinner_bought", dinnerMask.toString())
                    .putString("lunch_ids", lunchIds.toString())
                    .putString("dinner_ids", dinnerIds.toString())
                    .putString("journal", journal.serialize())
                    .putInt("plus_preview", 123)
                    .commit(), "Seed valid profile/IDs/journal alongside malformed settings");

            UserProfile restoredProfile = UserProfile.read(prefs);
            require(restoredProfile != null && restoredProfile.maintenance() == profile.maintenance()
                    && restoredProfile.activeDays == profile.activeDays,
                    "Valid profile must survive malformed plan settings");

            MainActivity.PlanState state = MainActivity.readPlanState(prefs, restoredProfile, today);
            require(state.weekStart.equals(weekStart) && state.selectedDay == 2,
                    "Valid week_start and selectedDay must survive malformed budget/minutes");
            require(state.plan.dailyBudget == MainActivity.DEFAULT_BUDGET
                    && state.plan.maxCookingMinutes == MainActivity.DEFAULT_TIME,
                    "Invalid budget and wrong-type minutes must fall back to defaults");
            for (int i = 0; i < MealPlanner.DAYS; i++) {
                MealPlanner.Day expected = baseline.days.get(i);
                MealPlanner.Day actual = state.plan.days.get(i);
                require(actual.isAvailable()
                        && actual.lunch.id.equals(expected.lunch.id)
                        && actual.dinner.id.equals(expected.dinner.id)
                        && actual.lunchBought == expected.lunchBought
                        && actual.dinnerBought == expected.dinnerBought,
                        "Valid meal IDs and bought masks must be preserved on day " + i);
            }

            MealJournal restoredJournal = MealJournal.load(MainActivity.readString(prefs, "journal", null));
            require(restoredJournal.entriesFor(today).size() == 2,
                    "Valid journal entries must survive malformed plan settings");
        });
    }

    static void checkLegacyReloadsAndIsolation(Context context) {
        LocalDate today = LocalDate.of(2026, 12, 23);
        withTempPrefs(context, guestPrefs -> withTempPrefs(context, userPrefs -> {
            // Seed legacy guest plan with valid boundary limits (70,000 đ, 5 minutes).
            UserProfile guestProfile = validProfile();
            MealPlanner.Plan guestPlan = MealPlanner.generate(
                    70_000, 5,
                    new boolean[]{true, false, true, false, true, false, true},
                    new boolean[]{false, false, false, false, false, false, false},
                    guestProfile, today);
            require(guestPrefs.edit()
                    .putString("profile_v1", guestProfile.encode())
                    .putString("week_start", today.toString())
                    .putInt("budget", 70_000)
                    .putInt("minutes", 5)
                    .putString("lunch_bought", "1010101")
                    .putString("dinner_bought", "0000000")
                    .putBoolean("plus_preview", true)
                    .commit(), "Seed legacy guest preferences");

            // Seed separate user session with distinct limits, journal, market and pantry.
            MealJournal userJournal = MealJournal.load(null);
            userJournal.add("beef-pho", 1.0, today, "Bữa trưa", null);
            require(userPrefs.edit()
                    .putString("week_start", today.toString())
                    .putInt("budget", 120_000)
                    .putInt("minutes", 30)
                    .putString("journal", userJournal.serialize())
                    .commit(), "Seed legacy user preferences");
            Market userMarket = new Market(userPrefs);
            Market.Product rice = userMarket.products().stream()
                    .filter(item -> item.name.equals("Gạo"))
                    .findFirst().orElseThrow(() -> new AssertionError("Missing rice"));
            userMarket.setQuantity(rice.id, 2);
            Market.Order order = userMarket.checkout("Hà Nội");
            Pantry userPantry = new Pantry(userPrefs);
            userPantry.setAmount(new Recipes.Ingredient("Gạo", 1, "g"), 350);

            // Reload both sessions independently and verify exact fidelity and isolation.
            MainActivity.PlanState reloadedGuest = MainActivity.readPlanState(guestPrefs, UserProfile.read(guestPrefs), today);
            require(reloadedGuest.plan.dailyBudget == 70_000 && reloadedGuest.plan.maxCookingMinutes == 5
                    && reloadedGuest.plan.days.size() == guestPlan.days.size()
                    && MainActivity.readBoolean(guestPrefs, "plus_preview", false),
                    "Legacy guest plan limits and flags must reload cleanly");
            require(new Market(guestPrefs).orders().isEmpty() && new Pantry(guestPrefs).stock().isEmpty(),
                    "User market/pantry data must never leak into guest preferences");

            MainActivity.PlanState reloadedUser = MainActivity.readPlanState(userPrefs, UserProfile.read(userPrefs), today);
            require(reloadedUser.plan.dailyBudget == 120_000 && reloadedUser.plan.maxCookingMinutes == 30,
                    "Legacy user plan limits must reload cleanly");
            require(MealJournal.load(MainActivity.readString(userPrefs, "journal", null))
                    .entriesFor(today).size() == 1, "Legacy user journal must reload cleanly");
            Market reloadedMarket = new Market(userPrefs);
            require(reloadedMarket.orders().size() == 1 && reloadedMarket.orders().get(0).id.equals(order.id),
                    "Legacy user order must survive reload");
            require(new Pantry(userPrefs).amount(new Recipes.Ingredient("Gạo", 1, "g")) == 350,
                    "Legacy user pantry stock must survive reload");
        }));
    }

    static void checkUserProfileValidationAndWrongTypes(Context context) {
        withTempPrefs(context, prefs -> {
            // Wrong SharedPreferences types.
            require(prefs.edit().putInt("profile_v1", 10).commit(), "Seed int profile");
            require(UserProfile.read(prefs) == null, "Int profile_v1 must return null");
            require(prefs.edit().putBoolean("profile_v1", true).commit(), "Seed boolean profile");
            require(UserProfile.read(prefs) == null, "Boolean profile_v1 must return null");
            require(prefs.edit().putStringSet("profile_v1", Collections.singleton("x")).commit(),
                    "Seed StringSet profile");
            require(UserProfile.read(prefs) == null, "StringSet profile_v1 must return null");

            // Extreme and invalid birth dates inside otherwise complete profile JSON.
            UserProfile valid = validProfile();
            String[] badBirths = {
                    LocalDate.MAX.toString(),
                    LocalDate.MIN.toString(),
                    LocalDate.now().plusDays(1).toString(),
                    LocalDate.now().minusYears(121).toString(),
                    "invalid-date"
            };
            for (String birth : badBirths) {
                try {
                    JSONObject json = new JSONObject(valid.encode());
                    json.put("birth", birth);
                    require(prefs.edit().putString("profile_v1", json.toString()).commit(), "Seed bad birth");
                    require(UserProfile.read(prefs) == null, "Invalid birth must be rejected: " + birth);
                } catch (JSONException failure) {
                    throw new AssertionError(failure);
                }
            }
            try {
                JSONObject nullBirth = new JSONObject(valid.encode()).put("birth", JSONObject.NULL);
                require(prefs.edit().putString("profile_v1", nullBirth.toString()).commit(), "Seed null birth");
                require(UserProfile.read(prefs) == null, "JSON null birth must be rejected");
            } catch (JSONException failure) {
                throw new AssertionError(failure);
            }

            // Valid profile reloads cleanly and keeps nutritional formulas intact.
            require(prefs.edit().putString("profile_v1", valid.encode()).commit(), "Seed valid profile");
            UserProfile restored = UserProfile.read(prefs);
            require(restored != null && restored.valid() && restored.maintenance() == 2220,
                    "Valid adult profile must reload with exact maintenance kcal");
        });
    }

    static void checkJournalUnknownOnlyAndDeletion(Context context) {
        LocalDate today = LocalDate.of(2026, 12, 23);
        withTempPrefs(context, prefs -> {
            MealJournal journal = MealJournal.load(null);
            MealJournal.Entry unknown = journal.add("obsolete-meal-v0", 1.25, today, "Bữa trưa", null);
            require(prefs.edit().putString("journal", journal.serialize()).commit(), "Save unknown-only journal");

            MealJournal reloaded = MealJournal.load(MainActivity.readString(prefs, "journal", null));
            MealJournal.Summary summary = reloaded.summarize(today);
            require(!summary.isEmpty() && summary.isUnknownOnly() && !summary.isPartial(),
                    "Single obsolete meal must report unknown-only, not empty");
            require(summary.knownCount == 0 && summary.unknownCount == 1 && summary.entries.size() == 1,
                    "Unknown-only summary counts must match");
            MealJournal.Entry restored = summary.entries.get(0);
            require(restored.id.equals(unknown.id) && restored.mealId.equals("obsolete-meal-v0")
                    && restored.date.equals(today) && Math.abs(restored.servings - 1.25) < 1e-9
                    && restored.type.equals("Bữa trưa"),
                    "Obsolete meal entry must preserve ID, date, servings and meal type");

            require(reloaded.remove(restored.id), "Obsolete meal entry must be deletable");
            require(prefs.edit().putString("journal", reloaded.serialize()).commit(), "Persist deletion");
            MealJournal afterDelete = MealJournal.load(MainActivity.readString(prefs, "journal", null));
            require(afterDelete.summarize(today).isEmpty(), "Deleted obsolete meal must stay removed after reload");
        });
    }

    static void checkJournalMixedKnownAndUnknown(Context context) {
        LocalDate today = LocalDate.of(2026, 12, 23);
        LocalDate yesterday = today.minusDays(1);
        MealPlanner.Meal knownMeal = MealPlanner.findById("rice-tofu-tomato");
        require(knownMeal != null, "Catalog must include rice-tofu-tomato");

        withTempPrefs(context, prefs -> {
            MealJournal journal = MealJournal.load(null);
            MealJournal.Entry known = journal.add(knownMeal.id, 1.5, today, "Bữa trưa", null);
            MealJournal.Entry unknown = journal.add("removed-old-dish", 1.25, today, "Bữa tối", null);
            journal.add("beef-pho", 1.0, yesterday, "Bữa tối", null);
            require(prefs.edit().putString("journal", journal.serialize()).commit(), "Save mixed journal");

            MealJournal reloaded = MealJournal.load(MainActivity.readString(prefs, "journal", null));
            MealJournal.Summary mixed = reloaded.summarize(today);
            require(!mixed.isEmpty() && mixed.isPartial() && !mixed.isUnknownOnly(),
                    "Mixed day must be marked partial");
            require(mixed.knownCount == 1 && mixed.unknownCount == 1 && mixed.entries.size() == 2,
                    "Mixed day must retain both known and unknown entries");
            require(mixed.roundedKcal() == Math.round(knownMeal.kcal * 1.5)
                    && Math.abs(mixed.protein - knownMeal.protein * 1.5) < 1e-9
                    && Math.abs(mixed.carbs - knownMeal.carbs * 1.5) < 1e-9
                    && Math.abs(mixed.fat - knownMeal.fat * 1.5) < 1e-9,
                    "Mixed day totals must equal known-only nutrition");
            require(reloaded.summarize(yesterday).knownCount == 1 && !reloaded.summarize(yesterday).isPartial(),
                    "Other dates must remain unaffected");

            // Deleting unknown entry keeps known entry and exact totals, clearing partial state.
            MealJournal copyDeleteUnknown = MealJournal.load(reloaded.serialize());
            require(copyDeleteUnknown.remove(unknown.id), "Delete unknown entry from mixed day");
            MealJournal.Summary knownOnly = copyDeleteUnknown.summarize(today);
            require(!knownOnly.isPartial() && !knownOnly.isUnknownOnly()
                    && knownOnly.knownCount == 1 && knownOnly.unknownCount == 0
                    && knownOnly.roundedKcal() == Math.round(knownMeal.kcal * 1.5),
                    "Deleting unknown entry must leave known totals intact");

            // Deleting known entry leaves unknown entry visible and unknown-only.
            MealJournal copyDeleteKnown = MealJournal.load(reloaded.serialize());
            require(copyDeleteKnown.remove(known.id), "Delete known entry from mixed day");
            MealJournal.Summary unknownOnly = copyDeleteKnown.summarize(today);
            require(unknownOnly.isUnknownOnly() && !unknownOnly.isPartial()
                    && unknownOnly.knownCount == 0 && unknownOnly.unknownCount == 1
                    && unknownOnly.entries.get(0).id.equals(unknown.id),
                    "Deleting known entry must leave unknown entry visible and unknown-only");
        });
    }

    static void checkJournalCorruptedEntriesSkipped(Context context) {
        LocalDate today = LocalDate.of(2026, 12, 23);
        try {
            String validKnownId = UUID.randomUUID().toString();
            String validUnknownId = UUID.randomUUID().toString();
            JSONArray raw = new JSONArray()
                    .put("not-an-object")
                    .put(new JSONObject()
                            .put("id", validKnownId)
                            .put("mealId", "rice-omelet")
                            .put("servings", 1.0)
                            .put("date", today.toString())
                            .put("type", "Bữa sáng")
                            .put("photoFileName", JSONObject.NULL))
                    .put(new JSONObject()
                            .put("id", validKnownId) // duplicate ID must be skipped
                            .put("mealId", "beef-pho")
                            .put("servings", 1.0)
                            .put("date", today.toString())
                            .put("type", "Bữa trưa"))
                    .put(new JSONObject()
                            .put("id", UUID.randomUUID().toString())
                            .put("mealId", JSONObject.NULL)
                            .put("servings", 1.0)
                            .put("date", today.toString())
                            .put("type", "Bữa trưa"))
                    .put(new JSONObject()
                            .put("id", UUID.randomUUID().toString())
                            .put("mealId", "rice-omelet")
                            .put("servings", 0.0)
                            .put("date", today.toString())
                            .put("type", "Bữa trưa"))
                    .put(new JSONObject()
                            .put("id", UUID.randomUUID().toString())
                            .put("mealId", "rice-omelet")
                            .put("servings", -2.0)
                            .put("date", today.toString())
                            .put("type", "Bữa trưa"))
                    .put(new JSONObject()
                            .put("id", UUID.randomUUID().toString())
                            .put("mealId", "rice-omelet")
                            .put("servings", 1.0)
                            .put("date", "not-a-date")
                            .put("type", "Bữa trưa"))
                    .put(new JSONObject()
                            .put("id", UUID.randomUUID().toString())
                            .put("mealId", "rice-omelet")
                            .put("servings", 1.0)
                            .put("date", "2026-02-30")
                            .put("type", "Bữa trưa"))
                    .put(new JSONObject()
                            .put("id", UUID.randomUUID().toString())
                            .put("mealId", "rice-omelet")
                            .put("servings", 1.0)
                            .put("date", today.toString())
                            .put("type", "Bữa trưa")
                            .put("photoFileName", "../escape.jpg"))
                    .put(new JSONObject()
                            .put("id", validUnknownId)
                            .put("mealId", "obsolete-dish")
                            .put("servings", 1.25)
                            .put("date", today.toString())
                            .put("type", "Bữa tối")
                            .put("photoFileName", JSONObject.NULL));

            MealJournal loaded = MealJournal.load(raw.toString());
            MealJournal.Summary summary = loaded.summarize(today);
            require(summary.entries.size() == 2 && summary.knownCount == 1 && summary.unknownCount == 1
                    && summary.isPartial(),
                    "Damaged entries must be skipped while valid known and unknown entries survive");
            require(summary.entries.get(0).id.equals(validKnownId)
                    && summary.entries.get(1).id.equals(validUnknownId),
                    "Preserved entries must keep their original IDs");

            // Valid historical and extreme LocalDate entries must survive load/save and edits to other entries.
            LocalDate historical = LocalDate.of(1899, 12, 31);
            MealJournal roundTrip = MealJournal.load(null);
            MealJournal.Entry historicEntry = roundTrip.add("rice-omelet", 1.0, historical, "Bữa sáng", null);
            MealJournal.Entry maxDateEntry = roundTrip.add("obsolete-dish", 1.25, LocalDate.MAX, "Bữa tối", null);
            MealJournal.Entry todayEntry = roundTrip.add("beef-pho", 1.0, today, "Bữa trưa", null);
            MealJournal reloaded = MealJournal.load(roundTrip.serialize());
            require(reloaded.entriesFor(historical).size() == 1
                    && reloaded.entriesFor(historical).get(0).id.equals(historicEntry.id),
                    "Historical 1899-12-31 entry must survive serialize/load");
            require(reloaded.entriesFor(LocalDate.MAX).size() == 1
                    && reloaded.entriesFor(LocalDate.MAX).get(0).id.equals(maxDateEntry.id),
                    "Valid extreme LocalDate entry must survive serialize/load");

            require(reloaded.remove(todayEntry.id), "Delete another entry");
            MealJournal afterOtherEdit = MealJournal.load(reloaded.serialize());
            require(afterOtherEdit.entriesFor(historical).size() == 1
                    && afterOtherEdit.entriesFor(LocalDate.MAX).size() == 1
                    && afterOtherEdit.entriesFor(today).isEmpty(),
                    "Editing another entry must not erase historical or extreme-date entries");
        } catch (JSONException failure) {
            throw new AssertionError(failure);
        }
    }

    private static UserProfile validProfile() {
        UserProfile profile = new UserProfile();
        profile.sex = 0;
        profile.birth = LocalDate.now().minusYears(25);
        profile.height = 165;
        profile.weight = 600;
        profile.goal = 1;
        profile.target = 600;
        profile.frequency = 1;
        profile.activity = 1;
        profile.sport = 1;
        profile.activeDays = 0b0101010;
        profile.estimate = true;
        return profile;
    }

    private static void withTempPrefs(Context context, Consumer<SharedPreferences> test) {
        String file = "stability-check-" + UUID.randomUUID();
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        try {
            test.accept(prefs);
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(file);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
