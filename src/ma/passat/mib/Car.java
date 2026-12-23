package ma.passat.mib;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageInfo;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * What the car says of itself, decoded from its CAN bus by the unit's own service (com.tw.carinfoservice, Topway).
 * Raw binder calls, no AIDL. Listens and reads only. Never call 46 closureData, 63 pauseData, 64 updateApk: they act on the unit.
 */
final class Car implements ServiceConnection {
    private static final String PKG = "com.tw.carinfoservice", CMD = PKG + ".CarServiceAidl", CB = PKG + ".CarServiceCallBack";
    private static final int REGISTER = 1, UNREGISTER = 2, REQUEST = 3, GET_DATA = 47;

    /** One value. push: number and content of the callback (f number, i integer, b yes / no, s text); get: number and type of the reading (F and I are arrays). */
    static final class Info {
        final String name;
        final int push, get;
        final String pushed;
        final char got;
        volatile String sent, read;   // null until the car has given one
        Info(String name, int push, String pushed, int get, char got) { this.name = name; this.push = push; this.pushed = pushed; this.get = get; this.got = got; }
    }

    final Info[] infos = {
            new Info("Régime", 16, "i", 19, 'i'), new Info("Vitesse", 15, "i", 18, 'I'), new Info("Rapport", 8, "i", 11, 'i'),
            new Info("Eau", 17, "is", 20, 'F'), new Info("Huile", 19, "fs", 22, 'F'), new Info("Boîte", 30, "fs", 30, 'f'),
            new Info("Air admission", 31, "fs", 31, 'f'), new Info("Pression air", 32, "fs", 32, 'f'), new Info("Turbo", 33, "fs", 33, 'i'),
            new Info("Charge moteur", 43, "fs", 40, 'i'), new Info("Accélérateur", 41, "fs", 38, 'i'), new Info("Extérieur", 18, "fs", 21, 'F'),

            new Info("Batterie", 1, "fs", 4, 'f'), new Info("Batterie (auto)", 29, "fs", 29, 'f'), new Info("Alerte batterie", 23, "b", 26, 'i'),
            new Info("Carburant", 20, "fs", 23, 'f'), new Info("Autonomie", 5, "fs", 8, 'I'), new Info("Conso moy.", 6, "fs", 9, 'f'),
            new Info("Conso inst.", 7, "fs", 10, 'f'), new Info("Conso trajet", 62, "fs", 61, 'f'), new Info("Distance trajet", 64, "fs", 0, 'i'),
            new Info("Durée trajet", 3, "i", 6, 'i'), new Info("Kilométrage", 4, "fs", 7, 'I'), new Info("Entretien km", 46, "fs", 43, 'I'),

            new Info("Ceinture cond.", 9, "b", 12, 'i'), new Info("Ceinture pass.", 10, "b", 13, 'i'), new Info("Frein à main", 11, "b", 14, 'i'),
            new Info("Porte av. g.", 25, "b", 0, 'i'), new Info("Porte av. d.", 26, "b", 0, 'i'), new Info("Porte ar. g.", 65, "b", 0, 'i'),
            new Info("Porte ar. d.", 66, "b", 0, 'i'), new Info("Coffre", 27, "b", 0, 'i'), new Info("Portes (code)", 0, "", 28, 'i'),
            new Info("Marche arrière", 24, "b", 27, 'i'), new Info("Alerte huile", 48, "b", 45, 'i'), new Info("Lave-glace", 58, "b", 57, 'i'),

            new Info("Phares", 2, "b", 5, 'i'), new Info("Cligno. gauche", 12, "b", 15, 'i'), new Info("Cligno. droit", 13, "b", 16, 'i'),
            new Info("Warnings", 14, "b", 17, 'i'), new Info("Volant", 42, "fs", 39, 'i'), new Info("Trajectoire", 60, "i", 59, 'i'),
            new Info("Pneu av. g.", 37, "fs", 0, 'i'), new Info("Pneu av. d.", 38, "fs", 0, 'i'), new Info("Pneu ar. g.", 39, "fs", 0, 'i'),
            new Info("Pneu ar. d.", 40, "fs", 0, 'i'), new Info("Pneus", 0, "", 37, 'F'), new Info("Entretien", 47, "s", 44, 'i'),
    };

    private final Context c;
    private final ScheduledExecutorService io = Executors.newSingleThreadScheduledExecutor();
    private volatile IBinder svc;
    private boolean bound;
    private volatile String trouble;

    Car(Context c) { this.c = c.getApplicationContext(); }

    void open() {
        try {
            bound = c.bindService(new Intent(PKG + ".CarService.Bind").setPackage(PKG), this, Context.BIND_AUTO_CREATE);
            if (!bound) trouble = "Service absent";
        } catch (Exception e) { trouble = "Réinstallez VW Launcher"; }   // Android only grants the access when the service was there first
        io.scheduleWithFixedDelay(this::readAll, 1, 1, TimeUnit.SECONDS);
    }

    void close() {
        IBinder b = svc;
        svc = null;
        io.execute(() -> call(b, UNREGISTER, true, ' '));
        io.shutdown();   // the goodbye still goes, the readings stop
        try { c.unbindService(this); } catch (Exception ignored) { }   // was never bound
    }

    @Override public void onServiceConnected(ComponentName n, IBinder b) {
        if (io.isShutdown()) return;
        svc = b;
        io.execute(() -> {
            call(b, REGISTER, true, ' ');
            call(b, REQUEST, false, ' ');
            call(b, GET_DATA, false, ' ');
        });
    }

    @Override public void onServiceDisconnected(ComponentName n) { svc = null; }   // Android binds it again by itself

    /** The service only speaks when something changes: reading as well shows what it knew before we came. */
    private void readAll() {
        IBinder b = svc;
        if (b == null) return;
        for (Info i : infos) if (i.get > 0) i.read = call(b, i.get, false, i.got);
    }

    private String call(IBinder b, int code, boolean withCallback, char type) {
        if (b == null) return null;
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(CMD);
            if (withCallback) d.writeStrongBinder(callback);
            if (!b.transact(code, d, r, 0)) return null;
            r.readException();
            switch (type) {
                case 'i': return show(r.readInt());
                case 'f': return show(r.readFloat());
                case 'I': {
                    int[] a = r.createIntArray();
                    float[] f = new float[a == null ? 0 : a.length];
                    for (int i = 0; i < f.length; i++) f[i] = a[i];
                    return show(f);
                }
                case 'F': { float[] f = r.createFloatArray(); return show(f == null ? new float[0] : f); }
                default: return null;
            }
        } catch (Exception e) { return null; }   // service gone, or a version without that call
        finally { d.recycle(); r.recycle(); }
    }

    private final Binder callback = new Binder() {
        @Override protected boolean onTransact(int code, Parcel d, Parcel reply, int flags) throws RemoteException {
            if (code == INTERFACE_TRANSACTION) { reply.writeString(CB); return true; }
            if (code < FIRST_CALL_TRANSACTION || code > LAST_CALL_TRANSACTION) return super.onTransact(code, d, reply, flags);
            d.enforceInterface(CB);
            for (Info i : infos) if (i.push == code) {
                StringBuilder s = new StringBuilder();
                for (char t : i.pushed.toCharArray()) {
                    String v = t == 'f' ? number(d.readFloat()) : t == 'i' ? number(d.readInt()) : t == 'b' ? (d.readInt() != 0 ? "oui" : "non") : d.readString();
                    if (v != null && !v.isEmpty()) s.append(s.length() > 0 ? " " : "").append(v);
                }
                i.sent = s.toString();
            }
            if (reply != null) reply.writeNoException();
            return true;
        }
    };

    /** Null when every value is -1, the service's "unknown". The rest as it comes: the point is to see it raw. */
    static String show(float... f) {
        StringBuilder s = new StringBuilder();
        boolean known = false;
        for (float v : f) {
            known |= v != -1 && !Float.isNaN(v);
            s.append(s.length() > 0 ? " · " : "").append(number(v));
        }
        return known ? s.toString() : null;
    }

    static String number(float v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.FRANCE, "%.2f", v).replaceAll("0$", "");
    }

    String state() { return svc != null ? "Connecté" : trouble != null ? trouble : "Connexion…"; }

    boolean connected() { return svc != null; }

    /** The unit's car programs and their versions: they tell which decoder this car was given. */
    String programs() {
        StringBuilder s = new StringBuilder();
        for (PackageInfo p : c.getPackageManager().getInstalledPackages(0))
            if (p.packageName.startsWith("com.tw.car")) s.append(s.length() > 0 ? "   " : "").append(p.packageName).append(" ").append(p.versionName);
        return s.length() == 0 ? "Aucun programme voiture sur cet écran" : s.toString();
    }
}
