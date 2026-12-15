package vn.smartmeal.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Build the app and test APK with ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest.
 * Install both APKs, then run:
 * adb shell am instrument -w vn.smartmeal.app.test/vn.smartmeal.app.MarketChecks
 * Expect "SmartMeal market, recipe, account and profile checks passed" and INSTRUMENTATION_CODE: -1.
 */
public final class MarketChecks extends Instrumentation {
    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        Context context = getTargetContext();
        String file = "market-check-" + UUID.randomUUID();
        SharedPreferences prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE);
        Bundle result = new Bundle();
        int resultCode;
        try {
            checkRecipeCoverage(new Market(prefs));
            checkCartAndOrders(prefs);
            checkProfiles(prefs);
            AccountChecks.run(context);
            PantryChecks.run(context);
            result.putString("stream", "\nSmartMeal market, recipe, account and profile checks passed.\n"
                    + "SmartMeal pantry checks passed.\n");
            resultCode = Activity.RESULT_OK;
        } catch (RuntimeException | AssertionError failure) {
            result.putString("stream", "\n" + Log.getStackTraceString(failure) + "\n");
            resultCode = Activity.RESULT_CANCELED;
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(file);
        }
        finish(resultCode, result);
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
}
