package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * « Conduite », « État » and « Info » around the car in three dimensions (mockup _maquette/conduite/v43_VALIDEE, positions and timings taken as they are). The car is a film (Film, Tour);
 * the road, the lights, the figures and the texts are drawn, with the camera of each picture. Shown instead of Monitor when its pictures are installed (Pack).
 * Lengths of the scene in metres, the car drives towards -y. By day the studio is pale (31 December 2026).
 */
final class Cockpit extends Monitor {
    private static final int W = 0xFFFFFFFF, GREEN = 0xFF35D07F, YELLOW = 0xFFFFB31A, DAY_YELLOW = 0xFFF0A000 /* amber: UN rule 121 only says « yellow or amber », no figure */, COAL = 0xFF141414, RED = 0xFFFF4553;
    private static final float X = 232, Y = 104, WIDE = 1032, HIGH = 512, TAN = (float) Math.tan(Math.PI / 20);   // of 9 degrees

    private static Film film;                                // one for all: the home screen may be drawn again
    private static Tour tour;
    private static boolean tried;

    static Film film(Context c) {
        if (film != null) return film;
        Pack p = tried ? null : Pack.open(c, "voiture");
        tried = true;
        if (p != null) film = new Film(p, () -> { for (Cockpit v : SEEN) if (v != null) v.invalidate(); });
        return film;
    }
    /** The pictures have just been installed or removed. */
    static void again() { if (film == null) tried = false; }
    private static final java.util.Set<Cockpit> SEEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private final Film f;
    private static final float HERE = .35f;                  // of born: road and car are there, the texts begin
    private float born = 1;                                  // 0 = the page has just come up
    private float braking, gone, turned, pillAt = 1, pillOn, wave;
    private final float[] pace = new float[24];              // speeds of the last moments: the car brakes, or not

    Cockpit(Context x, Drive drive) {
        super(x, drive);
        f = film(x);
        SEEN.add(this);
        if (tour == null) { tour = new Tour(); tour.settle(); }
        setContentDescription("Conduite, état et fiche de la voiture");
        List<String> l = new ArrayList<>(Arrays.asList("haut_0", "haut_f"));
        for (int n : new int[]{1, 3, 6, 12, 24}) { l.add("r0_" + n); l.add("r1_" + n); }
        l.addAll(Arrays.asList("o24", "o42", "vraie", "corps", "meca", "serv", "lave", "batt", "fuel", "frein", "cein", "siege", "boucle", "bouchon",
                "h_serv", "h_lave", "h_batt", "h_fuel", "h_frein", "h_cein", "FM", "FC", "FO", "FI"));
        f.keep(l);
        GestureDetector g = new GestureDetector(x, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public void onLongPress(MotionEvent e) { if (onService != null) { performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); onService.run(); } }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                float a = x(e), b = y(e);
                if (tour.tab == 0 && onTrip != null && a > 505 && a < 995 && b > 525 && b < 616) onTrip.run();   // « Trajet », « Consommation »
                else if (a < 212 && b >= 98 && b < 350) go((int) ((b - 98) / 84));
                else if (tour.tab == 2 && a > 910 && a < 1250 && b > 532 && b < 612) { tour.view = Tour.VIEWS.charAt(Math.max(0, Math.min(3, (int) ((a - 920) / 79.5f)))); invalidate(); }
                return true;
            }
        });
        g.setOnDoubleTapListener(null);   // two tabs touched quickly are two taps: Android took them for a double tap and lost the second
        setOnTouchListener((v, e) -> {
            // only on « Service »: elsewhere a slow moment would turn a tap into a long press, and lose it
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) g.setIsLongpressEnabled(tour.tab == 1 && x(e) > 236 && x(e) < 440 && Math.abs(y(e) - 336) < 50);
            return g.onTouchEvent(e);
        });
    }

    private void go(int tab) {
        if (tab == tour.tab || tab < 0 || tab > 2) return;
        tour.tab = tab;
        if (tab == 1 && onState != null) onState.run();
        invalidate();
    }

    @Override boolean take(float dx) {
        if (dx < 0 ? tour.tab == 2 : tour.tab == 0) return false;
        gone = 0;
        return true;
    }
    @Override void drag(float q) { gone = q; }
    @Override void drop(int fling) {
        if (gone == 0 && fling == 0) return;
        int way = fling != 0 ? fling : gone < -.08f ? 1 : gone > .08f ? -1 : 0;
        gone = 0;
        if (way != 0) go(tour.tab + way);
    }

    /** Opened with its button: always on « Conduite », the car in its place from the first picture, on a road that already moves. */
    @Override boolean lively() { return true; }
    @Override void rise() {
        fresh();
        tour.tab = 0;
        tour.settle();
        born = f.has("haut_0") ? HERE : 0;     // it comes down with its car, only the texts come after
        ahead();
        invalidate();
    }

    @Override void run(boolean on) {
        if (on != running) { beat.rest(); Beat.on(this); }
        super.run(on);
        if (on && tour.tab == 1 && onState != null) onState.run();
    }

    @Override boolean frame(long now) {
        boolean said = super.frame(now);
        float dt = beat.next(.05f), v = at[1];
        boolean open = f.has("haut_0") && f.has("r0_1") && f.has("r1_1"), moves = !tour.rests();
        if (open && born < 1) { born = Math.min(1, born + dt / 1.1f); moves = true; }
        tour.step(open ? dt : 0);
        ahead();
        // braking, as far as the speed tells: more than 4 km/h lost in a second
        System.arraycopy(pace, 0, pace, 1, pace.length - 1);
        pace[0] = v;
        float slow = pace[17] - v > 1.2f && v > 1 ? 1 : 0, was = braking;
        braking += (slow - braking) * (1 - (float) Math.exp(-dt * 7));
        if (Math.abs(slow - braking) < .01f) braking = slow;
        int g = drive.gear(now);
        boolean shown = g > 0;
        float p0 = pillAt, p1 = pillOn;
        if (g > 0) { if (pillOn < .02f) pillAt = g; pillAt += (g - pillAt) * (1 - (float) Math.exp(-dt * 16)); if (Math.abs(g - pillAt) < .004f) pillAt = g; }
        pillOn += ((shown ? 1 : 0) - pillOn) * (1 - (float) Math.exp(-dt * 10));
        if (Math.abs((shown ? 1 : 0) - pillOn) < .01f) pillOn = shown ? 1 : 0;
        // wheels (in 3 degrees) and road; both slower than in truth at speed, or they would seem to turn backwards
        float ms = v / 3.6f, om = ms / .34f;
        if (v > .3f && tour.swept() < 1 && tour.roll > 0) {
            turned = (turned + 11 * (1 - (float) Math.exp(-om / 11)) * dt * 180 / (float) Math.PI / 3) % 24;
            road += tour.roll * 10 * (1 - (float) Math.exp(-ms / 10)) * dt;
            moves = true;
        }
        if (tour.tab == 1 && (soon || late || fuelBad || voltsBad || belt == 0 || washer == 0)) moves = true;
        if (moves || tour.tab == 1) wave += dt;
        return said | moves | was != braking | p0 != pillAt | p1 != pillOn;
    }
    private double road;
    private final Beat beat = new Beat();

    /** Which pictures come next: the camera of a moment later, and, at rest, the first ones wherever it may be sent. */
    private void ahead() {
        boolean rests = tour.rests();
        if (rests && restNames != null && restTab == tour.tab && restView == tour.view) { f.frame(restNames); return; }   // nothing moves: the same ones, not worked out again 60 times a second
        LinkedHashSet<String> l = new LinkedHashSet<>();
        add(l, tour);
        if (rests) {
            for (int t = 0; t < 3; t++) for (int i = 0; i < (t == 2 ? 4 : 1); i++) {
                Tour o = tour.copy();
                o.tab = t;
                if (t == 2 && tour.tab == 2) o.view = Tour.VIEWS.charAt(i); else if (i > 0) continue;
                for (int n = 0; n < 3; n++) { o.step(1 / 30f); add(l, o); }
            }
        } else {
            Tour o = tour.copy();
            for (int n = 0; n < 10; n++) { o.step(1 / 30f); add(l, o); }
        }
        List<String> names = new ArrayList<>(l);
        if (names.size() > 11) names = names.subList(0, 11);
        restNames = rests ? names : null; restTab = tour.tab; restView = tour.view;
        f.frame(names);
    }
    private List<String> restNames;
    private int restTab;
    private char restView;
    private void add(LinkedHashSet<String> l, Tour t) { String n = t.picture(f.pack.table.keySet()); if (n != null) l.add(n); }

    // ---------------------------------------------------------------- camera

    private final float[] eye = new float[3], fwd = new float[3], right = new float[3], up = new float[3];
    private float lens, ox, oy, s;                           // the scene is worked out on 1920 x 1080, then placed on the page
    private float sx, sy, deep;                              // last point

    private void look(float px, float py, float pz, float tx, float ty, float tz, float lens) {
        eye[0] = px; eye[1] = py; eye[2] = pz;
        float a = tx - px, b = ty - py, d = tz - pz, l = (float) Math.sqrt(a * a + b * b + d * d);
        fwd[0] = a / l; fwd[1] = b / l; fwd[2] = d / l;
        l = (float) Math.hypot(fwd[0], fwd[1]);
        right[0] = fwd[1] / l; right[1] = -fwd[0] / l; right[2] = 0;
        up[0] = right[1] * fwd[2]; up[1] = -right[0] * fwd[2]; up[2] = right[0] * fwd[1] - right[1] * fwd[0];
        this.lens = lens;
    }

    /** Where a point of the scene falls on the page; false when it lies behind the eye. */
    private boolean at(float x, float y, float z) {
        x -= eye[0]; y -= eye[1]; z -= eye[2];
        deep = x * fwd[0] + y * fwd[1] + z * fwd[2];
        sx = ox + s * (960 + lens * (x * right[0] + y * right[1] + z * right[2]) / deep);
        sy = oy + s * (540 - lens * (x * up[0] + y * up[1] + z * up[2]) / deep);
        return deep > 1.2f;
    }

    private void camera() {
        float[] q = tour.cam;
        if (q != null) {
            double a = Math.toRadians(q[0]);
            float zoom = 1 + tour.zoom, k = zoom * q[10];
            x0 = 748 - 512 * q[7]; y0 = 360 + 512 * q[8];
            cx = 748 + (x0 - 748) * q[10] + q[9]; cy = 360 + (y0 - 360) * q[10]; ck = k;
            s = .48f; ox = cx - 960 * s; oy = cy - 540 * s;
            look(q[1] * (float) Math.cos(a), q[1] * (float) Math.sin(a), q[2], q[3], q[4], q[5], 256 / (float) Math.tan(Math.toRadians(q[6] / 2)) * k / s);
            return;
        }
        float u = Tour.e5(tour.turned()), z = 1 - .1f * u;
        double a = Tour.mix((float) Math.atan2(8.8, 6.6), (float) -Math.PI / 6, u);
        ox = 197 + 40 * u + 512 * (1 - z); oy = 16.5f + 45 * u + 288 * (1 - z); s = 8 / 15f * z;
        look(11 * (float) Math.cos(a), 11 * (float) Math.sin(a), Tour.mix(4.5f, 5.45f, u), 0, Tour.mix(.05f, 0, u), Tour.mix(.55f, .45f, u), 540 / (float) Math.tan(Math.toRadians(Tour.mix(18, 17.5f, u) / 2)));
    }
    private float x0, y0, cx, cy, ck;

    // ---------------------------------------------------------------- strokes in quantity, in one go

    private float[] xy = new float[2 * 6 * 760];
    private int[] ink = new int[6 * 760];
    private short[] order = new short[12 * 760];
    private int strokes;

    /** A thin line with soft edges. */
    private void stroke(float ax, float ay, float bx, float by, float w, int col) {
        if (strokes == 760) flush();
        float dx = bx - ax, dy = by - ay, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < .01f) return;
        float h = Math.max(w, 1.1f), nx = -dy / l * h, ny = dx / l * h;
        if (h > w) col = col & 0xFFFFFF | Math.round((col >>> 24) * w / h) << 24;
        int v = strokes * 6, i = strokes * 12, clear = col & 0xFFFFFF;
        float[] a = {ax - nx, ay - ny, ax, ay, ax + nx, ay + ny, bx - nx, by - ny, bx, by, bx + nx, by + ny};
        System.arraycopy(a, 0, xy, v * 2, 12);
        for (int n = 0; n < 6; n++) ink[v + n] = n % 3 == 1 ? col : clear;
        int[] o = {0, 1, 3, 3, 1, 4, 1, 2, 4, 4, 2, 5};
        for (int n = 0; n < 12; n++) order[i + n] = (short) (v + o[n]);
        strokes++;
    }

    private void flush() {
        if (strokes == 0) return;
        p.setShader(null);
        p.setColor(W);
        c.drawVertices(Canvas.VertexMode.TRIANGLES, strokes * 12, xy, 0, null, 0, ink, 0, order, 0, strokes * 12, p);
        strokes = 0;
    }

    private static int rgba(int rgb, float a) { return Math.round(255 * Tour.clip(a)) << 24 | rgb & 0xFFFFFF; }

    // ---------------------------------------------------------------- lights: made once, placed and faded by the canvas

    private static Shader oval(int rgb, float... at) {       // place, strength, place, strength…
        int n = at.length / 2;
        int[] col = new int[n];
        float[] pos = new float[n];
        for (int i = 0; i < n; i++) { pos[i] = at[i * 2]; col[i] = rgba(rgb, at[i * 2 + 1]); }
        return new RadialGradient(0, 0, 100, col, pos, Shader.TileMode.CLAMP);
    }
    private static final Shader VEIL = oval(0x060608, 0, 1, .55f, .86f, .8f, .36f, 1, 0),
            MIST = oval(0xDFE8EF, 0, 1, .55f, .86f, .8f, .36f, 1, 0), SUN = oval(0xFFFFFF, 0, 1, .3f, .9f, .6f, .45f, .85f, .1f, 1, 0),
            LED = oval(0xCDE0FF, 0, 1, .4f, .38f, 1, 0), TAIL = oval(0xFF2824, 0, 1, .4f, .38f, 1, 0), FLOOR;
    static {
        float[] v = new float[42];
        for (int i = 0; i <= 20; i++) { float t = i / 20f; v[i * 2] = t; v[i * 2 + 1] = t < .35f ? 1 : 1 - Tour.so(t, .35f, 1); }
        FLOOR = oval(0x707788, v);
    }
    private static final PorterDuffXfermode ADD = new PorterDuffXfermode(PorterDuff.Mode.ADD);

    /** Behind the words: dark at night, pale by day. */
    private void veil(float x, float y, float rx, float ry, float a) {
        light(VEIL, x, y, rx, ry, a * (1 - lit));
        light(MIST, x, y, rx, ry, a * lit);
    }

    /** The same place in the shades of the night, then of the day over it while one turns into the other. */
    private void wash(Shader night, Shader day, float x, float y, float x1, float y1) {
        for (int i = 0; i < 2; i++) {
            float a = veil * (i == 0 ? 1 - lit : lit);
            if (a < .004f) continue;
            p.setColor(W);
            p.setAlpha(Math.round(255 * Tour.clip(a)));
            p.setShader(i == 0 ? night : day);
            c.drawRect(x, y, x1, y1, p);
        }
        p.setShader(null);
        p.setAlpha(255);
    }

    private void light(Shader sh, float x, float y, float rx, float ry, float a) {
        if (a * veil < .004f) return;
        c.save();
        c.translate(x, y);
        c.scale(rx / 100, ry / 100);
        dye(W);
        p.setAlpha(Math.round(255 * Tour.clip(a * veil)));
        p.setShader(sh);
        c.drawRect(-100, -100, 100, 100, p);
        p.setShader(null);
        p.setAlpha(255);
        c.restore();
    }

    // ---------------------------------------------------------------- pictures

    /** Picture whose whole would be 1024 wide (or 1032 for « Info »), placed at x, y and enlarged k times. */
    private boolean put(String name, float x, float y, float k, float a) {
        Bitmap b = f.get(name);
        if (b == null) return false;
        if (a * veil <= .003f) return true;
        int[] v = f.pack.table.get(name);
        r.set(x + v[0] * k, y + v[1] * k, x + (v[0] + v[2]) * k, y + (v[1] + v[3]) * k);
        p.setColor(W);
        p.setAlpha(Math.round(255 * Tour.clip(a * veil)));
        c.drawBitmap(b, null, r, p);
        p.setAlpha(255);
        return true;
    }

    private String lastTurn, lastInfo;                       // a picture may be late: the one before stays

    private void whole(String name, float a) {               // of the rotation, or of « État »
        boolean turn = name.charAt(0) == 'o';
        float k = s * 1920 / 1024;
        if (!put(name, ox, oy, k, a)) { if (turn && lastTurn != null) put(lastTurn, ox, oy, k, a); }
        else if (turn) lastTurn = name;
    }

    private void info(String name, float a) {
        float x = cx + ck * (X - x0), y = cy + ck * (Y - y0);
        if (put(name, x, y, ck, a)) lastInfo = name; else if (lastInfo != null) put(lastInfo, x, y, ck, a);
    }

    // ---------------------------------------------------------------- page

    private int accent, onAccent, words = W;                 // words: white, dark by day
    private float lit;                                       // 0 night, 1 day

    /** For the settings: still, on « Conduite », without moving the page of the home screen. */
    static Cockpit example(Context x) {
        Tour was = tour;
        tour = null;
        Cockpit v = new Cockpit(x, Drive.example(SystemClock.elapsedRealtime()));
        v.mine = tour;
        tour = was;
        v.sample = true;
        v.pillAt = Math.max(1, v.drive.gear(SystemClock.elapsedRealtime()));
        v.pillOn = 1;
        v.setOnTouchListener(null);
        v.fresh();
        return v;
    }
    private Tour mine;

    @Override void paint(float k) {
        if (mine == null) { page(); return; }
        Tour was = tour;
        tour = mine;
        try { page(); } finally { tour = was; }
    }

    private void page() {
        if (rpm == null) fresh();
        lit = Ui.light;
        words = Ui.blend(W, 0xFF10202E);
        accent = Ui.blend(Ui.chosen(), Ui.byDay());
        onAccent = .299f * (accent >> 16 & 255) + .587f * (accent >> 8 & 255) + .114f * (accent & 255) > 170 ? 0xFF10141A : W;
        side();
        c.save();
        path.rewind();
        path.addRoundRect(X, Y, X + WIDE, Y + HIGH, 20, 20, Path.Direction.CW);
        c.clipPath(path);
        p.setColor(Ui.blend(0xFF060608, 0xFFDFE8EF));
        c.drawRect(X, Y, X + WIDE, Y + HIGH, p);
        camera();
        veil = Tour.so(born, 0, HERE);
        scene();
        driving();
        float b = tour.swept();
        if (b > 0 && tour.seen > 0) {
            veil(250, 340, 210, 330, .8f * b);
            veil(1250, 340, 220, 330, .8f * b);
            state();
        } else if (b > 0) { veil(250, 340, 210, 330, .8f * b); veil(1250, 340, 220, 330, .8f * b); }
        sheet();
        veil = 1;
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(rgba(accent, .38f));
        c.drawRoundRect(X, Y, X + WIDE, Y + HIGH, 20, 20, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** From one side of the button to the other: the colour chosen, darker then lighter. */
    private Shader button(float x, float w) { return new LinearGradient(x, 0, x + w, 0, Ui.mix(accent, 0xFF000000, .2f), Ui.mix(accent, W, .1f), Shader.TileMode.CLAMP); }

    private void side() {
        float l = -left(), t = -top(), high = getHeight() / scale(), y = Y + 84 * tour.menu;
        p.setColor(Ui.blend(0xFF111114, 0xFFE4EDF3));
        c.drawRect(l, t, 212, t + high, p);
        p.setColor(Ui.blend(0x12FFFFFF, 0x2E0C1A23));
        c.drawRect(211, t, 212.5f, t + high, p);
        for (int i = 6; i > 0; i--) { p.setColor(rgba(accent, .035f)); c.drawRoundRect(l, y - i * 2.6f, 212 + i * 2.6f, y + 72 + i * 2.6f, 14, 14, p); }   // its light on the panel
        p.setColor(W);
        p.setShader(button(0, 212));
        c.drawRect(l, y, 212, y + 72, p);
        p.setShader(null);
        for (int i = 0; i < 3; i++) {
            boolean on = Math.abs(i - tour.menu) < .5f;
            int col = on ? onAccent : mix(INK);
            glyph(i == 0 ? R.drawable.mo_wheel : i == 1 ? R.drawable.mo_state : R.drawable.mo_info, 42, Y + 36 + i * 84, i == 0 ? 28 : 31, col);
            text(i == 0 ? "Conduite" : i == 1 ? "Statut" : "Infos", 74, Y + 43.5f + i * 84, 21, on ? 700 : 600, col);
        }
    }

    private float text(String t, float x, float y, float size, int weight, int col) {
        pen(size, weight);
        p.setLetterSpacing(0);
        write(t, x, y, col);
        return p.measureText(t);
    }
    private float wide(String t, float size, int weight) { pen(size, weight); p.setLetterSpacing(0); return p.measureText(t); }
    private void middle(String t, float x, float y, float size, int weight, int col) { text(t, x - wide(t, size, weight) / 2, y, size, weight, col); }

    // ---------------------------------------------------------------- scene

    private static final float[][] GRAIN = new float[620][];
    static {
        long seed = 11;
        for (int i = 0; i < GRAIN.length; i++) {
            float[] g = new float[4];
            for (int n = 0; n < 4; n++) { seed = seed * 16807 % 2147483647; g[n] = seed / 2147483647f; }
            GRAIN[i] = new float[]{-30 + g[0] * 42, g[1] * 110, .3f + g[2] * .7f, .5f + g[3] * 1.2f};
        }
    }

    private Shader sky;
    private float skyTop, skyEnd, skyLit;
    private final Path cut = new Path();

    /** The slanting edge of the scanner. swept: the side it has been over, else the side where the car still drives. */
    private void clipTo(boolean swept) {
        float x = Tour.mix(1290, 240, tour.swept());
        cut.rewind();
        cut.moveTo(swept ? 1300 : 200, Y);
        cut.lineTo(x + 60, Y);
        cut.lineTo(x - 60, Y + HIGH);
        cut.lineTo(swept ? 1300 : 200, Y + HIGH);
        cut.close();
        c.clipPath(cut);
    }

    private void scene() {
        float[] q = tour.cam;
        float sw = tour.swept(), near = tour.near, top = oy + s * (q != null ? -1 - 199 * (1 - Tour.so(near, 0, .6f)) : -200), end = oy + s * 1080;
        if (sky == null || top != skyTop || end != skyEnd || lit != skyLit) {
            skyLit = lit;
            sky = new LinearGradient(0, skyTop = top, 0, skyEnd = end, new int[]{Ui.blend(0xFF0B0B0E, 0xFFB9C8D4), Ui.blend(0xFF1F2027, 0xFFD3DEE7), Ui.blend(0xFF0E0E12, 0xFFC6D3DD)}, new float[]{0, .6f, 1}, Shader.TileMode.CLAMP);
        }
        dye(W);
        p.setShader(sky);
        c.drawRect(X, Math.max(Y, top), X + WIDE, Y + HIGH, p);
        p.setShader(null);
        // light on the ground around the car
        at(0, 3, 0); float ax = sx, ay = sy;
        at(0, -3, 0); float bx = sx, by = sy;
        at(0, .1f, 0);
        c.save();
        c.rotate((float) Math.toDegrees(Math.atan2(ay - by, ax - bx)), sx, sy);
        light(FLOOR, sx, sy, 1120 * s, 560 * s, .62f * (1 - .45f * sw) * (1 - lit));
        light(SUN, sx, sy, 1120 * s, 560 * s, .6f * (1 - .45f * sw) * lit);
        c.restore();
        if (sw > 0) { c.save(); clipTo(true); squares(null, 1); c.restore(); }
        if (q != null && near > 0) squares(q, Tour.so(near, .15f, .8f));
        if (sw < 1) { c.save(); if (sw > 0) clipTo(false); road(q == null ? 1 : near > .45f ? 0 : 1 - Tour.so(near, 0, .45f)); c.restore(); }
        shadow(.72f * (1 - (.5f + .3f * lit) * sw) * Tour.so(born, 0, HERE));
        float was = veil;
        veil = was * Tour.so(born, 0, HERE);
        if (q != null) view(); else if (tour.roundAt > 0) turning(sw); else car();
        veil = was;
    }

    /** Lines of the studio floor. q: camera of « Info », where they still follow the road while the car stops. */
    private void squares(float[] q, float a) {
        float slide = (float) (road % .8);
        for (int i = q == null ? -6 : -7, e = -i; i <= e; i++) for (int v = 0; v < 2; v++) for (int j = -14; j < 14; j++) {
            float side = i * .8f, x1 = v > 0 ? j * (q == null ? .5f : .6f) : side, y1 = v > 0 ? side + (q == null ? 0 : slide) : j * (q == null ? .5f : .6f),
                    len = q == null ? .5f : .6f, x2 = v > 0 ? x1 + len : x1, y2 = v > 0 ? y1 : y1 + len, o;
            if (q == null) o = .075f * Tour.clip(1.15f - (float) Math.hypot(j, i * 1.6f) / 14);
            else o = .075f * (v > 0 ? (1 - tour.roll) * (1 - tour.roll) : 1) * Tour.clip(1.1f - (float) Math.hypot(x1, y1) / 7);
            o *= a * veil;
            if (o < .004f || !at(x1, y1, 0)) continue;
            float px = sx, py = sy;
            if (at(x2, y2, 0)) stroke(px, py, sx, sy, 1, rgba(words, o * (1 + .5f * lit)));
        }
        flush();
    }

    private void road(float a) {
        if (a * veil <= .004f) return;
        float fast = Tour.so(at[1], 0, 25), len = .15f + 2.2f * fast, was = veil, gd = (float) (road % 110);
        veil = was * a;
        int grain = Ui.blend(0xFFC6CEE4, 0xFF4A5A68);
        for (float[] g : GRAIN) {                            // of the asphalt
            float y = -92 + (g[1] + gd) % 110, x = g[0];
            if (!at(x, y, 0) || deep < 2) continue;
            float px = sx, py = sy, d = deep, o = Tour.clip((75 - d) / 40) * Tour.clip((y + 92) / 15) * Tour.clip((18 - y) / 6);
            if (o <= 0 || px < X - 60 || px > X + WIDE + 60 || py > Y + HIGH + 60 || py < Y - 60 || !at(x, y - len, 0)) continue;
            stroke(px, py, sx, sy, Math.max(.6f, Math.min(3, g[3] * 16 / d)) * s, rgba(grain, g[2] * (.34f - .14f * fast) * o * veil));
        }
        flush();
        band(-2.05f, .24f);
        band(5.6f, .45f);
        float dash = (float) (road % 126);
        for (int i = 0; i < 14; i++) {
            float y = -100 + (i * 9 + dash) % 126, o = .66f * Tour.clip((y + 100) / 30);
            path.rewind();
            if (!at(1.78f, y, 0)) continue; path.moveTo(sx, sy);
            if (!at(1.9f, y, 0)) continue; path.lineTo(sx, sy);
            if (!at(1.9f, y - 3, 0)) continue; path.lineTo(sx, sy);
            if (!at(1.78f, y - 3, 0)) continue; path.lineTo(sx, sy);
            path.close();
            dye(rgba(Ui.blend(0xFFECEFF9, W), o * (1 + .5f * lit)));
            c.drawPath(path, p);
        }
        veil = was;
    }

    /** White line along the road. */
    private void band(float x, float a) {
        float[] back = new float[94];
        int n = 0;
        path.rewind();
        for (int i = 0; i <= 46; i++) {
            float y = (tour.roundAt > 0 ? 30 : 16) - (float) Math.pow(i / 46f, 2.2) * 400;
            if (!at(x + .08f, y, 0)) continue;
            back[n * 2] = sx; back[n * 2 + 1] = sy;
            if (!at(x - .08f, y, 0)) continue;
            if (n++ == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy);
        }
        while (n-- > 0) path.lineTo(back[n * 2], back[n * 2 + 1]);
        path.close();
        dye(rgba(Ui.blend(0xFFE8ECF7, W), a * (1 + lit)));
        c.drawPath(path, p);
    }

    private static final float[] SOFT = {-1.7f, -1.1f, -.6f, -.2f, .2f, .6f, 1.1f, 1.7f};   // how dark it is there: half way at the edge
    private static final float[] DARK = {0, .07f, .22f, .41f, .59f, .78f, .93f, 1};

    /** Under the car, with soft edges: a net of triangles instead of a blur. */
    private void shadow(float a) {
        if (a * veil <= .004f) return;
        int n = 16;
        float[] v = new float[n * n * 2];
        int[] col = new int[n * n];
        short[] idx = new short[(n - 1) * (n - 1) * 6];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            float x = i < 8 ? -.92f + SOFT[i] * .08f : .92f - SOFT[15 - i] * .08f, y = j < 8 ? -2.25f + SOFT[j] * .11f : 2.38f - SOFT[15 - j] * .11f;
            at(x, y, 0);
            v[(i * n + j) * 2] = sx; v[(i * n + j) * 2 + 1] = sy;
            col[i * n + j] = rgba(0, a * veil * DARK[i < 8 ? i : 15 - i] * DARK[j < 8 ? j : 15 - j]);
        }
        int k = 0;
        for (int i = 0; i < n - 1; i++) for (int j = 0; j < n - 1; j++) {
            int q = i * n + j;
            for (int o : new int[]{q, q + 1, q + n, q + n, q + 1, q + n + 1}) idx[k++] = (short) o;
        }
        p.setColor(W);
        c.drawVertices(Canvas.VertexMode.TRIANGLES, v.length, v, 0, null, 0, col, 0, idx, 0, k, p);
    }

    // ---------------------------------------------------------------- « Conduite »

    private static final float[][] HUB = {{250.5f, 232, -1.364f}, {483.5f, 350, 1.358f}};   // corner of each wheel in the picture, its place along the car
    private static final int[] BLUR = {1, 3, 6, 12, 24};

    private void car() {
        if (!put("haut_0", ox, oy, 1, 1)) return;
        put("haut_f", ox, oy, 1, braking);
        // wheels: average of real pictures one after the other, more of them the faster the car goes; at a standstill the sharp one
        float w = at[1] / 3.6f / .34f / 60 * 180 / (float) Math.PI / 3 * 1.1f;
        if (at[1] < .3f) w = 0;
        int i = 0;
        while (i < 4 && BLUR[i + 1] <= w) i++;
        float m = i < 4 ? Tour.clip((w - BLUR[i]) / (BLUR[i + 1] - BLUR[i])) : 1, q = (turned % 24 + 24) % 24, part = w == 0 ? 0 : q - (int) q;
        for (int j = 0; j < 2; j++) {
            cut.rewind();
            for (float x : new float[]{.9f, .8f, .68f}) for (int n = 0; n < 40; n++) {
                double t = n * Math.PI / 20;
                at(x, HUB[j][2] + .327f * (float) Math.cos(t), .3225f + .327f * (float) Math.sin(t));
                if (n == 0) cut.moveTo(sx, sy); else cut.lineTo(sx, sy);
                if (n == 39) cut.close();
            }
            c.save();
            c.clipPath(cut);
            if (i >= 3) { wheel(j, 12, (int) q, part, 1); wheel(j, 24, 0, 0, i == 4 ? 1 : m); }
            else { wheel(j, BLUR[i], (int) q, part, 1); wheel(j, BLUR[i + 1], (int) q, part, m); }
            c.restore();
        }
        if (braking > 0) {
            p.setXfermode(ADD);
            for (float[] l : new float[][]{{.66f, 2.19f, .83f, 120}, {-.67f, 2.21f, .83f, 85}}) { at(l[0], l[1], l[2]); light(TAIL, sx, sy, l[3] * s, l[3] * .8f * s, .24f * braking); }
            p.setXfermode(null);
        }
    }

    private final android.graphics.Rect from = new android.graphics.Rect();

    private void wheel(int j, int blur, int n, float part, float a) {
        Bitmap b = a <= .01f ? null : f.get("r" + j + "_" + blur);
        if (b == null) return;
        int[] v = f.pack.table.get("r" + j + "_" + blur);
        r.set(ox + HUB[j][0], oy + HUB[j][1], ox + HUB[j][0] + v[6], oy + HUB[j][1] + v[7]);
        p.setColor(W);
        for (int g = 0; g < (blur == 24 || part <= .01f ? 1 : 2); g++) {
            int i = blur == 24 ? 0 : (n + g) % 24, x = i % 6 * v[6], y = i / 6 * v[7];
            from.set(x, y, x + v[6], y + v[7]);
            p.setAlpha(Math.round(255 * Tour.clip(a * veil * (blur == 24 ? .84f : g == 0 ? 1 : part))));
            c.drawBitmap(b, from, r, p);
        }
        p.setAlpha(255);
    }

    /** Figures of « Conduite ». */
    private void driving() {
        float oc = tour.driving(), was = veil;
        if (oc <= 0) return;
        veil(268, 190, 250, 150, .92f * oc);
        veil(1202 + 23 * lit, 350, 180 - 55 * lit, 400, .97f * oc);
        veil = oc;
        wash(FOOT, DAWN, X, 438, X + WIDE, 622);
        veil = Tour.so(born, .35f, .9f) * oc;
        text("Vitesse", 268, 150, 17, 600, words);
        pen(64, 700); p.setLetterSpacing(0); even(true); write(speed, 265, 212, words); even(false);
        text("km/h", 268, 240, 18, 700, words);
        glyph(R.drawable.mo_dsg, 1190, 134, 92, words);     // outlines painted at the size of the screen, not a picture made smaller
        middle("Rapport", 1190, 466, 17, 600, words);
        float e = veil;
        if (pillOn > .01f) { float y = 192 + (6 - pillAt) * 46; veil = e * pillOn; box(1167, y - 22.5f, 46, 45, 11, accent); }
        for (int i = 1; i <= 6; i++) {
            float on = pillOn * Tour.clip(1 - Math.abs(i - pillAt));   // grows and shrinks with the square that passes: figure and square are one thing
            veil = e * (.8f + .2f * on);
            middle("" + i, 1190, 192 + (6 - i) * 46 + 9.5f + 2 * on, 27 + 6 * on, 700, Ui.mix(words, onAccent, on));
        }
        figure(0, R.drawable.mo_range, "Autonomie", range, "km", 268, oc);
        figure(1, R.drawable.mo_trip, "Trajet", trip, "km", 520, oc);
        figure(2, R.drawable.mo_conso, "Consommation", average, "l/100", 768, oc);
        figure(3, R.drawable.mo_engine, "Régime", rpm, "tr/min", 1010, oc);
        veil = was;
    }
    private static final Shader FOOT = new LinearGradient(0, 462, 0, 540, 0x00060608, 0xFB060608, Shader.TileMode.CLAMP),
            DAWN = new LinearGradient(0, 512, 0, 556, 0x00DFE8EF, 0xF2DFE8EF, Shader.TileMode.CLAMP);     // lower: a pale mist would show on the car

    private void figure(int i, int icon, String name, String value, String unit, float x, float oc) {
        veil = Tour.so(born, .4f + i * .08f, .8f + i * .06f) * oc;
        glyph(icon, x + 17, 568, 34, accent);
        text(name, x + 48, 556, 16, 600, words);
        even(true);
        float w = text(value, x + 48, 589, 34, 700, words);
        even(false);
        if (!value.equals("--")) text(unit, x + 54 + w, 589, 15, 700, words);
    }

    // ---------------------------------------------------------------- towards « État », and « État »

    private void turning(float sw) {
        if (tour.roundAt < 1) { whole(tour.picture(f.pack.table.keySet()), 1); }
        else {
            float a = Tour.so(tour.scan, 2.5f, 2.7f), was = veil;
            if (a < 1) { c.save(); clipTo(false); whole("o42", 1); c.restore(); }
            veil = was * a;
            if (sw < 1) { c.save(); clipTo(false); whole("vraie", 1); c.restore(); }
            if (sw > 0) { c.save(); clipTo(true); tinted("corps", Ui.blend(W, 0xFF4A6075), .92f + .08f * lit); tinted("meca", Ui.blend(W, 0xFF4A5C6B), .62f + .18f * lit); c.restore(); }
            veil = was;
        }
        if (sw <= 0 || sw >= 1) return;
        // the light of the scanner
        float x = Tour.mix(1290, 240, sw), a = Tour.so(sw, 0, .05f);
        c.save();
        c.translate(.234f * 360, 0);
        c.skew(-.234f, 0);
        if (tour.tab != 1) { c.translate(2 * x, 0); c.scale(-1, 1); }
        if (lit < .5f) p.setXfermode(ADD);                   // light added to a pale ground would not be seen
        dye(W);
        p.setAlpha(Math.round(255 * a * veil));
        int pale = Ui.mix(accent, W, .3f * (1 - lit));
        p.setShader(new LinearGradient(x - 34, 0, x + 90, 0, new int[]{rgba(accent, 0), rgba(pale, .55f), rgba(accent, .28f), rgba(accent, 0)}, new float[]{0, .27f, .3f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(x - 34, Y, x + 90, Y + HIGH, p);
        p.setShader(null);
        p.setXfermode(null);
        p.setAlpha(255);
        c.restore();
    }

    private void tinted(String name, int col, float a) {
        p.setColorFilter(tint(col));
        whole(name, a);
        p.setColorFilter(null);
    }
    private static PorterDuffColorFilter tint(int col) {
        PorterDuffColorFilter t = TINTS.get(col);
        if (t != null) return t;
        if (TINTS.size() > 60) TINTS.clear();                // from night to day every shade between is made once
        TINTS.put(col, t = new PorterDuffColorFilter(col, PorterDuff.Mode.MULTIPLY));
        return t;
    }
    private static final java.util.Map<Integer, PorterDuffColorFilter> TINTS = new java.util.HashMap<>();

    private static final String[] PIECE = {"serv", "lave", "batt", "fuel", "frein", "cein"}, NAME = {"Service", "Lave-glace", "Batterie", "Carburant", "Frein à main", "Ceinture"};
    private static final int[] ICON = {R.drawable.mo_service, R.drawable.mo_washer, R.drawable.mo_battery, R.drawable.mo_fuel, R.drawable.mo_brake, R.drawable.mo_belt};
    private static final float[] LINE = {336, 196, 476, 196, 336, 476};
    private static final float[][] SPOT = {{517, 404}, {-.545f, -1.81f, .5f}, {.575f, -1.7f, .69f}, {-.05f, .95f, .39f}, {.81f, 1.475f, .33f}, {.5f, -.045f, .545f}},
            KNEE = {{430, 336, 466, 425}, null, null, null, null, {890, 476}};
    private static final int[] TURNS = {2, 1, 3, 4, 5};      // lit one after the other

    private void state() {
        float t = tour.tab == 1 ? tour.scan : tour.held, was = veil, all = was * tour.seen, br = .86f + .14f * (float) Math.sin(wave * 2.6f);
        String[] says = {service, washer < 0 ? "--" : washer == 1 ? "Correct" : "À remplir", volts, fuel, brakeSays(), belt < 0 ? "--" : belt == 1 ? "Attachée" : "Détachée"};
        boolean[] bad = {soon || late, washer == 0, voltsBad, fuelBad, false, belt == 0}, known = {drive.service.known(), washer >= 0, !volts.equals("--"), !fuel.equals("--"), brake >= 0, belt >= 0};
        int shown = -1, points = 0, yellow = Ui.blend(YELLOW, DAY_YELLOW), red = Ui.blend(RED, 0xFFC81E32), green = Ui.blend(GREEN, 0xFF1FB56A);
        float since = 0;
        for (int i = 0; i < 6; i++) if (t >= 7.2f + 2 * i) { shown = i < 5 ? TURNS[i] : -1; since = 7.2f + 2 * i; }
        for (int n = 0; n < 6; n++) {
            float delay = (n < 2 ? 1 - n : n) * .24f, o = Tour.so(t, 3.4f + delay, 4.1f + delay), hot = shown == n ? Tour.so(t, since, since + .4f) : 0;
            int col = bad[n] ? yellow : known[n] ? green : Ui.blend(0xFFC9CED8, 0xFF6A7A88);
            if (bad[n] && n != 5) points++;               // the belt lights up, but is not one of the points
            if (o <= .01f) continue;
            float a = o * (bad[n] ? .55f + .45f * br : shown < 0 ? .8f : shown == n ? 1 : .42f);
            veil = all;
            if (n == 5) tinted("siege", col, a * .62f);
            tinted(PIECE[n], col, a);
            if (hot > 0) { p.setXfermode(ADD); p.setColorFilter(tint(col)); put("h_" + PIECE[n], ox, oy, s * 1920 / 512, hot * .55f * br); p.setColorFilter(null); p.setXfermode(null); }
            if (n == 1) tinted("bouchon", 0xFF3F8CFF, a);
            if (n == 5) { float e = o * (shown < 0 ? .95f : shown == n ? 1 : .7f); if (belt == 1) tinted("cein", 0xFFEAFFF3, e); tinted("boucle", bad[n] ? yellow : red, e); }
            // its line, then its words
            boolean right = n > 2;
            float x, y, ty = LINE[n], ex = right ? 1078 : 414, vx = right ? ex + 18 : 256;
            if (SPOT[n].length == 2) { x = SPOT[n][0]; y = SPOT[n][1]; } else { at(SPOT[n][0], SPOT[n][1], SPOT[n][2]); x = sx; y = sy; }
            veil = all * o;
            float[] knee = KNEE[n] != null ? KNEE[n] : new float[]{ex + (right ? -30 : 30), ty};
            path.rewind();
            path.moveTo(ex + (right ? 10 : -10), ty);
            float px = ex, py = ty, fx = ex, fy = ty;
            for (int i = 0; i <= knee.length; i += 2) {
                float nx = i < knee.length ? knee[i] : x, ny = i < knee.length ? knee[i + 1] : y;
                path.lineTo(fx = Tour.mix(px, nx, o), fy = Tour.mix(py, ny, o));
                px = nx; py = ny;
            }
            dye(W);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.3f + hot);
            p.setShader(new LinearGradient(ex, 0, x, 0, rgba(words, .22f + .5f * hot), rgba(col, .5f + .5f * hot), Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            dye(W);
            c.drawCircle(fx, fy, 3.6f + 1.4f * hot, p);
            c.save();
            c.translate((right ? 1 : -1) * (1 - o) * 18, 0);
            if (hot > 0) {
                dye(W);
                p.setShader(new LinearGradient(vx - 14, 0, vx + 165, 0, rgba(col, .2f * hot), rgba(col, 0), Shader.TileMode.CLAMP));
                c.drawRoundRect(vx - 12, ty - 39, vx + 162, ty + 39, 12, 12, p);
                p.setShader(null);
            }
            int say = bad[n] ? yellow : words;
            glyph(ICON[n], vx + 15, ty, 30, say);
            text(NAME[n], vx + 40, ty - 8, 15, 600, words);
            String v = says[n], u = "";
            int cutAt = v.lastIndexOf(' ');
            if (cutAt > 0 && Character.isDigit(v.charAt(0))) { u = v.substring(cutAt + 1); v = v.substring(0, cutAt); }
            float w = text(v, vx + 40, ty + 18, u.isEmpty() ? 18.5f : 25, 700, say);
            if (!u.isEmpty()) text(u, vx + 45 + w, ty + 18, 14, 700, say);
            c.restore();
        }
        if (points > 0) {
            veil = all * Tour.so(t, 5.2f, 5.8f);
            toSee(points);
        }
        veil = was;
    }

    /** What deserves a look, at the foot of the car: how many, on a pill that goes from yellow to orange, whatever the mode and the colour chosen. */
    private void toSee(int points) {
        String m = points > 1 ? "Points à voir" : "Point à voir";
        float cy = 577, h = 48, w = 54 + wide(m, 18, 700) + 24, l = 748 - w / 2;
        dye(W);
        p.setShader(new LinearGradient(l, cy - h / 2, l + w, cy + h / 2, new int[]{0xFFFFCB45, 0xFFFFB31A, 0xFFF58A07}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(l, cy - h / 2, l + w, cy + h / 2, h / 2, h / 2, p);
        p.setShader(null);
        dye(Ui.blend(COAL, 0xFFFFF4D6));                     // black at night; by day it was too hard: cream, the figure black like the words
        c.drawCircle(l + 24, cy, 18, p);
        middle("" + points, l + 24, cy + 7.2f, 20, 800, Ui.blend(0xFFFFC233, COAL));
        text(m, l + 54, cy + 6.4f, 18, 700, COAL);
    }

    private String brakeSays() { return brake < 0 ? "--" : brake == 1 ? "Desserré" : "Serré"; }

    // ---------------------------------------------------------------- « Info »

    private void view() {
        Tour.Move m = tour.mv;
        if (m != null) {
            info(tour.picture(f.pack.table.keySet()), 1);
            if (m.s.charAt(0) == 'E' && m.q < .1f) put("o42", 749.2f - 460.8f, 349.8f - 259.2f, .9f, 1 - Tour.so(m.q, 0, .1f));
        } else {
            float a = Tour.so(tour.still, 0, .25f);
            String l = "E" + tour.at + (Tour.PARTS.get("E" + tour.at) - 1);
            if (a < 1) { if (f.has(l)) info(l, 1); else if (lastInfo != null) info(lastInfo, 1); }
            info("F" + tour.at, a);
        }
        // small lights once there: edge of the rim, daytime lights, rear lights
        if (tour.at == 'E' || m != null && m.t >= .22f) return;
        float h = tour.still, was = veil;
        if (m != null) veil = was * (1 - Tour.so(m.t, 0, .22f));
        p.setXfermode(ADD);
        if (tour.at == 'C') {
            int n = Math.round(90 * Tour.so(h, .05f, 1));
            if (n > 1) {
                double a = Math.toRadians(24);
                float C = (float) Math.cos(a), S = (float) Math.sin(a), e = 1 - .62f * Tour.so(h, 1.1f, 2.2f);
                path.rewind();
                for (int i = 0; i <= n; i++) {
                    double t = i / 90d * 2 * Math.PI - Math.PI / 2;
                    float dx = -.112f, dy = .2415f * (float) Math.cos(t);
                    at(-.777f + dx * C - dy * S, -1.364f + dx * S + dy * C, .3225f + .2415f * (float) Math.sin(t));
                    if (i == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy);
                }
                int col = Ui.mix(accent, W, .15f);
                p.setStyle(Paint.Style.STROKE);
                for (float[] l : new float[][]{{16, .06f}, {12, .08f}, {8.5f, .11f}, {5.5f, .13f}, {2.2f, .9f}}) { p.setStrokeWidth(l[0]); dye(rgba(col, l[1] * e)); c.drawPath(path, p); }
                p.setStyle(Paint.Style.FILL);
            }
        }
        float k = .55f * Tour.so(h, 0, .35f);
        if (tour.at == 'O') for (float[] l : new float[][]{{-.815f, -2.02f, .64f}, {-.74f, -2.12f, .615f}, {-.64f, -2.2f, .6f}}) { at(l[0], l[1], l[2]); light(LED, sx, sy, 150 * s, 105 * s, k * (1 - .6f * Tour.so(h, .5f, 1.4f)) * .5f); }
        if (tour.at == 'I') for (float[] l : new float[][]{{-.68f, 2.2f, .78f}, {.66f, 2.28f, .8f}}) { at(l[0], l[1], l[2]); light(TAIL, sx, sy, 170 * s, 105 * s, k * (1 - .45f * Tour.so(h, .5f, 1.4f)) * .6f); }
        p.setXfermode(null);
        veil = was;
    }

    /** What the car is: read on its own labels and in its papers. Figures first (they count up), then lines. */
    private static final Object[][][] SHEET = {
            {{"Puissance", 140, "ch", "Couple", 320, "Nm"}, {"Cylindrée", "1 968 cm³", "0 à 100 km/h", "9,8 s", "Réservoir", "70 litres"}},
            {{"Pneus", "235/40 R18", ""}, {"Longueur", "4,80 m", "Largeur avec rétros", "2,09 m", "Hauteur", "1,42 m"}},
            {{"Phares", 15, "LED", "Son", 8, "haut-parleurs"}, {"Toit", "Vitré, ouvrant", "Intérieur", "Ronce de noyer", "Roue de secours", "Jante alu"}},
            {{"Code peinture", "LB8R", "", "Code moteur", "CFFB", ""}, {"Couleur", "Black Oak Brown", "Code boîte", "NLP", "Type", "3CC"}}};
    private static final Shader HAZE = new LinearGradient(800, 0, 960, 0, 0x0008080B, 0x9E08080B, Shader.TileMode.CLAMP),
            CLOUD = new LinearGradient(800, 0, 960, 0, 0x00E4ECF2, 0xC8E4ECF2, Shader.TileMode.CLAMP);

    private void sheet() {
        float b = tour.texts, was = veil, x = 920, x1 = 1238;
        if (b <= 0) return;
        float all = was * b;
        veil = all;
        wash(HAZE, CLOUD, 800, Y, 1264, Y + HIGH);
        text("Volkswagen CC Sport", x, 154, 26, 700, words);
        text("2.0 TDI, Boîte DSG 6", x, 183, 18, 600, words);
        dye(accent);
        c.drawRect(x, 199, x + 46 * Tour.so(b, .2f, 1), 202.5f, p);
        Object[][] s = SHEET[Tour.VIEWS.indexOf(tour.told)];
        float n = tour.said;
        boolean leaves = tour.told != tour.view || tour.tab != 2;
        for (int i = 0; i < s[0].length; i += 3) {
            float d = i / 3 * .08f, l = x + 168 * (i / 3) + (leaves ? 0 : 18 * (1 - Tour.so(n, d, d + .45f)));
            veil = all * (leaves ? tour.sheet : Tour.so(n, d, d + .4f));
            text((String) s[0][i], l, 244, 17, 600, words);
            Object v = s[0][i + 1];
            String t = v instanceof Integer ? "" + Math.round((Integer) v * (leaves ? 1 : 1 - (float) Math.pow(1 - Tour.clip((n - d) / .9f), 3))) : (String) v, u = (String) s[0][i + 2];
            float w = text(t, l, 290, v instanceof Integer ? 48 : 42, 700, words);
            if (!u.isEmpty()) text(u, l + w + 7, 290, u.length() > 8 ? 15 : 18, 700, words);
        }
        for (int i = 0; i < s[1].length; i += 2) {
            float d = .16f + i / 2 * .07f, g = leaves ? 0 : 18 * (1 - Tour.so(n, d, d + .45f)), y = 352 + i / 2 * 56;
            veil = all * (leaves ? tour.sheet : Tour.so(n, d, d + .4f));
            text((String) s[1][i], x + g, y, 18, 600, words);
            String v = (String) s[1][i + 1];
            text(v, x1 + g - wide(v, 19, 700), y, 19, 700, words);
            if (i + 2 < s[1].length) box(x + g, y + 22, x1 - x, 1, 0, Ui.blend(0x24FFFFFF, 0x3010202E));
        }
        veil = all;
        final float wide = (x1 - x) / 4;                         // the four choices stand exactly under the text, from edge to edge
        box(x, 544, x1 - x, 56, 16, Ui.blend(0xC708080B, 0xB4FFFFFF));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1);
        dye(Ui.blend(0x29FFFFFF, 0x3010202E));
        c.drawRoundRect(x, 544, x1, 600, 16, 16, p);
        p.setStyle(Paint.Style.FILL);
        float l = x + tour.pill * wide;
        dye(W);
        p.setShader(button(l, wide));
        c.drawRoundRect(l + 2.5f, 548, l + wide - 2.5f, 596, 12.5f, 12.5f, p);
        p.setShader(null);
        String[] names = {"Moteur", "Châssis", "Options", "Identité"};
        for (int i = 0; i < 4; i++) { boolean on = Math.abs(tour.pill - i) < .5f; middle(names[i], x + wide * (i + .5f), 578.5f, 16f, on ? 700 : 600, on ? onAccent : words); }
        veil = was;
    }
}
