package vn.smartmeal.app;

import static vn.smartmeal.app.Ui.*;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import vn.smartmeal.app.MealPlanner.Day;
import vn.smartmeal.app.MealPlanner.Meal;

/** Calendar and meal cards for the currently selected day. */
final class PlanScreen {
    private final MainActivity host;
    private final Ui ui;

    PlanScreen(MainActivity host, Ui ui) {
        this.host = host;
        this.ui = ui;
    }

    void show(LinearLayout content, MealPlanner.Plan plan, LocalDate weekStart, int selectedDay, UserProfile profile) {
        LocalDate date = weekStart.plusDays(selectedDay);
        LinearLayout heading = ui.row();
        TextView title = ui.serif("Thực đơn", 31, INK);
        ui.heading(title);
        ui.share(heading, title);
        String month = "Tháng " + date.getMonthValue() + ", " + date.getYear();
        if (profile != null) {
            String label = profile.trainingDay(date) ? UserProfile.SPORT[profile.sport] : UserProfile.GOALS[profile.goal];
            heading.addView(ui.badge(label, GREEN, SOFT));
        } else {
            heading.addView(ui.text(month, 14, MUTED, true));
        }
        ui.full(content, heading);
        ui.gap(content, 13);
        ui.full(content, calendar(weekStart, selectedDay));
        ui.gap(content, 14);
        LinearLayout pantry = ui.row();
        ui.action(pantry, SOFT, 18, 0, host::openPantry);
        ui.pad(pantry, 14, 10, 14, 10);
        ui.iconInto(pantry, Symbol.LEAF, GREEN, 22);
        ui.gap(pantry, 10);
        LinearLayout pantryLabel = ui.col();
        ui.full(pantryLabel, ui.text("Có gì trong tủ lạnh?", 15, DARK, true));
        ui.gap(pantryLabel, 3);
        ui.full(pantryLabel, ui.text("Tìm món từ nguyên liệu đang có", 12, MUTED, false));
        ui.share(pantry, pantryLabel);
        ui.iconInto(pantry, Symbol.ARROW, GREEN, 20);
        ui.full(content, pantry);
        ui.gap(content, 14);
        Day day = plan.days.get(selectedDay);
        if (day.isAvailable()) {
            ui.full(content, summary(day, plan));
            ui.gap(content, 18);
            LinearLayout current = ui.row();
            String dayName = date.equals(LocalDate.now()) ? "Hôm nay" :
                    date.format(DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("vi-VN")));
            ui.share(current, ui.text(dayName + " · " + date.getDayOfMonth() + "/" + date.getMonthValue(),
                    18, INK, true));
            current.addView(ui.text("2 bữa cho 1 người", 13, MUTED, false));
            ui.full(content, current);
            ui.gap(content, 10);
            ui.full(content, mealCard(day.lunch, false));
            ui.gap(content, 12);
            ui.full(content, mealCard(day.dinner, true));
        } else {
            LinearLayout notice = ui.card(GOLD);
            ui.full(notice, ui.text("Chưa có thực đơn phù hợp", 18, AMBER, true));
            ui.gap(notice, 7);
            String hint = day.unavailableReason == MealPlanner.UnavailableReason.BUDGET
                    ? "Hai bữa phù hợp rẻ nhất trong danh mục khoảng " + host.money(day.minimumPrice) + "."
                    : "Hãy tăng thời gian nấu hoặc đổi một bữa sang ăn ngoài.";
            ui.full(notice, ui.text(hint, 14, AMBER, false));
            ui.gap(notice, 9);
            ui.full(notice, ui.button("Chỉnh lại yêu cầu", GREEN, WHITE, host::openSettings));
            ui.full(content, notice);
        }
        if (profile == null) {
            ui.gap(content, 14);
            ui.full(content, ui.button("Thiết lập hồ sơ và mục tiêu", GREEN, SOFT, host::editProfile));
        }
        ui.gap(content, 14);
        LinearLayout shop = ui.row();
        ui.action(shop, SOFT, 18, 0, host::showShoppingList);
        ui.pad(shop, 10, 9, 15, 9);
        shop.addView(ui.photo(R.drawable.market_basket, 12), ui.dp(44), ui.dp(44));
        ui.gap(shop, 12);
        ui.share(shop, ui.text("Danh sách đi chợ", 16, DARK, true));
        ui.iconInto(shop, Symbol.ARROW, GREEN, 22);
        ui.full(content, shop);
        ui.gap(content, 12);
        ui.full(content, ui.text("Giá và calo ước tính theo khẩu phần mẫu.", 12, MUTED, false));
    }

    private View calendar(LocalDate start, int selectedDay) {
        int gap = host.getResources().getConfiguration().screenWidthDp < 360 ? 3 : 5;
        LinearLayout tabs = ui.row();
        for (int i = 0; i < MealPlanner.DAYS; i++) {
            int index = i;
            LocalDate date = start.plusDays(i);
            boolean selected = i == selectedDay;
            LinearLayout tab = ui.col();
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(ui.dp(62));
            int color = selected ? WHITE : INK;
            ui.action(tab, selected ? GREEN : WHITE, 16, selected ? 0 : BORDER, () -> host.chooseDay(index));
            TextView weekday = ui.text(host.weekday(date), 11, selected ? WHITE : MUTED, true);
            weekday.setGravity(Gravity.CENTER);
            tab.addView(weekday);
            ui.gap(tab, 5);
            TextView number = ui.text(String.valueOf(date.getDayOfMonth()), 17, color, true);
            number.setGravity(Gravity.CENTER);
            tab.addView(number);
            tab.setContentDescription(host.dayLabel(date));
            tab.setSelected(selected);
            if (i > 0) {
                ui.gap(tabs, gap);
            }
            ui.share(tabs, tab);
        }
        return tabs;
    }

    private View summary(Day day, MealPlanner.Plan plan) {
        boolean compact = host.isCompactLayout();
        LinearLayout panel = ui.card(DARK);
        ui.pad(panel, 17, 15, 17, 15);
        String budgetText = host.money(day.totalPrice()) + " / " + host.money(plan.dailyBudget);
        if (compact) {
            ui.full(panel, ui.text("Chi phí dự kiến", 13, SOFT, false));
            ui.gap(panel, 4);
            ui.full(panel, ui.text(budgetText, 15, WHITE, true));
        } else {
            LinearLayout cost = ui.row();
            ui.share(cost, ui.text("Chi phí dự kiến", 13, SOFT, false));
            cost.addView(ui.text(budgetText, 15, WHITE, true));
            ui.full(panel, cost);
        }
        ui.gap(panel, 10);
        LinearLayout track = ui.row();
        track.setBackground(ui.surface(0xFF3A6657, 5, 0));
        track.setWeightSum(plan.dailyBudget);
        View used = new View(host);
        used.setBackground(ui.surface(0xFFCBEC83, 5, 0));
        track.addView(used, new LinearLayout.LayoutParams(0, ui.dp(6), day.totalPrice()));
        ui.full(panel, track);
        ui.gap(panel, 12);
        if (compact) {
            LinearLayout kcalRow = ui.row();
            ui.iconInto(kcalRow, Symbol.FIRE, 0xFFFFD791, 17);
            ui.gap(kcalRow, 5);
            ui.share(kcalRow, ui.text("~" + day.totalKcal() + " kcal", 14, WHITE, true));
            ui.full(panel, kcalRow);
            ui.gap(panel, 6);
            LinearLayout timeRow = ui.row();
            ui.iconInto(timeRow, Symbol.CLOCK, 0xFFCBEC83, 17);
            ui.gap(timeRow, 5);
            ui.share(timeRow, ui.text("Tối đa " + plan.maxCookingMinutes + " phút/món", 13, WHITE, true));
            ui.full(panel, timeRow);
        } else {
            LinearLayout metrics = ui.row();
            ui.iconInto(metrics, Symbol.FIRE, 0xFFFFD791, 17);
            ui.gap(metrics, 5);
            ui.share(metrics, ui.text("~" + day.totalKcal() + " kcal", 14, WHITE, true));
            ui.iconInto(metrics, Symbol.CLOCK, 0xFFCBEC83, 17);
            ui.gap(metrics, 5);
            metrics.addView(ui.text("Tối đa " + plan.maxCookingMinutes + " phút/món", 13, WHITE, true));
            ui.full(panel, metrics);
        }
        return panel;
    }

    private View mealCard(Meal meal, boolean dinner) {
        LinearLayout card = ui.card(WHITE);
        ui.pad(card, 10, 10, 10, 4);
        LinearLayout top = ui.row();
        ui.action(top, WHITE, 14, 0, () -> host.openRecipe(meal, dinner));
        top.addView(ui.dishPhoto(meal, 14), ui.dp(104), ui.dp(110));
        ui.gap(top, 12);
        LinearLayout info = ui.col();
        LinearLayout type = ui.row();
        type.addView(ui.badge(dinner ? "Bữa tối" : "Bữa trưa", dinner ? AMBER : GREEN,
                dinner ? GOLD : SOFT));
        ui.gap(type, 7);
        ui.share(type, ui.text(meal.bought ? "Ăn ngoài" : "Tự nấu · " + meal.minutes + " phút", 12, MUTED, false));
        ui.full(info, type);
        ui.gap(info, 6);
        ui.full(info, ui.text(meal.name, 18, INK, true));
        ui.gap(info, 6);
        ui.full(info, ui.text(host.money(meal.price) + "  ·  " + meal.kcal + " kcal", 13, MUTED, false));
        ui.share(top, info);
        ui.full(card, top);
        ui.gap(card, 8);
        View rule = new View(host);
        rule.setBackgroundColor(BORDER);
        card.addView(rule, -1, ui.dp(0.6f));
        LinearLayout actions = ui.row();
        TextView details = ui.button("Cách làm", GREEN, WHITE, () -> host.openRecipe(meal, dinner));
        ui.pad(details, 2, 6, 2, 6);
        ui.share(actions, details);
        LinearLayout swap = ui.row();
        swap.setMinimumHeight(ui.dp(48));
        swap.setGravity(Gravity.CENTER);
        ui.action(swap, WHITE, 12, 0, () -> host.swap(dinner));
        ui.iconInto(swap, Symbol.SWAP, GREEN, 16);
        ui.gap(swap, 4);
        swap.addView(ui.text("Đổi món", 13, GREEN, true));
        ui.share(actions, swap);
        TextView log = ui.button("Ghi món", GREEN, SOFT, () -> host.logPlannedMeal(meal, dinner));
        ui.pad(log, 6, 5, 6, 5);
        log.setMinHeight(ui.dp(48));
        ui.gap(actions, 6);
        ui.share(actions, log);
        ui.full(card, actions);
        return card;
    }
}
