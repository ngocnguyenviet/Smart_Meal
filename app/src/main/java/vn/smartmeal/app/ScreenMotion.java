package vn.smartmeal.app;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/** Keep the header and controls steady. Animate only the incoming scrolling content. */
final class ScreenMotion {
    private static final PathInterpolator EASE = new PathInterpolator(.16f, .85f, .28f, 1f);
    private final FrameLayout stage;

    ScreenMotion(FrameLayout stage) {
        this.stage = stage;
    }

    void display(View screen, View content, int direction, boolean lift) {
        boolean animate = stage.getChildCount() > 0 && direction != 0 && ValueAnimator.areAnimatorsEnabled();
        stage.removeAllViews();
        stage.addView(screen);
        if (!animate) return;
        float offset = stage.getResources().getDisplayMetrics().density * direction;
        content.setAlpha(.28f);
        content.setTranslationX(lift ? 0 : 29 * offset);
        content.setTranslationY(lift ? 26 * offset : 0);
        if (lift) {
            content.setScaleX(.975f);
            content.setScaleY(.975f);
        }
        content.animate().alpha(1f).translationX(0).translationY(0).scaleX(1).scaleY(1)
                .setDuration(lift ? 310 : 240).setInterpolator(EASE).start();
    }

    static void reveal(View view) {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        view.setPivotY(view.getHeight());
        view.setScaleY(0.15f);
        view.animate().scaleY(1f).setDuration(450).setInterpolator(EASE).start();
    }
}
