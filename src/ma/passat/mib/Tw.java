package ma.passat.mib;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.SystemClock;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Topway head unit (TS10S): same three channels as the stock launcher and its Radio, Music and Bluetooth apps.
 * 1. com.tw.service.xt, the command service: volume, current source, radio / Bluetooth keys (raw binder calls, no AIDL).
 * 2. Broadcasts of com.tw.music and com.tw.bt: title, artist, file, position.
 * 3. android.tw.john.TWUtil (vendor class in the firmware): radio frequency, mute, headlights. It is
 *    asked for current values (code, 255), and once told to give the sound back to the radio (keepPlaying).
 */
final class Tw implements ServiceConnection {
    interface Listener { void onCar(); void onMedia(); void onReverse(boolean on); void onIgnition(boolean on); void onEngine(boolean on); void onVolume(int level, boolean muted, int max); void onCabin(int about); void onWord(int kind, byte[] said); }

    /** What is playing, whatever the source. */
    static final class Now {
        String pkg, title, artist;
        String show;         // radio: programme on air, null = not said
        Bitmap art;
        Bitmap small;        // station logo for the top bar: the symbol alone when the whole logo would be unreadable
        boolean square;      // logo filling a square: looks as large as the others with less height
        int tint;            // colour that goes with a station logo, 0 = taken from the logo
        long dur, pos, at;   // at = elapsedRealtime of pos
        float speed = 1;
        boolean playing;
        boolean unnamed;     // CarPlay heard, but it gives neither title nor buttons
        boolean lent;        // CarPlay with the title the Bluetooth app is giving at this very moment
        long until;          // CarPlay with a title that is only believed until then, 0 = always
        long position() {
            long p = playing ? pos + (long) ((SystemClock.elapsedRealtime() - at) * speed) : pos;
            return Math.max(0, Math.min(dur, p));
        }
    }

    static final int APP = 0, RADIO = 1, MUSIC = 3, BT = 8;
    static final String PKG_RADIO = "com.tw.radio", PKG_MUSIC = "com.tw.music", PKG_BT = "com.tw.bt";
    private static final String XT = "com.tw.service.xt", CMD = "com.tw.service.xt.aidl.ITWCommandAidl",
            CB = "com.tw.service.xt.aidl.ITWCommandCallbackAidl";
    // ITWCommandAidl transactions
    private static final int REGISTER = 1, UNREGISTER = 2, BAND = 18, BT_PLAY = 23, BT_PREV = 24, BT_NEXT = 25, MUSIC_PLAY = 33, MUSIC_PAUSE = 34,
            VOL_MUTE = 42, GET_VOLUME = 46, GET_REVERSE = 52, MEDIA_NEXT = 55, MEDIA_PREV = 56, EXTENDED = 67;
    // TWUtil messages
    private static final int U_MUTE = 515, U_LIGHTS = 516, U_SOURCE = 769, U_RADIO = 1025, U_RDS = 1028;
    private static final int U_BOX = 1281, BOX_CAR = 65;   // the car's box. Only askState, sensorSound and the trial of the diagnostic (BoxTest) may write to it, any other order sets the car

    private final Context c;
    private final Listener l;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();   // the service answers synchronously: never on the UI thread
    private IBinder xt;
    private Object util;
    private boolean closed;
    private int utilTries;
    private String utilState = "pas encore ouvert";
    boolean bound;

    int volume = -1, lights = -1, source = -1;   // -1: not reported yet
    boolean muted;
    final Drive drive = new Drive();     // what the monitor page shows
    final Cabin cabin = new Cabin();     // doors, air conditioning, parking sensors
    private long driveSavedAt;
    private float outside = Float.NaN;   // °C outside, measured by the car
    private long outsideAt;
    private boolean off;
    int band, freq;
    String station = "";
    final Programme programme = new Programme();
    private final StationName name = new StationName();
    private final java.util.ArrayDeque<String> texts = new java.util.ArrayDeque<>();   // last RDS texts, for the diagnostic

    /** The station has said something: its name, or a piece of the programme. */
    private void onRds(String s, int kind) {
        long now = SystemClock.elapsedRealtime();
        if (!name.rds(s, table(), now - rdsAsked < 1500, now) || name.foreign(s, table())) return;
        station = s.trim();
        programme.rds(s, stationName(), SystemClock.elapsedRealtime());
        String seen = station + (kind > 255 ? "/" + (kind >> 8) : "");
        if (!station.isEmpty() && !texts.contains(seen)) { texts.add(seen); if (texts.size() > 14) texts.remove(); }
    }

    private long rdsAsked = -60_000;

    private void tune(int to) {
        long now = SystemClock.elapsedRealtime();
        station = "";
        texts.clear();
        name.tuned(freq, to, now);
        if (!name.told()) programme.tuned(freq, to, now);   // the app tells better when the station changes
        freq = to;
    }

    /** Title of the radio app at the tuner, every second: it knows its station even when the unit has not followed. */
    void hearApp(String title) {
        String was = stationName();
        long now = SystemClock.elapsedRealtime();
        int f = band == 2 ? 0 : name.app(title, freq, now);
        if (f > 0) tune(f);
        else if (was != null && !was.equals(stationName())) { station = ""; programme.tuned(-1, -2, now); }   // the unit may not have followed: no frequency to give
    }

    /** Null when neither the frequency nor the RDS tells which station it is. */
    String stationName() { String[] s = known(); return s == null ? null : s[2]; }
    String title, artist, path;
    private long musicPos, musicDur, musicAt;
    String btTitle, btArtist;
    boolean btPlaying;
    private long btPos, btDur, btAt, id3At = -60_000;

    private long linkAt;   // CarPlay on: what Bluetooth said before is worth nothing
    long goneAt;           // when the phone left CarPlay, 0 while it is there or if nothing was said: ZLINK and Bluetooth keep their sessions after it
    private long id3Asked = -60_000, skipped = -60_000;

    int brakeWas = -1;     // parking brake as last said before the key was turned off

    /** On CarPlay, or gone from it a moment ago (the unit closes ZLINK with the key), or playing over Bluetooth: it is in the car. */
    boolean phoneAboard() {
        long now = SystemClock.elapsedRealtime();
        return phone || goneAt > 0 && now - goneAt < 120_000 || btPlaying && now - id3At < 600_000;
    }

    /** CarPlay heard or not, from what came last: ZLINK (it opens and closes the sound), our own button, else Android. Its session never says it. */
    boolean phonePlays;
    private boolean zlinkSpoke, active;

    /** Once a second. True when the picture of the button must change. ZLINK's word is worth more than Android's, which also hears the voice of the GPS. */
    boolean heardByAndroid(boolean now) {
        boolean was = phonePlays;
        if (now != active && !zlinkSpoke) phonePlays = now;
        active = now;
        return phone && was != phonePlays;
    }

    /** Another song asked on CarPlay: the title at hand is no longer the right one, unless a new one comes. */
    void skip() {
        skipped = SystemClock.elapsedRealtime();
        ui.postDelayed(this::askBtTitle, 700);
        ui.postDelayed(l::onMedia, 1600);
    }

    /** Title said before the last skip: left 1.5 s, the time for the next one to come. */
    boolean passed(long at) { return at < skipped && SystemClock.elapsedRealtime() - skipped > 1500; }

    /** Title said by the Bluetooth app since CarPlay is on, until the end of that song at most: later, the phone may be on another one. */
    boolean btFresh() {
        return btTitle != null && !btTitle.trim().isEmpty() && id3At > linkAt && !passed(id3At)
                && SystemClock.elapsedRealtime() - id3At < (btDur < 10_000 ? 300_000 : Math.max(5000, btDur - btPos + 3000));   // no length given: five minutes
    }

    /** Said since CarPlay is on, or just before: Bluetooth links up a few seconds ahead of it. */
    boolean sinceLink(long at) { return at > linkAt - 60_000; }

    void lend(Now n) { n.title = btTitle; n.artist = btArtist; n.dur = btDur; n.pos = btPos; n.at = btAt; n.lent = true; }

    Tw(Context c, Listener l) { this.c = c; this.l = l; }

    void keepService() { Apps.prefs(c).edit().putString("service", drive.service.save()).apply(); }
    private void keepDrive() { driveSavedAt = SystemClock.elapsedRealtime(); Apps.prefs(c).edit().putString("drive", drive.save(System.currentTimeMillis())).apply(); }

    void open() {
        drive.service.load(Apps.prefs(c).getString("service", null));
        drive.load(Apps.prefs(c).getString("drive", null), System.currentTimeMillis());
        try { cabin.swap = android.provider.Settings.System.getInt(c.getContentResolver(), "SYSTEM_DOOR", 0); cabin.seats = android.provider.Settings.System.getInt(c.getContentResolver(), "LEFT_RIGHT_SEAT", 0) != 0; } catch (Exception ignored) { }
        link.run();
        IntentFilter f = new IntentFilter("com.tw.music.info");
        f.addAction("com.tw.launcher.music_progress_duration");
        f.addAction("com.unisound.intent.action.SEND_ID3_INFO");
        f.addAction("com.zjinnova.zlink.action.OUT_DARK_START");
        f.addAction("com.zjinnova.zlink.action.OUT_DARK_STOP");
        f.addAction(ZLINK);
        f.addAction(ACC_ON);
        f.addAction(ACC_OFF);
        if (android.os.Build.VERSION.SDK_INT >= 33) c.registerReceiver(info, f, Context.RECEIVER_EXPORTED); else c.registerReceiver(info, f);
        openUtil();
        askTitles.run();
        if (c.getPackageManager().getLaunchIntentForPackage(ZLINK) != null) CarPlaySong.it.open(song);
    }

    /** ZLINK itself said something of the song. */
    private final Runnable song = () -> ui.post(this::onSong);

    private void onSong() {
        Boolean p = CarPlaySong.it.playing();
        if (closed || !phone && p == null) return;
        if (p != null) { zlinkSpoke = true; phonePlays = p; if (p) goneAt = 0; }
        l.onMedia();
    }

    /** Read in com.tw.bt: it only passes the titles of the phone on after having been asked once, and forgets it when it restarts. */
    private final Runnable askTitles = new Runnable() {
        @Override public void run() { ui.removeCallbacks(this); if (phone || id3Asked < 0) askBtTitle(); ui.postDelayed(this, 60_000); }
    };

    private static final String ACC_ON = "com.unisound.intent.action.ACC_ON", ACC_OFF = "com.unisound.intent.action.ACC_OFF";
    private static final String ZLINK = "com.zjinnova.zlink";   // CarPlay app: says when a phone comes and goes
    boolean reversing;
    boolean phone;   // linked through ZLINK
    private String zlink = "rien reçu";

    private void setReverse(boolean on) {
        if (on == reversing) return;
        reversing = on;
        l.onReverse(on);
    }

    private long wait = 5000;

    /** Connects to the command service, and again with a fresh link when it is lost: the old one can stay dead for good. */
    private final Runnable link = new Runnable() {
        @Override public void run() {
            if (closed || xt != null) return;
            if (bound) try { c.unbindService(Tw.this); } catch (Exception ignored) { }
            try {
                bound = c.bindService(new Intent(XT + ".CommandService.Bind").setClassName(XT, XT + ".CommandService"), Tw.this, Context.BIND_AUTO_CREATE);
            } catch (Exception e) { bound = false; }
            ui.postDelayed(this, wait);
            wait = Math.min(60_000, wait * 2);
        }
    };

    /** dead: the link that failed; ignored when a newer one is already there. */
    private void lost(IBinder dead) {
        if (closed || dead != null && dead != xt) return;
        xt = null;
        setReverse(false);   // nobody left to say that it ended
        wait = 5000;
        ui.removeCallbacks(link);
        ui.postDelayed(link, 1000);
    }

    void close() {
        closed = true;
        if (test != null) { test.stop("le launcher a redémarré"); test = null; }
        if (drive.news > 0) keepDrive();
        CarPlaySong.it.close(song);
        ui.removeCallbacksAndMessages(null);
        c.unregisterReceiver(info);
        if (util != null) for (String m : new String[]{"stop", "close"}) try { util.getClass().getMethod(m).invoke(util); } catch (Throwable ignored) { }
        util = null;
        call(UNREGISTER, p -> p.writeStrongBinder(callback));
        io.shutdown();
        if (bound) c.unbindService(this);
        xt = null;   // an order still waiting somewhere must find nobody, not a closed queue
    }

    // ---------------------------------------------------------------- command service

    private interface Args { void write(Parcel p); }

    private void call(int code) { call(code, null); }

    private void call(int code, Args a) {
        IBinder b = xt;
        if (b == null) return;
        io.execute(() -> {
            Parcel d = Parcel.obtain(), r = Parcel.obtain();
            try {
                d.writeInterfaceToken(CMD);
                if (a != null) a.write(d);
                b.transact(code, d, r, 0);
                r.readException();
            } catch (android.os.DeadObjectException e) { ui.post(() -> lost(b));
            } catch (Exception ignored) {
            } finally { d.recycle(); r.recycle(); }
        });
    }

    @Override public void onServiceConnected(ComponentName n, IBinder b) {
        xt = b;
        wait = 5000;
        ui.removeCallbacks(link);
        call(REGISTER, p -> p.writeStrongBinder(callback));
        Bundle ask = new Bundle();
        ask.putString("project", "system");
        ask.putString("action", "source_request");
        call(EXTENDED, p -> { p.writeInt(1); ask.writeToParcel(p, 0); });
        call(GET_VOLUME);
        call(GET_REVERSE);
    }

    @Override public void onServiceDisconnected(ComponentName n) { lost(null); }
    @Override public void onBindingDied(ComponentName n) { lost(null); }

    private final Binder callback = new Binder() {
        @Override protected boolean onTransact(int code, Parcel d, Parcel reply, int flags) throws android.os.RemoteException {
            if (code == INTERFACE_TRANSACTION) { reply.writeString(CB); return true; }
            if (code < 1 || code > 8) return super.onTransact(code, d, reply, flags);
            d.enforceInterface(CB);
            if (code == 1) { int v = d.readInt(); ui.post(() -> { volume = v; l.onCar(); }); }
            else if (code == 6) { int v = d.readInt(); ui.post(() -> setReverse(v == 1)); }   // 1 = reversing, as the camera app reads it
            else if (code == 8 && d.readInt() != 0) { Bundle b = Bundle.CREATOR.createFromParcel(d); ui.post(() -> onBundle(b)); }
            if (reply != null) reply.writeNoException();
            return true;
        }
    };

    private void onBundle(Bundle b) {
        String a = b.getString("action", "");
        if (a.equals("Source_recieve")) setSource(b.getInt("SourceValue", -1));   // vendor spelling
        else if (a.equals("com.tw.bt.av.play")) { btPlaying = b.getBoolean("playState"); btAt = SystemClock.elapsedRealtime(); l.onMedia(); }
    }

    private void setSource(int s) {
        if (s >= 128) s = APP;   // top bit: that source has just let go of the sound
        if (s == source) return;
        if ((source == RADIO || source == MUSIC) && s <= APP) {
            lost = source;
            lostAt = SystemClock.elapsedRealtime();
            if (lostAt - homeAt < 4000) keepPlaying();
        }
        source = s;
        if (s == BT) askBtTitle();
        if (s == RADIO) { ask(U_RADIO); ask(U_RDS); }
        l.onMedia();
    }

    private int lost;             // radio or music cut last, and when
    private long lostAt = -10_000, homeAt = -10_000;
    private String kept = "–";

    /** Back at the home screen. */
    void home() {
        homeAt = SystemClock.elapsedRealtime();
        if (homeAt - lostAt < 4000) keepPlaying();
    }

    /**
     * The Back button closes the stock radio or music app, which cuts the sound; the Home button does not.
     * When the sound stops just as the home screen comes back, it is given back with the order the app itself uses.
     */
    private void keepPlaying() {
        final int s = lost;
        lostAt = -10_000;
        ui.postDelayed(() -> {
            if (source > APP || c.getSystemService(android.media.AudioManager.class).isMusicActive()) return;   // something else plays now
            if (s == MUSIC) kept = "musique " + music("resume");
            else if (util != null) try {
                util.getClass().getMethod("write", int.class, int.class, int.class).invoke(util, 40465, 192, RADIO);
                kept = "radio";
            } catch (Throwable e) { kept = "radio refusée"; }
        }, 600);
    }

    private static Boolean themes;   // were the stock apps' day / night looks in use before we asked anything

    /**
     * Day or night for all of Android, which only the unit's own service may change: what the stock launcher tells it.
     * Ignored while the unit is set to change by itself. The service then also gives the stock Radio, Bluetooth and Music
     * their day / night looks: unless they were in use, a second message takes them off and leaves Android as asked.
     */
    static void night(Context c, boolean on) {
        Context a = c.getApplicationContext();
        if (themes == null) themes = themed(a);
        tellNight(a, on, true);
        if (themes) return;
        tellNight(a, on, false);
        new Handler(Looper.getMainLooper()).postDelayed(() -> { if (themed(a)) tellNight(a, on, false); }, 2500);   // done one by one by the unit: make sure
    }

    private static void tellNight(Context c, boolean on, boolean looks) {
        c.sendBroadcast(new Intent("com.android.launcher.intent.action.DAY_NIGHT_CHANGED").setPackage("com.tw.service")
                .putExtra("isNight", on).putExtra("curThemeSupportsDayNight", looks));
    }

    static boolean themed(Context c) {
        for (String p : new String[]{"com.tw.radio", "com.tw.bt", "com.tw.music"})
            try {
                android.content.pm.ApplicationInfo i = c.getPackageManager().getApplicationInfo(p, 0);
                String[] looks = (String[]) android.content.pm.ApplicationInfo.class.getField("resourceDirs").get(i);
                if (looks != null) for (String s : looks) if (s.contains(p + ".theme")) return true;
            } catch (Exception ignored) { }
        return false;
    }

    /** The Bluetooth app only sends titles after having been asked once. */
    private void askBtTitle() { id3Asked = SystemClock.elapsedRealtime(); c.sendBroadcast(new Intent("com.unisound.intent.action.GET_ID3_INFO")); }

    // ---------------------------------------------------------------- broadcasts of the stock players

    private final BroadcastReceiver info = new BroadcastReceiver() {
        @Override public void onReceive(Context x, Intent i) { onInfo(i); }
    };

    private void onInfo(Intent i) {
        long now = SystemClock.elapsedRealtime();
        switch (String.valueOf(i.getAction())) {
            case "com.tw.music.info":
                title = i.getStringExtra("musicTitle");
                artist = i.getStringExtra("musicaArtist");   // vendor spelling
                path = i.getStringExtra("musicPath");
                musicPos = 0;
                l.onMedia();
                break;
            case "com.tw.launcher.music_progress_duration":   // every second, only while playing
                boolean was = musicPlaying();
                musicPos = i.getIntExtra("msg_music_progress", 0);
                musicDur = i.getIntExtra("msg_music_duration", 0);
                musicAt = now;
                if (source < 0) source = MUSIC;   // command service unreachable: whoever plays is the source
                if (!was) l.onMedia();
                break;
            case "com.unisound.intent.action.SEND_ID3_INFO":
                String t = i.getStringExtra("musicTitle"), a = i.getStringExtra("musicArtist");
                boolean changed = !java.util.Objects.equals(t, btTitle) || !java.util.Objects.equals(a, btArtist);
                boolean known = btTitle != null;
                btTitle = t;
                btArtist = a;
                boolean stale = phone && !btFresh();
                btPos = i.getIntExtra("musicProgress", 0);
                btDur = i.getIntExtra("musicDuration", 0);
                btAt = now;
                if (changed && known || now - id3Asked > 1500) id3At = now;   // the answer to our question only repeats the last title, however old: news if it differs from the one we had
                if (changed || stale) l.onMedia();
                break;
            case "com.zjinnova.zlink.action.OUT_DARK_START": lights = 1; l.onCar(); break;
            case "com.zjinnova.zlink.action.OUT_DARK_STOP": lights = 0; l.onCar(); break;
            case ZLINK:
                hear(i.getExtras());
                String st = i.getStringExtra("status");
                if (st == null) break;   // an order for ZLINK, not news from it
                if (st.equals("MAIN_AUDIO_START") || st.equals("MAIN_AUDIO_STOP")) { zlinkSpoke = true; phonePlays = st.endsWith("START"); if (phonePlays) goneAt = 0; l.onMedia(); break; }
                zlink = st + " " + i.getStringExtra("phoneMode");
                if (st.equals("CONNECTED")) { if (!phone) { linkAt = now; if (!zlinkSpoke) phonePlays = active; ui.post(askTitles); } phone = true; goneAt = 0; }
                else if (st.equals("DISCONNECT")) { phone = zlinkSpoke = phonePlays = false; goneAt = now; CarPlaySong.it.forget(); }
                else break;
                l.onMedia();
                break;
            case ACC_OFF:
                int b = drive.brake(SystemClock.elapsedRealtime());
                if (b >= 0) brakeWas = b;   // said twice when the unit goes from standby to sleep: the second time nothing is known any more
                off = true;   // the temperature stays until the key is back: it is on the screen that says goodbye
                drive.stop(); keepDrive(); l.onCar(); l.onIgnition(false); break;
            case ACC_ON:   // the unit closes apps while it sleeps: ask everything again
                drive.start(System.currentTimeMillis());
                cabin.forget();
                brakeWas = -1;
                stopped = false;
                if (off) outside = Float.NaN;
                off = false;
                tries = 0;
                if (xt == null) lost(null); else { call(GET_VOLUME); call(GET_REVERSE); }
                for (int q : new int[]{U_MUTE, U_LIGHTS, U_SOURCE, U_RADIO, U_RDS}) ask(q);
                l.onIgnition(true);
                break;
        }
    }

    /** What ZLINK says, how often and when last, for the diagnostic: it is documented nowhere. */
    private final java.util.LinkedHashMap<String, long[]> heard = new java.util.LinkedHashMap<>();

    private void hear(Bundle b) {
        StringBuilder s = new StringBuilder();
        try {
            for (String k : b.keySet()) {
                if (k.equals("phoneMode") || k.startsWith("device")) continue;   // known
                String v = String.valueOf(b.get(k));
                s.append(s.length() == 0 ? "" : " ").append(k.equals("status") ? "" : k + "=").append(v.length() > 60 ? v.substring(0, 60) : v);
            }
        } catch (Exception e) { return; }
        String what = s.toString();
        if (what.isEmpty() || heard.size() >= 14 && !heard.containsKey(what)) return;
        long[] n = heard.get(what);
        if (n == null) heard.put(what, n = new long[2]);
        n[0]++;
        n[1] = SystemClock.elapsedRealtime();
    }

    private String heard() {
        StringBuilder s = new StringBuilder();
        for (java.util.Map.Entry<String, long[]> e : heard.entrySet())
            s.append(s.length() == 0 ? "" : ", ").append(e.getKey()).append(" ×").append(e.getValue()[0]).append(" (").append((SystemClock.elapsedRealtime() - e.getValue()[1]) / 1000).append(" s)");
        return s.toString();
    }

    private boolean musicPlaying() { return musicAt > 0 && SystemClock.elapsedRealtime() - musicAt < 2600; }

    // ---------------------------------------------------------------- TWUtil

    private final Handler utilHandler = new Handler(Looper.getMainLooper()) {
        @Override public void handleMessage(Message m) { sentAt = SystemClock.elapsedRealtime() - Math.max(0, SystemClock.uptimeMillis() - m.getWhen()); onUtil(m.what, m.arg1, m.arg2, m.obj); }
    };

    private long sentAt;

    /** Native vendor code: when it kills the launcher while opening, the mark stays. Three times in a row: never tried again. Once can be the power cut at that moment. */
    private void openUtil() {
        SharedPreferences p = Apps.prefs(c);
        if (closed || util != null) return;
        if (p.getInt("tw_crashes", 0) >= 3) { utilState = "désactivé (a planté 3 fois)"; return; }
        try {
            Class<?> k = Class.forName("android.tw.john.TWUtil");
            p.edit().putInt("tw_crashes", p.getInt("tw_crashes", 0) + 1).commit();
            Object u = k.getConstructor(int.class).newInstance(1);
            int r = (Integer) k.getMethod("open", short[].class).invoke(u, (Object) (utilTries < 2 ? new short[]{U_MUTE, U_LIGHTS, U_SOURCE, U_RADIO, U_RDS, U_BOX, Cabin.U_DOORS, Cabin.U_SENSORS, Cabin.U_AIR, (short) Cabin.U_SENSORS_OLD}
                    : utilTries < 4 ? new short[]{U_MUTE, U_LIGHTS, U_SOURCE, U_RADIO, U_RDS, U_BOX} : new short[]{U_MUTE, U_LIGHTS, U_SOURCE, U_RADIO, U_RDS}));   // refused every time: the radio matters more than the car's box
            if (r == 0) {
                k.getMethod("start").invoke(u);
                k.getMethod("addHandler", String.class, Handler.class).invoke(u, "radio", utilHandler);
                util = u;
                utilState = "ouvert";
                for (int q : new int[]{U_MUTE, U_LIGHTS, U_SOURCE, U_RADIO, U_RDS}) ask(q);
            } else {
                utilState = "refusé (" + r + ")";
                if (++utilTries < 6) ui.postDelayed(this::openUtil, 5000);   // not ready yet right after boot
            }
        } catch (Throwable e) { utilState = "absent (" + (e.getCause() == null ? e : e.getCause()).getClass().getSimpleName() + ")"; }
        p.edit().remove("tw_crashes").remove("tw_opening").commit();   // written at once: the power may go now
    }

    /** Memory erased in the diagnostic. */
    void retry() { utilTries = 0; openUtil(); }

    int level = -1, levels = 30;   // last level said by the unit, -1: none yet; its maximum
    private long volumeAsked, volumeUntil;

    void askVolume() { ask(U_MUTE); }

    /**
     * The unit draws its volume panel for 2.5 s at this message, unless the top bit of the second number is set: then it only
     * refreshes a panel already there. Read in com.tw.service.
     */
    private void volumePanel(int level, int max) {
        long now = SystemClock.elapsedRealtime();
        if (now - volumeAsked < 1000 || max < 0 && now > volumeUntil) return;
        volumeUntil = now + 2500;
        max &= Integer.MAX_VALUE;
        l.onVolume(level & Integer.MAX_VALUE, level < 0, max == 0 ? 30 : max);
    }

    /** Same orders as the unit's own volume panel and quick settings. */
    void setVolume(int v) { write(U_MUTE, 1, v); }
    void mute(boolean on) { write(U_MUTE, 0, on ? 1 : 0); }

    /** For the next start: never louder than that. A lower level stays, a muted unit stays muted. True when it was louder. */
    boolean quieter(int most) {
        int l = level >= 0 ? level : volume;
        if (l <= most) return false;
        boolean silent = muted;
        volumeAsked = SystemClock.elapsedRealtime();   // our own order: no volume page for it
        setVolume(most);
        if (silent) mute(true);
        return true;
    }

    private long stateAsked = -60_000, stateSaid;
    private int asks, tries;

    /**
     * Belt, washer, brake, then the alerts: by itself the car only says them late, on a change it seems. The very question the stock Car info app asks each time it opens
     * (order 144, frame 65, kind 1 then 3), agreed with the owner. Never any other order here.
     */
    void askState() {
        long now = SystemClock.elapsedRealtime();
        if (util == null || now - stateAsked < 1000) return;
        stateAsked = now;
        stateSaid = 0;
        asks++;
        askBox(1);
        ui.postDelayed(() -> askBox(3), 100);   // the stock app leaves the same gap
    }

    private BoxTest test;

    /** Why the trial of the diagnostic cannot be made now, null when it can. */
    String testRefusal() {
        long now = SystemClock.elapsedRealtime();
        return BoxTest.refusal(util != null, drive.rpm(now), drive.speed(now), drive.brake(now), reversing);
    }

    /** The trial agreed with the owner on 25 December 2026: parked, 10 s, two questions a second at most. The only place that asks for kind 2. */
    BoxTest startTest() {
        BoxTest t = test = new BoxTest(() -> askBox(2), SystemClock.elapsedRealtime());
        ui.post(new Runnable() {
            @Override public void run() {
                if (test != t) return;
                t.tick(SystemClock.elapsedRealtime(), testRefusal());
                if (t.over()) { test = null; Apps.prefs(c).edit().putString("box_test", t.report()).apply(); } else ui.postDelayed(this, 50);
            }
        });
        return t;
    }

    private void askBox(int kind) {
        if (util != null) try { util.getClass().getMethod("write", int.class, int.class, int.class, Object.class).invoke(util, U_BOX, 144, 2, new byte[]{BOX_CAR, (byte) kind}); } catch (Throwable ignored) { }
    }

    /** The key of the unit's own window for the parking sensors: same order, only when it is pressed (asked by the owner). The box answers with the new state. */
    void sensorSound(boolean on) {
        if (util != null) try { util.getClass().getMethod("write", int.class, int.class, int.class, Object.class).invoke(util, U_BOX, 198, 2, new byte[]{0, (byte) (on ? 1 : 0)}); } catch (Throwable ignored) { }
    }

    private void write(int code, int a, int b) {
        if (util != null) try { util.getClass().getMethod("write", int.class, int.class, int.class).invoke(util, code, a, b); } catch (Throwable ignored) { }
    }

    private void ask(int code) {
        if (util == null) return;
        if (code == U_MUTE) volumeAsked = SystemClock.elapsedRealtime();
        if (code == U_RDS || code == U_RADIO) rdsAsked = SystemClock.elapsedRealtime();
        try { util.getClass().getMethod("write", int.class, int.class).invoke(util, code, 255); } catch (Throwable ignored) { }
    }

    void onUtil(int what, int a1, int a2, Object o) {
        if (o instanceof byte[]) { if (what == U_BOX) l.onWord(a1, (byte[]) o); else if (what == Cabin.U_DOORS || what == Cabin.U_SENSORS || what == Cabin.U_AIR) l.onWord(what, (byte[]) o); }
        if (what == U_BOX && o instanceof byte[]) { int about = cabin.frame(a1, (byte[]) o); if (about != Cabin.NOTHING) l.onCabin(about); }
        if ((what == Cabin.U_DOORS || what == Cabin.U_SENSORS || what == Cabin.U_AIR || (what & 0xFFFF) == Cabin.U_SENSORS_OLD) && o instanceof byte[]) { int about = cabin.unit(what & 0xFFFF, (byte[]) o); if (about != Cabin.NOTHING) l.onCabin(about); }
        if (what == U_MUTE) { if (test != null) test.key(SystemClock.elapsedRealtime()); muted = a1 < 0; level = a1 & Integer.MAX_VALUE; if ((a2 & Integer.MAX_VALUE) != 0) levels = a2 & Integer.MAX_VALUE; volumePanel(a1, a2); l.onCar(); l.onMedia(); }   // top bit = mute
        else if (what == U_LIGHTS) { lights = a1 == 1 ? 1 : 0; l.onCar(); }
        else if (what == U_SOURCE) setSource(a1 & 255);
        else if (what == U_RADIO && a1 == 1) { band = a2; l.onMedia(); }
        else if (what == U_RADIO && a1 == 2) { if (a2 != freq) tune(a2); if (o instanceof String && !((String) o).trim().isEmpty()) onRds((String) o, 0); l.onMedia(); }
        else if (what == U_RDS && o instanceof String) { onRds((String) o, a2); l.onMedia(); }
        else if (what == U_BOX && a1 == BOX_CAR && o instanceof byte[]) {   // several times a second
            long now = SystemClock.elapsedRealtime();
            carAt = now;
            drive.frame((byte[]) o, Math.min(now, sentAt));   // the time it came, not the time the screen was free to read it: the timers and the acceleration depend on it
            engine(Math.min(now, sentAt));
            if (test != null && ((byte[]) o).length > 12 && ((byte[]) o)[0] == 2) test.frame((((byte[]) o)[1] & 255) << 8 | ((byte[]) o)[2] & 255, Math.min(now, sentAt));
            if (((byte[]) o).length > 1 && ((byte[]) o)[0] == 1) { tries = 0; if (stateSaid == 0) stateSaid = now; }
            else if (drive.on(now) && drive.brake(now) < 0 && tries < 25 && now - stateAsked > (tries < 5 ? 3000 : 30_000)) { tries++; askState(); }   // the box starts slowly, and only says it by itself on a change, minutes later
            if (drive.service.changed) keepService();
            if (drive.changed || now - driveSavedAt > 60_000) keepDrive();
            float t = outside((byte[]) o);
            if (Float.isNaN(t)) return;
            boolean changed = Float.isNaN(outside()) || Math.round(t) != Math.round(outside);
            outside = t;
            outsideAt = SystemClock.elapsedRealtime();
            if (changed) l.onCar();
        }
    }

    private long carAt;          // last word of the car, whatever it says
    /** ms since the car said anything. The clock goes on while the unit sleeps. */
    long quiet() { return SystemClock.elapsedRealtime() - carAt; }
    /** The driver has stopped the engine and the car says nothing any more. */
    boolean ended() { return stopped && quiet() > 2500 && quiet() < 45_000; }   // later it is the next start

    private boolean stopped;     // engine stopped by the driver, key perhaps still there

    /** Looked at again and again as long as the engine turns: a silence sends no message. */
    private final Runnable watch = this::watch;
    private long watchAt;

    /** Late: the screen was busy, and what the car said meanwhile is still waiting to be read. That is no silence. */
    private void watch() {
        long now = SystemClock.elapsedRealtime();
        if (now - watchAt > 400) again(); else engine(now);
    }

    private void again() { watchAt = SystemClock.elapsedRealtime() + 300; ui.postDelayed(watch, 300); }

    private void engine(long now) {
        ui.removeCallbacks(watch);
        if (closed) return;
        if (stopped && drive.ran()) { stopped = false; l.onEngine(true); }
        int b = drive.brake(now);
        if (drive.stopped(now)) {
            if (b >= 0) brakeWas = b;   // the car may not say it any more
            stopped = true;
            l.onEngine(false);
        } else if (drive.ran()) again();
    }

    /** Temperature outside in °C, NaN when the car has said nothing for 10 minutes. */
    float outside() { return SystemClock.elapsedRealtime() - outsideAt < 600_000 ? outside : Float.NaN; }

    /** Frame 65 as the stock Car info app reads it. Kind 2: engine speed, speed, battery, then tenths of °C on bytes 7 and 8, mileage on 9 to 11, fuel. No mileage: nothing measured yet. */
    static float outside(byte[] b) {
        if (b.length < 13 || b[0] != 2) return Float.NaN;
        int km = (b[9] & 255) << 16 | (b[10] & 255) << 8 | b[11] & 255;
        float t = (short) (b[7] << 8 | b[8] & 255) / 10f;
        return km == 0 || km == 0xFFFFFF || t < -50 || t > 80 ? Float.NaN : t;
    }

    /** Unit: FM in hundredths of MHz, AM (band 2) in kHz. */
    static String frequency(int band, int freq) {
        if (freq <= 0) return "Radio";
        return band == 2 ? freq + " kHz" : String.format(Locale.FRANCE, freq % 10 == 0 ? "%.1f MHz" : "%.2f MHz", freq / 100f);
    }

    // ---------------------------------------------------------------- station names and logos

    private Stations stations;
    private String logoId;
    private Bitmap logo, logoSmall;

    private String[] known() { return band == 2 ? null : name.get(table()); }

    /** Station of this frequency in the nearest town, null when it is not known. */
    private String[] table() {
        if (band == 2) return null;
        try {
            if (stations == null) stations = new Stations(c.getAssets().open("radios.txt"));
            SharedPreferences p = Apps.prefs(c);
            boolean here = p.contains("w_lat");
            return stations.find("", freq, here ? p.getFloat("w_lat", 0) : Double.NaN, here ? p.getFloat("w_lon", 0) : Double.NaN);
        } catch (Exception e) { return null; }
    }

    private Bitmap logo(String id) {
        if (id.equals(logoId)) return logo;
        logoId = id;
        try (java.io.InputStream in = c.getAssets().open("radio_" + id + ".png")) { logo = android.graphics.BitmapFactory.decodeStream(in); }
        catch (Exception e) { logo = null; }
        try (java.io.InputStream in = c.getAssets().open("radio_" + id + "_bar.png")) { logoSmall = android.graphics.BitmapFactory.decodeStream(in); }
        catch (Exception e) { logoSmall = logo; }   // most logos have no special version
        return logo;
    }

    // ---------------------------------------------------------------- what the launcher uses

    private void dress(Now n, String[] s) {
        n.art = s == null ? null : logo(s[1]);
        n.small = n.art == null ? null : logoSmall;
        n.square = s != null && Stations.square(s[1]);
        n.tint = s == null ? 0 : Stations.tint(s[1]);
    }

    /** Session of a radio app: it only gives « HITRADIO » and the programme. Same name, logo and frequency as with the tuner. */
    void dressApp(Now n) {
        String[] s = Stations.byName(n.title);
        if (s == null) return;
        n.title = s[2].toUpperCase(Locale.FRANCE);
        if (n.art == null) dress(n, s);
        String[] here = known();
        if (freq > 0 && !name.wrongFrequency(table()) && (here == null || here == s)) n.artist = frequency(band, freq);   // otherwise the tuner is not on this station
        else if (n.show != null) n.artist = "";
    }

    /** The stock source being heard, or null when it is an Android app (or nothing). */
    Now now() {
        Now n = new Now();
        n.at = SystemClock.elapsedRealtime();
        if (source == RADIO) {
            n.pkg = PKG_RADIO;
            String[] s = known();
            dress(n, s);
            String called = s == null && station.isEmpty() ? null : (s != null ? s[2] : station).toUpperCase(Locale.FRANCE);
            n.title = called != null ? called : frequency(band, freq);   // the name in large, the frequency under it
            n.artist = called != null && freq > 0 && !name.wrongFrequency(table()) ? frequency(band, freq) : band == 2 ? "AM" : "FM";
            n.playing = !muted;
        } else if (source == MUSIC) {
            n.pkg = PKG_MUSIC;
            n.title = title != null && !title.trim().isEmpty() ? title : path != null ? path.substring(path.lastIndexOf('/') + 1) : "Musique";
            n.artist = artist;
            n.dur = musicDur; n.pos = musicPos; n.at = musicAt;
            n.playing = musicPlaying();
        } else if (source == BT) {
            n.pkg = PKG_BT;
            n.title = btTitle != null && !btTitle.trim().isEmpty() ? btTitle : "Bluetooth";
            n.artist = btArtist;
            n.dur = btDur; n.pos = btPos; n.at = btAt;
            n.playing = btPlaying;
        } else return null;
        return n;
    }

    void next() { step(MEDIA_NEXT, BT_NEXT, "next"); }
    void previous() { step(MEDIA_PREV, BT_PREV, "prev"); }

    private void step(int media, int bt, String music) {
        if (source != MUSIC || !music(music)) call(source == BT ? bt : media);
    }

    /** FM cannot pause: like the stock wheel key, the radio's button cuts and restores the sound. */
    void playPause() {
        if (source == MUSIC) { if (!music("pp")) call(musicPlaying() ? MUSIC_PAUSE : MUSIC_PLAY); } else if (source == BT) call(BT_PLAY); else call(VOL_MUTE);
    }

    void changeBand() { call(BAND); }

    /** Same intents as the Music app's own Android widget; they also work while it is closed. */
    boolean music(String action) {
        try { return c.startService(new Intent("com.tw.music.action." + action).putExtra("cmd", action).setClassName(PKG_MUSIC, PKG_MUSIC + ".MusicService")) != null; }
        catch (Exception e) { return false; }
    }

    String report() {
        return "Commandes : " + (xt != null ? "connecté" : bound ? "en attente" : "absent") + "  TWUtil : " + utilState
                + "\nSource : " + source + "  volume : " + volume + "  muet : " + muted + "  phares : " + lights + "  marche arrière : " + reversing
                + "\nRadio : " + frequency(band, freq) + "  " + station + "  textes : " + texts + (name.refused.isEmpty() ? "" : "  refusés : " + name.refused)
                + "\nMusique : " + title + "  " + musicPos / 1000 + "/" + musicDur / 1000 + " s"
                + "\nBluetooth : " + btTitle + (id3At < 0 ? "" : ", dit il y a " + (SystemClock.elapsedRealtime() - id3At) / 1000 + " s") + "  lecture : " + btPlaying
                + "\nSon gardé au retour : " + kept
                + "\nCarPlay : " + zlink + "  relié : " + phone + "  joue : " + phonePlays + " (Android : " + active + ")" + (heard.isEmpty() ? "" : "\n  " + heard()) + "\nMorceau dit par ZLINK : " + CarPlaySong.it.report();
    }

    String carReport() { return drive.report(SystemClock.elapsedRealtime()) + "\nÉtat demandé " + asks + " fois" + (asks == 0 ? "" : stateSaid == 0 ? ", pas de réponse" : ", réponse en " + (stateSaid - stateAsked) + " ms") + "\nTempérature : " + (Float.isNaN(outside()) ? "rien reçu" : outside + " °C"); }
}
