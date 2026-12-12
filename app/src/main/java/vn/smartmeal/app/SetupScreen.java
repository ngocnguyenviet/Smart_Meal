package vn.smartmeal.app;

import static vn.smartmeal.app.AccountScreen.*;
import static vn.smartmeal.app.Ui.*;
import static vn.smartmeal.app.UserProfile.*;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** The draft is not applied to menus or written to disk until the last step. */
final class SetupScreen {
    private static final int LAST = 14;
    private final MainActivity host;
    private final Ui ui;
    private UserProfile p;
    private int step;
    private boolean editing;
    private boolean hasProfile;
    private TextView next;
    private LinearLayout body;
    private final List<View> choices = new ArrayList<>();

    SetupScreen(MainActivity host, Ui ui) {
        this.host = host;
        this.ui = ui;
    }

    void start(UserProfile saved, boolean editing) {
        this.editing = editing;
        hasProfile = saved != null;
        p = saved == null ? new UserProfile() : UserProfile.decode(saved.encode());
        step = 0;
    }

    void save(Bundle state) {
        state.putString("setup.draft", p.encode());
        state.putInt("setup.step", step);
        state.putBoolean("setup.edit", editing);
        state.putBoolean("setup.exists", hasProfile);
    }

    void restore(Bundle state) {
        p = UserProfile.decode(state.getString("setup.draft"));
        if (p == null) p = new UserProfile();
        step = state.getInt("setup.step");
        editing = state.getBoolean("setup.edit");
        hasProfile = state.getBoolean("setup.exists");
    }

    private int stage() {
        return step < 8 ? 0 : step < 10 ? 1 : 2;
    }

    private String[] sections() {
        return new String[]{"Thông tin cơ bản", "Mục tiêu", "Chương trình"};
    }

    void back() {
        if (step == 0) {
            if (editing) host.cancelSetup();
            else host.endSession();
            return;
        }
        step--;
        host.transition(-1);
    }

    private void forward() {
        if (step == LAST) {
            if (p.valid()) host.applyProfile(p);
            else host.message("Hãy kiểm tra lại các số đo và mục tiêu.");
            return;
        }
        if (step == 13 && !p.valid()) {
            host.message("Kiểm tra lại cân nặng mục tiêu.");
            step = 9;
            host.transition(-1);
            return;
        }
        if (step == 9 && !p.targetValid()) {
            host.message("Kiểm tra cân nặng đích so với mục tiêu đã chọn.");
            return;
        }
        step++;
        host.transition(1);
    }

    View header() {
        LinearLayout header = ui.col();
        ui.pad(header, 17, 9, 17, 7);
        LinearLayout row = ui.row();
        FrameLayout back = new FrameLayout(host);
        ui.action(back, NIGHT, 12, 0, this::back);
        back.setContentDescription("Quay lại");
        back.addView(ui.icon(Symbol.CHEVRON_LEFT, WHITE), new FrameLayout.LayoutParams(
                ui.dp(24), ui.dp(24), Gravity.CENTER));
        row.addView(back, ui.dp(42), ui.dp(44));
        TextView title = ui.text(step == 0 ? "SmartMeal" : sections()[stage()], 16, WHITE, true);
        title.setGravity(Gravity.CENTER);
        ui.share(row, title);
        TextView counter = ui.text(step == 0 ? "" : step + "/" + LAST, 12, SECONDARY, true);
        counter.setGravity(Gravity.END);
        row.addView(counter, ui.dp(45), -2);
        ui.full(header, row);
        ui.gap(header, 8);
        if (step > 0) {
            LinearLayout tracks = ui.row();
            int[] starts = {0, 7, 9}, ends = {7, 9, 14};
            for (int i = 0; i < 3; i++) {
                float part = Math.max(0, Math.min(1f, (step - starts[i]) / (float) (ends[i] - starts[i])));
                LinearLayout track = ui.row();
                track.setBackground(ui.surface(EDGE, 3, 0));
                track.setWeightSum(1);
                View fill = new View(host);
                fill.setBackground(ui.surface(LIME, 3, 0));
                track.addView(fill, new LinearLayout.LayoutParams(0, ui.dp(4), part));
                if (i > 0) ui.gap(tracks, 5);
                ui.share(tracks, track);
            }
            ui.full(header, tracks);
        }
        return header;
    }

    void show(LinearLayout content) {
        body = content;
        choices.clear();
        ui.pad(body, 22, 19, 22, 24);
        next = ui.button(step == LAST ? "Áp dụng thực đơn" : step == 0 ? (hasProfile ? "Xem lần lượt" : "Bắt đầu") : "Tiếp tục",
                NIGHT, LIME, this::forward);
        next.setMinHeight(ui.dp(53));
        next.setTextSize(16);
        switch (step) {
            case 0 -> intro();
            case 1 -> {
                question("Giới tính của bạn?", "Thông tin này giúp ước tính năng lượng duy trì. Bạn có thể chọn bỏ qua.");
                options(SEX, null, p.sex, Symbol.PERSON, value -> p.sex = value);
            }
            case 2 -> birthday();
            case 3 -> {
                question("Bạn cao bao nhiêu?", "Kéo thước hoặc chạm vào số để nhập chiều cao.");
                ruler(90, 240, p.height, 5, n -> n + " cm", n -> p.height = n);
            }
            case 4 -> {
                question("Cân nặng hiện tại?", "Kéo thước để chỉnh từng 0,1 kg hoặc chạm vào số để nhập.");
                ruler(250, 3000, p.weight, 10, UserProfile::kg, n -> {
                    p.weight = n;
                    if (p.goal == 1) p.target = n;
                });
            }
            case 5 -> bodyDetails();
            case 6 -> {
                question("Bạn tập bao nhiêu buổi mỗi tuần?", "Tính cả tập sức mạnh, chạy, đạp xe hoặc môn thể thao bạn yêu thích.");
                options(FREQUENCY, null, p.frequency, Symbol.PLAN, value -> {
                    p.frequency = value;
                    if (value == 0) {
                        p.sport = 0;
                        p.activeDays = 0;
                    }
                });
            }
            case 7 -> {
                question("Ngày thường của bạn thế nào?", "Chọn mức vận động chung, gồm cả đi lại, học tập, làm việc và tập luyện.");
                options(ACTIVITY, new String[]{"Chủ yếu ngồi học, làm việc tại bàn", "Đi bộ, làm việc nhà hoặc tập nhẹ",
                        "Di chuyển nhiều hoặc thường xuyên tập luyện", "Công việc thể lực hoặc tập cường độ cao"},
                        p.activity, Symbol.ACTIVITY, value -> p.activity = value);
            }
            case 8 -> {
                question("Mục tiêu của bạn là gì?", "Bạn có thể thay đổi mục tiêu trong Hồ sơ bất cứ lúc nào.");
                options(GOALS, new String[]{"Theo dõi cân nặng giảm dần", "Duy trì cân nặng hiện tại", "Theo dõi cân nặng tăng dần"},
                        p.goal, Symbol.TARGET, value -> {
                            if (p.goal != value) {
                                p.goal = value;
                                p.target = p.weight;
                            }
                        });
            }
            case 9 -> goal();
            case 10 -> {
                question("Bạn thích ăn thế nào?", "SmartMeal ưu tiên món phù hợp trong giới hạn thời gian và chi phí của bạn.");
                options(DIETS, new String[]{"Đa dạng các nhóm thực phẩm", "Ưu tiên món có ít chất béo hơn",
                        "Ưu tiên món có ít carb hơn"}, p.diet, Symbol.LEAF, value -> p.diet = value);
            }
            case 11 -> training();
            case 12 -> {
                question("Bạn muốn ưu tiên đạm ở mức nào?", "Tùy chọn này thay đổi thứ tự gợi ý món có sẵn.");
                options(PROTEIN, new String[]{"Giữ sự đa dạng của thực đơn", "Ưu tiên đạm khi các món tương đương",
                        "Ưu tiên rõ hơn những món giàu đạm"}, p.protein, Symbol.STORE, value -> p.protein = value);
            }
            case 13 -> schedule();
            case LAST -> {
                question("Thực đơn của bạn đã sẵn sàng", "Xem trước 7 ngày với ngân sách và lịch ăn hiện tại.");
                host.previewProfile(body, p);
            }
        }
    }

    View footer() {
        LinearLayout footer = ui.col();
        ui.pad(footer, 21, 10, 21, 15);
        ui.full(footer, next);
        if (step == 0 && !editing) {
            ui.gap(footer, 3);
            ui.full(footer, ui.button("Để sau", SECONDARY, NIGHT, host::skipSetup));
        } else if (editing) {
            ui.gap(footer, 3);
            LinearLayout actions = ui.row();
            ui.share(actions, ui.button("Huỷ chỉnh sửa", SECONDARY, NIGHT, host::cancelSetup));
            if (hasProfile && step > 0 && step < LAST) {
                ui.share(actions, ui.button("Xem kết quả", LIME, PANEL, () -> {
                    if (!p.valid()) {
                        host.message("Hãy chọn lại cân nặng mục tiêu phù hợp.");
                        step = 9;
                    } else {
                        step = LAST;
                    }
                    host.transition(1);
                }));
            }
            ui.full(footer, actions);
        }
        return footer;
    }

    private void intro() {
        if (hasProfile) {
            question("Chỉnh sửa hồ sơ", "Chọn mục cần sửa, sau đó bấm Xem kết quả để xem thực đơn trước khi lưu.");
            String[] fields = {"Giới tính", "Ngày sinh", "Chiều cao", "Cân nặng", "Vòng eo và tỷ lệ mỡ",
                    "Tần suất tập", "Vận động thường ngày", "Mục tiêu", "Cân nặng đích",
                    "Kiểu ăn", "Môn tập và kinh nghiệm", "Lượng đạm", "Ngày tập"};
            for (int i = 0; i < fields.length; i++) {
                int page = i + 1;
                if (i == 0 || i == 7 || i == 9) {
                    ui.gap(body, 9);
                    ui.full(body, ui.text(sections()[i == 0 ? 0 : i == 7 ? 1 : 2], 15, LIME, true));
                    ui.gap(body, 10);
                }
                LinearLayout item = ui.row();
                ui.action(item, PANEL, 12, 0, () -> {
                    step = page;
                    host.transition(1);
                });
                ui.pad(item, 14, 14, 14, 14);
                ui.share(item, ui.text(fields[i], 16, WHITE, true));
                ui.iconInto(item, Symbol.CHEVRON_RIGHT, SECONDARY, 18);
                ui.full(body, item);
                ui.gap(body, 6);
            }
            return;
        }
        ui.gap(body, 14);
        ui.full(body, ui.text("LỘ TRÌNH CỦA BẠN", 13, LIME, true));
        ui.gap(body, 11);
        ui.full(body, ui.serif("Làm quen một chút nhé!", 34, WHITE));
        ui.gap(body, 10);
        ui.full(body, ui.text("Ba bước để chọn món hợp với bạn hơn.", 16, SECONDARY, false));
        ui.gap(body, 28);
        String[] notes = {"Ngày sinh, số đo và nhịp sống hằng ngày", "Cân nặng bạn muốn theo dõi",
                "Sở thích ăn uống, lịch tập và thực đơn 7 ngày"};
        for (int i = 0; i < 3; i++) {
            LinearLayout row = ui.row();
            row.setGravity(Gravity.TOP);
            TextView marker = ui.text(String.valueOf(i + 1), 15, i == 0 ? NIGHT : WHITE, true);
            marker.setGravity(Gravity.CENTER);
            marker.setBackground(ui.surface(i == 0 ? LIME : PANEL, 21, i == 0 ? 0 : EDGE));
            row.addView(marker, ui.dp(40), ui.dp(40));
            ui.gap(row, 14);
            LinearLayout caption = ui.col();
            ui.full(caption, ui.text(sections()[i], 19, WHITE, true));
            ui.gap(caption, 6);
            ui.full(caption, ui.text(notes[i], 14, SECONDARY, false));
            ui.share(row, caption);
            ui.full(body, row);
            ui.gap(body, 23);
        }
        note("Bạn có thể xem và chỉnh sửa các thông tin này trong Hồ sơ.");
    }

    private void question(String title, String hint) {
        TextView heading = ui.text(title, 27, WHITE, true);
        heading.setLetterSpacing(-.025f);
        ui.heading(heading);
        ui.full(body, heading);
        ui.gap(body, 10);
        ui.full(body, ui.text(hint, 15, SECONDARY, false));
        ui.gap(body, 23);
    }

    private void note(String message) {
        TextView note = ui.text(message, 14, SECONDARY, false);
        note.setBackground(ui.surface(PANEL, 15, 0));
        ui.pad(note, 15, 14, 15, 14);
        ui.full(body, note);
    }

    private void enable(boolean enabled) {
        next.setEnabled(enabled);
        next.setAlpha(enabled ? 1f : .38f);
    }

    private void options(String[] titles, String[] details, int selected, Symbol symbol, IntConsumer pick) {
        enable(selected >= 0);
        for (int i = 0; i < titles.length; i++) {
            int index = i;
            LinearLayout card = ui.row();
            card.setMinimumHeight(ui.dp(77));
            ui.pad(card, 15, 16, 15, 16);
            ui.iconInto(card, symbol, WHITE, 23);
            ui.gap(card, 14);
            LinearLayout caption = ui.col();
            ui.full(caption, ui.text(titles[i], 16, WHITE, true));
            if (details != null) {
                ui.gap(caption, 5);
                ui.full(caption, ui.text(details[i], 13, SECONDARY, false));
            }
            ui.share(card, caption);
            ui.gap(card, 10);
            TextView indicator = ui.text("", 14, NIGHT, true);
            indicator.setGravity(Gravity.CENTER);
            card.addView(indicator, ui.dp(23), ui.dp(23));
            card.setContentDescription(titles[i] + (details == null ? "" : ". " + details[i]));
            card.setOnClickListener(v -> {
                pick.accept(index);
                for (int j = 0; j < choices.size(); j++) styleChoice((LinearLayout) choices.get(j), j == index);
                v.setScaleX(.975f);
                v.setScaleY(.975f);
                v.animate().scaleX(1).scaleY(1).setDuration(145).start();
                enable(true);
            });
            choices.add(card);
            styleChoice(card, i == selected);
            ui.full(body, card);
            ui.gap(body, 11);
        }
    }

    private void styleChoice(LinearLayout row, boolean selected) {
        row.setSelected(selected);
        row.setBackground(ui.surface(selected ? 0xFF29372C : PANEL, 16, selected ? LIME : EDGE));
        TextView mark = (TextView) row.getChildAt(row.getChildCount() - 1);
        mark.setText(selected ? "✓" : "");
        mark.setBackground(ui.surface(selected ? LIME : NIGHT, 15, selected ? 0 : 0xFF6A756E));
    }

    private void birthday() {
        question("Bạn sinh ngày nào?", "Cuộn từng cột để chọn ngày, tháng và năm sinh.");
        LinearLayout wheels = ui.row();
        wheels.setBackground(ui.surface(PANEL, 20, EDGE));
        ui.pad(wheels, 6, 14, 6, 14);
        NumberPicker day = wheel(1, p.birth.lengthOfMonth(), p.birth.getDayOfMonth(), "Ngày");
        NumberPicker month = wheel(1, 12, p.birth.getMonthValue(), "Tháng");
        NumberPicker year = wheel(LocalDate.now().getYear() - 119, LocalDate.now().getYear(),
                p.birth.getYear(), "Năm");
        for (NumberPicker picker : new NumberPicker[]{day, month, year}) {
            LinearLayout column = ui.col();
            TextView label = ui.text(picker.getContentDescription(), 14, LIME, true);
            label.setGravity(Gravity.CENTER);
            ui.full(column, label);
            column.addView(picker, -1, ui.dp(188));
            ui.share(wheels, column);
        }
        ui.full(body, wheels);
        ui.gap(body, 22);
        TextView age = ui.text("", 22, WHITE, true);
        age.setGravity(Gravity.CENTER);
        ui.full(body, age);
        NumberPicker.OnValueChangeListener change = (picker, oldValue, newValue) -> {
            YearMonth ym = YearMonth.of(year.getValue(), month.getValue());
            int date = Math.min(day.getValue(), ym.lengthOfMonth());
            day.setMaxValue(ym.lengthOfMonth());
            day.setValue(date);
            p.birth = ym.atDay(date);
            boolean past = p.birth.isBefore(LocalDate.now());
            age.setText(past ? String.format(VI, "%d tuổi", p.age()) : "Ngày sinh chưa hợp lệ");
            enable(past);
        };
        day.setOnValueChangedListener(change);
        month.setOnValueChangedListener(change);
        year.setOnValueChangedListener(change);
        change.onValueChange(day, 0, 0);
    }

    private NumberPicker wheel(int min, int max, int value, String name) {
        NumberPicker picker = new NumberPicker(new ContextThemeWrapper(host,
                android.R.style.Theme_Material_NoActionBar));
        picker.setMinValue(min);
        picker.setMaxValue(max);
        picker.setValue(value);
        picker.setWrapSelectorWheel(false);
        picker.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        picker.setContentDescription(name);
        return picker;
    }

    private void ruler(int min, int max, int value, int interval, IntFunction<String> format, IntConsumer changed) {
        ui.gap(body, 25);
        TextView figure = ui.text(format.apply(value), 42, LIME, true);
        figure.setGravity(Gravity.CENTER);
        ui.full(body, figure);
        ui.gap(body, 22);
        MeasurementRuler slider = new MeasurementRuler(host, ui, min, max, value, interval, n -> {
            changed.accept(n);
            figure.setText(format.apply(n));
        });
        slider.setContentDescription(interval == 10 ? "Thước cân nặng" : "Thước chiều cao");
        body.addView(slider, -1, ui.dp(98));
        figure.setOnClickListener(v -> editNumber(figure.getText().toString(), min, max,
                interval == 10, min + slider.getProgress(), n -> slider.setProgress(n - min)));
        ui.gap(body, 12);
        LinearLayout controls = ui.row();
        ui.share(controls, ui.button("−", WHITE, PANEL, () -> slider.incrementProgressBy(-1)));
        ui.gap(controls, 10);
        ui.share(controls, ui.button("Nhập số", LIME, PANEL, figure::performClick));
        ui.gap(controls, 10);
        ui.share(controls, ui.button("+", WHITE, PANEL, () -> slider.incrementProgressBy(1)));
        ui.full(body, controls);
    }

    private void editNumber(String title, int min, int max, boolean decimal, int value, IntConsumer result) {
        EditText input = new EditText(host);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | (decimal ? InputType.TYPE_NUMBER_FLAG_DECIMAL : 0));
        input.setText(decimal ? String.format(java.util.Locale.ROOT, "%.1f", value / 10.0) :
                value > 0 ? String.valueOf(value) : "");
        input.setSelectAllOnFocus(true);
        AlertDialog dialog = new AlertDialog.Builder(host).setTitle(title).setView(input)
                .setNegativeButton("Huỷ", null).setPositiveButton("Xác nhận", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                double n = Double.parseDouble(input.getText().toString().trim().replace(',', '.'));
                long scaled = Math.round(n * (decimal ? 10 : 1));
                if (scaled >= min && scaled <= max) {
                    result.accept((int) scaled);
                    dialog.dismiss();
                    return;
                }
            } catch (NumberFormatException ignored) { }
            input.setError(decimal ? "Nhập từ 25 đến 300 kg" : "Nhập từ " + min + " đến " + max + " cm");
        }));
        dialog.show();
    }

    private void bodyDetails() {
        question("Số đo bổ sung", "Các mục này dùng để bạn theo dõi. Nếu chưa đo, bạn có thể để trống.");
        TextView waist = ui.button("", WHITE, PANEL, () ->
                editNumber("Vòng eo (cm)", 30, 250, false, p.waist, n -> {
                    p.waist = n;
                    host.refresh();
                }));
        waist.setText(p.waist == 0 ? "Thêm vòng eo (cm)" : String.format(VI, "Vòng eo · %d cm", p.waist));
        ui.full(body, waist);
        if (p.waist != 0) {
            ui.full(body, ui.button("Bỏ số đo vòng eo", SECONDARY, NIGHT, () -> {
                p.waist = 0;
                host.refresh();
            }));
        }
        ui.gap(body, 18);
        select("Tỷ lệ mỡ cơ thể", FAT, p.fat, v -> p.fat = v);
        select("Bạn từng nặng hơn hiện tại?", HISTORY, p.history, v -> p.history = v);
        if (p.age() >= 19 && p.sex != 2) {
            select("Ước tính năng lượng duy trì", new String[]{"Có", "Bỏ qua"}, p.estimate ? 0 : 1,
                    v -> p.estimate = v == 0);
            note("Hãy chọn Bỏ qua nếu đang mang thai, cho con bú hoặc cần chế độ ăn theo chỉ định.");
        } else {
            note("SmartMeal sẽ chỉ hiển thị năng lượng của món ăn, không tính nhu cầu năng lượng cá nhân.");
        }
    }

    private void select(String title, String[] labels, int selected, IntConsumer pick) {
        ui.full(body, ui.text(title, 15, WHITE, true));
        ui.gap(body, 7);
        TextView button = ui.button(labels[selected] + "   ⌄", LIME, PANEL, () ->
                new AlertDialog.Builder(host).setTitle(title).setSingleChoiceItems(labels, selected,
                        (dialog, which) -> {
                            pick.accept(which);
                            dialog.dismiss();
                            host.refresh();
                        }).setNegativeButton("Huỷ", null).show());
        ui.full(body, button);
        ui.gap(body, 17);
    }

    private void goal() {
        question("Cân nặng mục tiêu", GOALS[p.goal] + "  ·  Hiện tại " + kg(p.weight));
        if (p.goal == 1) {
            p.target = p.weight;
            TextView value = ui.text(kg(p.weight), 43, LIME, true);
            value.setGravity(Gravity.CENTER);
            ui.gap(body, 28);
            ui.full(body, value);
            ui.gap(body, 24);
        } else {
            ruler(250, 3000, p.target, 10, UserProfile::kg, n -> {
                p.target = n;
                enable(p.targetValid());
            });
            enable(p.targetValid());
            ui.gap(body, 15);
            ui.full(body, ui.text(p.goal == 0 ? "Chọn số nhỏ hơn cân nặng hiện tại." :
                    "Chọn số lớn hơn cân nặng hiện tại.", 14, WHITE, false));
        }
        ui.gap(body, 20);
        note("Mốc này do bạn chọn để theo dõi. SmartMeal không tự đặt mức cắt giảm calo.");
    }

    private void training() {
        question("Bạn dự định tập gì?", "Chọn hoạt động chính trong thời gian tới.");
        options(SPORT, null, p.sport, Symbol.ACTIVITY, v -> p.sport = v);
        ui.gap(body, 10);
        select("Kinh nghiệm tập sức mạnh", EXPERIENCE, p.lifting, v -> p.lifting = v);
        select("Kinh nghiệm tập cardio", EXPERIENCE, p.cardio, v -> p.cardio = v);
    }

    private void schedule() {
        question("Bạn tập vào ngày nào?", "Chọn một hoặc nhiều ngày. Để trống nếu bạn muốn phân bổ đều cả tuần.");
        LinearLayout row = ui.row();
        String[] days = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        for (int i = 0; i < days.length; i++) {
            int flag = 1 << i;
            boolean picked = (p.activeDays & flag) != 0;
            if (i > 0) ui.gap(row, 4);
            TextView control = ui.button(days[i], picked ? NIGHT : WHITE, picked ? LIME : PANEL, () -> {
                p.activeDays ^= flag;
                host.refresh();
            });
            ui.pad(control, 1, 12, 1, 12);
            control.setSelected(picked);
            ui.share(row, control);
        }
        ui.full(body, row);
        ui.gap(body, 13);
        ui.full(body, ui.button("Phân bổ đều", LIME, PANEL, () -> {
            p.activeDays = 0;
            host.refresh();
        }));
        ui.gap(body, 20);
        String schedule = p.activeDays == 0 ? "Phân bổ đều" : Integer.bitCount(p.activeDays) + " ngày tập";
        note(schedule + "  ·  " + SPORT[p.sport] + "\n\n" + DIETS[p.diet] + "  ·  " + PROTEIN[p.protein]);
    }
}
