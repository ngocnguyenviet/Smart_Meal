package vn.smartmeal.app;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Builds lunch and dinner plans from the single-serving demo catalog. */
public final class MealPlanner {
    public static final int DAYS = 7;

    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");

    // Price, time, and nutrition values are representative estimates for the demo.
    private static final List<Meal> CATALOG = Collections.unmodifiableList(Arrays.asList(
            new Meal("rice-tofu-tomato", "Cơm đậu hũ sốt cà chua", false, 18_000, 20,
                    445, 19, 59, 15, "1 đĩa cơm với đậu hũ và rau luộc",
                    "Cơm, đậu hũ, cà chua, rau cải, hành lá", "đậu hũ"),
            new Meal("rice-omelet", "Cơm trứng chiên hành", false, 17_000, 15,
                    465, 19, 56, 18, "1 đĩa cơm, 2 trứng và rau",
                    "Cơm, trứng gà, hành lá, dưa leo, rau cải", "trứng"),
            new Meal("rice-ginger-chicken", "Cơm gà kho gừng", false, 29_000, 30,
                    525, 33, 60, 17, "1 đĩa cơm với gà và rau luộc",
                    "Cơm, thịt gà, gừng, rau cải, nước mắm", "gà"),
            new Meal("pork-rice-noodle-soup", "Bún thịt bằm cà chua", false, 26_000, 25,
                    485, 25, 61, 15, "1 tô bún, thịt bằm và rau",
                    "Bún tươi, thịt heo bằm, cà chua, hành lá, xà lách", "heo"),
            new Meal("rice-turmeric-fish", "Cơm cá kho nghệ", false, 28_000, 30,
                    510, 33, 60, 15, "1 đĩa cơm, 1 phần cá và rau",
                    "Cơm, cá rô phi, nghệ, rau cải, nước mắm", "cá"),
            new Meal("chicken-glass-noodles", "Miến gà nấm", false, 28_000, 25,
                    460, 31, 58, 11, "1 tô miến với thịt gà và nấm",
                    "Miến dong, thịt gà, nấm hương, cà rốt, hành lá", "gà"),
            new Meal("rice-pumpkin-shrimp", "Cơm và canh bí đỏ nấu tôm", false, 27_000, 25,
                    440, 26, 65, 9, "1 chén cơm và 1 tô canh tôm bí đỏ",
                    "Cơm, tôm, bí đỏ, hành lá, rau mùi", "tôm"),
            new Meal("rice-beef-greens", "Cơm bò xào rau cải", false, 34_000, 20,
                    530, 34, 58, 18, "1 đĩa cơm, bò xào và rau cải",
                    "Cơm, thịt bò, rau cải, tỏi, dầu ăn", "bò"),
            new Meal("mushroom-tofu-noodles", "Bún nấm đậu hũ", false, 21_000, 20,
                    420, 18, 58, 13, "1 tô bún với đậu hũ, nấm và rau",
                    "Bún tươi, đậu hũ, nấm bào ngư, giá, hành lá", "đậu hũ"),
            new Meal("egg-tomato-rice-soup", "Cơm và canh trứng cà chua", false, 18_000, 15,
                    420, 18, 54, 15, "1 chén cơm và 1 tô canh trứng",
                    "Cơm, trứng gà, cà chua, hành lá, rau cải", "trứng"),
            new Meal("sardine-rice", "Cơm cá mòi sốt cà và dưa leo", false, 23_000, 15,
                    485, 26, 57, 17, "1 đĩa cơm, nửa hộp cá và dưa leo",
                    "Cơm, cá mòi hộp, cà chua, dưa leo, hành tím", "cá"),
            new Meal("chicken-cabbage-rice", "Cơm gà xào bắp cải", false, 25_000, 20,
                    495, 33, 57, 15, "1 đĩa cơm với gà xào bắp cải",
                    "Cơm, thịt gà, bắp cải, cà rốt, tỏi", "gà"),
            new Meal("pork-green-bean-rice", "Cơm thịt bằm xào đậu que", false, 25_000, 20,
                    490, 24, 57, 19, "1 đĩa cơm với thịt bằm xào đậu que",
                    "Cơm, thịt heo bằm, đậu que, tỏi, dầu ăn", "heo"),
            new Meal("tofu-sandwich", "Bánh mì đậu hũ áp chảo", false, 16_000, 10,
                    385, 17, 51, 13, "1 ổ bánh mì kẹp đậu hũ và rau",
                    "Bánh mì, đậu hũ, dưa leo, ngò, cà rốt", "đậu hũ"),
            new Meal("tuna-sandwich", "Bánh mì cá ngừ dưa leo", false, 23_000, 10,
                    440, 26, 55, 13, "1 ổ bánh mì kẹp cá ngừ và rau",
                    "Bánh mì, cá ngừ hộp, dưa leo, xà lách, sốt mayonnaise", "cá"),
            new Meal("rice-shrimp-water-spinach", "Cơm tôm rim và rau muống", false, 32_000, 20,
                    505, 30, 63, 14, "1 đĩa cơm, tôm rim và rau muống",
                    "Cơm, tôm, rau muống, tỏi, nước mắm", "tôm"),
            new Meal("rice-tofu-mushroom", "Cơm đậu hũ xào nấm", false, 19_000, 15,
                    435, 18, 61, 14, "1 đĩa cơm với đậu hũ xào nấm",
                    "Cơm, đậu hũ, nấm đùi gà, cà rốt, tỏi", "đậu hũ"),
            new Meal("vermicelli-egg", "Bún trộn trứng và rau", false, 17_000, 15,
                    425, 17, 57, 15, "1 tô bún, 2 trứng và rau trộn",
                    "Bún tươi, trứng gà, dưa leo, xà lách, nước mắm", "trứng"),
            new Meal("broken-rice-pork", "Cơm tấm sườn", true, 40_000, 0,
                    630, 31, 76, 23, "1 đĩa cơm tấm, 1 miếng sườn và đồ chua",
                    "Cơm tấm, sườn heo, mỡ hành, dưa leo, đồ chua, nước mắm", "heo"),
            new Meal("beef-pho", "Phở bò", true, 45_000, 0,
                    500, 28, 66, 14, "1 tô phở bò cỡ vừa",
                    "Bánh phở, thịt bò, nước dùng, hành, rau thơm", "bò"),
            new Meal("grilled-pork-noodles", "Bún thịt nướng", true, 38_000, 0,
                    545, 24, 72, 18, "1 tô bún thịt nướng cỡ vừa",
                    "Bún tươi, thịt heo nướng, xà lách, đậu phộng, nước mắm", "heo"),
            new Meal("egg-sandwich", "Bánh mì trứng ốp la", true, 22_000, 0,
                    395, 16, 48, 15, "1 ổ bánh mì trứng và rau",
                    "Bánh mì, trứng gà, dưa leo, đồ chua, sốt", "trứng"),
            new Meal("chicken-rice-shop", "Cơm gà xối mỡ", true, 43_000, 0,
                    690, 34, 70, 30, "1 đĩa cơm, 1 phần gà và dưa leo",
                    "Cơm, thịt gà, dầu ăn, dưa leo, nước chấm", "gà"),
            new Meal("crab-noodle-soup", "Bún riêu cua", true, 35_000, 0,
                    475, 24, 59, 16, "1 tô bún riêu cỡ vừa",
                    "Bún tươi, riêu cua, đậu hũ, cà chua, hành, rau sống", "cua"),
            new Meal("vegetarian-rice-shop", "Cơm chay đậu hũ và rau", true, 30_000, 0,
                    485, 18, 66, 17, "1 hộp cơm chay với đậu hũ và rau",
                    "Cơm, đậu hũ, nấm, rau củ, nước tương", "đậu hũ"),
            new Meal("chicken-pho", "Phở gà", true, 40_000, 0,
                    480, 28, 64, 13, "1 tô phở gà cỡ vừa",
                    "Bánh phở, thịt gà, nước dùng, hành lá, rau thơm", "gà"),
            new Meal("fish-noodle-soup", "Bún cá", true, 37_000, 0,
                    475, 27, 60, 14, "1 tô bún cá cỡ vừa",
                    "Bún tươi, cá rô phi, cà chua, thì là, rau cải", "cá"),
            new Meal("shrimp-pork-rolls", "Gỏi cuốn tôm thịt", true, 32_000, 0,
                    420, 23, 52, 14, "3 cuốn với 1 phần nước chấm",
                    "Bánh tráng, bún, tôm, thịt heo, xà lách, tương chấm", "tôm"),
            new Meal("chicken-sticky-rice", "Xôi gà xé", true, 27_000, 0,
                    510, 24, 71, 15, "1 hộp xôi gà xé cỡ vừa",
                    "Gạo nếp, thịt gà, hành phi, mỡ hành", "gà"),
            new Meal("nam-vang-noodles", "Hủ tiếu Nam Vang", true, 43_000, 0,
                    535, 29, 68, 16, "1 tô hủ tiếu nước cỡ vừa",
                    "Hủ tiếu, thịt heo, tôm, trứng cút, giá, hẹ", "heo"),
            new Meal("turmeric-noodles", "Mì Quảng gà", true, 40_000, 0,
                    555, 28, 67, 20, "1 tô mì Quảng gà cỡ vừa",
                    "Sợi mì Quảng, thịt gà, nghệ, đậu phộng, rau sống, bánh tráng", "gà"),
            new Meal("braised-fish-rice-shop", "Cơm cá kho và canh rau", true, 37_000, 0,
                    530, 30, 65, 17, "1 hộp cơm, 1 phần cá kho và canh",
                    "Cơm, cá basa, nước mắm, tiêu, rau ngót", "cá"),
            new Meal("grilled-pork-sandwich", "Bánh mì thịt nướng", true, 25_000, 0,
                    495, 23, 52, 22, "1 ổ bánh mì kẹp thịt và rau",
                    "Bánh mì, thịt heo nướng, dưa leo, đồ chua, ngò, sốt", "heo")
    ));

    private MealPlanner() {
    }

    public static List<Meal> catalog() {
        return CATALOG;
    }

    public static Meal findById(String id) {
        for (Meal meal : CATALOG) {
            if (meal.id.equals(id)) {
                return meal;
            }
        }
        return null;
    }

    public static List<Meal> search(String query) {
        String normalized = normalize(query == null ? "" : query.trim());
        if (normalized.isEmpty()) {
            return CATALOG;
        }

        String[] words = normalized.split("\\s+");
        List<Meal> nameMatches = new ArrayList<>();
        List<Meal> ingredientMatches = new ArrayList<>();
        for (Meal meal : CATALOG) {
            if (hasEveryWord(meal.searchName, words)) {
                nameMatches.add(meal);
            } else if (hasEveryWord(meal.searchText, words)) {
                ingredientMatches.add(meal);
            }
        }
        nameMatches.addAll(ingredientMatches);
        return Collections.unmodifiableList(nameMatches);
    }

    /** The budget covers both meals per person, and the time cap applies to each home meal. */
    public static Plan generate(int dailyBudget, int maxCookingMinutes,
                                boolean[] lunchBought, boolean[] dinnerBought) {
        return generate(dailyBudget, maxCookingMinutes, lunchBought, dinnerBought, null, LocalDate.now());
    }

    static Plan generate(int dailyBudget, int maxCookingMinutes, boolean[] lunchBought,
                         boolean[] dinnerBought, UserProfile profile, LocalDate start) {
        if (dailyBudget < 0 || maxCookingMinutes < 0) {
            throw new IllegalArgumentException("Budget and cooking limit must be non-negative");
        }
        checkSchedule(lunchBought);
        checkSchedule(dinnerBought);

        List<Meal> home = new ArrayList<>();
        List<Meal> bought = new ArrayList<>();
        for (Meal meal : CATALOG) {
            if (meal.bought) {
                bought.add(meal);
            } else if (meal.minutes <= maxCookingMinutes) {
                home.add(meal);
            }
        }

        List<Day> days = new ArrayList<>(DAYS);
        Map<Meal, Integer> uses = new HashMap<>();
        for (int dayIndex = 0; dayIndex < DAYS; dayIndex++) {
            boolean buyLunch = lunchBought != null && lunchBought[dayIndex];
            boolean buyDinner = dinnerBought != null && dinnerBought[dayIndex];
            List<Meal> lunchOptions = buyLunch ? bought : home;
            List<Meal> dinnerOptions = buyDinner ? bought : home;
            Day previous = dayIndex == 0 ? null : days.get(dayIndex - 1);
            Day day = chooseDay(lunchOptions, dinnerOptions, buyLunch, buyDinner,
                    dailyBudget, uses, previous, dayIndex, profile, start.plusDays(dayIndex));
            if (day.isAvailable()) {
                uses.put(day.lunch, usesOf(uses, day.lunch) + 1);
                uses.put(day.dinner, usesOf(uses, day.dinner) + 1);
            }
            days.add(day);
        }
        return new Plan(days, dailyBudget, maxCookingMinutes);
    }

    /** Restores saved choices and falls back to a fresh suggestion if a choice no longer fits. */
    public static Plan restore(int dailyBudget, int maxCookingMinutes,
                               boolean[] lunchBought, boolean[] dinnerBought,
                               String[] lunchMealIds, String[] dinnerMealIds) {
        return restore(dailyBudget, maxCookingMinutes, lunchBought, dinnerBought,
                lunchMealIds, dinnerMealIds, null, LocalDate.now());
    }

    static Plan restore(int dailyBudget, int maxCookingMinutes, boolean[] lunchBought,
                        boolean[] dinnerBought, String[] lunchMealIds, String[] dinnerMealIds,
                        UserProfile profile, LocalDate start) {
        Plan fallback = generate(dailyBudget, maxCookingMinutes, lunchBought, dinnerBought, profile, start);
        List<Day> restored = new ArrayList<>(DAYS);
        for (int dayIndex = 0; dayIndex < DAYS; dayIndex++) {
            Day day = fallback.days.get(dayIndex);
            Meal lunch = savedMeal(lunchMealIds, dayIndex);
            Meal dinner = savedMeal(dinnerMealIds, dayIndex);
            if (fitsMealSlot(lunch, day.lunchBought, maxCookingMinutes)
                    && fitsMealSlot(dinner, day.dinnerBought, maxCookingMinutes)
                    && lunch.price + dinner.price <= dailyBudget) {
                day = new Day(lunch, dinner, day.lunchBought, day.dinnerBought, day.minimumPrice, null);
            }
            restored.add(day);
        }
        return new Plan(restored, dailyBudget, maxCookingMinutes);
    }

    /** Keeps the other meal fixed and returns the original plan if no swap fits. */
    public static Plan swap(Plan plan, int dayIndex, boolean dinner) {
        Day day = plan.days.get(dayIndex);
        if (!day.isAvailable()) {
            return plan;
        }

        Meal current = dinner ? day.dinner : day.lunch;
        Meal other = dinner ? day.lunch : day.dinner;
        int currentIndex = CATALOG.indexOf(current);
        int remaining = plan.dailyBudget - other.price;
        int bestScore = Integer.MAX_VALUE;
        Meal best = null;
        for (int offset = 1; offset < CATALOG.size(); offset++) {
            Meal option = CATALOG.get((currentIndex + offset) % CATALOG.size());
            if (option == other || option.price > remaining
                    || !fitsMealSlot(option, current.bought, plan.maxCookingMinutes)) {
                continue;
            }

            int uses = 0;
            for (Day existing : plan.days) {
                if (existing.lunch == option || existing.dinner == option) {
                    uses++;
                }
            }
            int score = uses * 10 + (option.mainIngredient.equals(other.mainIngredient) ? 1 : 0);
            if (score < bestScore) {
                bestScore = score;
                best = option;
            }
        }
        if (best == null) {
            return plan;
        }

        List<Day> updated = new ArrayList<>(plan.days);
        updated.set(dayIndex, new Day(dinner ? other : best, dinner ? best : other,
                day.lunchBought, day.dinnerBought, day.minimumPrice, null));
        return new Plan(updated, plan.dailyBudget, plan.maxCookingMinutes);
    }

    private static Day chooseDay(List<Meal> lunchOptions, List<Meal> dinnerOptions,
                                 boolean buyLunch, boolean buyDinner, int budget,
                                 Map<Meal, Integer> uses, Day previous, int dayIndex,
                                 UserProfile profile, LocalDate date) {
        int maintenance = profile == null ? 0 : profile.maintenance();
        Meal bestLunch = null;
        Meal bestDinner = null;
        int bestScore = Integer.MAX_VALUE;
        int minimumPrice = Integer.MAX_VALUE;
        for (int lunchOffset = 0; lunchOffset < lunchOptions.size(); lunchOffset++) {
            Meal lunch = lunchOptions.get((lunchOffset + dayIndex * 3) % lunchOptions.size());
            for (int dinnerOffset = 0; dinnerOffset < dinnerOptions.size(); dinnerOffset++) {
                Meal dinner = dinnerOptions.get((dinnerOffset + dayIndex * 5 + 1) % dinnerOptions.size());
                int price = lunch.price + dinner.price;
                minimumPrice = Math.min(minimumPrice, price);
                if (price > budget) {
                    continue;
                }
                int score = (usesOf(uses, lunch) + usesOf(uses, dinner)) * 100;
                if (profile != null) {
                    score += profile.preference(lunch, dinner, date, maintenance);
                }
                if (previous != null) {
                    if (lunch == previous.lunch || lunch == previous.dinner) {
                        score += 25;
                    }
                    if (dinner == previous.lunch || dinner == previous.dinner) {
                        score += 25;
                    }
                }
                if (lunch.mainIngredient.equals(dinner.mainIngredient)) {
                    score += 15;
                }
                if (lunch == dinner) {
                    score += 100;
                }
                if (score < bestScore) {
                    bestScore = score;
                    bestLunch = lunch;
                    bestDinner = dinner;
                }
            }
        }
        UnavailableReason reason = null;
        if (minimumPrice == Integer.MAX_VALUE) {
            minimumPrice = 0;
            reason = UnavailableReason.COOKING_TIME;
        } else if (bestLunch == null) {
            reason = UnavailableReason.BUDGET;
        }
        return new Day(bestLunch, bestDinner, buyLunch, buyDinner, minimumPrice, reason);
    }

    private static Meal savedMeal(String[] ids, int dayIndex) {
        return ids == null || dayIndex >= ids.length ? null : findById(ids[dayIndex]);
    }

    private static boolean fitsMealSlot(Meal meal, boolean bought, int maxCookingMinutes) {
        return meal != null && meal.bought == bought && (bought || meal.minutes <= maxCookingMinutes);
    }

    private static int usesOf(Map<Meal, Integer> uses, Meal meal) {
        Integer count = uses.get(meal);
        return count == null ? 0 : count;
    }

    private static void checkSchedule(boolean[] schedule) {
        if (schedule != null && schedule.length != DAYS) {
            throw new IllegalArgumentException("Meal schedule must have seven days");
        }
    }

    private static boolean hasEveryWord(String text, String[] words) {
        for (String word : words) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private static String normalize(String text) {
        String decomposed = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return ACCENTS.matcher(decomposed).replaceAll("").replace('đ', 'd');
    }

    public enum UnavailableReason {
        COOKING_TIME, BUDGET
    }

    public static final class Plan {
        public final List<Day> days;
        public final int dailyBudget;
        public final int maxCookingMinutes;

        private Plan(List<Day> days, int dailyBudget, int maxCookingMinutes) {
            this.days = Collections.unmodifiableList(days);
            this.dailyBudget = dailyBudget;
            this.maxCookingMinutes = maxCookingMinutes;
        }
    }

    public static final class Day {
        public final Meal lunch;
        public final Meal dinner;
        public final boolean lunchBought;
        public final boolean dinnerBought;
        public final int minimumPrice;
        public final UnavailableReason unavailableReason;

        private Day(Meal lunch, Meal dinner, boolean lunchBought, boolean dinnerBought,
                    int minimumPrice, UnavailableReason unavailableReason) {
            this.lunch = lunch;
            this.dinner = dinner;
            this.lunchBought = lunchBought;
            this.dinnerBought = dinnerBought;
            this.minimumPrice = minimumPrice;
            this.unavailableReason = unavailableReason;
        }

        public boolean isAvailable() {
            return unavailableReason == null;
        }

        public int totalPrice() {
            return isAvailable() ? lunch.price + dinner.price : 0;
        }

        public int totalKcal() {
            return isAvailable() ? lunch.kcal + dinner.kcal : 0;
        }
    }

    public static final class Meal {
        public final String id;
        public final String name;
        public final String portion;
        public final String ingredients;
        public final int servings = 1;
        public final int price;
        public final int minutes;
        public final int kcal;
        public final int protein;
        public final int carbs;
        public final int fat;
        public final boolean bought;

        private final String mainIngredient;
        private final String searchName;
        private final String searchText;

        private Meal(String id, String name, boolean bought, int price, int minutes, int kcal,
                     int protein, int carbs, int fat, String portion, String ingredients,
                     String mainIngredient) {
            this.id = id;
            this.name = name;
            this.bought = bought;
            this.price = price;
            this.minutes = minutes;
            this.kcal = kcal;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
            this.portion = portion;
            this.ingredients = ingredients;
            this.mainIngredient = mainIngredient;
            this.searchName = normalize(name);
            this.searchText = searchName + " " + normalize(ingredients);
        }
    }
}
