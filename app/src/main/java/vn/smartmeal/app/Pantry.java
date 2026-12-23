package vn.smartmeal.app;

import android.content.SharedPreferences;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import vn.smartmeal.app.Recipes.Ingredient;

/** Inventory in the recipe catalog's base units, stored in the current profile's preferences. */
final class Pantry {
    static final int MAX_AMOUNT = 1_000_000;
    private static final String KEY_PREFIX = "pantry_v1:";
    private static final Set<String> SEASONINGS = new HashSet<>(Arrays.asList(
            "Dầu ăn", "Đường", "Nước tương", "Nước mắm", "Nước cốt chanh", "Sốt mayonnaise",
            "Tương đen", "Tiêu xay", "Tỏi", "Sả", "Hành tím", "Hành lá", "Rau mùi", "Rau thơm",
            "Thì là", "Gừng", "Nghệ tươi", "Hoa hồi"));
    private static final Set<String> STAPLES = new HashSet<>(Arrays.asList(
            "Gạo", "Gạo nếp", "Gạo tấm", "Bánh mì", "Bún tươi", "Bánh phở tươi", "Bánh tráng cuốn",
            "Bánh tráng nướng", "Miến dong khô", "Hủ tiếu khô", "Sợi mì Quảng tươi"));
    private static final Map<String, Ingredient> CATALOG = buildCatalog();
    private static final List<Ingredient> CATALOG_LIST = Collections.unmodifiableList(new ArrayList<>(CATALOG.values()));

    private final SharedPreferences prefs;

    Pantry(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    List<Ingredient> catalog() {
        return CATALOG_LIST;
    }

    List<Ingredient> stock() {
        Map<String, ?> snapshot = prefs.getAll();
        List<Ingredient> rows = new ArrayList<>();
        for (Ingredient item : CATALOG_LIST) {
            int quantity = validAmount(snapshot.get(key(item)));
            if (quantity > 0) {
                rows.add(withAmount(item, quantity));
            }
        }
        return Collections.unmodifiableList(rows);
    }

    int amount(Ingredient ingredient) {
        if (ingredient == null) {
            return 0;
        }
        String key = key(ingredient);
        if (!CATALOG.containsKey(key)) {
            return 0;
        }
        try {
            return validAmount(prefs.getInt(key, 0));
        } catch (ClassCastException invalid) {
            return 0;
        }
    }

    void setAmount(Ingredient ingredient, int amount) {
        if (ingredient == null || !CATALOG.containsKey(key(ingredient)) || amount < 0 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException("Invalid pantry ingredient or quantity");
        }
        SharedPreferences.Editor edit = prefs.edit();
        if (amount == 0) {
            edit.remove(key(ingredient));
        } else {
            edit.putInt(key(ingredient), amount);
        }
        edit.apply();
    }

    /** Consolidates requirements before subtracting each stocked ingredient once. */
    List<Ingredient> missing(List<Ingredient> totals) {
        Map<String, ?> snapshot = prefs.getAll();
        List<Ingredient> result = new ArrayList<>();
        for (Map.Entry<String, Ingredient> entry : aggregate(totals, 1).entrySet()) {
            Ingredient need = entry.getValue();
            int deficit = need.amount - available(snapshot, entry.getKey());
            if (deficit > 0) {
                result.add(withAmount(need, deficit));
            }
        }
        return Collections.unmodifiableList(result);
    }

    List<Match> suggestions(int portions) {
        return suggestions(portions, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    List<Match> suggestions(int portions, int maxBudget, int maxMinutes) {
        if (portions < 1) {
            throw new IllegalArgumentException("Portions must be positive");
        }
        if (maxBudget < 0 || maxMinutes < 0) {
            throw new IllegalArgumentException("Budget and cooking limit must be non-negative");
        }
        Map<String, ?> snapshot = prefs.getAll();
        List<Match> matches = new ArrayList<>();
        for (MealPlanner.Meal meal : MealPlanner.catalog()) {
            Recipes.Recipe recipe = Recipes.forMeal(meal);
            if (recipe == null || recipe.minutes > maxMinutes || meal.price > maxBudget) {
                continue;
            }
            Match match = match(meal, aggregate(recipe.ingredients, portions), snapshot);
            if (match != null) {
                matches.add(match);
            }
        }
        matches.sort(Comparator.comparing((Match match) -> !match.missing.isEmpty())
                .thenComparingDouble(match -> -match.coverage)
                .thenComparingDouble(match -> -(double) match.covered / match.required)
                .thenComparingInt(match -> match.missing.size())
                .thenComparing(match -> match.meal.bought)
                .thenComparing(match -> match.meal.id));
        return Collections.unmodifiableList(matches.subList(0, Math.min(matches.size(), 3)));
    }

    private static Match match(MealPlanner.Meal meal, Map<String, Ingredient> needs, Map<String, ?> stock) {
        List<Ingredient> missing = new ArrayList<>();
        int covered = 0;
        int totalWeight = 0;
        double weightedOverlap = 0;
        boolean mealIngredientPresent = false;
        for (Map.Entry<String, Ingredient> entry : needs.entrySet()) {
            Ingredient item = entry.getValue();
            int onHand = available(stock, entry.getKey());
            if (onHand >= item.amount) {
                covered++;
            } else {
                missing.add(withAmount(item, item.amount - onHand));
            }

            // For ranking, a partial amount helps and produce/protein outweigh pantry seasonings.
            int weight = SEASONINGS.contains(item.name) ? 1 : STAPLES.contains(item.name) ? 2 : 4;
            mealIngredientPresent |= weight > 1 && onHand > 0;
            totalWeight += weight;
            weightedOverlap += weight * ((double) Math.min(onHand, item.amount) / item.amount);
        }
        if (!mealIngredientPresent) {
            return null;
        }
        return new Match(meal, covered, needs.size(), Collections.unmodifiableList(missing),
                weightedOverlap / totalWeight);
    }

    private static Map<String, Ingredient> aggregate(List<Ingredient> items, int portions) {
        Map<String, Ingredient> result = new LinkedHashMap<>();
        for (Ingredient item : items) {
            if (item.amount < 0) {
                throw new IllegalArgumentException("Ingredient amount cannot be negative");
            }
            if (item.amount == 0) {
                continue;
            }
            String key = key(item);
            Ingredient previous = result.get(key);
            int qty = Math.multiplyExact(item.amount, portions);
            if (previous != null) {
                qty = Math.addExact(previous.amount, qty);
            }
            result.put(key, withAmount(item, qty));
        }
        return result;
    }

    private static Map<String, Ingredient> buildCatalog() {
        Map<String, Ingredient> unique = new LinkedHashMap<>();
        for (MealPlanner.Meal meal : MealPlanner.catalog()) {
            Recipes.Recipe recipe = Recipes.forMeal(meal);
            if (recipe != null) {
                for (Ingredient item : recipe.ingredients) {
                    unique.putIfAbsent(key(item), withAmount(item, 1));
                }
            }
        }
        Collator vietnamese = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
        List<Ingredient> alphabetical = new ArrayList<>(unique.values());
        alphabetical.sort(Comparator.comparing((Ingredient item) -> item.name, vietnamese)
                .thenComparing(item -> item.unit));
        Map<String, Ingredient> ordered = new LinkedHashMap<>();
        for (Ingredient item : alphabetical) {
            ordered.put(key(item), item);
        }
        return Collections.unmodifiableMap(ordered);
    }

    private static int available(Map<String, ?> snapshot, String key) {
        return CATALOG.containsKey(key) ? validAmount(snapshot.get(key)) : 0;
    }

    private static int validAmount(Object saved) {
        return saved instanceof Integer amount && amount > 0 && amount <= MAX_AMOUNT ? amount : 0;
    }

    private static String key(Ingredient ingredient) {
        return KEY_PREFIX + ingredient.name + "|" + ingredient.unit;
    }

    private static Ingredient withAmount(Ingredient ingredient, int quantity) {
        return new Ingredient(ingredient.name, quantity, ingredient.unit);
    }

    static final class Match {
        final MealPlanner.Meal meal;
        final int covered;
        final int required;
        final List<Ingredient> missing;
        private final double coverage;

        private Match(MealPlanner.Meal meal, int covered, int required, List<Ingredient> missing, double coverage) {
            this.meal = meal;
            this.covered = covered;
            this.required = required;
            this.missing = missing;
            this.coverage = coverage;
        }
    }
}
