package ma.passat.mib;

/**
 * Doors, air conditioning and parking sensors, as the car's box says them (TWUtil message 1281). Same reading as the unit's own windows,
 * found in com.tw.service (doors, air) and com.tw.reverse (sensors). No Android here: tried by tools/CabinCheck.java.
 */
final class Cabin {
    static final int CAR = 65, AIR = 33, REAR = 34, FRONT = 35, BEEP = 37, WATER = 64;   // first number of the message
    static final int NOTHING = 0, DOORS = 1, CLIMATE = 2, SENSORS = 3, SOUND = 4;

    // ---------------------------------------------------------------- doors

    /** Front left, front right, rear left, rear right, boot. */
    final boolean[] open = new boolean[5];
    boolean ajar;                  // one of them at least
    /** SYSTEM_DOOR, a setting of the unit for the boxes that mix the doors up: 1 front pair, 2 rear pair, 4 left pair, 8 right pair. */
    int swap;

    /** Key turned: a door may have been shut while the unit slept. The car is asked again. */
    void forget() { java.util.Arrays.fill(open, false); ajar = false; }

    private boolean doors(int b) {
        boolean[] d = new boolean[5];
        for (int i = 0; i < 5; i++) d[i] = (b >> i & 1) == 1;
        int[][] pairs = {{0, 1}, {2, 3}, {0, 2}, {1, 3}};
        for (int i = 0; i < 4; i++) if ((swap >> i & 1) == 1) { boolean k = d[pairs[i][0]]; d[pairs[i][0]] = d[pairs[i][1]]; d[pairs[i][1]] = k; }
        if (java.util.Arrays.equals(d, open)) return false;
        System.arraycopy(d, 0, open, 0, 5);
        ajar = d[0] || d[1] || d[2] || d[3] || d[4];
        return true;
    }

    /** One short sentence: the picture shows the rest. */
    String sentence() {
        String[] names = {"avant gauche", "avant droite", "arrière gauche", "arrière droite"};
        String k = "";
        for (int i = 0; i < 4; i++) if (open[i]) k += i;
        boolean b = open[4];
        if (k.isEmpty()) return b ? "Coffre ouvert" : "Tout est fermé";
        if (k.length() == 1) return "Porte " + names[k.charAt(0) - '0'] + (b ? " et coffre ouverts" : " ouverte");
        String w;
        switch (k) {
            case "01": w = "Portes avant"; break;
            case "23": w = "Portes arrière"; break;
            case "02": w = "Portes de gauche"; break;
            case "13": w = "Portes de droite"; break;
            case "0123": w = b ? "Portes" : "Toutes les portes"; break;
            default: w = k.length() + " portes";
        }
        return w + (b ? " et coffre ouverts" : " ouvertes");
    }

    // ---------------------------------------------------------------- air conditioning

    static final float LO = -1, HI = 99;
    float left = Float.NaN, right = Float.NaN;   // °C, LO, HI, NaN = not said
    int fan, seatLeft, seatRight;                // 0 to 7, then 0 to 3
    boolean ac, max, auto, sync, recycle, front, rear, screen, chest, feet;

    private byte[] air;            // last message

    /** True when the unit shows its own window at this message: only when something has changed, never at the first one (com.tw.service, j.a). */
    private boolean air(byte[] b) {
        boolean news = air != null && !java.util.Arrays.equals(air, b);
        air = b.clone();
        if (b.length < 4 || (b[1] & 0x10) == 0) return false;
        int a = b[0], d = b[1], e = b.length > 4 ? b[4] : 0;
        ac = (a & 0x40) != 0;
        recycle = (a & 0x20) != 0 || (e & 0x80) != 0;
        auto = (a & 0x18) != 0;
        sync = (a & 0x04) != 0;
        front = (a & 0x02) != 0;
        rear = (a & 0x01) != 0;
        screen = (d & 0x80) != 0;
        chest = (d & 0x40) != 0;
        feet = (d & 0x20) != 0;
        fan = Math.min(7, d & 15);
        left = degrees(b[2] & 255, left);
        right = degrees(b[3] & 255, right);
        max = (e & 0x04) != 0;
        seatLeft = e >> 4 & 3;
        seatRight = e & 3;
        return news;
    }

    /** was: kept when the code means nothing. */
    private static float degrees(int v, float was) {
        return v == 0 ? LO : v == 31 ? HI : v < 31 ? 18 + (v - 1) / 2f : v < 36 ? 16 + (v - 32) / 2f : was;
    }

    // ---------------------------------------------------------------- parking sensors

    /** From left to right, 0 = nothing, 1 = touching, 10 = far. */
    final int[] ahead = new int[4], behind = new int[4];
    int beep = -1;                 // sound of the sensors: 1 on, 0 off, -1 not said

    private static void sensors(byte[] b, int[] to) { for (int i = 0; i < 4 && i < b.length; i++) { int v = b[i] & 255; to[i] = v > 10 ? 0 : v; } }

    /** Nearest one, 0 = nothing around. */
    int nearest() {
        int m = 0;
        for (int[] s : new int[][]{ahead, behind}) for (int v : s) if (v > 0 && (m == 0 || v < m)) m = v;
        return m;
    }

    static boolean any(int[] s) { return s[0] + s[1] + s[2] + s[3] > 0; }

    void noSensors() { java.util.Arrays.fill(ahead, 0); java.util.Arrays.fill(behind, 0); }

    // ----------------------------------------------------------------

    private final java.util.TreeMap<Integer, Integer> heard = new java.util.TreeMap<>();   // messages of each kind, for the diagnostic
    private float water = Float.NaN;                                                      // engine, in °C: message 64, as com.tw.service.xt reads it. Never asked for

    /** Two short lines: what this car's box really sends, and the last message of the air conditioning as it came. */
    String heard() {
        StringBuilder t = new StringBuilder("Trames :"), h = new StringBuilder("Clim reçue :");
        int n = 0;
        for (java.util.Map.Entry<Integer, Integer> e : heard.entrySet()) if (n++ < 10) t.append(' ').append(e.getKey()).append('×').append(e.getValue());
        if (n == 0) t.append(" aucune");
        if (!Float.isNaN(water)) t.append(", eau ").append(Math.round(water)).append(" °C");
        if (air == null) h.append(" rien"); else for (byte v : air) h.append(String.format(" %02X", v));
        return t + "\n" + h;
    }

    /** What this message is about, NOTHING when nobody has to know. */
    int frame(int kind, byte[] b) {
        if (b == null || b.length == 0) return NOTHING;
        heard.merge(kind, 1, Integer::sum);
        if (kind == WATER) { int v = b[0] & 255; water = v == 0 || v == 255 ? Float.NaN : (v - 48) * .75f; }
        switch (kind) {
            case CAR: return b[0] == 1 && b.length > 1 && doors(b[1]) ? DOORS : NOTHING;
            case AIR: return air(b) ? CLIMATE : NOTHING;
            case REAR: sensors(b, behind); return SENSORS;
            case FRONT: sensors(b, ahead); return SENSORS;
            case BEEP: beep = b[0] & 1; return SOUND;
            default: return NOTHING;
        }
    }
}
