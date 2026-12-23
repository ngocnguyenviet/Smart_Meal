package vn.smartmeal.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Invoked by MarketChecks on the instrumentation thread. */
final class PantryChecks {
    private PantryChecks() {
    }

    static void run(Context context) {
        checkPersistence(context);
        checkMissingAndCart(context);
        checkSuggestions(context);
        checkSuggestionsWithLimits(context);
        checkKitchenSelectionIsolation();
    }

    static void checkPersistence(Context context) {
        String file = "pantry-check-" + UUID.randomUUID();
        String otherFile = file + "-other";
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        SharedPreferences other = context.getSharedPreferences(otherFile, Context.MODE_PRIVATE);
        try {
            checkPersistence(prefs, other);
        } finally {
            prefs.edit().clear().commit();
            other.edit().clear().commit();
            context.deleteSharedPreferences(file);
            context.deleteSharedPreferences(otherFile);
        }
    }

    static void checkMissingAndCart(Context context) {
        String file = "pantry-check-" + UUID.randomUUID();
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        try {
            checkMissingAndCart(prefs);
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(file);
        }
    }

    static void checkSuggestions(Context context) {
        String file = "pantry-check-" + UUID.randomUUID();
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        try {
            checkSuggestions(new Pantry(prefs));
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(file);
        }
    }

    static void checkSuggestionsWithLimits(Context context) {
        // 80 g rice at 70,000 đ and 5 minutes must return no recipes; 15 minutes returns only <=15m dishes.
        withTempPantry(context, pantry -> {
            Recipes.Ingredient rice = ingredient(pantry.catalog(), "Gạo");
            pantry.setAmount(rice, 80);
            require(!pantry.suggestions(1).isEmpty(), "Unbounded rice stock should have suggestions");
            require(pantry.suggestions(1, 70_000, 5).isEmpty(),
                    "80 g rice with 5-minute limit must produce empty suggestions");

            List<Pantry.Match> fast = pantry.suggestions(1, 70_000, 15);
            require(!fast.isEmpty() && fast.size() <= 3, "15-minute limit should allow quick rice dishes");
            List<String> firstIds = new ArrayList<>();
            for (Pantry.Match item : fast) {
                Recipes.Recipe recipe = Recipes.forMeal(item.meal);
                require(recipe != null && recipe.minutes <= 15 && item.meal.price <= 70_000,
                        "Every suggestion must satisfy active recipe time and standalone price ceiling");
                firstIds.add(item.meal.id);
            }
            List<Pantry.Match> repeated = pantry.suggestions(1, 70_000, 15);
            List<String> secondIds = new ArrayList<>();
            for (Pantry.Match item : repeated) {
                secondIds.add(item.meal.id);
            }
            require(firstIds.equals(secondIds), "Pantry ranking must remain deterministic");
        });

        // Bought dishes must be filtered by Recipes.Recipe.minutes (not Meal.minutes == 0).
        withTempPantry(context, pantry -> {
            pantry.setAmount(ingredient(pantry.catalog(), "Bánh mì"), 1);
            pantry.setAmount(ingredient(pantry.catalog(), "Trứng gà"), 2);
            List<Pantry.Match> underTwelve = pantry.suggestions(1, 70_000, 11);
            for (Pantry.Match item : underTwelve) {
                require(!item.meal.id.equals("egg-sandwich") && Recipes.forMeal(item.meal).minutes <= 11,
                        "12-minute bought recipe egg-sandwich must be excluded at 11 minutes");
            }
            match(pantry.suggestions(1, 70_000, 12), MealPlanner.findById("egg-sandwich"));
        });

        withTempPantry(context, pantry -> {
            pantry.setAmount(ingredient(pantry.catalog(), "Gạo tấm"), 75);
            pantry.setAmount(ingredient(pantry.catalog(), "Sườn heo"), 170);
            require(pantry.suggestions(1, 70_000, 30).isEmpty(),
                    "35-minute bought recipe broken-rice-pork must be excluded at 30 minutes");
            match(pantry.suggestions(1, 70_000, 35), MealPlanner.findById("broken-rice-pork"));
        });

        // Standalone single-serving price ceiling: portions scale quantities only, not price ceiling.
        withTempPantry(context, pantry -> {
            MealPlanner.Meal beefRice = MealPlanner.findById("rice-beef-greens");
            for (Recipes.Ingredient item : Recipes.forMeal(beefRice).ingredients) {
                pantry.setAmount(item, item.amount);
            }
            List<Pantry.Match> belowPrice = pantry.suggestions(1, beefRice.price - 1_000, 20);
            for (Pantry.Match item : belowPrice) {
                require(!item.meal.id.equals(beefRice.id) && item.meal.price <= beefRice.price - 1_000,
                        "Dish above standalone price ceiling must be excluded");
            }
            Pantry.Match onePortion = match(pantry.suggestions(1, beefRice.price, 20), beefRice);
            require(onePortion.missing.isEmpty(), "Exact single-serving price ceiling must allow 1 portion");
            Pantry.Match twoPortions = match(pantry.suggestions(2, beefRice.price, 20), beefRice);
            require(!twoPortions.missing.isEmpty(),
                    "Increasing portions scales ingredient quantities only, not standalone price ceiling");

            boolean rejectedBudget = false;
            try {
                pantry.suggestions(1, -1, 20);
            } catch (IllegalArgumentException expected) {
                rejectedBudget = true;
            }
            boolean rejectedMinutes = false;
            try {
                pantry.suggestions(1, 70_000, -1);
            } catch (IllegalArgumentException expected) {
                rejectedMinutes = true;
            }
            require(rejectedBudget && rejectedMinutes, "Negative pantry limits must be rejected");
        });
    }

    static void checkKitchenSelectionIsolation() {
        KitchenScreen.SelectionState state = new KitchenScreen.SelectionState();
        Recipes.Ingredient riceGrams = new Recipes.Ingredient("Gạo", 120, "g");
        Recipes.Ingredient riceKg = new Recipes.Ingredient("Gạo", 1, "kg");
        Recipes.Ingredient scallion = new Recipes.Ingredient("Hành lá", 10, "g");

        // Deselect rice (g) in weekly shopping list; same name with kg stays selected.
        state.openList();
        require(state.changeRange(true) && state.entireWeek(), "Switch shopping list to weekly range");
        state.setSelected(riceGrams, false);
        require(!state.isSelected(riceGrams) && state.isSelected(riceKg) && state.isSelected(scallion),
                "Weekly list exclusion must match by name and unit");

        // Opening nested pantry recipe must not clear weekly list exclusions, and recipe selections stay separate.
        state.openRecipe();
        require(state.isSelected(riceGrams), "Nested recipe must start with fresh recipe selections");
        state.setSelected(scallion, false);
        require(!state.isSelected(scallion), "Recipe exclusion must apply to recipe checklist");

        // Save and restore across Activity recreation while in nested recipe, then return to weekly list.
        Bundle saved = new Bundle();
        state.saveState(saved);
        KitchenScreen.SelectionState restored = new KitchenScreen.SelectionState();
        restored.restoreState(saved);
        require(!restored.isSelected(scallion) && restored.isSelected(riceGrams),
                "Restored nested recipe must keep recipe exclusions");

        restored.setShowingList(true);
        require(restored.entireWeek() && !restored.isSelected(riceGrams)
                && restored.isSelected(riceKg) && restored.isSelected(scallion),
                "Returning to weekly list must preserve weekly exclusions and range across nested recipe and recreation");
        List<Recipes.Ingredient> remaining = restored.selectedFrom(Arrays.asList(riceGrams, riceKg, scallion));
        require(remaining.size() == 2 && remaining.contains(riceKg) && remaining.contains(scallion),
                "Selected list items must omit only excluded name+unit keys");

        // Switching range resets list exclusions while preserving recipe exclusions; openList resets range and list exclusions.
        require(restored.changeRange(false) && !restored.entireWeek() && restored.isSelected(riceGrams),
                "Range switch must clear weekly list exclusions");
        restored.setShowingList(false);
        require(!restored.isSelected(scallion), "Range switch must not wipe recipe exclusions");

        restored.setShowingList(true);
        restored.changeRange(true);
        restored.setSelected(riceGrams, false);
        restored.openList();
        require(!restored.entireWeek() && restored.isSelected(riceGrams),
                "Opening a new shopping list must reset range and clear prior list exclusions");
    }

    private static void withTempPantry(Context context, java.util.function.Consumer<Pantry> test) {
        String file = "pantry-check-" + UUID.randomUUID();
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        try {
            test.accept(new Pantry(prefs));
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(file);
        }
    }

    private static void checkPersistence(SharedPreferences prefs, SharedPreferences otherPrefs) {
        Pantry pantry = new Pantry(prefs);
        Pantry other = new Pantry(otherPrefs);
        Recipes.Ingredient rice = ingredient(pantry.catalog(), "Gạo");
        require(pantry.stock().isEmpty() && pantry.suggestions(1).isEmpty(),
                "Empty pantry must have no stock or suggestions");

        pantry.setAmount(rice, 120);
        require(pantry.amount(rice) == 120, "New pantry amount must be visible immediately");
        pantry.setAmount(rice, 180);
        require(pantry.stock().size() == 1 && ingredient(pantry.stock(), rice.name).amount == 180,
                "Updating an ingredient must replace its quantity");
        require(new Pantry(prefs).amount(rice) == 180, "Pantry amount lost on reload");
        require(other.amount(rice) == 0 && new Pantry(otherPrefs).stock().isEmpty(),
                "Pantry should use only its own preferences");

        pantry.setAmount(rice, 0);
        require(pantry.amount(rice) == 0 && new Pantry(prefs).stock().isEmpty(),
                "Zero amount should remove an ingredient across reloads");
    }

    private static void checkMissingAndCart(SharedPreferences prefs) {
        Pantry pantry = new Pantry(prefs);
        Market market = new Market(prefs);
        Market.Product ricePack = market.products().stream()
                .filter(product -> product.name.equals("Gạo"))
                .findFirst().orElseThrow(() -> new AssertionError("Missing rice pack"));
        Recipes.Ingredient rice = ingredient(pantry.catalog(), ricePack.name);
        Recipes.Ingredient eggs = ingredient(pantry.catalog(), "Trứng gà");
        int halfPack = ricePack.packAmount / 2;
        pantry.setAmount(rice, halfPack + 1);
        pantry.setAmount(eggs, 4);

        List<Recipes.Ingredient> weeklyAmounts = Arrays.asList(
                new Recipes.Ingredient(rice.name, ricePack.packAmount, rice.unit),
                new Recipes.Ingredient(rice.name, halfPack, rice.unit),
                new Recipes.Ingredient(eggs.name, 2, eggs.unit));
        List<Recipes.Ingredient> missing = pantry.missing(weeklyAmounts);
        require(missing.size() == 1, "Fully stocked ingredients must be omitted");
        Recipes.Ingredient missingRice = ingredient(missing, rice.name);
        require(missingRice.amount == ricePack.packAmount - 1 && missingRice.unit.equals(rice.unit),
                "Aggregate weekly requirements before subtracting pantry stock once");
        require(pantry.amount(rice) == halfPack + 1 && pantry.amount(eggs) == 4
                && ingredient(pantry.missing(weeklyAmounts), rice.name).amount == missingRice.amount,
                "Calculating missing amounts must preserve stock");
        List<Recipes.Ingredient> kilograms = pantry.missing(Collections.singletonList(
                new Recipes.Ingredient(rice.name, 2, "kg")));
        Recipes.Ingredient otherUnit = ingredient(kilograms, rice.name);
        require(otherUnit.amount == 2 && otherUnit.unit.equals("kg"),
                "A different unit must not consume the stored quantity in grams");

        require(market.addIngredients(missing) == 1 && market.quantity(ricePack.id) == 1
                && market.cart().size() == 1, "Buy one rounded pack for the remaining rice");
        require(new Pantry(prefs).amount(rice) == halfPack + 1,
                "Adding missing amounts to the market cart must preserve pantry quantities");
    }

    private static void checkSuggestions(Pantry pantry) {
        MealPlanner.Meal meal = MealPlanner.findById("chicken-glass-noodles");
        Recipes.Recipe recipe = Recipes.forMeal(meal);
        Recipes.Ingredient mushrooms = ingredient(recipe.ingredients, "Nấm hương khô");
        for (Recipes.Ingredient item : recipe.ingredients) {
            pantry.setAmount(item, item.name.equals(mushrooms.name) ? item.amount : 2 * item.amount);
        }

        List<Pantry.Match> single = pantry.suggestions(1);
        require(single.size() <= 3, "At most three pantry recipes should be suggested");
        Pantry.Match ready = match(single, meal);
        require(ready.required == recipe.ingredients.size() && ready.covered == ready.required
                && ready.missing.isEmpty(), "Stock meets every ingredient for one portion");

        Pantry.Match twoPortions = match(pantry.suggestions(2), meal);
        require(twoPortions.covered == twoPortions.required - 1 && twoPortions.missing.size() == 1
                && ingredient(twoPortions.missing, mushrooms.name).amount == mushrooms.amount,
                "Doubling portions should find only the remaining mushrooms");
    }

    private static Recipes.Ingredient ingredient(List<Recipes.Ingredient> ingredients, String name) {
        for (Recipes.Ingredient item : ingredients) {
            if (item.name.equals(name)) {
                return item;
            }
        }
        throw new AssertionError("Missing ingredient: " + name);
    }

    private static Pantry.Match match(List<Pantry.Match> suggestions, MealPlanner.Meal meal) {
        for (Pantry.Match suggestion : suggestions) {
            if (suggestion.meal.id.equals(meal.id)) {
                return suggestion;
            }
        }
        throw new AssertionError("Missing suggested recipe: " + meal.id);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
