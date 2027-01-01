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
    private static final int SENSORS_MS = 3000, CLEAR_MS = 2400, SHUT_MS = 1000, VOLUME_MS = 2500, SEEN_MS = 5000;   // read in com.tw.reverse and com.tw.service

    private final MainActivity a;
    private final Tw tw;
    private Popup shown, volume;
    private final Popup[] kept = new Popup[4];                // drawn and waiting beside the screen: opening one only moves its window
    private int what = -1, era;
    private long climateUntil, sensorsUntil, nearUntil, doorsUntil, volumeUntil, ownUntil;
    private boolean sensorsShut, doorsShut;                   // closed by a finger: until the sensors have been silent, until another door moves
    private int climates, doors, sensors;                     // for the diagnostic

    Popups(MainActivity a, Tw tw) { this.a = a; this.tw = tw; new Thread(() -> { try { Popup.load(a.getApplicationContext()); Garage.load(a.getApplicationContext()); } catch (Throwable ignored) { } }).start(); }

    static int style(android.content.Context c, int what) { return Apps.prefs(c).getInt(KEYS[what], Popup.BIG); }
    /** Over an app, only the small one: strip for the air, window for the sensors and the doors. The whole middle is for our own pages, between the two bars. */
    private int size(int to) { return a.away() ? Popup.SMALL : a.whole() ? Popup.BAND : style(a, to); }
    static String key(int what) { return KEYS[what]; }

    /**
     * The unit's own window is switched off, in its settings, line « Original » (the air and the doors should be; not the sensors: without them the camera's own flickered, seen in the car): SYSTEM_DOOR2 and AIR_POPUP_WINDOW 0, SYSTEM_FRONT_FRADAR 1 (the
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

    /**
     * Without the service, only what the unit no longer shows itself: a door left open must be said by one of the two.
     * « D'origine »: the performance page on the whole screen hides the window of the unit, so its band says it.
     */
    private boolean wanted(int what) { return (style(a, what) != Popup.OFF || a.whole() && !unitOff(a, what)) && (HomeService.running || unitOff(a, what) && Settings.canDrawOverlays(a)); }

    /** The car has said something: Cabin.DOORS, CLIMATE, SENSORS or SOUND. */
    void car(int about) {
        long now = SystemClock.elapsedRealtime();
        if (about == Cabin.DOORS) {
            doors++;
            doorsShut = false;
            doorsUntil = tw.cabin.ajar ? Long.MAX_VALUE : what == Popup.DOORS ? now + SHUT_MS + shown.shutting() : 0;   // « Tout est fermé » only to who was looking
        } else if (about == Cabin.CLIMATE && tw.ended()) {   // the air says a last word when the key is taken out (film of 31 December 2026): no page for that
            climates++;
        } else if (about == Cabin.CLIMATE) {
            climates++;
            if (kept[Popup.CLIMATE] != null) kept[Popup.CLIMATE].invalidate();   // beside the screen, but never late
            float[] was = tw.cabin.was, is = tw.cabin.state();
            Breeze.said(was, is);
            int ms = climateMs();
            if (ms > 0 && Breeze.here() && size(Popup.CLIMATE) == Popup.BIG && Apps.prefs(a).getInt(Popup.LOOK, 0) == 0) {
                char k = Voyage.button(was, is);
                if (k == 'X') ms = 3900;   // switched off: it goes dark, then away
                else ms = Math.max(Math.max(ms, SEEN_MS), Voyage.watch(k));   // 2 s in the car: gone before anything was seen (asked on 1 January 2027)
            }
            climateUntil = ms == 0 ? 0 : now + ms;
        } else if (about == Cabin.SENSORS) {
            sensors++;
            if (now > sensorsUntil) sensorsShut = false;
            sensorsUntil = now + SENSORS_MS;
            int n = tw.cabin.nearest();
            if (n > 0) nearUntil = sensorsUntil;   // a box that would repeat « nothing » for ever must not keep the map hidden
            else if (unitOff(a, Popup.SENSORS)) nearUntil = Math.min(nearUntil, now + CLEAR_MS);
            else nearUntil = sensorsUntil;   // the unit's own window opens or stays for as long: ours is over it
            if (tw.reversing && kept[Popup.SENSORS] != null) kept[Popup.SENSORS].invalidate();   // ready for the moment the camera goes
            if (parked && (n == 0 ? now - forwardAt > 1500 : n <= parkedAt - 2)) parked = false;
        }
        refresh();
    }

    /** Key turned: only what the car says from now on. */
    void started() { parked = false; doorsUntil = climateUntil = nearUntil = 0; doorsShut = sensorsShut = false; refresh(); }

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
        if (tw.reversing && !a.camera) return;   // not in the picture yet: everything stays as it is until then
        int to = -1;
        boolean off = a.stopped();   // engine off, goodbye said: nothing over that page, and no doors nor air after it (asked on 31 December 2026)
        if (tw.reversing || off && a.leaving()) to = -1;
        else if (now < nearUntil && !sensorsShut && !(parked && unitOff(a, Popup.SENSORS)) && wanted(Popup.SENSORS)) to = Popup.SENSORS;
        else if (now < doorsUntil && !off && !doorsShut && wanted(Popup.DOORS)) to = Popup.DOORS;
        else if (now < climateUntil && !off && wanted(Popup.CLIMATE)) to = Popup.CLIMATE;
        if (to < 0 && shown != null && !tw.reversing && !a.leaving() && !a.whole() && !unitOff(a, what) && HomeService.unitOver(place(shown)) != null) {   // the unit's own window still lies under ours: it would show for a moment
            if (underAt == 0) underAt = now;
            if (now - underAt < SENSORS_MS + 500) { Ui.UI.postDelayed(refresh, 60); return; }   // the unit's radar counts its 3 s from the last message, ours from the last obstacle
        }
        underAt = 0;
        if (to != what || shown != null && shown.style != size(to)) {
            Popup old = shown;
            shown = null;
            what = to;
            if (to >= 0) {
                Turn.stop();   // a warning never waits under a picture
                shown = take(to, size(to));
                shown.tap = this::touched;
                boolean softly = shown.style == Popup.BAND && old == null;   // nothing of the unit to hide under it: the tiles melt into it
                if (softly) shown.root().setAlpha(0);
                if (fresh) shown.sheet.show(true); else shown.sheet.showDrawn();
                shown.root().animate().cancel();
                if (softly) shown.root().animate().alpha(1).setStartDelay(60).setDuration(180).withEndAction(null).start();
            }
            Monitor.under = shown != null && shown.style == Popup.BIG;   // nothing moves behind a window that hides it: the air needs all the unit has
            close(old, !tw.reversing && to < 0);
        } else if (shown != null) shown.invalidate();
        long next = Long.MAX_VALUE;
        for (long t : new long[]{nearUntil, sensorsUntil, doorsUntil, climateUntil}) if (t > now) next = Math.min(next, t);
        if (next != Long.MAX_VALUE) Ui.UI.postDelayed(refresh, next - now + 5);
    }

    private Popup make(int w, int style) {
        Popup v = new Popup(a, w, style, tw.cabin);
        if (style != Popup.SMALL && style != Popup.BAND && (w == Popup.SENSORS || w == Popup.DOORS)) v.foot = a.foot();
        Ui.live(v, o -> ((Popup) o).invalidate());
        v.sheet = new Sheet(a, v.root(), HomeService.running);
        a.volumeLow = true;
        return v;
    }

    /** The one that waits, or a new one. Not shown yet. */
    private Popup take(int w, int style) {
        Popup v = kept[w];
        if (going != null && going.what == w && going.style == style) {   // asked for again while it melts away: the same one, or its end would stop the new one
            v = going;
            v.root().animate().cancel();
        } else kept[w] = null;
        going = null;
        if (v != null && v.style != style) { v.sheet.remove(); v = null; }
        if (v == null) v = make(w, style);
        v.wake();
        v.sheet.place(place(v));
        return v;
    }

    /** Beside the screen until the next time. */
    private void put(Popup v) {
        if (!HomeService.running || a.isDestroyed() || kept[v.what] != null || v.style != (v.what == Popup.VOLUME ? Popup.BIG : size(v.what))) { v.sheet.remove(); return; }
        kept[v.what] = v;
        v.waiting = true;
        v.rest();
        v.sheet.standBy();
        Ui.UI.postDelayed(() -> { if (v.waiting) { v.root().setAlpha(1); v.invalidate(); } }, 60);   // moved away first, else it would be seen again for one picture
    }

    private final Runnable prepare = this::prepare;
    private void prepare() {
        new Thread(() -> { try { Popup.warm(a); } catch (Throwable ignored) { } Ui.UI.post(this::prepared); }).start();
    }

    private void prepared() {
        if (!HomeService.running || a.isDestroyed() || tw.reversing) return;
        for (int w : new int[]{Popup.CLIMATE, Popup.SENSORS, Popup.DOORS, Popup.VOLUME}) {
            int style = w == Popup.VOLUME ? Popup.BIG : size(w);
            boolean of = wanted(w) && (shown == null || shown.what != w) && (w != Popup.VOLUME || volume == null);
            if (kept[w] != null && (!of || kept[w].style != style)) { kept[w].sheet.remove(); kept[w] = null; }
            if (!of || kept[w] != null) continue;
            Popup v = make(w, style);
            v.waiting = true;
            v.sheet.place(place(v));
            v.sheet.standBy();
            kept[w] = v;
        }
    }

    private void prepareSoon(int ms) { Ui.UI.removeCallbacks(prepare); Ui.UI.postDelayed(prepare, ms); }

    private Rect place(Popup v) {
        DisplayMetrics m = new DisplayMetrics();
        a.getWindowManager().getDefaultDisplay().getRealMetrics(m);
        return v.place(m.widthPixels, m.heightPixels);
    }

    private Popup going;                                      // melts away
    private void close(Popup v, boolean softly) {
        if (v == null) return;
        v.tap = (x, y) -> { };
        int e = era;
        if (softly) going = v;
        if (softly) v.root().animate().alpha(0).setStartDelay(0).setDuration(180).withEndAction(() -> { if (going == v) going = null; if (e == era) put(v); else v.sheet.remove(); }).start(); else put(v);
    }

    private void touched(float x, float y) {
        if (what == Popup.SENSORS && x >= 0 && shown.onBeep(x, y)) {
            boolean on = !tw.cabin.sound();
            tw.cabin.wish = on ? 1 : 0;
            tw.sensorSound(on);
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

    void volume(int level, boolean muted, int max) { volume(level, muted, max, VOLUME_MS + 150); }   // the unit's own panel is gone by then

    /** ms: for how long the unit's own panel may still be there. False: not shown. */
    boolean volume(int level, boolean muted, int max, int ms) {
        if (tw.reversing || !wanted(Popup.VOLUME)) return false;
        volumeUntil = SystemClock.elapsedRealtime() + ms;
        if (volume == null) {
            volume = take(Popup.VOLUME, Popup.BIG);
            volume.tap = this::volumeTouched;
            a.sound(volume);
            level(level, muted, max);
            volumeAt(HomeService.barShown() ? 0 : -BAR);
            volume.sheet.show(true);   // at once, its level one picture later (see Popup.volume): the wait for the drawing let the unit's panel show
            Popup v = volume;
            Ui.UI.post(a::hear);   // once it is up: what plays may have changed since the home screen left
            for (int t : new int[]{40, 120, 250, 450}) Ui.UI.postDelayed(() -> { if (v == volume) overPanel(); }, t);
        } else if (SystemClock.elapsedRealtime() >= ownUntil) level(level, muted, max);
        Ui.UI.removeCallbacks(volumeOver);
        Ui.UI.postDelayed(volumeOver, ms);
        return true;
    }

    /** Another song, or its cover, while it is open. */
    void song() { if (volume != null) { a.sound(volume); volume.invalidate(); } }

    /** How long ours still has to cover the unit's own panel. */
    int volumeLeft() { return volume == null ? 0 : (int) Math.max(0, volumeUntil - SystemClock.elapsedRealtime()); }

    private static final int BAR = 54;   // from the top of the screen to our card, right under the unit's bar, as on the mockup

    private void volumeAt(float down) {
        Rect r = place(volume);
        r.offset(0, Math.round(down * r.width() / 780f));
        volume.sheet.place(r);
    }

    private Rect panel() {
        Rect r = place(volume);
        r.top = 0;
        return HomeService.unitOver(r);
    }

    /** Exactly over the unit's own panel, wherever it has opened. */
    private void overPanel() {
        Rect r = panel(), p = place(volume);
        if (r != null) volumeAt(Math.max(-BAR, Math.min(0, r.top * 780f / p.width() - BAR)));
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

    private final Runnable volumeOver = this::volumeOver;
    private void volumeOver() {
        if (volume != null && SystemClock.elapsedRealtime() < volumeUntil + 2500 && panel() != null) { Ui.UI.postDelayed(volumeOver, 60); return; }   // the unit's own is still there
        volumeGone(true);
    }
    private void volumeGone(boolean softly) {
        Ui.UI.removeCallbacks(volumeOver);
        Ui.UI.removeCallbacks(truth);
        Popup v = volume;
        volume = null;
        close(v, softly);
    }

    // ----------------------------------------------------------------

    /** From the home screen to an app or back: the volume is not the same one, and there are no bars of ours over an app. */
    void moved() {
        if (volume != null && !a.away()) volumeGone(false);
        if (shown != null) refresh();   // takes the size that goes with the place, for the time it had left
        prepareSoon(1200);
    }

    private boolean parked;                                   // just out of reverse: what the camera showed a moment ago does not open the sensors again
    private int parkedAt;
    private long forwardAt, underAt;
    private boolean fresh;                                    // what waits beside the screen is already up to date

    void reversing() {
        if (a.camera) volumeGone(false);
        else {
            parked = true;
            forwardAt = SystemClock.elapsedRealtime();
            parkedAt = tw.cabin.nearest() == 0 ? 11 : tw.cabin.nearest();
            prepareSoon(1200);
        }
        fresh = !a.camera;
        refresh();
        fresh = false;
    }

    /** The home screen is rebuilt, or the service that carries these windows is gone. */
    void close() {
        Ui.UI.removeCallbacks(refresh);
        era++;
        volumeGone(false);
        if (shown != null) shown.sheet.remove();
        shown = null;
        Monitor.under = false;
        what = -1;
        for (int w = 0; w < 4; w++) if (kept[w] != null) { kept[w].sheet.remove(); kept[w] = null; }
        if (a.isDestroyed() || a.isFinishing()) Ui.UI.removeCallbacks(prepare); else prepareSoon(2500);
    }

    boolean open() { return shown != null; }

    String report() {
        String on = "";
        for (int w = 0; w < 3; w++) if (!unitOff(a, w)) on += w == Popup.CLIMATE ? " clim" : w == Popup.DOORS ? " portes" : " radar";
        return "Fenêtres : portes " + doors + ", clim " + climates + ", radar " + sensors + (tw.cabin.beep < 0 ? tw.cabin.wish < 0 ? "" : ", son demandé sans réponse" : tw.cabin.beep == 1 ? ", son" : ", muet") + ", durée clim " + climateMs() / 1000 + " s, d'origine :" + (on.isEmpty() ? " coupées" : on) + "\n" + tw.cabin.heard();
    }
}
