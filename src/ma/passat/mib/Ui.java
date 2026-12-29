package ma.passat.mib;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** View factory. Every size is given in "design pixels" of the 1280x720 mockup and scaled to the real screen. */
final class Ui {
    static final android.os.Handler UI = new android.os.Handler(android.os.Looper.getMainLooper());
    static float scale = 1f;
    static final int WHITE = Color.WHITE, GREY = 0xFFB8BBC0, TILE = 0xFF050607;

    /**
     * Colours that change between night (black) and day (pale blue): numbers of a line of NIGHT and DAY, not colours. text(), icon(), box(),
     * tint() and ink() accept them, and recolour() then changes everything in place: rebuilding the screen took a second and showed the page under it.
     * WHITE stays white: it is only for what always lies on a dark colour.
     */
    static final int INK = 1, SOFT = 2, DIM = 3, SEP = 4, HI = 5, LO = 6, SUN = 7, ORANGE = 8, NORTH = 9, GRIP = 10,
            OVER = 11, OVER2 = 12, OVER3 = 13, ROUND = 14, TRACK = 15, CARD = 16,   // on the colour of the cover or of the station: text, small text, times, buttons, track, empty card
            ACCENT = 17, CAR_HI = 18, CAR_LO = 19, FOG = 20, RAIN = 21, SNOW = 22, WAIT = 23, PANEL = 24, DOT = 25, HAIR = 26, RIPPLE = 27, MAP_BOX = 28,
            STAT = 29, GLASS = 30, GLASS_EDGE = 31, RING = 32, RING_LOW = 33, TICK = 34, TICK_SMALL = 35, ICE = 36;
    static final int OFFLINE = 38;   // Wi-Fi without Internet: a plain grey in every colour
    static final int PHONE = 37;   // CarPlay logo on its blue tile
    private static final int[] NIGHT = {0, WHITE, 0xFFD8DADD, 0xFF5A5D63, 0xFFAEB6BC,0xFFFF9A3C, 0xFF4FC3F0, 0xFFFFC23D, 0xFFFF8A1E, 0xFFFF3048, GREY,
            WHITE, 0xE6FFFFFF, 0xD0FFFFFF, 0x33FFFFFF, 0x38FFFFFF, 0xFF1A1C20,
            0xFF2ED0EE, 0xFFFF8A1E, 0xFF5BC8E8, GREY, 0xFF5BC8E8, WHITE, GREY, 0xFF1B1B1D, 0xFF6A6D72, 0x009DB6C4, 0x33FFFFFF, 0xFF23262B,
            0xFF2A2D33, 0xFF0F3547, 0xFF050C11, 0xFF3C9DC6, 0xFF0A3244, 0xFFC9D6DC, 0xFF5F8494, 0xFF4DB4FF, WHITE, 0xFF6A6D72};
    static final int DARK = 0xFF0C1A23;
    private static final int[] DAY = {0, DARK, DARK, 0xFF4D6675, 0xFF1F3542, 0xFF972F00, 0xFF004A80, 0xFFFFB000, 0xFFF26A00, 0xFFC80F28, 0xFF6D8593,
            DARK, DARK, DARK, 0x8CFFFFFF, 0x400C1A23, 0xFFEAF1F5,
            0xFF0074B8, 0xFF972F00, 0xFF004A80, 0xFF4A5A64, 0xFF00699E, 0xFF2F6F96, DARK, 0xFFD3DFE6, 0xFF8FA9B8, 0xFF9DB6C4, 0x2600364D, 0xFFB4C6D1,
            0xFF1F3542, 0xFFF6FAFC, 0xFFC9DCE7, 0xFF8FB4C6, 0xFF1F5F7C, 0xFF486371, 0xFF93A9B5, 0xFF0069C8, 0xFF0B2A5E, 0xFF8A8D91};

    // Blues that were part of the first theme: they take the colour chosen (see tone).
    private static final int[] TONED = {HAIR, STAT, MAP_BOX}, NIGHT0 = NIGHT.clone(), DAY0 = DAY.clone();

    private static void palette(int night, int byDay) {
        NIGHT[ACCENT] = night;
        DAY[ACCENT] = byDay;
        for (int i : TONED) { NIGHT[i] = tone(NIGHT0[i], night); DAY[i] = tone(DAY0[i], byDay); }
    }

    /** Colour chosen, as given for the night: changes with the theme, not with the mode. */
    static int chosen() { return NIGHT[ACCENT]; }
    /** The same by day. */
    static int byDay() { return DAY[ACCENT]; }

    /** A blue of the first theme in the hue of the colour chosen, as dark and as strong as it was. accent: in the shade of either mode. */
    static int tone(int c, int accent) {
        if (accent == 0xFF2ED0EE || accent == 0xFF0074B8) return c;
        float[] a = new float[3], h = new float[3];
        Color.colorToHSV(accent, a);
        Color.colorToHSV(c, h);
        h[0] = a[0];
        if (a[1] < .15f || accent == 0xFF33444F) h[1] *= .12f;   // white: greys
        return Color.HSVToColor(c >>> 24, h);
    }

    /** Red, orange, yellow and pink are also what an alert or a released handbrake is said with. */
    static boolean alarming(int accent) {
        float[] h = new float[3];
        Color.colorToHSV(accent, h);
        return h[1] >= .15f && (h[0] < 60 || h[0] > 320);
    }

    /** What is all right, next to something that may turn red or yellow: the colour chosen, or a pale shade of it when it could be taken for an alert. {night, day} */
    static int[] calm(int accent) {
        if (!alarming(accent)) return new int[]{accent, deep(accent)};
        float[] h = new float[3];
        Color.colorToHSV(accent, h);
        return new int[]{Color.HSVToColor(new float[]{h[0], .16f, .88f}), Color.HSVToColor(new float[]{h[0], .32f, .46f})};
    }

    static boolean day;     // mode chosen
    static float light;     // where the colours are now: 0 night, 1 day

    interface Live { void at(Object o); }
    private static final java.util.Map<Object, Live> LIVE = new java.util.WeakHashMap<>();
    private static final java.util.Set<Drawable> DUOS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Start of a new screen. */
    static void theme(boolean on, int accent) {
        day = on;
        light = on ? 1 : 0;
        palette(accent, deep(accent));
        LIVE.clear();
        DUOS.clear();
    }

    /** What follows the mode. The lambda must use its argument, never the object itself: the list must not keep old views alive. */
    static void live(Object o, Live l) { l.at(o); LIVE.put(o, l); }
    static void still(Object o) { LIVE.remove(o); }

    /** Everything takes the colours of that moment, 0 night to 1 day. No view is created, moved or measured. aside: window not on screen, left as it is. */
    static void recolour(float at, View aside) {
        light = at;
        for (Object o : LIVE.keySet().toArray()) { Live l = o == null || in(o, aside) ? null : LIVE.get(o); if (l != null) l.at(o); }
        for (Object d : DUOS.toArray()) if (d != null && !in(d, aside)) ((Drawable) d).invalidateSelf();
    }

    private static boolean in(Object o, View window) {
        if (window == null) return false;
        Object v = o instanceof Drawable ? ((Drawable) o).getCallback() : o;
        return v instanceof View && ((View) v).getRootView() == window.getRootView();
    }

    static int dayAccent() { return DAY[ACCENT]; }
    /** Shade of the chosen colour that can be read on the pale bars of the day mode. */
    static int deep(int accent) {
        switch (accent) {   // the choices of the settings, one by one: only darkened, they looked faded
            case 0xFF2ED0EE: return 0xFF0074B8;
            case 0xFF3E7BFF: return 0xFF0A50E0;
            case 0xFF19C2B0: return 0xFF007F73;
            case 0xFF3DDC84: return 0xFF008A36;
            case 0xFFFF8A1E: return 0xFFC85000;
            case 0xFFFF3048: return 0xFFD60029;
            case 0xFFB07CFF: return 0xFF7A1FE0;
            case 0xFFE8E8EA: return 0xFF33444F;
            case 0xFFFFC62E: return 0xFF8A6400;
            case 0xFFFF5FA8: return 0xFFC01570;
            default: return darker(accent, .5f);
        }
    }

    private static final java.util.Map<Integer, Typeface> SARABUN = new java.util.HashMap<>();

    /** All the text of the page with the car: Sarabun, free and close to the « VW Head » of the cars' own screens. weight: 500, 600 or 700. */
    static Typeface sarabun(Context c, int weight) {
        Typeface f = SARABUN.get(weight);
        if (f == null) {
            try { f = Typeface.createFromAsset(c.getAssets(), weight >= 700 ? "Sarabun-Bold.ttf" : weight >= 600 ? "Sarabun-SemiBold.ttf" : "Sarabun-Medium.ttf"); }
            catch (Exception e) { return montserrat(c, weight); }
            SARABUN.put(weight, f);
        }
        return f;
    }

    private static final java.util.Map<Integer, Typeface> FACES = new java.util.HashMap<>();

    static final String TITLE = "Bonne route, Amine\u00A0!";   // over the car, until another one is written in the settings

    static Typeface montserrat(Context c, int weight) {
        Typeface f = FACES.get(weight);   // read from the file once: the screen is rebuilt faster
        if (f == null) {
            try { f = new Typeface.Builder(c.getAssets(), "Montserrat.ttf").setFontVariationSettings("'wght' " + weight).build(); }
            catch (Exception e) { f = Typeface.create("sans-serif-medium", Typeface.NORMAL); }
            FACES.put(weight, f);
        }
        return f;
    }

    static int blend(int night, int byDay) {
        int c = 0;
        for (int s = 0; s < 32; s += 8) { int a = night >>> s & 255, b = byDay >>> s & 255; c |= Math.round(a + (b - a) * light) << s; }
        return c;
    }

    private static boolean live(int c) { return c > 0 && c < NIGHT.length; }
    static int col(int c) { return live(c) ? blend(NIGHT[c], DAY[c]) : c; }

    static void ink(TextView t, int c) { if (live(c)) live(t, o -> ((TextView) o).setTextColor(col(c))); else { still(t); t.setTextColor(c); } }
    /** Same, and bolder by day, because dark on pale looks thinner than white on black. The letters are only drawn thicker: another font would move everything. */
    static void inkBold(TextView t, int c, float more) {
        t.getPaint().setStyle(android.graphics.Paint.Style.FILL_AND_STROKE);
        live(t, o -> {
            TextView v = (TextView) o;
            v.getPaint().setStrokeWidth(v.getTextSize() * more * light);
            v.setTextColor(col(c));
            v.invalidate();
        });
    }

    static void tint(ImageView v, int c) { if (live(c)) live(v, o -> ((ImageView) o).setColorFilter(col(c))); else { still(v); v.setColorFilter(c); } }

    /** CarPlay logo without its green square: the symbol alone, or smaller with the name below while a title is shown. Coloured by tint(). */
    static final class PhoneLogo extends Drawable {
        final boolean named;
        private final boolean bar;   // top bar: smaller symbol, clear of the edge of the screen; same name
        private final boolean tile;  // player of the home screen: half the height of a cover
        private final Drawable symbol;
        private final android.graphics.Paint pen = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        PhoneLogo(Context c, boolean named, boolean bar) { this(c, named, bar, false); }
        PhoneLogo(Context c, boolean named, boolean bar, boolean tile) {
            this.tile = tile;
            this.named = named;
            this.bar = bar;
            symbol = c.getDrawable(R.drawable.carplay).mutate();
            pen.setColor(WHITE);
            pen.setTypeface(montserrat(c, tile ? 700 : 800));
            pen.setTextAlign(android.graphics.Paint.Align.CENTER);
        }
        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float h = b.height(), side = h * (named ? bar ? .6f : .72f : bar ? .8f : .96f), top = named ? bar ? h * .1f : 0 : (h - side) / 2;
            if (tile) { side = h * (named ? .5f : .6f); top = named ? h * .154f : (h - side) / 2; }
            int x = Math.round(b.exactCenterX() - side / 2), y = Math.round(b.top + top);
            symbol.setBounds(x, y, x + Math.round(side), y + Math.round(side));
            symbol.draw(c);
            if (!named) return;
            pen.setTextSize(h * (tile ? .125f : .21f));
            c.drawText("CarPlay", b.exactCenterX(), b.top + h * (tile ? .846f : .95f), pen);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { symbol.setColorFilter(f); pen.setColorFilter(f); invalidateSelf(); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private static final java.util.Map<String, android.graphics.Bitmap> METAL = new java.util.HashMap<>();

    /** Sign in raised metal, the same whatever the colour chosen. size: of the sign, in real pixels; the picture is 1.4 times as wide, for the edge and the shadow. */
    static android.graphics.Bitmap metal(Context x, int res, int size, boolean day) { return metal(x, res, null, size, day); }

    /** app: its own picture instead of a sign of ours. */
    private static android.graphics.Bitmap metal(Context x, int res, Apps.AppInfo app, int size, boolean day) {
        String key = (app == null ? "" + res : app.key() + "@" + System.identityHashCode(app.icon)) + "/" + size + "/" + day;
        android.graphics.Bitmap out = METAL.get(key);
        if (out != null) return out;
        // four times too large, then halved twice: each edge is averaged ONCE. Laid at its real size, the copies below add up their soft edges into steps
        int whole = size + 2 * Math.round(size * .2f), d = 4 * Math.round(size * .2f), all = 4 * whole;
        size *= 4;
        if (res == R.drawable.mo_colours) res = R.drawable.mo_colours_m;   // in one colour the gaps have to show
        float k = size / 52f, w = 2.4f * k;
        android.graphics.Paint q = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
        android.graphics.Bitmap sign = android.graphics.Bitmap.createBitmap(all, all, android.graphics.Bitmap.Config.ARGB_8888);
        if (app == null) {
            Drawable g = tinted(x, res, WHITE);
            g.setBounds(d, d, d + size, d + size);
            g.draw(new android.graphics.Canvas(sign));
        } else AppShape.draw(app.fresh(), new android.graphics.Canvas(sign), d + size * .06f, size * .88f);
        android.graphics.Bitmap flat = sign.extractAlpha(), wide = android.graphics.Bitmap.createBitmap(all, all, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(wide);
        q.setColor(0xFF1D2328);
        c.drawBitmap(flat, 0, 0, q);
        if (!day) for (int i = 0; i < 8; i++) c.drawBitmap(flat, (float) Math.cos(i * Math.PI / 4) * w, (float) Math.sin(i * Math.PI / 4) * w, q);
        out = android.graphics.Bitmap.createBitmap(all, all, android.graphics.Bitmap.Config.ARGB_8888);
        c = new android.graphics.Canvas(out);
        if (!day) {   // by day, mat graphite: neither edge nor highlight, too showy on a light bar
            q.setColor(0xFF000000);
            c.drawBitmap(wide, 0, 0, q);
            q.setColor(0xFF5D676F);
            c.drawBitmap(flat, 0, 1.3f * k, q);
            q.setColor(WHITE);
            c.drawBitmap(flat, 0, -k, q);
        }
        c = new android.graphics.Canvas(sign);
        q.setColor(0xFF000000);   // the gradient takes the alpha of the pen
        q.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));
        q.setShader(new android.graphics.LinearGradient(0, d + size / 12f, 0, d + size * 11 / 12f,
                day ? new int[]{0xFF5C6973, 0xFF3C4851} : new int[]{WHITE, 0xFFF1F4F6, 0xFFA4AEB6, 0xFFDFE4E8}, null, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(0, 0, all, all, q);
        new android.graphics.Canvas(out).drawBitmap(sign, 0, 0, null);
        android.graphics.Bitmap fine = quarter(out, whole);
        out = android.graphics.Bitmap.createBitmap(whole, whole, android.graphics.Bitmap.Config.ARGB_8888);
        c = new android.graphics.Canvas(out);
        q = new android.graphics.Paint();
        q.setMaskFilter(new android.graphics.BlurMaskFilter((day ? 2f : 3.5f) * k / 4, android.graphics.BlurMaskFilter.Blur.NORMAL));   // the shadow is soft: its real size will do
        int[] off = new int[2];
        android.graphics.Bitmap soft = quarter(wide, whole).extractAlpha(q, off);
        q.setMaskFilter(null);
        q.setColor(day ? 0x30001428 : 0xD0000000);
        c.drawBitmap(soft, off[0], off[1] + (day ? 1.5f : 2.5f) * k / 4, q);
        c.drawBitmap(fine, 0, 0, null);
        out.setHasMipMap(true);   // drawn smaller in the preview of the settings
        METAL.put(key, out);
        return out;
    }

    private static android.graphics.Bitmap quarter(android.graphics.Bitmap b, int side) { return android.graphics.Bitmap.createScaledBitmap(android.graphics.Bitmap.createScaledBitmap(b, 2 * side, 2 * side, true), side, side, true); }

    /** The same for a button: passes from one mode to the other with the rest. */
    static Drawable metal(Context x, int res, float size) {
        return new Duo(new android.graphics.drawable.BitmapDrawable(x.getResources(), metal(x, res, px(size), false)), new android.graphics.drawable.BitmapDrawable(x.getResources(), metal(x, res, px(size), true)), true);
    }

    /** Sign of an app in raised metal, like the launcher's own buttons: our sign if we have one for it, else the shape of its own picture. */
    static android.graphics.Bitmap metal(Context x, Apps.AppInfo a, int size, boolean day) {
        Apps.Style s = Apps.styleFor(a.name);
        return s != null ? metal(x, s.icon, null, size, day) : metal(x, 0, a, size, day);
    }

    static Drawable metal(Context x, Apps.AppInfo a, float size) {
        return new Duo(new android.graphics.drawable.BitmapDrawable(x.getResources(), metal(x, a, px(size), false)), new android.graphics.drawable.BitmapDrawable(x.getResources(), metal(x, a, px(size), true)), true);
    }

    /** The colours a sign brings itself, a little deeper by day. */
    static android.graphics.ColorFilter own(float day) {
        int v = Math.round(255 - 45 * day);
        return new android.graphics.LightingColorFilter(0xFF000000 | v << 16 | v << 8 | v, 0);
    }

    /** Two pictures of the same place, one for each mode. seeThrough: the day one is not opaque, so the night one has to leave. */
    static final class Duo extends Drawable {
        private final Drawable night, byDay;
        private final boolean seeThrough;
        Duo(Drawable night, Drawable byDay, boolean seeThrough) { this.night = night; this.byDay = byDay; this.seeThrough = seeThrough; DUOS.add(this); }
        @Override protected void onBoundsChange(android.graphics.Rect b) { night.setBounds(b); byDay.setBounds(b); }
        @Override public void draw(android.graphics.Canvas c) {
            if (light < 1) { night.setAlpha(seeThrough ? Math.round(255 * (1 - light)) : 255); night.draw(c); }
            if (light > 0) { byDay.setAlpha(Math.round(255 * light)); byDay.draw(c); }
        }
        @Override public void getOutline(android.graphics.Outline o) { night.getOutline(o); }
        @Override public int getIntrinsicWidth() { return night.getIntrinsicWidth(); }
        @Override public int getIntrinsicHeight() { return night.getIntrinsicHeight(); }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /**
     * Light of the bars, measured on photos of the original MIB screen: the colour is born on the edge towards the pages, brightest in the middle,
     * and dies before the other edge and before both ends.
     */
    static final class BarGlow extends Drawable {
        private static final float[] DOWN = {0, .15f, .3f, .5f, .7f, .85f}, DEEP = {1, .8f, .58f, .3f, .1f, 0};
        private static final float[] ACROSS = {0, .07f, .2f, .34f, .44f, .5f, .56f, .66f, .8f, .93f, 1}, WIDE = {0, 0, .36f, .6f, .84f, 1, .84f, .6f, .36f, 0, 0};
        private static android.graphics.Bitmap shape;   // drawn once, then only tinted: as shaders, the many pictures of the settings kept the graphics chip busy
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG | android.graphics.Paint.DITHER_FLAG);
        private final int alpha;
        private final boolean top;   // born at the top of the bar (bottom bar) or at its bottom (top bar)
        BarGlow(int colour, boolean top, float strength) {
            this.top = top;
            alpha = Math.round(255 * strength);
            p.setColor(alpha << 24 | colour & 0xFFFFFF);
        }

        private static android.graphics.Bitmap shape() {
            if (shape != null) return shape;
            int w = 640, h = 88;
            int[] v = new int[DEEP.length], a = new int[WIDE.length];
            for (int i = 0; i < v.length; i++) v[i] = Math.round(255 * DEEP[i]) << 24;
            for (int i = 0; i < a.length; i++) a[i] = Math.round(255 * WIDE[i]) << 24;
            android.graphics.Shader.TileMode clamp = android.graphics.Shader.TileMode.CLAMP;
            android.graphics.Paint q = new android.graphics.Paint();
            q.setShader(new android.graphics.ComposeShader(new android.graphics.LinearGradient(0, 0, 0, h, v, DOWN, clamp),
                    new android.graphics.LinearGradient(0, 0, w, 0, a, ACROSS, clamp), android.graphics.PorterDuff.Mode.DST_IN));
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ALPHA_8);
            new android.graphics.Canvas(b).drawRect(0, 0, w, h, q);
            return shape = b;
        }

        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            c.save();
            if (!top) c.scale(1, -1, 0, b.exactCenterY());
            c.drawBitmap(shape(), null, b, p);
            c.restore();
        }
        @Override public void setAlpha(int a) { p.setAlpha(alpha * a / 255); }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** A whole bar, black or pale, with its light. colour: already in the shade of the mode. */
    static Drawable bar(int colour, boolean top, boolean byDay) {
        return new android.graphics.drawable.LayerDrawable(new Drawable[]{byDay ? dayBar(colour) : new android.graphics.drawable.ColorDrawable(0xFF000000),
                new BarGlow(colour, top, byDay ? top ? .4f : .24f : top ? .56f : .3f)});
    }

    private static int darker(int c, float k) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[2] *= k;
        return Color.HSVToColor(hsv);
    }

    /** Day colour of a shortcut of the bars: they were chosen for a black bar. */
    static int onBar(int c) {
        switch (c) {
            case 0xFFFF7A1A: case 0xFFFF8A1E: return 0xFFFF6200;
            case 0xFFFF3048: return 0xFFFF1238;
            case 0xFF4CD964: case 0xFF3DDC84: return 0xFF00A63E;
            case 0xFFB8BBC0: case 0xFFE8E8EA: return 0xFF33444F;
            case 0xFFFFC23D: return 0xFFF09A00;
            case 0xFF4C8DF6: return 0xFF0A63FF;
            case 0xFFB07CFF: return 0xFF8A26FF;
            case 0xFF2ED0EE: case 0xFF5BC8E8: case 0xFF2BB5C9: return 0xFF0092C4;
            case 0xFF8C96FF: return 0xFF4B45F5;
            default: return darker(c, .62f);
        }
    }

    /** Pale bar of the day mode. */
    private static int[] tones(int accent, int... c) { for (int i = 0; i < c.length; i++) c[i] = tone(c[i], accent); return c; }

    static GradientDrawable dayBar(int accent) { return new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, tones(accent, 0xFFC0D3DF, 0xFFCCDBE4, 0xFFD9E3E9, 0xFFC8D7E0)); }

    /** Night background of the home screens: almost black, with the light of the colour chosen rising from the bottom bar and a little from the top one. w, h: the whole screen; y: top of the view on it. */
    static final class Ground extends Drawable {
        private static android.graphics.Bitmap shape;   // drawn once, then only tinted
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG | android.graphics.Paint.DITHER_FLAG);
        private final android.graphics.RectF all;
        private final int base;
        Ground(float w, float h, float y, int accent) {
            all = new android.graphics.RectF(0, -y, w, h - y);
            base = scale(accent, .045f);
            p.setColor(glow(accent, .3f));
        }

        private static android.graphics.Bitmap shape() {
            if (shape != null) return shape;
            int w = 320, h = 180;
            int[] a = new int[w * h];
            for (int i = 0; i < a.length; i++) {
                float x = (i % w + .5f) / w - .5f, y = ((i / w + .5f) / h - .122f) / .756f;   // 0 to 1 between the two bars
                double low = Math.exp(-x * x / .36) * Math.pow(Math.max(0, Math.min(1, (y - .12f) / .88f)), 2.2), high = .4 * Math.exp(-x * x / .2) * Math.pow(Math.max(0, 1 - Math.max(0, y) / .45), 2);
                a[i] = (int) Math.round(255 * Math.min(1, low + high)) << 24;
            }
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(a, w, h, android.graphics.Bitmap.Config.ARGB_8888);
            return shape = b.extractAlpha();
        }

        @Override public void draw(android.graphics.Canvas c) {
            c.save();
            c.clipRect(getBounds());
            c.drawColor(base);
            c.drawBitmap(shape(), null, all, p);
            c.restore();
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }

    /** From one opaque colour to another. */
    static int mix(int a, int b, float k) {
        int out = 0xFF;
        for (int s = 16; s >= 0; s -= 8) out = out << 8 | Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k);
        return out;
    }

    /** The colour as a light of that strength: the pale ones (white, yellow) would dazzle at night, they are held back. */
    static int glow(int accent, float strength) {
        float luma = .299f * (accent >> 16 & 255) + .587f * (accent >> 8 & 255) + .114f * (accent & 255);
        return Math.round(255 * strength * Math.max(.5f, Math.min(1, 125 / luma))) << 24 | accent & 0xFFFFFF;
    }

    /** Day background. It is laid out on the whole screen, so the car page, a window of its own, continues it without a seam. */
    static final class Sky extends Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint();
        private final float w, h, x, y;   // screen size, place of the view on it
        Sky(float w, float h, float y, int accent) {
            this.w = w; this.h = h; this.x = 0; this.y = y;
            p.setDither(true);
            p.setShader(new android.graphics.LinearGradient(-x, -y, w - x, h - y, tones(accent, 0xFFB3C8D6, 0xFFC6D6E0, 0xFFD0DCE3, 0xFFBCCDD8),
                    new float[]{0, .42f, .68f, 1}, android.graphics.Shader.TileMode.CLAMP));
        }
        @Override public void draw(android.graphics.Canvas c) { c.drawRect(getBounds(), p); }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static void init(Activity a) {
        android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
        int w = Math.max(m.widthPixels, m.heightPixels), h = Math.min(m.widthPixels, m.heightPixels);
        scale = Math.min(w / 1280f, h / 720f);
    }

    static int px(float design) { return Math.round(design * scale); }

    static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        ink(t, color);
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
        tint(v, color);
        v.setLayoutParams(new LinearLayout.LayoutParams(px(size), px(size)));
        return v;
    }

    static GradientDrawable box(int fill, float radius, int stroke, float strokeW) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(radius));
        Live paint = o -> {
            ((GradientDrawable) o).setColor(col(fill));
            if (strokeW > 0) ((GradientDrawable) o).setStroke(Math.max(1, px(strokeW)), col(stroke));
        };
        if (live(fill) || live(stroke)) live(g, paint); else paint.at(g);
        return g;
    }

    /** Plain shape with a colour for each mode. */
    static GradientDrawable box(int night, int byDay, float radius) {
        GradientDrawable g = box(0, radius, 0, 0);
        live(g, o -> ((GradientDrawable) o).setColor(blend(night, byDay)));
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
        v.setBackground(box(SEP, 0, 0, 0));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Math.max(1, px(2.5f)), px(26));
        p.setMargins(px(6), 0, px(6), 0);
        v.setLayoutParams(p);
        return v;
    }

    /** Looks of the tiles (preference tile_look). NEON is the usual one, chosen by the user; like RAISED, it also dresses the music and radio tile. */
    static final int LIKE_BAR = 0, TWO_LINES = 1, OUTLINE = 2, BEVEL = 3, RAISED = 4, NEON = 5;
    static int tileStyle;
    /** Pale buttons would be lost on the nearly white tile of NEON by day: grey ones. */
    static void look(int style) { tileStyle = style; DAY[ROUND] = style == NEON ? 0x1F0C1A23 : 0x8CFFFFFF; }

    static void tile(View v) { v.setBackground(new Duo(tileLook(tileStyle, false, NIGHT[ACCENT]), tileLook(tileStyle, true, DAY[ACCENT]), false)); }

    /** accent: already in the shade of the mode. */
    static Drawable tileLook(int style, boolean light, int accent) {   // but for NEON, always the blue of the first theme: weather and compass do not follow the colour chosen (the user's choice)
        return style == NEON ? new Neon(light, accent) : style == RAISED ? relief(light, 0xFF2ED0EE) : style == BEVEL ? new Bevel(light) : new Sheen(style, light, accent);
    }

    private static Drawable relief(boolean light, int accent) {
        return light ? new Raised(tone(0xFFE9F5FC, accent), tone(0xFFA9CFE6, accent), tone(0xFF6F9FBC, accent)) : new Raised(tone(0xFF17415C, accent), tone(0xFF0A2030, accent), tone(0xFF061722, accent));
    }

    /** The tile of the player in the colour chosen. accent: already in the shade of the mode. */
    static Drawable playerLook(int style, boolean light, int accent) { return style == RAISED ? relief(light, accent) : tileLook(style, light, accent); }

    /** Player in the colour chosen: tile of the home page, and card of the top bar. */
    static void matched(View v) { v.setBackground(new Duo(playerLook(tileStyle, false, NIGHT[ACCENT]), playerLook(tileStyle, true, DAY[ACCENT]), false)); }

    /** Same relief in the colour of the cover or of the station. Opaque by day too, or the thickness would show through. */
    static Drawable raised(int c, boolean light) {
        if (!light) return new Raised(scale(c, 1.08f), scale(c, .52f), scale(c, .25f));
        int a = over(c, .5f);
        return new Raised(a, over(c, .27f), scale(a, .66f));
    }

    static int scale(int c, float k) {
        int o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) o = o << 8 | Math.min(255, Math.round((c >> s & 255) * k));
        return o;
    }

    /** The colour laid over the pale background of the day. */
    private static int over(int c, float k) {
        int o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) o = o << 8 | Math.round((c >> s & 255) * k + (0xCAD8E1 >> s & 255) * (1 - k));
        return o;
    }

    /** Black of the NEON tiles: never flat, a barely visible run from a dark grey with a touch of the light of the edge down to black (nearly white by day). */
    static int neonFace(int line, boolean light, boolean low) {
        int base = light ? low ? 0xFFEDF2F6 : 0xFFFFFFFF : low ? 0xFF07090B : 0xFF15191E;
        float k = light ? .02f : low ? .02f : .06f;
        int o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) o = o << 8 | Math.round((base >> s & 255) * (1 - k) + (line >> s & 255) * k);
        return o;
    }

    /** A very soft light along an edge: a few wide, nearly transparent strokes over each other, then a thin line. No blur nor layer, for the small graphics chip of the unit. u: one pixel of the mockup. */
    static void glowing(android.graphics.Canvas c, android.graphics.Paint p, android.graphics.RectF r, float k, int colour, float alpha, float u) {
        p.setStyle(android.graphics.Paint.Style.STROKE);
        for (int i = 0; i < 5; i++) {
            p.setStrokeWidth((i == 4 ? 1.5f : 11 - 2.5f * i) * u);
            p.setColor(colour & 0xFFFFFF | Math.round((i == 4 ? 140 : 14) * alpha) << 24);
            c.drawRoundRect(r, k, k, p);
        }
        p.setStyle(android.graphics.Paint.Style.FILL);
    }

    /** Black tile (nearly white by day) with a very soft neon edge. */
    private static final class Neon extends Drawable {
        private final int from, to, line;
        private int alpha = 255;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF r = new android.graphics.RectF();

        Neon(boolean light, int line) { from = neonFace(line, light, false); to = neonFace(line, light, true); this.line = line; }

        @Override public void draw(android.graphics.Canvas c) {
            r.set(getBounds());
            r.inset(px(4), px(4));   // the light stays inside the view
            p.setColor(0xFF000000);
            p.setAlpha(alpha);
            p.setDither(true);
            p.setShader(new android.graphics.LinearGradient(r.left, r.top, r.left + r.width() * .25f, r.bottom, from, to, android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(r, px(14), px(14), p);
            p.setShader(null);
            glowing(c, p, r, px(14), line, alpha / 255f, px(1f));
        }

        @Override public void getOutline(android.graphics.Outline o) { o.setRoundRect(getBounds(), px(14)); }
        @Override public void setAlpha(int a) { alpha = a; }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** A big key lying on the screen: coloured face, light line at the top, thickness at the bottom. No blur, no glow, no outline. */
    private static final class Raised extends Drawable {
        private final int from, to, low;
        private int alpha = 255;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Raised(int from, int to, int low) { this.from = from; this.to = to; this.low = low; }

        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float l = b.left, t = b.top, r = b.right, d = b.bottom, k = px(14), face = d - px(8), w = px(3);
            p.setColor(low);
            p.setAlpha(alpha);
            c.drawRoundRect(l, t + px(4), r, d, k, k, p);
            p.setShader(new android.graphics.LinearGradient(l, t, r, face, from, to, android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(l, t, r, face, k, k, p);
            p.setShader(null);
            p.setColor(WHITE);
            p.setAlpha(alpha * 140 / 255);
            c.drawRoundRect(l + k, t, r - k, t + w, w / 2, w / 2, p);
        }

        @Override public void getOutline(android.graphics.Outline o) { o.setRoundRect(getBounds(), px(14)); }
        @Override public void setAlpha(int a) { alpha = a; }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Draws something of the home screen in the colours of a given mode, whatever the mode now. */
    static void inMode(boolean byDay, int accent, Runnable r) {
        float was = light;
        int n = NIGHT[ACCENT], d = DAY[ACCENT];
        light = byDay ? 1 : 0;
        palette(accent, accent);
        try { r.run(); } finally { light = was; palette(n, d); }
    }

    /** Tile in the look of the bars: dark blue going down to black, thin blue line brighter in the middle; pale blue by day. */
    private static final class Sheen extends Drawable {
        private final int style, accent;
        private final boolean light;
        private int alpha = 255;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Sheen(int style, boolean light, int accent) { this.style = style; this.light = light; this.accent = accent; }

        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float l = b.left, t = b.top, r = b.right, d = b.bottom, k = px(14), h = Math.max(1, px(2));
            android.graphics.Shader.TileMode clamp = android.graphics.Shader.TileMode.CLAMP;
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setAlpha(alpha);
            p.setShader(light ? new android.graphics.LinearGradient(l + b.width() * .27f, t, r - b.width() * .27f, d, new int[]{0xFFD6EAF6, 0xFFBDDBEC, 0xFFA6CCE2}, null, clamp)
                    : style == TWO_LINES ? new android.graphics.LinearGradient(0, t, 0, d, new int[]{0xFF071C24, 0xFF000000, 0xFF000000, 0xFF071C24}, new float[]{0, .38f, .62f, 1}, clamp)
                    : new android.graphics.LinearGradient(0, t, 0, d, new int[]{0xFF071C24, 0xFF000000, 0xFF000000}, null, clamp));
            c.drawRoundRect(l, t, r, d, k, k, p);
            p.setShader(null);
            int line = light ? 0xFF8FB4C6 : 0xFF0F3547;
            if (style == OUTLINE) {
                float w = Math.max(1, px(3) / 2f);
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeWidth(w);
                p.setColor(line);
                p.setAlpha(alpha);
                c.drawRoundRect(l + w / 2, t + w / 2, r - w / 2, d - w / 2, k - w / 2, k - w / 2, p);
                p.setStyle(android.graphics.Paint.Style.FILL);
            }
            for (int i = 0; i < (style == TWO_LINES ? 2 : 1); i++) {   // the tile itself, cut to the height of the line: it follows the rounded corners
                c.save();
                c.clipRect(l, i == 0 ? t : d - h, r, i == 0 ? t + h : d);
                p.setColor(line);
                p.setAlpha(alpha);
                c.drawRoundRect(l, t, r, d, k, k, p);
                p.setShader(new android.graphics.LinearGradient(l, 0, r, 0, new int[]{accent & 0xFFFFFF, accent & 0xFFFFFF | 0x8C000000, accent & 0xFFFFFF}, null, clamp));
                c.drawRoundRect(l, t, r, d, k, k, p);
                p.setShader(null);
                c.restore();
            }
        }

        @Override public void getOutline(android.graphics.Outline o) { o.setRoundRect(getBounds(), px(14)); }
        @Override public void setAlpha(int a) { alpha = a; }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Near-black with a very dark blue bevel, pale blue by day; lighter at the top and on the left; no blur around it. */

    private static final class Bevel extends android.graphics.drawable.Drawable {
        private final boolean light;
        private final int[] sides;
        private int alpha = 255;

        Bevel(boolean light) {
            this.light = light;
            sides = light ? new int[]{0xFFE8F2F8, 0xFF7FB0CB, 0xFF5A93B3, 0xFFC3E0EF}   // top, right, bottom, left
                    : new int[]{0xFF1F6F94, 0xFF0A3244, 0xFF06212E, 0xFF14546F};
        }
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float l = b.left, t = b.top, r = b.right, d = b.bottom, m = Math.min(b.width(), b.height()) / 2f, w = px(3), k = px(14);
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(TILE);
            p.setAlpha(alpha);
            if (light) p.setShader(new android.graphics.LinearGradient(l + b.width() * .27f, t, r - b.width() * .27f, d,
                    new int[]{0xFFD6EAF6, 0xFFBDDBEC, 0xFFA6CCE2}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(l + 1, t + 1, r - 1, d - 1, k, k, p);
            p.setShader(null);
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
                p.setColor(sides[i]);
                p.setAlpha(alpha);
                c.drawRoundRect(l + w / 2, t + w / 2, r - w / 2, d - w / 2, k - w / 2, k - w / 2, p);
                c.restore();
            }
        }

        @Override public void getOutline(android.graphics.Outline o) { o.setRoundRect(getBounds(), px(14)); }
        @Override public void setAlpha(int a) { alpha = a; }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /**
     * One centred line. Too long, it shrinks down to its smallest size; still too long, it waits, then rolls to the left with a second one behind it, for ever: never an empty line.
     * Follows the clock, so a new layout (the progress line, every second) cannot disturb it, unlike the scrolling of a TextView.
     */
    static final class Ticker extends View {
        private static final long WAIT = 2000;
        private static final int GAP = 70;   // between the end of the text and its beginning again
        private final android.text.TextPaint p = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private String s = "";
        private final float max, min;   // sizes of the text
        private final int high;
        private float wide, gone;   // width of the text, distance already travelled
        private long since;

        Ticker(Context c, float size, int color, android.graphics.Typeface face) { this(c, size, size, color, face); }

        Ticker(Context c, float size, float smallest, int color, android.graphics.Typeface face) {
            super(c);
            max = px(size);
            min = px(smallest);
            p.setTextSize(max);
            p.setTypeface(face);
            android.graphics.Paint.FontMetrics f = p.getFontMetrics();
            high = (int) Math.ceil(f.descent - f.ascent);   // the same at every size: nothing moves around it
            p.setColor(color);
            setHorizontalFadingEdgeEnabled(true);
            setFadingEdgeLength(px(22));
        }

        void setText(String text) {
            if (text.equals(s)) return;   // the same text again must not restart it
            s = text;
            size();
            since = android.os.SystemClock.uptimeMillis();
            setContentDescription(s);
            invalidate();
        }

        private void size() {
            p.setTextSize(max);
            wide = p.measureText(s);
            if (getWidth() == 0 || wide <= getWidth()) return;
            p.setTextSize(Math.max(min, max * getWidth() / wide * .99f));   // a hair less: rounding must not make it roll
            wide = p.measureText(s);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { size(); }

        void setColor(int color) { p.setColor(color); invalidate(); }

        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), high); }

        private boolean rolls() { return wide > getWidth(); }
        @Override protected float getLeftFadingEdgeStrength() { return rolls() && gone > 0 ? 1 : 0; }
        @Override protected float getRightFadingEdgeStrength() { return rolls() ? 1 : 0; }

        @Override public void draw(android.graphics.Canvas c) {
            gone = 0;
            if (rolls()) {
                float lap = wide + px(GAP), speed = px(80) / 1000f;
                long t = (android.os.SystemClock.uptimeMillis() - since) % (WAIT + (long) (lap / speed));
                if (t > WAIT) { gone = (t - WAIT) * speed; postInvalidateOnAnimation(); }
                else postInvalidateDelayed(WAIT - t + 1);
            }
            super.draw(c);
        }

        @Override protected void onDraw(android.graphics.Canvas c) {
            float y = (high - p.ascent() - p.descent()) / 2;
            if (!rolls()) { c.drawText(s, (getWidth() - wide) / 2, y, p); return; }
            c.drawText(s, -gone, y, p);
            if (gone > 0) c.drawText(s, wide + px(GAP) - gone, y, p);
        }
    }

    /** VW-style app icon: black rounded square with a coloured glyph, or the app's own icon inside it. */
    static FrameLayout appIcon(Context c, Apps.AppInfo a, float size) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(box(0xFF08090A, size * 0.11f, 0xFF1E2024, 1));
        live(f, o -> ((View) o).setElevation(px(4) * (1 - light)));   // on the pale menu a shadow is cut by the edge of its cell
        ImageView i = new ImageView(c);
        Apps.Style s = Apps.styleFor(a.name);
        float inner;
        if (s != null) {
            i.setImageResource(s.icon);
            if (s.color != 0) i.setColorFilter(s.color);
            inner = size * 0.52f;
        } else {
            i.setImageDrawable(a.fresh());
            inner = size * 0.72f;
        }
        f.addView(i, new FrameLayout.LayoutParams(px(inner), px(inner), Gravity.CENTER));
        return f;
    }

    /** Glyph for a bar slot: VW glyph if the app is known, otherwise its own icon. */
    static ImageView slotGlyph(Context c, Apps.AppInfo a, float size) {
        ImageView i = new ImageView(c);
        Apps.Style s = a != null ? Apps.styleFor(a.name) : null;
        if (a == null) {
            i.setImageResource(R.drawable.ms_add); // empty slot: "+" so it is not mistaken for the app menu
            tint(i, DIM);
        } else if (s != null) {
            i.setImageResource(s.icon);
            int night = s.color, byDay = onBar(night);
            if (night == 0) live(i, o -> ((ImageView) o).setColorFilter(own(light)));
            else live(i, o -> ((ImageView) o).setColorFilter(blend(night, byDay)));
        } else {
            i.setImageDrawable(a.fresh());
        }
        i.setLayoutParams(new LinearLayout.LayoutParams(px(size), px(size)));
        return i;
    }

    interface Picked { void on(Apps.AppInfo app); }

    /** App chooser used by every long press. "Aucune" clears the slot. */
    static void pickApp(Context c, String title, String place, Picked cb) {
        Dlg d = new Dlg(c, title);
        LinearLayout g = col(c), r = null;
        List<Apps.AppInfo> all = Apps.choices(c, place);
        for (int i = 0; i < (all.size() + 5) / 6 * 6; i++) {
            if (i % 6 == 0) { g.addView(r = row(c), lp(-1, 160)); r.setGravity(Gravity.TOP); }
            LinearLayout cell = col(c);
            cell.setGravity(Gravity.CENTER);
            r.addView(cell, new LinearLayout.LayoutParams(0, -1, 1));
            if (i >= all.size()) continue;
            Apps.AppInfo a = all.get(i);
            cell.addView(appIcon(c, a, 92), lp(92, 92));
            TextView t = d.say(a.label, 19, 700, d.ink);
            t.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tp = lp(-1, -2);
            tp.topMargin = px(10);
            cell.addView(t, tp);
            press(cell, 16);
            cell.setOnClickListener(v -> { if (d.leaving) return; d.quit(); cb.on(a); });
        }
        d.corner(R.drawable.ms_close, "Aucune", () -> cb.on(null)).corner(0, "Annuler", null).body(g, 1000).show();
    }

    /** Soft ripple drawn over the view, white on black and dark by day, so presses show without changing its look. */
    static void press(View v, float radius) {
        GradientDrawable mask = box(WHITE, radius, 0, 0);
        android.graphics.drawable.RippleDrawable r = new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, mask);
        live(r, o -> ((android.graphics.drawable.RippleDrawable) o).setColor(android.content.res.ColorStateList.valueOf(col(RIPPLE))));
        v.setForeground(r);
        v.setClickable(true);
        v.setFocusable(false);   // a finger only: a key of the wheel or a keyboard left the first button lit
    }

    static void pressRound(View v) {
        v.setFocusable(false);
        GradientDrawable mask = circle(WHITE, 0, 0);
        v.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, mask));
    }

    static void toast(Context c, String s) { android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show(); }

    static Drawable tinted(Context c, int res, int color) {
        Drawable d = c.getDrawable(res).mutate();
        d.setTint(color);
        return d;
    }

    private static final java.util.Set<Dlg> OPEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Height of the top bar when it lies above everything: tall dialogs stay below it. */
    static int dialogTop;

    static View dialogBar;   // that bar: darkened with the rest of the screen

    static boolean dialogOpen() { for (Dlg d : OPEN) if (d != null && d.isShowing()) return true; return false; }

    /** At once: another screen, or the camera, is coming. */
    static void closeDialogs() { for (Dlg d : new ArrayList<>(OPEN)) d.quit(); OPEN.clear(); }

    /** The driver closes them: they fade. */
    static void fadeDialogs() { for (Dlg d : new ArrayList<>(OPEN)) d.dismiss(); }

    private static android.animation.ValueAnimator shading;

    /** The top bar darkens and lights up together with the window. */
    private static void shade() {
        View bar = dialogBar;
        if (shading != null) shading.cancel();
        if (bar == null) return;
        boolean on = dialogOpen();
        Drawable f = bar.getForeground();
        if (f == null) { if (!on) return; f = new android.graphics.drawable.ColorDrawable(Dlg.SHADE); f.setAlpha(0); bar.setForeground(f); }
        Drawable d = f;
        shading = android.animation.ValueAnimator.ofInt(d.getAlpha(), on ? Dlg.SHADE >>> 24 : 0).setDuration(on ? 150 : 120);
        shading.addUpdateListener(a -> { d.setAlpha((int) a.getAnimatedValue() * 255 / (Dlg.SHADE >>> 24)); if (!on && (int) a.getAnimatedValue() == 0 && bar.getForeground() == d) bar.setForeground(null); });
        shading.start();
    }

    /** The home screen was built again: its new pages lie above a window still open, whose shade alone would show on the bars. In front again. */
    static void raiseDialogs() {
        for (Dlg d : new ArrayList<>(OPEN)) {
            if (!d.isShowing() || d.getWindow() == null) continue;
            View v = d.getWindow().getDecorView();
            android.view.WindowManager wm = d.getWindow().getWindowManager();
            try { wm.removeViewImmediate(v); wm.addView(v, d.getWindow().getAttributes()); } catch (Exception e) { d.dismiss(); continue; }
            if (dialogBar != null) dialogBar.setForeground(new android.graphics.drawable.ColorDrawable(Dlg.SHADE));
        }
    }

    /**
     * Every window of the launcher, in the look of the settings and in the mode chosen: title, content, then large buttons.
     * From the home screen it is drawn above the nav window when Android allows it ("over other apps").
     */
    static class Dlg extends android.app.Dialog {
        private final Context c;
        private final boolean home, light;
        final int ink;
        private final int bg, card, edge, soft, acc, onAcc;
        private final LinearLayout box, head, keys;
        private final List<View> cards = new ArrayList<>();
        private android.widget.EditText field;
        private float wide = 760;

        Dlg(Context c, String title) {
            super(c, android.R.style.Theme_Translucent_NoTitleBar);
            this.c = c;
            home = c instanceof MainActivity;
            light = Apps.prefs(c).getBoolean("day", false);
            int a = Apps.prefs(c).getInt("accent", 0xFF2ED0EE);
            bg = tone(light ? 0xFFD9E4EB : 0xFF060D12, light ? deep(a) : a);
            ink = light ? DARK : WHITE;
            card = tone(light ? 0xFFEEF5F9 : 0xFF0B151C, light ? deep(a) : a);
            edge = tone(light ? 0xFF9DBCCD : 0xFF1C3A4A, light ? deep(a) : a);
            soft = light ? 0xFF2C4350 : 0xFFC9D6DC;
            acc = light ? deep(a) : a;
            onAcc = light ? WHITE : 0xFF04222B;
            box = col(c);
            box.setBackground(box(bg, 24, edge, 2));
            box.setPadding(px(28), px(18), px(28), px(26));
            box.setClickable(true);
            head = row(c);
            TextView t = say(title, 30, 800, ink);
            t.setAutoSizeTextTypeUniformWithConfiguration(px(20), px(30), 1, TypedValue.COMPLEX_UNIT_PX);
            t.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(t, new LinearLayout.LayoutParams(0, px(44), 1));
            box.addView(head, lp(-1, 72));
            keys = row(c);
        }

        TextView say(String s, float size, int weight, int colour) {
            TextView t = text(c, s, size, colour, false);
            t.setTypeface(montserrat(c, weight));
            return t;
        }

        Dlg body(View v, float width) {
            wide = width;
            android.widget.ScrollView sv = new android.widget.ScrollView(c);
            sv.addView(v);
            box.addView(sv, new LinearLayout.LayoutParams(-1, -2, 1));   // weight: it gives up height, and scrolls, when the screen is too low
            return this;
        }

        Dlg message(String s) {
            TextView t = say(s, 22, 600, ink);
            t.setSingleLine(false);
            t.setLineSpacing(px(5), 1);
            return body(t, 800);
        }

        Dlg field(String s, String hint, int type) {
            android.widget.EditText e = field = new android.widget.EditText(c);
            e.setInputType(type);
            e.setSingleLine(true);
            e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            e.setText(s);
            e.setSelection(e.length());
            if (type == android.text.InputType.TYPE_CLASS_NUMBER) e.setSelectAllOnFocus(true);   // typing replaces the figure
            e.setHint(hint);
            e.setTypeface(montserrat(c, 600));
            e.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(26));
            e.setTextColor(ink);
            e.setHintTextColor(soft);
            e.setBackground(box(card, 16, acc, 2));
            e.setPadding(px(20), 0, px(20), 0);
            box.addView(e, lp(-1, 76));
            return this;
        }

        String typed() { return field.getText().toString().trim(); }

        /** A choice with its icon; two on each line. */
        Dlg card(int icon, String name, String detail, Runnable r) {
            ImageView i = new ImageView(c);
            i.setImageResource(icon);
            i.setColorFilter(acc);
            return card(i, name, detail, r);
        }

        Dlg card(ImageView icon, String name, String detail, Runnable r) {
            LinearLayout k = row(c);
            k.setBackground(box(card, 18, edge, 2));
            k.setPadding(px(22), 0, px(14), 0);
            k.addView(icon, lp(44, 44));
            LinearLayout tx = col(c);
            tx.setPadding(px(18), 0, 0, 0);
            tx.addView(say(name, 23, 700, ink));
            if (detail != null) {
                TextView t = say(detail, 19, 600, soft);
                t.setPadding(0, px(5), 0, 0);
                tx.addView(t);
            }
            k.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            press(k, 18);
            k.setOnClickListener(v -> { if (leaving) return; quit(); r.run(); });
            cards.add(k);
            return this;
        }

        /** Small button beside the title. */
        Dlg corner(int icon, String name, Runnable r) {
            LinearLayout.LayoutParams p = lp(-2, 58);
            p.leftMargin = px(14);
            head.addView(button(icon, name, card, ink, r), p);
            return this;
        }

        Dlg key(String name, Runnable r) { return key(name, card, ink, r); }
        Dlg mainKey(String name, Runnable r) { return key(name, acc, onAcc, r); }
        /** For what cannot be undone. */
        Dlg redKey(String name, Runnable r) { return key(name, light ? 0xFFC80F28 : 0xFFD8203A, WHITE, r); }

        private Dlg key(String name, int fill, int colour, Runnable r) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, px(74), 1);
            p.leftMargin = px(keys.getChildCount() == 0 ? 0 : 16);
            keys.addView(button(0, name, fill, colour, r), p);
            return this;
        }

        private View button(int icon, String name, int fill, int colour, Runnable r) {
            LinearLayout b = row(c);
            b.setGravity(Gravity.CENTER);
            b.setPadding(px(20), 0, px(20), 0);
            b.setBackground(box(fill, 16, fill == card ? edge : 0, fill == card ? 2 : 0));
            if (icon != 0) { b.addView(icon(c, icon, colour, 26)); b.addView(gap(c, 10)); }
            b.addView(say(name, 21, 700, colour));
            press(b, 16);
            b.setOnClickListener(v -> { if (leaving) return; if (r == null) dismiss(); else { quit(); r.run(); } });
            return b;
        }

        private View all;          // the whole window
        private boolean leaving;

        /** Closed by the driver, without any choice: it fades as it came. */
        @Override public void dismiss() {
            if (leaving) return;
            if (all == null || !isShowing()) { quit(); return; }
            leaving = true;
            OPEN.remove(this);
            if (home) shade();
            all.animate().alpha(0).setDuration(120);
            UI.postDelayed(this::quit, 130);
        }

        /** At once: what was chosen appears in its place. */
        void quit() {
            leaving = true;
            boolean open = OPEN.remove(this);
            try { super.dismiss(); } catch (Exception ignored) { }   // its screen left meanwhile
            if (open) shade();
        }

        @Override public void show() {
            if (!cards.isEmpty()) {
                LinearLayout l = col(c), r = null;
                for (int i = 0; i < (cards.size() + 1) / 2 * 2; i++) {
                    if (i % 2 == 0) {
                        LinearLayout.LayoutParams p = lp(-1, cards.size() > 4 ? 100 : 128);
                        p.topMargin = px(i == 0 ? 0 : 14);
                        l.addView(r = row(c), p);
                    }
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
                    p.leftMargin = px(i % 2 * 14);
                    r.addView(i < cards.size() ? cards.get(i) : new View(c), p);
                }
                corner(0, "Fermer", null).body(l, 880);
            }
            if (keys.getChildCount() > 0) {
                LinearLayout.LayoutParams p = lp(-1, -2);
                p.topMargin = px(24);
                box.addView(keys, p);
            }
            FrameLayout all = new FrameLayout(c);
            this.all = all;
            all.setBackgroundColor(SHADE);
            all.setOnClickListener(v -> cancel());
            all.setFocusable(false);   // fingers only, but for a text to type
            box.setFocusable(false);
            if (field == null) all.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(wide), -2, field == null ? Gravity.CENTER : Gravity.TOP | Gravity.CENTER_HORIZONTAL);   // text: above the keyboard
            all.setPadding(0, (home ? dialogTop : 0) + px(12), 0, px(12));
            all.addView(box, p);
            setContentView(all);
            android.view.Window w = getWindow();
            android.view.WindowManager.LayoutParams a = w.getAttributes();
            a.width = a.height = -1;
            a.windowAnimations = 0;
            a.softInputMode = android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                    | (field == null ? 0 : android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            a.flags |= android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS;   // else Android paints its bottom bar black
            if (android.os.Build.VERSION.SDK_INT >= 30) a.setFitInsetsTypes(0);   // the whole screen, bar or no bar
            if (home && android.provider.Settings.canDrawOverlays(c)) a.type = android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            w.setAttributes(a);
            w.setStatusBarColor(0);
            w.setNavigationBarColor(0);
            if (android.os.Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
            // after the line above, which writes these flags too
            w.getDecorView().setSystemUiVisibility(((Activity) c).getWindow().getDecorView().getSystemUiVisibility()
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            if (home) {
                MainActivity.freeStill();
                OPEN.add(this);   // the others leave with their screen
                if (!android.provider.Settings.canDrawOverlays(c)) ((MainActivity) c).hideNav();   // else it opens under the map
            }
            super.show();
            if (home) shade();
            if (field != null) field.requestFocus();
            all.setAlpha(0);
            all.animate().alpha(1).setDuration(150);
        }

        private static final int SHADE = 0x99000000;
    }
}
