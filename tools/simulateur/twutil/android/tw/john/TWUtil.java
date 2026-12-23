package android.tw.john;

import android.content.*;
import android.os.Handler;

/**
 * Fausse classe du constructeur, pour l'émulateur seulement (jamais dans l'APK publié).
 * am broadcast -a fausse.radio --ei freq 10030 [--es rds "HIT RADIO"]
 * Voiture (page Infos voiture) : répond 18 °C, 13,45 V, 831 tr/min ; am broadcast -a fausse.radio --ei trame 56 envoie une trame 1281.
 * Température de la barre du bas, en dixièmes de degré : am broadcast -a fausse.radio --ei dehors 190 ; volume : --ei vol 12 (panneau : fausse appli volume)
 */
public class TWUtil {
    private Handler h;
    private int vol;
    private final BroadcastReceiver r = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (i.hasExtra("dehors")) { int t = i.getIntExtra("dehors", 0); h.obtainMessage(1281, 65, 13, new byte[]{2, 6, 0x19, 0x1F, 0x40, 5, 0x5F, (byte) (t >> 8), (byte) t, 2, 0x64, 0x32, 12}).sendToTarget(); return; }
            if (i.hasExtra("vol")) { vol = i.getIntExtra("vol", 0); h.obtainMessage(515, vol, 30).sendToTarget(); return; }
            if (i.hasExtra("trame")) { h.obtainMessage(1281, i.getIntExtra("trame", 0), 3, new byte[]{1, (byte) 0xA5, 0}).sendToTarget(); return; }
            h.obtainMessage(1025, 1, i.getIntExtra("band", 0)).sendToTarget();
            h.obtainMessage(1025, 2, i.getIntExtra("freq", 0)).sendToTarget();
            if (i.hasExtra("rds")) h.obtainMessage(1028, 0, 0, i.getStringExtra("rds")).sendToTarget();
        }
    };
    public TWUtil() { }
    public TWUtil(int n) { }
    public int open(short[] s) { return 0; }
    public void start() { }
    public void addHandler(String n, Handler x) throws Exception {
        h = x;
        ((Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null)).registerReceiver(r, new IntentFilter("fausse.radio"), 2);
    }
    public int write(int a, int b) {
        if (h != null && a == 1288) h.obtainMessage(1288, 0, 2, new byte[]{0, 18}).sendToTarget();
        if (h != null && a == 1292) h.obtainMessage(1292, 0, 2, new byte[]{5, 65}).sendToTarget();
        return 0;
    }
    public int write(int a, int b, int c) {
        if (h != null && a == 1291 && b == 2) h.obtainMessage(1291, 0, 831).sendToTarget();
        if (h != null && a == 515) {   // volume ou muet : l'ecran repond et ouvre son panneau
            android.util.Log.i("FAUXTW", "volume " + b + " " + c);
            if (b == 1) vol = c; else if (b == 0) vol = c == 1 ? vol | Integer.MIN_VALUE : vol & Integer.MAX_VALUE;
            h.sendMessageDelayed(h.obtainMessage(515, vol, 30), 40);
            try { ((Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null)).sendBroadcast(new Intent("fausse.radio").setClassName("com.tw.service", "com.tw.service.R1").putExtra("vol", vol)); } catch (Exception ignored) { }
        }
        return 0;
    }
    public void stop() { try { ((Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null)).unregisterReceiver(r); } catch (Exception ignored) { } }
    public void close() { }
}
