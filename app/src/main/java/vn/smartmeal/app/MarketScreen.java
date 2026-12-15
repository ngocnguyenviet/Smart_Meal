package vn.smartmeal.app;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import vn.smartmeal.app.Ui.Symbol;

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

final class MarketScreen {
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final String ALL = "Tất cả";

    private enum Page { STORE, CART, CHECKOUT, ORDERS, ORDER, SELL }

    private final MainActivity host;
    private final Ui ui;
    private final Market market;
    private final SimpleDateFormat orderDate = new SimpleDateFormat("HH:mm · dd/MM/yyyy",
            Locale.forLanguageTag("vi-VN"));
    private Page page = Page.STORE;
    private TextView cart;
    private String query = "";
    private String category = ALL;
    private String orderId = "";
    private String address = "";
    private String listingName = "";
    private String listingAmount = "";
    private String listingUnit = "";
    private String listingPrice = "";

    MarketScreen(MainActivity host, Ui ui, Market market) {
        this.host = host;
        this.ui = ui;
        this.market = market;
    }

    void openStore() {
        page = Page.STORE;
    }

    boolean atStore() {
        return page == Page.STORE;
    }

    void openCart() {
        page = Page.CART;
    }

    boolean back() {
        Page previous = switch (page) {
            case CART, ORDERS, SELL -> Page.STORE;
            case CHECKOUT -> Page.CART;
            case ORDER -> Page.ORDERS;
            case STORE -> null;
        };
        if (previous == null) {
            return false;
        }
        go(previous);
        return true;
    }

    void saveState(Bundle out) {
        out.putString("market.page", page.name());
        out.putString("market.query", query);
        out.putString("market.category", category);
        out.putString("market.order", orderId);
        out.putString("market.address", address);
        out.putString("market.listing_name", listingName);
        out.putString("market.listing_amount", listingAmount);
        out.putString("market.listing_unit", listingUnit);
        out.putString("market.listing_price", listingPrice);
    }

    void restoreState(Bundle state) {
        if (state == null) {
            return;
        }
        try {
            page = Page.valueOf(state.getString("market.page", Page.STORE.name()));
        } catch (IllegalArgumentException invalidPage) {
            page = Page.STORE;
        }
        query = state.getString("market.query", "");
        category = state.getString("market.category", ALL);
        orderId = state.getString("market.order", "");
        address = state.getString("market.address", "");
        listingName = state.getString("market.listing_name", "");
        listingAmount = state.getString("market.listing_amount", "");
        listingUnit = state.getString("market.listing_unit", "");
        listingPrice = state.getString("market.listing_price", "");
    }

    void show(LinearLayout content) {
        content.setFocusableInTouchMode(true);
        content.requestFocus();
        switch (page) {
            case STORE -> showStore(content);
            case CART -> showCart(content);
            case CHECKOUT -> showCheckout(content);
            case ORDERS -> showOrders(content);
            case ORDER -> showOrder(content);
            case SELL -> showSeller(content);
        }
    }

    TextView cartButton() {
        cart = ui.button(cartLabel(), WHITE, GREEN, () -> go(Page.CART));
        return cart;
    }

    private void showStore(LinearLayout content) {
        LinearLayout hero = ui.row();
        hero.setBackground(ui.surface(SOFT, 20, 0));
        ui.pad(hero, 15, 11, 11, 11);
        LinearLayout intro = ui.col();
        TextView title = ui.serif("Đi chợ", 30, DARK);
        ui.heading(title);
        ui.full(intro, title);
        ui.gap(intro, 6);
        ui.full(intro, ui.text("Đặt và giao hàng mô phỏng", 14, DARK, true));
        ui.share(hero, intro);
        ui.gap(hero, 9);
        hero.addView(ui.photo(R.drawable.market_basket, 15), ui.dp(82), ui.dp(70));
        ui.full(content, hero);
        ui.gap(content, 9);

        LinearLayout shortcuts = ui.row();
        ui.share(shortcuts, ui.button("Danh sách đi chợ", GREEN, WHITE, host::showShoppingList));
        ui.gap(shortcuts, 8);
        ui.share(shortcuts, ui.button("Đơn hàng", GREEN, WHITE, () -> go(Page.ORDERS)));
        ui.full(content, shortcuts);
        ui.gap(content, 8);
        ui.full(content, ui.button("Có gì trong tủ lạnh?", GREEN, SOFT, host::openPantry));
        ui.gap(content, 10);
        ui.full(content, ui.text("Liên kết bên ngoài", 12, MUTED, true));
        ui.gap(content, 4);
        LinearLayout external = ui.row();
        ui.share(external, ui.button("Mở WinMart ↗", GREEN, WHITE, host::openWinMart));
        ui.gap(external, 8);
        ui.share(external, ui.button("Siêu thị gần đây ↗", GREEN, WHITE, host::openNearbyStores));
        ui.full(content, external);
        ui.gap(content, 18);

        LinearLayout selection = ui.row();
        TextView shopTitle = ui.text("Cửa hàng demo", 19, INK, true);
        ui.heading(shopTitle);
        ui.share(selection, shopTitle);
        selection.addView(ui.button("Đăng sản phẩm", GREEN, SOFT, () -> go(Page.SELL)));
        ui.full(content, selection);
        ui.gap(content, 7);
        LinearLayout shops = scrollingRow(content);
        for (Market.Shop shop : market.shops()) {
            boolean selected = shop.id.equals(market.selectedShop().id);
            TextView shopButton = chip(shop.name.replace(" · mô phỏng", ""), selected, () -> switchShop(shop));
            shops.addView(shopButton);
            ui.gap(shops, 6);
            if (selected) {
                HorizontalScrollView scroll = (HorizontalScrollView) shops.getParent();
                scroll.post(() -> scroll.scrollTo(Math.max(0, shopButton.getRight() - scroll.getWidth()), 0));
            }
        }
        ui.gap(content, 8);
        Market.Shop shop = market.selectedShop();
        ui.full(content, ui.text(shop.address, 13, INK, false));
        ui.gap(content, 4);
        ui.full(content, ui.text(shop.eta + "  ·  Phí giao " + host.money(shop.deliveryFee),
                13, MUTED, false));
        ui.gap(content, 14);

        EditText search = field("Tìm rau, thịt, gạo…", query, InputType.TYPE_CLASS_TEXT,
                70, false);
        search.setContentDescription("Tìm nguyên liệu");
        ui.full(content, search);
        ui.gap(content, 7);
        LinearLayout filters = scrollingRow(content);
        ui.gap(content, 7);
        LinearLayout products = ui.col();
        ui.full(content, products);
        drawFilters(filters, products, cart);
        drawProducts(products, cart);
        watch(search, value -> {
            query = value;
            drawProducts(products, cart);
        });
    }

    private void switchShop(Market.Shop shop) {
        if (shop.id.equals(market.selectedShop().id)) {
            return;
        }
        Market.Quote quote = market.quote(shop);
        if (quote.missing > 0) {
            new AlertDialog.Builder(host)
                    .setTitle("Đổi cửa hàng?")
                    .setMessage(quote.missing + " gói chỉ có ở cửa hàng cũ sẽ bị bỏ khỏi giỏ. "
                            + "Tổng mới sau phí giao là " + host.money(quote.total) + ".")
                    .setNegativeButton("Giữ giỏ", null)
                    .setPositiveButton("Đổi cửa hàng", (dialog, which) -> applyShop(shop))
                    .show();
            return;
        }
        applyShop(shop);
    }

    private void applyShop(Market.Shop shop) {
        market.selectShop(shop.id);
        category = ALL;
        query = "";
        hideKeyboard();
        host.refresh();
    }

    private void drawFilters(LinearLayout filters, LinearLayout results, TextView cart) {
        LinkedHashSet<String> categories = new LinkedHashSet<>();
        categories.add(ALL);
        for (Market.Product product : market.products()) {
            categories.add(product.category);
        }
        if (!categories.contains(category)) {
            category = ALL;
        }
        filters.removeAllViews();
        for (String value : categories) {
            filters.addView(chip(value, value.equals(category), () -> {
                category = value;
                for (int i = 0; i < filters.getChildCount(); i++) {
                    if (filters.getChildAt(i) instanceof TextView item) {
                        styleChip(item, item.getText().toString().equals(category));
                    }
                }
                drawProducts(results, cart);
            }));
            ui.gap(filters, 6);
        }
    }

    private void drawProducts(LinearLayout results, TextView cart) {
        results.removeAllViews();
        List<Market.Product> matches = new java.util.ArrayList<>();
        String term = searchable(query.trim());
        for (Market.Product product : market.products()) {
            if (!category.equals(ALL) && !category.equals(product.category)) {
                continue;
            }
            if (!term.isEmpty() && !searchable(product.name + " " + product.category).contains(term)) {
                continue;
            }
            matches.add(product);
        }
        addPage(results, cart, matches, 0);
        if (results.getChildCount() == 0) {
            empty(results, "Chưa có nguyên liệu phù hợp", "Thử từ khóa ngắn hơn hoặc chọn nhóm khác.");
        }
    }

    // Keep initial tab transitions responsive even when the full catalogue is visible.
    private void addPage(LinearLayout results, TextView cart, List<Market.Product> matches, int start) {
        int end = Math.min(matches.size(), start + 12);
        for (int i = start; i < end; i++) {
            ui.full(results, productCard(matches.get(i), cart));
            ui.gap(results, 6);
        }
        if (end < matches.size()) {
            ui.full(results, ui.button("Xem thêm sản phẩm", GREEN, SOFT, () -> {
                results.removeViewAt(results.getChildCount() - 1);
                addPage(results, cart, matches, end);
            }));
        }
    }

    private LinearLayout productCard(Market.Product product, TextView cart) {
        LinearLayout card = ui.card(WHITE);
        LinearLayout line = ui.row();
        View photo = ui.productPhoto(product.name, 11);
        line.addView(photo, ui.dp(58), ui.dp(58));
        ui.gap(line, 10);
        LinearLayout info = ui.col();
        ui.full(info, ui.text(product.name, 16, INK, true));
        ui.gap(info, 4);
        TextView details = ui.text("", 12, MUTED, false);
        ui.full(info, details);
        ui.gap(info, 4);
        ui.full(info, ui.text(host.money(product.price), 14, GREEN, true));
        ui.share(line, info);
        ui.gap(line, 5);
        TextView add = ui.button("+", GREEN, SOFT, () -> {
            int quantity = market.quantity(product.id);
            if (quantity < 99) {
                market.setQuantity(product.id, quantity + 1);
                details.setText(productDetails(product));
                cart.setText(cartLabel());
            } else {
                host.message("Giỏ có thể chứa tối đa 99 gói cho mỗi sản phẩm.");
            }
        });
        add.setContentDescription("Thêm " + product.name + " vào giỏ");
        line.addView(add, ui.dp(48), ui.dp(48));
        details.setText(productDetails(product));
        ui.full(card, line);
        return card;
    }

    private String productDetails(Market.Product product) {
        int quantity = market.quantity(product.id);
        String size = product.packAmount + " " + product.unit + "/gói";
        return quantity == 0 ? size : size + "  ·  " + quantity + " trong giỏ";
    }

    boolean hasCartFooter() {
        return page == Page.CART && !market.cart().isEmpty();
    }

    View cartFooter() {
        LinearLayout footer = ui.col();
        footer.setElevation(ui.dp(6));
        footer.setBackgroundColor(WHITE);
        ui.pad(footer, 18, 8, 18, 10);
        costLine(footer, "Đã gồm phí giao", market.total(), true);
        ui.gap(footer, 7);
        ui.full(footer, ui.button("Tiếp tục đặt hàng", WHITE, GREEN, () -> go(Page.CHECKOUT)));
        return footer;
    }

    private void compareShops(LinearLayout content) {
        LinearLayout panel = ui.card(SOFT);
        ui.full(panel, ui.text("So sánh giá cả giỏ", 17, DARK, true));
        ui.gap(panel, 4);
        ui.full(panel, ui.text("Giá mẫu theo gói, gồm phí giao. Chạm để chọn nơi mua.", 13, MUTED, false));
        ui.gap(panel, 6);
        for (Market.Shop shop : market.shops()) {
            Market.Quote quote = market.quote(shop);
            boolean selected = shop.id.equals(market.selectedShop().id);
            LinearLayout row = ui.row();
            row.setMinimumHeight(ui.dp(44));
            ui.action(row, selected ? WHITE : SOFT, 11, 0, () -> switchShop(shop));
            ui.pad(row, 9, 6, 9, 6);
            row.setSelected(selected);
            String name = shop.name.replace(" · mô phỏng", "");
            ui.share(row, ui.text((selected ? "✓  " : "") + name, 14, DARK, selected));
            ui.gap(row, 6);
            String price = quote.missing == 0 ? host.money(quote.total) : "Thiếu " + quote.missing + " gói";
            row.addView(ui.text(price, 14, quote.missing == 0 ? GREEN : AMBER, true));
            ui.full(panel, row);
        }
        ui.full(content, panel);
        ui.gap(content, 14);
    }

    private void showCart(LinearLayout content) {
        heading(content, "Giỏ hàng", market.selectedShop().name);
        List<Market.CartLine> lines = market.cart();
        if (lines.isEmpty()) {
            empty(content, "Giỏ hàng đang trống", "Chọn nguyên liệu trong cửa hàng để bắt đầu.");
            ui.gap(content, 10);
            ui.full(content, ui.button("Tiếp tục đi chợ", WHITE, GREEN, () -> go(Page.STORE)));
            return;
        }
        compareShops(content);
        ui.full(content, ui.text("Sản phẩm đã chọn", 18, INK, true));
        ui.gap(content, 8);
        for (Market.CartLine line : lines) {
            LinearLayout card = ui.card(WHITE);
            LinearLayout product = ui.row();
            product.addView(ui.productPhoto(line.product.name, 10), ui.dp(44), ui.dp(44));
            ui.gap(product, 10);
            LinearLayout info = ui.col();
            ui.full(info, ui.text(line.product.name, 16, INK, true));
            ui.gap(info, 4);
            ui.full(info, ui.text(line.product.packAmount + " " + line.product.unit + "/gói  ·  "
                    + host.money(line.product.price) + "/gói", 13, MUTED, false));
            ui.share(product, info);
            ui.full(card, product);
            ui.gap(card, 5);
            LinearLayout controls = ui.row();
            ui.share(controls, ui.text(host.money(line.subtotal), 16, GREEN, true));
            TextView less = ui.button("−", GREEN, BACK, () -> changeCart(line, -1));
            less.setContentDescription("Bớt một gói " + line.product.name);
            controls.addView(less, ui.dp(48), ui.dp(48));
            TextView number = ui.text(String.valueOf(line.quantity), 15, INK, true);
            number.setGravity(Gravity.CENTER);
            number.setContentDescription(line.quantity + " gói");
            controls.addView(number, ui.dp(38), -2);
            TextView more = ui.button("+", GREEN, SOFT, () -> changeCart(line, 1));
            more.setContentDescription("Thêm một gói " + line.product.name);
            more.setEnabled(line.quantity < 99);
            more.setAlpha(line.quantity < 99 ? 1 : 0.45f);
            controls.addView(more, ui.dp(48), ui.dp(48));
            ui.full(card, controls);
            ui.full(content, card);
            ui.gap(content, 7);
        }
        totals(content, market.subtotal(), market.shipping(), market.total());
        ui.gap(content, 10);
        ui.full(content, ui.button("Chọn thêm sản phẩm", GREEN, WHITE, () -> go(Page.STORE)));
    }

    private void changeCart(Market.CartLine line, int amount) {
        market.setQuantity(line.product.id, line.quantity + amount);
        host.refresh();
    }

    private void showCheckout(LinearLayout content) {
        if (market.cart().isEmpty()) {
            page = Page.CART;
            showCart(content);
            return;
        }
        Market.Shop shop = market.selectedShop();
        heading(content, "Đặt hàng", shop.name + "  ·  " + shop.eta);
        LinearLayout delivery = ui.card(WHITE);
        EditText addressInput = formField(delivery, "Địa chỉ nhận hàng", "Số nhà, đường, quận/huyện",
                address, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                240, true, value -> address = value);
        ui.gap(delivery, 8);
        ui.full(delivery, ui.text("Bạn có thể dùng một địa chỉ mẫu. Đơn demo chỉ lưu trên máy.",
                13, MUTED, false));
        ui.full(content, delivery);
        ui.gap(content, 9);
        totals(content, market.subtotal(), market.shipping(), market.total());
        ui.gap(content, 10);
        ui.full(content, ui.button("Đặt đơn demo", WHITE, GREEN, () -> submitOrder(addressInput)));
        ui.gap(content, 8);
        ui.full(content, ui.text("Thao tác này mô phỏng đặt hàng và thanh toán.", 12, MUTED, false));
    }

    private void submitOrder(EditText addressInput) {
        try {
            Market.Order order = market.checkout(address.trim());
            address = "";
            orderId = order.id;
            go(Page.ORDER);
        } catch (IllegalArgumentException invalidAddress) {
            addressInput.setError("Vui lòng nhập địa chỉ nhận hàng hợp lệ.");
            addressInput.requestFocus();
        } catch (IllegalStateException emptyCart) {
            host.message("Giỏ hàng đang trống.");
            go(Page.CART);
        }
    }

    private void showOrders(LinearLayout content) {
        heading(content, "Đơn hàng", "Lịch sử đặt hàng mô phỏng trên thiết bị này.");
        List<Market.Order> orders = market.orders();
        if (orders.isEmpty()) {
            empty(content, "Chưa có đơn hàng", "Đặt một đơn demo để thử theo dõi giao hàng.");
            ui.gap(content, 10);
            ui.full(content, ui.button("Về cửa hàng", WHITE, GREEN, () -> go(Page.STORE)));
            return;
        }
        for (Market.Order order : orders) {
            LinearLayout card = ui.card(WHITE);
            ui.action(card, WHITE, 19, BORDER, () -> {
                orderId = order.id;
                go(Page.ORDER);
            });
            LinearLayout top = ui.row();
            ui.share(top, ui.text(order.shopName, 17, INK, true));
            ui.gap(top, 6);
            top.addView(statusBadge(order.status));
            ui.full(card, top);
            ui.gap(card, 6);
            ui.full(card, ui.text(orderDate.format(new Date(order.createdAtMillis)), 13, MUTED, false));
            ui.gap(card, 6);
            LinearLayout bottom = ui.row();
            ui.share(bottom, ui.text(host.money(order.total), 15, GREEN, true));
            ui.iconInto(bottom, Symbol.CHEVRON_RIGHT, GREEN, 19);
            ui.full(card, bottom);
            ui.full(content, card);
            ui.gap(content, 7);
        }
    }

    private void showOrder(LinearLayout content) {
        Market.Order selected = null;
        for (Market.Order order : market.orders()) {
            if (order.id.equals(orderId)) {
                selected = order;
                break;
            }
        }
        if (selected == null) {
            page = Page.ORDERS;
            showOrders(content);
            return;
        }
        Market.Order order = selected;
        heading(content, "Theo dõi đơn", order.shopName);
        LinearLayout progress = ui.card(SOFT);
        LinearLayout current = ui.row();
        ui.share(current, ui.text("Tiến độ giao hàng", 16, DARK, true));
        current.addView(statusBadge(order.status));
        ui.full(progress, current);
        ui.gap(progress, 9);
        for (Market.Status step : Market.Status.values()) {
            boolean reached = order.status.ordinal() >= step.ordinal();
            LinearLayout line = ui.row();
            TextView mark = ui.text(reached ? "✓" : "○", 14, reached ? WHITE : MUTED, true);
            mark.setGravity(Gravity.CENTER);
            mark.setBackground(ui.surface(reached ? GREEN : BACK, 14, 0));
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            line.addView(mark, ui.dp(27), ui.dp(27));
            ui.gap(line, 8);
            TextView label = ui.text(step.label, 14, reached ? DARK : MUTED, step == order.status);
            if (step == order.status) {
                label.setContentDescription(step.label + ", trạng thái hiện tại");
            }
            ui.share(line, label);
            ui.full(progress, line);
            ui.gap(progress, 5);
        }
        if (order.status != Market.Status.DELIVERED) {
            ui.gap(progress, 4);
            ui.full(progress, ui.button("Mô phỏng bước tiếp theo", WHITE, GREEN, () -> {
                market.advanceOrder(order.id);
                host.refresh();
            }));
        }
        ui.full(content, progress);
        ui.gap(content, 9);

        LinearLayout details = ui.card(WHITE);
        ui.full(details, ui.text("Thông tin giao hàng", 16, INK, true));
        ui.gap(details, 5);
        ui.full(details, ui.text(order.address, 14, INK, false));
        ui.gap(details, 5);
        ui.full(details, ui.text(orderDate.format(new Date(order.createdAtMillis)) + "  ·  " + order.eta,
                13, MUTED, false));
        ui.gap(details, 10);
        for (Market.CartLine line : order.items) {
            costLine(details, line.product.name + " × " + line.quantity, line.subtotal, false);
            ui.gap(details, 6);
        }
        ui.full(content, details);
        ui.gap(content, 9);
        totals(content, order.subtotal, order.shipping, order.total);
    }

    private void showSeller(LinearLayout content) {
        heading(content, "Đăng sản phẩm", market.selectedShop().name + "  ·  gian hàng demo");
        LinearLayout form = ui.card(WHITE);
        EditText nameInput = formField(form, "Tên nguyên liệu", "Ví dụ: Cà chua bi", listingName,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 60, false,
                value -> listingName = value);
        ui.gap(form, 11);
        LinearLayout pack = ui.row();
        LinearLayout amountField = ui.col();
        EditText amountInput = formField(amountField, "Định lượng mỗi gói", "Ví dụ: 250", listingAmount,
                InputType.TYPE_CLASS_NUMBER, 6, false, value -> listingAmount = value);
        ui.share(pack, amountField);
        ui.gap(pack, 10);
        LinearLayout unitField = ui.col();
        EditText unitInput = formField(unitField, "Đơn vị", "g, ml hoặc quả", listingUnit,
                InputType.TYPE_CLASS_TEXT, 14, false, value -> listingUnit = value);
        ui.share(pack, unitField);
        ui.full(form, pack);
        ui.gap(form, 11);
        TextView commission = ui.text(commissionLabel(), 13, GREEN, true);
        EditText priceInput = formField(form, "Giá mỗi gói (đ)", "Ví dụ: 20000", listingPrice,
                InputType.TYPE_CLASS_NUMBER, 9, false, value -> {
                    listingPrice = value;
                    commission.setText(commissionLabel());
                });
        ui.gap(form, 8);
        ui.full(form, commission);
        ui.gap(form, 8);
        ui.full(form, ui.text("Sản phẩm được lưu và hiển thị trên thiết bị này.", 13, MUTED, false));
        ui.full(content, form);
        ui.gap(content, 10);
        ui.full(content, ui.button("Đăng vào cửa hàng", WHITE, GREEN,
                () -> publish(nameInput, amountInput, unitInput, priceInput)));

        int delivered = 0;
        long sales = 0;
        long fees = 0;
        for (Market.Order order : market.orders()) {
            if (order.shopId.equals(market.selectedShop().id) && order.status == Market.Status.DELIVERED) {
                delivered++;
                sales += order.subtotal;
                fees += Market.commission(order.subtotal);
            }
        }
        ui.gap(content, 15);
        LinearLayout earnings = ui.card(SOFT);
        ui.full(earnings, ui.text("Doanh thu mẫu · " + delivered + " đơn đã giao", 16, DARK, true));
        ui.gap(earnings, 8);
        costLine(earnings, "Tiền hàng", sales, false);
        ui.gap(earnings, 5);
        costLine(earnings, "Phí SmartMeal (5%)", fees, false);
        ui.gap(earnings, 7);
        costLine(earnings, "Cửa hàng nhận", sales - fees, true);
        ui.gap(earnings, 6);
        ui.full(earnings, ui.text("Chỉ tính tiền hàng của cửa hàng này, loại trừ phí giao.", 12, MUTED, false));
        ui.full(content, earnings);
    }

    private String commissionLabel() {
        int price = positiveInt(listingPrice);
        String label = "Hoa hồng minh họa · 5% tiền hàng";
        long commission = Market.commission(price);
        return price > 0 ? label + " · " + host.money(commission) + "/gói" : label;
    }

    private void publish(EditText nameInput, EditText amountInput, EditText unitInput, EditText priceInput) {
        if (listingName.trim().isEmpty()) {
            nameInput.setError("Nhập tên nguyên liệu.");
            nameInput.requestFocus();
            return;
        }
        if (listingUnit.trim().isEmpty()) {
            unitInput.setError("Nhập đơn vị định lượng.");
            unitInput.requestFocus();
            return;
        }
        int amount = positiveInt(listingAmount);
        if (amount < 1) {
            amountInput.setError("Nhập định lượng lớn hơn 0.");
            amountInput.requestFocus();
            return;
        }
        int price = positiveInt(listingPrice);
        if (price < 1) {
            priceInput.setError("Nhập giá lớn hơn 0.");
            priceInput.requestFocus();
            return;
        }
        try {
            Market.Product product = market.addListing(market.selectedShop().id, listingName.trim(),
                    amount, listingUnit.trim(), price);
            listingName = "";
            listingAmount = "";
            listingUnit = "";
            listingPrice = "";
            query = product.name;
            category = ALL;
            go(Page.STORE);
            host.message("Đã đăng " + product.name);
        } catch (IllegalArgumentException invalidListing) {
            String message = invalidListing.getMessage();
            host.message(message == null ? "Kiểm tra lại tên, định lượng và giá sản phẩm." : message);
        }
    }

    private void heading(LinearLayout content, String title, String subtitle) {
        TextView titleText = ui.serif(title, 28, INK);
        ui.heading(titleText);
        ui.full(content, titleText);
        ui.gap(content, 7);
        ui.full(content, ui.text(subtitle, 14, MUTED, false));
        ui.gap(content, 13);
    }

    private void totals(LinearLayout content, long subtotal, int shipping, long total) {
        LinearLayout summary = ui.card(SOFT);
        costLine(summary, "Tiền hàng", subtotal, false);
        ui.gap(summary, 5);
        costLine(summary, "Phí giao dự kiến", shipping, false);
        ui.gap(summary, 8);
        View divider = new View(host);
        divider.setBackgroundColor(0xFFCDDCC6);
        summary.addView(divider, -1, ui.dp(1));
        ui.gap(summary, 8);
        costLine(summary, "Tổng cộng", total, true);
        ui.full(content, summary);
    }

    private void costLine(LinearLayout parent, String label, long amount, boolean emphasis) {
        LinearLayout row = ui.row();
        ui.share(row, ui.text(label, emphasis ? 16 : 14, INK, emphasis));
        ui.gap(row, 6);
        row.addView(ui.text(host.money(amount), emphasis ? 19 : 14, GREEN, true));
        ui.full(parent, row);
    }

    private void empty(LinearLayout parent, String title, String description) {
        LinearLayout card = ui.card(WHITE);
        ui.iconInto(card, Symbol.BAG, GREEN, 25);
        ui.gap(card, 7);
        ui.full(card, ui.text(title, 16, INK, true));
        ui.gap(card, 5);
        ui.full(card, ui.text(description, 14, MUTED, false));
        ui.full(parent, card);
    }

    private TextView statusBadge(Market.Status status) {
        return ui.badge(status.label, status == Market.Status.DELIVERED ? GREEN : AMBER,
                status == Market.Status.DELIVERED ? WHITE : GOLD);
    }

    private LinearLayout scrollingRow(LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout items = ui.row();
        scroll.addView(items, new FrameLayout.LayoutParams(-2, -2));
        ui.full(parent, scroll);
        return items;
    }

    private TextView chip(String label, boolean selected, Runnable action) {
        TextView chip = ui.button(label, GREEN, WHITE, action);
        chip.setTextSize(13);
        chip.setSingleLine();
        styleChip(chip, selected);
        return chip;
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setTextColor(selected ? WHITE : GREEN);
        chip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(selected ? GREEN : WHITE));
        chip.setSelected(selected);
    }

    private EditText field(String hint, String value, int type, int maxLength, boolean multiline) {
        EditText input = new EditText(host);
        input.setTextSize(15);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setHint(hint);
        input.setSingleLine(!multiline);
        input.setInputType(multiline ? type | InputType.TYPE_TEXT_FLAG_MULTI_LINE : type);
        input.setGravity(multiline ? Gravity.START | Gravity.TOP : Gravity.START | Gravity.CENTER_VERTICAL);
        input.setMinHeight(ui.dp(multiline ? 72 : 48));
        input.setMaxLines(multiline ? 3 : 1);
        input.setBackground(ui.surface(WHITE, 13, BORDER));
        ui.pad(input, 11, 9, 11, 9);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        input.setText(value);
        return input;
    }

    private EditText formField(LinearLayout parent, String label, String hint, String value, int type,
                               int maxLength, boolean multiline, Consumer<String> onChange) {
        EditText input = field(hint, value, type, maxLength, multiline);
        input.setId(View.generateViewId());
        TextView caption = ui.text(label, 13, INK, true);
        caption.setLabelFor(input.getId());
        ui.full(parent, caption);
        ui.gap(parent, 5);
        ui.full(parent, input);
        watch(input, onChange);
        return input;
    }

    private void watch(EditText field, Consumer<String> onChange) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                onChange.accept(text.toString());
            }

            @Override
            public void afterTextChanged(Editable text) { }
        });
    }

    private String cartLabel() {
        int packs = 0;
        for (Market.CartLine line : market.cart()) {
            packs += line.quantity;
        }
        return packs == 0 ? "Giỏ hàng" : "Giỏ hàng (" + packs + ")";
    }

    private void go(Page target) {
        hideKeyboard();
        boolean back = target == Page.STORE || target == Page.CART && page == Page.CHECKOUT
                || target == Page.ORDERS && page == Page.ORDER;
        page = target;
        host.transition(back ? -1 : 1);
    }

    private void hideKeyboard() {
        View focused = host.getCurrentFocus();
        if (focused instanceof EditText) {
            InputMethodManager input = (InputMethodManager) host.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (input != null) {
                input.hideSoftInputFromWindow(focused.getWindowToken(), 0);
            }
        }
    }

    private static int positiveInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    private static String searchable(String text) {
        String normalized = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return DIACRITICS.matcher(normalized).replaceAll("").replace('đ', 'd');
    }
}
