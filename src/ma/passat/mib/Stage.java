package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * What surrounds the car of the car page: by day a showroom (white light behind and on the floor), at night its headlights on, in the colour chosen.
 * Shadow, reflection and edge light are pictures made beforehand (they need blurs); the lights are drawn, since they follow the colour.
 * Everything is in the pixels of cc_car (1040 x 433); the pictures cover X, Y, W, H around it. Only plain drawing: the page may lie in a window of its own, where adding light to what is behind does not work.
 */
final class Stage {
    static final int CAR = 1040;
    private static final RectF AROUND = new RectF(-60, -50, 1100, 530);
    private static final int WHITE = 0xFFFFFF, COLD = 0xE1EEFF;
    private static final Bitmap[] KEPT = new Bitmap[3];
    private static final int[] RES = {R.drawable.cc_sol_n, R.drawable.cc_sol_d, R.drawable.cc_halo};
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);

    private static Bitmap image(Context x, int i) {
        if (KEPT[i] == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            KEPT[i] = BitmapFactory.decodeResource(x.getResources(), RES[i], o);
        }
        return KEPT[i];
    }

    /** The pictures of that mode, sent to the graphics chip before they are needed. */
    static void ahead(Context x, boolean day) { image(x, day ? 1 : 0).prepareToDraw(); image(x, 2).prepareToDraw(); }

    /** Oval light: colours without alpha, each with its strength, from the middle outwards. */
    static void light(Canvas c, float x, float y, float rx, float ry, float all, int[] cols, float[] force, float[] at) {
        int[] v = new int[cols.length];
        for (int i = 0; i < v.length; i++) v[i] = Math.round(255 * force[i] * all) << 24 | cols[i] & 0xFFFFFF;
        c.save();
        c.translate(x, y);
        c.scale(1, ry / rx);
        p.setShader(new RadialGradient(0, 0, rx, v, at, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, rx, p);
        p.setShader(null);
        c.restore();
    }

    private static void picture(Context x, Canvas c, int i, float alpha, int tint) {
        p.setAlpha(Math.round(255 * alpha));
        if (i == 2) p.setColorFilter(new PorterDuffColorFilter(0xFF000000 | tint, PorterDuff.Mode.SRC_IN));
        c.drawBitmap(image(x, i), null, AROUND, p);
        p.setColorFilter(null);
        p.setAlpha(255);
    }

    /** Under the car. day: 0 at night, 1 by day, between the two while the mode changes. */
    static void behind(Context x, Canvas c, int night, int byDay, float day) {
        float n = 1 - day;
        if (n > 0) {
            night = Ui.air(night);   // the car stands in a grey studio, not in a coloured light
            int pale = Ui.mix(night, 0xFFFFFFFF, .45f);
            light(c, 555, 150, 575, 330, n, new int[]{night, night, night}, new float[]{.19f, .085f, 0}, new float[]{0, .45f, 1});
            light(c, 530, 420, 600, 64, n, new int[]{pale, night, night}, new float[]{.28f, .125f, 0}, new float[]{0, .55f, 1});
            picture(x, c, 0, n, 0);
            picture(x, c, 2, .55f * n, pale);
        }
        if (day > 0) {
            light(c, 555, 170, 575, 340, day, new int[]{WHITE, WHITE, WHITE}, new float[]{.85f, .4f, 0}, new float[]{0, .5f, 1});
            light(c, 560, 330, 570, 150, day, new int[]{byDay, byDay}, new float[]{.22f, 0}, null);
            light(c, 530, 424, 600, 62, day, new int[]{WHITE, WHITE, WHITE}, new float[]{.75f, .25f, 0}, new float[]{0, .6f, 1});
            picture(x, c, 1, day, 0);
            picture(x, c, 2, .8f * day, WHITE);
        }
    }

    /** Over the car: its headlights, at night. */
    static void lamps(Canvas c, float day) {
        float n = 1 - day;
        if (n <= 0) return;
        for (float[] l : new float[][]{{395, 207, 150, .95f}, {28, 212, 75, .7f}, {383, 312, 70, .5f}})
            light(c, l[0], l[1], l[2], l[2], n, new int[]{WHITE, COLD, COLD, COLD}, new float[]{l[3], l[3] * .7f, l[3] * .18f, 0}, new float[]{0, .12f, .4f, 1});
        light(c, 395, 207, 260, 5, n, new int[]{WHITE, COLD}, new float[]{.8f, 0}, null);
    }
}
