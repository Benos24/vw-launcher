package ma.passat.mib;

import android.content.Context;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/** What the screen says once the key is off, as on the recent Volkswagens (words read on a photo of one): the car, goodbye, nothing forgotten. Mockup m_aurevoir. */
final class Goodbye extends Board {
    static final int TILES = 0, CENTRED = 1, OFF = 2;        // preference "bye"
    private static final String TITLE = "Au revoir, Amine", ALL = "Rien oublié\u00A0?   Tél. mobile\u00A0?   Tout le monde descendu\u00A0?";

    static int look(Context x) { int v = Apps.prefs(x).getInt("bye", TILES); return v < TILES || v > OFF ? TILES : v; }

    private final Tw tw;                                     // null: made-up figures, for the settings
    private final int look;
    private final boolean high;                              // over an app: the whole screen, else between the two bars
    private final Drawable car;
    private boolean phone;                                   // seen on CarPlay since this page is there: it does not go back to « non détecté » while the link closes
    java.util.function.BooleanSupplier linked;               // what the home screen knows of CarPlay: ZLINK may have said nothing since the launcher started (film of 31 December 2026)

    Goodbye(Context x, Tw tw, int look, boolean high) {
        super(x, tw == null ? null : tw.drive);
        this.tw = tw;
        this.look = look;
        this.high = high;
        car = x.getDrawable(R.drawable.cc_car).mutate();
        car.setBounds(0, 0, Stage.CAR, 433);
    }

    /** All the room given: a board has a shape of its own. */
    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); }
    @Override float scale() { return Math.min(getWidth() / 1280f, getHeight() / (high ? 720f : 544f)); }
    @Override float top() { return high ? 0 : -88; }

    @Override void paint(float k) {
        boolean tiles = look == TILES;
        int b = brake(), l = tw == null ? 0 : tw.lights;
        boolean open = tw != null && tw.cabin.ajar;
        String doors = tw == null ? "Tout est fermé" : tw.cabin.doorsTold ? tw.cabin.sentence() : "--";   // the only place that says it once the engine is off
        String todo = tiles ? null : open ? doors : b == 1 ? l == 1 ? "Frein à main desserré, feux allumés" : "Frein à main desserré" : l == 1 ? "Feux allumés" : null;
        float mid = tiles ? 330 : 640, s = tiles ? .5f : .56f, y = tiles ? 130 : todo != null ? 112 : 134;   // car and words together in the middle of the page
        c.save();
        c.translate(mid - Stage.CAR / 2f * s, y);
        c.scale(s, s);
        Stage.behind(getContext(), c, Ui.chosen(), Ui.byDay(), Ui.light);
        car.draw(c);
        Stage.lamps(c, Ui.light);
        c.restore();
        int soft = Ui.blend(0xFFD8DADD, Ui.DARK);
        if (!tiles) {
            says(TITLE, mid, y + 358, 72, 600, mix(INK));
            says(ALL, mid, y + 442, 34, 500, soft);
            if (todo != null) says(todo, mid, y + 494, 31, 700, lit());
            return;
        }
        says(TITLE, mid, 454, 62, 600, mix(INK));
        says("Rien oublié\u00A0?   Tél. mobile\u00A0?", mid, 537, 31, 500, soft);
        says("Tout le monde descendu\u00A0?", mid, 579, 31, 500, soft);
        phone |= tw == null || tw.phoneAboard() || linked != null && linked.getAsBoolean();
        tile(0, R.drawable.mo_brake, "Frein à main", b < 0 ? "--" : b == 1 ? "Desserré" : "Serré", b == 1);
        tile(1, R.drawable.mo_lights, "Feux", l < 0 ? "--" : l == 1 ? "Allumés" : "Éteints", l == 1);
        tile(2, R.drawable.mo_phone, "Téléphone", phone ? "Ne l'oubliez pas" : "Non détecté", phone);
        tile(3, R.drawable.ms_directions_car_f, "Portes et coffre", doors, open);
    }

    /** 1 = released, 0 = on, -1 = not said. What the car says now, else what it said last before the key was turned. */
    private int brake() {
        if (tw == null) return 0;
        int now = tw.drive.brake(SystemClock.elapsedRealtime());
        return now < 0 ? tw.brakeWas : now;
    }

    /** The colour chosen, a little paler at night, as a neon tube seen from near. */
    private static int lit() { return Ui.blend(mixed(Ui.chosen(), Ui.WHITE, .22f), Ui.byDay()); }

    /** Not the yellow and red of the car's own pages: what is to be seen to is lit in the colour chosen, the others stay plain. */
    private void tile(int i, int icon, String name, String says, boolean on) {
        float x = 700, y = 116 + i * 126, cy = y + 54;
        int accent = Ui.col(Ui.ACCENT);
        if (tile == NEON || on) {   // lit: always on the dark face, the colour is hard to read on the grey of the others
            r.set(x, y, x + 520, y + 108);
            int from = Ui.blend(Ui.neonFace(accent, false, false), Ui.neonFace(accent, true, false)), to = Ui.blend(Ui.neonFace(accent, false, true), Ui.neonFace(accent, true, true));
            p.setColor(Ui.WHITE);
            p.setShader(new LinearGradient(x, y, x + 130, y + 108, from, to, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, 14, 14, p);
            p.setShader(null);
            if (!on) edge(1.5f, Ui.blend(0x2EFFFFFF, 0x2E0C1A23));
        } else {
            quiet = true;
            raised(x, y, 520, 108, 14, 6, false, null);
            quiet = false;
        }
        if (on) {
            r.set(x, y, x + 520, y + 108);
            int clear = accent & 0xFFFFFF;
            p.setColor(Ui.WHITE);
            p.setShader(new LinearGradient(x, 0, x + 400, 0, clear | Ui.blend(0x48000000, 0x30000000), clear, Shader.TileMode.CLAMP));   // light coming from the icon
            c.drawRoundRect(r, 14, 14, p);
            p.setShader(null);
            for (int g = 0; g < 6; g++) edge(20 - 3 * g, clear | 0x10000000);
            edge(2, lit());
        }
        int ink = on ? lit() : mix(INK);
        glyph(icon, x + 56, cy, 48, ink);
        pen(20, 600);
        write(name, x + 106, cy - 9, mix(INK));
        pen(28, 700);
        float wide = p.measureText(says);
        if (wide > 396) pen(28 * 396 / wide, 700);   // « Portes avant et coffre ouverts »
        write(says, x + 106, cy + 26, ink);
    }

    private void edge(float w, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(col);
        c.drawRoundRect(r, 14, 14, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** In the font of the page with the car. */
    private void says(String s, float x, float y, float size, int weight, int col) {
        pen(size, weight);
        p.setTypeface(Ui.sarabun(getContext(), weight));
        p.setLetterSpacing(0);
        centred(s, x, y, col);
        p.setTextAlign(Paint.Align.LEFT);
    }
}
