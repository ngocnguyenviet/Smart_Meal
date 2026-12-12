package vn.smartmeal.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

final class Ui {
    static final int BACK = Color.rgb(250, 249, 245);
    static final int WHITE = Color.WHITE;
    static final int INK = Color.rgb(25, 45, 36);
    static final int MUTED = Color.rgb(83, 103, 92);
    static final int GREEN = Color.rgb(18, 103, 72);
    static final int DARK = Color.rgb(18, 72, 54);
    static final int SOFT = Color.rgb(226, 242, 232);
    static final int BORDER = Color.rgb(229, 230, 220);
    static final int GOLD = Color.rgb(255, 238, 205);
    static final int AMBER = Color.rgb(122, 76, 25);
    private static final Executor DECODE = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<Integer, Bitmap> THUMBS = new LruCache<>(8 * 1024 * 1024) {
        @Override protected int sizeOf(Integer key, Bitmap bitmap) {
            return bitmap.getAllocationByteCount();
        }
    };
    private final Context context;

    Ui(Context context) {
        this.context = context;
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    GradientDrawable surface(int color, float radius, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        if (stroke != 0) {
            background.setStroke(dp(1), stroke);
        }
        return background;
    }

    LinearLayout col() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout row() {
        LinearLayout layout = new LinearLayout(context);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    LinearLayout card(int color) {
        LinearLayout card = col();
        card.setBackground(surface(color, 19, color == WHITE ? BORDER : 0));
        pad(card, 15, 14, 15, 14);
        return card;
    }

    TextView text(CharSequence label, float size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        text.setIncludeFontPadding(false);
        return text;
    }

    TextView serif(CharSequence label, float size, int color) {
        TextView text = text(label, size, color, true);
        text.setTypeface(Typeface.create("serif", Typeface.BOLD));
        text.setLetterSpacing(-0.035f);
        return text;
    }

    void heading(TextView text) {
        if (Build.VERSION.SDK_INT >= 28) {
            text.setAccessibilityHeading(true);
        }
    }

    TextView button(CharSequence label, int foreground, int background, Runnable click) {
        TextView button = text(label, 14, foreground, true);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(46));
        pad(button, 12, 9, 12, 9);
        action(button, background, 13, 0, click);
        return button;
    }

    TextView badge(CharSequence label, int foreground, int background) {
        TextView text = text(label, 12, foreground, true);
        pad(text, 9, 6, 9, 6);
        text.setBackground(surface(background, 10, 0));
        return text;
    }

    void action(View view, int color, int radius, int stroke, Runnable click) {
        view.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x24618270), surface(color, radius, stroke), null));
        view.setOnClickListener(ignored -> click.run());
        view.setFocusable(true);
    }

    void pad(View v, int l, int t, int r, int b) {
        v.setPadding(dp(l), dp(t), dp(r), dp(b));
    }

    void gap(LinearLayout parent, int size) {
        parent.addView(new View(context), new LinearLayout.LayoutParams(
                parent.getOrientation() == LinearLayout.VERTICAL ? 1 : dp(size),
                parent.getOrientation() == LinearLayout.VERTICAL ? dp(size) : 1));
    }

    void full(LinearLayout parent, View child) {
        parent.addView(child, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    void share(LinearLayout row, View child) {
        row.addView(child, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    }

    Icon icon(Symbol symbol, int color) {
        return new Icon(context, symbol, color);
    }

    void iconInto(LinearLayout parent, Symbol symbol, int color, int size) {
        parent.addView(icon(symbol, color), dp(size), dp(size));
    }

    ImageView photo(int resource, int radius) {
        ImageView view = new ImageView(context);
        view.setBackground(surface(SOFT, radius, 0));
        view.setClipToOutline(true);
        if (resource != 0) view.setImageResource(resource);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    ImageView dishPhoto(MealPlanner.Meal meal, int radius) {
        int picture = switch (meal.id) {
            case "rice-tofu-tomato" -> R.drawable.dish_rice_tofu_tomato;
            case "rice-omelet" -> R.drawable.dish_rice_omelet;
            case "rice-ginger-chicken" -> R.drawable.dish_rice_ginger_chicken;
            case "pork-rice-noodle-soup" -> R.drawable.dish_pork_rice_noodle_soup;
            case "rice-turmeric-fish" -> R.drawable.dish_rice_turmeric_fish;
            case "chicken-glass-noodles" -> R.drawable.dish_chicken_glass_noodles;
            case "rice-pumpkin-shrimp" -> R.drawable.dish_rice_pumpkin_shrimp;
            case "rice-beef-greens" -> R.drawable.dish_rice_beef_greens;
            case "mushroom-tofu-noodles" -> R.drawable.dish_mushroom_tofu_noodles;
            case "egg-tomato-rice-soup" -> R.drawable.dish_egg_tomato_rice_soup;
            case "sardine-rice" -> R.drawable.dish_sardine_rice;
            case "chicken-cabbage-rice" -> R.drawable.dish_chicken_cabbage_rice;
            case "pork-green-bean-rice" -> R.drawable.dish_pork_green_bean_rice;
            case "tofu-sandwich" -> R.drawable.dish_tofu_sandwich;
            case "tuna-sandwich" -> R.drawable.dish_tuna_sandwich;
            case "rice-shrimp-water-spinach" -> R.drawable.dish_rice_shrimp_water_spinach;
            case "rice-tofu-mushroom" -> R.drawable.dish_rice_tofu_mushroom;
            case "vermicelli-egg" -> R.drawable.dish_vermicelli_egg;
            case "broken-rice-pork" -> R.drawable.dish_broken_rice_pork;
            case "beef-pho" -> R.drawable.dish_beef_pho;
            case "grilled-pork-noodles" -> R.drawable.dish_grilled_pork_noodles;
            case "egg-sandwich" -> R.drawable.dish_egg_sandwich;
            case "chicken-rice-shop" -> R.drawable.dish_chicken_rice_shop;
            case "crab-noodle-soup" -> R.drawable.dish_crab_noodle_soup;
            case "vegetarian-rice-shop" -> R.drawable.dish_vegetarian_rice_shop;
            case "chicken-pho" -> R.drawable.dish_chicken_pho;
            case "fish-noodle-soup" -> R.drawable.dish_fish_noodle_soup;
            case "shrimp-pork-rolls" -> R.drawable.dish_shrimp_pork_rolls;
            case "chicken-sticky-rice" -> R.drawable.dish_chicken_sticky_rice;
            case "nam-vang-noodles" -> R.drawable.dish_nam_vang_noodles;
            case "turmeric-noodles" -> R.drawable.dish_turmeric_noodles;
            case "braised-fish-rice-shop" -> R.drawable.dish_braised_fish_rice_shop;
            case "grilled-pork-sandwich" -> R.drawable.dish_grilled_pork_sandwich;
            default -> R.drawable.vietnamese_lunch;
        };
        return photo(picture, radius);
    }

    static int ingredientImage(String name) {
        return switch (name) {
            case "Bánh mì" -> R.drawable.ingredient_01;
            case "Bánh phở tươi" -> R.drawable.ingredient_02;
            case "Bánh tráng cuốn" -> R.drawable.ingredient_03;
            case "Bánh tráng nướng" -> R.drawable.ingredient_04;
            case "Bí đỏ" -> R.drawable.ingredient_05;
            case "Bún tươi" -> R.drawable.ingredient_06;
            case "Bắp cải" -> R.drawable.ingredient_07;
            case "Cua đồng xay" -> R.drawable.ingredient_08;
            case "Cà chua" -> R.drawable.ingredient_09;
            case "Cà rốt" -> R.drawable.ingredient_10;
            case "Cá basa phi lê" -> R.drawable.ingredient_11;
            case "Cá mòi hộp" -> R.drawable.ingredient_12;
            case "Cá ngừ hộp" -> R.drawable.ingredient_13;
            case "Cá rô phi phi lê" -> R.drawable.ingredient_14;
            case "Dưa leo" -> R.drawable.ingredient_15;
            case "Dầu ăn" -> R.drawable.ingredient_16;
            case "Giá đỗ" -> R.drawable.ingredient_17;
            case "Gạo" -> R.drawable.ingredient_18;
            case "Gạo nếp" -> R.drawable.ingredient_19;
            case "Gạo tấm" -> R.drawable.ingredient_20;
            case "Gừng" -> R.drawable.ingredient_21;
            case "Hoa hồi" -> R.drawable.ingredient_22;
            case "Hành lá" -> R.drawable.ingredient_23;
            case "Hành tây" -> R.drawable.ingredient_24;
            case "Hành tím" -> R.drawable.ingredient_25;
            case "Hẹ" -> R.drawable.ingredient_26;
            case "Hủ tiếu khô" -> R.drawable.ingredient_27;
            case "Miến dong khô" -> R.drawable.ingredient_28;
            case "Nghệ tươi" -> R.drawable.ingredient_29;
            case "Nước cốt chanh" -> R.drawable.ingredient_30;
            case "Nước dùng bò" -> R.drawable.ingredient_31;
            case "Nước dùng gà" -> R.drawable.ingredient_32;
            case "Nước dùng heo" -> R.drawable.ingredient_33;
            case "Nước mắm" -> R.drawable.ingredient_34;
            case "Nước tương" -> R.drawable.ingredient_35;
            case "Nấm bào ngư" -> R.drawable.ingredient_36;
            case "Nấm hương khô" -> R.drawable.ingredient_37;
            case "Nấm đùi gà" -> R.drawable.ingredient_38;
            case "Rau cải" -> R.drawable.ingredient_39;
            case "Rau muống" -> R.drawable.ingredient_40;
            case "Rau mùi" -> R.drawable.ingredient_41;
            case "Rau ngót" -> R.drawable.ingredient_42;
            case "Rau thơm" -> R.drawable.ingredient_43;
            case "Sườn heo" -> R.drawable.ingredient_44;
            case "Sả" -> R.drawable.ingredient_45;
            case "Sốt mayonnaise" -> R.drawable.ingredient_46;
            case "Sợi mì Quảng tươi" -> R.drawable.ingredient_47;
            case "Thì là" -> R.drawable.ingredient_48;
            case "Thịt bò" -> R.drawable.ingredient_49;
            case "Thịt gà" -> R.drawable.ingredient_50;
            case "Thịt heo bằm" -> R.drawable.ingredient_51;
            case "Thịt nạc vai heo" -> R.drawable.ingredient_52;
            case "Tiêu xay" -> R.drawable.ingredient_53;
            case "Trứng cút" -> R.drawable.ingredient_54;
            case "Trứng gà" -> R.drawable.ingredient_55;
            case "Tôm bóc vỏ" -> R.drawable.ingredient_56;
            case "Tương đen" -> R.drawable.ingredient_57;
            case "Tỏi" -> R.drawable.ingredient_58;
            case "Xà lách" -> R.drawable.ingredient_59;
            case "Đùi gà nguyên da" -> R.drawable.ingredient_60;
            case "Đường" -> R.drawable.ingredient_61;
            case "Đậu hũ" -> R.drawable.ingredient_62;
            case "Đậu phộng rang" -> R.drawable.ingredient_63;
            case "Đậu que" -> R.drawable.ingredient_64;
            case "Đồ chua" -> R.drawable.ingredient_65;
            default -> 0;
        };
    }

    View productPhoto(String name, int radius) {
        int id = ingredientImage(name);
        if (id == 0) {
            // Local shop listings may have no known photo. Never represent them as a different food.
            TextView mark = text(name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1))
                    .toUpperCase(Locale.ROOT), 22, GREEN, true);
            mark.setGravity(Gravity.CENTER);
            mark.setBackground(surface(SOFT, radius, 0));
            return mark;
        }
        ImageView view = photo(0, radius);
        Bitmap cached = THUMBS.get(id);
        if (cached != null) {
            view.setImageBitmap(cached);
        } else {
            Resources resources = context.getApplicationContext().getResources();
            WeakReference<ImageView> target = new WeakReference<>(view);
            DECODE.execute(() -> loadThumbnail(resources, id, target));
        }
        return view;
    }

    // Only bundled catalogue assets enter this process cache. Never cache a user's journal photos here.
    private static void loadThumbnail(Resources resources, int id, WeakReference<ImageView> target) {
        if (target.get() == null) return;
        Bitmap result = THUMBS.get(id);
        if (result == null) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = resources.getDisplayMetrics().density <= 2.5f ? 2 : 1;
            result = BitmapFactory.decodeResource(resources, id, options);
            if (result == null) return;
            result.prepareToDraw();
            THUMBS.put(id, result);
        }
        Bitmap bitmap = result;
        MAIN.post(() -> {
            ImageView view = target.get();
            if (view != null) view.setImageBitmap(bitmap);
        });
    }

    enum Symbol {
        LEAF, PLAN, CAMERA, JOURNAL, PLUS, SETTINGS, CHEVRON_LEFT, CHEVRON_RIGHT, HOME, STORE, BAG,
        CLOCK, SWAP, CHECK, FIRE, ARROW, PERSON, TARGET, ACTIVITY, RULER
    }

    // Icons are constructed in code with a required symbol and tint, never inflated from XML.
    @android.annotation.SuppressLint("ViewConstructor")
    static final class Icon extends View {
        private final Symbol symbol;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Icon(Context context, Symbol symbol, int color) {
            super(context);
            this.symbol = symbol;
            paint.setColor(color);
            paint.setStrokeWidth(1.7f);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStyle(Paint.Style.STROKE);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float size = Math.min(getWidth(), getHeight());
            canvas.save();
            canvas.translate((getWidth() - size) / 2, (getHeight() - size) / 2);
            canvas.scale(size / 24, size / 24);
            switch (symbol) {
                case PERSON -> {
                    canvas.drawCircle(12, 7, 4, paint);
                    canvas.drawArc(4, 14, 20, 26, 180, 180, false, paint);
                    line(canvas, 4, 20, 20, 20);
                }
                case TARGET -> {
                    canvas.drawCircle(12, 12, 9, paint);
                    canvas.drawCircle(12, 12, 5, paint);
                    canvas.drawCircle(12, 12, 1, paint);
                }
                case ACTIVITY -> poly(canvas, false, 2, 12, 6, 12, 9, 4, 14, 20, 17, 12, 22, 12);
                case RULER -> {
                    canvas.drawRoundRect(2, 7, 22, 17, 2, 2, paint);
                    for (int i = 6; i < 22; i += 4) line(canvas, i, 7, i, i == 10 ? 13 : 11);
                }
                case CLOCK -> {
                    canvas.drawCircle(12, 12, 9, paint);
                    poly(canvas, false, 12, 6, 12, 12, 16, 14);
                }
                case SWAP -> {
                    poly(canvas, false, 3, 8, 20, 8, 16, 4);
                    poly(canvas, false, 21, 16, 4, 16, 8, 20);
                }
                case CHECK -> poly(canvas, false, 4, 12, 10, 18, 20, 6);
                case ARROW -> {
                    line(canvas, 4, 12, 20, 12);
                    poly(canvas, false, 14, 6, 20, 12, 14, 18);
                }
                case FIRE -> {
                    path.reset();
                    path.moveTo(11, 2);
                    path.cubicTo(12, 9, 3, 9, 5, 17);
                    path.cubicTo(8, 25, 21, 22, 19, 12);
                    path.lineTo(16, 14);
                    path.quadTo(17, 7, 11, 2);
                    canvas.drawPath(path, paint);
                }
                case LEAF -> {
                    path.reset();
                    path.moveTo(5, 16);
                    path.cubicTo(1, 9, 9, 4, 20, 4);
                    path.cubicTo(19, 17, 13, 22, 6, 18);
                    canvas.drawPath(path, paint);
                    line(canvas, 4, 21, 15, 10);
                }
                case PLAN -> {
                    canvas.drawRoundRect(3, 5, 21, 21, 3, 3, paint);
                    line(canvas, 3, 10, 21, 10);
                    line(canvas, 8, 3, 8, 7);
                    line(canvas, 16, 3, 16, 7);
                    line(canvas, 8, 15, 11, 15);
                    line(canvas, 14, 15, 16, 15);
                }
                case CAMERA -> {
                    poly(canvas, true, 4, 6, 8, 6, 10, 4, 14, 4, 16, 6, 20, 6,
                            22, 8, 22, 18, 20, 20, 4, 20, 2, 18, 2, 8);
                    canvas.drawCircle(12, 13, 3.5f, paint);
                }
                case JOURNAL -> {
                    canvas.drawRoundRect(5, 3, 20, 21, 2, 2, paint);
                    line(canvas, 3, 7, 7, 7);
                    line(canvas, 3, 12, 7, 12);
                    line(canvas, 3, 17, 7, 17);
                    line(canvas, 11, 9, 16, 9);
                    line(canvas, 11, 14, 16, 14);
                }
                case PLUS -> poly(canvas, true, 12, 2, 14.6f, 9.4f, 22, 12,
                        14.6f, 14.6f, 12, 22, 9.4f, 14.6f, 2, 12, 9.4f, 9.4f);
                case SETTINGS -> {
                    line(canvas, 3, 6, 7, 6);
                    line(canvas, 11, 6, 21, 6);
                    canvas.drawCircle(9, 6, 2, paint);
                    line(canvas, 3, 12, 13, 12);
                    line(canvas, 17, 12, 21, 12);
                    canvas.drawCircle(15, 12, 2, paint);
                    line(canvas, 3, 18, 9, 18);
                    line(canvas, 13, 18, 21, 18);
                    canvas.drawCircle(11, 18, 2, paint);
                }
                case CHEVRON_LEFT -> poly(canvas, false, 15, 6, 9, 12, 15, 18);
                case CHEVRON_RIGHT -> poly(canvas, false, 9, 6, 15, 12, 9, 18);
                case HOME -> {
                    poly(canvas, false, 2, 11, 12, 3, 22, 11);
                    poly(canvas, false, 5, 10, 5, 21, 10, 21, 10, 15, 14, 15,
                            14, 21, 19, 21, 19, 10);
                }
                case STORE -> {
                    poly(canvas, true, 5, 3, 19, 3, 22, 9, 2, 9);
                    poly(canvas, false, 4, 9, 4, 21, 20, 21, 20, 9);
                    poly(canvas, false, 10, 21, 10, 14, 15, 14, 15, 21);
                }
                case BAG -> {
                    canvas.drawRoundRect(4, 7, 20, 21, 2, 2, paint);
                    canvas.drawArc(8, 3, 16, 12, 180, 180, false, paint);
                }
            }
            canvas.restore();
        }

        private void line(Canvas canvas, float a, float b, float c, float d) {
            canvas.drawLine(a, b, c, d, paint);
        }

        private void poly(Canvas canvas, boolean close, float... points) {
            path.reset();
            path.moveTo(points[0], points[1]);
            for (int i = 2; i < points.length; i += 2) {
                path.lineTo(points[i], points[i + 1]);
            }
            if (close) {
                path.close();
            }
            canvas.drawPath(path, paint);
        }
    }
}
