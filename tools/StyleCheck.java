import ma.passat.mib.*;
// Self-check: the head unit's real app labels must get the expected VW glyph colour.
public class StyleCheck {
    public static void main(String[] a) throws Exception {
        java.lang.reflect.Method m = Class.forName("ma.passat.mib.Apps").getDeclaredMethod("styleFor", String.class);
        m.setAccessible(true);
        String[][] cases = {{"Car info","2BB5C9"},{"Car Settings","FF7A1A"},{"Settings","B8BBC0"},{"Bluetooth","4CD964"},
            {"Radio","FF7A1A"},{"Music","FF3048"},{"Spotify","3DDC84"},{"Maps","5BC8E8"},{"ZLINK","4C8DF6"},{"D3Dview","8C96FF"},
            {"DSP","FF8A1E"},{"Ambient","B07CFF"},{"Weather","FFC23D"},{"Steering Wheel","E8E8EA"},{"Fan","5BC8E8"},{"Offline Map navigation","5BC8E8"},{"AUX","E8E8EA"},{"Launcher","B07CFF"},{"Réglages","B8BBC0"},{"Clock","E8E8EA"},{"Horloge","E8E8EA"},{"DVR","8C96FF"},{"TV","5BC8E8"},{"HDMI","E8E8EA"},{"CP","4C8DF6"},{"NavRadio+","FF7A1A"},{"Color","000000"},{"File manager","FFC23D"},{"Gmail","FF3048"},{"WhatsApp","3DDC84"},{"Disc","5BC8E8"}};
        int bad = 0;
        for (String[] c : cases) {
            Object s = m.invoke(null, c[0]);
            java.lang.reflect.Field f = s == null ? null : s.getClass().getDeclaredField("color"); if (f != null) f.setAccessible(true);
            String col = s == null ? "none" : String.format("%06X", ((int) f.get(s)) & 0xFFFFFF);
            if (!col.equals(c[1])) { System.out.println("MISMATCH " + c[0] + " -> " + col); bad++; }
        }
        System.out.println(bad == 0 ? "styles OK (" + cases.length + " apps)" : bad + " mismatches");
    }
}
class VersionCheck {
    public static void main(String[] a) throws Exception {
        java.lang.reflect.Method m = Class.forName("ma.passat.mib.Updater").getDeclaredMethod("compare", String.class, String.class);
        m.setAccessible(true);
        Object[][] cases = {{"v1.2", "1.1", 1}, {"1.10", "1.9", 1}, {"v1.1", "1.1", 0}, {"1.0", "1.1", -1}, {"v2", "1.9.9", 1}};
        for (Object[] c : cases) if ((int) m.invoke(null, c[0], c[1]) != (int) c[2]) throw new AssertionError(c[0] + " vs " + c[1]);
        System.out.println("versions OK");
    }
}

class BackCheck {
    public static void main(String[] a) throws Exception {
        java.lang.reflect.Method m = Class.forName("ma.passat.mib.HomeService").getDeclaredMethod("keepsPlaying", String.class, String.class);
        m.setAccessible(true);
        Object[][] cases = {{"com.syu.radio", null, true}, {"com.syu.music", null, true}, {"com.spotify.music", null, true},
                {"com.syu.bt", null, true}, {"com.my.player", "com.my.player", true}, {"com.google.android.apps.maps", null, false},
                {"com.android.settings", null, false}, {null, null, false}};
        for (Object[] c : cases) if ((boolean) m.invoke(null, c[0], c[1]) != (boolean) c[2]) throw new AssertionError(c[0]);
        System.out.println("retour OK");
    }
}

class BackTopwayCheck {
    public static void main(String[] a) throws Exception {
        java.lang.reflect.Method m = Class.forName("ma.passat.mib.HomeService").getDeclaredMethod("keepsPlaying", String.class, String.class);
        m.setAccessible(true);
        Object[][] cases = {{"com.tw.radio", true}, {"com.tw.media", true}, {"com.tw.bt", true}, {"com.tw.music", true},
                {"com.waze", false}, {"com.google.android.apps.maps", false}, {"com.android.settings", false}};
        for (Object[] c : cases) if ((boolean) m.invoke(null, c[0], null) != (boolean) c[1]) throw new AssertionError(c[0]);
        System.out.println("retour Topway OK");
    }
}

class TopwayCheck {
    static Object call(String cls, String name, Class<?>[] t, Object... v) throws Exception {
        java.lang.reflect.Method m = Class.forName("ma.passat.mib." + cls).getDeclaredMethod(name, t);
        m.setAccessible(true);
        return m.invoke(null, v);
    }
    static void eq(Object got, Object want) { if (!java.util.Objects.equals(want, got)) throw new AssertionError(got + " au lieu de " + want); }
    public static void main(String[] a) throws Exception {
        Class<?>[] ii = {int.class, int.class};
        eq(call("NavWindow", "between", ii, 40, 42), 41);   // one task in between: the nav app
        eq(call("NavWindow", "between", ii, 40, 41), -1);   // already running
        eq(call("NavWindow", "between", ii, 40, 43), -1);   // two: cannot tell
        eq(call("NavWindow", "between", ii, -1, 1), -1);    // Android refused the mark
        Class<?>[] si = {String.class, int.class};
        Class<?>[] rl = {String.class, String.class, java.util.List.class, java.util.List.class};
        java.util.List<Integer> ids = java.util.Arrays.asList(7, 12, 15);
        eq(call("NavWindow", "real", rl, "me", "waze", ids, java.util.Arrays.asList("me", "waze", "radio")), "12");
        eq(call("NavWindow", "real", rl, "me", "waze", ids, java.util.Arrays.asList("me", "radio", "maps")), "");     // closed
        eq(call("NavWindow", "real", rl, "me", "waze", ids, java.util.Arrays.asList("me", "me", "me")), null);         // Android hides the others
        eq(call("NavWindow", "add", si, "", 89), "89");
        eq(call("NavWindow", "add", si, "89", 117), "89,117");
        eq(call("NavWindow", "add", si, "89,117", 89), "89,117");
        eq(call("NavWindow", "add", si, "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20", 21), "2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21");
        eq(call("Tw", "frequency", ii, 0, 9110), "91,1 MHz");
        eq(call("Tw", "frequency", ii, 0, 10375), "103,75 MHz");
        eq(call("Tw", "frequency", ii, 2, 1530), "1530 kHz");
        eq(call("Tw", "frequency", ii, 0, 0), "Radio");
        Class<?>[] ss = {String.class, String.class};
        eq(call("HomeService", "stockHome", ss, "com.dofun.variety", "com.dofun.overseasvariety.Launcher"), true);
        eq(call("HomeService", "stockHome", ss, "com.dofun.variety", "com.dofun.variety.online.DomesticOnlineActivity"), false);
        eq(call("HomeService", "stockHome", ss, "ma.passat.mib", "x.Launcher"), false);
        System.out.println("Topway OK");
        StationCheck.main(a);
    }
}

/** Station from the RDS text, else from the frequency in the nearest town. Run from the project folder. */
class StationCheck {
    static Object stations;
    static String id(String rds, int freq, double lat, double lon) throws Exception {
        java.lang.reflect.Method m = stations.getClass().getDeclaredMethod("find", String.class, int.class, double.class, double.class);
        m.setAccessible(true);
        String[] s = (String[]) m.invoke(stations, rds, freq, lat, lon);
        return s == null ? "-" : s[0];
    }
    public static void main(String[] a) throws Exception {
        java.lang.reflect.Constructor<?> k = Class.forName("ma.passat.mib.Stations").getDeclaredConstructor(java.io.InputStream.class);
        k.setAccessible(true);
        java.io.File f = new java.io.File(a.length > 0 ? a[0] : ".", "assets/radios.txt");
        stations = k.newInstance(new java.io.FileInputStream(f));
        double cLat = 33.59, cLon = -7.61, rLat = 34.01, rLon = -6.83, no = Double.NaN;
        Object[][] cases = {{"", 10030, cLat, cLon, "hit"}, {"", 9310, cLat, cLon, "r2m"}, {"", 8880, cLat, cLon, "u"}, {"", 9920, cLat, cLon, "luxe"},
                {"", 9980, rLat, rLon, "hit"}, {"", 10050, rLat, rLon, "mfm"}, {"", 10050, 33.26, -8.51, "hit"},   // same frequency, two towns
                {"", 10390, 31.63, -8.0, "u"}, {"", 10390, 34.03, -5.0, "aswat"},
                {"", 10030, 48.85, 2.35, "-"}, {"", 10050, no, no, "-"}, {"", 8755, cLat, cLon, "-"}, {"", 0, cLat, cLon, "-"},
                {"HIT RADIO", 8755, cLat, cLon, "hit"}, {"HitRadio", 0, no, no, "hit"}, {"MEDI 1", 0, no, no, "medi1"}, {"MEDINAFM", 0, no, no, "medina"},
                {"MED RADIO", 0, no, no, "med"}, {"WHITNEY", 10030, cLat, cLon, "hit"}, {"WHITNEY", 8755, cLat, cLon, "-"}, {"Radio 2M", 0, no, no, "r2m"},
                {"RADIO MARRAKECH", 0, no, no, "reg-marrakech"}, {"RADIO MARS", 0, no, no, "mars"}, {"RADIOMAR", 0, no, no, "mars"}};
        for (Object[] c : cases) TopwayCheck.eq(id((String) c[0], (Integer) c[1], (Double) c[2], (Double) c[3]), c[4]);
        java.lang.reflect.Field all = stations.getClass().getDeclaredField("ALL");
        all.setAccessible(true);
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (String[] s : (String[][]) all.get(null)) {
            ids.add(s[0]);
            if (!new java.io.File(f.getParent(), "radio_" + s[1] + ".png").exists()) throw new AssertionError("logo absent : " + s[1]);
        }
        for (String l : java.nio.file.Files.readAllLines(f.toPath())) if (!l.startsWith("#")) for (String w : l.split(" "))
            if (w.contains("=") && !ids.contains(w.substring(0, w.indexOf('=')))) throw new AssertionError("station inconnue : " + w);
        System.out.println("stations OK");
        ProgrammeCheck.main(a);
    }
}

/** Programme on air, put together from the RDS texts of 8 letters and from what the radio app says. */
class ProgrammeCheck {
    static Class<?> k;
    static Object p;
    static long t;
    static Object call(String m, Class<?>[] c, Object... a) throws Exception { java.lang.reflect.Method x = k.getDeclaredMethod(m, c); x.setAccessible(true); return x.invoke(p, a); }
    static void fresh() throws Exception { java.lang.reflect.Constructor<?> c = k.getDeclaredConstructor(); c.setAccessible(true); p = c.newInstance(); }
    static void rds(String... s) throws Exception { for (String x : s) { t += 2000; call("rds", new Class<?>[]{String.class, String.class, long.class}, x, "Hit Radio", t); now(); } }
    static void app(String... s) throws Exception { t += 1000; call("app", new Class<?>[]{java.util.List.class, String.class, long.class}, java.util.Arrays.asList(s), "Hit Radio", t); }
    static void tuned(int from, int to) throws Exception { call("tuned", new Class<?>[]{int.class, int.class, long.class}, from, to, t); }
    static Object now() throws Exception { return call("now", new Class<?>[]{long.class}, t); }
    static void clean(String in, String out) throws Exception { TopwayCheck.eq(call("clean", new Class<?>[]{String.class, String.class}, in, "Hit Radio"), out); }
    public static void main(String[] a) throws Exception {
        k = Class.forName("ma.passat.mib.Programme");
        t = 1_000_000;
        fresh();
        for (String s : new String[]{"HITRADIO", "Hit Radio", "HIT RADI", "100.3", "100,3 MHz", "FM", "FM1", "RADIO", "NavRadio+", " ", "P3", "www.hitradio.ma"}) clean(s, null);
        clean("HIT RADIO - Momo Morning Show", "Momo Morning Show");
        clean("Momo Morning Show | HIT RADIO 100.3", "Momo Morning Show");
        clean("MOMO MORNING SHOW / 0530 30 30 30", "MOMO MORNING SHOW");   // as sent by NavRadio in the car
        for (String[] s : new String[][]{{"MEDI1", "Medi 1 Radio"}, {"2M", "Radio 2M"}, {"MFM", "MFM Radio"}, {"ASWAT FM", "Radio Aswat"}, {"HIT", "Hit Radio"}, {"CORAN", "Radio Mohammed\u00A0VI"}})
            TopwayCheck.eq(call("clean", new Class<?>[]{String.class, String.class}, s[0], s[1]), null);   // short name of the station, no programme
        TopwayCheck.eq(call("clean", new Class<?>[]{String.class, String.class}, "MEDI1 MATIN", "Medi 1 Radio"), "MEDI1 MATIN");
        clean("MOMO MORNING SHOW / 0530303030", "MOMO MORNING SHOW");
        clean("Top 50 2026", "Top 50 2026");
        clean("Le Morning de Momo", "Le Morning de Momo");
        clean("HITS DU MOMENT", "HITS DU MOMENT");
        clean("\u0635\u0628\u0627\u062D \u0627\u0644\u062E\u064A\u0631", "\u0635\u0628\u0627\u062D \u0627\u0644\u062E\u064A\u0631");
        rds("SHOW", "HITRADIO");                                   // tuned in the middle: a piece alone is not shown
        TopwayCheck.eq(now(), null);
        rds("MOMO", "MORNING", "SHOW"); TopwayCheck.eq(now(), null);
        rds("HITRADIO"); TopwayCheck.eq(now(), "MOMO MORNING SHOW");
        rds("LE", "DRIVE"); TopwayCheck.eq(now(), "MOMO MORNING SHOW");
        rds("HITRADIO"); TopwayCheck.eq(now(), "LE DRIVE");         // next programme
        t += 100_000; TopwayCheck.eq(now(), null);                  // only its name for a while
        rds("MORNING"); t += 7000; TopwayCheck.eq(now(), "MORNING"); // a text that stays
        tuned(10030, 8810); TopwayCheck.eq(now(), null);
        fresh();
        String roll = "MOMO MORNING SHOW  HIT RADIO  ";
        for (int i = 0; i < 45; i++) rds((roll + roll + roll).substring(i, i + 8));
        TopwayCheck.eq(now(), "MOMO MORNING SHOW");                // letter by letter
        fresh();
        rds("HIT RADIO : Momo Morning Show"); TopwayCheck.eq(now(), "Momo Morning Show");
        fresh();
        app("HITRADIO", "FM"); TopwayCheck.eq(now(), null);
        app("Momo Morning Show", "HITRADIO"); TopwayCheck.eq(now(), "Momo Morning Show");
        t += 5000; tuned(10030, 8810);
        app("Momo Morning Show", "HITRADIO"); TopwayCheck.eq(now(), null);   // still the text of the station before
        app("Le Drive de 17 h", "HITRADIO"); TopwayCheck.eq(now(), "Le Drive de 17 h");
        fresh();
        app("Momo Morning Show"); t += 5000; tuned(0, 10030); app("Momo Morning Show");
        TopwayCheck.eq(now(), "Momo Morning Show");                // the frequency came later than the text
        t += 5000; tuned(10030, 8810); app("Momo Morning Show"); TopwayCheck.eq(now(), null);
        tuned(8810, 9000); app("Momo Morning Show"); TopwayCheck.eq(now(), null);
        tuned(9000, 10030); app("Momo Morning Show"); TopwayCheck.eq(now(), "Momo Morning Show");   // back on its station
        System.out.println("programme OK");
    }
}
