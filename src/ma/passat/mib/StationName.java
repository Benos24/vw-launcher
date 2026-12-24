package ma.passat.mib;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which station is on: from the RDS texts of the unit, the title of the radio app (NavRadio) and the table of frequencies.
 * The unit can repeat the name of the station before once the next one is on: seen in the car, « Medina FM » stuck on every station.
 * No Android in this class: checked by tools/StationNameCheck.java. Stations are the lines of Stations.ALL: compared with ==.
 */
final class StationName {
    private static final long SURE = 4000;     // a name against the others has to last, or to come back after that long
    private static final long SETTLED = 10_000;

    private String[] rds, other;               // recognised by RDS; another one heard since, not believed yet
    private long otherAt, tunedAt;
    private Set<String> heard = new LinkedHashSet<>(), old = new LinkedHashSet<>();   // texts on this station; on the one before
    private int oldFreq;
    private String title = "";                 // of the radio app
    private String[] app;
    private long titleAt;
    final Set<String> refused = new LinkedHashSet<>();   // for the diagnostic

    /** Another frequency. */
    void tuned(int from, int to, long now) {
        if (!heard.isEmpty()) { old = heard; oldFreq = from; heard = new LinkedHashSet<>(); }
        else if (to == oldFreq) { old.clear(); oldFreq = 0; }   // back on the station that says these texts
        rds = other = null;
        tunedAt = now;
        refused.clear();
    }

    /**
     * RDS text of the unit. table: the station of this frequency in this town, or null. answer: we have just asked, the unit only repeats what it had.
     * False: it belongs to another station, to be ignored altogether.
     */
    boolean rds(String text, String[] table, boolean answer, long now) {
        String t = text.trim();
        if (t.isEmpty()) return false;
        String[] s = Stations.byName(t);
        if (now - tunedAt > SETTLED && !heard.isEmpty()) old.clear();   // this station has spoken: the unit is up to date
        if (old.contains(t) && (s == null || s != table) || answer && s != null && table != null && s != table && s != rds) {
            if (refused.size() < 4) refused.add(t);
            return false;
        }
        if (heard.size() < 40) heard.add(t);
        if (s == null) return true;
        if (rds == null || s == rds) { rds = s; other = null; }
        else if (s != other) { other = s; otherAt = now; }              // can be a word of the programme
        else if (now - otherAt > SURE) { rds = s; other = null; }       // twice, and never the first name in between
        return true;
    }

    /**
     * Title of the radio app, null when it does not play. What it says is always believed: the keys of the steering wheel go straight to the tuner,
     * which then tells its own station while the app plays another one. Returns the frequency it shows when it is not the one of the unit, else 0.
     */
    int app(String said, int freq, long now) {
        String t = said == null ? "" : said.trim();
        if (!t.equals(title)) { title = t; titleAt = now; }
        app = Stations.byName(t);
        int shown = frequency(t);
        return shown > 0 && shown != freq && now - Math.max(titleAt, tunedAt) > 1500 ? shown : 0;   // the unit first, it is often about to say the same
    }
    /** « 91.2 », « 91,20 MHz », « FM 91.2 »: a frequency and nothing else. In hundredths of MHz, 0 when it is not one. */
    static int frequency(String t) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)(?:FM\\s*)?(\\d{2,3})[.,](\\d{1,2})\\s*(?:MHZ|FM)?").matcher(t.trim());
        if (!m.matches()) return 0;
        int f = Integer.parseInt(m.group(1)) * 100 + Integer.parseInt(m.group(2)) * (m.group(2).length() == 1 ? 10 : 1);
        return f >= 8700 && f <= 10800 ? f : 0;
    }

    /** {id, logo, name…} or null. */
    String[] get(String[] table) { return app != null ? app : rds != null ? rds : table; }

    boolean told() { return app != null; }   // by the radio app

    /** RDS text that does not come from the station of the app: the tuner is, or was, on another one. */
    boolean foreign(String text, String[] table) {
        String[] s = Stations.byName(text);
        return app != null && (s != null && s != app || wrongFrequency(table));
    }

    /** The frequency of the unit is the one of another station: it has not followed the app. */
    boolean wrongFrequency(String[] table) { return app != null && table != null && table != app && rds != app; }
}
