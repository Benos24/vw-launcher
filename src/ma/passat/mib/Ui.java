package ma.passat.mib;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** View factory. Every size is given in "design pixels" of the 1280x720 mockup and scaled to the real screen. */
final class Ui {
    static float scale = 1f;
    static final int WHITE = Color.WHITE, GREY = 0xFFB8BBC0, DIM = 0xFF5A5D63, TILE = 0xFF050607;

    static void init(Activity a) {
        android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
        int w = Math.max(m.widthPixels, m.heightPixels), h = Math.min(m.widthPixels, m.heightPixels);
        scale = Math.min(w / 1280f, h / 720f);
    }

    static int px(float design) { return Math.round(design * scale); }

    static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    static ImageView icon(Context c, int res, int color, float size) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setColorFilter(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(px(size), px(size)));
        return v;
    }

    static GradientDrawable box(int fill, float radius, int stroke, float strokeW) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(px(radius));
        if (strokeW > 0) g.setStroke(Math.max(1, px(strokeW)), stroke);
        return g;
    }

    static GradientDrawable circle(int fill, int stroke, float strokeW) {
        GradientDrawable g = box(fill, 0, stroke, strokeW);
        g.setShape(GradientDrawable.OVAL);
        return g;
    }

    /** Round button holding a glyph (MIB4 media buttons). */
    static FrameLayout roundButton(Context c, int res, int glyph, int fill, int stroke, float size, String desc) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(circle(fill, stroke, stroke == 0 ? 0 : 1.5f));
        ImageView i = icon(c, res, glyph, size * 0.6f);
        f.addView(i, new FrameLayout.LayoutParams(px(size * 0.6f), px(size * 0.6f), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(px(size), px(size)));
        f.setContentDescription(desc);
        f.setClickable(true);
        f.setFocusable(true);
        pressRound(f);
        return f;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(float w, float h) {
        return new LinearLayout.LayoutParams(w < 0 ? (int) w : px(w), h < 0 ? (int) h : px(h));
    }

    static LinearLayout.LayoutParams weight(float wt) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, wt);
    }

    static View gap(Context c, float w) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(px(w), px(w)));
        return v;
    }

    static View separator(Context c) {
        View v = new View(c);
        v.setBackgroundColor(DIM);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Math.max(1, px(1.5f)), px(26));
        p.setMargins(px(6), 0, px(6), 0);
        v.setLayoutParams(p);
        return v;
    }

    /** Tile: near-black, with a very dark blue bevel, lighter at the top and on the left; no blur around it. */
    static void tile(View v) { v.setBackground(new Bevel()); }

    private static final class Bevel extends android.graphics.drawable.Drawable {
        private static final int[] SIDES = {0xFF1F6F94, 0xFF0A3244, 0xFF06212E, 0xFF14546F};   // top, right, bottom, left
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float l = b.left, t = b.top, r = b.right, d = b.bottom, m = Math.min(b.width(), b.height()) / 2f, w = px(3), k = px(14);
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(TILE);
            c.drawRoundRect(l + 1, t + 1, r - 1, d - 1, k, k, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(w);
            float[][] parts = {{l, t, r, t, r - m, t + m, l + m, t + m}, {r, t, r, d, r - m, d - m, r - m, t + m},
                    {r, d, l, d, l + m, d - m, r - m, d - m}, {l, d, l, t, l + m, t + m, l + m, d - m}};
            for (int i = 0; i < 4; i++) {   // each side in its colour, cut on the diagonal of the corners
                android.graphics.Path side = new android.graphics.Path();
                side.moveTo(parts[i][0], parts[i][1]);
                for (int j = 2; j < 8; j += 2) side.lineTo(parts[i][j], parts[i][j + 1]);
                side.close();
                c.save();
                c.clipPath(side);
                p.setColor(SIDES[i]);
                c.drawRoundRect(l + w / 2, t + w / 2, r - w / 2, d - w / 2, k - w / 2, k - w / 2, p);
                c.restore();
            }
        }

        @Override public void getOutline(android.graphics.Outline o) { o.setRoundRect(getBounds(), px(14)); }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /**
     * One centred line. Too long, it waits, leaves entirely on the left, then comes back from the right, for ever.
     * Follows the clock, so a new layout (the progress line, every second) cannot disturb it, unlike the scrolling of a TextView.
     */
    static final class Ticker extends View {
        private static final long WAIT = 2000;
        private final android.text.TextPaint p = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private String s = "";
        private float wide, gone;   // width of the text, distance already travelled
        private long since;

        Ticker(Context c, float size, int color, android.graphics.Typeface face) {
            super(c);
            p.setTextSize(px(size));
            p.setTypeface(face);
            p.setColor(color);
            setHorizontalFadingEdgeEnabled(true);
            setFadingEdgeLength(px(22));
        }

        void setText(String text) {
            if (text.equals(s)) return;   // the same text again must not restart it
            s = text;
            wide = p.measureText(s);
            since = android.os.SystemClock.uptimeMillis();
            setContentDescription(s);
            invalidate();
        }

        void setColor(int color) { p.setColor(color); invalidate(); }

        @Override protected void onMeasure(int w, int h) {
            android.graphics.Paint.FontMetrics f = p.getFontMetrics();
            setMeasuredDimension(MeasureSpec.getSize(w), (int) Math.ceil(f.descent - f.ascent));
        }

        private boolean rolls() { return wide > getWidth(); }
        @Override protected float getLeftFadingEdgeStrength() { return rolls() && gone > 0 ? 1 : 0; }
        @Override protected float getRightFadingEdgeStrength() { return rolls() ? 1 : 0; }

        @Override public void draw(android.graphics.Canvas c) {
            gone = 0;
            if (rolls()) {
                float lap = wide + getWidth(), speed = px(80) / 1000f;
                long t = (android.os.SystemClock.uptimeMillis() - since) % (WAIT + (long) (lap / speed));
                if (t > WAIT) { gone = (t - WAIT) * speed; postInvalidateOnAnimation(); }
                else postInvalidateDelayed(WAIT - t + 1);
            }
            super.draw(c);
        }

        @Override protected void onDraw(android.graphics.Canvas c) {
            float y = -p.getFontMetrics().ascent;
            if (!rolls()) { c.drawText(s, (getWidth() - wide) / 2, y, p); return; }
            c.drawText(s, gone < wide ? -gone : wide + getWidth() - gone, y, p);
        }
    }

    /** VW-style app icon: black rounded square with a coloured glyph, or the app's own icon inside it. */
    static FrameLayout appIcon(Context c, Apps.AppInfo a, float size, boolean vwStyle) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(box(0xFF08090A, size * 0.11f, 0xFF1E2024, 1));
        f.setElevation(px(4));
        ImageView i = new ImageView(c);
        Apps.Style s = vwStyle ? Apps.styleFor(a.label) : null;
        float inner;
        if (s != null) {
            i.setImageResource(s.icon);
            i.setColorFilter(s.color);
            inner = size * 0.52f;
        } else {
            i.setImageDrawable(a.fresh());
            inner = size * 0.72f;
        }
        f.addView(i, new FrameLayout.LayoutParams(px(inner), px(inner), Gravity.CENTER));
        return f;
    }

    /** Glyph for a bar slot: VW glyph if the app is known, otherwise its own icon. */
    static ImageView slotGlyph(Context c, Apps.AppInfo a, float size, boolean vwStyle) {
        ImageView i = new ImageView(c);
        Apps.Style s = (a != null && vwStyle) ? Apps.styleFor(a.label) : null;
        if (a == null) {
            i.setImageResource(R.drawable.ms_add); // empty slot: "+" so it is not mistaken for the app menu
            i.setColorFilter(DIM);
        } else if (s != null) {
            i.setImageResource(s.icon);
            i.setColorFilter(s.color);
        } else {
            i.setImageDrawable(a.fresh());
        }
        i.setLayoutParams(new LinearLayout.LayoutParams(px(size), px(size)));
        return i;
    }

    interface Picked { void on(Apps.AppInfo app); }

    /** App chooser used by every long press. "Aucune" clears the slot. */
    static void pickApp(Context c, String title, boolean allowNone, Picked cb) {
        final List<Apps.AppInfo> all = new ArrayList<>(Apps.all(c));
        java.util.Collections.sort(all, (x, y) -> x.label.compareToIgnoreCase(y.label));
        if (allowNone) all.add(0, null);
        BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return all.size(); }
            public Object getItem(int p) { return all.get(p); }
            public long getItemId(int p) { return p; }
            public View getView(int p, View v, ViewGroup parent) {
                LinearLayout r = row(c);
                r.setPadding(px(20), px(12), px(20), px(12));
                Apps.AppInfo a = all.get(p);
                ImageView i = new ImageView(c);
                if (a == null) { i.setImageResource(R.drawable.ms_close); i.setColorFilter(GREY); }
                else i.setImageDrawable(a.fresh());
                r.addView(i, lp(44, 44));
                TextView t = text(c, a == null ? "Aucune (vider l'emplacement)" : a.label, 22, WHITE, false);
                t.setPadding(px(20), 0, 0, 0);
                r.addView(t);
                return r;
            }
        };
        new Ui.Dlg(c)
                .setTitle(title)
                .setAdapter(ad, (d, which) -> cb.on(all.get(which)))
                .setNegativeButton("Annuler", null)
                .show();
    }

    /** Soft white ripple drawn over the view, so presses show on black without changing its look. */
    static void press(View v, float radius) {
        GradientDrawable mask = box(WHITE, radius, 0, 0);
        v.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, mask));
        v.setClickable(true);
    }

    static void pressRound(View v) {
        GradientDrawable mask = circle(WHITE, 0, 0);
        v.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, mask));
    }

    static void toast(Context c, String s) { android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show(); }

    static Drawable tinted(Context c, int res, int color) {
        Drawable d = c.getDrawable(res).mutate();
        d.setTint(color);
        return d;
    }

    private static final java.util.Set<android.app.Dialog> OPEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Height of the top bar when it lies above everything: tall dialogs stay below it. */
    static int dialogTop;

    static boolean dialogOpen() { for (android.app.Dialog d : OPEN) if (d.isShowing()) return true; return false; }

    static void closeDialogs() { for (android.app.Dialog d : new java.util.ArrayList<>(OPEN)) if (d.isShowing()) d.dismiss(); OPEN.clear(); }

    /** Dialog of the home screen: drawn above the nav window when Android allows it ("over other apps"). */
    static class Dlg extends android.app.AlertDialog.Builder {
        Dlg(Context c) { super(c, android.R.style.Theme_DeviceDefault_Dialog_Alert); }
        @Override public android.app.AlertDialog create() {
            android.app.AlertDialog d = super.create();
            if (getContext() instanceof android.view.ContextThemeWrapper && android.provider.Settings.canDrawOverlays(getContext())) {
                d.getWindow().setType(android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
                OPEN.add(d);
                android.view.View v = d.getWindow().getDecorView();
                v.addOnLayoutChangeListener((w, l, t, r, b, ol, ot, or, ob) -> v.post(() -> {
                    int room = getContext().getResources().getDisplayMetrics().heightPixels - dialogTop;
                    int[] at = new int[2];
                    v.getLocationOnScreen(at);
                    if (dialogTop == 0 || !d.isShowing() || at[1] >= dialogTop) return;
                    android.view.WindowManager.LayoutParams lp = d.getWindow().getAttributes();
                    lp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL;
                    lp.y = 0;
                    lp.height = Math.min(v.getHeight(), room);
                    d.getWindow().setAttributes(lp);
                }));
            }
            return d;
        }
    }
}
