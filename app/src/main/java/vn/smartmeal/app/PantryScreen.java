package vn.smartmeal.app;

import static vn.smartmeal.app.Ui.AMBER;
import static vn.smartmeal.app.Ui.BACK;
import static vn.smartmeal.app.Ui.BORDER;
import static vn.smartmeal.app.Ui.DARK;
import static vn.smartmeal.app.Ui.GOLD;
import static vn.smartmeal.app.Ui.GREEN;
import static vn.smartmeal.app.Ui.INK;
import static vn.smartmeal.app.Ui.MUTED;
import static vn.smartmeal.app.Ui.SOFT;
import static vn.smartmeal.app.Ui.WHITE;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import vn.smartmeal.app.Recipes.Ingredient;
import vn.smartmeal.app.Ui.Symbol;

final class PantryScreen {
    private static final int MAX_PORTIONS = 8;
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    private final MainActivity host;
    private final Ui ui;
    private final Pantry pantry;
    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private int portions = 1;

    PantryScreen(MainActivity host, Ui ui, Pantry pantry) {
        this.host = host;
        this.ui = ui;
        this.pantry = pantry;
    }

    void saveState(Bundle out) {
        out.putInt("pantry.portions", portions);
    }

    void restoreState(Bundle state) {
        if (state != null) {
            portions = Math.max(1, Math.min(MAX_PORTIONS, state.getInt("pantry.portions", 1)));
        }
    }

    void show(LinearLayout content, int maxBudget, int maxMinutes) {
        TextView title = ui.serif("Có gì trong tủ lạnh?", 31, INK);
        ui.heading(title);
        ui.full(content, title);
        ui.gap(content, 7);
        ui.full(content, ui.text("Ghi nguyên liệu đang có để tìm món bạn có thể nấu.", 14, MUTED, false));
        ui.gap(content, 14);
        ui.full(content, ui.button("Thêm nguyên liệu", WHITE, GREEN, this::pickIngredient));
        ui.gap(content, 18);
        List<Ingredient> stock = pantry.stock();
        showStock(content, stock);
        ui.gap(content, 18);
        showSuggestions(content, !stock.isEmpty(), maxBudget, maxMinutes);
    }

    private void showStock(LinearLayout content, List<Ingredient> stock) {
        LinearLayout heading = ui.row();
        TextView title = ui.text("Nguyên liệu đang có", 20, INK, true);
        ui.heading(title);
        ui.share(heading, title);
        if (!stock.isEmpty()) {
            heading.addView(ui.badge(stock.size() + " loại", GREEN, SOFT));
        }
        ui.full(content, heading);
        ui.gap(content, 8);

        LinearLayout card = ui.card(WHITE);
        if (stock.isEmpty()) {
            ui.full(card, ui.text("Tủ lạnh đang trống", 16, INK, true));
            ui.gap(card, 6);
            ui.full(card, ui.text("Thêm một nguyên liệu và nhập lượng còn lại.", 14, MUTED, false));
        } else {
            for (int index = 0; index < stock.size(); index++) {
                if (index > 0) {
                    ui.gap(card, 7);
                    View divider = new View(host);
                    divider.setBackgroundColor(BORDER);
                    card.addView(divider, -1, ui.dp(1));
                    ui.gap(card, 7);
                }
                Ingredient ingredient = stock.get(index);
                LinearLayout row = ui.row();
                row.addView(ui.productPhoto(ingredient.name, 10), ui.dp(48), ui.dp(48));
                ui.gap(row, 10);
                LinearLayout info = ui.col();
                ui.full(info, ui.text(ingredient.name, 16, INK, true));
                ui.gap(info, 4);
                ui.full(info, ui.text(quantity(ingredient.amount, ingredient.unit), 13, MUTED, false));
                ui.share(row, info);
                ui.gap(row, 8);
                TextView edit = ui.button("Sửa", GREEN, SOFT, () -> editAmount(ingredient));
                edit.setContentDescription("Sửa " + ingredient.name);
                row.addView(edit);
                ui.full(card, row);
            }
        }
        ui.full(content, card);
    }

    private void pickIngredient() {
        LinearLayout panel = ui.col();
        ui.pad(panel, 18, 8, 18, 0);
        EditText search = new EditText(host);
        search.setSingleLine(true);
        search.setTextSize(16);
        search.setHint("Tìm theo tên nguyên liệu");
        ui.full(panel, search);
        ui.gap(panel, 7);
        ScrollView results = new ScrollView(host);
        LinearLayout list = ui.col();
        results.addView(list);
        int listHeight = Math.min(285, host.getResources().getConfiguration().screenHeightDp * 2 / 5);
        panel.addView(results, new LinearLayout.LayoutParams(-1, ui.dp(listHeight)));

        AlertDialog dialog = new AlertDialog.Builder(host)
                .setTitle("Chọn nguyên liệu")
                .setView(panel)
                .setNegativeButton("Đóng", null)
                .create();
        List<Ingredient> catalog = pantry.catalog();
        showMatches(list, catalog, "", dialog);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void afterTextChanged(Editable text) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                showMatches(list, catalog, text.toString(), dialog);
                results.scrollTo(0, 0);
            }
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private void showMatches(LinearLayout list, List<Ingredient> catalog, String query, AlertDialog dialog) {
        list.removeAllViews();
        String normalizedQuery = searchable(query.trim());
        for (Ingredient ingredient : catalog) {
            if (!searchable(ingredient.name).contains(normalizedQuery)) {
                continue;
            }
            int amount = pantry.amount(ingredient);
            String detail = amount > 0 ? "Có " + quantity(amount, ingredient.unit) : ingredient.unit;
            TextView option = ui.button(ingredient.name + "  ·  " + detail, INK, BACK, () -> {
                dialog.dismiss();
                editAmount(ingredient);
            });
            option.setGravity(Gravity.CENTER_VERTICAL);
            ui.full(list, option);
            ui.gap(list, 5);
        }
        if (list.getChildCount() == 0) {
            ui.full(list, ui.text("Chưa tìm thấy nguyên liệu.", 14, MUTED, false));
        }
    }

    private void editAmount(Ingredient ingredient) {
        int previous = pantry.amount(ingredient);
        LinearLayout panel = ui.col();
        ui.pad(panel, 22, 8, 22, 0);
        EditText input = new EditText(host);
        input.setId(View.generateViewId());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        input.setHint(ingredient.unit.equals("g") || ingredient.unit.equals("ml") ? "250" : "2");
        TextView label = ui.text("Số lượng hiện có · " + ingredient.unit, 14, INK, true);
        label.setLabelFor(input.getId());
        ui.full(panel, label);
        ui.gap(panel, 4);
        ui.full(panel, input);
        if (previous > 0) {
            input.setText(String.valueOf(previous));
            input.setSelectAllOnFocus(true);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(host)
                .setTitle(ingredient.name)
                .setView(panel)
                .setPositiveButton(previous > 0 ? "Lưu" : "Thêm", null)
                .setNegativeButton("Huỷ", null);
        if (previous > 0) {
            builder.setNeutralButton("Xoá khỏi tủ", (dialog, button) -> {
                pantry.setAmount(ingredient, 0);
                host.refresh();
            });
        }
        AlertDialog dialog = builder.create();
        input.requestFocus();
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(button -> {
            int amount = parseAmount(input.getText().toString());
            if (amount < 1 || amount > Pantry.MAX_AMOUNT) {
                input.setError("Nhập số nguyên từ 1 đến " + numbers.format(Pantry.MAX_AMOUNT) + ".");
                return;
            }
            pantry.setAmount(ingredient, amount);
            dialog.dismiss();
            host.refresh();
        });
    }

    private void showSuggestions(LinearLayout content, boolean hasStock, int maxBudget, int maxMinutes) {
        LinearLayout heading = ui.row();
        TextView title = ui.text("Gợi ý món", 20, INK, true);
        ui.heading(title);
        ui.share(heading, title);
        heading.addView(ui.button("Tuỳ chỉnh", GREEN, SOFT, host::openSettings));
        ui.full(content, heading);
        ui.gap(content, 8);

        LinearLayout limits = ui.card(WHITE);
        ui.full(limits, ui.text("Giới hạn đang áp dụng · tối đa " + host.money(maxBudget)
                + " · " + maxMinutes + " phút/món", 13, INK, true));
        ui.gap(limits, 5);
        ui.full(limits, ui.text("So sánh giá tham khảo 1 phần của từng món riêng lẻ với mức trần ngân sách ngày "
                + "(không giữ phần cho bữa còn lại). Đổi khẩu phần chỉ nhân lượng nguyên liệu.",
                12, MUTED, false));
        ui.full(content, limits);
        ui.gap(content, 9);

        LinearLayout controls = ui.row();
        controls.setBackground(ui.surface(SOFT, 15, 0));
        ui.pad(controls, 12, 4, 4, 4);
        ui.share(controls, ui.text("Khẩu phần", 14, DARK, true));
        controls.addView(portionButton("−", "Giảm số khẩu phần", -1, portions > 1), ui.dp(44), ui.dp(44));
        TextView value = ui.text(portions + " phần", 14, DARK, true);
        value.setGravity(Gravity.CENTER);
        controls.addView(value, ui.dp(56), -2);
        controls.addView(portionButton("+", "Tăng số khẩu phần", 1, portions < MAX_PORTIONS),
                ui.dp(44), ui.dp(44));
        ui.full(content, controls);
        ui.gap(content, 9);

        List<Pantry.Match> suggestions = pantry.suggestions(portions, maxBudget, maxMinutes);
        if (suggestions.isEmpty()) {
            LinearLayout empty = ui.card(WHITE);
            boolean blockedByLimits = hasStock && !pantry.suggestions(portions).isEmpty();
            if (blockedByLimits) {
                ui.full(empty, ui.text("Chưa có món hợp giới hạn hiện tại", 16, INK, true));
                ui.gap(empty, 6);
                ui.full(empty, ui.text("Nguyên liệu trong tủ có món phù hợp, nhưng vượt mức "
                        + host.money(maxBudget) + "/món hoặc " + maxMinutes + " phút nấu.",
                        14, MUTED, false));
                ui.gap(empty, 10);
                LinearLayout actions = ui.row();
                ui.share(actions, ui.button("Chỉnh giới hạn", WHITE, GREEN, host::openSettings));
                ui.gap(actions, 8);
                ui.share(actions, ui.button("Thêm nguyên liệu", GREEN, SOFT, this::pickIngredient));
                ui.full(empty, actions);
            } else {
                String hint = hasStock ? "Thêm nguyên liệu chính như gạo, thịt, cá hoặc rau để tìm món."
                        : "Thêm nguyên liệu của bạn để tìm món cho " + portions + " phần.";
                ui.full(empty, ui.text(hint, 14, MUTED, false));
                if (hasStock) {
                    ui.gap(empty, 10);
                    ui.full(empty, ui.button("Thêm nguyên liệu", GREEN, SOFT, this::pickIngredient));
                }
            }
            ui.full(content, empty);
            return;
        }

        for (Pantry.Match match : suggestions) {
            ui.full(content, suggestionCard(match));
            ui.gap(content, 8);
        }
    }

    private TextView portionButton(String text, String label, int change, boolean enabled) {
        TextView button = ui.button(text, GREEN, WHITE, () -> {
            portions += change;
            host.refresh();
        });
        button.setContentDescription(label);
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.4f);
        return button;
    }

    private LinearLayout suggestionCard(Pantry.Match match) {
        LinearLayout card = ui.card(WHITE);
        int selectedPortions = portions;
        ui.action(card, WHITE, 19, BORDER, () -> host.openPantryRecipe(match.meal, selectedPortions));
        LinearLayout top = ui.row();
        top.addView(ui.dishPhoto(match.meal, 11), ui.dp(72), ui.dp(70));
        ui.gap(top, 10);
        LinearLayout info = ui.col();
        ui.full(info, ui.text(match.meal.name, 17, INK, true));
        ui.gap(info, 5);
        String coverage = match.missing.isEmpty() ? "Đủ nguyên liệu"
                : "Đã đủ " + match.covered + "/" + match.required + " nguyên liệu";
        ui.full(info, ui.text(coverage + " · " + Recipes.forMeal(match.meal).minutes + " phút", 13, GREEN, true));
        ui.gap(info, 4);
        String priceLabel = match.meal.bought
                ? "Giá mua tham khảo " + host.money(match.meal.price) + "/phần · tự nấu theo công thức"
                : "Chi phí nấu tham khảo " + host.money(match.meal.price) + "/phần";
        ui.full(info, ui.text(priceLabel, 12, MUTED, false));
        ui.share(top, info);
        ui.gap(top, 5);
        ui.iconInto(top, Symbol.CHEVRON_RIGHT, GREEN, 18);
        ui.full(card, top);

        if (!match.missing.isEmpty()) {
            List<String> missing = new ArrayList<>();
            List<String> partial = new ArrayList<>();
            for (Ingredient item : match.missing) {
                missing.add(item.name + " " + quantity(item.amount, item.unit));
                if (pantry.amount(item) > 0) {
                    partial.add(item.name);
                }
            }
            if (!partial.isEmpty()) {
                ui.gap(card, 8);
                ui.full(card, ui.text("Có một phần · " + preview(partial), 13, GREEN, false));
            }
            ui.gap(card, 7);
            TextView needed = ui.text("Cần thêm · " + preview(missing), 13, AMBER, false);
            needed.setBackground(ui.surface(GOLD, 10, 0));
            ui.pad(needed, 8, 6, 8, 6);
            ui.full(card, needed);
        }
        return card;
    }

    private String quantity(int amount, String unit) {
        return numbers.format(amount) + " " + unit;
    }

    private static String preview(List<String> values) {
        int visible = Math.min(values.size(), 3);
        String names = String.join(", ", values.subList(0, visible));
        return values.size() > visible ? names + " và " + (values.size() - visible) + " loại khác" : names;
    }

    private static int parseAmount(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static String searchable(String value) {
        String normalized = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return ACCENTS.matcher(normalized).replaceAll("").replace('đ', 'd');
    }
}
