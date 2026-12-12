package vn.smartmeal.app;

import static vn.smartmeal.app.AccountScreen.EDGE;
import static vn.smartmeal.app.AccountScreen.LIME;
import static vn.smartmeal.app.AccountScreen.NIGHT;
import static vn.smartmeal.app.AccountScreen.PANEL;
import static vn.smartmeal.app.AccountScreen.SECONDARY;
import static vn.smartmeal.app.Ui.BACK;
import static vn.smartmeal.app.Ui.BORDER;
import static vn.smartmeal.app.Ui.GREEN;
import static vn.smartmeal.app.Ui.INK;
import static vn.smartmeal.app.Ui.MUTED;
import static vn.smartmeal.app.Ui.SOFT;
import static vn.smartmeal.app.Ui.WHITE;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.time.LocalDate;

final class ProfileSummary {
    private static final int CORAL = 0xFFF69683;
    private static final int AMBER = 0xFFF4C16D;
    private static final int EMERALD = 0xFF6CD8AA;
    private static final int PLOT_HEIGHT = 116;

    private final MainActivity host;
    private final Ui ui;
    private final NumberFormat numbers = NumberFormat.getIntegerInstance(UserProfile.VI);

    ProfileSummary(MainActivity host, Ui ui) {
        this.host = host;
        this.ui = ui;
    }

    void show(LinearLayout content, UserProfile profile, Accounts.Account account,
              MealPlanner.Plan plan, LocalDate weekStart, boolean onboarding) {
        if (!onboarding) {
            ui.full(content, heading("Hồ sơ", 32, INK, true));
            ui.gap(content, 12);
            ui.full(content, accountCard(account));
            ui.gap(content, 12);
            if (profile != null) {
                ui.full(content, ui.button("Chỉnh sửa hồ sơ", WHITE, GREEN, host::editProfile));
                ui.gap(content, 12);
            }
        }

        if (profile != null) {
            ui.full(content, maintenanceCard(profile, onboarding));
            ui.gap(content, 12);
            ui.full(content, macroCard(plan, weekStart));
            ui.gap(content, 12);
            ui.full(content, preferencesCard(profile, onboarding));
        } else if (!onboarding) {
            LinearLayout setup = ui.card(WHITE);
            ui.full(setup, heading("Lên thực đơn theo bạn", 20, INK, false));
            ui.gap(setup, 7);
            ui.full(setup, ui.text("Thêm mục tiêu và thói quen ăn uống để nhận gợi ý phù hợp hơn.", 14, MUTED, false));
            ui.full(content, setup);
        }

        if (!onboarding) {
            ui.gap(content, 12);
            if (profile == null) {
                ui.full(content, ui.button("Thiết lập hồ sơ", WHITE, GREEN, host::editProfile));
                ui.gap(content, 8);
            }
            ui.full(content, ui.button("Xem SmartMeal Plus", GREEN, SOFT, host::openPlus));
            ui.gap(content, 5);
            ui.full(content, ui.button(account == null ? "Đăng nhập" : "Đăng xuất",
                    GREEN, BACK, host::endSession));
        }
    }

    private View accountCard(Accounts.Account account) {
        LinearLayout card = ui.row();
        ui.pad(card, 15, 14, 15, 14);
        card.setBackground(ui.surface(WHITE, 19, BORDER));
        FrameLayout mark = new FrameLayout(host);
        mark.setBackground(ui.surface(SOFT, 14, 0));
        mark.addView(ui.icon(Ui.Symbol.PERSON, GREEN), new FrameLayout.LayoutParams(
                ui.dp(23), ui.dp(23), Gravity.CENTER));
        card.addView(mark, ui.dp(45), ui.dp(45));
        ui.gap(card, 12);
        LinearLayout details = ui.col();
        ui.full(details, ui.text(account == null ? "Đang dùng với tư cách khách" : account.displayName, 17, INK, true));
        ui.gap(details, 4);
        ui.full(details, ui.text(account == null ? "Hồ sơ khách được lưu riêng trên máy này." : account.email,
                13, MUTED, false));
        ui.share(card, details);
        return card;
    }

    private View maintenanceCard(UserProfile profile, boolean dark) {
        LinearLayout card = summaryCard(dark);
        int primary = dark ? WHITE : INK;
        int secondary = dark ? SECONDARY : MUTED;
        int kcal = profile.maintenance();
        ui.full(card, heading("Năng lượng duy trì", 18, primary, false));
        ui.gap(card, 8);
        if (kcal > 0) {
            ui.full(card, ui.text("≈ " + numbers.format(kcal) + " kcal/ngày", 30, dark ? LIME : GREEN, true));
            ui.gap(card, 8);
            ui.full(card, ui.text("Ước tính năng lượng để giữ cân. Mục tiêu cân nặng do bạn chọn.", 14, secondary, false));
        } else {
            String unavailable;
            if (!profile.estimate) {
                unavailable = "Bạn đã tắt ước tính trong hồ sơ.";
            } else if (profile.age() < 19) {
                unavailable = "Ứng dụng chỉ tính năng lượng duy trì cho người từ 19 tuổi.";
            } else {
                unavailable = "Cần thông tin giới tính để dùng công thức ước tính.";
            }
            ui.full(card, ui.text(unavailable, 14, secondary, false));
        }
        ui.gap(card, 8);
        ui.full(card, ui.text("Công thức dành cho người từ 19 tuổi. Hãy bỏ qua ước tính khi mang thai, "
                + "cho con bú hoặc ăn theo chỉ định y tế.", 12, secondary, false));
        return card;
    }

    private View preferencesCard(UserProfile profile, boolean dark) {
        LinearLayout card = summaryCard(dark);
        int primary = dark ? WHITE : INK;
        ui.full(card, heading("Thông tin thực đơn", 19, primary, false));
        preference(card, Ui.Symbol.TARGET, "Mục tiêu", UserProfile.GOALS[profile.goal]
                + " · " + UserProfile.kg(profile.target), dark);
        String exercise = UserProfile.FREQUENCY[profile.frequency] + (profile.frequency > 0 ? "/tuần" : "");
        preference(card, Ui.Symbol.ACTIVITY, "Vận động", UserProfile.ACTIVITY[profile.activity] + " · " + exercise, dark);
        preference(card, Ui.Symbol.LEAF, "Ăn uống", UserProfile.DIETS[profile.diet] + " · "
                + UserProfile.PROTEIN[profile.protein], dark);
        preference(card, Ui.Symbol.PERSON, "Thông tin cá nhân", profile.age() + " tuổi · "
                + UserProfile.SEX[profile.sex], dark);
        String measurements = profile.height + " cm · " + UserProfile.kg(profile.weight);
        if (profile.waist > 0) measurements += " · Eo " + profile.waist + " cm";
        if (profile.fat > 0) measurements += " · Mỡ " + UserProfile.FAT[profile.fat];
        preference(card, Ui.Symbol.RULER, "Số đo hiện tại", measurements, dark);
        StringBuilder schedule = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((profile.activeDays & (1 << i)) == 0) continue;
            if (schedule.length() > 0) schedule.append(", ");
            schedule.append(i == 6 ? "CN" : "T" + (i + 2));
        }
        preference(card, Ui.Symbol.PLAN, "Lịch tập", UserProfile.SPORT[profile.sport] + " · "
                + (schedule.length() > 0 ? schedule.toString() : "Phân bổ đều"), dark);
        return card;
    }

    private void preference(LinearLayout card, Ui.Symbol icon, String label, String value, boolean dark) {
        ui.gap(card, 12);
        LinearLayout row = ui.row();
        ui.iconInto(row, icon, dark ? LIME : GREEN, 21);
        ui.gap(row, 10);
        LinearLayout copy = ui.col();
        ui.full(copy, ui.text(label, 12, dark ? SECONDARY : MUTED, false));
        ui.gap(copy, 4);
        ui.full(copy, ui.text(value, 15, dark ? WHITE : INK, true));
        ui.share(row, copy);
        ui.full(card, row);
    }

    private LinearLayout summaryCard(boolean dark) {
        LinearLayout card = ui.card(dark ? PANEL : WHITE);
        if (dark) {
            card.setBackground(ui.surface(PANEL, 19, EDGE));
        }
        return card;
    }

    private View macroCard(MealPlanner.Plan plan, LocalDate weekStart) {
        LinearLayout card = ui.card(NIGHT);
        card.setBackground(ui.surface(NIGHT, 19, EDGE));
        ui.full(card, heading("Dinh dưỡng 7 ngày", 21, WHITE, false));
        ui.gap(card, 6);
        ui.full(card, ui.text("Ước tính cho bữa trưa và tối trong thực đơn.", 13, SECONDARY, false));
        ui.gap(card, 12);
        if (plan == null || weekStart == null) {
            ui.full(card, ui.text("Dữ liệu sẽ hiện sau khi có thực đơn.", 14, SECONDARY, false));
            return card;
        }

        int maxGrams = 0;
        boolean missing = false;
        for (MealPlanner.Day day : plan.days) {
            if (day.isAvailable()) {
                maxGrams = Math.max(maxGrams, grams(day));
            } else {
                missing = true;
            }
        }
        if (maxGrams == 0) {
            ui.full(card, ui.text("Chưa có bữa phù hợp trong tuần này.", 14, SECONDARY, false));
            return card;
        }

        LinearLayout key = ui.row();
        key.setGravity(Gravity.TOP);
        legend(key, "Đạm", CORAL);
        legend(key, "Chất béo", AMBER);
        legend(key, "Carb", EMERALD);
        ui.full(card, key);
        ui.gap(card, 7);
        ui.full(card, ui.text("Chiều cao cột theo gam · Số phía trên theo kcal", 12, SECONDARY, false));
        ui.gap(card, 7);
        ui.full(card, macroPlot(plan, weekStart, ((maxGrams + 49) / 50) * 50));
        if (missing) {
            ui.gap(card, 6);
            ui.full(card, ui.text("— Ngày chưa có thực đơn", 12, SECONDARY, false));
        }
        return card;
    }

    private void legend(LinearLayout key, String name, int tint) {
        LinearLayout entry = ui.row();
        View dot = new View(host);
        dot.setBackground(ui.surface(tint, 4, 0));
        entry.addView(dot, ui.dp(8), ui.dp(8));
        ui.gap(entry, 5);
        ui.share(entry, ui.text(name, 12, WHITE, false));
        ui.share(key, entry);
    }

    private View macroPlot(MealPlanner.Plan plan, LocalDate weekStart, int scale) {
        HorizontalScrollView scroller = new HorizontalScrollView(host);
        scroller.setFillViewport(true);
        scroller.setHorizontalScrollBarEnabled(false);
        float fontScale = host.getResources().getConfiguration().fontScale;
        LinearLayout plotRow = ui.row();
        plotRow.setGravity(Gravity.TOP);
        plotRow.setMinimumWidth(ui.dp(294 * Math.max(1f, fontScale)));
        scroller.addView(plotRow, new HorizontalScrollView.LayoutParams(-1, -2));
        FrameLayout axis = new FrameLayout(host);
        axis.setMinimumHeight(ui.dp(PLOT_HEIGHT + 38));
        axis.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        for (int level = 0; level <= 2; level++) {
            TextView label = ui.text(numbers.format(level * scale / 2) + " g", 10, SECONDARY, false);
            FrameLayout.LayoutParams anchor = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
            anchor.bottomMargin = ui.dp(level * PLOT_HEIGHT / 2f);
            axis.addView(label, anchor);
        }
        plotRow.addView(axis, ui.dp(30 * Math.max(1f, fontScale)), -2);
        ui.gap(plotRow, 6);
        LinearLayout plot = ui.col();
        ui.share(plotRow, plot);

        FrameLayout area = new FrameLayout(host);
        for (int level = 0; level <= 4; level++) {
            View line = new View(host);
            line.setBackgroundColor(EDGE);
            FrameLayout.LayoutParams rule = new FrameLayout.LayoutParams(-1, ui.dp(1), Gravity.BOTTOM);
            rule.bottomMargin = ui.dp(level * PLOT_HEIGHT / 4f);
            area.addView(line, rule);
        }

        LinearLayout bars = ui.row();
        LinearLayout days = ui.row();
        for (int index = 0; index < plan.days.size(); index++) {
            String day = host.weekday(weekStart.plusDays(index));
            ui.share(bars, column(day, plan.days.get(index), scale));
            TextView caption = ui.text(day, 11, SECONDARY, true);
            caption.setGravity(Gravity.CENTER);
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            ui.share(days, caption);
        }
        area.addView(bars, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        ui.full(plot, area);
        ui.gap(plot, 7);
        ui.full(plot, days);
        return scroller;
    }

    private View column(String name, MealPlanner.Day day, int scale) {
        FrameLayout slot = new FrameLayout(host);
        slot.setMinimumHeight(ui.dp(PLOT_HEIGHT + 38));
        slot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        slot.setFocusable(true);
        LinearLayout values = ui.col();
        values.setGravity(Gravity.CENTER_HORIZONTAL);
        values.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        slot.addView(values, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        if (!day.isAvailable()) {
            values.addView(ui.text("—", 12, SECONDARY, true));
            ui.gap(values, 7);
            slot.setContentDescription(name + ", chưa có thực đơn");
            return slot;
        }

        int protein = day.lunch.protein + day.dinner.protein;
        int fat = day.lunch.fat + day.dinner.fat;
        int carbs = day.lunch.carbs + day.dinner.carbs;
        String kcal = numbers.format(day.totalKcal());
        values.addView(ui.text(kcal, 11, WHITE, true));
        ui.gap(values, 5);

        LinearLayout bar = ui.col();
        bar.setBackground(ui.surface(PANEL, 6, 0));
        bar.setClipToOutline(true);
        segment(bar, EMERALD, carbs);
        segment(bar, AMBER, fat);
        segment(bar, CORAL, protein);
        float height = PLOT_HEIGHT * (float) (protein + fat + carbs) / scale;
        values.addView(bar, ui.dp(24), ui.dp(height));
        bar.post(() -> ScreenMotion.reveal(bar));
        slot.setContentDescription(name + ", " + kcal + " kcal, đạm " + protein
                + " gam, chất béo " + fat + " gam, carb " + carbs + " gam");
        return slot;
    }

    private void segment(LinearLayout bar, int tint, int grams) {
        View part = new View(host);
        part.setBackgroundColor(tint);
        bar.addView(part, new LinearLayout.LayoutParams(-1, 0, grams));
    }

    private int grams(MealPlanner.Day day) {
        return day.lunch.protein + day.dinner.protein + day.lunch.fat + day.dinner.fat
                + day.lunch.carbs + day.dinner.carbs;
    }

    private TextView heading(String label, float size, int tint, boolean serif) {
        TextView text = serif ? ui.serif(label, size, tint) : ui.text(label, size, tint, true);
        ui.heading(text);
        return text;
    }
}
