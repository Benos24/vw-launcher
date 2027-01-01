package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.View;

/**
 * Last picture of the map and of the tiles beside it, shown while the unit's own volume panel is open under it. As large as the pages,
 * transparent elsewhere. It takes the touches and hands them to the pages: Android makes a window that lets them through see-through (80 %).
 */
final class Still extends View {
    private Bitmap last, before, now, was;
    private long lastAt, beforeAt, nowAt;
    private final android.graphics.Paint pen = new android.graphics.Paint();
    private final Rect map = new Rect(), row = new Rect();
    private boolean painted;          // the tiles come from "now", not from the picture
    private int head;

    private final int top;            // of the pages on the screen
    private final java.util.function.Supplier<View> pages;

    Still(Context c, int top, java.util.function.Supplier<View> pages) { super(c); this.top = top; this.pages = pages; }

    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) mine = map.contains((int) e.getRawX(), (int) e.getRawY());
        // Where the finger is on the screen: this window may be parked under it, and in its own coordinates that looks like a wide swipe.
        e.offsetLocation(e.getRawX() - e.getX(), e.getRawY() - top - e.getY());
        if (!mine) pages.get().dispatchTouchEvent(e);   // same place, same size
        return true;
    }

    /** Painter of the tiles page without its map, over which Android slides the map into place; null = none. */
    java.util.function.Consumer<Canvas> veil;
    boolean asleep;                   // painted beside the screen for the next time, nothing to follow
    boolean held;                     // the picture is wanted, over the veil too
    boolean pinned;                   // over the veil, the map of the picture alone: the tiles beside it stay live

    private boolean mine;   // on the map, which is not there

    boolean ready() { return last != null; }
    long age() { return android.os.SystemClock.elapsedRealtime() - lastAt; }

    /** head: top of the map itself, a little lower than the picture kept of it. */
    void take(Bitmap b, Rect map, Rect row, int head) {
        this.map.set(map);
        this.head = head;
        this.row.set(row);
        painted = false;
        if (before != null) before.recycle();
        before = last;
        beforeAt = lastAt;
        last = b;
        lastAt = android.os.SystemClock.elapsedRealtime();
        invalidate();
    }

    /** The last one may already show the camera or the radar: the one before does not. */
    void stepBack() {
        if (last == null) return;
        if (before == null) { if (age() < 1000) clear(); return; }
        last.recycle();
        last = before;
        lastAt = beforeAt;
        before = null;
        invalidate();
    }

    boolean hasBefore() { return before != null; }

    void clear() {
        if (last != null) last.recycle();
        if (before != null) before.recycle();
        last = before = now = was = null;
        painted = false;
        invalidate();
    }

    /** The tiles painted again in screen coordinates: their colours changed since the picture. */
    void row(java.util.function.Consumer<Canvas> painter) { row(painter, false); }
    /** atOnce: nothing of the picture's own tiles is to be seen, not even while they melt. */
    void row(java.util.function.Consumer<Canvas> painter, boolean atOnce) {
        if (row.isEmpty()) return;
        was = painted ? now : null;
        now = Bitmap.createBitmap(row.right - map.left, row.height(), Bitmap.Config.ARGB_8888);   // the strip of background over the map too
        Canvas c = new Canvas(now);
        c.translate(-map.left, -row.top);
        c.save();
        painter.accept(c);
        c.restore();
        c.clipRect(map.left, head, map.right, row.bottom);
        c.drawColor(0, android.graphics.PorterDuff.Mode.CLEAR);
        painted = true;
        nowAt = android.os.SystemClock.uptimeMillis() - (atOnce ? 1000 : 0);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        c.translate(0, -top);
        if (veil != null) { c.save(); veil.accept(c); c.restore(); if (!asleep) postInvalidateDelayed(250); if (!held) { if (pinned && last != null) c.drawBitmap(last, map, map, null); return; } }
        if (last == null) return;
        c.drawBitmap(last, map, map, null);
        if (was != null) c.drawBitmap(was, map.left, row.top, null); else c.drawBitmap(last, row, row, null);
        if (!painted) return;
        float in = Math.min(1, (android.os.SystemClock.uptimeMillis() - nowAt) / 160f);
        pen.setAlpha(Math.round(255 * in));
        c.drawBitmap(now, map.left, row.top, pen);
        if (in < 1) postInvalidateOnAnimation();
    }

    @Override public boolean hasOverlappingRendering() { return veil != null; }
}
