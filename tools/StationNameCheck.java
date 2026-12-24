package ma.passat.mib;

/** javac -d x src/ma/passat/mib/StationName.java src/ma/passat/mib/Stations.java tools/StationNameCheck.java ; java -cp x ma.passat.mib.StationNameCheck
 * Name of the station when the unit repeats the one before (« Medina FM » stuck, seen in the car with NavRadio, December 2026). */
class StationNameCheck {
    static StationName n;
    static long t;
    static String[] st(String s) { return Stations.byName(s); }
    static void is(String what, String[] table, String want) {
        String[] g = n.get(table);
        if (!java.util.Objects.equals(g == null ? null : g[0], want)) throw new AssertionError(what + " : " + (g == null ? null : g[0]) + " au lieu de " + want);
    }
    static void fresh() { n = new StationName(); t = 1_000_000; }
    static void go(int from, int to) { t += 20_000; n.tuned(from, to, t); }
    static void rds(String s, String[] table) { t += 300; n.rds(s, table, false, t); }
    static int app(String s, int freq, int seconds) { int f = 0; for (int i = 0; i < seconds && f == 0; i++) { t += 1000; f = n.app(s, freq, t); } return f; }
    public static void main(String[] a) {
        String[] medina = st("MEDINA"), mars = st("MARS"), hit = st("HIT"), coran = st("CORAN");
        fresh(); rds("MEDINA", medina); is("medina", medina, "medina");
        go(10210, 9120); rds("MEDINA", mars); is("ancien nom en retard", mars, "mars");
        rds("MEDINA", null); is("ancien nom, frequence inconnue", null, null);
        rds("MARS", mars); is("vrai nom", mars, "mars");
        go(9120, 8930); rds("MARS", null); is("deux stations de suite", null, null); rds("HITRADIO", null); is("hit", null, "hit");
        go(8930, 10210); rds("HITRADIO", medina); is("retour sur medina", medina, "medina"); rds("MEDINA", medina); is("retour sur medina", medina, "medina");
        fresh(); rds("MEDINA", null); go(9500, 9620); rds("MEDINA", null); go(9620, 9500); rds("MEDINA", null); is("retour, sans table", null, "medina");
        fresh(); rds("MEDINA", medina); go(10210, 10130); rds("MEDINA", medina); is("meme station, autre emetteur", medina, "medina");
        fresh(); t += 300; n.rds("MEDINA", mars, true, t); is("reponse du poste, vieille", mars, "mars");
        fresh(); rds("MEDINA", null); rds("CORAN", null); is("mot d'une emission", null, "medina"); rds("MEDINA", null); t += 5000; rds("CORAN", null); is("mot repete, nom entre les deux", null, "medina");
        fresh(); rds("MEDINA", null); rds("MARS", null); t += 5000; rds("MARS", null); is("premier nom faux", null, "mars");
        // the radio app: always right, the wheel keys go to the tuner behind its back
        fresh(); rds("MEDINA", medina); app("MARS", 10210, 1); is("volant : le poste reste sur medina", medina, "mars");
        if (!n.wrongFrequency(medina)) throw new AssertionError("frequence d'une autre station");
        if (!n.foreign("MEDINA", medina) || !n.foreign("SOUNA", medina) || n.foreign("MARS", mars) || n.foreign("SPORT", mars)) throw new AssertionError("texte d'une autre station");
        go(9120, 10210); rds("MEDINA", medina); app("MARS", 10210, 1); is("volant : le poste revient sur medina", medina, "mars");
        go(10210, 9120); app("MARS", 9120, 1); is("le poste suit", mars, "mars"); if (n.wrongFrequency(mars)) throw new AssertionError("bonne frequence cachee");
        app(null, 9120, 1); rds("HITRADIO", null); is("appli fermee", null, "hit");
        fresh(); rds("MEDINA", medina); if (app("91.2", 10210, 1) != 0) throw new AssertionError("trop vite"); if (app("91.2", 10210, 3) != 9120) throw new AssertionError("frequence donnee par l'appli");
        String[][] f = {{"91.2", "9120"}, {"91,20 MHz", "9120"}, {"FM 100.3", "10030"}, {"HIT 100.3", "0"}, {"12.5", "0"}, {"MARS", "0"}, {"107.75", "10775"}};
        for (String[] c : f) if (StationName.frequency(c[0]) != Integer.parseInt(c[1])) throw new AssertionError(c[0]);
        System.out.println("nom de station OK");
    }
}
