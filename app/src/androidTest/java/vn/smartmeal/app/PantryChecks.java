package vn.smartmeal.app;

import android.content.Context;
import android.content.SharedPreferences;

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
