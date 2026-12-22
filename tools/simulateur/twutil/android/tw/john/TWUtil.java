package android.tw.john;

import android.content.*;
import android.os.Handler;

/**
 * Fausse classe du constructeur, pour l'émulateur seulement (jamais dans l'APK publié).
 * am broadcast -a fausse.radio --ei freq 10030 [--es rds "HIT RADIO"]
 */
public class TWUtil {
    private Handler h;
    private final BroadcastReceiver r = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            h.obtainMessage(1025, 1, i.getIntExtra("band", 0)).sendToTarget();
            h.obtainMessage(1025, 2, i.getIntExtra("freq", 0)).sendToTarget();
            if (i.hasExtra("rds")) h.obtainMessage(1028, 0, 0, i.getStringExtra("rds")).sendToTarget();
        }
    };
    public TWUtil(int n) { }
    public int open(short[] s) { return 0; }
    public void start() { }
    public void addHandler(String n, Handler x) throws Exception {
        h = x;
        ((Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null)).registerReceiver(r, new IntentFilter("fausse.radio"), 2);
    }
    public int write(int a, int b) { return 0; }
    public int write(int a, int b, int c) { return 0; }
    public void stop() { }
    public void close() { }
}
