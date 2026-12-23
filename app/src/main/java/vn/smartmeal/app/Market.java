package vn.smartmeal.app;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Local marketplace with illustrative inventory, prices, and delivery. */
public final class Market {
    private static final String PREF_KEY = "market_state_v1";
    private static final int MAX_QUANTITY = 99;
    private static final String CUSTOM_PREFIX = "custom:";
    private static final String PRODUCE = "Rau củ";
    private static final String PROTEIN = "Thịt, cá, trứng";
    private static final String PANTRY = "Đồ khô & gia vị";
    private static final String OTHER = "Mặt hàng bổ sung";

    private static final List<Shop> SHOPS = Collections.unmodifiableList(Arrays.asList(
            new Shop("winmart-sample", "WinMart · mô phỏng", "Khu vực Bách Khoa, Hà Nội",
                    "25–40 phút", 18_000, 110),
            new Shop("pho-nho", "Tạp hóa Phố Nhỏ · mô phỏng", "Khu vực Tạ Quang Bửu, Hà Nội",
                    "15–25 phút", 12_000, 95),
            new Shop("bep-viet", "Siêu thị Bếp Việt · mô phỏng", "Khu vực Đại Cồ Việt, Hà Nội",
                    "30–45 phút", 15_000, 100)));

    private final SharedPreferences prefs;
    private final Map<String, Map<String, Product>> inventory = new LinkedHashMap<>();
    private final Map<String, Integer> quantities = new LinkedHashMap<>();
    private final List<Order> recentOrders = new ArrayList<>();
    private Shop selectedShop = SHOPS.get(0);

    public Market(SharedPreferences prefs) {
        this.prefs = prefs;
        createCatalogs();
        restore();
    }

    public List<Shop> shops() {
        return SHOPS;
    }

    public Shop selectedShop() {
        return selectedShop;
    }

    /** Compares the same basket at another shop without changing the cart. */
    public Quote quote(Shop shop) {
        Map<String, Product> products = inventory.get(shop.id);
        long subtotal = 0;
        int missing = 0;
        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            if (product == null) {
                missing += entry.getValue();
            } else {
                subtotal += (long) entry.getValue() * product.price;
            }
        }
        return new Quote(subtotal == 0 ? 0 : subtotal + shop.deliveryFee, missing);
    }

    static final class Quote {
        final long total;
        final int missing;

        Quote(long total, int missing) {
            this.total = total;
            this.missing = missing;
        }
    }

    static long commission(long subtotal) {
        return (subtotal * 5 + 50) / 100;
    }

    /** Reprices shared products at the new shop and returns the number of dropped packs. */
    public int selectShop(String shopId) {
        Shop shop = requireShop(shopId);
        if (selectedShop == shop) {
            return 0;
        }

        int dropped = 0;
        Map<String, Product> products = inventory.get(shop.id);
        Iterator<Map.Entry<String, Integer>> iterator = quantities.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Integer> cartEntry = iterator.next();
            if (!products.containsKey(cartEntry.getKey())) {
                dropped += cartEntry.getValue();
                iterator.remove();
            }
        }
        selectedShop = shop;
        save();
        return dropped;
    }

    public List<Product> products() {
        return Collections.unmodifiableList(new ArrayList<>(selectedInventory().values()));
    }

    public List<CartLine> cart() {
        List<CartLine> lines = new ArrayList<>();
        Map<String, Product> products = selectedInventory();
        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            lines.add(new CartLine(products.get(entry.getKey()), entry.getValue()));
        }
        return Collections.unmodifiableList(lines);
    }

    public int quantity(String productId) {
        return quantities.getOrDefault(productId, 0);
    }

    public void setQuantity(String productId, int quantity) {
        if (!selectedInventory().containsKey(productId)) {
            throw new IllegalArgumentException("Mặt hàng này không có ở cửa hàng đang chọn.");
        }
        if (quantity < 0 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Số lượng mỗi mặt hàng phải từ 0 đến 99.");
        }
        if (quantity == quantity(productId)) {
            return;
        }
        if (quantity == 0) {
            quantities.remove(productId);
        } else {
            quantities.put(productId, quantity);
        }
        save();
    }

    /** Prevalidates the entire batch, combines requirements before rounding, and mutates atomically. */
    public int addIngredients(List<Recipes.Ingredient> ingredients) {
        if (ingredients == null) {
            throw new IllegalArgumentException("Danh sách nguyên liệu không hợp lệ.");
        }
        if (ingredients.isEmpty()) {
            return 0;
        }

        Map<String, Product> products = selectedInventory();
        Map<String, Long> amounts = new LinkedHashMap<>();
        for (Recipes.Ingredient ingredient : ingredients) {
            if (ingredient == null || ingredient.name == null || ingredient.name.trim().isEmpty()
                    || ingredient.unit == null || ingredient.unit.trim().isEmpty()) {
                throw new IllegalArgumentException("Có nguyên liệu không hợp lệ. Giỏ hàng chưa thay đổi.");
            }
            if (ingredient.amount <= 0) {
                throw new IllegalArgumentException("Số lượng " + ingredient.name
                        + " phải lớn hơn 0. Giỏ hàng chưa thay đổi.");
            }
            String id = ingredientId(ingredient);
            if (!products.containsKey(id)) {
                if (hasProductNamed(products, ingredient.name)) {
                    throw new IllegalArgumentException("Đơn vị " + ingredient.unit + " của " + ingredient.name
                            + " không khớp quy cách cửa hàng. Giỏ hàng chưa thay đổi.");
                }
                throw new IllegalArgumentException("Cửa hàng chưa có " + ingredient.name + " ("
                        + ingredient.unit + "). Giỏ hàng chưa thay đổi.");
            }
            Long previous = amounts.get(id);
            long combined;
            try {
                combined = previous == null ? ingredient.amount : Math.addExact(previous, ingredient.amount);
            } catch (ArithmeticException overflow) {
                throw new IllegalArgumentException("Số lượng " + ingredient.name
                        + " vượt giới hạn 99 gói. Giỏ hàng chưa thay đổi.");
            }
            amounts.put(id, combined);
        }

        Map<String, Integer> updated = new LinkedHashMap<>();
        int added = 0;
        for (Map.Entry<String, Long> amount : amounts.entrySet()) {
            Product product = products.get(amount.getKey());
            int current = quantity(product.id);
            long packs = (amount.getValue() - 1) / product.packAmount + 1;
            if (packs > MAX_QUANTITY - current) {
                throw new IllegalArgumentException(product.name + " vượt giới hạn 99 gói (đang có "
                        + current + ", cần thêm " + packs + " gói). Giỏ hàng chưa thay đổi.");
            }
            int increment = (int) packs;
            updated.put(product.id, current + increment);
            added += increment;
        }

        quantities.putAll(updated);
        if (added > 0) {
            save();
        }
        return added;
    }

    private static boolean hasProductNamed(Map<String, Product> products, String name) {
        for (Product product : products.values()) {
            if (product.name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    public long subtotal() {
        return sum(cart());
    }

    public int shipping() {
        return quantities.isEmpty() ? 0 : selectedShop.deliveryFee;
    }

    public long total() {
        return subtotal() + shipping();
    }

    public Product addListing(String shopId, String name, int packAmount, String unit, int price) {
        Shop shop = requireShop(shopId);
        Product product = new Product(CUSTOM_PREFIX + UUID.randomUUID(),
                name, packAmount, unit, price, OTHER);
        inventory.get(shop.id).put(product.id, product);
        save();
        return product;
    }

    public Order checkout(String address) {
        String destination = required(address, "Nhập địa chỉ nhận hàng.");
        List<CartLine> items = cart();
        if (items.isEmpty()) {
            throw new IllegalStateException("Hãy thêm nguyên liệu vào giỏ hàng.");
        }
        Order order = new Order(UUID.randomUUID().toString(), selectedShop.id, selectedShop.name,
                destination, selectedShop.eta, System.currentTimeMillis(), items,
                selectedShop.deliveryFee, Status.RECEIVED);
        recentOrders.add(0, order);
        quantities.clear();
        save();
        return order;
    }

    public List<Order> orders() {
        return Collections.unmodifiableList(new ArrayList<>(recentOrders));
    }

    public Order advanceOrder(String id) {
        for (int index = 0; index < recentOrders.size(); index++) {
            Order order = recentOrders.get(index);
            if (!order.id.equals(id)) {
                continue;
            }
            if (order.status == Status.DELIVERED) {
                return order;
            }
            Status next = order.status == Status.RECEIVED ? Status.ON_THE_WAY : Status.DELIVERED;
            Order updated = new Order(order.id, order.shopId, order.shopName, order.address,
                    order.eta, order.createdAtMillis, order.items, order.shipping, next);
            recentOrders.set(index, updated);
            save();
            return updated;
        }
        return null;
    }

    private void createCatalogs() {
        Map<String, Recipes.Ingredient> ingredients = new LinkedHashMap<>();
        for (MealPlanner.Meal meal : MealPlanner.catalog()) {
            Recipes.Recipe recipe = Recipes.forMeal(meal);
            if (recipe == null) {
                continue;
            }
            for (Recipes.Ingredient ingredient : recipe.ingredients) {
                ingredients.putIfAbsent(ingredientId(ingredient), ingredient);
            }
        }

        List<Recipes.Ingredient> sorted = new ArrayList<>(ingredients.values());
        Collator collator = Collator.getInstance(new Locale("vi", "VN"));
        sorted.sort((left, right) -> collator.compare(left.name, right.name));
        for (Shop shop : SHOPS) {
            Map<String, Product> products = new LinkedHashMap<>();
            for (Recipes.Ingredient ingredient : sorted) {
                Pack pack = packFor(ingredient);
                int scaledPrice = pack.price * shop.pricePercent / 100;
                int shopPrice = ((scaledPrice + 500) / 1_000) * 1_000;
                Product product = new Product(ingredientId(ingredient), ingredient.name,
                        pack.amount, ingredient.unit, shopPrice, pack.category);
                products.put(product.id, product);
            }
            inventory.put(shop.id, products);
        }
    }

    private static String ingredientId(Recipes.Ingredient ingredient) {
        return "ingredient:" + ingredient.name + "|" + ingredient.unit;
    }

    // Representative pack sizes and prices, in the same units as the recipe amounts.
    private static Pack packFor(Recipes.Ingredient ingredient) {
        return switch (ingredient.name) {
            case "Gạo", "Gạo tấm", "Gạo nếp" -> new Pack(1_000, 28_000, PANTRY);
            case "Thịt gà", "Đùi gà nguyên da" -> new Pack(300, 38_000, PROTEIN);
            case "Thịt bò" -> new Pack(250, 65_000, PROTEIN);
            case "Thịt heo bằm", "Sườn heo", "Thịt nạc vai heo" ->
                    new Pack(300, 45_000, PROTEIN);
            case "Tôm bóc vỏ" -> new Pack(250, 49_000, PROTEIN);
            case "Cá rô phi phi lê", "Cá basa phi lê" -> new Pack(300, 35_000, PROTEIN);
            case "Cua đồng xay" -> new Pack(200, 28_000, PROTEIN);
            case "Trứng gà" -> new Pack(6, 22_000, PROTEIN);
            case "Trứng cút" -> new Pack(10, 15_000, PROTEIN);
            case "Đậu hũ" -> new Pack(250, 13_000, PROTEIN);
            case "Cá mòi hộp", "Cá ngừ hộp" -> new Pack(150, 23_000, PROTEIN);
            case "Bánh mì" -> new Pack(1, 5_000, PANTRY);
            case "Bún tươi", "Bánh phở tươi", "Sợi mì Quảng tươi" ->
                    new Pack(400, 16_000, PANTRY);
            case "Miến dong khô", "Hủ tiếu khô", "Đậu phộng rang" -> new Pack(200, 19_000, PANTRY);
            case "Bánh tráng cuốn" -> new Pack(10, 12_000, PANTRY);
            case "Bánh tráng nướng" -> new Pack(4, 10_000, PANTRY);
            case "Đường", "Tiêu xay", "Hoa hồi" -> new Pack(100, 10_000, PANTRY);
            case "Nấm hương khô" -> new Pack(50, 19_000, PANTRY);
            case "Sốt mayonnaise", "Tương đen", "Đồ chua" -> new Pack(200, 19_000, PANTRY);
            case "Dầu ăn" -> new Pack(500, 34_000, PANTRY);
            case "Nước dùng bò", "Nước dùng gà", "Nước dùng heo" -> new Pack(500, 26_000, PANTRY);
            case "Hành lá", "Rau mùi", "Thì là", "Rau thơm", "Hẹ" ->
                    new Pack(50, 7_000, PRODUCE);
            case "Tỏi", "Hành tím", "Gừng", "Nghệ tươi", "Sả" -> new Pack(100, 9_000, PRODUCE);
            default -> switch (ingredient.unit) {
                case "ml" -> new Pack(250, 18_000, PANTRY);
                case "g" -> new Pack(250, 12_000, PRODUCE);
                default -> new Pack(1, 8_000, OTHER);
            };
        };
    }

    private Map<String, Product> selectedInventory() {
        return inventory.get(selectedShop.id);
    }

    private static Shop requireShop(String id) {
        for (Shop shop : SHOPS) {
            if (shop.id.equals(id)) {
                return shop;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy cửa hàng.");
    }

    private void restore() {
        JSONObject saved;
        try {
            saved = new JSONObject(prefs.getString(PREF_KEY, "{}"));
        } catch (JSONException | ClassCastException ignored) {
            return;
        }

        JSONArray listings = saved.optJSONArray("listings");
        if (listings != null) {
            for (int index = 0; index < listings.length(); index++) {
                try {
                    JSONObject row = listings.getJSONObject(index);
                    Shop shop = requireShop(row.getString("shopId"));
                    Product product = decodeProduct(row.getJSONObject("product"));
                    if (product.id.startsWith(CUSTOM_PREFIX)) {
                        inventory.get(shop.id).put(product.id, product);
                    }
                } catch (JSONException | IllegalArgumentException ignored) {
                    // One damaged listing does not affect the built-in catalog.
                }
            }
        }

        try {
            selectedShop = requireShop(saved.optString("shopId", selectedShop.id));
        } catch (IllegalArgumentException ignored) {
            // Keep the default shop when a saved shop is no longer in the demo.
        }
        JSONObject savedCart = saved.optJSONObject("cart");
        if (savedCart != null) {
            // Use catalog order when restoring because JSON object keys are unordered.
            for (String productId : selectedInventory().keySet()) {
                int quantity = savedCart.optInt(productId);
                if (quantity > 0 && quantity <= MAX_QUANTITY) {
                    quantities.put(productId, quantity);
                }
            }
        }

        JSONArray orders = saved.optJSONArray("orders");
        if (orders != null) {
            for (int index = 0; index < orders.length(); index++) {
                try {
                    recentOrders.add(decodeOrder(orders.getJSONObject(index)));
                } catch (JSONException | IllegalArgumentException ignored) {
                    // Preserve the other orders if one saved record is damaged.
                }
            }
        }
    }

    private void save() {
        try {
            JSONArray listings = new JSONArray();
            for (Map.Entry<String, Map<String, Product>> shop : inventory.entrySet()) {
                for (Product product : shop.getValue().values()) {
                    if (product.id.startsWith(CUSTOM_PREFIX)) {
                        listings.put(new JSONObject().put("shopId", shop.getKey())
                                .put("product", encodeProduct(product)));
                    }
                }
            }
            JSONArray orders = new JSONArray();
            for (Order order : recentOrders) {
                orders.put(encodeOrder(order));
            }
            JSONObject state = new JSONObject().put("shopId", selectedShop.id)
                    .put("cart", new JSONObject(quantities))
                    .put("listings", listings).put("orders", orders);
            prefs.edit().putString(PREF_KEY, state.toString()).apply();
        } catch (JSONException exception) {
            throw new IllegalStateException("Không thể lưu giỏ hàng.", exception);
        }
    }

    private static JSONObject encodeProduct(Product product) throws JSONException {
        return new JSONObject().put("id", product.id).put("name", product.name)
                .put("packAmount", product.packAmount).put("unit", product.unit)
                .put("price", product.price).put("category", product.category);
    }

    private static Product decodeProduct(JSONObject row) throws JSONException {
        return new Product(row.getString("id"), row.getString("name"), row.getInt("packAmount"),
                row.getString("unit"), row.getInt("price"), row.optString("category", OTHER));
    }

    private static JSONObject encodeOrder(Order order) throws JSONException {
        JSONArray items = new JSONArray();
        for (CartLine item : order.items) {
            items.put(new JSONObject().put("product", encodeProduct(item.product))
                    .put("quantity", item.quantity));
        }
        return new JSONObject().put("id", order.id).put("shopId", order.shopId)
                .put("shopName", order.shopName).put("address", order.address)
                .put("eta", order.eta).put("createdAtMillis", order.createdAtMillis)
                .put("items", items).put("shipping", order.shipping)
                .put("status", order.status.name());
    }

    private static Order decodeOrder(JSONObject row) throws JSONException {
        List<CartLine> items = new ArrayList<>();
        JSONArray encoded = row.getJSONArray("items");
        for (int index = 0; index < encoded.length(); index++) {
            JSONObject item = encoded.getJSONObject(index);
            items.add(new CartLine(decodeProduct(item.getJSONObject("product")),
                    item.getInt("quantity")));
        }
        return new Order(row.getString("id"), row.getString("shopId"), row.getString("shopName"),
                row.getString("address"), row.getString("eta"), row.getLong("createdAtMillis"),
                items, row.getInt("shipping"), Status.valueOf(row.getString("status")));
    }

    private static long sum(List<CartLine> items) {
        long value = 0;
        for (CartLine item : items) {
            value += item.subtotal;
        }
        return value;
    }

    private static String required(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static final class Pack {
        final int amount;
        final int price;
        final String category;

        Pack(int amount, int price, String category) {
            this.amount = amount;
            this.price = price;
            this.category = category;
        }
    }

    public static final class Shop {
        public final String id;
        public final String name;
        public final String address;
        public final String eta;
        public final int deliveryFee;
        private final int pricePercent;

        private Shop(String id, String name, String address, String eta, int deliveryFee,
                int pricePercent) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.eta = eta;
            this.deliveryFee = deliveryFee;
            this.pricePercent = pricePercent;
        }
    }

    public static final class Product {
        public final String id;
        public final String name;
        public final int packAmount;
        public final String unit;
        public final int price;
        public final String category;

        private Product(String id, String name, int packAmount, String unit, int price,
                String category) {
            if (packAmount <= 0 || price <= 0) {
                throw new IllegalArgumentException("Quy cách và giá phải lớn hơn 0.");
            }
            this.id = id;
            this.name = required(name, "Nhập tên mặt hàng.");
            this.packAmount = packAmount;
            this.unit = required(unit, "Nhập đơn vị.");
            this.price = price;
            this.category = category;
        }
    }

    public static final class CartLine {
        public final Product product;
        public final int quantity;
        public final long subtotal;

        private CartLine(Product product, int quantity) {
            if (quantity <= 0 || quantity > MAX_QUANTITY) {
                throw new IllegalArgumentException("Số lượng giỏ hàng không hợp lệ.");
            }
            this.product = product;
            this.quantity = quantity;
            this.subtotal = (long) product.price * quantity;
        }
    }

    public enum Status {
        RECEIVED("Đã tiếp nhận"),
        ON_THE_WAY("Đang giao"),
        DELIVERED("Đã giao");

        public final String label;

        Status(String label) {
            this.label = label;
        }
    }

    public static final class Order {
        public final String id;
        public final String shopId;
        public final String shopName;
        public final String address;
        public final String eta;
        public final long createdAtMillis;
        public final List<CartLine> items;
        public final long subtotal;
        public final int shipping;
        public final long total;
        public final Status status;

        private Order(String id, String shopId, String shopName, String address, String eta,
                long createdAtMillis, List<CartLine> items, int shipping, Status status) {
            if (items.isEmpty() || shipping < 0) {
                throw new IllegalArgumentException("Đơn hàng không hợp lệ.");
            }
            this.id = id;
            this.shopId = shopId;
            this.shopName = shopName;
            this.address = address;
            this.eta = eta;
            this.createdAtMillis = createdAtMillis;
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.subtotal = sum(items);
            this.shipping = shipping;
            this.total = subtotal + shipping;
            this.status = status;
        }
    }
}
