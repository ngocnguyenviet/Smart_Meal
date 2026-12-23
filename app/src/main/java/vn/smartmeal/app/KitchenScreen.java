package vn.smartmeal.app;

import static vn.smartmeal.app.Ui.*;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.smartmeal.app.MealPlanner.Day;
import vn.smartmeal.app.MealPlanner.Meal;
import vn.smartmeal.app.Recipes.Ingredient;

/** Recipe servings and shopping selections are independent of the user's meal log. */
final class KitchenScreen {
    private final MainActivity host;
    private final Ui ui;
    private final Pantry pantry;
    private final SelectionState selection = new SelectionState();
    private final Set<Integer> completed = new HashSet<>();
    private int portions = 1;
    private Meal recipeMeal;
    private boolean dinner;
    private List<Ingredient> ingredients = new ArrayList<>();
    private TextView buy;

    KitchenScreen(MainActivity host, Ui ui, Pantry pantry) {
        this.host = host;
        this.ui = ui;
        this.pantry = pantry;
    }

    void openRecipe(Meal meal, boolean isDinner, int servings) {
        recipeMeal = meal;
        dinner = isDinner;
        portions = servings;
        selection.openRecipe();
        completed.clear();
    }

    void openList() {
        selection.openList();
    }

    void saveState(Bundle state) {
        state.putString("recipe_id", recipeMeal == null ? null : recipeMeal.id);
        state.putBoolean("recipe_dinner", dinner);
        state.putInt("recipe_portions", portions);
        selection.saveState(state);
        state.putIntegerArrayList("recipe_completed", new ArrayList<>(completed));
    }

    void restoreState(Bundle state) {
        recipeMeal = MealPlanner.findById(state.getString("recipe_id"));
        dinner = state.getBoolean("recipe_dinner");
        portions = state.getInt("recipe_portions", 1);
        selection.restoreState(state);
        completed.clear();
        ArrayList<Integer> restoredCompleted = state.getIntegerArrayList("recipe_completed");
        if (restoredCompleted != null) {
            completed.addAll(restoredCompleted);
        }
    }

    void showRecipe(LinearLayout content, boolean fromPantry) {
        selection.setShowingList(false);
        Meal meal = recipeMeal;
        Recipes.Recipe recipe = Recipes.forMeal(meal);
        content.addView(ui.dishPhoto(meal, 23), -1, ui.dp(216));
        ui.gap(content, 15);
        LinearLayout facts = ui.row();
        String mealLabel = fromPantry ? "Tự nấu" : dinner ? "Bữa tối" : "Bữa trưa";
        facts.addView(ui.badge(mealLabel, dinner ? AMBER : GREEN,
                dinner ? GOLD : SOFT));
        ui.gap(facts, 12);
        ui.iconInto(facts, Symbol.CLOCK, MUTED, 16);
        ui.gap(facts, 4);
        facts.addView(ui.text(recipe.minutes + " phút", 13, MUTED, true));
        ui.gap(facts, 14);
        ui.iconInto(facts, Symbol.FIRE, AMBER, 16);
        ui.gap(facts, 4);
        ui.share(facts, ui.text("~" + meal.kcal + " kcal/phần", 13, MUTED, true));
        ui.full(content, facts);
        ui.gap(content, 10);
        TextView title = ui.serif(meal.name, 28, INK);
        ui.heading(title);
        ui.full(content, title);
        ui.gap(content, 6);
        ui.full(content, ui.text(meal.portion + "  ·  " + host.money(meal.price) + "/phần", 14, MUTED, false));
        if (meal.bought) {
            ui.gap(content, 8);
            ui.full(content, ui.text("Bữa ăn ngoài · Giá mua tham khảo. Dưới đây là cách tự làm tại nhà.",
                    13, AMBER, true));
        } else if (recipe.ingredients.get(0).name.equals("Gạo")) {
            ui.gap(content, 8);
            ui.full(content, ui.text("Thời gian chế biến tính khi đã có cơm chín.", 13, MUTED, false));
        }
        ui.gap(content, 17);

        LinearLayout actions = ui.row();
        ui.share(actions, ui.button("Xem cách làm", GREEN, SOFT, host::scrollToSteps));
        ui.gap(actions, 9);
        ui.share(actions, ui.button("Ghi món", GREEN, WHITE, () -> host.logPlannedMeal(meal, dinner)));
        ui.full(content, actions);
        ui.gap(content, 20);

        LinearLayout header = ui.row();
        ui.share(header, ui.text("Nguyên liệu", 19, INK, true));
        header.addView(portionControl(-1));
        TextView count = ui.text(portions + " phần", 15, INK, true);
        count.setGravity(Gravity.CENTER);
        count.setMinWidth(ui.dp(66));
        header.addView(count, -2, -2);
        header.addView(portionControl(1));
        ui.full(content, header);
        List<Ingredient> recipeAmounts = new ArrayList<>();
        for (Ingredient item : recipe.ingredients) {
            recipeAmounts.add(new Ingredient(item.name, item.amount * portions, item.unit));
        }
        recipeAmounts(content, recipeAmounts);
        ingredients = pantry.missing(recipeAmounts);
        ui.gap(content, 14);
        ui.full(content, ui.text("Còn thiếu để nấu", 17, INK, true));
        ingredientChecklist(content, false);
        ui.gap(content, 19);

        LinearLayout steps = ui.col();
        steps.setId(R.id.cooking_steps);
        ui.full(steps, ui.text("Cách làm", 20, INK, true));
        ui.gap(steps, 6);
        ui.full(steps, ui.text("Chạm vào từng bước khi làm xong.", 13, MUTED, false));
        for (int i = 0; i < recipe.steps.size(); i++) {
            int step = i;
            LinearLayout row = ui.row();
            row.setGravity(Gravity.TOP);
            boolean done = completed.contains(step);
            ui.pad(row, 13, 14, 13, 14);
            ui.action(row, done ? SOFT : WHITE, 16, done ? 0 : BORDER, () -> {
                if (!completed.add(step)) {
                    completed.remove(step);
                }
                host.refresh();
            });
            TextView number = ui.text(done ? "✓" : String.valueOf(step + 1), 15, WHITE, true);
            number.setGravity(Gravity.CENTER);
            number.setBackground(ui.surface(GREEN, 16, 0));
            row.addView(number, ui.dp(30), ui.dp(30));
            ui.gap(row, 12);
            TextView body = ui.text(recipe.step(step, portions), 15, done ? GREEN : INK, false);
            body.setIncludeFontPadding(true);
            body.setLineSpacing(ui.dp(3), 1);
            row.setBaselineAligned(false);
            ui.share(row, body);
            ui.gap(steps, 10);
            ui.full(steps, row);
        }
        ui.full(content, steps);
        if (completed.size() == recipe.steps.size()) {
            ui.gap(content, 14);
            ui.full(content, ui.button("Ghi vào nhật ký", GREEN, SOFT, () -> host.logPlannedMeal(meal, dinner)));
        }
    }

    private void recipeAmounts(LinearLayout content, List<Ingredient> totals) {
        ui.gap(content, 6);
        LinearLayout list = ui.card(WHITE);
        for (Ingredient item : totals) {
            LinearLayout row = ui.row();
            ui.pad(row, 0, 4, 0, 4);
            ui.share(row, ui.text(item.name, 14, INK, false));
            row.addView(ui.text(item.amount + " " + item.unit, 14, DARK, true));
            ui.full(list, row);
        }
        ui.full(content, list);
    }

    private View portionControl(int delta) {
        TextView button = ui.button(delta < 0 ? "−" : "+", GREEN, SOFT, () -> {
            portions += delta;
            host.refresh();
        });
        button.setContentDescription(delta < 0 ? "Giảm số phần nấu" : "Tăng số phần nấu");
        button.setMinWidth(ui.dp(48));
        button.setTextSize(18);
        button.setEnabled(delta < 0 ? portions > 1 : portions < 8);
        button.setAlpha(button.isEnabled() ? 1f : 0.45f);
        return button;
    }

    void showList(LinearLayout content, MealPlanner.Plan plan, int selectedDay, String dateLabel) {
        selection.setShowingList(true);
        boolean entireWeek = selection.entireWeek();
        ui.full(content, ui.serif("Danh sách đi chợ", 27, INK));
        ui.gap(content, 12);
        LinearLayout dates = ui.row();
        ui.share(dates, ui.button(dateLabel, entireWeek ? GREEN : WHITE, entireWeek ? SOFT : GREEN,
                () -> changeRange(false)));
        ui.gap(dates, 7);
        ui.share(dates, ui.button("Cả tuần", entireWeek ? WHITE : GREEN, entireWeek ? GREEN : SOFT,
                () -> changeRange(true)));
        ui.full(content, dates);
        ui.gap(content, 12);
        ui.full(content, ui.button("Có gì trong tủ lạnh?", GREEN, SOFT, host::openPantry));
        ui.gap(content, 14);

        List<Ingredient> totals = new ArrayList<>();
        int meals = 0;
        for (int i = 0; i < plan.days.size(); i++) {
            Day day = plan.days.get(i);
            if ((!entireWeek && i != selectedDay) || !day.isAvailable()) {
                continue;
            }
            for (Meal meal : new Meal[] { day.lunch, day.dinner }) {
                if (meal.bought) {
                    continue;
                }
                meals++;
                totals.addAll(Recipes.forMeal(meal).ingredients);
            }
        }
        ingredients = pantry.missing(totals);
        if (meals == 0) {
            ui.full(content, ui.text("Chưa có bữa tự nấu trong khoảng này.", 16, INK, true));
            ui.gap(content, 10);
            ui.full(content, ui.button("Tuỳ chỉnh lịch ăn", GREEN, SOFT, host::openSettings));
            return;
        }
        ui.full(content, ui.text(meals + " bữa tự nấu  ·  Cần mua " + ingredients.size() + " loại", 17, INK, true));
        ingredientChecklist(content, true);
    }

    private void changeRange(boolean weekly) {
        if (selection.changeRange(weekly)) {
            host.render();
        }
    }

    private void ingredientChecklist(LinearLayout content, boolean showStoreLink) {
        ui.gap(content, 6);
        if (ingredients.isEmpty()) {
            ui.full(content, ui.text("Tủ lạnh đã đủ nguyên liệu cho lựa chọn này.", 14, GREEN, true));
            return;
        }
        String hint = pantry.stock().isEmpty() ? "Chọn những món cần mua." :
                "Số lượng bên dưới đã trừ phần có trong tủ lạnh.";
        ui.full(content, ui.text(hint, 13, MUTED, false));
        ui.gap(content, 10);
        LinearLayout list = ui.card(WHITE);
        ui.pad(list, 10, 4, 15, 4);
        for (Ingredient item : ingredients) {
            LinearLayout row = ui.row();
            CheckBox check = new CheckBox(host);
            check.setText(item.name);
            check.setTextColor(INK);
            check.setTextSize(15);
            check.setMinHeight(ui.dp(48));
            check.setChecked(selection.isSelected(item));
            check.setOnCheckedChangeListener((view, selected) -> {
                selection.setSelected(item, selected);
                updateBuyButton();
            });
            ui.share(row, check);
            row.addView(ui.text(item.amount + " " + item.unit, 14, GREEN, true));
            row.setOnClickListener(view -> check.toggle());
            ui.full(list, row);
        }
        ui.full(content, list);
        ui.gap(content, 10);
        LinearLayout share = ui.row();
        ui.share(share, ui.button("Sao chép", GREEN, SOFT, () -> exportList(false)));
        ui.gap(share, 8);
        ui.share(share, ui.button("Chia sẻ danh sách", GREEN, SOFT, () -> exportList(true)));
        ui.full(content, share);
        if (showStoreLink) {
            ui.gap(content, 8);
            ui.full(content, ui.button("Mở WinMart ↗", GREEN, WHITE, host::openWinMart));
            ui.gap(content, 6);
            ui.full(content, ui.text("Bạn tự chọn hàng trên trang WinMart. Danh sách và giỏ mẫu chỉ lưu trên máy.",
                    13, MUTED, false));
        }
    }

    private List<Ingredient> selectedIngredients() {
        return selection.selectedFrom(ingredients);
    }

    private void exportList(boolean share) {
        List<Ingredient> selection = selectedIngredients();
        if (selection.isEmpty()) {
            host.message("Hãy chọn nguyên liệu cần mua.");
            return;
        }
        StringBuilder text = new StringBuilder("Danh sách đi chợ");
        for (Ingredient item : selection) {
            text.append("\n• ").append(item.name).append(" — ").append(item.amount).append(" ").append(item.unit);
        }
        if (share) {
            Intent intent = new Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text.toString());
            try {
                host.startActivity(Intent.createChooser(intent, "Chia sẻ danh sách đi chợ"));
            } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException unavailable) {
                boolean copied = host.copyToClipboard("SmartMeal", text);
                host.message(copied ? "Không mở được chia sẻ. Đã sao chép danh sách."
                        : "Không mở được ứng dụng chia sẻ.");
            }
            return;
        }
        boolean copied = host.copyToClipboard("SmartMeal", text);
        host.message(copied ? "Đã sao chép danh sách" : "Không thể sao chép danh sách.");
    }

    View footer() {
        LinearLayout footer = ui.col();
        footer.setBackgroundColor(WHITE);
        ui.pad(footer, 18, 10, 18, 12);
        footer.setElevation(ui.dp(6));
        if (ingredients.isEmpty()) {
            ui.full(footer, ui.button("Xem cửa hàng", WHITE, GREEN, host::openStore));
        } else {
            buy = ui.button("", WHITE, GREEN, () -> host.addToCart(selectedIngredients()));
            updateBuyButton();
            ui.full(footer, buy);
        }
        return footer;
    }

    private void updateBuyButton() {
        int count = selectedIngredients().size();
        buy.setText(host.getResources().getQuantityString(R.plurals.add_selected, count, count));
        buy.setEnabled(count > 0);
        buy.setAlpha(count > 0 ? 1 : 0.5f);
    }

    static final class SelectionState {
        private final Set<String> listExcluded = new HashSet<>();
        private final Set<String> recipeExcluded = new HashSet<>();
        private boolean entireWeek;
        private boolean showingList;

        static String key(Ingredient item) {
            return item.name + "|" + item.unit;
        }

        void openList() {
            entireWeek = false;
            showingList = true;
            listExcluded.clear();
        }

        void openRecipe() {
            showingList = false;
            recipeExcluded.clear();
        }

        void setShowingList(boolean list) {
            showingList = list;
        }

        boolean entireWeek() {
            return entireWeek;
        }

        boolean changeRange(boolean weekly) {
            if (weekly == entireWeek) {
                return false;
            }
            entireWeek = weekly;
            listExcluded.clear();
            return true;
        }

        boolean isSelected(Ingredient item) {
            return !activeExcluded().contains(key(item));
        }

        void setSelected(Ingredient item, boolean selected) {
            String key = key(item);
            Set<String> target = activeExcluded();
            if (selected) {
                target.remove(key);
            } else {
                target.add(key);
            }
        }

        List<Ingredient> selectedFrom(List<Ingredient> items) {
            Set<String> current = activeExcluded();
            List<Ingredient> selected = new ArrayList<>();
            for (Ingredient item : items) {
                if (!current.contains(key(item))) {
                    selected.add(item);
                }
            }
            return selected;
        }

        void saveState(Bundle state) {
            state.putBoolean("list_week", entireWeek);
            state.putBoolean("kitchen_showing_list", showingList);
            state.putStringArrayList("list_excluded", new ArrayList<>(listExcluded));
            state.putStringArrayList("recipe_excluded", new ArrayList<>(recipeExcluded));
        }

        void restoreState(Bundle state) {
            entireWeek = state.getBoolean("list_week");
            showingList = state.getBoolean("kitchen_showing_list");
            listExcluded.clear();
            ArrayList<String> restoredList = state.getStringArrayList("list_excluded");
            if (restoredList != null) {
                listExcluded.addAll(restoredList);
            }
            recipeExcluded.clear();
            ArrayList<String> restoredRecipe = state.getStringArrayList("recipe_excluded");
            if (restoredRecipe != null) {
                recipeExcluded.addAll(restoredRecipe);
            }
        }

        private Set<String> activeExcluded() {
            return showingList ? listExcluded : recipeExcluded;
        }
    }
}
