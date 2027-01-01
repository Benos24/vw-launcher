package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * What the monitor and the performance page share: a page of 1280x720 drawn in one go at the positions of the mockups, its tiles, its figures and its icons.
 * Without a Drive: made-up figures, for the settings.
 */
abstract class Board extends View {
    static final int PLAIN = 0, COLOURS = 1;                 // preference mon_style
    static final int GLASS = 0, RELIEF = 1, BEVEL = 2, NEON = 3;       // preference mon_tile
    static final int[] FLOORS = {R.drawable.mo_floor_d, R.drawable.mo_floor_e, R.drawable.mo_floor_p};

    final Drive drive;
    boolean sample;                                          // in the settings, with a car that is not there
    int style, tile;
    boolean byDay;                                           // settings: their own mode and accent
    int accent;
    boolean near;                                            // settings: only two tiles and the front of the car, large enough to compare
    Canvas c;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    final RectF r = new RectF();
    final Path path = new Path();

    // night, day
    static final int[] BLUE = {0xFF1583C7, 0xFF0074B8}, INK = {Ui.WHITE, Ui.DARK}, TRACK = {0x26FFFFFF, 0x240C1A23}, DISC = {0xF207131B, 0xFFF6FAFC},
            YELLOW = {0xFFFFC233, 0xFF7A3300}, EDGE = {0xFFFFC233, 0xFFE08A00}, YELLOW_DISC = {0xF207131B, 0xFFFFD766}, PIP = {Ui.WHITE, 0xFF0074B8};
    static final int[] CYAN = {0xFF30D0EE, 0xFF0092C4}, ORANGE = {0xFFFF9B3D, 0xFFE05A00}, GREEN = {0xFF4CD964, 0xFF00963A}, VIOLET = {0xFFB08CFF, 0xFF7A3FE0}, SKY = {0xFF5FB8FF, 0xFF0A63E0}, RED = {0xFFFF4B4B, 0xFFD3202A}, ALARM = {0xFFFF8780, 0xFF8E0D16};

    Board(Context x, Drive drive) {
        super(x);
        this.drive = drive;
        Ui.live(this, o -> ((View) o).invalidate());
    }

    // The mockup has its pages from 85 to 636. This one fills its own place: the unit keeps a strip for its bar, and Ui.scale shrinks with it.
    float scale() { return near ? getWidth() / 480f : Math.min(getWidth() / 1280f, getHeight() / 551f); }
    /** Of the pictures kept: finer than the page when they are shown enlarged. */
    float crisp() { return scale(); }
    float x(MotionEvent e) { return e.getX() / scale() - left(); }
    float y(MotionEvent e) { return e.getY() / scale() - top(); }
    float left() { return near ? -800 : (getWidth() / scale() - 1280) / 2; }
    float top() { return near ? -157 : (getHeight() / scale() - 551) / 2 - 85; }

    static float or0(float v) { return Float.isNaN(v) ? 0 : v; }
    static String n(float v, int decimals) { return Float.isNaN(v) ? "--" : String.format(Locale.FRANCE, "%." + decimals + "f", v).replace("-", "\u2212"); }
    static String thousands(int v) { return v < 1000 ? "" + v : v / 1000 + " " + String.format(Locale.ROOT, "%03d", v % 1000); }

    static float ease(float t) { t = 1 - Math.max(0, Math.min(1, t)); return 1 - t * t * t; }
    /** 0 to 1 while t goes from a to b, slowly at both ends. */
    static float soft(float t, float a, float b) { t = Math.max(0, Math.min(1, (t - a) / (b - a))); return t * t * (3 - 2 * t); }

    float veil = 1;                                  // fades what is drawn, stroke by stroke: no layer (saveLayer), for the small graphics chip of the unit

    void dye(int col) { p.setColor(veil >= 1 ? col : col & 0xFFFFFF | Math.round((col >>> 24) * veil) << 24); }

    static int mix(int[] c) { return Ui.blend(c[0], c[1]); }
    int[] colour(int[] own) { return style == COLOURS ? own : blue; }

    // the blues above in the colour chosen, worked out again when it changes
    private static int tonedFor;
    static int[] blue = BLUE, pip = PIP, calm = BLUE;
    boolean quiet;                                           // what is being drawn says good or bad: its frames must not look like an alert (Ui.calm)
    private static boolean alarming;
    private static int[][] tinted;
    private static final int[][][] FACES = new int[3][][], QUIET = new int[3][][];
    private static android.graphics.ColorFilter floorTint;

    private static void tones() {
        int a = Ui.chosen();
        if (a == tonedFor) return;
        tonedFor = a;
        blue = toned(BLUE, a);
        pip = toned(PIP, a);
        alarming = Ui.alarming(a);
        calm = alarming ? Ui.calm(a) : blue;
        tinted = new int[TINTED.length][];
        for (int i = 0; i < tinted.length; i++) tinted[i] = toned(TINTED[i], a);
        for (int t = 0; t < 3; t++) {
            FACES[t] = new int[TILES[t][0].length][];
            QUIET[t] = new int[FACES[t].length][];
            for (int i = 0; i < FACES[t].length; i++) { FACES[t][i] = toned(TILES[t][0][i], a); QUIET[t][i] = alarming ? toned(TILES[t][0][i], 0xFFE8E8EA) : FACES[t][i]; }
        }
        floorTint = new android.graphics.PorterDuffColorFilter(Ui.tone(0xFF103548, a), android.graphics.PorterDuff.Mode.SRC_IN);
    }

    private static int[] toned(int[] c, int a) { return new int[]{Ui.tone(c[0], a), Ui.tone(c[1], a)}; }

    @Override protected void onDraw(Canvas canvas) {
        if (drive == null || sample) Ui.inMode(byDay, accent, () -> begin(canvas)); else begin(canvas);   // the settings may have changed the mode, not yet the home screen
    }

    private void begin(Canvas canvas) {
        c = canvas;
        float k = scale();
        if (k <= 0) return;
        tones();
        c.save();
        c.scale(k, k);
        c.translate(left(), top());
        paint(k);
        c.restore();
    }

    abstract void paint(float k);

    void floor(int i, float k, float alpha) {
        if (Ui.light >= 1 || alpha <= 0) return;
        tones();
        p.setColorFilter(floorTint);
        picture(FLOORS[i], near ? 0 : -left(), near ? 85 : -top(), near ? 1280 : getWidth() / k, near ? 551 : getHeight() / k, (1 - Ui.light) * alpha);
        p.setColorFilter(null);
    }

    void floor(int i, float x, float y, float w, float h) {
        if (Ui.light >= 1) return;
        tones();
        p.setColorFilter(floorTint);
        picture(FLOORS[i], x, y, w, h, 1 - Ui.light);
        p.setColorFilter(null);
    }

    static int mixed(int a, int b, float q) {
        int o = 0;
        for (int i = 0; i < 32; i += 8) o |= Math.round((a >>> i & 255) + ((b >>> i & 255) - (a >>> i & 255)) * q) << i;
        return o;
    }

    /** Two titles and the line under them. at: 0 = the first one, 1 = the second, in between while the pages move. */
    void tabs(String[] names, int[] icons, float[] sizes, float at) {
        int still = Ui.blend(0xFFDCEBF5, Ui.DARK), lit = Ui.col(Ui.ACCENT);
        at = Math.max(0, Math.min(1, at));
        c.save();
        c.scale(.88f, .88f, 640, 46);   // half way between the top bar and the gauge in the middle
        box(394, 145.5f, 492, 4, 0, Ui.blend(0xFF3A4A55, 0xFF8FA9B8));
        box(394 + 246 * at, 145.5f, 246, 4, 0, lit);
        for (int i = 0; i < 2; i++) {
            float on = i == 0 ? 1 - at : at;
            pen(23, 700);
            float[] in = ink(icons[i]);
            float w = p.measureText(names[i]), g = (in[1] - in[0]) * sizes[i], x = 394 + i * 246 + (246 - g - 13 - w) / 2;
            icon(icons[i], x, 121, sizes[i], on <= 0 ? still : on >= 1 ? lit : mixed(still, lit, on));
            pen(23, on > .5f ? 700 : 600);
            write(names[i], x + g + 13, 129, mix(INK));
        }
        c.restore();
    }

    /** Which title is under the finger, -1 = none. */
    static int tabAt(float x, float y) { return y > 160 || x < 394 || x > 886 ? -1 : x < 640 ? 0 : 1; }

    /** A drawing made once and shown again at another place or half faded, without its strokes being worked out each time. */
    final class Kept {
        private Object node;
        private long key = -1;

        /** key: everything the drawing depends on, besides the colours of the mode. */
        void draw(long key, float dx, float alpha, Runnable paint) {
            if (alpha <= .004f) return;
            if (android.os.Build.VERSION.SDK_INT < 29 || !c.isHardwareAccelerated()) {
                int s = c.save();
                float v = veil;
                c.translate(dx, 0);
                veil = alpha;
                paint.run();
                veil = v;
                c.restoreToCount(s);
                return;
            }
            key = key * 1009 + Math.round(Ui.light * 1000);
            key = key * 31 + Ui.col(Ui.ACCENT);
            RenderNode n = (RenderNode) node;
            if (n == null) {
                node = n = new RenderNode("board");
                n.setPosition(0, 0, 1280, 720);
                n.setClipToBounds(false);
                n.setHasOverlappingRendering(false);   // fades stroke by stroke: no layer, for the small graphics chip of the unit
            }
            if (this.key != key || !n.hasDisplayList()) {
                this.key = key;
                Canvas was = c;
                float v = veil;
                veil = 1;
                c = n.beginRecording();
                try { paint.run(); } finally { n.endRecording(); c = was; veil = v; }
            }
            n.setAlpha(alpha);
            n.setTranslationX(dx);
            c.drawRenderNode(n);
        }

        /** To be drawn anew. */
        void old() { key = -1; }
    }

    // ---------------------------------------------------------------- tiles

    // Face from, face to, then thickness and pale line (glass, relief) or top, right, bottom, left edges (bevel); each night, day. Second row: something to see to; third: it cannot wait (red).
    static final int[][][][] TILES = {
            {{{0xFF22303A, 0xFFFFFFFF}, {0xFF0C151B, 0xFFDFE9F0}, {0xFF03080B, 0xFF9FB6C4}, {0x80FFFFFF, 0xFFFFFFFF}},
             {{0xFF5A4205, 0xFFFFF0BF}, {0xFF241900, 0xFFFFCB4D}, {0xFF120C00, 0xFFC98A00}, {0x8CFFE7A6, 0xFFFFFFFF}},
             {{0xFF5E1212, 0xFFFFE6E3}, {0xFF260505, 0xFFFFA39B}, {0xFF130202, 0xFFC23A34}, {0x8CFFB9B3, 0xFFFFFFFF}}},
            {{{0xFF17415C, 0xFFE9F5FC}, {0xFF0A2030, 0xFFA9CFE6}, {0xFF061722, 0xFF6F9FBC}, {0x8CFFFFFF, 0xD9FFFFFF}},
             {{0xFF8A6100, 0xFFFFE9A6}, {0xFF3A2700, 0xFFFFC23A}, {0xFF241800, 0xFFC98A00}, {0x8CFFE7A6, 0xD9FFFFFF}},
             {{0xFF6A1212, 0xFFFFDCD8}, {0xFF3C0909, 0xFFFF948B}, {0xFF250505, 0xFFC23A34}, {0x8CFFB9B3, 0xD9FFFFFF}}},
            {{{0xFF0B1319, 0xFFD6EAF6}, {0xFF0B1319, 0xFFA6CCE2}, {0xFF1F6F94, 0xFFE8F2F8}, {0xFF0A3244, 0xFF7FB0CB}, {0xFF06212E, 0xFF5A93B3}, {0xFF14546F, 0xFFC3E0EF}},
             {{0xFF231900, 0xFFFFEBAE}, {0xFF231900, 0xFFFFC94E}, {0xFFD9A322, 0xFFFFF6DA}, {0xFF8A6100, 0xFFD79A17}, {0xFF4A3400, 0xFFB87B00}, {0xFFB98718, 0xFFFFE39A}},
             {{0xFF260707, 0xFFFFDEDA}, {0xFF260707, 0xFFFF9D95}, {0xFFE0453F, 0xFFFFEFED}, {0xFF8F1B1B, 0xFFD94C44}, {0xFF4C0D0D, 0xFFB92F29}, {0xFFBE342F, 0xFFFFC2BC}}}};
    static final int[][] TINTED = {{0xFF16364A, 0xFFFFFFFF}, {0xFF0A1722, 0xFFDFE9F0}, {0xFF050C12, 0xFF9FB6C4}};   // glass, with the colours

    boolean red;                                             // what is to be seen to cannot wait: red instead of yellow
    int[] alert() { return red ? ALARM : YELLOW; }

    /** A tile (or a dial, when round) in the chosen look. Yellow, or red, when there is something to see to. */
    void raised(float x, float y, float w, float h, float radius, float deep, boolean bad, int[] own) {
        boolean col = style == COLOURS && !bad, round = radius > 20;
        if (tile == NEON) {
            int line = bad ? mix(red ? RED : YELLOW) : col && own != null ? mix(own) : quiet && alarming ? mix(calm) : Ui.col(Ui.ACCENT);
            r.set(x, y, x + w, y + h);
            dye(Ui.WHITE);
            p.setShader(new LinearGradient(x, y, x + w * .25f, y + h, Ui.blend(Ui.neonFace(line, false, false), Ui.neonFace(line, true, false)),
                    Ui.blend(Ui.neonFace(line, false, true), Ui.neonFace(line, true, true)), Shader.TileMode.CLAMP));
            c.drawRoundRect(r, radius, radius, p);
            p.setShader(null);
            Ui.glowing(c, p, r, radius, line, veil, 1);
            return;
        }
        int[][] t = bad ? TILES[tile][red ? 2 : 1] : quiet ? QUIET[tile] : FACES[tile], face = col && tile == GLASS ? tinted : t;
        if (tile != BEVEL) box(x, y + deep, w, h, radius, mix(face[2]));
        double a = Math.toRadians(tile == GLASS ? 180 : tile == RELIEF ? 150 : 165);   // the way the light falls, as in the mockups
        float sin = (float) Math.sin(a), cos = (float) Math.cos(a), half = (Math.abs(w * sin) + Math.abs(h * cos)) / 2, cx = x + w / 2, cy = y + h / 2;
        dye(Ui.WHITE);
        p.setShader(new LinearGradient(cx - sin * half, cy + cos * half, cx + sin * half, cy - cos * half, mix(face[0]), mix(face[1]), Shader.TileMode.CLAMP));
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, radius, radius, p);
        p.setShader(null);
        if (tile == BEVEL) bevel(x, y, w, h, radius, t, round);
        if (round) return;
        if (col && own != null) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            dye(mix(own) & 0xFFFFFF | 0x80000000);
            r.set(x + .75f, y + .75f, x + w - .75f, y + h - .75f);
            c.drawRoundRect(r, radius, radius, p);
            p.setStyle(Paint.Style.FILL);
        } else if (tile != BEVEL) box(x + 14, y, w - 28, 3, 1.5f, mix(t[3]));
    }

    /** Four cut edges, each in its colour, met on the diagonal of the corners; a dial goes from the pale one to the dark one. */
    void bevel(float x, float y, float w, float h, float radius, int[][] t, boolean round) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        r.set(x + 1.5f, y + 1.5f, x + w - 1.5f, y + h - 1.5f);
        if (round) {
            dye(Ui.WHITE);
            p.setShader(new LinearGradient(x + w * .15f, y, x + w * .85f, y + h, mix(t[2]), mix(t[4]), Shader.TileMode.CLAMP));
            c.drawRoundRect(r, radius - 1.5f, radius - 1.5f, p);
            p.setShader(null);
        } else {
            float m = Math.min(w, h) / 2, e = x + w, b = y + h;
            float[][] sides = {{x, y, e, y, e - m, y + m, x + m, y + m}, {e, y, e, b, e - m, b - m, e - m, y + m}, {e, b, x, b, x + m, b - m, e - m, b - m}, {x, b, x, y, x + m, y + m, x + m, b - m}};
            for (int i = 0; i < 4; i++) {
                float[] q = sides[i];
                path.rewind();
                path.moveTo(q[0], q[1]);
                for (int j = 2; j < 8; j += 2) path.lineTo(q[j], q[j + 1]);
                path.close();
                c.save();
                c.clipPath(path);
                dye(mix(t[2 + i]));
                c.drawRoundRect(r, radius - 1.5f, radius - 1.5f, p);
                c.restore();
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    void box(float x, float y, float w, float h, float radius, int col) { dye(col); c.drawRoundRect(x, y, x + w, y + h, radius, radius, p); }

    void ring(float cx, float cy, float radius, float w, float q, int[] col) {
        arc(cx, cy, radius, w, 0, 1, mix(TRACK));
        if (q > .004f) arc(cx, cy, radius, w, 0, q, mix(col));
    }

    /** Part of a ring, 0 to 1 over its 270 degrees. */
    void arc(float cx, float cy, float radius, float w, float from, float to, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w);
        dye(col);
        r.set(cx - radius, cy - radius, cx + radius, cy + radius);
        c.drawArc(r, 135 + 270 * from, 270 * (to - from), false, p);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
    }

    void pen(float size, int weight) {
        p.setTextSize(size);
        p.setTypeface(Ui.montserrat(getContext(), weight));
        p.setLetterSpacing(size > 24 ? size > 50 ? -.035f : -.03f : 0);
        p.setTextAlign(Paint.Align.LEFT);
    }

    void write(String s, float x, float y, int col) { dye(col); c.drawText(s, x, y, p); }
    void centred(String s, float x, float y, int col) { p.setTextAlign(Paint.Align.CENTER); write(s, x, y, col); }

    /** A figure and its unit, together in the middle. */
    void figure(String s, String unit, float size, float small, float mid, float y, int col) {
        float all = wide(s, unit, size, small);
        pen(size, 700);
        even(true);
        float w = p.measureText(s);
        write(s, mid - all / 2, y, col);
        even(false);
        if (s.equals("--")) return;
        pen(small, 700);
        write(unit, mid - all / 2 + w + 5, y, mix(INK));
    }

    float wide(String s, String unit, float size, float small) {
        pen(size, 700);
        even(true);
        float w = p.measureText(s);
        even(false);
        if (s.equals("--")) return w;
        pen(small, 700);
        return w + 5 + p.measureText(unit);
    }

    /** Digits all as wide: a figure that runs must not shake. */
    void even(boolean on) { p.setFontFeatureSettings(on ? "tnum" : null); }

    // ---------------------------------------------------------------- pictures

    static final Map<Integer, Bitmap> PICTURES = new HashMap<>(), GLYPHS = new HashMap<>();
    static final java.util.Set<Integer> ASKED = new java.util.HashSet<>();
    static final java.util.concurrent.ExecutorService READER = java.util.concurrent.Executors.newSingleThreadExecutor();

    /** Read ahead and away from the screen: the first swipe must not wait for them. */
    void prepare() {
        for (int i : new int[]{R.drawable.mo_face, R.drawable.mo_top, FLOORS[0], FLOORS[1], FLOORS[2]}) load(i);
    }

    void load(int res) {
        if (!ASKED.add(res)) return;
        android.content.res.Resources rs = getContext().getApplicationContext().getResources();
        READER.execute(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap b = BitmapFactory.decodeResource(rs, res, o);
            if (b != null) b.setHasMipMap(true);
            Ui.UI.post(() -> { if (b == null) ASKED.remove(res); else { PICTURES.put(res, b); for (Board m : WAITING.toArray(new Board[0])) if (m != null) m.invalidate(); WAITING.clear(); } });
        });
    }

    static final java.util.Set<Board> WAITING = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    void picture(int res, float x, float y, float w, float h, float alpha) {
        Bitmap b = PICTURES.get(res);
        if (b == null) { WAITING.add(this); load(res); return; }
        dye(Ui.WHITE);
        p.setAlpha(Math.round(255 * alpha * veil));
        r.set(x, y, x + w, y + h);
        c.drawBitmap(b, null, r, p);
        p.setAlpha(255);
    }

    /** Icon as a stencil, drawn once at its size on the screen and coloured by the pen. */
    void glyph(int res, float cx, float cy, float size, int col) {
        float k = crisp();
        int side = Math.max(1, Math.round(size * k)), key = (res & 0xFFFF) << 12 | side;   // never the same for two icons, whatever their sizes
        Bitmap b = GLYPHS.get(key);
        if (b == null) {
            Bitmap full = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
            Drawable d = getContext().getDrawable(res);
            d.setBounds(0, 0, side, side);
            d.draw(new Canvas(full));
            b = full.extractAlpha();
            GLYPHS.put(key, b);
        }
        dye(col);
        r.set(cx - side / k / 2, cy - side / k / 2, cx + side / k / 2, cy + side / k / 2);
        c.drawBitmap(b, null, r, p);
    }

    static final Map<Integer, float[]> INKS = new HashMap<>();

    /** Where an icon really starts and stops in its square, 0 to 1: the space before the text is then the same for all. */
    float[] ink(int res) {
        float[] f = INKS.get(res);
        if (f != null) return f;
        int n = 72, first = n, last = 0;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Drawable d = getContext().getDrawable(res);
        d.setBounds(0, 0, n, n);
        d.draw(new Canvas(b));
        for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) if (b.getPixel(x, y) >>> 24 > 100) { first = Math.min(first, x); last = Math.max(last, x + 1); }
        b.recycle();
        INKS.put(res, f = new float[]{(float) first / n, (float) last / n});
        return f;
    }

    /** Icon whose drawing itself starts at x. */
    void icon(int res, float x, float cy, float size, int col) { glyph(res, x + size * (.5f - ink(res)[0]), cy, size, col); }

    /** In the settings: the shape of the page. */
    @Override protected void onMeasure(int w, int h) {
        if (drive != null && !sample) { super.onMeasure(w, h); return; }
        int wide = MeasureSpec.getSize(w);
        setMeasuredDimension(wide, Math.round(near ? wide * 304f / 480 : wide * 551f / 1280));
    }
}
