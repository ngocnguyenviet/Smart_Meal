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

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.BadParcelableException;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.UUID;
import vn.smartmeal.app.MealPlanner.Day;
import vn.smartmeal.app.MealPlanner.Meal;
import vn.smartmeal.app.Ui.Symbol;

public final class MainActivity extends Activity {
    private static final int WEEK = 7;
    static final int MIN_BUDGET = 1_000;
    static final int MAX_BUDGET = 2_000_000;
    static final int DEFAULT_BUDGET = 90_000;
    static final int MIN_TIME = 5;
    static final int MAX_TIME = 240;
    static final int DEFAULT_TIME = 25;
    private static final int TAKE_PHOTO = 101;
    private static final int PICK_PHOTO = 102;
    static final int MAX_PHOTO_DIMENSION = 1024;
    static final int MAX_THUMBNAIL_DIMENSION = 256;
    private static final String AUTH = "auth";
    private static final String SETUP = "setup";
    private static final String PROFILE = "profile";
    private static final String MARKET = "market";
    private static final String RECIPE = "recipe";
    private static final String PLAN = "plan";
    private static final String LOG = "log";
    private static final String JOURNAL = "journal";
    private static final String PLUS = "plus";
    private static final String SETTINGS = "settings";
    private static final String SHOPPING = "shopping";
    private static final String PANTRY = "pantry";
    private static final String[] TYPES = {"Bữa sáng", "Bữa trưa", "Bữa tối", "Bữa phụ"};
    private static final String[] WEEKDAYS = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
    private static final Locale VI = Locale.forLanguageTag("vi-VN");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d/M");
    private final NumberFormat numbers = NumberFormat.getIntegerInstance(VI);
    private final NumberFormat decimals = NumberFormat.getNumberInstance(VI);

    private Ui ui;
    private ScreenMotion motion;
    private int direction;
    private Accounts accounts;
    private Accounts.Account account;
    private AccountScreen login;
    private SetupScreen setup;
    private UserProfile profile;
    private ProfileSummary summary;
    private PlanScreen planScreen;
    private KitchenScreen kitchen;
    private Pantry pantry;
    private PantryScreen pantryScreen;
    private Market market;
    private MarketScreen marketScreen;
    private boolean listFromMarket;
    private String pantryReturnPage = PLAN;
    private boolean recipeFromPantry;
    private SharedPreferences prefs;
    private MealPlanner.Plan plan;
    private LocalDate weekStart;
    private MealJournal journal;
    private int selectedDay;
    private LocalDate journalDate;
    private boolean plus;
    private String page = PLAN;
    private ScrollView scroll;
    private Meal draftMeal;
    private String draftPhoto;
    private String draftPreviewName;
    private Bitmap draftPreviewBitmap;
    private LocalDate draftDate;
    private String draftType = TYPES[1];
    private double servings = 1;
    private SettingsDraft settingsDraft;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        decimals.setMaximumFractionDigits(2);
        FrameLayout stage = new FrameLayout(this);
        stage.setBackgroundColor(BACK);
        if (Build.VERSION.SDK_INT >= 35) {
            getWindow().setDecorFitsSystemWindows(false);
            stage.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
                        | WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(stage);
        motion = new ScreenMotion(stage);
        accounts = new Accounts(this);
        login = new AccountScreen(this, ui, accounts);
        setup = new SetupScreen(this, ui);
        summary = new ProfileSummary(this, ui);
        loadSession();
        if (state != null && sessionId().equals(state.getString("session_id"))) {
            restoreScreen(state);
        }
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accounts == null) {
            return;
        }
        Accounts.Account active = accounts.activeAccount();
        if (!sameAccount(account, active)) {
            clearDraftPhoto();
            if (login != null) {
                login.detach();
            }
            setup = new SetupScreen(this, ui);
            login = new AccountScreen(this, ui, accounts);
            loadSession();
            render();
        }
    }

    @Override
    protected void onDestroy() {
        clearDraftPreview();
        if (login != null) {
            login.detach();
        }
        super.onDestroy();
    }

    private static boolean sameAccount(Accounts.Account left, Accounts.Account right) {
        if (left == null || right == null) {
            return left == right;
        }
        return left.id.equals(right.id) && left.email.equals(right.email);
    }

    private String sessionId() {
        return account == null ? "guest" : account.id;
    }

    private void loadSession() {
        Accounts.Session session = accounts.session();
        account = session.account;
        prefs = session.preferences;
        profile = UserProfile.read(prefs);
        listFromMarket = false;
        pantryReturnPage = PLAN;
        recipeFromPantry = false;
        draftMeal = null;
        draftPhoto = null;
        clearDraftPreview();
        draftType = TYPES[1];
        servings = 1;
        settingsDraft = null;
        planScreen = new PlanScreen(this, ui);
        pantry = new Pantry(prefs);
        pantryScreen = new PantryScreen(this, ui, pantry);
        kitchen = new KitchenScreen(this, ui, pantry);
        market = new Market(prefs);
        marketScreen = new MarketScreen(this, ui, market);
        readPlan();
        journal = MealJournal.load(readString(prefs, "journal", null));
        plus = readBoolean(prefs, "plus_preview", false);
        journalDate = LocalDate.now();
        draftDate = LocalDate.now();
        if (account == null) {
            page = AUTH;
        } else if (profile == null && !readBoolean(prefs, "profile_skipped", false)) {
            setup.start(null, false);
            page = SETUP;
        } else {
            page = PLAN;
        }
    }

    private void restoreScreen(Bundle state) {
        page = state.getString("page", page);
        if (AUTH.equals(page)) login.restore(state);
        if (SETUP.equals(page)) setup.restore(state);
        settingsDraft = SETTINGS.equals(page) ? SettingsDraft.restore(state, sessionId()) : null;
        listFromMarket = state.getBoolean("list_from_market");
        pantryReturnPage = state.getString("pantry_return_page", PLAN);
        recipeFromPantry = state.getBoolean("recipe_from_pantry");
        kitchen.restoreState(state);
        pantryScreen.restoreState(state);
        marketScreen.restoreState(state);
        int restoredDay = state.getInt("selected_day", selectedDay);
        if (restoredDay >= 0 && restoredDay < WEEK) {
            selectedDay = restoredDay;
        }
        journalDate = parseDate(state.getString("journal_date"), journalDate);
        draftDate = parseDate(state.getString("draft_date"), draftDate);
        draftMeal = MealPlanner.findById(state.getString("draft_meal"));
        draftPhoto = state.getString("draft_photo");
        String restoredType = state.getString("draft_type", TYPES[1]);
        draftType = restoredType != null && !restoredType.trim().isEmpty() ? restoredType : TYPES[1];
        double restoredServings = state.getDouble("servings", 1);
        servings = Double.isFinite(restoredServings) && restoredServings >= 0.25 && restoredServings <= 5
                ? restoredServings : 1;
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("session_id", sessionId());
        state.putString("page", page);
        if (AUTH.equals(page)) login.save(state);
        if (SETUP.equals(page)) setup.save(state);
        if (SETTINGS.equals(page) && settingsDraft != null) {
            settingsDraft.save(state, sessionId());
        }
        state.putBoolean("list_from_market", listFromMarket);
        state.putString("pantry_return_page", pantryReturnPage);
        state.putBoolean("recipe_from_pantry", recipeFromPantry);
        kitchen.saveState(state);
        pantryScreen.saveState(state);
        marketScreen.saveState(state);
        state.putInt("selected_day", selectedDay);
        state.putString("journal_date", journalDate.toString());
        state.putString("draft_date", draftDate.toString());
        state.putString("draft_meal", draftMeal == null ? null : draftMeal.id);
        state.putString("draft_photo", draftPhoto);
        state.putString("draft_type", draftType);
        state.putDouble("servings", servings);
    }

    @Override
    public void onBackPressed() {
        if (AUTH.equals(page)) {
            if (!login.back()) super.onBackPressed();
            return;
        }
        if (SETUP.equals(page)) {
            setup.back();
            return;
        }
        if (PLUS.equals(page)) {
            navigate(PROFILE);
            return;
        }
        if (MARKET.equals(page) && marketScreen.back()) {
            return;
        }
        if (RECIPE.equals(page) && recipeFromPantry) {
            returnTo(PANTRY);
            return;
        }
        if (PANTRY.equals(page)) {
            returnTo(pantryReturnPage);
            return;
        }
        if (SHOPPING.equals(page) && listFromMarket) {
            openStore();
        } else if (PLAN.equals(page)) {
            super.onBackPressed();
        } else {
            navigate(PLAN);
        }
    }

    private void readPlan() {
        PlanState state = readPlanState(prefs, profile, LocalDate.now());
        weekStart = state.weekStart;
        plan = state.plan;
        selectedDay = state.selectedDay;
        if (state.needsSave) {
            savePlan();
        }
    }

    static final class PlanState {
        final LocalDate weekStart;
        final MealPlanner.Plan plan;
        final int selectedDay;
        final boolean needsSave;

        PlanState(LocalDate weekStart, MealPlanner.Plan plan, int selectedDay, boolean needsSave) {
            this.weekStart = weekStart;
            this.plan = plan;
            this.selectedDay = selectedDay;
            this.needsSave = needsSave;
        }
    }

    static PlanState readPlanState(SharedPreferences prefs, UserProfile profile, LocalDate today) {
        LocalDate storedStart = parseDate(readString(prefs, "week_start", null), null);
        int budget = readIntInRange(prefs, "budget", MIN_BUDGET, MAX_BUDGET, DEFAULT_BUDGET);
        int minutes = readIntInRange(prefs, "minutes", MIN_TIME, MAX_TIME, DEFAULT_TIME);
        boolean[] lunches = readMask(readString(prefs, "lunch_bought", ""));
        boolean[] dinners = readMask(readString(prefs, "dinner_bought", ""));
        LocalDate start;
        MealPlanner.Plan loaded;
        boolean needsSave;
        if (storedStart != null && !isWithinWeek(storedStart, today)) {
            start = today;
            loaded = MealPlanner.generate(budget, minutes, lunches, dinners, profile, start);
            needsSave = true;
        } else {
            start = storedStart != null ? storedStart : today;
            loaded = MealPlanner.restore(budget, minutes, lunches, dinners,
                    readIds(readString(prefs, "lunch_ids", "")),
                    readIds(readString(prefs, "dinner_ids", "")),
                    profile, start);
            needsSave = storedStart == null;
        }
        int dayIndex = (int) (today.toEpochDay() - start.toEpochDay());
        return new PlanState(start, loaded, dayIndex, needsSave);
    }

    static boolean isWithinWeek(LocalDate start, LocalDate today) {
        if (start == null || today == null) {
            return false;
        }
        long delta = today.toEpochDay() - start.toEpochDay();
        return delta >= 0 && delta < WEEK;
    }

    static LocalDate stepDay(LocalDate date, long days) {
        if (date == null) {
            return LocalDate.now();
        }
        try {
            return date.plusDays(days);
        } catch (java.time.DateTimeException overflow) {
            return date;
        }
    }

    static LocalDate pickerInitialDate(LocalDate date) {
        if (date == null || date.getYear() < 1900 || date.getYear() > 2100) {
            return LocalDate.now();
        }
        return date;
    }

    static String readString(SharedPreferences prefs, String key, String fallback) {
        if (prefs == null) {
            return fallback;
        }
        try {
            String value = prefs.getString(key, fallback);
            return value == null ? fallback : value;
        } catch (ClassCastException invalid) {
            return fallback;
        }
    }

    static boolean readBoolean(SharedPreferences prefs, String key, boolean fallback) {
        if (prefs == null) {
            return fallback;
        }
        try {
            return prefs.getBoolean(key, fallback);
        } catch (ClassCastException invalid) {
            return fallback;
        }
    }

    static int readIntInRange(SharedPreferences prefs, String key, int min, int max, int fallback) {
        if (prefs == null) {
            return fallback;
        }
        try {
            if (!prefs.contains(key)) {
                return fallback;
            }
            int value = prefs.getInt(key, fallback);
            return value >= min && value <= max ? value : fallback;
        } catch (ClassCastException invalid) {
            return fallback;
        }
    }

    private static boolean[] readMask(String stored) {
        boolean[] values = new boolean[WEEK];
        if (stored == null) {
            return values;
        }
        for (int i = 0; i < Math.min(stored.length(), WEEK); i++) {
            values[i] = stored.charAt(i) == '1';
        }
        return values;
    }

    private static String[] readIds(String stored) {
        if (stored == null || stored.isEmpty()) {
            return new String[WEEK];
        }
        String[] ids = stored.split(",", -1);
        return ids.length == WEEK ? ids : new String[WEEK];
    }

    private void savePlan() {
        StringBuilder lunchMask = new StringBuilder();
        StringBuilder dinnerMask = new StringBuilder();
        StringJoiner lunchIds = new StringJoiner(",");
        StringJoiner dinnerIds = new StringJoiner(",");
        for (Day day : plan.days) {
            lunchMask.append(day.lunchBought ? '1' : '0');
            dinnerMask.append(day.dinnerBought ? '1' : '0');
            lunchIds.add(day.lunch == null ? "" : day.lunch.id);
            dinnerIds.add(day.dinner == null ? "" : day.dinner.id);
        }
        prefs.edit().putString("week_start", weekStart.toString())
                .putInt("budget", plan.dailyBudget).putInt("minutes", plan.maxCookingMinutes)
                .putString("lunch_bought", lunchMask.toString())
                .putString("dinner_bought", dinnerMask.toString())
                .putString("lunch_ids", lunchIds.toString()).putString("dinner_ids", dinnerIds.toString())
                .apply();
    }

    static LocalDate parseDate(String stored, LocalDate fallback) {
        if (stored == null) {
            return fallback;
        }
        try {
            return LocalDate.parse(stored);
        } catch (DateTimeParseException invalid) {
            return fallback;
        }
    }

    void beginSession() {
        clearDraftPhoto();
        login.detach();
        setup = new SetupScreen(this, ui);
        login = new AccountScreen(this, ui, accounts);
        loadSession();
        transition(1);
    }

    void guestSession() {
        clearDraftPhoto();
        login.detach();
        accounts.signOut();
        setup = new SetupScreen(this, ui);
        login = new AccountScreen(this, ui, accounts);
        loadSession();
        page = PLAN;
        transition(1);
    }

    void endSession() {
        clearDraftPhoto();
        login.detach();
        accounts.signOut();
        setup = new SetupScreen(this, ui);
        login = new AccountScreen(this, ui, accounts);
        loadSession();
        transition(-1);
    }

    void editProfile() {
        setup.start(profile, true);
        navigate(SETUP);
    }

    void cancelSetup() {
        navigate(PROFILE);
    }

    void skipSetup() {
        prefs.edit().putBoolean("profile_skipped", true).apply();
        navigate(PLAN);
    }

    void openPlus() {
        navigate(PLUS);
    }

    private MealPlanner.Plan suggestion(UserProfile draft) {
        return MealPlanner.generate(plan.dailyBudget, plan.maxCookingMinutes,
                readMask(readString(prefs, "lunch_bought", "")),
                readMask(readString(prefs, "dinner_bought", "")),
                draft, weekStart);
    }

    void previewProfile(LinearLayout body, UserProfile draft) {
        summary.show(body, draft, account, suggestion(draft), weekStart, true);
    }

    void applyProfile(UserProfile draft) {
        profile = draft;
        prefs.edit().putString("profile_v1", draft.encode()).remove("profile_skipped").apply();
        plan = suggestion(draft);
        savePlan();
        navigate(PLAN);
        message("Đã cập nhật hồ sơ và thực đơn");
    }

    private void navigate(String target) {
        if (!SETTINGS.equals(target)) {
            settingsDraft = null;
        }
        int from = tabIndex(page);
        int to = tabIndex(target);
        boolean back = PLAN.equals(target) || PROFILE.equals(target) && (PLUS.equals(page) || SETUP.equals(page));
        page = target;
        transition(from >= 0 && to >= 0 ? Integer.compare(to, from) : back ? -1 : 1);
    }

    private int tabIndex(String id) {
        return switch (id) {
            case PLAN -> 0;
            case MARKET -> 1;
            case LOG -> 2;
            case JOURNAL -> 3;
            case PROFILE -> 4;
            default -> -1;
        };
    }

    void transition(int delta) {
        View focus = getCurrentFocus();
        if (focus != null) {
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
        direction = delta;
        render();
    }

    void refresh() {
        int position = scroll.getScrollY();
        render();
        scroll.post(() -> scroll.scrollTo(0, position));
    }

    void render() {
        LinearLayout root = ui.col();
        boolean dark = AUTH.equals(page) || SETUP.equals(page);
        int background = dark ? AccountScreen.NIGHT : BACK;
        root.setBackgroundColor(background);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(dark ? background : Build.VERSION.SDK_INT >= 27 ? WHITE : DARK);
        int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= 27) light |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : light);
        if (SETUP.equals(page)) ui.full(root, setup.header());
        else if (!dark) ui.full(root, header());

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout content = ui.col();
        ui.pad(content, 18, 5, 18, 26);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        switch (page) {
            case AUTH -> login.show(content);
            case SETUP -> setup.show(content);
            case PROFILE -> summary.show(content, profile, account, plan, weekStart, false);
            case LOG -> showLog(content);
            case JOURNAL -> showJournal(content);
            case PLUS -> showPlus(content);
            case SETTINGS -> showSettings(content);
            case MARKET -> marketScreen.show(content);
            case PANTRY -> pantryScreen.show(content, plan.dailyBudget, plan.maxCookingMinutes);
            case RECIPE -> kitchen.showRecipe(content, recipeFromPantry);
            case SHOPPING -> kitchen.showList(content, plan, selectedDay, dayLabel(weekStart.plusDays(selectedDay)));
            default -> planScreen.show(content, plan, weekStart, selectedDay, profile);
        }
        if (SETUP.equals(page)) {
            ui.full(root, setup.footer());
        } else if (RECIPE.equals(page) || SHOPPING.equals(page)) {
            ui.full(root, kitchen.footer());
        } else if (MARKET.equals(page) && marketScreen.hasCartFooter()) {
            ui.full(root, marketScreen.cartFooter());
        } else if (!dark) {
            ui.full(root, navigation());
        }
        motion.display(root, scroll, direction, RECIPE.equals(page) || LOG.equals(page));
        direction = 0;
    }

    boolean isCompactLayout() {
        return getResources().getConfiguration().screenWidthDp < 360
                || getResources().getConfiguration().fontScale > 1.1f;
    }

    private View header() {
        boolean compact = isCompactLayout();
        LinearLayout header = ui.row();
        ui.pad(header, compact ? 12 : 18, 6, compact ? 12 : 18, 7);
        boolean nested = PLUS.equals(page) || RECIPE.equals(page) || SHOPPING.equals(page)
                || PANTRY.equals(page) || SETTINGS.equals(page)
                || (MARKET.equals(page) && !marketScreen.atStore());
        if (nested) {
            header.addView(iconButton(Symbol.CHEVRON_LEFT, "Quay lại", this::onBackPressed),
                    ui.dp(48), ui.dp(48));
        } else {
            int markSize = compact ? 32 : 36;
            FrameLayout mark = new FrameLayout(this);
            mark.setBackground(ui.surface(GREEN, compact ? 10 : 12, 0));
            mark.addView(ui.icon(Symbol.LEAF, WHITE), new FrameLayout.LayoutParams(
                    ui.dp(20), ui.dp(20), Gravity.CENTER));
            header.addView(mark, ui.dp(markSize), ui.dp(markSize));
            ui.gap(header, compact ? 7 : 9);
        }
        TextView brand = ui.text("SmartMeal", compact ? 17 : 21, INK, true);
        brand.setMaxLines(1);
        brand.setEllipsize(TextUtils.TruncateAt.END);
        ui.share(header, brand);
        if (MARKET.equals(page) && marketScreen.atStore()) {
            header.addView(marketScreen.cartButton());
        }
        if (PLAN.equals(page)) {
            TextView settings = ui.button("Tuỳ chỉnh", GREEN, SOFT, this::openSettings);
            if (compact) {
                ui.pad(settings, 9, 8, 9, 8);
            }
            settings.setMaxLines(1);
            header.addView(settings);
            ui.gap(header, compact ? 2 : 5);
        }
        if (PLAN.equals(page) || RECIPE.equals(page) || SHOPPING.equals(page)) {
            int count = 0;
            for (Market.CartLine line : market.cart()) {
                count += line.quantity;
            }
            LinearLayout cart = ui.row();
            ui.action(cart, BACK, 12, 0, this::openCart);
            cart.setGravity(Gravity.CENTER);
            cart.setMinimumWidth(ui.dp(48));
            cart.setMinimumHeight(ui.dp(48));
            ui.iconInto(cart, Symbol.BAG, GREEN, 23);
            if (count > 0) {
                ui.gap(cart, 3);
                cart.addView(ui.text(count > 99 ? "99+" : String.valueOf(count), 13, GREEN, true));
            }
            cart.setContentDescription("Giỏ hàng, " + count + " gói");
            header.addView(cart);
        }
        header.setMinimumHeight(ui.dp(57));
        return header;
    }

    private View navigation() {
        LinearLayout nav = ui.row();
        ui.pad(nav, 8, 6, 8, 5);
        nav.setBackgroundColor(WHITE);
        nav.setElevation(ui.dp(5));
        addTab(nav, PLAN, "Thực đơn", Symbol.PLAN);
        addTab(nav, MARKET, "Đi chợ", Symbol.BAG);
        addTab(nav, LOG, "Ghi bữa", Symbol.CAMERA);
        addTab(nav, JOURNAL, "Nhật ký", Symbol.JOURNAL);
        addTab(nav, PROFILE, "Hồ sơ", Symbol.PERSON);
        return nav;
    }

    private void addTab(LinearLayout nav, String tab, String title, Symbol symbol) {
        String section = PANTRY.equals(page) ? pantryReturnPage : page;
        boolean selected = tab.equals(section) || (PROFILE.equals(tab) && PLUS.equals(section))
                || (PLAN.equals(tab) && (SETTINGS.equals(section) || SHOPPING.equals(section) && !listFromMarket))
                || (MARKET.equals(tab) && SHOPPING.equals(section) && listFromMarket);
        LinearLayout item = ui.col();
        item.setGravity(Gravity.CENTER);
        item.setMinimumHeight(ui.dp(54));
        boolean camera = LOG.equals(tab);
        ui.action(item, camera ? GREEN : selected ? SOFT : WHITE, 16, 0, () -> {
            if (MARKET.equals(tab)) {
                openStore();
            } else {
                navigate(tab);
            }
        });
        int color = camera ? WHITE : selected ? GREEN : MUTED;
        ui.iconInto(item, symbol, color, 21);
        ui.gap(item, 4);
        TextView label = ui.text(title, 12, color, selected);
        label.setGravity(Gravity.CENTER);
        item.addView(label);
        item.setContentDescription(title);
        item.setSelected(selected);
        ui.share(nav, item);
    }

    void openSettings() {
        settingsDraft = SettingsDraft.fromPlan(plan);
        navigate(SETTINGS);
    }

    void chooseDay(int index) {
        int delta = Integer.compare(index, selectedDay);
        selectedDay = index;
        transition(delta);
    }

    void openRecipe(Meal meal, boolean dinner) {
        recipeFromPantry = false;
        kitchen.openRecipe(meal, dinner, 1);
        navigate(RECIPE);
    }

    void openPantry() {
        pantryReturnPage = page;
        navigate(PANTRY);
    }

    void openPantryRecipe(Meal meal, int portions) {
        recipeFromPantry = true;
        kitchen.openRecipe(meal, false, portions);
        navigate(RECIPE);
    }

    private void returnTo(String destination) {
        page = destination;
        transition(-1);
    }

    void scrollToSteps() {
        View steps = findViewById(R.id.cooking_steps);
        scroll.smoothScrollTo(0, steps.getTop());
    }

    void logPlannedMeal(Meal meal, boolean dinner) {
        clearDraftPhoto();
        draftMeal = meal;
        draftDate = RECIPE.equals(page) && recipeFromPantry ? LocalDate.now() : weekStart.plusDays(selectedDay);
        draftType = dinner ? TYPES[2] : TYPES[1];
        servings = 1;
        navigate(LOG);
    }

    void showShoppingList() {
        listFromMarket = MARKET.equals(page);
        kitchen.openList();
        navigate(SHOPPING);
    }

    void openStore() {
        marketScreen.openStore();
        navigate(MARKET);
    }

    private void openCart() {
        marketScreen.openCart();
        navigate(MARKET);
    }

    void addToCart(List<Recipes.Ingredient> items) {
        if (items == null || items.isEmpty()) {
            message("Hãy chọn nguyên liệu cần mua.");
            return;
        }
        try {
            int added = market.addIngredients(items);
            if (added == 0) {
                message("Hãy chọn nguyên liệu cần mua.");
                return;
            }
            openCart();
            message("Đã thêm " + added + " gói theo quy cách cửa hàng");
        } catch (IllegalArgumentException rejected) {
            String detail = rejected.getMessage();
            message(detail == null || detail.trim().isEmpty()
                    ? "Không thể thêm vào giỏ hàng. Giỏ hàng chưa thay đổi." : detail);
        }
    }

    void openWinMart() {
        openLink("https://winmart.vn/");
    }

    void openNearbyStores() {
        openLink("https://www.google.com/maps/search/?api=1&query="
                + Uri.encode("siêu thị và cửa hàng tạp hóa gần đây"));
    }

    boolean copyToClipboard(String label, CharSequence text) {
        ClipboardManager clipboard = getSystemService(ClipboardManager.class);
        if (clipboard == null) {
            return false;
        }
        try {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
            return true;
        } catch (SecurityException | IllegalArgumentException | IllegalStateException denied) {
            return false;
        }
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException unavailable) {
            boolean copied = copyToClipboard("SmartMeal", url);
            message(copied ? "Không mở được liên kết. Đã sao chép đường dẫn."
                    : "Không mở được liên kết trên thiết bị này.");
        }
    }

    private LinearLayout metric(String caption, String amount, int accent, int background) {
        LinearLayout metric = ui.card(background);
        ui.full(metric, ui.text(caption, 12, accent, false));
        ui.gap(metric, 7);
        ui.full(metric, ui.text(amount, 19, accent, true));
        return metric;
    }

    void swap(boolean dinner) {
        MealPlanner.Plan changed = MealPlanner.swap(plan, selectedDay, dinner);
        if (changed == plan) {
            message("Chưa có món thay thế phù hợp với ngân sách và thời gian.");
        } else {
            plan = changed;
            savePlan();
            refresh();
        }
    }

    private void showSettings(LinearLayout content) {
        if (settingsDraft == null) {
            settingsDraft = SettingsDraft.fromPlan(plan);
        }
        SettingsDraft draft = settingsDraft;
        boolean compact = isCompactLayout();
        sectionTitle(content, "Tuỳ chỉnh thực đơn", "Ngân sách áp dụng cho bữa trưa và tối của một người.");
        LinearLayout limits = ui.card(WHITE);
        EditText budget = numberField(limits, "Ngân sách mỗi ngày (đ)", draft.budgetText);
        budget.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (settingsDraft == draft) {
                    draft.budgetText = s.toString();
                }
            }
        });
        ui.gap(limits, 13);
        EditText minutes = numberField(limits, "Thời gian nấu tối đa (phút/món)", draft.minutesText);
        minutes.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (settingsDraft == draft) {
                    draft.minutesText = s.toString();
                }
            }
        });
        ui.full(content, limits);
        ui.gap(content, 18);
        ui.full(content, ui.text("Lịch ăn trong tuần", 20, INK, true));
        ui.gap(content, 5);
        ui.full(content, ui.text("Chạm vào từng bữa để đổi giữa tự nấu và ăn ngoài.", 13, MUTED, false));
        ui.gap(content, 11);

        for (int i = 0; i < WEEK; i++) {
            int index = i;
            if (compact) {
                LinearLayout row = ui.col();
                ui.pad(row, 10, 8, 10, 8);
                row.setBackground(ui.surface(WHITE, 12, BORDER));
                ui.full(row, ui.text(dayLabel(weekStart.plusDays(i)), 14, INK, true));
                ui.gap(row, 7);
                LinearLayout buttons = ui.row();
                ui.share(buttons, modeButton("Trưa", draft.lunchBought, index));
                ui.gap(buttons, 8);
                ui.share(buttons, modeButton("Tối", draft.dinnerBought, index));
                ui.full(row, buttons);
                ui.full(content, row);
            } else {
                LinearLayout row = ui.row();
                ui.pad(row, 10, 6, 7, 6);
                row.setBackground(ui.surface(WHITE, 12, BORDER));
                ui.share(row, ui.text(dayLabel(weekStart.plusDays(i)), 13, INK, true));
                row.addView(modeButton("Trưa", draft.lunchBought, index));
                ui.gap(row, 5);
                row.addView(modeButton("Tối", draft.dinnerBought, index));
                ui.full(content, row);
            }
            ui.gap(content, 6);
        }
        ui.gap(content, 6);
        ui.full(content, ui.button("Cập nhật thực đơn", WHITE, GREEN, () -> applySettings(draft, budget, minutes)));
    }

    private void applySettings(SettingsDraft draft, EditText budget, EditText minutes) {
        if (!SETTINGS.equals(page) || settingsDraft != draft) {
            return;
        }
        int newBudget = readNumber(budget, MIN_BUDGET, MAX_BUDGET, "Nhập từ 1.000 đến 2.000.000 đ");
        int newMinutes = readNumber(minutes, MIN_TIME, MAX_TIME, "Nhập từ 5 đến 240 phút");
        if (newBudget < 0 || newMinutes < 0) {
            return;
        }
        settingsDraft = null;
        plan = MealPlanner.generate(newBudget, newMinutes, draft.lunchCopy(), draft.dinnerCopy(),
                profile, weekStart);
        savePlan();
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(budget.getWindowToken(), 0);
        }
        navigate(PLAN);
        message("Đã cập nhật thực đơn");
    }

    private EditText numberField(LinearLayout parent, String label, String value) {
        ui.full(parent, ui.text(label, 13, MUTED, true));
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(18);
        field.setTextColor(INK);
        field.setContentDescription(label);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setText(value == null ? "" : value);
        ui.full(parent, field);
        return field;
    }

    private int readNumber(EditText field, int min, int max, String error) {
        try {
            int value = Integer.parseInt(field.getText().toString().trim());
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException invalid) {
            // Set the same field error for empty and out-of-range values.
        }
        field.setError(error);
        field.requestFocus();
        return -1;
    }

    private TextView modeButton(String slot, boolean[] values, int index) {
        TextView button = ui.text("", 12, GREEN, true);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(ui.dp(48));
        button.setMaxLines(2);
        ui.pad(button, 8, 8, 8, 8);
        updateModeButton(button, slot, values, index);
        return button;
    }

    private void updateModeButton(TextView button, String slot, boolean[] values, int index) {
        boolean bought = values[index];
        button.setText(getString(bought ? R.string.eat_out : R.string.home_cooking, slot));
        button.setTextColor(bought ? AMBER : GREEN);
        ui.action(button, bought ? GOLD : SOFT, 10, 0, () -> {
            values[index] = !values[index];
            updateModeButton(button, slot, values, index);
        });
    }

    static final class SettingsDraft {
        private static final String KEY_SESSION = "settings_draft_session";
        private static final String KEY_BUDGET = "settings_draft_budget";
        private static final String KEY_MINUTES = "settings_draft_minutes";
        private static final String KEY_LUNCH = "settings_draft_lunch";
        private static final String KEY_DINNER = "settings_draft_dinner";

        String budgetText;
        String minutesText;
        final boolean[] lunchBought;
        final boolean[] dinnerBought;

        SettingsDraft(String budgetText, String minutesText, boolean[] lunchBought, boolean[] dinnerBought) {
            this.budgetText = budgetText == null ? "" : budgetText;
            this.minutesText = minutesText == null ? "" : minutesText;
            this.lunchBought = copyMask(lunchBought);
            this.dinnerBought = copyMask(dinnerBought);
        }

        static SettingsDraft fromPlan(MealPlanner.Plan source) {
            boolean[] lunch = new boolean[WEEK];
            boolean[] dinner = new boolean[WEEK];
            for (int i = 0; i < Math.min(source.days.size(), WEEK); i++) {
                Day day = source.days.get(i);
                lunch[i] = day.lunchBought;
                dinner[i] = day.dinnerBought;
            }
            return new SettingsDraft(String.format(VI, "%d", source.dailyBudget),
                    String.format(VI, "%d", source.maxCookingMinutes), lunch, dinner);
        }

        boolean[] lunchCopy() {
            return copyMask(lunchBought);
        }

        boolean[] dinnerCopy() {
            return copyMask(dinnerBought);
        }

        void save(Bundle out, String sessionId) {
            out.putString(KEY_SESSION, sessionId);
            out.putString(KEY_BUDGET, budgetText);
            out.putString(KEY_MINUTES, minutesText);
            out.putBooleanArray(KEY_LUNCH, copyMask(lunchBought));
            out.putBooleanArray(KEY_DINNER, copyMask(dinnerBought));
        }

        static SettingsDraft restore(Bundle state, String sessionId) {
            if (state == null || sessionId == null || !sessionId.equals(state.getString(KEY_SESSION))) {
                return null;
            }
            if (!state.containsKey(KEY_BUDGET) || !state.containsKey(KEY_MINUTES)) {
                return null;
            }
            return new SettingsDraft(
                    state.getString(KEY_BUDGET, ""),
                    state.getString(KEY_MINUTES, ""),
                    state.getBooleanArray(KEY_LUNCH),
                    state.getBooleanArray(KEY_DINNER));
        }

        private static boolean[] copyMask(boolean[] source) {
            boolean[] copy = new boolean[WEEK];
            if (source != null) {
                System.arraycopy(source, 0, copy, 0, Math.min(source.length, WEEK));
            }
            return copy;
        }
    }

    private void showLog(LinearLayout content) {
        sectionTitle(content, "Ghi bữa ăn", "Chụp ảnh nếu muốn, rồi chọn món và khẩu phần.");
        LinearLayout photos = ui.card(WHITE);
        Bitmap preview = draftPreview();
        if (preview != null) {
            ImageView image = mealPhoto(preview, "Ảnh bữa ăn");
            photos.addView(image, new LinearLayout.LayoutParams(-1, ui.dp(162)));
            ui.gap(photos, 10);
        } else {
            LinearLayout intro = ui.row();
            ui.iconInto(intro, Symbol.CAMERA, GREEN, 26);
            ui.gap(intro, 11);
            ui.share(intro, ui.text("Ảnh bữa ăn", 16, INK, true));
            ui.full(photos, intro);
            ui.gap(photos, 13);
        }
        LinearLayout photosActions = ui.row();
        ui.share(photosActions, ui.button("Chụp ảnh", WHITE, GREEN, this::takePhoto));
        ui.gap(photosActions, 8);
        ui.share(photosActions, ui.button("Chọn ảnh", GREEN, SOFT, this::choosePhoto));
        ui.full(photos, photosActions);
        if (preview != null) {
            ui.gap(photos, 5);
            ui.full(photos, ui.button("Bỏ ảnh", MUTED, BACK, () -> {
                clearDraftPhoto();
                refresh();
            }));
        }
        ui.full(content, photos);
        ui.gap(content, 11);

        LinearLayout portions = ui.card(WHITE);
        ui.full(portions, ui.text("Món ăn", 13, MUTED, true));
        ui.gap(portions, 6);
        LinearLayout selection = ui.row();
        if (draftMeal != null) {
            selection.addView(ui.dishPhoto(draftMeal, 12), ui.dp(54), ui.dp(54));
            ui.gap(selection, 10);
        }
        ui.share(selection, ui.button(draftMeal == null ? "Tìm món Việt" : draftMeal.name,
                GREEN, SOFT, this::selectMeal));
        ui.full(portions, selection);
        if (draftMeal != null) {
            ui.gap(portions, 7);
            ui.full(portions, ui.text("Khẩu phần mẫu · " + draftMeal.portion, 13, MUTED, false));
        }
        ui.gap(portions, 11);
        LinearLayout quantity = ui.row();
        ui.share(quantity, ui.text("Số phần", 15, INK, true));
        TextView less = ui.button("−", GREEN, BACK, () -> changeServing(-0.25));
        less.setMinWidth(ui.dp(48));
        less.setContentDescription("Giảm khẩu phần");
        quantity.addView(less);
        TextView amount = ui.text(decimals.format(servings), 17, INK, true);
        amount.setGravity(Gravity.CENTER);
        amount.setMinWidth(ui.dp(48));
        quantity.addView(amount, -2, -2);
        TextView more = ui.button("+", GREEN, SOFT, () -> changeServing(0.25));
        more.setMinWidth(ui.dp(48));
        more.setContentDescription("Tăng khẩu phần");
        quantity.addView(more);
        ui.full(portions, quantity);
        ui.gap(portions, 10);
        LinearLayout when = ui.row();
        ui.share(when, ui.button(dayLabel(draftDate), GREEN, BACK, this::pickDraftDate));
        ui.gap(when, 8);
        ui.share(when, ui.button(draftType, GREEN, BACK, this::pickDraftType));
        ui.full(portions, when);
        ui.full(content, portions);
        ui.gap(content, 11);
        if (draftMeal != null) {
            LinearLayout estimate = metric("Năng lượng ước tính",
                    "~" + numbers.format(Math.round(servings * draftMeal.kcal)) + " kcal", GREEN, SOFT);
            if (plus) {
                ui.gap(estimate, 7);
                ui.full(estimate, ui.text(macroText(servings * draftMeal.protein, servings * draftMeal.carbs,
                        servings * draftMeal.fat), 13, DARK, false));
            }
            ui.full(content, estimate);
            ui.gap(content, 11);
        }
        ui.full(content, ui.button("Lưu vào nhật ký", WHITE, GREEN, this::saveEntry));
    }

    private ImageView mealPhoto(Bitmap bitmap, String title) {
        ImageView image = new ImageView(this);
        image.setBackground(ui.surface(SOFT, 12, 0));
        image.setClipToOutline(true);
        image.setImageBitmap(bitmap);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription(title);
        return image;
    }

    private void selectMeal() {
        LinearLayout searchPanel = ui.col();
        ui.pad(searchPanel, 18, 6, 18, 0);
        EditText query = new EditText(this);
        query.setSingleLine(true);
        query.setTextSize(16);
        query.setHint("Tìm theo tên món");
        ui.full(searchPanel, query);
        ScrollView resultScroll = new ScrollView(this);
        LinearLayout list = ui.col();
        resultScroll.addView(list);
        searchPanel.addView(resultScroll, new LinearLayout.LayoutParams(-1, ui.dp(300)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Chọn món Việt")
                .setView(searchPanel).setNegativeButton("Đóng", null).create();
        showMealMatches(list, "", dialog);
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                showMealMatches(list, s.toString(), dialog);
                resultScroll.scrollTo(0, 0);
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        dialog.show();
    }

    private void showMealMatches(LinearLayout list, String query, AlertDialog dialog) {
        list.removeAllViews();
        List<Meal> matches = MealPlanner.search(query);
        if (matches.isEmpty()) {
            ui.gap(list, 12);
            ui.full(list, ui.text("Chưa tìm thấy món. Thử một tên ngắn hơn.", 14, MUTED, false));
        }
        for (Meal meal : matches) {
            TextView option = ui.button(meal.name + "  ·  ~" + meal.kcal + " kcal", INK, BACK, () -> {
                draftMeal = meal;
                servings = 1;
                dialog.dismiss();
                refresh();
            });
            option.setGravity(Gravity.CENTER_VERTICAL);
            ui.gap(list, 5);
            ui.full(list, option);
        }
    }

    private void changeServing(double step) {
        servings = Math.max(0.25, Math.min(5, servings + step));
        refresh();
    }

    private void pickDraftType() {
        new AlertDialog.Builder(this).setTitle("Chọn bữa")
                .setItems(TYPES, (dialog, index) -> {
                    draftType = TYPES[index];
                    refresh();
                }).show();
    }

    private void pickDraftDate() {
        LocalDate initial = pickerInitialDate(draftDate);
        new DatePickerDialog(this, (picker, year, month, day) -> {
            draftDate = LocalDate.of(year, month + 1, day);
            refresh();
        }, initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    private void takePhoto() {
        try {
            startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), TAKE_PHOTO);
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException unavailable) {
            message("Không mở được camera. Bạn có thể chọn ảnh có sẵn hoặc ghi món thủ công.");
        }
    }

    private void choosePhoto() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        try {
            startActivityForResult(intent, PICK_PHOTO);
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException unavailable) {
            message("Không mở được ứng dụng chọn ảnh. Bạn có thể ghi món thủ công.");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || (request != TAKE_PHOTO && request != PICK_PHOTO)) {
            return;
        }
        if (data == null) {
            message("Chưa lấy được ảnh. Hãy thử lại hoặc chọn ảnh có sẵn.");
            return;
        }
        try {
            Bitmap bitmap;
            if (request == TAKE_PHOTO) {
                Bitmap raw = readCameraThumbnail(data);
                if (raw == null) {
                    message("Chưa đọc được ảnh từ camera. Hãy thử lại hoặc ghi món thủ công.");
                    return;
                }
                bitmap = transformPhoto(raw, ExifInterface.ORIENTATION_NORMAL, MAX_PHOTO_DIMENSION, false);
            } else {
                Uri uri = data.getData();
                if (!isAllowedGalleryUri(uri)) {
                    message("Chỉ hỗ trợ chọn ảnh nội bộ từ ứng dụng ảnh. Hãy thử ảnh khác.");
                    return;
                }
                bitmap = decodeSelectedPhoto(uri);
            }
            if (bitmap == null || bitmap.isRecycled() || bitmap.getWidth() <= 0 || bitmap.getHeight() <= 0) {
                message("Chưa đọc được ảnh. Hãy thử ảnh khác.");
                return;
            }
            stagePhoto(bitmap);
            refresh();
        } catch (IOException | SecurityException | IllegalArgumentException
                 | IllegalStateException | OutOfMemoryError failure) {
            message("Không thể mở hoặc lưu ảnh. Hãy thử lại hoặc ghi món thủ công.");
        }
    }

    static Bitmap readCameraThumbnail(Intent data) {
        if (data == null) {
            return null;
        }
        Object photo;
        try {
            Bundle extras = data.getExtras();
            photo = extras == null ? null : extras.get("data");
        } catch (BadParcelableException malformed) {
            return null;
        }
        if (!(photo instanceof Bitmap raw) || raw.isRecycled()
                || raw.getWidth() <= 0 || raw.getHeight() <= 0) {
            return null;
        }
        return raw;
    }

    static boolean isContentScheme(String scheme) {
        return "content".equalsIgnoreCase(scheme);
    }

    static boolean isAllowedGalleryUri(Uri uri) {
        if (uri == null || !isContentScheme(uri.getScheme())) {
            return false;
        }
        String authority = uri.getAuthority();
        return authority != null && !authority.trim().isEmpty();
    }

    static int computeSampleSize(int width, int height, int maxDimension) {
        if (width <= 0 || height <= 0 || maxDimension <= 0) {
            return 1;
        }
        int longest = Math.max(width, height);
        int sample = 1;
        while (longest / sample > maxDimension) {
            sample *= 2;
        }
        return sample;
    }

    static float computeScale(int width, int height, int maxDimension) {
        int longest = Math.max(width, height);
        if (longest <= 0 || maxDimension <= 0 || longest <= maxDimension) {
            return 1f;
        }
        return (float) maxDimension / (float) longest;
    }

    static int readExifOrientation(InputStream input) {
        if (input == null) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
        try {
            ExifInterface exif = new ExifInterface(input);
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException ignored) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    static int readExifOrientation(String path) {
        if (path == null || path.isEmpty()) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
        try {
            ExifInterface exif = new ExifInterface(path);
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException ignored) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    static Matrix exifMatrix(int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f);
            case ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f);
            case ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f);
                matrix.postScale(-1f, 1f);
            }
            case ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f);
                matrix.postScale(-1f, 1f);
            }
            case ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f);
            case ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f);
                matrix.postScale(-1f, 1f);
            }
            case ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f);
            default -> {
                return null;
            }
        }
        return matrix;
    }

    static Bitmap transformPhoto(Bitmap source, int orientation, int maxDimension, boolean recycleSource) {
        if (source == null || source.isRecycled()) {
            return null;
        }
        Matrix matrix = exifMatrix(orientation);
        float scale = computeScale(source.getWidth(), source.getHeight(), maxDimension);
        if (matrix == null && scale >= 1f) {
            return source;
        }
        if (matrix == null) {
            matrix = new Matrix();
        }
        if (scale < 1f) {
            matrix.postScale(scale, scale);
        }
        Bitmap transformed = Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
        if (recycleSource && transformed != source) {
            source.recycle();
        }
        return transformed;
    }

    static Bitmap decodeFileBounded(File file, int maxDimension) {
        if (file == null || !file.isFile() || maxDimension <= 0) {
            return null;
        }
        try {
            String path = file.getPath();
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, options);
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                return null;
            }
            int orientation = readExifOrientation(path);
            options.inJustDecodeBounds = false;
            options.inSampleSize = computeSampleSize(options.outWidth, options.outHeight, maxDimension);
            Bitmap decoded = BitmapFactory.decodeFile(path, options);
            if (decoded == null) {
                return null;
            }
            return transformPhoto(decoded, orientation, maxDimension, true);
        } catch (IllegalArgumentException | OutOfMemoryError failure) {
            return null;
        }
    }

    private Bitmap decodeSelectedPhoto(Uri uri) throws IOException {
        if (!isAllowedGalleryUri(uri)) {
            return null;
        }
        if (Build.VERSION.SDK_INT >= 28) {
            android.graphics.ImageDecoder.Source source =
                    android.graphics.ImageDecoder.createSource(getContentResolver(), uri);
            Bitmap decoded = android.graphics.ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
                int sample = computeSampleSize(info.getSize().getWidth(), info.getSize().getHeight(),
                        MAX_PHOTO_DIMENSION);
                decoder.setTargetSampleSize(sample);
                decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
            });
            return decoded == null ? null : transformPhoto(decoded, ExifInterface.ORIENTATION_NORMAL,
                    MAX_PHOTO_DIMENSION, true);
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) {
                return null;
            }
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null;
        }
        int orientation;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            orientation = readExifOrientation(input);
        } catch (IOException ignored) {
            orientation = ExifInterface.ORIENTATION_NORMAL;
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = computeSampleSize(options.outWidth, options.outHeight, MAX_PHOTO_DIMENSION);
        Bitmap decoded;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) {
                return null;
            }
            decoded = BitmapFactory.decodeStream(input, null, options);
        }
        if (decoded == null) {
            return null;
        }
        return transformPhoto(decoded, orientation, MAX_PHOTO_DIMENSION, true);
    }

    private Bitmap draftPreview() {
        if (draftPhoto == null) {
            clearDraftPreview();
            return null;
        }
        if (draftPhoto.equals(draftPreviewName) && draftPreviewBitmap != null && !draftPreviewBitmap.isRecycled()) {
            return draftPreviewBitmap;
        }
        clearDraftPreview();
        Bitmap decoded = decodeFileBounded(new File(getCacheDir(), draftPhoto), MAX_PHOTO_DIMENSION);
        if (decoded == null) {
            clearDraftPhoto();
            return null;
        }
        draftPreviewName = draftPhoto;
        draftPreviewBitmap = decoded;
        return decoded;
    }

    private void clearDraftPreview() {
        draftPreviewName = null;
        draftPreviewBitmap = null;
    }

    private void stagePhoto(Bitmap image) throws IOException {
        File photo = new File(getCacheDir(), UUID.randomUUID() + ".jpg");
        try (FileOutputStream output = new FileOutputStream(photo)) {
            if (!image.compress(Bitmap.CompressFormat.JPEG, 84, output)) {
                throw new IOException("Could not encode meal photo");
            }
        } catch (IOException failed) {
            photo.delete();
            throw failed;
        }
        clearDraftPhoto();
        draftPhoto = photo.getName();
    }

    private void clearDraftPhoto() {
        clearDraftPreview();
        if (draftPhoto != null) {
            new File(getCacheDir(), draftPhoto).delete();
            draftPhoto = null;
        }
    }

    private File journalPhoto(String name) {
        File photos = new File(getFilesDir(), "meal_photos");
        return new File(account == null ? photos : new File(photos, account.id), name);
    }

    private void saveEntry() {
        if (draftMeal == null) {
            message("Chọn món ăn trước khi lưu.");
            return;
        }
        if (draftPhoto != null) {
            File photo = journalPhoto(draftPhoto);
            try {
                Files.createDirectories(photo.getParentFile().toPath());
                Files.copy(new File(getCacheDir(), draftPhoto).toPath(), photo.toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException failure) {
                message("Không lưu được ảnh. Bạn có thể thử lại hoặc bỏ ảnh.");
                return;
            }
        }
        MealJournal.Entry entry = journal.add(draftMeal.id, servings, draftDate, draftType, draftPhoto);
        if (!prefs.edit().putString("journal", journal.serialize()).commit()) {
            journal.remove(entry.id);
            if (draftPhoto != null) {
                journalPhoto(draftPhoto).delete();
            }
            message("Chưa lưu được nhật ký. Hãy thử lại.");
            return;
        }
        journalDate = draftDate;
        clearDraftPhoto();
        draftMeal = null;
        draftDate = LocalDate.now();
        draftType = TYPES[1];
        servings = 1;
        navigate(JOURNAL);
        message("Đã lưu bữa ăn");
    }

    private void showJournal(LinearLayout content) {
        sectionTitle(content, "Nhật ký ăn uống", "Xem các bữa đã lưu và tổng calo ước tính.");
        LinearLayout day = ui.card(WHITE);
        LinearLayout controls = ui.row();
        controls.addView(iconButton(Symbol.CHEVRON_LEFT, "Ngày trước", () -> {
            journalDate = stepDay(journalDate, -1);
            refresh();
        }), ui.dp(48), ui.dp(48));
        TextView date = ui.text(dayLabel(journalDate), 17, INK, true);
        date.setGravity(Gravity.CENTER);
        ui.action(date, WHITE, 11, 0, this::pickJournalDate);
        date.setMinHeight(ui.dp(48));
        ui.share(controls, date);
        controls.addView(iconButton(Symbol.CHEVRON_RIGHT, "Ngày sau", () -> {
            journalDate = stepDay(journalDate, 1);
            refresh();
        }), ui.dp(48), ui.dp(48));
        ui.full(day, controls);
        ui.full(content, day);
        ui.gap(content, 11);

        MealJournal.Summary daySummary = journal.summarize(journalDate);
        LinearLayout total;
        if (daySummary.isUnknownOnly()) {
            total = metric("Calo ước tính đã ghi", "Chưa có dữ liệu dinh dưỡng", GREEN, SOFT);
            ui.gap(total, 7);
            ui.full(total, ui.text(daySummary.unknownCount
                    + " bữa đã ghi không còn trong danh mục nên chưa ước tính được năng lượng.",
                    13, DARK, false));
        } else if (daySummary.isPartial()) {
            total = metric("Calo ước tính (tạm tính món hiện có)",
                    "~" + numbers.format(daySummary.roundedKcal()) + " kcal", GREEN, SOFT);
            ui.gap(total, 7);
            ui.full(total, ui.text("Chỉ tính " + daySummary.knownCount
                    + " bữa có dữ liệu · Chưa tính " + daySummary.unknownCount
                    + " bữa không còn trong danh mục.", 13, DARK, false));
        } else {
            total = metric("Calo ước tính đã ghi",
                    "~" + numbers.format(daySummary.roundedKcal()) + " kcal", GREEN, SOFT);
        }
        if (profile != null && profile.maintenance() > 0) {
            ui.gap(total, 7);
            ui.full(total, ui.text("Ước tính duy trì cả ngày · " + numbers.format(profile.maintenance())
                    + " kcal", 13, DARK, false));
        }
        if (plus) {
            ui.gap(total, 8);
            if (daySummary.isUnknownOnly()) {
                ui.full(total, ui.text("Chưa có dữ liệu protein, carb và chất béo cho các bữa này.",
                        13, DARK, false));
            } else if (daySummary.isPartial()) {
                ui.full(total, ui.text("Tạm tính món hiện có · "
                        + macroText(daySummary.protein, daySummary.carbs, daySummary.fat),
                        13, DARK, false));
            } else {
                ui.full(total, ui.text(macroText(daySummary.protein, daySummary.carbs, daySummary.fat),
                        13, DARK, false));
            }
        }
        ui.full(content, total);
        ui.gap(content, 12);
        if (daySummary.isEmpty()) {
            emptyState(content, Symbol.JOURNAL, "Chưa ghi bữa nào", "Thêm món đã ăn để cập nhật nhật ký.");
            ui.gap(content, 10);
        } else {
            for (MealJournal.Entry entry : daySummary.entries) {
                Meal meal = MealPlanner.findById(entry.mealId);
                ui.full(content, entryCard(entry, meal));
                ui.gap(content, 8);
            }
        }
        ui.full(content, ui.button("Ghi bữa ăn", WHITE, GREEN, () -> {
            draftDate = journalDate;
            navigate(LOG);
        }));
    }

    private View iconButton(Symbol icon, String label, Runnable action) {
        FrameLayout button = new FrameLayout(this);
        button.setContentDescription(label);
        ui.action(button, BACK, 12, 0, action);
        button.addView(ui.icon(icon, GREEN), new FrameLayout.LayoutParams(
                ui.dp(20), ui.dp(20), Gravity.CENTER));
        return button;
    }

    private void pickJournalDate() {
        LocalDate initial = pickerInitialDate(journalDate);
        new DatePickerDialog(this, (picker, year, month, day) -> {
            journalDate = LocalDate.of(year, month + 1, day);
            refresh();
        }, initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    private View entryCard(MealJournal.Entry entry, Meal meal) {
        LinearLayout card = ui.card(WHITE);
        LinearLayout item = ui.row();
        String title = meal == null ? "Món không còn trong danh mục" : meal.name;
        if (entry.photoFileName != null) {
            Bitmap thumbnail = decodeFileBounded(journalPhoto(entry.photoFileName), MAX_THUMBNAIL_DIMENSION);
            if (thumbnail != null) {
                item.addView(mealPhoto(thumbnail, "Ảnh " + title), ui.dp(55), ui.dp(55));
                ui.gap(item, 10);
            }
        }
        if (item.getChildCount() == 0) {
            if (meal != null) {
                item.addView(ui.dishPhoto(meal, 12), ui.dp(55), ui.dp(55));
            } else {
                FrameLayout placeholder = new FrameLayout(this);
                placeholder.setBackground(ui.surface(BACK, 12, BORDER));
                placeholder.addView(ui.icon(Symbol.JOURNAL, MUTED),
                        new FrameLayout.LayoutParams(ui.dp(22), ui.dp(22), Gravity.CENTER));
                item.addView(placeholder, ui.dp(55), ui.dp(55));
            }
            ui.gap(item, 10);
        }
        LinearLayout info = ui.col();
        String meta = meal == null
                ? dayLabel(entry.date) + "  ·  " + entry.type + "  ·  " + decimals.format(entry.servings) + " phần"
                : entry.type + "  ·  " + decimals.format(entry.servings) + " phần";
        ui.full(info, ui.text(meta, 12, MUTED, true));
        ui.gap(info, 4);
        ui.full(info, ui.text(title, 16, INK, true));
        ui.gap(info, 4);
        if (meal != null) {
            ui.full(info, ui.text("~" + numbers.format(Math.round(meal.kcal * entry.servings)) + " kcal",
                    13, GREEN, true));
        } else {
            ui.full(info, ui.text("Chưa có dữ liệu dinh dưỡng", 13, MUTED, true));
        }
        ui.share(item, info);
        ui.gap(item, 6);
        TextView delete = ui.button("Xoá", AMBER, GOLD, () -> confirmDelete(entry));
        delete.setContentDescription("Xoá " + title);
        item.addView(delete);
        ui.full(card, item);
        return card;
    }

    private void confirmDelete(MealJournal.Entry entry) {
        new AlertDialog.Builder(this).setTitle("Xoá bữa ăn này?")
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xoá", (dialog, which) -> {
                    String previous = journal.serialize();
                    journal.remove(entry.id);
                    if (!prefs.edit().putString("journal", journal.serialize()).commit()) {
                        journal = MealJournal.load(previous);
                        message("Chưa xoá được bữa ăn. Hãy thử lại.");
                        return;
                    }
                    if (entry.photoFileName != null) {
                        journalPhoto(entry.photoFileName).delete();
                    }
                    refresh();
                }).show();
    }

    private void showPlus(LinearLayout content) {
        sectionTitle(content, "SmartMeal Plus", "Xem thử gói nâng cấp cho người ghi bữa thường xuyên.");
        LinearLayout promo = ui.card(DARK);
        LinearLayout top = ui.row();
        ui.iconInto(top, Symbol.PLUS, GOLD, 22);
        ui.gap(top, 8);
        ui.share(top, ui.text("SMARTMEAL PLUS", 12, GOLD, true));
        ui.full(promo, top);
        ui.gap(promo, 11);
        ui.full(promo, ui.serif("Hiểu thêm về\nbữa ăn của bạn", 30, WHITE));
        ui.gap(promo, 12);
        ui.full(promo, ui.text("Giá đề xuất 29.000 đ/tháng", 16, GOLD, true));
        ui.full(content, promo);
        ui.gap(content, 13);

        LinearLayout features = ui.card(WHITE);
        ui.full(features, ui.text("Xem trước trong demo", 17, INK, true));
        ui.gap(features, 8);
        ui.full(features, ui.text("Protein, carb và chất béo theo khẩu phần và tổng trong ngày.", 14, MUTED, false));
        ui.gap(features, 13);
        ui.full(features, ui.button(plus ? "Tắt xem thử Plus" : "Bật xem thử Plus", WHITE, GREEN, () -> {
            plus = !plus;
            prefs.edit().putBoolean("plus_preview", plus).apply();
            message(plus ? "Đã bật xem thử Plus" : "Đã tắt xem thử Plus");
            refresh();
        }));
        ui.gap(features, 8);
        ui.full(features, ui.text("Miễn phí trong bản demo.", 12, MUTED, false));
        ui.full(content, features);
    }

    private void sectionTitle(LinearLayout content, String title, String description) {
        ui.gap(content, 5);
        TextView heading = ui.serif(title, 31, INK);
        ui.heading(heading);
        ui.full(content, heading);
        ui.gap(content, 7);
        ui.full(content, ui.text(description, 14, MUTED, false));
        ui.gap(content, 15);
    }

    private void emptyState(LinearLayout content, Symbol icon, String title, String description) {
        LinearLayout empty = ui.card(WHITE);
        ui.iconInto(empty, icon, GREEN, 25);
        ui.gap(empty, 9);
        ui.full(empty, ui.text(title, 18, INK, true));
        ui.gap(empty, 6);
        ui.full(empty, ui.text(description, 14, MUTED, false));
        ui.full(content, empty);
    }

    private String macroText(double protein, double carbs, double fat) {
        return "Protein " + decimals.format(protein) + " g   ·   Carb " + decimals.format(carbs)
                + " g   ·   Béo " + decimals.format(fat) + " g";
    }

    String weekday(LocalDate date) {
        return WEEKDAYS[date.getDayOfWeek().getValue() - 1];
    }

    String dayLabel(LocalDate date) {
        return weekday(date) + " " + date.format(SHORT_DATE);
    }

    String money(long amount) {
        return numbers.format(amount) + " đ";
    }

    void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
