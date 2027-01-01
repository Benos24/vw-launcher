package ma.passat.mib;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import static ma.passat.mib.Ui.px;

/**
 * The apps in the order of the menu, moved with a finger as on a phone: held for a moment an icon comes off, follows the finger, the others
 * make room for it, and the list scrolls by itself near its edges. Same six columns and same pages as the menu.
 */
final class Arrange extends ScrollView {
    static final int ACROSS = 6, PAGE = 12;                  // as the menu
    private static final int HOLD = 280, ROW = 142, HEAD = 40, EDGE = 70;

    interface Host {
        View cell(Apps.AppInfo a);
        TextView title(String s);
        void tap(Apps.AppInfo a);
        void moved(List<Apps.AppInfo> now);
    }

    private final Host host;
    private final List<Apps.AppInfo> apps;
    private final List<View> cells = new ArrayList<>();      // same order as apps
    private final FrameLayout field;
    private int wide;                                        // of a cell
    private View held;
    private float downX, downY, lastX, lastY, gripX, gripY;
    private boolean ours;                                    // the finger moves an icon: nothing else gets it
    private final Runnable lift = this::lift, roll = this::roll;

    Arrange(Context c, List<Apps.AppInfo> list, Host h) {
        super(c);
        host = h;
        apps = new ArrayList<>(list);
        field = new FrameLayout(c);
        field.setClipChildren(false);
        setClipToPadding(false);
        setVerticalScrollBarEnabled(false);
        addView(field, new LayoutParams(-1, -2));
        for (int p = 0; p * PAGE < apps.size(); p++) {
            TextView t = host.title("Page " + (p + 1));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, px(HEAD));
            lp.topMargin = px(p * (2 * ROW + HEAD));
            lp.leftMargin = px(10);
            t.setGravity(Gravity.CENTER_VERTICAL);
            field.addView(t, lp);
        }
        for (Apps.AppInfo a : apps) {
            LinearLayout box = new LinearLayout(c);
            box.setGravity(Gravity.CENTER);
            box.addView(host.cell(a), new LinearLayout.LayoutParams(-1, -1));
            box.setOnClickListener(v -> host.tap(a));
            Ui.press(box, 18);
            box.setContentDescription(a.label);
            cells.add(box);
            field.addView(box);
        }
        View end = new View(c);                              // gives the field its height
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1, 1);
        lp.topMargin = Math.round(y(Math.max(0, apps.size() - 1))) + px(ROW + 12);
        field.addView(end, lp);
    }

    private float x(int i) { return i % ACROSS * wide; }
    private static float y(int i) { return px(i / ACROSS * ROW + (i / PAGE + 1) * HEAD); }

    @Override protected void onMeasure(int w, int h) {
        int now = MeasureSpec.getSize(w) / ACROSS;
        if (now != wide) {
            wide = now;
            for (int i = 0; i < cells.size(); i++) {
                View v = cells.get(i);
                v.setLayoutParams(new FrameLayout.LayoutParams(wide, px(ROW)));
                v.setTranslationX(x(i));
                v.setTranslationY(y(i));
            }
        }
        super.onMeasure(w, h);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(lift);
        removeCallbacks(roll);
        super.onDetachedFromWindow();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        lastX = e.getX();
        lastY = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX;
                downY = lastY;
                ours = false;
                removeCallbacks(lift);
                postDelayed(lift, HOLD);
                break;
            case MotionEvent.ACTION_MOVE:
                if (held != null) { follow(); return true; }
                if (Math.hypot(lastX - downX, lastY - downY) > px(14)) removeCallbacks(lift);   // it scrolls
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                removeCallbacks(lift);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(lift);
                if (held != null) drop();
        }
        return ours || super.dispatchTouchEvent(e);
    }

    private void lift() {
        View found = null;
        for (View v : cells) {
            float l = v.getTranslationX(), t = v.getTranslationY() - getScrollY();
            if (downX >= l && downX < l + v.getWidth() && downY >= t && downY < t + v.getHeight()) found = v;
        }
        if (found == null) return;
        MotionEvent no = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, downX, downY, 0);   // neither a press nor a scroll any more
        super.dispatchTouchEvent(no);
        no.recycle();
        ours = true;
        held = found;
        held.animate().cancel();
        gripX = lastX - held.getTranslationX();
        gripY = lastY + getScrollY() - held.getTranslationY();
        held.bringToFront();
        held.animate().scaleX(1.16f).scaleY(1.16f).setDuration(120).start();
        for (View v : cells) if (v != held) v.animate().alpha(.72f).setDuration(120).start();
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        postOnAnimation(roll);
    }

    private void follow() {
        held.setTranslationX(lastX - gripX);
        held.setTranslationY(lastY + getScrollY() - gripY);
        float cx = held.getTranslationX(), cy = held.getTranslationY();
        int from = cells.indexOf(held), to = from;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < cells.size(); i++) {
            double d = Math.hypot(x(i) - cx, y(i) - cy) - (i == from ? px(18) : 0);   // no coming and going between two places
            if (d < best) { best = d; to = i; }
        }
        if (to == from) return;
        cells.add(to, cells.remove(from));
        apps.add(to, apps.remove(from));
        for (int i = Math.min(from, to); i <= Math.max(from, to); i++) if (cells.get(i) != held) settle(cells.get(i), i);
    }

    private void settle(View v, int i) { v.animate().translationX(x(i)).translationY(y(i)).setDuration(190).start(); }

    /** Near an edge the list goes on by itself, faster closer to the edge. */
    private void roll() {
        if (held == null) return;
        float e = px(EDGE), past = lastY < e ? lastY - e : lastY > getHeight() - e ? lastY - getHeight() + e : 0;
        if (past != 0) {
            int was = getScrollY();
            scrollBy(0, Math.round(Math.max(-1.3f, Math.min(1.3f, past / e)) * px(13)));
            if (getScrollY() != was) follow();
        }
        postOnAnimation(roll);
    }

    private void drop() {
        View v = held;
        held = null;
        removeCallbacks(roll);
        int i = cells.indexOf(v);
        v.animate().translationX(x(i)).translationY(y(i)).scaleX(1).scaleY(1).setDuration(170).start();
        for (View o : cells) if (o != v) o.animate().alpha(1).setDuration(170).start();
        host.moved(new ArrayList<>(apps));
    }
}
