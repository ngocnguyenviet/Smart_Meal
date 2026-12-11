package vn.smartmeal.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BACK = Color.rgb(248, 247, 241);
    static final int WHITE = Color.WHITE;
    static final int INK = Color.rgb(25, 45, 36);
    static final int MUTED = Color.rgb(83, 103, 92);
    static final int GREEN = Color.rgb(33, 95, 69);
    static final int DARK = Color.rgb(23, 67, 48);
    static final int SOFT = Color.rgb(229, 240, 222);
    static final int BORDER = Color.rgb(227, 231, 220);
    static final int GOLD = Color.rgb(255, 238, 205);
    static final int AMBER = Color.rgb(122, 76, 25);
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

    enum Symbol {
        LEAF, PLAN, CAMERA, JOURNAL, PLUS, SETTINGS, CHEVRON_LEFT, CHEVRON_RIGHT, HOME, STORE, BAG
    }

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
