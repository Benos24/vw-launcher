package com.tw.service;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;

/**
 * Faux com.tw.service, d'apres les videos de la voiture du 26 decembre 2026 et le code du TS10.
 * --ei vol 9 [--ei haut 0] : panneau de volume, 700 x 144, sous la barre d'origine (58) ou tout en haut d'une appli plein ecran (0) ; ferme 2,5 s apres le dernier changement de niveau.
 * --ei camera 1|0 : camera de recul ; fenetre posee 0,2 s apres le signal, transparente avec la petite voiture, image 0,95 s apres le signal.
 * --ei fenetre 3000 : fenetre d'origine (radar, portes ou clim) au milieu, pour cette duree ; --ei barre 0 par-dessus une appli plein ecran.
 */
public class R1 extends BroadcastReceiver {
    static View shown, camera, box; static int level; static boolean picture;
    static final Handler h = new Handler(Looper.getMainLooper());
    static WindowManager w;
    static void gone(View v) { try { w.removeViewImmediate(v); } catch (Exception ignored) { } }
    static final Runnable over = () -> { gone(shown); shown = null; };
    static final Runnable boxOver = () -> { gone(box); box = null; };

    @Override public void onReceive(Context c0, Intent i) {
        Context c = c0.getApplicationContext();
        w = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        if (i.hasExtra("camera")) { camera(c, i.getIntExtra("camera", 0) == 1); return; }
        if (i.hasExtra("fenetre")) { box(c, i.getIntExtra("fenetre", 3000), i.getIntExtra("barre", 58)); return; }
        if (!i.hasExtra("vol")) {
            if (i.hasExtra("isNight")) android.util.Log.i("FAUXTW", "night=" + i.getBooleanExtra("isNight", false) + " theme=" + i.getBooleanExtra("curThemeSupportsDayNight", false));
            return;
        }
        int l = i.getIntExtra("vol", 0) & 255;
        if (shown == null || l != level) { h.removeCallbacks(over); h.postDelayed(over, 2500); }
        level = l;
        if (shown != null) { shown.invalidate(); return; }
        shown = new View(c) {
            final Paint p = new Paint(1);
            @Override protected void onDraw(Canvas k) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFB000D0); k.drawRoundRect(9, 14, 692, 130, 8, 8, p);   /* violet : saute aux yeux s'il depasse */
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(-1); k.drawRoundRect(9, 14, 692, 130, 8, 8, p);
                p.setStyle(Paint.Style.FILL); int x = 160 + level * 400 / 30;
                p.setColor(0xFFBFC4CC); k.drawRect(160, 68, 560, 80, p); p.setColor(0xFF2B9BE8); k.drawRect(160, 68, x, 80, p); p.setColor(0xFFE8E8EC); k.drawCircle(x, 74, 19, p);
                p.setColor(-1); p.setTextSize(30); k.drawText("" + level, 610, 84, p);
            }
        };
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(700, 144, 0, 0, 2003 /* « systeme » pour Android, comme le 2008 du vrai ; 2002 passait pour une appli */, 40 | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP; p.y = i.getIntExtra("haut", 58); p.setFitInsetsTypes(0);
        w.addView(shown, p);
    }

    private static final Runnable open = () -> { if (camera != null) w.addView(camera, full()); }, image = () -> { picture = true; if (camera != null) camera.invalidate(); };
    private static WindowManager.LayoutParams full() {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1, 0, 0, 2002, 32 | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        p.setFitInsetsTypes(0);
        return p;
    }

    private static void camera(Context c, boolean on) {
        h.removeCallbacks(open); h.removeCallbacks(image);
        if (!on) { if (camera != null) gone(camera); camera = null; return; }
        if (camera != null) return;
        picture = false;
        camera = new View(c) {
            final Paint p = new Paint(1);
            @Override protected void onDraw(Canvas k) {
                if (picture) k.drawColor(0xFF2E8B3A);   /* vert : l'image de la camera */
                p.setColor(-1); k.drawRoundRect(40, 260, 100, 420, 20, 20, p);
            }
        };
        h.postDelayed(open, 200); h.postDelayed(image, 950);
    }

    private static void box(Context c, int ms, int bar) {
        h.removeCallbacks(boxOver); h.postDelayed(boxOver, ms);
        if (box != null) return;
        box = new View(c);
        box.setBackgroundColor(0xFFB000D0);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(920, 460, 0, 0, 2038, 32 | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, 1)   /* RadarService.FRadarView : memes nombres (32 seul, sans NOT_FOCUSABLE) */;
        p.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS; p.setFitInsetsTypes(0);   /* la barre du simulateur fait 24, celle de la voiture 58 : au milieu de ce qu'elle laisse */
        p.gravity = Gravity.TOP; p.y = (720 + bar - 460) / 2;
        w.addView(box, p);
    }
}
