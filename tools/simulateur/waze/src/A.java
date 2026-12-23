package com.waze;
import android.app.*; import android.graphics.*; import android.os.*; import android.view.*;
/** Fausse carte qui defile a 60 images par seconde ; note dans le journal chaque image arrivee en retard. */
public class A extends Activity {
    public void onCreate(Bundle b) { super.onCreate(b); setContentView(new View(this) {
        final Paint p = new Paint(1); long t0 = SystemClock.uptimeMillis(), last, from = t0; int n, late; long worst;
        @Override protected void onDraw(Canvas c) {
            long t = SystemClock.uptimeMillis(); if (last != 0) { long d = t - last; n++; if (d > 25) late++; worst = Math.max(worst, d); } last = t;
            if (t - from > 5000) { android.util.Log.i("CARTE", n * 1000 / (t - from) + " images/s, retards " + late + ", pire " + worst + " ms"); from = t; n = late = 0; worst = 0; }
            float y = (t - t0) * .06f % 160; int w = getWidth(), h = getHeight();
            c.drawColor(0xFFEDEFF2); p.setStyle(Paint.Style.FILL);
            for (int i = -1; i < h / 160 + 2; i++) for (int j = 0; j < 5; j++) { p.setColor((i + j & 1) == 0 ? 0xFFCDE8C4 : 0xFFDCE3EA); c.drawRect(j * 160 + 14, i * 160 + y + 14, j * 160 + 146, i * 160 + y + 146, p); }
            p.setColor(0xFF7A8CA5); c.drawRect(w / 2 - 22, 0, w / 2 + 22, h, p); p.setColor(-1); for (int i = -1; i < h / 40 + 2; i++) c.drawRect(w / 2 - 2, i * 40 + y % 40, w / 2 + 2, i * 40 + y % 40 + 20, p);
            p.setColor(0xFF1C7BFF); Path a = new Path(); a.moveTo(w / 2f, h * .7f - 28); a.lineTo(w / 2f + 20, h * .7f + 22); a.lineTo(w / 2f - 20, h * .7f + 22); a.close(); c.drawPath(a, p);
            postInvalidateOnAnimation();
        } }); }
}
