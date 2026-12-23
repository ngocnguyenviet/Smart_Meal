package vn.smartmeal.app;

import static vn.smartmeal.app.Ui.*;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The demo has no identity provider. Each login is local to this installation. */
final class AccountScreen {
    static final int NIGHT = 0xFF171C1A;
    static final int PANEL = 0xFF222926;
    static final int EDGE = 0xFF424C47;
    static final int SECONDARY = 0xFFB5C1BA;
    static final int LIME = 0xFFD3F793;
    private final MainActivity host;
    private final Ui ui;
    private final Accounts accounts;
    private boolean form;
    private boolean register;
    private boolean busy;
    private long pendingRequestId;
    private EditText name, email, password;
    private TextView error, submit;
    private String typedName = "", typedEmail = "", errorMessage = "";

    AccountScreen(MainActivity host, Ui ui, Accounts accounts) {
        this.host = host;
        this.ui = ui;
        this.accounts = accounts;
    }

    void save(Bundle state) {
        state.putBoolean("auth.form", form);
        state.putBoolean("auth.register", register);
        state.putLong("auth.pending_id", pendingRequestId);
        state.putString("auth.error", errorMessage);
        if (form) {
            state.putString("auth.email", email != null ? email.getText().toString() : typedEmail);
            if (register) {
                state.putString("auth.name", name != null ? name.getText().toString() : typedName);
            }
        }
    }

    void restore(Bundle state) {
        form = state.getBoolean("auth.form");
        register = state.getBoolean("auth.register");
        typedEmail = state.getString("auth.email", "");
        typedName = state.getString("auth.name", "");
        errorMessage = state.getString("auth.error", "");
        long pending = state.getLong("auth.pending_id", 0L);
        if (pending != 0L && accounts.attachAuth(pending, this::onAuthResult)) {
            pendingRequestId = pending;
            busy = true;
        }
    }

    void detach() {
        if (pendingRequestId != 0L) {
            accounts.detachAuth(pendingRequestId);
            pendingRequestId = 0L;
        }
    }

    boolean back() {
        if (busy) return true;
        if (!form) return false;
        form = false;
        errorMessage = "";
        host.transition(-1);
        return true;
    }

    private void openForm(boolean create) {
        if (busy) return;
        if (form) {
            if (email != null) typedEmail = email.getText().toString();
            if (register && name != null) typedName = name.getText().toString();
        }
        form = true;
        register = create;
        errorMessage = "";
        host.transition(1);
    }

    void show(LinearLayout body) {
        ui.pad(body, 23, 20, 23, 23);
        LinearLayout bar = ui.row();
        if (form) {
            FrameLayout back = new FrameLayout(host);
            back.addView(ui.icon(Symbol.CHEVRON_LEFT, WHITE), new FrameLayout.LayoutParams(
                    ui.dp(21), ui.dp(21), Gravity.CENTER));
            back.setContentDescription("Quay lại");
            ui.action(back, PANEL, 15, 0, this::back);
            bar.addView(back, ui.dp(44), ui.dp(44));
        } else {
            ui.iconInto(bar, Symbol.LEAF, LIME, 31);
        }
        ui.gap(bar, 9);
        ui.share(bar, ui.text("SmartMeal", 22, WHITE, true));
        bar.addView(ui.badge("Trên máy", LIME, 0xFF2E3A30));
        ui.full(body, bar);
        if (!form) {
            ui.gap(body, 24);
            FrameLayout cover = new FrameLayout(host);
            cover.addView(ui.photo(R.drawable.dish_broken_rice_pork, 28));
            View overlay = new View(host);
            GradientDrawable shade = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0x00000000, 0x05000000, 0xBA0B1E12});
            shade.setCornerRadius(ui.dp(28));
            overlay.setBackground(shade);
            cover.addView(overlay);
            TextView caption = ui.text("Cơm tấm sườn  ·  Món Việt", 14, WHITE, true);
            ui.pad(caption, 20, 14, 16, 17);
            cover.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            int heroHeight = Math.min(310, Math.round(host.getResources().getDisplayMetrics().heightPixels * .32f
                    / host.getResources().getDisplayMetrics().density));
            body.addView(cover, -1, ui.dp(heroHeight));
            ui.gap(body, 24);
            ui.full(body, ui.serif("Hôm nay,\nmình ăn gì?", 39, WHITE));
            ui.gap(body, 10);
            ui.full(body, ui.text("Lên thực đơn món Việt theo lịch, ngân sách và mục tiêu của riêng bạn.", 16, SECONDARY, false));
            body.addView(new View(host), new LinearLayout.LayoutParams(-1, ui.dp(24), 1));
            ui.full(body, ui.button("Tạo tài khoản", NIGHT, LIME, () -> openForm(true)));
            ui.gap(body, 10);
            ui.full(body, ui.button("Đăng nhập", WHITE, PANEL, () -> openForm(false)));
            ui.gap(body, 3);
            ui.full(body, ui.button("Tiếp tục với tư cách khách", SECONDARY, NIGHT, host::guestSession));
            return;
        }

        ui.gap(body, 34);
        ui.full(body, ui.serif(register ? "Tạo tài khoản" : "Chào bạn trở lại", 32, WHITE));
        ui.gap(body, 10);
        ui.full(body, ui.text("Dùng email để đăng nhập trên máy này. Hồ sơ và nhật ký được lưu ngoại tuyến.",
                15, SECONDARY, false));
        ui.gap(body, 25);
        if (register) {
            name = field(body, "Tên hiển thị", "Tên của bạn", InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_CAP_WORDS, 64);
            name.setText(typedName);
            ui.gap(body, 17);
        }
        email = field(body, "Email", "ban@example.com", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, 254);
        email.setText(typedEmail);
        ui.gap(body, 17);
        password = field(body, "Mật khẩu", "Ít nhất 8 ký tự", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD, Accounts.MAX_PASSWORD_LENGTH);
        password.setSaveEnabled(false);
        password.setTransformationMethod(PasswordTransformationMethod.getInstance());
        password.setTypeface(Typeface.DEFAULT);
        password.setImeOptions(EditorInfo.IME_ACTION_DONE);
        password.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            authenticate();
            return true;
        });
        error = ui.text(errorMessage, 14, 0xFFFFB89F, true);
        ui.gap(body, 11);
        ui.full(body, error);
        ui.gap(body, 12);
        submit = ui.button(busy
                ? (register ? "Đang tạo tài khoản…" : "Đang đăng nhập…")
                : (register ? "Tạo tài khoản" : "Đăng nhập"), NIGHT, LIME, this::authenticate);
        submit.setEnabled(!busy);
        ui.full(body, submit);
        ui.gap(body, 8);
        ui.full(body, ui.button(register ? "Đã có tài khoản? Đăng nhập" : "Chưa có tài khoản? Đăng ký",
                WHITE, NIGHT, () -> openForm(!register)));
    }

    private EditText field(LinearLayout parent, String label, String hint, int type, int max) {
        ui.full(parent, ui.text(label, 14, WHITE, true));
        ui.gap(parent, 6);
        EditText input = new EditText(host);
        input.setSingleLine(true);
        input.setInputType(type);
        input.setContentDescription(label);
        input.setTextSize(16);
        input.setTextColor(WHITE);
        input.setHintTextColor(SECONDARY);
        input.setBackground(ui.surface(PANEL, 15, EDGE));
        input.setHint(hint);
        input.setFilters(new InputFilter.LengthFilter[]{new InputFilter.LengthFilter(max)});
        input.setMinHeight(ui.dp(54));
        ui.pad(input, 15, 10, 15, 10);
        ui.full(parent, input);
        return input;
    }

    private void authenticate() {
        if (busy) return;
        busy = true;
        errorMessage = "";
        if (error != null) error.setText("");
        if (submit != null) {
            submit.setEnabled(false);
            submit.setText(register ? "Đang tạo tài khoản…" : "Đang đăng nhập…");
        }
        String address = email.getText().toString();
        pendingRequestId = register
                ? accounts.startCreate(name.getText().toString(), address, password.getText(), this::onAuthResult)
                : accounts.startSignIn(address, password.getText(), this::onAuthResult);
    }

    private void onAuthResult(Accounts.Result result) {
        pendingRequestId = 0L;
        if (host.isFinishing() || host.isDestroyed()) return;
        busy = false;
        if (submit != null) {
            submit.setEnabled(true);
            submit.setText(register ? "Tạo tài khoản" : "Đăng nhập");
        }
        if (result == Accounts.Result.SUCCESS) {
            if (password != null) password.setText("");
            errorMessage = "";
            host.beginSession();
            return;
        }
        if (result == Accounts.Result.CANCELED) {
            return;
        }
        errorMessage = switch (result) {
            case INVALID_NAME -> "Hãy nhập tên hiển thị.";
            case INVALID_EMAIL -> "Hãy nhập địa chỉ email hợp lệ.";
            case WEAK_PASSWORD -> "Dùng mật khẩu từ 8 đến 128 ký tự.";
            case ALREADY_EXISTS -> "Email đã có tài khoản trên máy này. Hãy đăng nhập.";
            case WRONG_CREDENTIALS -> "Email hoặc mật khẩu trên máy này chưa đúng.";
            default -> "Chưa thể lưu phiên đăng nhập. Hãy thử lại.";
        };
        if (error != null) {
            error.setText(errorMessage);
        }
    }
}
