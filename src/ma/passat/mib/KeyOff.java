package ma.passat.mib;

import android.content.*;
import android.os.*;

/**
 * For the diagnostic: how long the unit goes on after the engine and the key, the last three times. It only listens.
 * Written as it goes, since the unit may stop the app without a word. Kept in a file of its own: it is written twice a second.
 * It is what Android knows: the light of the panel may be cut earlier by the unit itself.
 */
final class KeyOff {
    private static final int KEPT = 3, EVERY = 500, MOST = 180_000;
    private static final int BLIP = 3000;   // the starter makes the key signal drop: not a real stop
    private static final String SLEEP = "com.unisound.intent.action.DO_SLEEP";

    private final Context c;
    private final SharedPreferences store;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean on;                     // measuring
    private long at, slept;                 // uptime at the key, and time spent asleep before it: uptime does not move during the sleep
    private long dark, sleep, key, bye;     // 0 = not seen
    private String engine;                  // how its end was known, null = it was not
    private String clock, before;
    private final java.util.TreeMap<Integer, Long> last = new java.util.TreeMap<>();   // when each kind of message was heard last
    private final StringBuilder words = new StringBuilder();
    private int many;

    /** One for the whole app: Android sometimes makes two copies of the home screen, each would write its own. */
    private static KeyOff it;
    static KeyOff of(Context c) { return it == null ? it = new KeyOff(c.getApplicationContext()) : it; }
    private KeyOff(Context c) { this.c = c; store = c.getSharedPreferences("keyoff", 0); }

    private final BroadcastReceiver signs = new BroadcastReceiver() {
        @Override public void onReceive(Context x, Intent i) {
            if (SLEEP.equals(i.getAction())) { if (sleep == 0) sleep = since(); } else if (dark == 0) dark = since();
            write(since(), "");
        }
    };

    private final Runnable beat = new Runnable() {
        @Override public void run() {
            if (asleep() - slept > 1000) { stop(); return; }   // it slept and is back: the measure ended with the last beat
            if (dark == 0 && !((PowerManager) c.getSystemService(Context.POWER_SERVICE)).isInteractive()) dark = since();
            long ms = since();
            write(ms, "");
            if (ms < MOST) ui.postDelayed(this, EVERY); else stop();
        }
    };

    private long since() { return Math.max(1, SystemClock.uptimeMillis() - at); }
    private static long asleep() { return SystemClock.elapsedRealtime() - SystemClock.uptimeMillis(); }

    /** The engine has stopped. rpm: what the car goes on saying, NaN = it went quiet. */
    void engine(float rpm) {
        if (on) return;
        begin();
        engine = Float.isNaN(rpm) || rpm >= 400 ? "voiture muette" : "0 tr/min";
        beat.run();
    }

    /** Our goodbye is on the screen. */
    void shown() { if (on && bye == 0) { bye = since(); write(since(), ""); } }

    /** What the car says once the engine is off: the first word of each kind after 2.5 s without any. The only way to know what tells that the key comes and goes. */
    void heard(int kind, byte[] b) {
        if (!on) return;
        long now = since();
        Long was = last.put(kind, now);
        if (was != null && now - was < 2500 || ++many > 14) return;
        words.append(words.length() == 0 ? "" : " | ").append(kind).append(" à ").append(s(now));
        for (int i = 0; i < b.length && i < 6; i++) words.append(i == 0 ? " (" : " ").append(String.format("%02X", b[i]));
        words.append(')');
        say();
    }

    /** Our goodbye is gone, and why. */
    void closed(String why) { if (on) { words.append(words.length() == 0 ? "" : " | ").append("au revoir retiré à ").append(s(since())).append(" : ").append(why); say(); } }

    private void say() { store.edit().putString("said", clock + " : " + words).apply(); }

    /** The unit says that the key is off. */
    void off() {
        if (!on) { begin(); key = 1; beat.run(); }
        else if (key == 0) { key = since(); write(since(), ""); }
    }

    private void begin() {
        on = true;
        at = SystemClock.uptimeMillis();
        slept = asleep();
        dark = sleep = key = bye = 0;
        engine = null;
        last.clear();
        words.setLength(0);
        many = 0;
        clock = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.FRANCE).format(new java.util.Date());
        String[] old = store.getString("log", "").split("\n");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < old.length && i < KEPT - 1; i++) if (!old[i].isEmpty()) b.append('\n').append(old[i]);
        before = b.toString();
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(SLEEP);
        if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(signs, f, Context.RECEIVER_EXPORTED); else c.registerReceiver(signs, f);
    }

    /** The key is back. */
    void back() {
        if (!on) return;
        if (asleep() - slept <= 1000) {
            long ms = since();
            if (ms < BLIP && dark == 0) store.edit().putString("log", before.trim()).apply();
            else write(ms, ", contact remis");
        }
        stop();
    }

    private void stop() {
        on = false;
        ui.removeCallbacks(beat);
        c.unregisterReceiver(signs);
    }

    private void write(long ms, String end) {
        store.edit().putString("log", clock + " : " + (engine == null ? "" : "moteur arrêté (" + engine + "), contact " + (key == 0 ? "pas coupé" : "coupé à " + s(key)) + ", ") + "au revoir " + (bye == 0 ? "non" : "à " + s(bye)) + ", écran " + (dark == 0 ? "allumé" : "éteint à " + s(dark)) + (sleep == 0 ? "" : ", veille à " + s(sleep))
                + ", actif " + (ms >= MOST ? "plus de " : "") + s(ms) + end + before).apply();
    }

    private static String s(long ms) { return String.format(java.util.Locale.FRANCE, "%.1f s", ms / 1000f); }

    String report() {
        String log = store.getString("log", "").trim();
        return "\nEXTINCTION" + (log.isEmpty() ? " : pas encore vue" : "\n" + log) + (store.contains("said") ? "\nDit par la voiture après l'arrêt, " + store.getString("said", "") : "");
    }
}
