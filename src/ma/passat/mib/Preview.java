package ma.passat.mib;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Small drawing of the home screen for the settings, with the driver's own apps. Positions are those of the real screen, 1280x720. */
final class Preview extends View {
    static final int HOME = 0, CAR = 1, MAP = 2, CAR_BARS = 3, DRIVING = 4, GAUGES = 5, BYE = 6;   // CAR_BARS: bars of the car page, nothing between; the last three are drawn by their own views over it

    /** Places of the bar icons (centre) and of the tiles (left, top, right, bottom), also used by the zones to touch. */
    static Object[][] bar(boolean left) {
        int x = left ? 341 : 711;
        return new Object[][]{{"top0", x, 44}, {"top1", x + 76, 44}, {"top2", x + 152, 44}, {"top3", x + 228, 44}, {"bot0", 62, 676}, {"bot1", 154, 676}, {"bot2", 246, 676}, {"bot3", 338, 676}};
    }
    static final Object[][] TILES = {{"nav", 28, 96, 788, 624}, {"weather", 804, 96, 1023, 320}, {"speed", 1037, 96, 1256, 320}, {"media", 804, 334, 1256, 624}};

    /** How much lower a tile of the right column is when the player goes on top. */
    static int shift(String tile, boolean mediaTop) { return !mediaTop || tile.equals("nav") ? 0 : tile.equals("media") ? -238 : 304; }

    private final int what;
    boolean day, h24 = true, metal = true, left, bare, black, own;   // left: the buttons of the top bar on the left; metal: the apps of the bottom bar like the fixed buttons; bare: no player; black: plain night background
    boolean mediaTop;   // the player above weather and compass
    int info;   // beside the clock: 1 date, 2 temperature, 3 both
    int accent, player, tiles;   // accent: already in the shade of the mode
    String title = "";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private Canvas c;
    private MainActivity.CompassView dial;

    Preview(Context x, int what) { super(x); this.what = what; }

    /** Without a given height: the shape of the screen. */
    @Override protected void onMeasure(int w, int h) {
        int wide = MeasureSpec.getSize(w);
        setMeasuredDimension(wide, MeasureSpec.getMode(h) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(h) : Math.round(wide * 720f / 1280));
    }

    @Override protected void onDraw(Canvas canvas) {
        c = canvas;
        float k = getWidth() / 1280f;
        c.scale(k, k);
        paper(1280, 720);
        if (what == MAP) { map(0, 0, 1280, 720, 0); return; }
        int ink = day ? Ui.DARK : Ui.WHITE;
        if (what == CAR) car(ink); else if (what == HOME) tiles(ink);
        if (what != HOME && !bare) player();
        for (Object[] b : bar(left)) slot((String) b[0], (int) b[1], (int) b[2]);
        for (int i = 0; i < 8; i++) box((left ? 36 : 1188) + i % 4 * 14.6f, 31 + i / 4 * 14, 12, 12, 1.5f, accent);
    }

    private void paper(float w, float h) {
        Drawable under = day ? new Ui.Sky(w, h, 0, accent) : black ? new android.graphics.drawable.ColorDrawable(0xFF000000) : new Ui.Ground(w, h, 0, accent);
        under.setBounds(0, 0, (int) w, (int) h);
        under.draw(c);
        if (what == MAP) return;
        for (int y = 0; y <= 632; y += 632)
        { Drawable d = Ui.bar(accent, y > 0, day); d.setBounds(0, y, (int) w, y + 88); d.draw(c); }
        if (day) { box(0, 86, w, 2, 0, 0xFF8FA9B8); box(0, 632, w, 2, 0, 0xFF8FA9B8); }
        metal(R.drawable.ms_view_carousel_f, left ? 157 : 1123, 44, 56);
        metal(R.drawable.mib_car, left ? 248 : 1032, 44, 44);
        for (int x : new int[]{112, 203, 294, 613}) box(left ? x - 1 : 1280 - x - 1, 31, 2.5f, 26, 0, day ? 0xFF1F3542 : 0xFFAEB6BC);
        metal(R.drawable.mo_perf, 899, 676, 52);
        metal(R.drawable.ms_volume_up_f, 991, 676, 56);
        metal(day ? R.drawable.ms_dark_mode_f : R.drawable.ms_sunny_f, 1083, 676, 50);
        for (int x : new int[]{845, 1136}) box(x, 662, 2.5f, 28, 0, day ? 0xFF1F3542 : 0xFFAEB6BC);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setColor(accent);
        c.drawRoundRect(618, 654, 662, 698, 10, 10, p);
        p.setStyle(Paint.Style.FILL);
        glyph(R.drawable.ms_thermometer, 1172, 676, 34, 0xFFFF8A1E);
        text("14°", 1222, 690, 40, 800, day ? Ui.DARK : Ui.WHITE);
    }

    private void tiles(int ink) {
        text(h24 ? "13:50" : "1:50 PM", (left ? h24 ? 1200 : 1176 : h24 ? 80 : 104) + (info != 0 ? 0 : left ? -4 : 4), info == 0 ? 58 : 56, info == 0 ? 42 : 36, 800, ink);
        if (info == 3) text("14°C", left ? 1020 : 260, 54, 26, 700, ink);
        if (info != 0) text(info == 2 ? "14°C" : "Mardi 22 Décembre", info == 3 ? left ? 794 : 486 : left ? 850 : 430, 54, 26, 700, ink);
        map(28, 96, 760, 528, 14);
        c.save();
        c.translate(0, shift("weather", mediaTop));
        pair(ink);
        c.restore();
        c.save();
        c.translate(0, shift("media", mediaTop));
        int lit = own ? 0xFFFF3048 : accent;   // own: the player has the colour of its source, here the music
        if (!own || tiles == Ui.RAISED || tiles == Ui.NEON) { Drawable d = own ? Ui.raised(0xFFA8202F, day) : Ui.playerLook(tiles, day, accent); d.setBounds(804, 334, 1256, 624); d.draw(c); }
        else if (day) shade(804, 334, 452, 290, 0xFFD39AA5, 0xFFD9A9B2, 0xFFDFB9C1); else shade(804, 334, 452, 290, 0xFF8D1828, 0xFF55101B, 0xFF22060B);
        box(824, 352, 136, 136, 18, day ? 0xFFEAF1F5 : 0xFF1A1C20);
        glyph(R.drawable.ms_music_note_f, 892, 420, 80, lit);
        text("Titre", 1106, 416, 34, 800, ink);
        text("Artiste", 1106, 450, 24, 600, ink);
        text("1:05", 853, 522, 21, 700, ink);
        text("3:05", 1214, 522, 21, 700, ink);
        box(894, 510, 282, 8, 4, day ? 0x400C1A23 : 0x38FFFFFF);
        box(894, 510, 100, 8, 4, own ? day ? 0xFF6B1420 : Ui.WHITE : accent);
        keys(1034, 572, 72, 102, ink);
        if (day && !own) { disc(1034, 572, 36, accent); glyph(R.drawable.ms_play_arrow_f, 1034, 572, 47, Ui.WHITE); }
        c.restore();
    }

    /** Weather and compass, in the look chosen for the tiles. */
    private void pair(int ink) {
        for (int x : new int[]{804, 1037}) {
            Drawable d = Ui.tileLook(tiles, day, accent);
            d.setBounds(x, 96, x + 219, 320);
            d.draw(c);
        }
        text("Météo", 913, 133, 23, 700, ink);
        glyph(R.drawable.ms_partly_cloudy_day_f, 864, 186, 62, 0xFFFFB52E);
        text("14°", 950, 207, 58, 800, ink);
        text("↑ 19°", 871, 257, 24, 800, day ? 0xFF972F00 : 0xFFFF9A3C);
        text("↓ 10°", 955, 257, 24, 800, day ? 0xFF004A80 : 0xFF4FC3F0);
        small("Partiellement nuageux", 913, ink);
        text("Boussole", 1146, 133, 23, 700, ink);
        if (dial == null) { dial = new MainActivity.CompassView(getContext(), Ui.montserrat(getContext(), 800)); dial.layout(0, 0, 122, 122); }
        c.save();
        c.translate(1085, 147);
        Ui.inMode(day, accent, () -> dial.draw(c));
        c.restore();
        small("N · 0°", 1094, ink);
        glyph(R.drawable.altitude, 1168, 289, 24, accent);
        small("30 m", 1204, accent);
    }

    private void small(String s, float x, int colour) {
        p.setTypeface(MainActivity.narrow());
        p.setTextSize(21);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(colour);
        c.drawText(s, x, 297, p);
    }

    private void car(int ink) {
        if (!day && !black) {   // glow behind the car
            p.setShader(new android.graphics.RadialGradient(922, 460, 790, new int[]{Ui.glow(accent, .16f), Ui.glow(accent, .07f), accent & 0xFFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 88, 1280, 632, p);
            p.setShader(null);
        }
        Drawable d = getContext().getDrawable(R.drawable.cc_car);
        int w = 700, h = w * d.getIntrinsicHeight() / Math.max(1, d.getIntrinsicWidth());
        d.setBounds(516, 585 - h, 516 + w, 585);
        c.save();
        c.clipRect(0, 88, 1280, 632);
        c.translate(516, 585 - h);
        c.scale(w / (float) Stage.CAR, w / (float) Stage.CAR);
        Stage.behind(getContext(), c, accent, accent, day ? 1 : 0);
        c.restore();
        d.draw(c);
        c.save();
        c.translate(516, 585 - h);
        c.scale(w / (float) Stage.CAR, w / (float) Stage.CAR);
        Stage.lamps(c, day ? 1 : 0);
        c.restore();
        if (!title.isEmpty()) says(title, 926, 201, 40, 500, ink);
        says(h24 ? "13:50" : "1:50", 236, 330, 130, 600, ink);
        says("Mardi 22 décembre", 236, 396, 35, 600, ink);
        box(48, 412, 380, 3, 0, accent);
        glyph(R.drawable.ms_partly_cloudy_day_f, 82, 466, 60, 0xFFFFB52E);
        says("14°", 160, 484, 53, 700, ink);
    }

    /** Same as text(), in the font of the page with the car. */
    private void says(String s, float x, float base, float size, int weight, int colour) {
        text("", x, base, size, weight, colour);
        p.setTypeface(Ui.sarabun(getContext(), weight));
        c.drawText(s, x, base, p);
    }

    /** The three styles of the player of the car page, in the light of the bar. */
    private void player() {
        int ink = day ? Ui.DARK : Ui.WHITE, on = day ? Ui.WHITE : 0xFF04222B;
        float at = left ? 620 : 0, mid = at + 257, play = left ? 1151 : 540;
        if (player == 1) { float x = at + 10, w = left ? 640 : 649; box(x, 4, w, 80, 16, day ? 0xFF9DBCCD : 0xFF1C3A4A); box(x + 2, 6, w - 4, 76, 14, day ? 0xFFEEF5F9 : 0xFF0B151C); }
        if (player == 2) {
            float x = at + 10;
            box(x, 14, 146, 60, 14, accent);
            glyph(R.drawable.ms_music_note_f, x + 24, 44, 30, on);
            text("Musique", x + 90, 51, 21, 800, on);
        } else {
            float side = player == 1 ? 62 : 72, x = at + (player == 1 ? 17 : 10);
            box(x, 44 - side / 2, side, side, 13, day ? 0xFFEAF1F5 : 0xFF1A1C20);
            glyph(R.drawable.ms_music_note_f, x + side / 2, 44, 50, accent);
        }
        text("Titre du morceau", mid, 38, 30, 800, ink);
        text("Artiste", mid, 62, 20, 600, ink);
        if (player == 0) {
            box(mid - 160, 72, 320, 4, 2, day ? 0x400C1A23 : 0x38FFFFFF);
            box(mid - 160, 72, 130, 4, 2, accent);
        }
        keys(play, 44, 64, 80, ink);
        if (player == 1) { disc(play, 44, 32, accent); glyph(R.drawable.ms_play_arrow_f, play, 44, 42, on); }
    }

    private void keys(float x, float y, float size, float apart, int ink) {
        for (int s = -1; s < 2; s += 2) {
            disc(x + s * apart, y, size * .4f, day ? tiles == Ui.NEON ? 0x1F0C1A23 : 0x8CFFFFFF : 0x33FFFFFF);
            glyph(s < 0 ? R.drawable.ms_skip_previous_f : R.drawable.ms_skip_next_f, x + s * apart, y, size * .5f, ink);
        }
        disc(x, y, size / 2, Ui.WHITE);
        glyph(R.drawable.ms_play_arrow_f, x, y, size * .65f, 0xFF000000);
    }

    private void map(float l, float t, float w, float h, float radius) {
        c.save();
        Path edge = new Path();
        edge.addRoundRect(l, t, l + w, t + h, radius, radius, Path.Direction.CW);
        c.clipPath(edge);
        box(l, t, w, h, 0, day ? 0xFFDFE9E4 : 0xFF152A34);
        c.translate(l, t);
        c.scale(w / 726, w / 726);
        line(day ? 0xFFFFFFFF : 0xFF2C4A58, 26, -20, 420, 300, 300, 520, 330, 760, 210);
        line(day ? 0xFFFFFFFF : 0xFF2C4A58, 26, 180, -20, 240, 310, 200, 570);
        line(day ? 0xFFFFFFFF : 0xFF2C4A58, 26, 520, -20, 500, 330, 560, 570);
        line(day ? 0xFFFFFFFF : 0xFF2C4A58, 26, -20, 140, 740, 200);
        line(accent, 16, 200, 560, 240, 310, 500, 330, 520, -20);
        glyph(R.drawable.ms_navigation_f, 500, 326, 84, Ui.DARK);
        glyph(R.drawable.ms_navigation_f, 500, 326, 66, Ui.WHITE);
        c.restore();
    }

    private void line(int colour, float w, float... at) {
        Path l = new Path();
        l.moveTo(at[0], at[1]);
        for (int i = 2; i < at.length; i += 2) l.lineTo(at[i], at[i + 1]);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(colour);
        c.drawPath(l, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void slot(String id, float x, float y) {
        Apps.AppInfo a = Apps.slot(getContext(), id);
        Apps.Style s = a != null ? Apps.styleFor(a.name) : null;
        if (a == null) glyph(R.drawable.ms_add, x, y, 40, day ? 0xFF4D6675 : 0xFF5A5D63);
        else if (metal && id.startsWith("bot")) metal(Ui.metal(getContext(), a, 52, day), x, y);
        else if (s != null && s.color == 0) { Drawable d = getContext().getDrawable(s.icon).mutate(); d.setColorFilter(Ui.own(day ? 1 : 0)); draw(d, x, y, 48); }
        else if (s != null) glyph(s.icon, x, y, 48, day ? Ui.onBar(s.color) : s.color);
        else draw(a.fresh(), x, y, 48);
    }

    private void glyph(int res, float x, float y, float size, int colour) { draw(Ui.tinted(getContext(), res, colour), x, y, size); }

    private void draw(Drawable d, float x, float y, float size) {
        d.setBounds(Math.round(x - size / 2), Math.round(y - size / 2), Math.round(x + size / 2), Math.round(y + size / 2));
        d.draw(c);
    }

    private void metal(int res, float x, float y, int size) { metal(Ui.metal(getContext(), res, size, day), x, y); }

    private void metal(android.graphics.Bitmap b, float x, float y) { p.setColor(0xFF000000); c.drawBitmap(b, x - b.getWidth() / 2f, y - b.getHeight() / 2f, p); }

    private void disc(float x, float y, float r, int colour) { p.setColor(colour); c.drawCircle(x, y, r, p); }

    private void box(float l, float t, float w, float h, float r, int colour) { p.setColor(colour); c.drawRoundRect(l, t, l + w, t + h, r, r, p); }

    /** Three colours across the box; w = 0: from top to bottom, on the whole width. */
    private void shade(float l, float t, float w, float h, int... colours) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, t, l + w, w == 0 ? t + h : t, colours, null, Shader.TileMode.CLAMP));
        float r = w > 0 && w < 740 ? 14 : 0;
        c.drawRoundRect(l, t, w == 0 ? 1280 : l + w, t + h, r, r, p);
        p.setShader(null);
    }

    private void text(String s, float x, float base, float size, int weight, int colour) {
        p.setTypeface(Ui.montserrat(getContext(), weight));
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(colour);
        c.drawText(s, x, base, p);
    }
}
