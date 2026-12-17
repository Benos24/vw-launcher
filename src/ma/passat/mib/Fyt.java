package ma.passat.mib;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;

/**
 * FYT head-unit service (com.syu.ms), the same one the stock launchers use.
 * Raw binder calls so we need no AIDL files: toolkit code 1 = getRemoteModule(id);
 * module code 1 = cmd(code, int[], float[], String[]), code 3 = register(callback, code, 1).
 * Sound module 4: cmd 0 with -1 / -2 = volume up / down; update 0 = volume, 3 = mute.
 */
final class Fyt implements ServiceConnection {
    interface Listener { void onSound(int volume, boolean muted); }

    private static final String TOOLKIT = "com.syu.ipc.IRemoteToolkit", MODULE = "com.syu.ipc.IRemoteModule",
            CALLBACK = "com.syu.ipc.IModuleCallback";
    private static final int SOUND = 4, U_VOLUME = 0, U_MUTE = 3;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private IBinder sound;
    int volume = -1;
    boolean muted;

    Fyt(Listener l) { listener = l; }

    /** False when the unit has no FYT service (emulator, other brand). */
    boolean bind(Context c) {
        try {
            return c.bindService(new Intent("com.syu.ms.toolkit").setPackage("com.syu.ms"), this, Context.BIND_AUTO_CREATE);
        } catch (Exception e) { return false; }
    }

    boolean ready() { return sound != null; }

    void volumeUp() { if (!muted) cmd(-6); cmd(-1); }   // same sequence as the stock launcher
    void volumeDown() { if (!muted) cmd(-6); cmd(-2); }

    @Override public void onServiceConnected(ComponentName n, IBinder toolkit) {
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(TOOLKIT);
            d.writeInt(SOUND);
            toolkit.transact(1, d, r, 0);
            r.readException();
            sound = r.readStrongBinder();
            register(U_VOLUME);
            register(U_MUTE);
        } catch (Exception e) {
            sound = null;
        } finally { d.recycle(); r.recycle(); }
    }

    @Override public void onServiceDisconnected(ComponentName n) { sound = null; }

    private void cmd(int value) {
        if (sound == null) return;
        Parcel d = Parcel.obtain();
        try {
            d.writeInterfaceToken(MODULE);
            d.writeInt(0);
            d.writeIntArray(new int[]{value});
            d.writeFloatArray(null);
            d.writeStringArray(null);
            sound.transact(1, d, null, IBinder.FLAG_ONEWAY);
        } catch (Exception ignored) {
        } finally { d.recycle(); }
    }

    private void register(int code) throws Exception {
        Parcel d = Parcel.obtain();
        try {
            d.writeInterfaceToken(MODULE);
            d.writeStrongBinder(callback);
            d.writeInt(code);
            d.writeInt(1);
            sound.transact(3, d, null, IBinder.FLAG_ONEWAY);
        } finally { d.recycle(); }
    }

    private final Binder callback = new Binder() {
        @Override protected boolean onTransact(int code, Parcel d, Parcel reply, int flags) throws android.os.RemoteException {
            if (code != 1) return super.onTransact(code, d, reply, flags);
            d.enforceInterface(CALLBACK);
            int update = d.readInt();
            int[] ints = d.createIntArray();
            if (ints != null && ints.length > 0) {
                if (update == U_VOLUME) volume = ints[0];
                else if (update == U_MUTE) muted = ints[0] == 1;
                else return true;
                ui.post(() -> listener.onSound(volume, muted));
            }
            return true;
        }
    };

    /**
     * Opens an app in a floating window over the given screen rectangle (FYT "PIP"),
     * the way the stock launchers put the map in their tile.
     */
    static void openInWindow(Context c, String pkg, int left, int top, int right, int bottom) throws Exception {
        setprop("sys.lsec.pip_rect", left + " " + top + " " + right + " " + bottom);
        setprop("sys.lsec.force_pip", "true");
        Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) throw new IllegalStateException("no launcher activity");
        c.startActivity(i.putExtra("force_pip", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    // setprop through the shell: the unit's policy decides, and no hidden API is needed.
    private static void setprop(String k, String v) throws Exception {
        Runtime.getRuntime().exec(new String[]{"setprop", k, v}).waitFor();
    }

    /** Play/pause/next/prev for the FYT Music app, which also works while it is closed. */
    static boolean syuMusic(Context c, String action) {
        try {
            return c.startService(new Intent(action).setComponent(new ComponentName("com.syu.music", "com.syu.music.MService"))) != null;
        } catch (Exception e) { return false; }
    }
}
