package com.tw.carinfoservice;

import android.app.Service;
import android.content.*;
import android.os.*;
import android.util.Log;

/** Fausse voiture. Types des appels d'apres l'interface publique, ecrits a la main (et non repris de Car.java) pour verifier la lecture.
 *  Commandes : am broadcast -a fakecar --ef t 14.5 | --ez rev true | --ez porte true | --ez ceinture true | --ez muet true */
public class CarService extends Service {
    private IBinder cb;
    private float t = 14.5f;
    private boolean known = true, rev, door, belt;
    private static boolean mute;   // garde d'une connexion a l'autre
    private int tick;
    private final Handler h = new Handler(Looper.getMainLooper());
    interface W { void w(Parcel p); }

    void back(int code, W w) {
        if (cb == null || mute) return;
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try { d.writeInterfaceToken("com.tw.carinfoservice.CarServiceCallBack"); w.w(d); cb.transact(code, d, r, 0); r.readException(); }
        catch (Exception e) { Log.e("FAKE", "cb " + code, e); }
        finally { d.recycle(); r.recycle(); }
    }
    void fs(int code, float v, String u) { back(code, p -> { p.writeFloat(v); p.writeString(u); }); }
    void i(int code, int v) { back(code, p -> p.writeInt(v)); }

    void say() {
        fs(1, 13.8f, "V"); fs(4, 185320, "km"); fs(5, 540, "km"); fs(6, 6.4f, "L/100km"); fs(7, 5.25f, "L/100km"); fs(18, t, "\u2103"); fs(19, 96, "\u2103"); fs(20, 42.5f, "L");
        back(17, p -> { p.writeInt(90); p.writeString("\u2103"); });
        i(2, 1); i(9, belt ? 1 : 0); i(10, 0); i(11, 0); i(24, rev ? 1 : 0); i(25, door ? 1 : 0); i(26, 0); i(27, 0); i(65, 0); i(66, 0);
        back(47, p -> p.writeString("2027-03"));
        back(59, p -> { for (int k = 0; k < 16; k++) p.writeInt(k); });
        back(50, p -> { p.writeInt(1); p.writeInt(2); });
        back(63, p -> p.writeInt(0));
    }

    final Binder b = new Binder() {
        @Override protected boolean onTransact(int c, Parcel d, Parcel r, int f) throws RemoteException {
            if (c > 70) return super.onTransact(c, d, r, f);
            d.enforceInterface("com.tw.carinfoservice.CarServiceAidl");
            if (c < 4 || c == 47) Log.i("FAKE", "car " + c);
            if (c == 46 || c > 61) Log.e("FAKE", "APPEL INTERDIT " + c);
            if (c == 1) cb = d.readStrongBinder();
            if (c == 2) cb = null;
            r.writeNoException();
            switch (c) {
                case 1: case 2: break;
                case 3: h.post(CarService.this::say); break;
                case 4: r.writeFloat(13.8f); break;
                case 7: r.writeIntArray(new int[]{185320, 0}); break;
                case 8: r.writeIntArray(null); break;
                case 9: case 10: case 23: case 24: case 29: case 30: case 31: case 32: case 61: r.writeFloat(-1); break;
                case 18: r.writeIntArray(new int[]{0, 72}); break;
                case 19: r.writeInt(2150); break;
                case 20: r.writeFloatArray(new float[]{90, 0, 1}); break;
                case 21: r.writeFloatArray(new float[]{known ? 1 : 0, t, 0}); break;
                case 22: r.writeFloatArray(new float[]{-1, -1}); break;
                case 28: r.writeInt(door ? 1 : 0); break;
                case 37: r.writeFloatArray(new float[]{2.3f, 2.3f, 2.1f, 2.1f}); break;
                case 47: break;
                default: r.writeInt(-1);
            }
            return true;
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent x) {
                if (x.hasExtra("t")) { t = x.getFloatExtra("t", 0); known = true; }
                rev = x.getBooleanExtra("rev", rev); door = x.getBooleanExtra("porte", door); belt = x.getBooleanExtra("ceinture", belt); mute = x.getBooleanExtra("muet", mute);
                say();
            }
        }, new IntentFilter("fakecar"), 2);
        h.post(new Runnable() { @Override public void run() { i(16, 1800 + tick * 37 % 900); i(15, 60 + tick++ % 20); h.postDelayed(this, 200); } });
    }
    @Override public IBinder onBind(Intent i) { return b; }
}