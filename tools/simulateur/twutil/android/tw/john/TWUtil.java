package android.tw.john;

import android.content.*;
import android.os.Handler;

/**
 * Fausse classe du constructeur, pour l'émulateur seulement (jamais dans l'APK publié).
 * am broadcast -a fausse.radio --ei freq 10030 [--es rds "HIT RADIO"]
 * Voiture (page Infos voiture) : répond 18 °C, 13,45 V, 831 tr/min ; am broadcast -a fausse.radio --ei trame 56 envoie une trame 1281.
 * Moniteur : am broadcast -a fausse.radio --ei rouler 1 (boucle de 40 s) ou --ei rouler 87 (vitesse fixe) [--ei litres 8] [--ei etat 192] [--ei rythme 100] (ms entre deux messages) ; --ei rouler 0 arrête tout.
 * Portes, climatisation, radar : am broadcast -a fausse.radio --ei boite 33 --es octets "45 74 05 0a 21" (65 portes : 01 xx ; 33 clim ; 34 radar arrière, 35 avant ; 37 son).
 * Comme la Passat (messages à part) : --ei message 1285 --es octets "40" (portes : 40 av. g., 80 av. d., 10 ar. g., 20 ar. d., 08 coffre) ; 1289 clim "44 74 0F 0F 00 00" ; 1287 radar "FF 20 40 FF 64 FF FF FF FF 64".
 * Température de la barre du bas, en dixièmes de degré : am broadcast -a fausse.radio --ei dehors 190 ; volume : --ei vol 12 (panneau : fausse appli volume)
 */
public class TWUtil {
    private Handler h;
    private int retard = 40, vol, rouler, litres, etat, rythme = 200;
    private long depart;
    private double km = 142380;
    /** rouler 1 : 0 a 130, puis freinage, en boucle de 40 s ; 2 : a l arret, coups d accelerateur ; -1 : moteur coupe, le boitier dit 0 tr/min ; autre valeur : vitesse fixe en km/h. etat : octet de la trame 1 (32 = tout va bien, 192 = ceinture, lave-glace, frein). */
    private final Runnable route = new Runnable() { @Override public void run() { dire(); h.postDelayed(this, rythme); } };
    private int reponse = 1; private byte[] dernier;
    private void dire() {
            double s = (android.os.SystemClock.elapsedRealtime() - depart) / 1000. % 40;
            double v = rouler == 2 || rouler == -1 ? 0 : rouler > 1 ? rouler : s < 4 ? 0 : s < 20 ? Math.min(130, (s - 4) * 9.4) : s < 30 ? 90 + 40 * Math.exp(20 - s) : Math.max(0, 90 - (s - 30) * 12);
            double[] r = {121.2, 71.7, 45.5, 31.5, 23.6, 19.6};
            int g = v < 25 ? 0 : v < 45 ? 1 : v < 65 ? 2 : v < 85 ? 3 : v < 105 ? 4 : 5, t = rouler == -1 ? 0 : rouler == 2 ? (int) (1200 + 400 * Math.sin(s * 2)) : v < 7 ? 830 : (int) (v * r[g]), x = gros ? (int) Math.round(v) * 100 : (int) (v * 100), b = v < 1 ? 1390 : 1410;
            km += v / 3600 * rythme / 1000;
            int k = (int) km;
            h.obtainMessage(1281, 65, 13, dernier = new byte[]{2, (byte) (t >> 8), (byte) t, (byte) (x >> 8), (byte) x, (byte) (b >> 8), (byte) b, 0, (byte) 170, (byte) (k >> 16), (byte) (k >> 8), (byte) k, (byte) litres}).sendToTarget();
    }
    private boolean gros;   // --ez gros true --ei rythme 600 : comme la Passat, vitesse au km/h pres
    private boolean sourde; private int avant = -1;
    /** Comme la Passat (diagnostic du 24 decembre 2026) : l'etat vient si on le demande, sinon seulement a un changement (suppose). --ez sourde true : ne repond jamais. */
    public int write(int a, int b, int c, Object o) {
        if (a == 40730) { android.util.Log.i("FAUXTW", "commande " + a + " " + b + " " + c + " " + o); return 0; }   // jamais executee, seulement notee
        byte[] q = (byte[]) o;
        android.util.Log.i("FAUXTW", "boitier " + a + " " + b + " " + c + " " + java.util.Arrays.toString(q));
        if (h != null && b == 198) { h.sendMessageDelayed(h.obtainMessage(1281, 37, 1, new byte[]{q[1]}), 80); return 0; }   // son du radar
        if (h == null || rouler == 0 || sourde || a != 1281 || b != 144 || q[0] != 65) return 0;
        if (q[1] == 2) {   // essai du diagnostic. --ei reponse 0 : ignore, 1 : valeur neuve, 2 : repete la derniere, 3 : se bloque
            if (reponse == 3) h.removeCallbacks(route);
            else if (reponse == 2) h.sendMessageDelayed(h.obtainMessage(1281, 65, 13, dernier), 100);
            else if (reponse == 1) h.postDelayed(new Runnable() { @Override public void run() { dire(); } }, 100);
            return 0;
        }
        avant = etat;
        h.sendMessageDelayed(h.obtainMessage(1281, 65, 2, new byte[]{q[1], (byte) (q[1] == 1 ? etat : 0)}), 60);
        return 0;
    }
    private final BroadcastReceiver r = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (i.hasExtra("dehors")) { int t = i.getIntExtra("dehors", 0); h.obtainMessage(1281, 65, 13, new byte[]{2, 6, 0x19, 0x1F, 0x40, 5, 0x5F, (byte) (t >> 8), (byte) t, 2, 0x64, 0x32, 12}).sendToTarget(); return; }
            if (i.hasExtra("rouler")) { rouler = i.getIntExtra("rouler", 0); litres = i.getIntExtra("litres", 42); etat = i.getIntExtra("etat", 32); rythme = i.getIntExtra("rythme", 200); gros = i.getBooleanExtra("gros", false); reponse = i.getIntExtra("reponse", 1); h.removeCallbacks(route); depart = android.os.SystemClock.elapsedRealtime(); if (i.hasExtra("sourde")) sourde = i.getBooleanExtra("sourde", false); if (rouler != 0) { h.post(route); if (etat != avant && avant >= 0 && !sourde) h.obtainMessage(1281, 65, 2, new byte[]{1, (byte) etat}).sendToTarget(); avant = etat; } return; }
            if (i.hasExtra("retard")) { retard = i.getIntExtra("retard", 40); return; }
            if (i.hasExtra("vol")) { vol = i.getIntExtra("vol", 0); h.obtainMessage(515, vol, 30).sendToTarget(); return; }
            if (i.hasExtra("phares")) { h.obtainMessage(516, i.getIntExtra("phares", 0), 0).sendToTarget(); return; }
            if (i.hasExtra("message")) { String[] s = i.getStringExtra("octets").trim().split(" +"); byte[] b = new byte[s.length]; for (int k = 0; k < b.length; k++) b[k] = (byte) Integer.parseInt(s[k], 16); h.obtainMessage(i.getIntExtra("message", 0), 0, b.length, b).sendToTarget(); return; }
            if (i.hasExtra("boite")) { String[] s = i.getStringExtra("octets").trim().split(" +"); byte[] b = new byte[s.length]; for (int k = 0; k < b.length; k++) b[k] = (byte) Integer.parseInt(s[k], 16); h.obtainMessage(1281, i.getIntExtra("boite", 0), b.length, b).sendToTarget(); return; }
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
        if (h != null && a == 515) {   // volume ou muet ; --ei retard 1500 : reponse lente
            android.util.Log.i("FAUXTW", "volume " + b + " " + c);
            if (b == 1) vol = c; else if (b == 0) vol = c == 1 ? vol | Integer.MIN_VALUE : vol & Integer.MAX_VALUE;
            h.sendMessageDelayed(h.obtainMessage(515, vol, 30 | Integer.MIN_VALUE), retard);   // discret : la voiture confirme sans ouvrir son panneau (video du 24 decembre 2026)
        }
        return 0;
    }
    public void stop() { try { ((Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null)).unregisterReceiver(r); } catch (Exception ignored) { } }
    public void close() { }
}
