import ma.passat.mib.*;
// Self-check: the head unit's real app labels must get the expected VW glyph colour.
public class StyleCheck {
    public static void main(String[] a) throws Exception {
        java.lang.reflect.Method m = Class.forName("ma.passat.mib.Apps").getDeclaredMethod("styleFor", String.class);
        m.setAccessible(true);
        String[][] cases = {{"Car info","2BB5C9"},{"Car Settings","FF7A1A"},{"Settings","B8BBC0"},{"Bluetooth","4CD964"},
            {"Radio","FF7A1A"},{"Music","FF3048"},{"Spotify","3DDC84"},{"Maps","5BC8E8"},{"ZLINK","4C8DF6"},{"D3Dview","8C96FF"},
            {"DSP","FF8A1E"},{"Ambient","B07CFF"},{"Weather","FFC23D"},{"Steering Wheel","E8E8EA"},{"Fan","5BC8E8"},{"Offline Map navigation","5BC8E8"},{"AUX","E8E8EA"}};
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
    static void eq(Object got, Object want) { if (!want.equals(got)) throw new AssertionError(got + " au lieu de " + want); }
    public static void main(String[] a) throws Exception {
        Class<?>[] ii = {int.class, int.class};
        eq(call("NavWindow", "between", ii, 40, 42), 41);   // one task in between: the nav app
        eq(call("NavWindow", "between", ii, 40, 41), -1);   // already running
        eq(call("NavWindow", "between", ii, 40, 43), -1);   // two: cannot tell
        eq(call("NavWindow", "between", ii, -1, 1), -1);    // Android refused the mark
        Class<?>[] si = {String.class, int.class};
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
    }
}
