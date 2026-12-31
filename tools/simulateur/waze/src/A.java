package com.waze;
import android.app.*; import android.graphics.*; import android.os.*; import android.view.*;
/** Fausse carte qui defile a 60 images par seconde ; note dans le journal chaque image arrivee en retard. Suit le jour / nuit d'Android apres un retard : am broadcast -a fausse.waze --ei retard 900 (-1 : ne suit jamais). */
public class A extends Activity {
    static int retard = 900; boolean nuit; Handler h = new Handler();
    boolean voulu(android.content.res.Configuration c) { return (c.uiMode & 48) == 32; }
    @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); boolean n = voulu(c); if (retard >= 0) h.postDelayed(() -> { if (nuit != n) android.util.Log.i("CARTE", "couleurs changees"); nuit = n; }, retard); }
    public void onCreate(Bundle b) { super.onCreate(b); nuit = voulu(getResources().getConfiguration());
        registerReceiver(new android.content.BroadcastReceiver() { public void onReceive(android.content.Context c, android.content.Intent i) { retard = i.getIntExtra("retard", 900); } }, new android.content.IntentFilter("fausse.waze"), 2); setContentView(new View(this) {
        final Paint p = new Paint(1); long t0 = SystemClock.uptimeMillis(), last, from = t0; int n, late; long worst;
        @Override protected void onDraw(Canvas c) {
            long t = SystemClock.uptimeMillis(); if (last != 0) { long d = t - last; n++; if (d > 25) late++; worst = Math.max(worst, d); } last = t;
            if (t - from > 5000) { android.util.Log.i("CARTE", n * 1000 / (t - from) + " images/s, retards " + late + ", pire " + worst + " ms"); from = t; n = late = 0; worst = 0; }
            float y = (t - t0) * .06f % 160; int w = getWidth(), h = getHeight();
            c.drawColor(nuit ? 0xFF1D2836 : 0xFFEDEFF2); p.setStyle(Paint.Style.FILL);
            for (int i = -1; i < h / 160 + 2; i++) for (int j = 0; j < 5; j++) { p.setColor((i + j & 1) == 0 ? (nuit ? 0xFF1F3A35 : 0xFFCDE8C4) : (nuit ? 0xFF263445 : 0xFFDCE3EA)); c.drawRect(j * 160 + 14, i * 160 + y + 14, j * 160 + 146, i * 160 + y + 146, p); }
            p.setColor(nuit ? 0xFF4A5C76 : 0xFF7A8CA5); c.drawRect(w / 2 - 22, 0, w / 2 + 22, h, p); p.setColor(-1); for (int i = -1; i < h / 40 + 2; i++) c.drawRect(w / 2 - 2, i * 40 + y % 40, w / 2 + 2, i * 40 + y % 40 + 20, p);
            p.setColor(0xFF1C7BFF); Path a = new Path(); a.moveTo(w / 2f, h * .7f - 28); a.lineTo(w / 2f + 20, h * .7f + 22); a.lineTo(w / 2f - 20, h * .7f + 22); a.close(); c.drawPath(a, p);
            postInvalidateOnAnimation();
        } }); }
}
