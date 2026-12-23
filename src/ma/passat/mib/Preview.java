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
    static final Object[][] BAR = {{"top0", 750, 44}, {"top1", 823, 44}, {"top2", 896, 44}, {"top3", 970, 44}, {"top4", 1042, 44}, {"top5", 1129, 44},
            {"bot0", 62, 676}, {"bot1", 154, 676}, {"bot2", 246, 676}, {"bot3", 338, 676}};
    static final Object[][] TILES = {{"nav", 28, 96, 752, 624}, {"weather", 768, 96, 1004, 338}, {"speed", 1020, 96, 1256, 338}, {"media", 768, 352, 1256, 624}};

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
            c.translate(-702, -82);
            pair(day ? Ui.DARK : Ui.WHITE);
            return;
        }
        paper(1280, 720);
        if (what == MAP) { map(0, 0, 1280, 720, 0); return; }
        int ink = day ? Ui.DARK : Ui.WHITE;
        if (what == CAR) car(ink); else tiles(ink);
        for (Object[] b : BAR) slot((String) b[0], (int) b[1], (int) b[2]);
        for (int i = 0; i < 8; i++) box(1194 + i % 4 * 13, 32 + i / 4 * 13, 11, 11, 1.5f, accent);
    }

    private void paper(float w, float h) {
        if (day) shade(0, 0, w, h, 0xFFB9CDDA, 0xFFD0DCE3, 0xFFBCCDD8); else box(0, 0, w, h, 0, ground);
        if (what == PLAYER || what == MAP || what == PAIR) return;
        for (int y = 0; y <= 632; y += 632)
            if (day) box(0, y, w, 88, 0, 0xFFC3D4DF); else shade(0, y, 0, 88, y == 0 ? 0xFF000000 : 0xFF071C24, 0xFF000000, y == 0 ? 0xFF071C24 : 0xFF000000);
        box(0, 86, w, 2, 0, day ? 0xFF8FA9B8 : 0xFF0F3547);
        box(0, 632, w, 2, 0, day ? 0xFF8FA9B8 : 0xFF0F3547);
        glyph(R.drawable.ms_view_carousel_f, 1002, 676, 56, accent);
        glyph(day ? R.drawable.ms_dark_mode_f : R.drawable.ms_sunny_f, 1094, 676, 52, accent);
        for (int x = 948; x <= 1148; x += 200) box(x, 662, 2, 28, 0, day ? 0xFF1F3542 : 0xFF5A5D63);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setColor(accent);
        c.drawRoundRect(618, 654, 662, 698, 10, 10, p);
        p.setStyle(Paint.Style.FILL);
        text("14°", 1222, 690, 40, 800, day ? Ui.DARK : Ui.WHITE);
    }

    private void tiles(int ink) {
        text(h24 ? "13:50" : "1:50 PM", h24 ? 80 : 104, 56, 36, 800, ink);
        text("14°C", 260, 54, 26, 700, ink);
        text("Mardi 22 Décembre", 500, 54, 26, 700, ink);
        map(28, 96, 724, 528, 14);
        pair(ink);
        if (day) shade(768, 352, 488, 272, 0xFFD39AA5, 0xFFD9A9B2, 0xFFDFB9C1); else shade(768, 352, 488, 272, 0xFF8D1828, 0xFF55101B, 0xFF22060B);
        box(788, 384, 204, 204, 20, day ? 0xFFEAF1F5 : 0xFF1A1C20);
        glyph(R.drawable.ms_music_note_f, 890, 486, 140, 0xFFFF3048);
        text("Titre", 1124, 436, 32, 800, ink);
        text("Artiste", 1124, 472, 23, 600, ink);
        keys(1124, 560, 66, ink);
    }

    /** Weather and compass, in the look chosen for the tiles. */
    private void pair(int ink) {
        for (int x : new int[]{768, 1020}) {
            Drawable d = Ui.tileLook(tiles, day, accent);
            d.setBounds(x, 96, x + 236, 338);
            d.draw(c);
        }
        text("Météo", 886, 130, 23, 700, ink);
        glyph(R.drawable.ms_partly_cloudy_day_f, 840, 178, 58, 0xFFFFB52E);
        text("14°", 926, 198, 56, 800, ink);
        text("↑ 19°", 886, 250, 24, 800, day ? 0xFF972F00 : 0xFFFF9A3C);
        text("↓ 10°", 886, 284, 24, 800, day ? 0xFF004A80 : 0xFF4FC3F0);
        small("Partiellement nuageux", 886, ink);
        text("Boussole", 1138, 130, 23, 700, ink);
        if (dial == null) { dial = new MainActivity.CompassView(getContext(), Ui.montserrat(getContext(), 800)); dial.layout(0, 0, 156, 156); }
        c.save();
        c.translate(1060, 138);
        Ui.inMode(day, accent, () -> dial.draw(c));
        c.restore();
        small("N · 0°", 1078, ink);
        glyph(R.drawable.altitude, 1160, 314, 26, accent);
        small("30 m", 1200, accent);
    }

    private void small(String s, float x, int colour) {
        p.setTypeface(MainActivity.narrow());
        p.setTextSize(22);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(colour);
        c.drawText(s, x, 322, p);
    }

    private void car(int ink) {
        Drawable d = getContext().getDrawable(R.drawable.cc_car);
        int w = 700, h = w * d.getIntrinsicHeight() / Math.max(1, d.getIntrinsicWidth());
        d.setBounds(525, 600 - h, 525 + w, 600);
        d.draw(c);
        if (!title.isEmpty()) text(title, 875, 180, 40, 700, ink);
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
        if (player == 1) { box(8, 4, 684, 80, 12, 0xFF1B3E66); box(10, 6, 680, 76, 11, Ui.TILE); ink = Ui.WHITE; }
        else if (player == 0) {
            int a = day ? 0xFFD39AA5 : 0xFF8D1828;
            p.setShader(new LinearGradient(0, 0, 700, 0, a, a & 0xFFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, 700, 88, p);
            p.setShader(null);
        }
        if (player == 2) {
            box(16, 22, 142, 44, 8, red);
            glyph(R.drawable.ms_music_note_f, 36, 44, 28, 0xFF000000);
            text("MUSIQUE", 102, 51, 19, 800, 0xFF000000);
        } else {
            box(16, 8, 72, 72, 13, player == 0 && day ? 0xFFEAF1F5 : 0xFF1A1C20);
            glyph(R.drawable.ms_music_note_f, 52, 44, 50, red);
        }
        text("Titre du morceau", 320, player == 2 ? 55 : 38, 30, 800, ink);
        if (player == 0) {
            text("Artiste", 320, 62, 20, 600, ink);
            box(140, 72, 360, 4, 2, day ? 0x400C1A23 : 0x38FFFFFF);
            box(140, 72, 150, 4, 2, Ui.WHITE);
            keys(600, 44, 64, ink);
        } else {
            if (player == 1) { box(262, 50, 116, 26, 5, red); text("MUSIQUE", 320, 69, 17, 800, 0xFF000000); }
            glyph(R.drawable.ms_skip_previous_f, 530, 44, 42, ink);
            glyph(R.drawable.ms_play_arrow_f, 596, 44, 58, accent);
            glyph(R.drawable.ms_skip_next_f, 662, 44, 42, ink);
        }
    }

    private void keys(float x, float y, float size, int ink) {
        for (int s = -1; s < 2; s += 2) {
            disc(x + s * size * 1.1f, y, size * .4f, day ? 0x8CFFFFFF : 0x33FFFFFF);
            glyph(s < 0 ? R.drawable.ms_skip_previous_f : R.drawable.ms_skip_next_f, x + s * size * 1.1f, y, size * .5f, ink);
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
        Apps.Style s = a != null && vw ? Apps.styleFor(a.label) : null;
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
