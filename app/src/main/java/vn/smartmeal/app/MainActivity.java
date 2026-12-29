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
import android.graphics.ColorSpace;
import android.graphics.ImageDecoder;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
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
import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;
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
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.regex.Pattern;
import vn.smartmeal.app.MealPlanner.Day;
import vn.smartmeal.app.MealPlanner.Meal;
import vn.smartmeal.app.Ui.Symbol;

public final class MainActivity extends Activity {
    private static final int WEEK = 7;
    private static final int DEFAULT_BUDGET = 90_000;
    private static final int DEFAULT_TIME = 25;
    private static final int TAKE_PHOTO = 101;
    private static final int PICK_PHOTO = 102;
    private static final int PHOTO_MAX_EDGE = 1024;
    private static final int CAMERA_URI_ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION
            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    private static final String CAMERA_CACHE = "meal_camera";
    private static final Pattern CAPTURE_FILENAME =
            Pattern.compile("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.jpg");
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
    private boolean checkedPhotoModel;
    private MealPhotoModel photoModel;
    private boolean suggesting;
    private Object photoRequest;
    private List<Meal> photoMatches = Collections.emptyList();
    private String photoSuggestionMessage;
    private String pendingCapture;
    private int pendingPhotoRequest;
    private LocalDate draftDate;
    private String draftType = TYPES[1];
    private double servings = 1;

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
                Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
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

    private String sessionId() {
        return account == null ? "guest" : account.id;
    }

    private void loadSession() {
        clearPendingCapture();
        pendingPhotoRequest = 0;
        account = accounts.activeAccount();
        prefs = accounts.preferences();
        profile = UserProfile.read(prefs);
        listFromMarket = false;
        pantryReturnPage = PLAN;
        recipeFromPantry = false;
        draftMeal = null;
        draftPhoto = null;
        clearPhotoSuggestions();
        draftType = TYPES[1];
        servings = 1;
        planScreen = new PlanScreen(this, ui);
        pantry = new Pantry(prefs);
        pantryScreen = new PantryScreen(this, ui, pantry);
        kitchen = new KitchenScreen(this, ui, pantry);
        market = new Market(prefs);
        marketScreen = new MarketScreen(this, ui, market);
        readPlan();
        journal = MealJournal.load(prefs.getString("journal", null));
        plus = prefs.getBoolean("plus_preview", false);
        journalDate = LocalDate.now();
        draftDate = LocalDate.now();
        if (account == null) {
            page = AUTH;
        } else if (profile == null && !prefs.getBoolean("profile_skipped", false)) {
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
        listFromMarket = state.getBoolean("list_from_market");
        pantryReturnPage = state.getString("pantry_return_page", PLAN);
        recipeFromPantry = state.getBoolean("recipe_from_pantry");
        kitchen.restoreState(state);
        pantryScreen.restoreState(state);
        marketScreen.restoreState(state);
        selectedDay = state.getInt("selected_day", selectedDay);
        journalDate = parseDate(state.getString("journal_date"), journalDate);
        draftDate = parseDate(state.getString("draft_date"), draftDate);
        draftMeal = MealPlanner.findById(state.getString("draft_meal"));
        draftPhoto = state.getString("draft_photo");
        pendingPhotoRequest = state.getInt("pending_photo_request");
        if (pendingPhotoRequest == TAKE_PHOTO) {
            pendingCapture = state.getString("pending_capture");
        }
        draftType = state.getString("draft_type", TYPES[1]);
        servings = state.getDouble("servings", 1);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("session_id", sessionId());
        state.putString("page", page);
        if (AUTH.equals(page)) login.save(state);
        if (SETUP.equals(page)) setup.save(state);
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
        state.putInt("pending_photo_request", pendingPhotoRequest);
        state.putString("pending_capture", pendingCapture);
        state.putString("draft_type", draftType);
        state.putDouble("servings", servings);
    }

    @Override
    protected void onDestroy() {
        clearPhotoSuggestions();
        if (photoModel != null) {
            photoModel.close();
        }
        super.onDestroy();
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
        LocalDate today = LocalDate.now();
        weekStart = parseDate(prefs.getString("week_start", null), today);
        int budget = prefs.getInt("budget", DEFAULT_BUDGET);
        int minutes = prefs.getInt("minutes", DEFAULT_TIME);
        boolean[] lunches = readMask(prefs.getString("lunch_bought", ""));
        boolean[] dinners = readMask(prefs.getString("dinner_bought", ""));
        if (today.isBefore(weekStart) || !today.isBefore(weekStart.plusDays(WEEK))) {
            weekStart = today;
            plan = MealPlanner.generate(budget, minutes, lunches, dinners, profile, weekStart);
            savePlan();
        } else {
            plan = MealPlanner.restore(budget, minutes, lunches, dinners,
                    readIds(prefs.getString("lunch_ids", "")), readIds(prefs.getString("dinner_ids", "")), profile, weekStart);
            if (!prefs.contains("week_start")) {
                savePlan();
            }
        }
        selectedDay = (int) (today.toEpochDay() - weekStart.toEpochDay());
    }

    private boolean[] readMask(String stored) {
        boolean[] values = new boolean[WEEK];
        for (int i = 0; i < Math.min(stored.length(), WEEK); i++) {
            values[i] = stored.charAt(i) == '1';
        }
        return values;
    }

    private String[] readIds(String stored) {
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

    private LocalDate parseDate(String stored, LocalDate fallback) {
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
        login = new AccountScreen(this, ui, accounts);
        loadSession();
        transition(1);
    }

    void guestSession() {
        login = new AccountScreen(this, ui, accounts);
        navigate(PLAN);
    }

    void endSession() {
        clearDraftPhoto();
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
                readMask(prefs.getString("lunch_bought", "")), readMask(prefs.getString("dinner_bought", "")),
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
            case PANTRY -> pantryScreen.show(content);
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

    private View header() {
        LinearLayout header = ui.row();
        ui.pad(header, 18, 6, 18, 7);
        boolean nested = PLUS.equals(page) || RECIPE.equals(page) || SHOPPING.equals(page)
                || PANTRY.equals(page) || SETTINGS.equals(page)
                || (MARKET.equals(page) && !marketScreen.atStore());
        if (nested) {
            header.addView(iconButton(Symbol.CHEVRON_LEFT, "Quay lại", this::onBackPressed),
                    ui.dp(42), ui.dp(44));
        } else {
            FrameLayout mark = new FrameLayout(this);
            mark.setBackground(ui.surface(GREEN, 12, 0));
            mark.addView(ui.icon(Symbol.LEAF, WHITE), new FrameLayout.LayoutParams(
                    ui.dp(22), ui.dp(22), Gravity.CENTER));
            header.addView(mark, ui.dp(36), ui.dp(36));
            ui.gap(header, 9);
        }
        ui.share(header, ui.text("SmartMeal", 21, INK, true));
        if (MARKET.equals(page) && marketScreen.atStore()) {
            header.addView(marketScreen.cartButton());
        }
        if (PLAN.equals(page)) {
            header.addView(ui.button("Tuỳ chỉnh", GREEN, SOFT, this::openSettings));
            ui.gap(header, 5);
        }
        if (PLAN.equals(page) || RECIPE.equals(page) || SHOPPING.equals(page)) {
            int count = 0;
            for (Market.CartLine line : market.cart()) {
                count += line.quantity;
            }
            LinearLayout cart = ui.row();
            ui.action(cart, BACK, 12, 0, this::openCart);
            cart.setGravity(Gravity.CENTER);
            cart.setMinimumWidth(ui.dp(42));
            cart.setMinimumHeight(ui.dp(44));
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
        int added = market.addIngredients(items);
        if (added == 0) {
            message(items.isEmpty() ? "Hãy chọn nguyên liệu cần mua." : "Giỏ đã đủ 99 gói mỗi loại.");
            return;
        }
        openCart();
        message("Đã thêm " + added + " gói theo quy cách cửa hàng");
    }

    void openWinMart() {
        openLink("https://winmart.vn/");
    }

    void openNearbyStores() {
        openLink("https://www.google.com/maps/search/?api=1&query="
                + Uri.encode("siêu thị và cửa hàng tạp hóa gần đây"));
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException unavailable) {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("SmartMeal", url));
            message("Máy chưa có trình duyệt. Đã sao chép liên kết.");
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
        sectionTitle(content, "Tuỳ chỉnh thực đơn", "Ngân sách áp dụng cho bữa trưa và tối của một người.");
        LinearLayout limits = ui.card(WHITE);
        EditText budget = numberField(limits, "Ngân sách mỗi ngày (đ)", plan.dailyBudget);
        ui.gap(limits, 13);
        EditText minutes = numberField(limits, "Thời gian nấu tối đa (phút/món)", plan.maxCookingMinutes);
        ui.full(content, limits);
        ui.gap(content, 18);
        ui.full(content, ui.text("Lịch ăn trong tuần", 20, INK, true));
        ui.gap(content, 5);
        ui.full(content, ui.text("Chạm vào từng bữa để đổi giữa tự nấu và ăn ngoài.", 13, MUTED, false));
        ui.gap(content, 11);

        boolean[] lunch = new boolean[WEEK];
        boolean[] dinner = new boolean[WEEK];
        for (int i = 0; i < WEEK; i++) {
            int index = i;
            Day day = plan.days.get(i);
            lunch[i] = day.lunchBought;
            dinner[i] = day.dinnerBought;
            LinearLayout row = ui.row();
            ui.pad(row, 10, 5, 7, 5);
            row.setBackground(ui.surface(WHITE, 12, BORDER));
            ui.share(row, ui.text(dayLabel(weekStart.plusDays(i)), 13, INK, true));
            row.addView(modeButton("Trưa", lunch, index));
            ui.gap(row, 5);
            row.addView(modeButton("Tối", dinner, index));
            ui.full(content, row);
            ui.gap(content, 6);
        }
        ui.gap(content, 6);
        ui.full(content, ui.button("Cập nhật thực đơn", WHITE, GREEN, () -> {
            int newBudget = readNumber(budget, 1_000, 2_000_000, "Nhập từ 1.000 đến 2.000.000 đ");
            int newMinutes = readNumber(minutes, 5, 240, "Nhập từ 5 đến 240 phút");
            if (newBudget < 0 || newMinutes < 0) {
                return;
            }
            plan = MealPlanner.generate(newBudget, newMinutes, lunch, dinner, profile, weekStart);
            savePlan();
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(budget.getWindowToken(), 0);
            navigate(PLAN);
            message("Đã cập nhật thực đơn");
        }));
    }

    private EditText numberField(LinearLayout parent, String label, int value) {
        ui.full(parent, ui.text(label, 13, MUTED, true));
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(18);
        field.setTextColor(INK);
        field.setContentDescription(label);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setText(String.format(VI, "%d", value));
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
        button.setMinHeight(ui.dp(44));
        ui.pad(button, 7, 7, 7, 7);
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

    private void showLog(LinearLayout content) {
        sectionTitle(content, "Ghi bữa ăn", "Chụp ảnh nếu muốn, rồi chọn món và khẩu phần.");
        LinearLayout photos = ui.card(WHITE);
        Bitmap preview = draftPhoto == null ? null : BitmapFactory.decodeFile(new File(getCacheDir(), draftPhoto).getPath());
        if (preview == null) {
            clearDraftPhoto();
        }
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
            showPhotoSuggestions(photos, preview);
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
        less.setContentDescription("Giảm khẩu phần");
        quantity.addView(less);
        TextView amount = ui.text(decimals.format(servings), 17, INK, true);
        amount.setGravity(Gravity.CENTER);
        quantity.addView(amount, ui.dp(48), -2);
        TextView more = ui.button("+", GREEN, SOFT, () -> changeServing(0.25));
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

    private void showPhotoSuggestions(LinearLayout photos, Bitmap preview) {
        if (!checkedPhotoModel) {
            checkedPhotoModel = true;
            try {
                photoModel = MealPhotoModel.open(this);
            } catch (IOException | RuntimeException unavailable) {
                // A demo APK can omit the model until the pilot meets its acceptance criteria.
            }
        }
        if (photoModel == null) {
            return;
        }

        ui.gap(photos, 8);
        TextView button = ui.button(suggesting ? "Đang xem ảnh…" : "Gợi ý món từ ảnh",
                GREEN, SOFT, () -> suggestFromPhoto(preview));
        button.setEnabled(!suggesting);
        ui.full(photos, button);
        if (photoSuggestionMessage != null) {
            ui.gap(photos, 6);
            ui.full(photos, ui.text(photoSuggestionMessage, 14, MUTED, false));
        }
        if (!photoMatches.isEmpty()) {
            ui.gap(photos, 6);
            ui.full(photos, ui.text("Chọn món đúng rồi kiểm tra khẩu phần.", 14, MUTED, false));
            for (Meal meal : photoMatches) {
                ui.gap(photos, 5);
                ui.full(photos, ui.button(meal.name, INK, BACK, () -> {
                    applyMealSelection(meal);
                    refresh();
                }));
            }
        }
    }

    private void suggestFromPhoto(Bitmap bitmap) {
        MealPhotoModel model = photoModel;
        if (suggesting || draftPhoto == null || model == null) {
            return;
        }
        clearPhotoSuggestions();
        Object request = new Object();
        photoRequest = request;
        suggesting = true;
        refresh();
        try {
            model.process(bitmap).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    finishPhotoSuggestion(request, model.meals(task.getResult()), null);
                } else {
                    finishPhotoSuggestion(request, Collections.emptyList(), "Chưa phân tích được ảnh. Hãy tìm món theo tên.");
                }
            });
        } catch (RuntimeException unavailable) {
            finishPhotoSuggestion(request, Collections.emptyList(), "Chưa phân tích được ảnh. Hãy tìm món theo tên.");
        }
    }

    private void finishPhotoSuggestion(Object request, List<Meal> matches, String problem) {
        if (photoRequest != request || isFinishing() || isDestroyed()) {
            return;
        }
        suggesting = false;
        photoRequest = null;
        photoMatches = matches;
        photoSuggestionMessage = problem != null ? problem
                : matches.isEmpty() ? "Chưa nhận ra món này. Hãy tìm món theo tên." : null;
        if (LOG.equals(page)) {
            refresh();
        }
    }

    private void clearPhotoSuggestions() {
        photoRequest = null;
        suggesting = false;
        photoMatches = Collections.emptyList();
        photoSuggestionMessage = null;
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
                applyMealSelection(meal);
                dialog.dismiss();
                refresh();
            });
            option.setGravity(Gravity.CENTER_VERTICAL);
            ui.gap(list, 5);
            ui.full(list, option);
        }
    }

    private void applyMealSelection(Meal meal) {
        draftMeal = meal;
        servings = 1;
        clearPhotoSuggestions();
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
        new DatePickerDialog(this, (picker, year, month, day) -> {
            draftDate = LocalDate.of(year, month + 1, day);
            refresh();
        }, draftDate.getYear(), draftDate.getMonthValue() - 1, draftDate.getDayOfMonth()).show();
    }

    private void takePhoto() {
        clearPendingCapture();
        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            File directory = new File(getCacheDir(), CAMERA_CACHE);
            Files.createDirectories(directory.toPath());
            File output = new File(directory, UUID.randomUUID() + ".jpg");
            Files.createFile(output.toPath());
            pendingCapture = output.getName();
            Uri destination = captureUri(output);
            camera.putExtra(MediaStore.EXTRA_OUTPUT, destination);
            camera.setClipData(ClipData.newRawUri("Ảnh bữa ăn", destination));
            camera.addFlags(CAMERA_URI_ACCESS);
        } catch (IOException | IllegalArgumentException | SecurityException unavailable) {
            clearPendingCapture();
            // Camera apps can still return a thumbnail when no output URI was supplied.
            camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        }
        try {
            startActivityForResult(camera, TAKE_PHOTO);
            pendingPhotoRequest = TAKE_PHOTO;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            clearPendingCapture();
            pendingPhotoRequest = 0;
            message("Thiết bị chưa có ứng dụng camera. Bạn có thể chọn ảnh có sẵn.");
        }
    }

    private void choosePhoto() {
        clearPendingCapture();
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        try {
            startActivityForResult(intent, PICK_PHOTO);
            pendingPhotoRequest = PICK_PHOTO;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            pendingPhotoRequest = 0;
            message("Thiết bị chưa có ứng dụng chọn ảnh.");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != pendingPhotoRequest || (request != TAKE_PHOTO && request != PICK_PHOTO)) {
            return;
        }
        pendingPhotoRequest = 0;
        try {
            if (result != RESULT_OK || !LOG.equals(page)) {
                return;
            }
            Bitmap bitmap = request == TAKE_PHOTO ? decodeCapturedPhoto(data)
                    : decodeSelectedPhoto(data == null ? null : data.getData());
            if (bitmap == null) {
                message("Chưa đọc được ảnh. Hãy thử ảnh khác.");
                return;
            }
            stagePhoto(bitmap);
            refresh();
        } catch (IOException | SecurityException | IllegalArgumentException failure) {
            message("Không thể mở hoặc lưu ảnh. Hãy thử lại.");
        } finally {
            if (request == TAKE_PHOTO) {
                clearPendingCapture();
            }
        }
    }

    private Bitmap decodeCapturedPhoto(Intent data) throws IOException {
        File output = pendingCaptureFile();
        if (output != null && output.length() > 0) {
            try {
                Bitmap fullPhoto = decodeSelectedPhoto(captureUri(output));
                if (fullPhoto != null) {
                    return fullPhoto;
                }
            } catch (IOException | SecurityException | IllegalArgumentException ignored) {
                // A camera that did not produce a readable file may still have returned a bitmap.
            }
        }
        if (data == null) {
            return null;
        }
        Bundle extras = data.getExtras();
        Object thumbnail = extras == null ? null : extras.get("data");
        return thumbnail instanceof Bitmap ? (Bitmap) thumbnail : decodeSelectedPhoto(data.getData());
    }

    private Uri captureUri(File file) {
        return FileProvider.getUriForFile(this, getPackageName() + ".meal_camera", file);
    }

    private File pendingCaptureFile() {
        return pendingCapture != null && CAPTURE_FILENAME.matcher(pendingCapture).matches()
                ? new File(new File(getCacheDir(), CAMERA_CACHE), pendingCapture) : null;
    }

    private void clearPendingCapture() {
        File output = pendingCaptureFile();
        pendingCapture = null;
        if (output != null) {
            try {
                revokeUriPermission(captureUri(output), CAMERA_URI_ACCESS);
            } catch (IllegalArgumentException | SecurityException ignored) {
                // The URI may not have been granted if camera setup failed.
            }
            output.delete();
        }
    }

    private Bitmap decodeSelectedPhoto(Uri uri) throws IOException {
        if (uri == null) {
            return null;
        }
        if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            return ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
                int width = info.getSize().getWidth();
                int height = info.getSize().getHeight();
                int longest = Math.max(width, height);
                if (longest > PHOTO_MAX_EDGE) {
                    float scale = (float) PHOTO_MAX_EDGE / longest;
                    decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                            Math.max(1, Math.round(height * scale)));
                }
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
            });
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        options.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
        while (Math.max(options.outHeight, options.outWidth) / options.inSampleSize > PHOTO_MAX_EDGE) {
            options.inSampleSize *= 2;
        }
        Bitmap image;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            image = BitmapFactory.decodeStream(input, null, options);
        }
        if (image == null) {
            return null;
        }
        Matrix orientation = new Matrix();
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input != null) {
                ExifInterface exif = new ExifInterface(input);
                if (exif.isFlipped()) {
                    orientation.setScale(-1, 1);
                }
                orientation.postRotate(exif.getRotationDegrees());
            }
        } catch (IOException | SecurityException ignored) {
            // A decodable image without readable orientation can still be logged.
        }
        return orientation.isIdentity() ? image
                : Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), orientation, true);
    }

    private void stagePhoto(Bitmap image) throws IOException {
        int longest = Math.max(image.getWidth(), image.getHeight());
        if (longest > PHOTO_MAX_EDGE) {
            float scale = (float) PHOTO_MAX_EDGE / longest;
            image = Bitmap.createScaledBitmap(image, Math.max(1, Math.round(image.getWidth() * scale)),
                    Math.max(1, Math.round(image.getHeight() * scale)), true);
        }
        File photo = new File(getCacheDir(), UUID.randomUUID() + ".jpg");
        try (FileOutputStream output = new FileOutputStream(photo)) {
            // Re-encode pixels rather than copying the source EXIF into the journal draft.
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
        clearPhotoSuggestions();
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
            journalDate = journalDate.minusDays(1);
            refresh();
        }), ui.dp(45), ui.dp(45));
        TextView date = ui.text(dayLabel(journalDate), 17, INK, true);
        date.setGravity(Gravity.CENTER);
        ui.action(date, WHITE, 11, 0, this::pickJournalDate);
        date.setMinHeight(ui.dp(45));
        ui.share(controls, date);
        controls.addView(iconButton(Symbol.CHEVRON_RIGHT, "Ngày sau", () -> {
            journalDate = journalDate.plusDays(1);
            refresh();
        }), ui.dp(45), ui.dp(45));
        ui.full(day, controls);
        ui.full(content, day);
        ui.gap(content, 11);

        List<MealJournal.Entry> entries = journal.entriesFor(journalDate);
        double kcal = 0;
        double protein = 0;
        double carbs = 0;
        double fat = 0;
        int logged = 0;
        for (MealJournal.Entry entry : entries) {
            Meal meal = MealPlanner.findById(entry.mealId);
            if (meal != null) {
                kcal += meal.kcal * entry.servings;
                protein += meal.protein * entry.servings;
                carbs += meal.carbs * entry.servings;
                fat += meal.fat * entry.servings;
                logged++;
            }
        }
        LinearLayout total = metric("Calo ước tính đã ghi",
                "~" + numbers.format(Math.round(kcal)) + " kcal", GREEN, SOFT);
        if (profile != null && profile.maintenance() > 0) {
            ui.gap(total, 7);
            ui.full(total, ui.text("Ước tính duy trì cả ngày · " + numbers.format(profile.maintenance())
                    + " kcal", 13, DARK, false));
        }
        if (plus) {
            ui.gap(total, 8);
            ui.full(total, ui.text(macroText(protein, carbs, fat), 13, DARK, false));
        }
        ui.full(content, total);
        ui.gap(content, 12);
        if (logged == 0) {
            emptyState(content, Symbol.JOURNAL, "Chưa ghi bữa nào", "Thêm món đã ăn để cập nhật nhật ký.");
            ui.gap(content, 10);
        } else {
            for (MealJournal.Entry entry : entries) {
                Meal meal = MealPlanner.findById(entry.mealId);
                if (meal != null) {
                    ui.full(content, entryCard(entry, meal));
                    ui.gap(content, 8);
                }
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
        new DatePickerDialog(this, (picker, year, month, day) -> {
            journalDate = LocalDate.of(year, month + 1, day);
            refresh();
        }, journalDate.getYear(), journalDate.getMonthValue() - 1, journalDate.getDayOfMonth()).show();
    }

    private View entryCard(MealJournal.Entry entry, Meal meal) {
        LinearLayout card = ui.card(WHITE);
        LinearLayout item = ui.row();
        if (entry.photoFileName != null) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 4;
            Bitmap thumbnail = BitmapFactory.decodeFile(journalPhoto(entry.photoFileName).getPath(), options);
            if (thumbnail != null) {
                item.addView(mealPhoto(thumbnail, "Ảnh " + meal.name), ui.dp(55), ui.dp(55));
                ui.gap(item, 10);
            }
        }
        if (item.getChildCount() == 0) {
            item.addView(ui.dishPhoto(meal, 12), ui.dp(55), ui.dp(55));
            ui.gap(item, 10);
        }
        LinearLayout info = ui.col();
        ui.full(info, ui.text(entry.type + "  ·  " + decimals.format(entry.servings) + " phần", 12, MUTED, true));
        ui.gap(info, 4);
        ui.full(info, ui.text(meal.name, 16, INK, true));
        ui.gap(info, 4);
        ui.full(info, ui.text("~" + numbers.format(Math.round(meal.kcal * entry.servings)) + " kcal", 13, GREEN, true));
        ui.share(item, info);
        ui.gap(item, 6);
        TextView delete = ui.button("Xoá", AMBER, GOLD, () -> confirmDelete(entry));
        delete.setContentDescription("Xoá " + meal.name);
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
