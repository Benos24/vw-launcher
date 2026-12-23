package com.tw.service;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.TextView;

/** Faux com.tw.service : note les demandes jour / nuit ; am broadcast -a fausse.radio --ei vol 12 montre le panneau de volume 2,5 s, sous nos fenetres comme le vrai. */
public class R1 extends BroadcastReceiver {
    static View shown;
    static final Handler h = new Handler(Looper.getMainLooper());
    @Override public void onReceive(Context c, Intent i) {
        if (!i.hasExtra("vol")) {
            if (i.hasExtra("isNight")) android.util.Log.i("FAUXTW", "night=" + i.getBooleanExtra("isNight", false) + " theme=" + i.getBooleanExtra("curThemeSupportsDayNight", false));
            return;
        }
        final WindowManager w = (WindowManager) c.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        h.removeCallbacksAndMessages(null);
        if (shown == null) {
            TextView t = new TextView(c.getApplicationContext());
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(Color.BLACK); g.setStroke(3, Color.WHITE); g.setCornerRadius(8);
            t.setBackground(new android.graphics.drawable.InsetDrawable(g, 9, 14, 8, 18)); /* bord transparent, mesure sur la photo de l ecran */ t.setTextColor(Color.WHITE); t.setTextSize(40); t.setGravity(Gravity.CENTER);
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(700, 153, 0, 0, 2002, 40, 1);
            p.gravity = Gravity.TOP;
            w.addView(shown = t, p);
        }
        ((TextView) shown).setText("VOLUME  " + i.getIntExtra("vol", 0));
        h.postDelayed(new Runnable() { public void run() { w.removeView(shown); shown = null; } }, 2500);
    }
}