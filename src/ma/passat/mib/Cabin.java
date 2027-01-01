package ma.passat.mib;

/**
 * Doors, air conditioning and parking sensors, as the unit says them. Two ways, depending on the car's box: raw frames (TWUtil message 1281),
 * or one message of its own for each (1285, 1287, 1289), the same for every car. Same reading as the unit's own windows,
 * found in com.tw.service (doors, air) and com.tw.reverse (sensors). No Android here: tried by tools/CabinCheck.java.
 */
final class Cabin {
    static final int CAR = 65, AIR = 33, REAR = 34, FRONT = 35, BEEP = 37, WATER = 64;   // first number of the message
    static final int U_DOORS = 1285, U_SENSORS = 1287, U_AIR = 1289, U_SENSORS_OLD = 0x8507;   // messages of their own; the last one is ignored once 1287 has come
    static final int NOTHING = 0, DOORS = 1, CLIMATE = 2, SENSORS = 3, SOUND = 4;

    // ---------------------------------------------------------------- doors

    /** Front left, front right, rear left, rear right, boot. */
    final boolean[] open = new boolean[5];
    boolean ajar;                  // one of them at least
    boolean doorsTold;             // the car has said something about them since the key
    /** SYSTEM_DOOR, a setting of the unit for the boxes that mix the doors up: 1 front pair, 2 rear pair, 4 left pair, 8 right pair. */
    int swap;

    /** Key turned: a door may have been shut while the unit slept. The car is asked again. */
    void forget() { java.util.Arrays.fill(open, false); ajar = doorsTold = false; }

    private boolean doors(int b) {
        boolean[] d = new boolean[5];
        for (int i = 0; i < 5; i++) d[i] = (b >> i & 1) == 1;
        return doors(d);
    }

    private boolean doors(boolean[] d) {
        doorsTold = true;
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
    boolean ac, max, auto, recycle, front, rear, screen, chest, feet;

    /** Switched off: the car then shows no temperature at all, though its box goes on sending the last one. */
    boolean off() { return fan == 0 && !ac && !auto && !max && !front; }

    private byte[] air;            // last message
    float[] was;                   // all it said before the last message, in the order of Voyage; null at the first one
    float[] state() { return new float[]{left, right, fan, seatLeft, seatRight, n(ac), n(max), n(auto), n(recycle), n(front), n(rear), n(screen), n(chest), n(feet), n(off())}; }
    private static int n(boolean b) { return b ? 1 : 0; }

    /** True when the unit shows its own window at this message: only when something has changed, never at the first one (com.tw.service, j.a). */
    private boolean air(byte[] b) {
        boolean news = air != null && !java.util.Arrays.equals(air, b);
        was = air == null ? null : state();
        air = b.clone();
        if (b.length < 4 || (b[1] & 0x10) == 0) return false;
        int a = b[0], d = b[1], e = b.length > 4 ? b[4] : 0;
        ac = (a & 0x40) != 0;
        recycle = (a & 0x20) != 0 || (e & 0x80) != 0;
        auto = (a & 0x18) != 0;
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

    /** Message 1289 (com.tw.service, j.a): other bits and another scale than the raw frame. */
    private boolean unitAir(byte[] b) {
        boolean news = air != null && !java.util.Arrays.equals(air, b);
        was = air == null ? null : state();
        air = b.clone();
        if (b.length < 5 || (b[1] & 0x10) == 0) return false;
        int a = b[0], d = b[1], e = b[4], s = b.length > 5 ? b[5] : 0;
        ac = (a & 0x40) != 0;
        recycle = (a & 0x20) != 0 || (e & 0x20) != 0;
        auto = (a & 0x18) != 0;
        front = (e & 0x80) != 0;                 // the unit reads it twice, this one last
        rear = (e & 0x40) != 0;
        screen = (d & 0x80) != 0;
        chest = (d & 0x40) != 0;
        feet = (d & 0x20) != 0;
        fan = Math.min(7, d & 15);
        boolean f = (e & 1) != 0;                // the box counts in Fahrenheit
        left = unitDegrees(b[seats ? 3 : 2] & 255, f, left);
        right = unitDegrees(b[seats ? 2 : 3] & 255, f, right);
        max = (e & 0x08) != 0;
        seatLeft = Math.min(3, s >> 4 & 7);
        seatRight = Math.min(3, s & 7);
        return news;
    }

    boolean seats;                 // LEFT_RIGHT_SEAT, a setting of the unit: the two temperatures change places

    private static float unitDegrees(int v, boolean f, float was) {
        return v == 0 ? LO : v == 47 ? HI : v > 47 ? was : f ? Math.round((v + 28) / 1.8f * 2) / 2f : 14 + (v - 1) / 2f;   // the same as the display of the car (films of 27 December 2026: 23.0, 22.0, 24.0, at rest)
    }

    /** was: kept when the code means nothing. */
    private static float degrees(int v, float was) {
        return v == 0 ? LO : v == 31 ? HI : v < 31 ? 18 + (v - 1) / 2f : v < 36 ? 16 + (v - 32) / 2f : was;
    }

    // ---------------------------------------------------------------- parking sensors

    /** From left to right, 0 = nothing, 1 = touching, 10 = far. */
    final int[] ahead = new int[4], behind = new int[4];
    int beep = -1;                 // sound of the sensors: 1 on, 0 off, -1 not said
    int wish = -1;                 // what the key last asked for, the same way
    /** What the car says; until it has said anything, what was asked, on at first. */
    boolean sound() { return beep >= 0 ? beep == 1 : wish != 0; }

    private static void sensors(byte[] b, int[] to) { for (int i = 0; i < 4 && i < b.length; i++) { int v = b[i] & 255; to[i] = v > 10 ? 0 : v; } }

    private boolean said;          // its last message had an obstacle: the first « nothing » after it counts, even long after, as for the unit (RadarView2.isInvalid)

    /** Message 1287: behind on 0 to 3 with their limit on 4, ahead on 5 to 8 with theirs on 9. */
    private boolean unitSensors(byte[] b) {
        if (b.length < 10) return false;
        boolean was = said || any(behind) || any(ahead);
        unitSensors(b, 0, behind);
        unitSensors(b, 5, ahead);
        said = any(behind) || any(ahead);
        return was || said;
    }

    private static void unitSensors(byte[] b, int from, int[] to) {
        int far = b[from + 4] & 255;
        for (int i = 0; i < 4; i++) { int v = b[from + i] & 255; to[i] = v < far ? Math.min(10, v * 11 / far + 1) : 0; }
    }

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

    private final java.util.TreeMap<Integer, byte[]> last = new java.util.TreeMap<>();     // the last one of each kind we know nothing of, and of the unit's own messages
    private static String hex(byte[] b) { StringBuilder h = new StringBuilder(); for (int i = 0; i < b.length && i < 19; i++) h.append(String.format(" %02X", b[i])); return h.toString(); }

    /** Three short lines: what this car really sends, the last message of the air conditioning, then those of the other kinds as they came. */
    String heard() {
        StringBuilder t = new StringBuilder("Trames :"), h = new StringBuilder("Clim reçue :");
        int n = 0;
        for (java.util.Map.Entry<Integer, Integer> e : heard.entrySet()) if (n++ < 12) t.append(' ').append(e.getKey()).append('×').append(e.getValue());
        if (n == 0) t.append(" aucune");
        if (!Float.isNaN(water)) t.append(", eau ").append(Math.round(water)).append(" °C");
        if (air == null) h.append(" rien"); else for (byte v : air) h.append(String.format(" %02X", v));
        n = 0;
        for (java.util.Map.Entry<Integer, byte[]> e : last.entrySet()) if (n++ < 6) h.append(n == 1 ? "\n" : " | ").append(e.getKey()).append(" :").append(hex(e.getValue()));
        return t + "\n" + h;
    }

    /** A message of its own (1285, 1287, 1289). */
    int unit(int what, byte[] b) {
        if (b == null || b.length == 0) return NOTHING;
        if (what == U_SENSORS_OLD && heard.containsKey(U_SENSORS)) return NOTHING;
        heard.merge(what, 1, Integer::sum);
        if (what != U_AIR) last.put(what, b.clone());
        switch (what) {
            case U_DOORS: { int v = b[0]; return doors(new boolean[]{(v & 0x40) != 0, (v & 0x80) != 0, (v & 0x10) != 0, (v & 0x20) != 0, (v & 0x08) != 0}) ? DOORS : NOTHING; }
            case U_SENSORS: case U_SENSORS_OLD: return unitSensors(b) ? SENSORS : NOTHING;
            case U_AIR: return unitAir(b) ? CLIMATE : NOTHING;
            default: return NOTHING;
        }
    }

    /** What this raw frame is about, NOTHING when nobody has to know. */
    int frame(int kind, byte[] b) {
        if (b == null || b.length == 0) return NOTHING;
        heard.merge(kind, 1, Integer::sum);
        if (kind == WATER) { int v = b[0] & 255; water = v == 0 || v == 255 ? Float.NaN : (v - 48) * .75f; }
        switch (kind) {
            case CAR: return b[0] == 1 && b.length > 1 && !heard.containsKey(U_DOORS) && doors(b[1]) ? DOORS : NOTHING;
            case AIR: return air(b) ? CLIMATE : NOTHING;
            case REAR: sensors(b, behind); return SENSORS;
            case FRONT: sensors(b, ahead); return SENSORS;
            case BEEP: beep = b[0] & 1; return SOUND;
            case WATER: return NOTHING;
            default: last.put(kind, b.clone()); return NOTHING;
        }
    }
}
