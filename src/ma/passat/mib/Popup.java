package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static ma.passat.mib.Ui.blend;

/**
 * One of the windows that replace the unit's own: air conditioning, parking sensors, doors, volume over another app.
 * Drawn at the positions of the mockups (_maquette/fenetres/v15, 1280x720). Shows, never commands the car: Popups decides when.
 */
final class Popup extends View {
    static final int CLIMATE = 0, SENSORS = 1, DOORS = 2, VOLUME = 3;
    static final int BIG = 0, SMALL = 1, OFF = 2, BARE = 3, BAND = 4;   // preferences pop_climate, pop_sensors, pop_doors: dashboard or strip, whole middle or window; pop_volume: BIG or OFF. BARE: the sensors in the whole middle, the car alone, no text

    interface Tap { void at(float x, float y); }

    private final Cabin cabin;
    final int what;
    Sheet sheet;                                             // its window
    final int style;
    private final RectF area = new RectF();                  // place on the screen of the mockups
    boolean waiting;                                         // ready beside the screen: drawn once, then still
    View foot;                                               // top of our bottom bar, once more: by day the shadow of the map window falls on the real one
    static final int LIP = 17;
    Tap tap;
    boolean sample, byDay;                                   // settings: a small picture of the whole screen, in their own mode
    int accent;
    // volume
    int level, levels = 30, colour = 0xFFE22A47, logoTint;
    boolean muted;
    Drawable logo;
    String sound, under;                                      // what plays, and by whom

    private Canvas c;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();

    Popup(Context x, int what, int style, Cabin cabin) {
        super(x);
        this.what = what;
        this.style = style;
        this.cabin = cabin;
        setContentDescription(new String[]{"Climatisation", "Radar de stationnement", "Portes", "Volume"}[what]);
        // the big ones only open on our own pages, between the two bars (Popups.size)
        if (style == BAND) area.set(BAND_X - 12, BAND_Y - 12, 1292 - BAND_X, BAND_Y + BAND_H + 12);   // the light of its edge around it
        else if (what == CLIMATE) area.set(0, style == SMALL ? 632 : 88, 1280, 720);   // the big one never covers our top bar (his choice)
        else if (what == VOLUME) area.set(250, 46, 1030, 218);
        // the unit's own is 920 x 460, in the middle of what its bar leaves: 159 to 619 under a bar of 58, 130 to 590 over a whole-screen app
        else if (style == SMALL) area.set(160, 108, 1120, what == SENSORS ? 644 : 608);
        else area.set(0, 88, 1280, 632 + LIP);
    }

    /** The band of the performance page on the whole screen: over its tiles, never over a gauge (asked by the user, 31 December 2026: that page is for serious driving). */
    static final float BAND_X = 40, BAND_Y = 562, BAND_H = 134, BAND_R = 20;

    /** Where the window goes on a screen of this size. */
    Rect place(int w, int h) {
        float k = Math.min(w / 1280f, h / 720f), x = (w - 1280 * k) / 2, y = (h - 720 * k) / 2;
        return new Rect(Math.round(x + area.left * k), Math.round(y + area.top * k), Math.round(x + area.right * k), Math.round(y + area.bottom * k));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (sample) return false;
        if (tap == null || waiting) return true;
        int m = e.getActionMasked();
        float k = getWidth() / area.width(), x = area.left + e.getX() / k, y = area.top + e.getY() / k;
        if (what == SENSORS && m != MotionEvent.ACTION_MOVE) { pressed = m != MotionEvent.ACTION_DOWN ? 0 : onClose(x, y) ? 1 : onBeep(x, y) ? 2 : 0; if (pressed == 2) hitAt = SystemClock.elapsedRealtime(); invalidate(); }
        if (m == MotionEvent.ACTION_OUTSIDE) tap.at(-1, -1);
        else if (m == MotionEvent.ACTION_UP) tap.at(x, y);
        return true;
    }

    /** Close and sound of the parking sensors: two round keys under the text when there is one, half way between the edge of the screen and the first mark (382); else under the car. */
    private float keysX() { return style == BAND ? 1112 : style == BIG ? 191 : 640; }
    private float keysY() { return style == BAND ? BAND_Y + BAND_H / 2 : style == BIG ? 496 : 584; }
    /** Larger than what is drawn: pressed while driving. */
    boolean onBeep(float x, float y) { return x >= keysX() && x < keysX() + 120 && Math.abs(y - keysY()) < 52; }
    private boolean onClose(float x, float y) { return x < keysX() && x > keysX() - 120 && Math.abs(y - keysY()) < 52; }
    private long hitAt;                                       // the sound key, last time: a ring runs out of it
    private int pressed;                                     // 1 close, 2 sound: drawn smaller under the finger
    /** -1, 1, or 2 = mute, 0 = elsewhere. */
    static int volumeKey(float x, float y) { return y < 54 || y > 210 ? 0 : x > 909 && x < 1020 ? 1 : x > 819 && x <= 909 ? -1 : x > 720 && x <= 819 ? 2 : 0; }

    // ---------------------------------------------------------------- values that slide to those of the car

    static final String LOOK = "win_look";                  // 0 the car in 3D (when its pictures are installed), 1 as before
    int look = -1;                                           // settings: that one, whatever is chosen
    private Garage car;
    /** The car in 3D, or null: the drawings as they were before. */
    private Garage car() {
        if (what != SENSORS && what != DOORS || style == BAND || style == OFF) return null;
        int l = look >= 0 ? look : Apps.prefs(getContext()).getInt(LOOK, 0);
        if (l != 0 || !Garage.here()) return null;
        if (car == null) { car = new Garage(this); car.wake(cabin); }
        return car;
    }

    private long at;
    private float clock, spin, blow, left = 21, right = 21, fan, screen, chest, feet, front, sound0 = -1;
    private final float[] ajar = new float[5];
    private final float[] far = new float[8], there = new float[8], pulse = new float[8];   // sensors, ahead then behind: distance, lit or not, beat
    private static final int HOLD = 1200;
    private final int[] near = new int[8];                   // what the marks and the sentence say
    private final long[] nearAt = new long[8];

    /** A sensor at the end of its reach is heard one time in two: its last word stays a little, else the window hesitates between « Obstacle » and « Aucun obstacle ». */
    private void listen(boolean first, long now) {
        for (int i = 0; i < 8; i++) {
            int v = (i < 4 ? cabin.ahead : cabin.behind)[i & 3];
            if (v > 0) nearAt[i] = now;
            if (v > 0 || first || now - nearAt[i] >= HOLD) near[i] = v;
        }
    }
    private int nearest() { int m = 0; for (int v : near) if (v > 0 && (m == 0 || v < m)) m = v; return m; }

    private float beat = 1000, air, warmLeft, warmRight;      // beat: seconds since the last picture; air: how far it has come out of the vents
    private final float[] lamps = new float[9];              // signs of the air conditioning, lit or not
    private boolean moving, seen;   // seen: has been on screen, so it has last values to slide from

    /** On screen now. The air slides from its last values to the new ones, the others are right at once. */
    void wake() { if (car() != null) car.wake(cabin); telling = null; waiting = false; pressed = 0; air = 0; at = seen && what == CLIMATE && at != 0 ? SystemClock.elapsedRealtime() : 0; if (what == VOLUME) sound0 = -1; seen = true; root().setAlpha(1); if (stage != null) Breeze.wake(stage, cabin.state()); invalidate(); }

    /** Milliseconds the doors in 3D take to close: they are seen shut before the window goes. */
    int shutting() { return car == null ? 0 : car.shutting(); }

    /** Off the screen until the next time. */
    void rest() { if (car != null) car.rest(); if (stage != null) Breeze.rest(stage); }

    // the cabin in 3D of the air conditioning lies under this view, in the same window
    private android.widget.FrameLayout frame;
    private View stage;
    private boolean staged;
    private boolean cabin3d() { return what == CLIMATE && style == BIG && (look >= 0 ? look : Apps.prefs(getContext()).getInt(LOOK, 0)) == 0; }
    /** What goes in the window: this view, or this view over the cabin in 3D. */
    View root() {
        if (what != CLIMATE || style != BIG || sample) return this;
        if (frame == null) {
            frame = new android.widget.FrameLayout(getContext()) {
                @Override protected void onMeasure(int w, int h) { super.onMeasure(w, h); if (stage != null) stage.measure(w, MeasureSpec.makeMeasureSpec(Math.round(MeasureSpec.getSize(h) * 544 / 632f), MeasureSpec.EXACTLY)); }
                @Override protected void onLayout(boolean c, int l, int t, int r, int b) { if (stage != null) stage.layout(0, 0, r - l, Math.round((b - t) * 544 / 632f)); Popup.this.layout(0, 0, r - l, b - t); }
            };
            frame.addView(this);
            if (cabin3d()) { Breeze.want(getContext(), this); arrived(); }
        }
        return frame;
    }
    /** The pictures are there, or the graphics chip has given up. */
    void arrived() {
        if (sample || frame == null) { invalidate(); return; }
        if (Breeze.here() && stage == null && cabin3d()) {
            stage = Breeze.get().view(getContext(), () -> { staged = true; if (!waiting && root().isShown()) Breeze.wake(stage, cabin.state()); invalidate(); });
            frame.addView(stage, 0);
        } else if (!Breeze.here() && stage != null) { frame.removeView(stage); stage = null; staged = false; }
        invalidate();
    }

    private float go(float a, float b, float speed, float dt) {
        if (Math.abs(b - a) < .004f) return b;
        moving = true;
        return a + (b - a) * (1 - (float) Math.exp(-dt * speed));
    }

    private static float aim(float t) { return t == Cabin.LO ? 15 : t == Cabin.HI ? 33 : Float.isNaN(t) ? 21 : t; }

    private final Beat refresh = new Beat();

    private void step(long now) {
        boolean first = at == 0 || sample || waiting;
        if (first) { refresh.rest(); Beat.on(this); }
        float whole = refresh.next(.1f), dt = first ? 1000 : car() != null ? whole : Math.min(100, now - at) / 1000f;
        at = now;
        beat = dt;
        moving = false;
        Garage g = car();
        air = sample ? 1 : waiting ? 0 : Math.min(1, air + Math.min(dt, .034f) / .6f);
        if (what == CLIMATE && air < 1) moving = true;
        warmLeft = go(warmLeft, cabin.seatLeft, 9, dt);
        warmRight = go(warmRight, cabin.seatRight, 9, dt);
        left = go(left, aim(cabin.left), 12, dt);
        right = go(right, aim(cabin.right), 12, dt);
        fan = go(fan, cabin.fan, 12, dt);
        screen = go(screen, cabin.screen ? 1 : 0, 6, dt);
        chest = go(chest, cabin.chest ? 1 : 0, 6, dt);
        feet = go(feet, cabin.feet ? 1 : 0, 6, dt);
        front = go(front, cabin.front ? 1 : 0, 6, dt);
        sound0 = go(sound0 < 0 ? level : sound0, level, 14, dt);
        for (int i = 0; i < 5; i++) ajar[i] = go(ajar[i], cabin.open[i] ? 1 : 0, 6, dt);
        listen(first, now);
        if (g != null && g.step(dt > 1 ? 0 : dt, first, cabin, near)) moving = true;
        for (int i = 0; i < 8; i++) {   // the car speaks a few times a second: the marks slide in between
            int v = near[i];
            if (v > 0 && there[i] < .05f) far[i] = v;
            if (v > 0) far[i] = go(far[i], v, 9, dt);
            there[i] = go(there[i], v > 0 ? 1 : 0, 8, dt);
            if (!first) pulse[i] = (pulse[i] + dt * (22 - v * 1.7f)) % (float) (2 * Math.PI);
        }
        if (first) { moving = !sample && !waiting; if (sample) clock = 1.2f; return; }
        clock += dt;
        if (fan > .05f) spin += dt * (.6f + fan);
        blow += dt * (40 + 32 * fan);
        if (what == CLIMATE && fan > .05f || what == SENSORS && (nearest() > 0 || style == BIG)) moving = true;
    }

    @Override protected void onDraw(Canvas canvas) {
        c = canvas;
        long now = SystemClock.elapsedRealtime();
        step(now);
        if (sample) { Ui.inMode(byDay && !(what == CLIMATE && cabin3d() && shot(getContext()) != null), accent, this::picture); return; }
        float k = getWidth() / area.width();   // there at once, whole: anything slower shows the unit's own window behind
        if (foot != null) {
            c.save();
            c.translate(0, (632 - area.top) * k);
            c.clipRect(0, 0, getWidth(), LIP * k);
            foot.draw(c);
            c.restore();
        }
        c.save();
        c.scale(k, k);
        c.translate(-area.left, -area.top);
        if (staged) Ui.inMode(false, Ui.chosen(), this::window); else window();   // the cabin in 3D is a night picture, by day as well (his choice)
        c.restore();
        if (moving && !waiting) { if (staged) { removeCallbacks(second); postDelayed(second, 60); } else postInvalidateOnAnimation(); }
    }
    /** Over the cabin in 3D the bar and the words are drawn together with its pictures, thirty a second: drawn in between, they made the graphics chip put the whole window together twice as often. Alone again when it is still. */
    private final Runnable second = this::invalidate;
    void beside() { if (staged && moving && !waiting) invalidate(); }

    private void window() {
        if (style == BAND) band();
        else if (what == CLIMATE) { if (style == SMALL) strip(); else dashboard(); }
        else if (what == VOLUME) volume();
        else if (car() != null) garage();
        else if (style == SMALL) {
            card(170, 118, 940, what == SENSORS ? 516 : 480);
            if (what == DOORS) doorsSmall(); else { cars(640, 379, 1.17f); keys(); }
        } else {
            shade3(0, 88, 0, 632, 0xFF0C1A23, 0xFF081117, 0xFF04090C, 0xFFE8F0F5, 0xFFD9E5EC, 0xFFC9D8E2);
            c.drawRect(0, 88, 1280, 632, p);
            if (what == DOORS) doorsBig();
            else if (style == BARE) { cars(640, 364, 1.58f); keys(); }
            else { nearText(); cars(812, 363, 1.18f); keys(); }
        }
    }

    /** The car in 3D: its ground, itself, then the words and the keys of before over it. */
    private void garage() {
        boolean doors = what == DOORS;
        c.save();
        if (style == SMALL) {
            float h = doors ? 480 : 516;
            card(170, 118, 940, h);
            path.rewind();
            r.set(171, 119, 1109, 117 + h);
            path.addRoundRect(r, 21, 21, Path.Direction.CW);
            c.clipPath(path);
        } else {
            c.clipRect(0, 88, 1280, 632);
            fill(Garage.back());
            c.drawRect(0, 88, 1280, 632, p);
        }
        car.draw(c, cabin, far, there, accent());
        if (style == BIG) {   // the words can always be read
            shade(doors ? 380 : 330, 0, doors ? 590 : 470, 0, new int[]{Garage.back(), Garage.back() & 0xFFFFFF}, null);
            c.drawRect(0, 88, 600, 632, p);
        } else if (doors) {
            shade(0, 118, 0, 232, new int[]{blend(0xEB0A0A0C, 0xEBEAF1F5), blend(0xB30A0A0C, 0xB3EAF1F5), blend(0x000A0A0C, 0x00EAF1F5)}, new float[]{0, .6f, 1});
            c.drawRect(170, 118, 1110, 232, p);
        }
        c.restore();
        if (doors) told(cabin.sentence() + (cabin.ajar ? "!" : ""));
        else if (style == BIG) { int v = nearest(); told(v == 0 ? "" : v <= 2 ? "a" + side() : v <= 5 ? "b" + side() : "c" + side()); }
        if (!doors) keys();
    }

    private String telling, before;
    private float turnAt = 1;
    private int lastNear = 1;
    /** Words that change melt into the new ones. */
    private void told(String now) {
        if (telling == null || waiting || sample) { telling = before = now; turnAt = 1; }
        else if (!now.equals(telling)) { before = telling; telling = now; turnAt = 0; }
        if (turnAt < 1) { turnAt = Math.min(1, turnAt + Math.min(beat, .05f) / .35f); moving = true; }
        veil = turnAt < .5f ? 1 - turnAt * 2 : turnAt * 2 - 1;
        if (veil > .01f) say(turnAt < .5f ? before : telling);
        veil = 1;
    }

    private void say(String t) {
        if (what == DOORS) {
            boolean open = t.endsWith("!");
            if (open) t = t.substring(0, t.length() - 1);
            if (style == BIG) column(225, 340, 360, open ? red() : green(), !open, t, null, 0xFFFFFFFF); else headline(t, open);
            return;
        }
        int v = nearest();
        if (v > 0) lastNear = v;
        c.save();
        c.translate(keysX(), 296);
        c.scale(1.12f, 1.12f);
        if (t.isEmpty()) column(0, 310, 0, green(), true, "Aucun obstacle", null, 0);
        else column(0, 310, 0, 0xFF000000 | Wave.colour(Wave.level(lastNear)), false, t.charAt(0) == 'a' ? "Très proche" : t.charAt(0) == 'b' ? "Proche" : "Obstacle", t.substring(1), lastNear > 5 ? 0xFF0C1A23 : 0xFFFFFFFF);
        c.restore();
    }

    /** One line in the place of the tiles: what is said on the left, what is shown in the middle or on the right. Its edge has the colour of what it says. */
    private void band() {
        float cy = BAND_Y + BAND_H / 2;
        int v = nearest(), edge = what == DOORS ? cabin.ajar ? red() : green() : what == SENSORS ? v == 0 ? green() : near(v) : accent();
        shade(BAND_X, BAND_Y, BAND_X + 298, BAND_Y + BAND_H, new int[]{blend(Ui.neonFace(edge, false, false), Ui.neonFace(edge, true, false)), blend(Ui.neonFace(edge, false, true), Ui.neonFace(edge, true, true))}, null);
        round(BAND_X, BAND_Y, 1280 - 2 * BAND_X, BAND_H, BAND_R);
        p.setShader(null);
        Ui.glowing(c, p, r, BAND_R, edge, veil, 1);
        if (what == CLIMATE) {
            int a = cabin.off() ? 0 : blend(0x80000000, 0x73000000), cl = heat(left), cr = heat(right);
            shade(BAND_X, 0, 360, 0, new int[]{a & 0xFF000000 | cl & 0xFFFFFF, cl & 0xFFFFFF}, null);
            round(BAND_X, BAND_Y, 1280 - 2 * BAND_X, BAND_H, BAND_R);
            shade(1280 - BAND_X, 0, 920, 0, new int[]{a & 0xFF000000 | cr & 0xFFFFFF, cr & 0xFFFFFF}, null);
            round(BAND_X, BAND_Y, 1280 - 2 * BAND_X, BAND_H, BAND_R);
            c.save();
            c.translate(640, cy);
            c.scale(.94f, .94f);
            c.translate(-640, -675);
            air();
            c.restore();
            return;
        }
        path.rewind();
        r.set(BAND_X + 1, BAND_Y + 1, 1279 - BAND_X, BAND_Y + BAND_H - 1);
        path.addRoundRect(r, BAND_R, BAND_R, Path.Direction.CW);
        c.save();
        c.clipPath(path);
        if (what == DOORS) {
            c.translate(980 - 737 * .142f, cy - 410 * .142f);   // whole, with every door open
            c.scale(.142f, .142f);
            car(ajar, Ui.col(Ui.ACCENT));
        } else cars(760, cy, .46f);
        c.restore();
        boolean fine = what == DOORS ? !cabin.ajar : v == 0;
        fill(edge);
        c.drawCircle(108, cy, 34, p);
        if (fine) check(108, cy, 45); else text("!", 108, cy, 47, 800, what == SENSORS && v > 5 ? 0xFF0C1A23 : 0xFFFFFFFF);
        if (what == DOORS) { text(cabin.sentence(), 166, cy, 36, 800, ink(), Paint.Align.LEFT); return; }
        if (fine) text("Aucun obstacle", 166, cy, 36, 800, ink(), Paint.Align.LEFT);
        else { text(closeness(v), 166, cy - 19, 36, 800, ink(), Paint.Align.LEFT); text(side(), 166, cy + 23, 25, 700, soft(), Paint.Align.LEFT); }
        keys();
    }

    private static String closeness(int v) { return v <= 2 ? "Très proche" : v <= 5 ? "Proche" : "Obstacle"; }
    private String side() {
        boolean f = near[0] + near[1] + near[2] + near[3] > 0, b = near[4] + near[5] + near[6] + near[7] > 0;
        return f && b ? "Devant et derrière" : f ? "Devant" : "Derrière";
    }

    /** The whole screen, for the settings. */
    private void picture() {
        c.save();
        c.scale(getWidth() / 1280f, getWidth() / 1280f);
        for (int y = 0; y < 720; y += 632) { shade2(0, y, 0, y + 88, 0xFF0A1C26, 0xFF020507, 0xFFDCE7EE, 0xFFC6D6E0); c.drawRect(0, y, 1280, y + 88, p); fill(accent()); c.drawRect(0, y == 0 ? 85 : 632, 1280, y == 0 ? 88 : 635, p); }
        window();
        c.restore();
    }

    @Override protected void onMeasure(int w, int h) {
        if (!sample) { super.onMeasure(w, h); return; }
        int x = MeasureSpec.getSize(w);
        setMeasuredDimension(x, x * 720 / 1280);
    }

    // ---------------------------------------------------------------- brushes

    private static final int LIT = 0xFF4DD8F5;
    private float veil = 1;                                  // everything painted by fill() and the gradients is that much there

    private static int ink() { return blend(0xFFFFFFFF, 0xFF0C1A23); }
    private static int soft() { return blend(0xFFC9D6DC, 0xFF2C4350); }
    private static int accent() { return Ui.col(Ui.ACCENT); }
    private static int red() { return blend(0xFFFF3048, 0xFFD60029); }
    private static int green() { return blend(0xFF3DDC84, 0xFF008A36); }
    private static int faint() { return blend(0xFF7F909A, 0xFF5D7684); }

    private static int fade(int col, float a) { return Math.round((col >>> 24) * Math.max(0, Math.min(1, a))) << 24 | col & 0xFFFFFF; }

    private static int mix(int a, int b, float k) {
        int o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) o = o << 8 | Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k);
        return o;
    }

    private static int ramp(float[] at, int[] col, float v) {
        for (int i = 1; i < at.length; i++) if (v <= at[i]) return mix(col[i - 1], col[i], Math.max(0, (v - at[i - 1]) / (at[i] - at[i - 1])));
        return col[col.length - 1];
    }

    private static final float[] HEAT = {17.5f, 20, 22, 23, 25.5f, 30}, NEAR = {1, 3, 5, 8, 10};
    private static final int[] HEAT_N = {0xFF1E78FF, 0xFF36A6FF, 0xFF7CCBF0, 0xFFFFB45E, 0xFFFF7A22, 0xFFFF2A35}, HEAT_D = {0xFF0050DC, 0xFF0076D6, 0xFF2C8FC0, 0xFFE07A10, 0xFFE04E00, 0xFFD0001E},
            HEAT_AIR = {0xFF1E78FF, 0xFF36A6FF, 0xFF8AD4F5, 0xFFFFB45E, 0xFFFF7A22, 0xFFFF2A35},
            NEAR_N = {0xFFFF2438, 0xFFFF3A2A, 0xFFFF8A1E, 0xFFFFC23D, 0xFFFFD95A}, NEAR_D = {0xFFD60029, 0xFFE02200, 0xFFF26A00, 0xFFF09A00, 0xFFE8AC00};
    private static int heat(float t) { return blend(ramp(HEAT, HEAT_N, t), ramp(HEAT, HEAT_D, t)); }
    private static int near(float v) { return blend(ramp(NEAR, NEAR_N, v), ramp(NEAR, NEAR_D, v)); }

    private void fill(int col) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(fade(col, veil)); }
    private void line(int col, float w) { p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(fade(col, veil)); }
    private void shade(float x0, float y0, float x1, float y1, int[] col, float[] at) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fade(0xFF000000, veil));
        p.setShader(new LinearGradient(x0, y0, x1, y1, col, at, Shader.TileMode.CLAMP));
    }
    /** What is behind (never what says something): a blue of the first theme, in the hue of the colour chosen. */
    private static int hue(int night, int byDay) { int a = Ui.chosen(); return blend(Ui.tone(night, a), Ui.tone(byDay, a)); }
    private void shade2(float x0, float y0, float x1, float y1, int n0, int n1, int d0, int d1) { shade(x0, y0, x1, y1, new int[]{hue(n0, d0), hue(n1, d1)}, null); }
    private void shade3(float x0, float y0, float x1, float y1, int n0, int n1, int n2, int d0, int d1, int d2) { shade(x0, y0, x1, y1, new int[]{hue(n0, d0), hue(n1, d1), hue(n2, d2)}, null); }
    private void round(float x, float y, float w, float h, float k) { r.set(x, y, x + w, y + h); c.drawRoundRect(r, k, k, p); }

    private void font(float size, int weight) { p.setTypeface(Ui.montserrat(getContext(), weight)); p.setTextSize(size); }
    private float wide(String s, float size, int weight) { font(size, weight); return p.measureText(s); }
    private float text(String s, float x, float y, float size, int weight, int col, Paint.Align al) {
        fill(col);
        font(size, weight);
        p.setTextAlign(al);
        c.drawText(s, x, y + size * .355f, p);
        p.setTextAlign(Paint.Align.LEFT);
        return p.measureText(s);
    }
    private void text(String s, float x, float y, float size, int weight, int col) { text(s, x, y, size, weight, col, Paint.Align.CENTER); }

    private final Map<Integer, Drawable> icons = new HashMap<>();
    private void icon(int res, float x, float y, float size, int col) {
        Drawable d = icons.get(res);
        if (d == null) { icons.put(res, d = getContext().getDrawable(res).mutate()); }
        d.setColorFilter(fade(col, veil), PorterDuff.Mode.SRC_IN);
        int s = Math.round(size);
        d.setBounds(0, 0, s, s);
        c.save();
        c.translate(x - size / 2, y - size / 2);
        d.draw(c);
        c.restore();
    }

    private Bitmap blades;
    private void fanIcon(float x, float y, float size, int col) {
        if (blades == null) {   // turned at every picture: drawn once
            blades = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
            Drawable d = getContext().getDrawable(R.drawable.pop_fan);
            d.setBounds(0, 0, 96, 96);
            d.draw(new Canvas(blades));
        }
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(spin));
        fill(0xFF000000);
        p.setColorFilter(new android.graphics.PorterDuffColorFilter(col, PorterDuff.Mode.SRC_IN));
        r.set(-size / 2, -size / 2, size / 2, size / 2);
        c.drawBitmap(blades, null, r, p);
        p.setColorFilter(null);
        c.restore();
    }

    private void card(float x, float y, float w, float h) {
        fill(hue(0xFF020608, 0xFF7D9DAF));
        round(x, y + 5, w, h, 22);
        shade3(x, y, x, y + h, 0xFF13242F, 0xFF0A141B, 0xFF060D12, 0xFFF6FAFC, 0xFFE6EFF4, 0xFFD3E1E9);
        round(x, y, w, h, 22);
        line(hue(0xFF1F4152, 0xFFA9C5D4), 1.5f);
        round(x + .75f, y + .75f, w - 1.5f, h - 1.5f, 22);
        fill(blend(0x59FFFFFF, 0xFFFFFFFF));
        c.drawRect(x + 22, y, x + w - 22, y + 2, p);
    }


    // ---------------------------------------------------------------- air conditioning

    private static final int[] RES = {R.drawable.pop_cabin_n, R.drawable.pop_cabin_d, R.drawable.pop_wheel_n, R.drawable.pop_wheel_d};
    private static final java.lang.ref.SoftReference<?>[] KEPT = new java.lang.ref.SoftReference<?>[4];
    private final Bitmap[] held = new Bitmap[4];

    /** Read from the disk ahead of time, on any thread: 0.1 s and more at the first opening otherwise. */
    static void warm(Context x) {
        int d = Ui.light < .5f ? 0 : 1;
        for (int i = d; i < 4; i += 2) if (KEPT[i] == null || KEPT[i].get() == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            KEPT[i] = new java.lang.ref.SoftReference<>(BitmapFactory.decodeResource(x.getResources(), RES[i], o));
        }
    }

    /** The dashboard is behind the air, the steering wheel in front. Decoded once, given back when memory is short. */
    private Bitmap image(int i) {
        if (held[i] != null) return held[i];
        Bitmap b = KEPT[i] == null ? null : (Bitmap) KEPT[i].get();
        if (b == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            if (sample) o.inSampleSize = 2;
            b = BitmapFactory.decodeResource(getResources(), RES[i], o);
            if (!sample) KEPT[i] = new java.lang.ref.SoftReference<>(b);
        }
        return held[i] = b;
    }

    private void dashboard() {
        if (!staged) { if (sample && cabin3d() && shot(getContext()) != null) { r.set(0, 88, 1280, 632); p.setShader(null); p.setAlpha(255); c.drawBitmap(shot, null, r, p); } else cabin2d(); }
        sign(0, 46, 370, cabin.screen, true, R.drawable.pop_to_glass, 42);
        sign(1, 46, 444, cabin.chest, true, R.drawable.pop_to_chest, 42);
        sign(2, 46, 518, cabin.feet, true, R.drawable.pop_to_feet, 42);
        sign(3, 1234, 370, cabin.recycle, true, R.drawable.pop_recycle, 44);
        sign(4, 1234, 444, cabin.front, true, R.drawable.pop_front, 40);
        sign(5, 1234, 518, cabin.rear, true, R.drawable.pop_rear, 40);
        bar();
        float cy = 677, sy = 668;
        degrees(cabin.left, left, 40, cy, 72, false);
        degrees(cabin.right, right, 1240, cy, 72, true);
        seat(290, cy - 6, warmLeft, 48, false);
        seat(990, cy - 6, warmRight, 48, true);
        cooling(422, sy, 24);
        word(6, "AUTO", 858, sy, cabin.auto, 22);   // no SYNC: the box of the car never says it
        fanIcon(552, cy, 46, cabin.fan > 0 ? ink() : faint());
        bars(588, cy, 180, 50, 7);
    }

    private static Bitmap shot;
    private static boolean shooting;
    private static final java.util.Set<Popup> SHOTS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    /** One picture of the cabin in 3D, for the settings; null until it is read, or for ever without the pictures. */
    private Bitmap shot(Context x) {
        if (shot != null) return shot;
        SHOTS.add(this);
        if (!shooting) {
            shooting = true;
            Context app = x.getApplicationContext();
            new Thread(() -> {
                Bitmap b = null;
                try { Pack k = Pack.open(app, "clim"); if (k != null) b = k.decode("_preview", null); } catch (Exception | OutOfMemoryError ignored) { }
                Bitmap got = b;
                Ui.UI.post(() -> { shooting = got != null; shot = got; if (got != null) for (Popup v : SHOTS) if (v != null) v.invalidate(); });
            }).start();
        }
        return null;
    }

    /** The drawn cabin of before. */
    private void cabin2d() {
        int d = Ui.light < .5f ? 0 : 1;
        int cl = ramp(HEAT, HEAT_AIR, left), cr = ramp(HEAT, HEAT_AIR, right);
        c.save();
        c.translate(0, 88);
        fill(0xFF000000);
        r.set(0, 0, 1280, 544);
        c.drawBitmap(image(d), null, r, p);
        boolean[] lamps = {cabin.seatLeft > 0, cabin.screen, cabin.chest, cabin.feet, cabin.recycle, cabin.seatRight > 0};   // of the car's own panel
        for (int i = 0; i < 6; i++) { fill(lamps[i] ? 0xFFFFB020 : 0x29FFFFFF); int x = Math.round(594.2f + i * 18.333f) - 4; c.drawRect(x, 376, x + 8, 378, p); }
        float glass = Math.max(screen, front);
        verts = colours = joints = 0;
        flow(326, 84, 632, 73, 230, -14, 636, -14, cl, glass, 1, 0);
        flow(648, 73, 954, 84, 644, -14, 1050, -14, cr, glass, 2, 0);
        flow(150, 356, 520, 366, 110, 556, 540, 556, cl, feet, 3, 0);
        flow(760, 366, 1130, 356, 740, 556, 1186, 556, cr, feet, 4, 0);
        flow(108, 148, 204, 148, 40, 540, 262, 540, cl, chest, 5, -10);
        flow(540, 142, 624, 142, 332, 540, 556, 540, cl, chest, 6, -14);
        flow(656, 142, 740, 142, 724, 540, 948, 540, cr, chest, 7, 14);
        flow(1076, 148, 1172, 148, 1018, 540, 1240, 540, cr, chest, 8, 10);
        if (joints > 0) {
            fill(0xFFFFFFFF);
            p.setAntiAlias(false);
            c.save();
            c.clipRect(0, 0, 1280, 544);
            c.drawVertices(Canvas.VertexMode.TRIANGLES, verts, xy, 0, null, 0, tint, 0, joint, 0, joints, p);
            c.restore();
            p.setAntiAlias(true);
        }
        fill(0xD9000000);   // the air does not dirty the screen of the car
        float k = image(d).getWidth() / 1280f;
        r.set(527, 217, 753, 344);
        c.drawBitmap(image(d), new Rect(Math.round(527 * k), Math.round(217 * k), Math.round(753 * k), Math.round(344 * k)), r, p);
        r.set(0, 0, 1280, 544);
        c.drawBitmap(image(d + 2), null, r, p);
        c.restore();
    }

    /** Exactly the bottom bar. */
    private void strip() {
        bar();
        int cl = heat(left), cr = heat(right), a = cabin.off() ? 0 : blend(0xD9000000, 0xA6000000);
        shade(0, 0, 340, 0, new int[]{a & 0xFF000000 | cl & 0xFFFFFF, cl & 0xFFFFFF}, null);
        c.drawRect(0, 632, 340, 720, p);
        shade(1280, 0, 940, 0, new int[]{a & 0xFF000000 | cr & 0xFFFFFF, cr & 0xFFFFFF}, null);
        c.drawRect(940, 632, 1280, 720, p);
        edge();
        air();
    }

    /** Its figures and its signs, around y = 675. */
    private void air() {
        float cy = 677, sy = 668;
        degrees(cabin.left, left, 36, cy, 62, false);
        degrees(cabin.right, right, 1244, cy, 62, true);
        seat(222, cy - 6, warmLeft, 44, false);
        seat(1050, cy - 6, warmRight, 44, true);
        sign(0, 292, sy, cabin.screen, false, R.drawable.pop_to_glass, 40);
        sign(1, 350, sy, cabin.chest, false, R.drawable.pop_to_chest, 40);
        sign(2, 408, sy, cabin.feet, false, R.drawable.pop_to_feet, 40);
        fanIcon(478, cy, 42, cabin.fan > 0 ? ink() : faint());
        bars(508, cy, 112, 44, 5);
        word(6, "AUTO", 668, sy, cabin.auto, 19);
        cooling(747, sy, 22);
        sign(3, 826, sy, cabin.recycle, false, R.drawable.pop_recycle, 40);
        sign(4, 904, sy, cabin.front, false, R.drawable.pop_front, 34);
        sign(5, 983, sy, cabin.rear, false, R.drawable.pop_rear, 34);
    }

    private void bar() {
        shade2(0, 632, 0, 720, 0xFF0A1C26, 0xFF020507, 0xFFDCE7EE, 0xFFC6D6E0);
        c.drawRect(0, 632, 1280, 720, p);
        edge();
    }

    private void edge() {
        shade(0, 0, 1280, 0, new int[]{cabin.off() ? accent() : heat(left), accent(), accent(), cabin.off() ? accent() : heat(right)}, new float[]{0, .3f, .7f, 1});
        c.drawRect(0, 632, 1280, 635, p);
    }


    /** Small light under a sign, as on the keys of the car: these are not buttons. dark: over the picture of the dashboard, dark in both modes. */
    private int lamp(int n, float x, float y, boolean on, boolean dark) {
        float k = lamps[n] = go(lamps[n], on ? 1 : 0, 11, beat), w = 26 * k;
        fill(dark ? 0x29FFFFFF : hue(0xFF23343E, 0xFFB4C8D4));
        round(x - 13, y + 27, 26, 4, 2);
        if (k > .02f) { fill(fade(dark ? LIT : accent(), Math.min(1, k * 1.5f))); round(x - w / 2, y + 27, w, 4, 2); }   // opens from its middle
        return Board.mixed(dark ? 0x6BFFFFFF : faint(), dark ? 0xFFFFFFFF : ink(), k);
    }

    private void sign(int n, float x, float y, boolean on, boolean dark, int res, float size) {
        int col = lamp(n, x, y, on, dark);
        boolean air = res == R.drawable.pop_to_glass || res == R.drawable.pop_to_chest || res == R.drawable.pop_to_feet;
        if (air) icon(R.drawable.pop_man, x, y, size, col);
        icon(res, x, y, size, air ? Board.mixed(dark ? 0x6BFFFFFF : faint(), dark ? LIT : blend(LIT, 0xFF0074B8), lamps[n]) : col);
    }

    private void word(int n, String s, float x, float y, boolean on, float size) { text(s, x, y, size, 800, lamp(n, x, y, on, false)); }

    private void cooling(float x, float y, float s) {
        int col = lamp(8, x, y, cabin.ac, false);
        if (!cabin.max) { text("A/C", x, y, s, 800, col); return; }
        text("A/C", x, y - s * .4f, s * .8f, 800, col);
        text("MAX", x, y + s * .42f, s * .66f, 800, col);
    }

    /** 22,5° with a smaller decimal, as Volkswagen writes it. said: what the car says; t: where the figure is on its way there: only the digits that change roll. */
    private void degrees(float said, float t, float x, float y, float size, boolean toRight) {
        if (cabin.off()) return;   // as in the car
        String w = said == Cabin.LO ? "LO" : said == Cabin.HI ? "HI" : Float.isNaN(said) ? "--" : null;
        if (w != null) { text(w, x, y, size, 700, ink(), toRight ? Paint.Align.RIGHT : Paint.Align.LEFT); return; }
        float end = aim(said) * 2, at = Math.max(32, Math.min(64, t * 2 + Math.round(end) - end));   // in half degrees
        int low = (int) (at + .002f);
        float u = Math.max(0, at - low), h = size * .5f;
        u = u * u * (3 - 2 * u);
        String a = half(low), b = half(low + 1);
        float[] xa = cells(a, size), xb = cells(b, size);
        float ga = toRight ? x - xa[4] - size * .255f : x, gb = toRight ? x - xb[4] - size * .255f : x, in = (float) Math.sin(u * Math.PI / 2);
        in *= in;
        p.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < 4; i++) {
            float s = i < 2 ? size : size * .56f, xo = ga + xa[i], xn = gb + xb[i];
            font(s, 700);
            boolean same = a.charAt(i) == b.charAt(i);
            fill(same ? ink() : fade(ink(), 1 - in));
            c.drawText(a, i, i + 1, same ? xo + (xn - xo) * u : xo, y + size * .355f + (same ? 0 : -h * u * s / size), p);
            if (same || in < .004f) continue;
            fill(fade(ink(), in));
            c.drawText(b, i, i + 1, xn, y + size * .355f + h * (1 - u) * s / size, p);
        }
        line(ink(), size * .055f);
        c.drawCircle(ga + xa[4] + (gb + xb[4] - ga - xa[4]) * u + size * .15f, y - size * .25f, size * .085f, p);
    }

    private static String half(int n) { return n / 2 + (n % 2 > 0 ? ",5" : ",0"); }

    /** Where each of the four signs starts, then where they end. */
    private float[] cells(String s, float size) {
        float[] q = new float[5];
        for (int i = 0; i < 4; i++) q[i + 1] = q[i] + wide(s.substring(i, i + 1), i < 2 ? size : size * .56f, 700);
        return q;
    }

    private void bars(float x, float y, float w, float h, float gap) {
        float bw = (w - gap * 6) / 7;
        for (int i = 0; i < 7; i++) {
            float k = Math.max(0, Math.min(1, fan - i)), hh = h * (.42f + .58f * i / 6);
            fill(hue(0xFF26363F, 0xFFB3C7D3));
            round(x + i * (bw + gap), y + h / 2 - hh, bw, hh, 3);
            if (k > .01f) { fill(fade(accent(), k)); round(x + i * (bw + gap), y + h / 2 - hh, bw, hh, 3); }
        }
    }

    private void seat(float x, float y, float v, float size, boolean flip) {
        int warm = blend(0xFFFF7A22, 0xFFE04E00);
        float on = Math.min(1, v);
        c.save();
        if (flip) c.scale(-1, 1, x, y);
        icon(R.drawable.pop_seat, x, y, size, Board.mixed(faint(), ink(), on));
        icon(R.drawable.pop_heat, x, y, size, Board.mixed(faint(), warm, on));
        c.restore();
        for (int i = 0; i < 3; i++) { fill(Board.mixed(hue(0xFF2A3A44, 0xFFAFC3CF), warm, Math.max(0, Math.min(1, v - i)))); round(x - 19 + i * 14, y + size / 2 + 2, 10, 5, 2.5f); }
    }

    // The air: coloured sheets and thin lines that move, all in one list of triangles. Hundreds of separate shapes would be too slow for the unit.
    private static final int ACROSS = 14, ALONG = 10, BITS = 6;
    private final float[] xy = new float[2 * 5200];
    private final int[] tint = new int[5200];                // one a point
    private final short[] joint = new short[18000];
    private int verts, colours, joints;

    private void point(float x, float y, int col) { xy[verts++] = x; xy[verts++] = y; tint[colours++] = col; }
    private void tri(int a, int b, int d) { joint[joints++] = (short) a; joint[joints++] = (short) b; joint[joints++] = (short) d; }

    private static float between(float t, float t0, float v0, float t1, float v1) { return v0 + (v1 - v0) * (t - t0) / (t1 - t0); }

    /** From the vent (ax0,ay0 – ax1,ay1) to where the air goes. */
    private void flow(float ax0, float ay0, float ax1, float ay1, float bx0, float by0, float bx1, float by1, int col, float k, int seed, float bow) {
        k *= Math.min(1, fan / 1.2f);
        if (k < .01f) return;
        float force = .5f + .5f * fan / 7;
        int first = verts / 2;
        for (int j = 0; j <= ALONG; j++) for (int i = 0; i <= ACROSS; i++) {
            float t = j / (float) ALONG, q = i / (float) ACROSS;
            float out = Math.max(0, Math.min(1, (air * 1.4f - t) / .4f)), g = t < .35f ? between(t, 0, .95f, .35f, .62f) : between(t, .35f, .62f, 1, 0), one = (float) Math.pow(Math.sin(q * Math.PI), .8) * .16f * force * g * k * out;
            point(flowX(q, t, ax0, ax1, bx0, bx1, seed, bow), flowY(q, t, ay0, ay1, by0, by1), fade(col, 1 - (float) Math.pow(1 - Math.max(0, Math.min(1, one)), 6)));
            if (i == ACROSS || j == ALONG) continue;
            int n = first + j * (ACROSS + 1) + i, m = n + ACROSS + 1;
            tri(n, n + 1, m);
            tri(n + 1, m + 1, m);
        }
        float length = Math.abs((by0 + by1 - ay0 - ay1) / 2), run = (blow + seed * 53) / length;
        for (int i = 0; i < 6; i++) {
            float q = .14f + i * .144f, s = (run + i * i * 37 / length) % .75f - .75f;
            for (; s < 1; s += .75f) {
                float t0 = Math.max(0, s), t1 = Math.min(1, s + .2f);
                if (t1 - t0 < .005f) continue;
                int from = verts / 2;
                for (int j = 0; j <= BITS; j++) {
                    float t = t0 + (t1 - t0) * j / BITS, x = flowX(q, t, ax0, ax1, bx0, bx1, seed, bow), y = flowY(q, t, ay0, ay1, by0, by1);
                    float dx = flowX(q, t + .02f, ax0, ax1, bx0, bx1, seed, bow) - x, dy = flowY(q, t + .02f, ay0, ay1, by0, by1) - y, l = Math.max(.01f, (float) Math.hypot(dx, dy)) / 1.8f;
                    float a = t < .18f ? between(t, 0, 0, .18f, .75f) : t < .6f ? between(t, .18f, .75f, .6f, .3f) : between(t, .6f, .3f, 1, 0);
                    a *= Math.max(0, Math.min(1, (air * 1.4f - t) / .4f));
                    point(x - dy / l, y + dx / l, 0xFFFFFF);   // soft on both sides
                    point(x, y, fade(0xFFFFFFFF, a * k));
                    point(x + dy / l, y - dx / l, 0xFFFFFF);
                    if (j == BITS) continue;
                    int n = from + j * 3;
                    tri(n, n + 1, n + 3); tri(n + 1, n + 4, n + 3);
                    tri(n + 1, n + 2, n + 4); tri(n + 2, n + 5, n + 4);
                }
            }
        }
    }

    private float flowX(float q, float t, float a0, float a1, float b0, float b1, int seed, float bow) {
        float x0 = a0 + (a1 - a0) * q, x1 = b0 + (b1 - b0) * q, e = t * t * (3 - 2 * t) * .55f + t * .45f;
        return x0 + (x1 - x0) * e + bow * (float) Math.sin(t * Math.PI) + (float) Math.sin(clock * 1.7f + seed + q * 5 + t * 4) * 5 * t;
    }
    private static float flowY(float q, float t, float a0, float a1, float b0, float b1) { float y0 = a0 + (a1 - a0) * q; return y0 + (b0 + (b1 - b0) * q - y0) * t; }

    // ---------------------------------------------------------------- the car, on its real photo (1492 x 842 once doubled, nose to the left)

    private static final Path DOOR1 = new Path(), DOOR2 = new Path(), DECK = new Path();
    static {
        curves(DOOR1, 438, 546, 480, 508, 560, 462, 640, 441, 690, 429, 740, 425, 776, 426); DOOR1.lineTo(770, 673); DOOR1.lineTo(446, 674); DOOR1.cubicTo(436, 640, 430, 590, 438, 546); DOOR1.close();
        curves(DOOR2, 776, 426, 880, 424, 980, 436, 1052, 458, 1096, 473, 1120, 490, 1125, 506, 1118, 548, 1090, 590, 1050, 612, 1028, 628, 1014, 648, 1006, 672); DOOR2.lineTo(770, 673); DOOR2.close();
        DECK.moveTo(1300, 188); DECK.lineTo(1366, 196); DECK.cubicTo(1408, 216, 1432, 262, 1437, 330); DECK.cubicTo(1432, 410, 1412, 456, 1396, 490); DECK.lineTo(1290, 486);
        DECK.cubicTo(1330, 440, 1358, 380, 1360, 320); DECK.cubicTo(1356, 262, 1332, 214, 1300, 188); DECK.close();
    }
    private static void curves(Path q, float... v) { q.moveTo(v[0], v[1]); for (int i = 2; i < v.length; i += 6) q.cubicTo(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5]); }

    private static Bitmap top;
    /** The car seen from above, ahead of time: a door may be open when the launcher starts. */
    static synchronized void load(Context x) {
        if (top != null) return;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        top = BitmapFactory.decodeResource(x.getResources(), R.drawable.mo_top, o);
    }

    private void photo() {
        if (top == null) load(getContext());
        fill(0xFF000000);
        c.save();
        c.translate(1492, 0);
        c.scale(-1, 1);
        r.set(0, 0, 1492, 842);
        c.drawBitmap(top, null, r, p);
        c.restore();
    }

    private void transform(float a, float b, float d, float e, float x, float y) {   // columns, as in the mockup
        Matrix m = new Matrix();
        m.setValues(new float[]{a, d, x, b, e, y, 0, 0, 1});
        c.concat(m);
    }

    private void quad(float... v) { path.rewind(); path.moveTo(v[0], v[1]); for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]); path.close(); }

    /** Outline of something open: soft light in its colour, the line itself, a clear thread in its middle. */
    private void neon(Path d, int col, float w) {
        for (float[] h : new float[][]{{46, .07f}, {32, .10f}, {20, .16f}, {9, .28f}}) {
            line(fade(col, h[1] * blend(255, 150) / 255), w + h[0]);
            c.drawPath(d, p);
        }
        line(col, w);
        c.drawPath(d, p);
        line(0xCCFFFFFF, w * .3f);
        c.drawPath(d, p);
    }

    private void car(float[] open, int col) {
        c.save();   // its shadow
        c.translate(737, 640);
        c.scale(1, .16f);
        float a = blend(204, 97);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fade(0xFF000000, veil));
        p.setShader(new RadialGradient(0, 0, 760, new int[]{(int) a << 24, (int) (a * .75f) << 24, 0}, new float[]{.395f, .818f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(-780, -780, 780, 780, p);
        c.restore();
        // far side: the top of the open door shows behind the car
        for (int i = 1; i <= 3; i += 2) {
            float k = open[i];
            if (k < .02f) continue;
            float x = i == 1 ? 438 : 776, len = i == 1 ? 330 : 300, t = k * .95f, dx = len * (float) Math.cos(t), dy = -len * (float) Math.sin(t) * .71f, b = 325, q = 95;
            quad(x, b, x + dx, b + dy, x + dx, b + dy - q, x, b - q);
            shade(x, 0, x + dx, 0, new int[]{0xFF5A483B, 0xFF2A211B}, null);
            c.drawPath(path, p);
            neon(path, col, 9);
            quad(x, b - q, x + dx, b + dy - q, x + dx - 30, b + dy - q - 74, x + 90 * (float) Math.cos(t), b - q - 50 - 50 * (float) Math.sin(t));
            fill(0x8C5A8296);
            c.drawPath(path, p);
            neon(path, col, 9);
        }
        photo();
        if (open[4] > .02f) {
            float k = open[4], t = k * 1.15f, co = (float) Math.cos(t), si = (float) Math.sin(t) * .95f;
            veil = Math.min(1, 3 * k);
            fill(0xFF050607);
            c.drawPath(DECK, p);
            neon(DECK, col, 9);
            veil = 1;
            c.save();
            transform(co, -si, 0, 1, 1300 * (1 - co), 1300 * si);
            c.save();
            c.clipPath(DECK);
            photo();
            fill(fade(col, .3f * k));
            c.drawPath(DECK, p);
            c.restore();
            neon(DECK, col, 9);
            c.restore();
        }
        // near side: the door of the photo turns on its hinge
        for (int i = 2; i >= 0; i -= 2) {
            float k = open[i];
            if (k < .02f) continue;
            Path d = i == 0 ? DOOR1 : DOOR2;
            float x = i == 0 ? 440 : 772, t = k * .82f, co = (float) Math.cos(t), si = (float) Math.sin(t) * .71f;
            veil = Math.min(1, 3 * k);
            shade(0, 430, 0, 670, new int[]{0xFF15191B, 0xFF030404}, null);
            c.drawPath(d, p);
            c.save();
            c.clipPath(d);
            c.translate(x + 150, 0);
            fill(0xFF4A3528);
            round(-20, 500, 150, 120, 34);
            fill(0xFF5C4333);
            round(70, 430, 64, 170, 26);
            fill(fade(col, .22f));
            c.drawRect(-400, 380, 400, 700, p);
            c.restore();
            neon(d, col, 6);
            veil = 1;
            c.save();
            transform(co, si, 0, 1, x * (1 - co), -x * si);
            c.save();
            c.clipPath(d);
            photo();
            fill(fade(col, .34f * k));
            c.drawPath(d, p);
            c.restore();
            neon(d, col, 10);
            c.restore();
        }
    }

    // ---------------------------------------------------------------- doors

    private void doorsBig() {
        column(225, 340, 360, cabin.ajar ? red() : green(), !cabin.ajar, cabin.sentence(), null, 0xFFFFFFFF);
        c.save();
        c.translate(832 - 737 * .505f, 138 + 34 * .505f);
        c.scale(.505f, .505f);
        car(ajar, Ui.col(Ui.ACCENT));
        c.restore();
    }

    /** Sentence and car centred on the same line. */
    private void doorsSmall() {
        float s = .43f;
        c.save();
        c.translate(640 - 737 * s, 204 + 34 * s);
        c.scale(s, s);
        car(ajar, Ui.col(Ui.ACCENT));
        c.restore();
        headline(cabin.sentence(), cabin.ajar);
    }

    private void headline(String t, boolean open) {
        float size = 28, cy = 166, k = size * .62f;
        float x = 640 - (k * 2 + size * .5f + wide(t, size, 800)) / 2;
        fill(open ? red() : green());
        c.drawCircle(x + k, cy, k, p);
        if (open) text("!", x + k, cy, k * 1.4f, 800, 0xFFFFFFFF); else check(x + k, cy, k * 1.35f);
        text(t, x + k * 2 + size * .5f, cy, size, 800, ink(), Paint.Align.LEFT);
    }

    private void check(float x, float y, float size) {
        float u = size / 24;
        path.rewind();
        path.moveTo(x - 7 * u, y + .5f * u); path.lineTo(x - 2 * u, y + 5.5f * u); path.lineTo(x + 7 * u, y - 4.5f * u);
        line(0xFFFFFFFF, 3 * u);
        c.drawPath(path, p);
    }

    private List<String> wrap(String t, float w, float size, int weight) {
        List<String> o = new ArrayList<>();
        font(size, weight);
        String now = "";
        for (String m : t.split(" ")) {
            String n = now.isEmpty() ? m : now + " " + m;
            if (!now.isEmpty() && p.measureText(n) > w) { o.add(now); now = m; } else now = n;
        }
        o.add(now);
        return o;
    }

    /** Symbol, sentence, detail, centred together in the column on the left. */
    private void column(float x, float w, float cy, int col, boolean fine, String big, String small, int mark) {
        List<String> l = wrap(big, w, 38, 800), m = small == null ? new ArrayList<>() : wrap(small, w, 27, 700);
        float y = cy - (102 + l.size() * 46 + (m.isEmpty() ? 0 : 10 + m.size() * 34)) / 2f;
        fill(col);
        c.drawCircle(x, y + 38, 38, p);
        if (fine) check(x, y + 38, 50); else text("!", x, y + 38, 52, 800, mark);
        y += 102;
        for (String t : l) { text(t, x, y + 23, 38, 800, ink()); y += 46; }
        y += 10;
        for (String t : m) { text(t, x, y + 17, 27, 700, ink()); y += 34; }
    }

    // ---------------------------------------------------------------- parking sensors

    private static final int[] CUT = {6, 49, 90, 131, 174};
    private static final float[] SHUT = new float[5];

    /** One mark, in centimetres around the middle of the car, seen at an angle. */
    private void mark(int end, int i, float d0, float d1) {
        double a = Math.toRadians(CUT[i] + 1.2), b = Math.toRadians(CUT[i + 1] - 1.2);
        path.rewind();
        for (int k = 0; k <= 33; k++) {
            boolean back = k > 16;
            double t = a + (b - a) * (back ? 33 - k : k) / 16, d = back ? d0 : d1;
            float x = (float) (end * (170 + (72 + d) * Math.sin(t))), y = (float) ((98 + d * .74) * Math.cos(t) * .74);
            if (k == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
    }

    /** cy: the car itself, mirror to wheels, stands 2.5 u higher than this. */
    private void cars(float cx, float cy, float u) {
        c.save();
        c.translate(cx, cy);
        c.scale(u, u);
        int none = Ui.alarming(Ui.chosen()) ? blend(0xFF303236, 0xFFC2C6CA) : hue(0xFF22353F, 0xFFB5C9D5);   // grey rather than a dark red or orange: those are distances here
        for (int end = -1; end <= 1; end += 2) for (int i = 0; i < 4; i++) {
            int n = i == 0 || i == 3 ? 6 : end < 0 ? 8 : 11, q = end < 0 ? i : 4 + i, v = near[q];
            float dd = 110f / n, beat = v <= 1 || sample || Math.sin(pulse[q]) >= 0 ? 1 : .44f, cur = Math.min(n - 1, (far[q] - 1) * n / 10);
            for (int k = 0; k < n; k++) {
                mark(end, i, 12 + k * dd, 12 + (k + 1) * dd - 2.4f);
                fill(none);
                c.drawPath(path, p);
                float z = k - cur, lit = z <= -1 ? 0 : z <= 0 ? (1 + z) * beat : z < 1 ? beat * (1 - z) + .46f * z : Math.max(.12f, .46f - (z - 1) * .09f);   // between two marks, both are partly lit
                if (lit * there[q] < .01f) continue;
                fill(fade(near(far[q]), lit * there[q]));
                c.drawPath(path, p);
            }
        }
        c.scale(1 / 3f, 1 / 3f);   // three dots of the photo to a centimetre
        c.translate(-737, -418);
        car(SHUT, red());
        c.restore();
    }

    private void nearText() {
        int v = nearest();
        c.save();
        c.translate(keysX(), 296);   // a little larger than for the doors; with the keys below, centred between the two bars
        c.scale(1.12f, 1.12f);
        if (v == 0) column(0, 310, 0, green(), true, "Aucun obstacle", null, 0);
        else column(0, 310, 0, near(v), false, closeness(v), side(), v > 5 ? 0xFF0C1A23 : 0xFFFFFFFF);
        c.restore();
    }

    /** Close and sound. */
    private void keys() {
        float apart = style == BIG ? 66 : 52, e = style == BIG ? 36 : 30;
        neon(keysX() - apart, keysY(), e, true);
        neon(keysX() + apart, keysY(), e, false);
    }

    private void glow(float x, float y, float r0, float r1, int col, float in, float out) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fade(0xFF000000, veil));
        float k = r0 / r1;
        p.setShader(new RadialGradient(x, y, r1, new int[]{fade(col, 0), fade(col, 0), fade(col, in), fade(col, out), fade(col, out * .36f), fade(col, 0)}, new float[]{0, k * .55f, k, k, k + (1 - k) * .4f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r1, p);
        p.setShader(null);
    }

    /** Round key with a soft neon edge (_maquette v20, glow lowered by the owner: nothing that draws the eye from the obstacle). */
    private void neon(float x, float y, float e, boolean close) {
        boolean on = close || cabin.sound(), down = pressed == (close ? 1 : 2);
        int[] calm = Ui.calm(Ui.chosen());   // never red while the sound is on
        int col = on ? blend(calm[0], calm[1]) : red();
        float breath = sample ? 1 : .92f + .08f * (float) Math.sin(clock * 1.8f), t = close || sample ? 1 : (SystemClock.elapsedRealtime() - hitAt) / 550f;
        if (down) e *= .94f;
        if (t < 1) { line(fade(col, .5f * (1 - t)), .5f + 2.5f * (1 - t)); c.drawCircle(x, y, e + 22 * t, p); moving = true; }
        shade2(0, y - e, 0, y + e, 0xFF12262B, 0xFF060D11, 0xFFFFFFFF, 0xFFE3EEF2);
        c.drawCircle(x, y, e, p);
        glow(x, y, e, e + 22, col, (.10f + .08f * nightly()) * breath, (.20f + .14f * nightly()) * breath);
        line(col, 2.6f);
        c.drawCircle(x, y, e, p);
        float s = e * .236f;
        if (close) { line(col, 3.4f); c.drawLine(x - s, y - s, x + s, y + s, p); c.drawLine(x + s, y - s, x - s, y + s, p); }
        else icon(on ? R.drawable.ms_volume_up_f : R.drawable.ms_volume_off_f, x, y, e * .97f, col);
    }
    private static float nightly() { return (blend(0xFF000000, 0xFFFFFFFF) & 255) < 128 ? 1 : 0; }

    // ---------------------------------------------------------------- volume

    private void horn(float x, float y, float k, int col, boolean off, float loud) {
        c.save();
        c.translate(x, y);
        c.scale(k, k);
        quad(-2, -7, 7, -15, 7, 15, -2, 7, -10, 7, -10, -7);
        fill(col);
        c.drawPath(path, p);
        line(col, 4);
        if (off) { c.drawLine(13, -6, 25, 6, p); c.drawLine(25, -6, 13, 6, p); }
        else for (int q = 9; q <= 17; q += 8) if (loud > (q == 9 ? .01f : .4f)) c.drawArc(11 - q, -q, 11 + q, q, -42, 84, false, p);
        c.restore();
    }

    private void key(float x, float y, boolean plus) {
        fill(hue(0xFF1D313C, 0xFFFFFFFF));
        c.drawCircle(x, y, 32, p);
        line(ink(), 5);
        c.drawLine(x - 11, y, x + 11, y, p);
        if (plus) c.drawLine(x, y - 11, x, y + 11, p);
    }

    /** Dark station colours cannot be seen on the dark card, nor the pale ones on the light one. */
    private static int seen(int col) {
        int m = Math.max(col >> 16 & 255, Math.max(col >> 8 & 255, col & 255));
        int night = m < 200 ? Ui.scale(col, 200f / Math.max(1, m)) : col, day = m > 200 ? Ui.scale(col, 200f / m) : col;
        return blend(night | 0xFF000000, day | 0xFF000000);
    }

    private void volume() {
        card(260, 54, 760, 156);
        float cx = 360, cy = 132, k = muted || levels == 0 ? 0 : Math.max(0, Math.min(1, sound0 / levels));
        r.set(cx - 54, cy - 54, cx + 54, cy + 54);
        line(hue(0xFF22323B, 0xFFB3C7D3), 12);
        c.drawArc(r, 135, 270, false, p);
        if (k > 0) { line(seen(colour), 12); r.set(cx - 54, cy - 54, cx + 54, cy + 54); c.drawArc(r, 135, 270 * k, false, p); }
        text(muted ? "–" : String.valueOf(Math.round(sound0)), cx, cy, 46, 800, ink());
        float x = 452;
        if (logo != null) {
            int w = logo.getIntrinsicWidth(), h = logo.getIntrinsicHeight();
            float s = w <= 0 || h <= 0 ? 0 : Math.min(110f / w, 78f / h), lw = s == 0 ? 78 : w * s, lh = s == 0 ? 78 : h * s;
            if (logoTint != 0) logo.setColorFilter(Ui.col(logoTint), PorterDuff.Mode.SRC_IN);
            logo.setBounds(Math.round(x), Math.round(cy - lh / 2), Math.round(x + lw), Math.round(cy + lh / 2));
            path.rewind();
            r.set(logo.getBounds());
            path.addRoundRect(r, 12, 12, Path.Direction.CW);
            c.save();
            c.clipPath(path);
            logo.draw(c);
            c.restore();
            x += lw + 22;
        }
        float room = 728 - x;
        String t = sound == null ? "Volume" : sound, sub = muted ? "Son coupé" : under != null ? under : sound == null ? null : "Volume";
        float size = 32;
        while (size > 22 && wide(t, size, 800) > room) size--;
        android.text.StaticLayout two = null;
        if (wide(t, size, 800) > room) {   // a long title: two lines
            fill(ink());
            font(21, 800);
            two = android.text.StaticLayout.Builder.obtain(t, 0, t.length(), new android.text.TextPaint(p), Math.round(room)).setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build();
        }
        float high = two == null ? 0 : two.getHeight();
        if (two != null) { c.save(); c.translate(x, cy - (high + (sub == null ? 0 : 27)) / 2); two.draw(c); c.restore(); }
        else text(t, x, sub == null ? cy : cy - 16, size, 800, ink(), Paint.Align.LEFT);
        if (sub != null) {
            font(two == null ? 21 : 19, 600);
            sub = TextUtils.ellipsize(sub, new android.text.TextPaint(p), room, TextUtils.TruncateAt.END).toString();
            text(sub, x, two == null ? cy + 20 : cy + high / 2 + 3, two == null ? 21 : 19, 600, soft(), Paint.Align.LEFT);
        }
        horn(760, cy, 1.4f, ink(), muted, k);
        if (waiting) card(260, 54, 760, 156);   // what waits is an empty card: shown before it is drawn anew, it would say the last level. The rest is drawn below it once, to be quick later
        key(864, cy, false);
        key(954, cy, true);
    }
}
