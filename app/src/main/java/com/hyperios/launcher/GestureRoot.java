package com.hyperios.launcher;

import android.content.Context;
import android.view.MotionEvent;
import android.widget.FrameLayout;

/** Home screen gesture layer, following HyperOS full screen gestures. */
public class GestureRoot extends FrameLayout {

    public interface Listener {
        void onSwipeUp();

        void onSwipeDown();

        void onEdgeBack();
    }

    public boolean upEnabled = true;
    public boolean downEnabled = true;
    public boolean edgeEnabled = true;

    private final Listener listener;
    private final float slop;
    private final float threshold;
    private float downX, downY;
    private int mode; // 0 undecided, 1 vertical, 2 edge, 3 ignore

    public GestureRoot(Context c, Listener listener) {
        super(c);
        this.listener = listener;
        float d = c.getResources().getDisplayMetrics().density;
        slop = 12 * d;
        threshold = 56 * d;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                mode = 0;
                return false;
            case MotionEvent.ACTION_MOVE: {
                if (mode != 0) return mode == 1 || mode == 2;
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                if (Math.abs(dy) <= slop && Math.abs(dx) <= slop) return false;
                float w = getWidth();
                boolean fromEdge = downX < Math.max(w * 0.04f, 18 * getResources().getDisplayMetrics().density)
                        || downX > w - Math.max(w * 0.04f, 18 * getResources().getDisplayMetrics().density);
                if (edgeEnabled && fromEdge && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    mode = 2;
                } else if (Math.abs(dy) > Math.abs(dx) * 1.3f) {
                    if ((dy < 0 && upEnabled) || (dy > 0 && downEnabled)) mode = 1;
                    else mode = 3;
                } else {
                    mode = 3;
                }
                return mode == 1 || mode == 2;
            }
            default:
                return false;
        }
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                int m = mode;
                mode = 0;
                if (m == 2 && Math.abs(dx) > threshold) listener.onEdgeBack();
                else if (m == 1) {
                    if (dy < -threshold) listener.onSwipeUp();
                    else if (dy > threshold) listener.onSwipeDown();
                }
                return true;
            }
            default:
                return true;
        }
    }
}
