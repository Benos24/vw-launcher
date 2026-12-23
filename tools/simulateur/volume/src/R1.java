package com.tw.service;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;

/** Faux com.tw.service. Panneau d'apres la photo de l'ecran : 700 de large, sous la barre d'origine (58), 144 de haut ; 2,5 s depuis son ouverture, sans etre prolonge (comme le vrai). */
public class R1 extends BroadcastReceiver {
    static View shown; static int level;
    static final Handler h = new Handler(Looper.getMainLooper());
    @Override public void onReceive(Context c, Intent i) {
        if (!i.hasExtra("vol")) {
            if (i.hasExtra("isNight")) android.util.Log.i("FAUXTW", "night=" + i.getBooleanExtra("isNight", false) + " theme=" + i.getBooleanExtra("curThemeSupportsDayNight", false));
            return;
        }
        level = i.getIntExtra("vol", 0) & 255;
        if (shown != null) { shown.invalidate(); return; }
        final WindowManager w = (WindowManager) c.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        shown = new View(c.getApplicationContext()) {
            final Paint p = new Paint(1);
            @Override protected void onDraw(Canvas k) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF050507); k.drawRoundRect(9, 14, 692, 130, 8, 8, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(-1); k.drawRoundRect(9, 14, 692, 130, 8, 8, p);
                Path s = new Path(); s.moveTo(44, 62); s.lineTo(58, 62); s.lineTo(78, 44); s.lineTo(78, 102); s.lineTo(58, 84); s.lineTo(44, 84); s.close(); k.drawPath(s, p);
                k.drawArc(74, 56, 98, 90, -60, 120, false, p);
                p.setStyle(Paint.Style.FILL); int x = 160 + level * 400 / 30;
                p.setColor(0xFFBFC4CC); k.drawRect(160, 68, 560, 80, p); p.setColor(0xFF2B9BE8); k.drawRect(160, 68, x, 80, p); p.setColor(0xFFE8E8EC); k.drawCircle(x, 74, 19, p);
                p.setColor(-1); p.setTextSize(30); k.drawText("" + level, 610, 84, p);
            }
        };
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(700, 144, 0, 0, 2002, 40, 1);
        p.gravity = Gravity.TOP; p.y = 58 - 24;   /* la barre du simulateur fait 24 */
        w.addView(shown, p);
        h.postDelayed(new Runnable() { public void run() { w.removeView(shown); shown = null; } }, 2500);
    }
}
