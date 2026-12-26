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
    static final int HOME = 0, CAR = 1, MAP = 2, PLAYER = 3, PAIR = 4;   // PAIR: the weather and compass tiles alone

    /** Places of the bar icons (centre) and of the tiles (left, top, right, bottom), also used by the zones to touch. */
    static final Object[][] BAR = {{"top0", 728, 44}, {"top1", 804, 44}, {"top2", 880, 44}, {"top3", 956, 44}, {"top4", 1032, 44},
            {"bot0", 62, 676}, {"bot1", 154, 676}, {"bot2", 246, 676}, {"bot3", 338, 676}};
    static final Object[][] TILES = {{"nav", 28, 96, 788, 624}, {"weather", 804, 96, 1023, 320}, {"speed", 1037, 96, 1256, 320}, {"media", 804, 334, 1256, 624}};

    private final int what;
    boolean day, h24 = true, vw = true;
    int accent, ground, player, tiles;   // accent: already in the shade of the mode
    String title = "";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private Canvas c;
    private MainActivity.CompassView dial;

    Preview(Context x, int what) { super(x); this.what = what; }

    /** Without a given height: the shape of the screen. */
    @Override protected void onMeasure(int w, int h) {
        int wide = MeasureSpec.getSize(w);
        setMeasuredDimension(wide, MeasureSpec.getMode(h) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(h) : Math.round(what == PAIR ? wide * 270f / 620 : wide * 720f / 1280));
    }

    @Override protected void onDraw(Canvas canvas) {
        c = canvas;
        float k = getWidth() / (what == PLAYER ? 740f : what == PAIR ? 620f : 1280f);
        c.scale(k, k);
        if (what == PLAYER) {
            paper(740, 120);
            c.translate(14, (getHeight() / k - 88) / 2);
            player();
            return;
        }
        if (what == PAIR) {
            paper(620, 270);
            c.translate(-720, -73);
            pair(day ? Ui.DARK : Ui.WHITE);
            return;
        }
        paper(1280, 720);
        if (what == MAP) { map(0, 0, 1280, 720, 0); return; }
        int ink = day ? Ui.DARK : Ui.WHITE;
        if (what == CAR) car(ink); else tiles(ink);
        for (Object[] b : BAR) slot((String) b[0], (int) b[1], (int) b[2]);
        for (int i = 0; i < 8; i++) box(1188 + i % 4 * 14.6f, 31 + i / 4 * 14, 12, 12, 1.5f, accent);
    }

    private void paper(float w, float h) {
        if (day) shade(0, 0, w, h, 0xFFB9CDDA, 0xFFD0DCE3, 0xFFBCCDD8); else box(0, 0, w, h, 0, ground);
        if (what == PLAYER || what == MAP || what == PAIR) return;
        for (int y = 0; y <= 632; y += 632)
            if (day) box(0, y, w, 88, 0, 0xFFC3D4DF); else shade(0, y, 0, 88, y == 0 ? 0xFF000000 : 0xFF071C24, 0xFF000000, y == 0 ? 0xFF071C24 : 0xFF000000);
        box(0, 86, w, 2, 0, day ? 0xFF8FA9B8 : 0xFF0F3547);
        box(0, 632, w, 2, 0, day ? 0xFF8FA9B8 : 0xFF0F3547);
        glyph(R.drawable.ms_view_carousel_f, 1123, 44, 56, accent);
        glyph(R.drawable.mo_perf, 899, 676, 54, accent);
        glyph(R.drawable.ms_volume_up_f, 991, 676, 58, accent);
        glyph(day ? R.drawable.ms_dark_mode_f : R.drawable.ms_sunny_f, 1083, 676, 52, accent);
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
        text(h24 ? "13:50" : "1:50 PM", h24 ? 80 : 104, 56, 36, 800, ink);
        text("14°C", 260, 54, 26, 700, ink);
        text("Mardi 22 Décembre", 495, 54, 26, 700, ink);
        map(28, 96, 760, 528, 14);
        pair(ink);
        if (tiles == Ui.RAISED) { Drawable d = Ui.raised(0xFFA8202F, day); d.setBounds(804, 334, 1256, 624); d.draw(c); }
        else if (day) shade(804, 334, 452, 290, 0xFFD39AA5, 0xFFD9A9B2, 0xFFDFB9C1); else shade(804, 334, 452, 290, 0xFF8D1828, 0xFF55101B, 0xFF22060B);
        box(824, 352, 136, 136, 18, day ? 0xFFEAF1F5 : 0xFF1A1C20);
        glyph(R.drawable.ms_music_note_f, 892, 420, 80, 0xFFFF3048);
        text("Titre", 1106, 416, 34, 800, ink);
        text("Artiste", 1106, 450, 24, 600, ink);
        text("1:05", 853, 522, 21, 700, ink);
        text("3:05", 1214, 522, 21, 700, ink);
        box(894, 510, 282, 8, 4, day ? 0x400C1A23 : 0x38FFFFFF);
        box(894, 510, 100, 8, 4, day ? 0xFF6B1420 : Ui.WHITE);
        keys(1034, 572, 72, 102, ink);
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
        Drawable d = getContext().getDrawable(R.drawable.cc_car);
        int w = 700, h = w * d.getIntrinsicHeight() / Math.max(1, d.getIntrinsicWidth());
        d.setBounds(525, 600 - h, 525 + w, 600);
        d.draw(c);
        if (!title.isEmpty()) text(title, 875, 180, 40, 500, ink);
        text(h24 ? "13:50" : "1:50", 236, 330, 130, 700, ink);
        text("Mardi 22 décembre", 236, 396, 32, 700, ink);
        box(48, 412, 380, 3, 0, accent);
        glyph(R.drawable.ms_partly_cloudy_day_f, 82, 466, 60, 0xFFFFB52E);
        text("14°", 160, 484, 50, 800, ink);
        player();
    }

    /** The three styles of the player of the car page, 700x88 from the corner. */
    private void player() {
        int ink = day ? Ui.DARK : Ui.WHITE, red = 0xFFFF3048;
        if (player == 1) { box(8, 4, 684, 80, 16, day ? 0xFF9DBCCD : 0xFF1C3A4A); box(10, 6, 680, 76, 14, day ? 0xFFEEF5F9 : 0xFF0B151C); }
        else if (player == 0) {
            boolean up = tiles == Ui.RAISED;
            int a = day ? up ? 0xFFC98B95 : 0xFFD39AA5 : up ? 0xFFB52333 : 0xFF8D1828;
            p.setShader(new LinearGradient(0, 0, 700, 0, a, a & 0xFFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, 700, 88, p);
            p.setShader(null);
        }
        if (player == 2) {
            box(16, 14, 146, 60, 14, red);
            glyph(R.drawable.ms_music_note_f, 38, 44, 30, Ui.WHITE);
            text("Musique", 104, 51, 21, 800, Ui.WHITE);
        } else {
            box(16, 8, 72, 72, 13, day ? 0xFFEAF1F5 : 0xFF1A1C20);
            glyph(R.drawable.ms_music_note_f, 52, 44, 50, red);
        }
        text("Titre du morceau", 320, 38, 30, 800, ink);
        text("Artiste", 320, 62, 20, 600, ink);
        if (player == 0) {
            box(140, 72, 360, 4, 2, day ? 0x400C1A23 : 0x38FFFFFF);
            box(140, 72, 150, 4, 2, Ui.WHITE);
        }
        keys(600, 44, 64, 70, ink);
        if (player == 1) { disc(600, 44, 32, accent); glyph(R.drawable.ms_play_arrow_f, 600, 44, 42, day ? Ui.WHITE : 0xFF04222B); }
    }

    private void keys(float x, float y, float size, float apart, int ink) {
        for (int s = -1; s < 2; s += 2) {
            disc(x + s * apart, y, size * .4f, day ? 0x8CFFFFFF : 0x33FFFFFF);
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
        Apps.Style s = a != null && vw ? Apps.styleFor(a.name) : null;
        if (a == null) glyph(R.drawable.ms_add, x, y, 40, day ? 0xFF4D6675 : 0xFF5A5D63);
        else if (s != null) glyph(s.icon, x, y, 48, day ? Ui.onBar(s.color) : s.color);
        else draw(a.fresh(), x, y, 48);
    }

    private void glyph(int res, float x, float y, float size, int colour) { draw(Ui.tinted(getContext(), res, colour), x, y, size); }

    private void draw(Drawable d, float x, float y, float size) {
        d.setBounds(Math.round(x - size / 2), Math.round(y - size / 2), Math.round(x + size / 2), Math.round(y + size / 2));
        d.draw(c);
    }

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
