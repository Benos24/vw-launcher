package ma.passat.mib;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

import static ma.passat.mib.Ui.*;

/**
 * The whole top bar while the volume changes: it fills from left to right, in the colour of what is playing.
 * The finger moves the level from where it is, wherever it lands: a tap on the right never puts the sound at full.
 */
final class VolumeBar extends View {
    interface Knob { void level(int v); void mute(boolean on); void released(); }

    boolean held;   // finger on it
    int level, max = 30;
    boolean muted;
    private final Knob knob;
    private int color, tint;   // tint: colour number of the logo, 0 = its own colours
    private Drawable logo;
    private String name = "", under;   // title, artist
    private final TextPaint pen = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path horn = new Path();
    private float downX;
    private int from, finger, key;   // key pressed: -1, 1, 2 = mute, 0 = the bar itself

    private static final int HORN = 545;

    private float plus() { return getWidth() - px(62); }
    private float minus() { return plus() - px(100); }

    VolumeBar(Context c, Knob knob) {
        super(c);
        this.knob = knob;
        live(this, o -> ((View) o).invalidate());
    }

    /** In the band at the bottom: a card with round corners. 0 = the whole top bar. */
    void round(float k) {
        setClipToOutline(k > 0);
        setOutlineProvider(k <= 0 ? null : new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), k); }
        });
    }

    void sound(int color, Drawable logo, int tint, String name, String under) { this.under = under; this.color = color; this.logo = logo; this.tint = tint; this.name = name; invalidate(); }

    void set(int level, boolean muted, int max) {
        this.max = max;
        this.muted = muted;
        this.level = Math.max(0, Math.min(max, level));
        invalidate();
    }

    /** White, more or less covered by the colour. */
    private static int pale(int c, float k) {
        int r = 0xFF;
        for (int s = 16; s >= 0; s -= 8) r = r << 8 | Math.round(255 - (255 - (c >> s & 255)) * k);
        return r;
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cy = h / 2, x = w * level / max;
        int ink = col(OVER);
        pen.setShader(null);
        pen.setStyle(Paint.Style.FILL);
        float left = logo == null ? px(28) : logo.getBounds().right + px(20), room = px(HORN - 45) - left, size = 26;
        String title, sub = null;
        pen.setTypeface(montserrat(getContext(), 600));
        pen.setTextSize(px(19));
        if (under != null) sub = TextUtils.ellipsize(under, pen, room, TextUtils.TruncateAt.END).toString();
        float wide = sub == null ? 0 : pen.measureText(sub);
        pen.setTypeface(montserrat(getContext(), 800));
        pen.setTextSize(px(26));
        while (size > 21 && pen.measureText(name) > room) pen.setTextSize(px(1) * --size);
        title = TextUtils.ellipsize(name, pen, room, TextUtils.TruncateAt.END).toString();
        wide = Math.max(wide, pen.measureText(title));
        c.drawColor(blend(scale(color, .2f) | 0xFF000000, pale(color, .2f)));
        if (!muted && level > 0) {
            pen.setColor(0xFFFFFFFF);
            pen.setShader(new LinearGradient(0, 0, x, 0, blend(scale(color, .78f), pale(color, .5f)), blend(scale(color, 1.08f), pale(color, .62f)), Shader.TileMode.CLAMP));
            c.drawRect(0, 0, x, h, pen);
            pen.setShader(null);
            pen.setColor(ink);
            boolean crossed = x > px(HORN - 22) && x < px(612 + 95) || x > left - px(4) && x < left + wide + px(9);   // never a line through the figure, nor the title
            c.drawRect(x - px(5), 0, x, crossed ? h * .16f : h, pen);
            if (crossed) c.drawRect(x - px(5), h * .84f, x, h, pen);
        }
        pen.setColor(blend(pale(color, .65f), pale(color, .8f)));
        c.drawRect(0, h - px(3), w, h, pen);

        if (logo != null) {
            if (tint != 0) logo.setColorFilter(col(tint), android.graphics.PorterDuff.Mode.SRC_IN);
            android.graphics.Rect b = logo.getBounds();
            horn.rewind();
            horn.addRoundRect(b.left, b.top, b.right, b.bottom, px(10), px(10), Path.Direction.CW);   // covers are square
            c.save();
            c.clipPath(horn);
            logo.draw(c);
            c.restore();
        }
        pen.setTextAlign(Paint.Align.LEFT);
        pen.setColor(ink);
        pen.setTextSize(px(1) * size);
        text(c, title, left, sub == null ? cy : cy - px(13));
        if (sub != null) {
            pen.setTypeface(montserrat(getContext(), 600));
            pen.setTextSize(px(19));
            pen.setColor(col(OVER2));
            text(c, sub, left, cy + px(17));
            pen.setColor(ink);
            pen.setTypeface(montserrat(getContext(), 800));
        }
        pen.setTextSize(px(muted ? 34 : h > px(100) ? 66 : 52));
        text(c, muted ? "MUET" : String.valueOf(level), px(612), cy);
        horn(c, px(HORN), cy, px(1) * 1.35f);
        for (int side = -1; side <= 1; side += 2) {
            float bx = side < 0 ? minus() : plus();
            pen.setStyle(Paint.Style.FILL);
            pen.setColor(blend(key == side ? 0x66FFFFFF : 0x33FFFFFF, key == side ? 0xFFFFFFFF : 0x99FFFFFF));
            c.drawCircle(bx, cy, px(30), pen);
            pen.setColor(ink);
            stroke(5);
            c.drawLine(bx - px(10), cy, bx + px(10), cy, pen);
            if (side > 0) c.drawLine(bx, cy - px(10), bx, cy + px(10), pen);
        }
        pen.setStyle(Paint.Style.FILL);
    }

    private void text(Canvas c, String s, float x, float cy) {
        c.drawText(s, x, cy + pen.getTextSize() * .355f, pen);   // capitals and figures of Montserrat, centred
    }

    private void stroke(float w) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeWidth(px(w));
    }

    private void horn(Canvas c, float x, float cy, float u) {
        horn.rewind();
        horn.moveTo(x - 2 * u, cy - 7 * u); horn.lineTo(x + 7 * u, cy - 15 * u); horn.lineTo(x + 7 * u, cy + 15 * u); horn.lineTo(x - 2 * u, cy + 7 * u);
        horn.lineTo(x - 10 * u, cy + 7 * u); horn.lineTo(x - 10 * u, cy - 7 * u); horn.close();
        c.drawPath(horn, pen);
        stroke(4);
        if (level > 0 || muted) for (int r = 9; r <= 17; r += 8) c.drawArc(x + (11 - r) * u, cy - r * u, x + (11 + r) * u, cy + r * u, -42, 84, false, pen);
        if (muted) { stroke(5); c.drawLine(x - 12 * u, cy - 16 * u, x + 26 * u, cy + 16 * u, pen); }
        pen.setStyle(Paint.Style.FILL);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int i = e.getActionMasked() == MotionEvent.ACTION_DOWN ? 0 : e.findPointerIndex(finger);
        if (i < 0) return true;   // another finger: only the first one moves the level, else lifting it would make the sound jump to the other
        float x = e.getX(i);
        int over = x >= plus() - px(50) ? 1 : x >= minus() - px(50) ? -1 : x >= px(HORN - 35) && x < px(HORN + 50) ? 2 : 0;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                held = true;
                finger = e.getPointerId(0);
                downX = x;
                from = level;
                key = over;
                break;
            case MotionEvent.ACTION_MOVE:
                if (key != 0 && key != over || key == 2 && Math.abs(x - downX) > px(20)) { key = 0; downX = x; from = level; }   // no longer a tap
                if (key == 0) {
                    int want = from + Math.round((x - downX) * max / getWidth());
                    if (want < 0 || want > max) { from = want < 0 ? 0 : max; downX = x; want = from; }   // at the end: coming back acts at once
                    ask(want);
                }
                break;
            case MotionEvent.ACTION_UP:
                if (key == 2) { muted = !muted; knob.mute(muted); }
                else if (key != 0) { if (muted && level == (key > 0 ? max : 0)) knob.mute(muted = false); else ask(level + key); }
                letGo();
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(e.getActionIndex()) == finger) letGo();
                break;
            case MotionEvent.ACTION_CANCEL:
                letGo();
                break;
            default: return true;
        }
        invalidate();
        return true;
    }

    private void letGo() {
        finger = -1;
        held = false;
        key = 0;
        knob.released();
    }

    private void ask(int v) {
        v = Math.max(0, Math.min(max, v));
        if (v == level) return;
        level = v;
        muted = false;
        knob.level(v);
    }
}
