package vn.smartmeal.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.widget.SeekBar;
import java.util.function.IntConsumer;

/** A native accessible slider, drawn as a ruler whose midpoint is the selected value. */
@android.annotation.SuppressLint("ViewConstructor")
final class MeasurementRuler extends SeekBar {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Ui ui;
    private final int base, major;
    private float anchor;
    private int original;
    private boolean dragged;

    MeasurementRuler(MainActivity host, Ui ui, int min, int max, int value, int major, IntConsumer changed) {
        super(host);
        this.ui = ui;
        this.major = major;
        base = min;
        setMax(max - min);
        setProgress(value - min);
        setBackground(null);
        setKeyProgressIncrement(1);
        setOnSeekBarChangeListener(new OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                changed.accept(base + progress);
                invalidate();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
    }

    @Override protected void onDraw(Canvas c) {
        int value = getProgress() + base;
        float mid = getWidth() / 2f, spacing = ui.dp(9);
        int ticks = (int) (mid / spacing) + 1;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(ui.dp(12));
        for (int i = -ticks; i <= ticks; i++) {
            int n = value + i;
            if (n < base || n > base + getMax()) continue;
            float x = mid + i * spacing;
            boolean big = n % major == 0;
            paint.setColor(big ? AccountScreen.SECONDARY : 0xFF66736B);
            paint.setStrokeWidth(ui.dp(1));
            c.drawLine(x, ui.dp(big ? 34 : 48), x, ui.dp(73), paint);
            if (big) c.drawText(String.valueOf(major == 10 ? n / 10 : n), x, ui.dp(22), paint);
        }
        paint.setColor(AccountScreen.LIME);
        paint.setStrokeWidth(ui.dp(3));
        c.drawLine(mid, ui.dp(29), mid, ui.dp(86), paint);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                anchor = event.getX();
                original = getProgress();
                dragged = false;
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            case MotionEvent.ACTION_MOVE -> {
                int delta = Math.round((anchor - event.getX()) / ui.dp(9));
                if (delta != 0) dragged = true;
                setProgress(original + delta);
            }
            case MotionEvent.ACTION_UP -> {
                if (!dragged) {
                    setProgress(original + Math.round((anchor - getWidth() / 2f) / ui.dp(9)));
                    performClick();
                }
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            case MotionEvent.ACTION_CANCEL -> getParent().requestDisallowInterceptTouchEvent(false);
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
