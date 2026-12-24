package ma.passat.mib;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Programme on air, from what the station and the radio app say. The unit passes on a single RDS text of 8 letters, with nothing telling the name
 * of the station from the rest: stations send « HITRADIO », « MOMO », « MORNING », « SHOW » one after the other, or roll the text letter by letter.
 * The pieces are put together here. No Android in this class: checked by tools/StyleCheck.java.
 */
final class Programme {
    private static final long STILL = 6000, OVER = 90_000, STALE = 3000;

    private final List<String> pieces = new ArrayList<>();
    private final Map<String, Long> said = new HashMap<>();   // texts of the radio app, and since when
    private final List<String> stale = new ArrayList<>();     // already there on the station before
    private String last = "", rolled = "", onAir, app;
    private boolean opened, rds;    // opened: the station said its name before these pieces, so none is missing
    private int staleFrom;          // the station they belong to
    private long lastAt, onAirAt, nameAt;

    /** Another station: nothing of what was heard is true any more. from = 0: the frequency was not known yet, it is no change. */
    void tuned(int from, int to, long now) {
        if (from == 0) return;
        pieces.clear();
        last = rolled = "";
        onAir = app = null;
        opened = rds = false;
        lastAt = onAirAt = nameAt = 0;
        if (to == staleFrom) { stale.clear(); staleFrom = 0; return; }   // back on the station that says these texts
        if (stale.isEmpty()) staleFrom = from;
        for (Map.Entry<String, Long> e : said.entrySet()) if (now - e.getValue() > STALE) if (!stale.contains(e.getKey())) stale.add(e.getKey());
    }

    /** RDS text as received, spaces included. name: the station, null when it is not known (then nothing tells its name from a programme). */
    void rds(String text, String name, long now) { rds = true; hear(text, name, now); }

    private void hear(String text, String name, long now) {
        if (text == null || text.trim().isEmpty() || name == null || text.equals(last)) return;
        String before = last;
        last = text;
        lastAt = now;
        String t = text.trim();
        if (t.length() > 8) { forget(); air(clean(t, name), now); return; }
        for (int k = 1; k <= 3; k++) {   // the same text, moved to the left by a few letters
            if (before.length() < 7 || text.length() < before.length() || !text.startsWith(before.substring(k))) continue;
            rolled = (rolled.isEmpty() ? before : rolled) + text.substring(before.length() - k);
            pieces.clear();
            int again = rolled.indexOf(rolled.substring(0, 6), 1);
            if (again > 0) { air(clean(rolled.substring(0, again), name), now); rolled = rolled.substring(again); }
            else if (rolled.length() > 200) rolled = "";
            return;
        }
        rolled = "";
        if (clean(t, name) == null) {   // the name of the station: end of the pieces before it
            if (opened && !pieces.isEmpty()) air(join(), now);
            pieces.clear();
            opened = true;
            nameAt = now;
            return;
        }
        if (!pieces.isEmpty() && pieces.get(0).equals(t)) { air(join(), now); pieces.clear(); }   // round again without its name
        if (pieces.size() < 12) pieces.add(t);
    }

    private void forget() { pieces.clear(); rolled = ""; opened = false; }
    private String join() { return String.join(" ", pieces); }
    private void air(String s, long now) { if (s != null) { onAir = s; onAirAt = now; } }

    /** Every text the radio app shows to Android, the most telling ones first. */
    void app(List<String> texts, String name, long now) {
        said.keySet().retainAll(texts);
        stale.retainAll(texts);
        app = null;
        for (String t : texts) {
            if (!said.containsKey(t)) said.put(t, now);
            if (stale.contains(t)) continue;
            String s = clean(t, name);
            if (s != null && t.trim().length() > 8) { app = s; return; }
        }
        if (!rds) for (String t : texts) if (!stale.contains(t) && t.trim().length() <= 8) { hear(t, name, now); return; }   // the app only repeats the pieces
    }

    /** What is on air, or null. To be asked every second: a text that has stopped changing is complete. */
    String now(long now) {
        if (!pieces.isEmpty() && now - lastAt > STILL) air(join(), now);
        else if (pieces.isEmpty() && nameAt > 0 && nameAt >= onAirAt && now - onAirAt > OVER) onAir = null;   // the station only says its name now
        return app != null ? app : onAir;
    }

    /** The text without the name of the station, its frequency and what is not a programme; null when nothing is left. */
    static String clean(String text, String name) {
        String t = text == null ? "" : text.replaceAll("[\\p{Cntrl}\\s\\u00A0]+", " ")
                .replaceAll("(?i)(?<![\\d.,])\\d{2,3}[.,]\\d{1,2}(?!\\d)\\s?(mhz|fm)?", " ").replaceAll("(?i)\\b(https?://|www\\.)\\S+", " ")
                .replaceAll("(?<!\\d)\\+?\\d(?:[ .\\-]?\\d){7,}(?!\\d)", " ");   // « MOMO MORNING SHOW / 0530 30 30 30 », seen in the car: the phone number of the studio
        String n = key(name);
        if (n.length() > 1) for (int i = 0; i < t.length(); i++) {   // « HIT RADIO », « HitRadio », « HIT-RADIO »…, at the beginning of a word
            if (key(t.substring(i, i + 1)).isEmpty() || i > 0 && Character.isLetterOrDigit(t.charAt(i - 1))) continue;
            int j = i;
            StringBuilder k = new StringBuilder();
            while (j < t.length() && k.length() < n.length()) k.append(key(t.substring(j, ++j)));
            if (k.toString().equals(n) && (j == t.length() || !Character.isLetterOrDigit(t.charAt(j)))) { t = t.substring(0, i) + " " + t.substring(j); break; }
        }
        t = t.replaceAll("\\s+", " ").replaceAll("^[\\s\\-–—|:•·/.,*>]+|[\\s\\-–—|:•·/,*<]+$", "");
        String k = key(t);
        if (k.length() < 2 && t.length() < 3 || k.matches("\\d*|FM\\d*|AM\\d*|P\\d+|PRESET\\d*|RDS|RADIO|RADIOFM|FMRADIO|LIVE|STEREO|NAVRADIO|NULL|UNKNOWN|NONAME")) {
            if (k.isEmpty() && t.codePoints().filter(Character::isLetter).count() > 2) return t;   // Arabic
            return null;
        }
        if (Stations.called(k, name)) return null;   // « MEDI1 » for « Medi 1 Radio »
        return n.length() > 3 && n.startsWith(k) && k.length() >= Math.min(8, n.length() - 1) ? null : t;   // name cut at 8 letters
    }

    private static String key(String s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFD).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }
}
