package ma.passat.mib;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Moroccan FM stations: name and logo from the RDS text, else from the frequency.
 * The same frequency is another station in another town, so the nearest transmitter using it decides (assets/radios.txt).
 */
final class Stations {
    /** id (as in radios.txt), logo (assets/radio_*.png), name shown, then the RDS texts that identify it. */
    private static final String[][] ALL = {
            {"hit", "hit", "Hit Radio", "HITRADI", "HIT"}, {"r2m", "r2m", "Radio 2M", "RADIO2M", "2M", "2MRADIO"},
            {"u", "u", "U Radio", "URADIO", "URBANRAD"}, {"luxe", "luxe", "Luxe Radio", "LUXERAD", "LUXE"},
            {"medi1", "medi1", "Medi 1 Radio", "MEDI1"}, {"med", "med", "Med Radio", "MEDRADI"},
            {"medina", "medina", "Medina FM", "MEDINA"}, {"mfm", "mfm", "MFM Radio", "MFM"},
            {"reg-marrakech", "snrt", "Radio Marrakech", "MARRAKEC"}, {"mars", "mars", "Radio Mars", "RADIOMAR", "MARS"}, {"aswat", "aswat", "Radio Aswat", "ASWAT"},
            {"atlantic", "atlantic", "Atlantic Radio", "ATLANTIC"}, {"chada", "chada", "Chada FM", "CHADA"},
            {"cap", "cap", "Cap Radio", "CAPRADI"}, {"plus", "plus", "Radio Plus", "RADIOPLU"},
            {"azawan", "azawan", "Radio Azawan", "AZAWAN"}, {"idaa", "idaa", "Al Idaa Al Watania", "WATANIA"},
            {"inter", "inter", "Chaîne Inter", "CHAINEIN"}, {"amazigh", "snrt", "Radio Amazigh", "AMAZIGH"},
            {"coran", "snrt", "Radio Mohammed\u00A0VI", "CORAN", "QURAN"},
            {"reg-agadir", "snrt", "Radio Agadir"}, {"reg-casablanca", "snrt", "Radio Casablanca"}, {"reg-laayoune", "snrt", "Radio Laâyoune"},
            {"reg-dakhla", "snrt", "Radio Dakhla"}, {"reg-oujda", "snrt", "Radio Oujda"},
            {"reg-hoceima", "snrt", "Radio Al Hoceima"}, {"reg-meknes", "snrt", "Radio Meknès"}, {"reg-fes", "snrt", "Radio Fès"},
            {"reg-tanger", "snrt", "Radio Tanger"}, {"reg-tetouan", "snrt", "Radio Tétouan"}};
    private static final double REACH = 100;   // km: beyond, the station heard is not the one in the table

    private static final class Site { double lat, lon; final List<Object[]> freqs = new ArrayList<>(); }   // {id, frequency}

    private final List<Site> sites = new ArrayList<>();

    Stations(InputStream in) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            for (String l; (l = r.readLine()) != null; ) {
                if (l.isEmpty() || l.startsWith("#")) continue;
                String[] w = l.split(" ");
                Site s = new Site();
                s.lat = Double.parseDouble(w[0]);
                s.lon = Double.parseDouble(w[1]);
                for (int i = 2; i < w.length; i++) {
                    int e = w[i].indexOf('=');
                    for (String f : w[i].substring(e + 1).split(",")) s.freqs.add(new Object[]{w[i].substring(0, e), Integer.parseInt(f)});
                }
                sites.add(s);
            }
        }
    }

    /** {id, logo, name…} or null. NaN position: the frequency is only trusted when it is the same station everywhere. */
    String[] find(String rds, int freq, double lat, double lon) {
        String[] s = byName(rds);
        return s != null ? s : byId(byFrequency(freq, lat, lon));
    }

    static boolean square(String logo) { return java.util.Arrays.asList("hit", "chada", "azawan", "med").contains(logo); }

    /** Background for the logos whose own colour would hide them; 0 for the others. */
    static int tint(String logo) {
        switch (logo) {
            case "medi1": return 0xFF2A5C9E;
            case "medina": case "luxe": case "r2m": return 0xFF5F7488;
            case "snrt": return 0xFF2F6CA8;
            default: return 0;
        }
    }

    static String[] byName(String rds) {
        String t = rds == null ? "" : java.text.Normalizer.normalize(rds, java.text.Normalizer.Form.NFD).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        for (String[] s : ALL) for (int i = 3; i < s.length; i++)
            if (s[i].length() < 5 ? t.equals(s[i]) || t.equals(s[i] + "FM") : t.contains(s[i])) return s;   // short ones would match inside other words
        return null;
    }

    /** The text (A-Z, 0-9 only) is nothing but a short name of this station, as sent by RDS. */
    static boolean called(String text, String name) {
        for (String[] s : ALL) if (s[2].equals(name)) for (int i = 3; i < s.length; i++) if (text.equals(s[i]) || text.equals(s[i] + "FM")) return true;
        return false;
    }

    private String byFrequency(int freq, double lat, double lon) {
        boolean known = !Double.isNaN(lat);
        String id = null;
        double best = REACH;
        for (Site s : sites) for (Object[] f : s.freqs) {
            if ((Integer) f[1] != freq) continue;
            if (!known) {
                if (id != null && !id.equals(f[0])) return null;
                id = (String) f[0];
                continue;
            }
            double x = (s.lon - lon) * Math.cos(Math.toRadians(lat)), y = s.lat - lat, km = 111.2 * Math.sqrt(x * x + y * y);
            if (km < best) { best = km; id = (String) f[0]; }
        }
        return id;
    }

    private static String[] byId(String id) {
        for (String[] s : ALL) if (s[0].equals(id)) return s;
        return null;
    }
}
