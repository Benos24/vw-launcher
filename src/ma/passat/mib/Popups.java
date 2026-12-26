package ma.passat.mib;

import android.graphics.Rect;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;

/**
 * Our windows for the doors, the air conditioning, the parking sensors and, over another app, the volume. They open on the messages that open the
 * unit's own, and lie over those: windows of the accessibility service pass over every other one. Without that service, the unit keeps its own.
 * They close by themselves after the time the unit uses, or at a touch.
 */
final class Popups {
    private static final String[] KEYS = {"pop_climate", "pop_sensors", "pop_doors", "pop_volume"};
    private static final int SENSORS_MS = 3000, SHUT_MS = 1000, VOLUME_MS = 2500;   // read in com.tw.reverse and com.tw.service

    private final MainActivity a;
    private final Tw tw;
    private Popup shown, volume;
    private Sheet sheet, volumeSheet;
    private int what = -1;
    private long climateUntil, sensorsUntil, nearUntil, doorsUntil, volumeUntil, ownUntil;
    private boolean sensorsShut, doorsShut;                   // closed by a finger: until the sensors have been silent, until another door moves
    private int climates, doors, sensors;                     // for the diagnostic

    Popups(MainActivity a, Tw tw) { this.a = a; this.tw = tw; }

    static int style(android.content.Context c, int what) { return Apps.prefs(c).getInt(KEYS[what], Popup.BIG); }
    /** Over an app, only the small one: strip for the air, window for the sensors and the doors. The whole middle is for our own pages, between the two bars. */
    private int size(int to) { return a.away() ? Popup.SMALL : style(a, to); }
    static String key(int what) { return KEYS[what]; }

    /**
     * The unit's own window is switched off, in its settings, line « Original »: SYSTEM_DOOR2 and AIR_POPUP_WINDOW 0, SYSTEM_FRONT_FRADAR 1 (the
     * other way round). com.tw.service and com.tw.reverse read them again at each message: no restart needed.
     */
    static boolean unitOff(android.content.Context c, int what) {
        try {
            android.content.ContentResolver r = c.getContentResolver();
            return what == Popup.CLIMATE ? Settings.System.getInt(r, "AIR_POPUP_WINDOW", 1) == 0
                    : what == Popup.DOORS ? Settings.System.getInt(r, "SYSTEM_DOOR2", 1) == 0
                    : what == Popup.SENSORS && Settings.System.getInt(r, "SYSTEM_FRONT_FRADAR", 0) != 0;
        } catch (Exception e) { return false; }
    }

    /** Without the service, only what the unit no longer shows itself: a door left open must be said by one of the two. */
    private boolean wanted(int what) { return style(a, what) != Popup.OFF && (HomeService.running || unitOff(a, what) && Settings.canDrawOverlays(a)); }

    /** The car has said something: Cabin.DOORS, CLIMATE, SENSORS or SOUND. */
    void car(int about) {
        long now = SystemClock.elapsedRealtime();
        if (about == Cabin.DOORS) {
            doors++;
            doorsShut = false;
            doorsUntil = tw.cabin.ajar ? Long.MAX_VALUE : what == Popup.DOORS ? now + SHUT_MS : 0;   // « Tout est fermé » only to who was looking
        } else if (about == Cabin.CLIMATE) {
            climates++;
            int ms = climateMs();
            climateUntil = ms == 0 ? 0 : now + ms;
        } else if (about == Cabin.SENSORS) {
            sensors++;
            if (now > sensorsUntil) sensorsShut = false;
            sensorsUntil = now + SENSORS_MS;
            if (tw.cabin.nearest() > 0) nearUntil = sensorsUntil;   // a box that would repeat « nothing » for ever must not keep the map hidden
        }
        refresh();
    }

    /** Key turned: only what the car says from now on. */
    void started() { doorsUntil = climateUntil = nearUntil = 0; doorsShut = sensorsShut = false; refresh(); }

    /** « Air conditioning display » of the unit: 8, 6, 4 or 2 s. Switched off there so that only ours shows, the last time chosen stays. */
    private int climateMs() {
        int v = 1;
        try { v = Settings.System.getInt(a.getContentResolver(), "AIR_POPUP_WINDOW", 1); } catch (Exception ignored) { }
        if (v == 0) v = Apps.prefs(a).getInt("climate_time", 1);
        else if (v != Apps.prefs(a).getInt("climate_time", 1)) Apps.prefs(a).edit().putInt("climate_time", v).apply();
        return v == 2 ? 6000 : v == 3 || v == 5 ? 4000 : v == 4 ? 2000 : 8000;
    }

    private final Runnable refresh = this::refresh;

    /** Obstacles first, then the doors, then the air. Nothing at all while reversing: the camera is there. */
    void refresh() {
        Ui.UI.removeCallbacks(refresh);
        long now = SystemClock.elapsedRealtime();
        if (now >= sensorsUntil) tw.cabin.noSensors();
        int to = -1;
        if (tw.reversing) to = -1;
        else if (now < nearUntil && !sensorsShut && wanted(Popup.SENSORS)) to = Popup.SENSORS;
        else if (now < doorsUntil && !doorsShut && wanted(Popup.DOORS)) to = Popup.DOORS;
        else if (now < climateUntil && wanted(Popup.CLIMATE)) to = Popup.CLIMATE;
        if (to != what || shown != null && shown.style != size(to)) {
            close(shown, sheet, !tw.reversing && to < 0);
            shown = null;
            sheet = null;
            what = to;
            if (to >= 0) {
                shown = new Popup(a, to, size(to), tw.cabin);
                if (to != Popup.CLIMATE && shown.style == Popup.BIG) shown.foot = a.foot();
                shown.tap = this::touched;
                sheet = open(shown);
            }
        } else if (shown != null) shown.invalidate();
        long next = Long.MAX_VALUE;
        for (long t : new long[]{nearUntil, sensorsUntil, doorsUntil, climateUntil}) if (t > now) next = Math.min(next, t);
        if (next != Long.MAX_VALUE) Ui.UI.postDelayed(refresh, next - now + 5);
    }

    private Sheet open(Popup v) {
        Ui.live(v, o -> ((Popup) o).invalidate());
        Sheet s = new Sheet(a, v, HomeService.running);
        s.place(place(v));
        s.show(true);
        return s;
    }

    private Rect place(Popup v) {
        DisplayMetrics m = new DisplayMetrics();
        a.getWindowManager().getDefaultDisplay().getRealMetrics(m);
        return v.place(m.widthPixels, m.heightPixels);
    }

    private static void close(Popup v, Sheet s, boolean softly) {
        if (v == null) return;
        v.tap = (x, y) -> { };
        v.leaving = true;
        if (softly) v.animate().alpha(0).setDuration(180).withEndAction(s::remove).start(); else s.remove();
    }

    private void touched(float x, float y) {
        if (what == Popup.SENSORS && x >= 0 && shown.onBeep(x, y)) {
            tw.sensorSound(tw.cabin.beep != 1);
            sensorsUntil = nearUntil = SystemClock.elapsedRealtime() + SENSORS_MS;   // as the unit does
            refresh();
            return;
        }
        // the unit's own window, when it is not switched off, lies under ours: closed as well
        if (what == Popup.SENSORS) { sensorsShut = true; HomeService.click("com.tw.reverse", "com.tw.reverse:id/radar_back"); }
        else if (what == Popup.DOORS) { doorsShut = true; HomeService.click("com.tw.service", null); }
        climateUntil = 0;   // also behind the radar or the doors: one touch is enough
        refresh();
    }

    // ---------------------------------------------------------------- volume over another app

    void volume(int level, boolean muted, int max) {
        if (tw.reversing || !wanted(Popup.VOLUME)) return;
        volumeUntil = SystemClock.elapsedRealtime() + VOLUME_MS + 150;   // the unit's own panel is gone by then
        if (volume == null) {
            volume = new Popup(a, Popup.VOLUME, Popup.BIG, tw.cabin);
            volume.tap = this::volumeTouched;
            a.sound(volume);
            level(level, muted, max);
            volumeSheet = open(volume);
        } else if (SystemClock.elapsedRealtime() >= ownUntil) level(level, muted, max);
        Ui.UI.removeCallbacks(volumeOver);
        Ui.UI.postDelayed(volumeOver, VOLUME_MS + 150);
    }

    private void level(int level, boolean muted, int max) {
        volume.level = Math.max(0, Math.min(max, level));
        volume.muted = muted;
        volume.levels = max;
        volume.invalidate();
    }

    private void volumeTouched(float x, float y) {
        int k = x < 0 ? 0 : Popup.volumeKey(x, y);
        long now = SystemClock.elapsedRealtime();
        Ui.UI.removeCallbacks(volumeOver);
        if (k == 0) { Ui.UI.postDelayed(volumeOver, Math.max(0, volumeUntil - now)); return; }   // never before the unit's panel, which would show
        if (k == 2) { level(volume.level, !volume.muted, volume.levels); tw.mute(volume.muted); }
        else { level(volume.level + k, false, volume.levels); tw.setVolume(volume.level); }
        ownUntil = now + 900;   // its answers come late: ours stays until it has settled
        Ui.UI.removeCallbacks(truth);
        Ui.UI.postDelayed(truth, 900);
        Ui.UI.postDelayed(volumeOver, VOLUME_MS + 150);
    }

    /** What the unit said last is what is heard. */
    private final Runnable truth = this::follow;
    void follow() { if (volume != null && tw.level >= 0 && SystemClock.elapsedRealtime() >= ownUntil) level(tw.level, tw.muted, tw.levels); }

    private final Runnable volumeOver = () -> volumeGone(true);
    private void volumeGone(boolean softly) {
        Ui.UI.removeCallbacks(volumeOver);
        Ui.UI.removeCallbacks(truth);
        close(volume, volumeSheet, softly);
        volume = null;
        volumeSheet = null;
    }

    // ----------------------------------------------------------------

    /** From the home screen to an app or back: the volume is not the same one, and there are no bars of ours over an app. */
    void moved() {
        if (volume != null && !a.away()) volumeGone(false);
        if (shown != null) refresh();   // takes the size that goes with the place, for the time it had left
    }

    void reversing() { if (tw.reversing) volumeGone(false); refresh(); }

    /** The home screen is rebuilt, or the service that carries these windows is gone. */
    void close() {
        Ui.UI.removeCallbacks(refresh);
        volumeGone(false);
        close(shown, sheet, false);
        shown = null;
        sheet = null;
        what = -1;
    }

    boolean open() { return shown != null; }

    String report() {
        String on = "";
        for (int w = 0; w < 3; w++) if (!unitOff(a, w)) on += w == Popup.CLIMATE ? " clim" : w == Popup.DOORS ? " portes" : " radar";
        return "Fenêtres : portes " + doors + ", clim " + climates + ", radar " + sensors + (tw.cabin.beep < 0 ? "" : tw.cabin.beep == 1 ? ", son" : ", muet") + ", durée clim " + climateMs() / 1000 + " s, d'origine :" + (on.isEmpty() ? " coupées" : on) + "\n" + tw.cabin.heard();
    }
}
