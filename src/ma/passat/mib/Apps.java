package ma.passat.mib;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Installed apps, their VW-style glyphs, drawer order, hidden apps and slot assignments. */
final class Apps {
    static final class AppInfo {
        final String label, name;   // shown (the driver may have renamed it), and its own: what the app is
        final ComponentName cn;
        final Drawable icon;
        AppInfo(String l, String n, ComponentName c, Drawable i) { label = l; name = n; cn = c; icon = i; }
        String key() { return cn.flattenToShortString(); }
        /** A drawable can sit in only one view at a time: hand each view its own copy. */
        Drawable fresh() {
            Drawable.ConstantState cs = icon.getConstantState();
            return cs == null ? icon : cs.newDrawable().mutate();
        }
    }

    static final class Style {
        final int icon, color;   // color 0: a sign that brings its own colours
        Style(int i, int c) { icon = i; color = c; }
    }

    // Order matters: the first pattern that matches the app's label wins ("car settings" before "settings").
    private static final Object[][] STYLES = {
            {"^launcher$", R.drawable.sliders, 0xFFB07CFF},   // its own settings: sliders, not the gear of the other settings
            {"^performance$", R.drawable.mo_perf, 0xFFFF7A1A},   // our own pages
            {"^voiture$", R.drawable.mib_car, 0xFF4C8DF6},
            {"car ?info|infos? voiture", R.drawable.ms_info_f, 0xFF2BB5C9},
            {"car ?settings|r[ée]glages voiture", R.drawable.ms_car_gear_f, 0xFFFF7A1A},
            {"carmate", R.drawable.ms_car_repair_f, 0xFFFF7A1A},
            {"d3d|360|avm|cam[ée]ra|camera", R.drawable.ms_n360, 0xFF8C96FF},
            {"bluetooth|phone|t[ée]l[ée]phone|dialer|contacts", R.drawable.ms_call_f, 0xFF4CD964},
            {"radio|fm\\b|dab", R.drawable.ms_radio_f, 0xFFFF7A1A},
            {"spotify", R.drawable.ms_queue_music_f, 0xFF3DDC84},
            {"amazon music|deezer|anghami", R.drawable.ms_queue_music_f, 0xFF4C8DF6},
            {"music|musique|player|lecteur", R.drawable.ms_music_note_f, 0xFFFF3048},
            {"youtube", R.drawable.ms_smart_display_f, 0xFFFF3048},
            {"video|vid[ée]o|movie|film", R.drawable.ms_movie_f, 0xFF5BC8E8},
            {"offline map", R.drawable.ms_map_f, 0xFF5BC8E8},
            {"maps|waze|navi|gps|igo|sygic", R.drawable.ms_navigation_f, 0xFF5BC8E8},
            {"^cp$|hicar|carlife|dlna|mirror|stream media|zlink|carplay|carlink|tlink|android auto|autolink", R.drawable.ms_devices_f, 0xFF4C8DF6},
            {"dsp|equali|[ée]galiseur|\\beq\\b", R.drawable.ms_equalizer, 0xFFFF8A1E},
            {"ambient|ambiance|led", R.drawable.ms_lightbulb_f, 0xFFB07CFF},
            {"clock|horloge|alarm|r[ée]veil", R.drawable.mo_clock, 0xFFE8E8EA},
            {"calendar|calendrier|agenda", R.drawable.mo_calendar, 0xFF4C8DF6},
            {"calculat", R.drawable.mo_calculator, 0xFFFF8A1E},
            {"mail|outlook", R.drawable.mo_mail, 0xFFFF3048},
            {"whatsapp|telegram|message|\\bsms\\b|messenger|signal", R.drawable.mo_chat, 0xFF3DDC84},
            {"\\bdvr\\b|dash ?cam|recorder", R.drawable.mo_camcorder, 0xFF8C96FF},
            {"^tv$|\\btv\\b|t[ée]l[ée]vision|netflix|iptv", R.drawable.mo_tv, 0xFF5BC8E8},
            {"\\bdisc\\b|\\bdvd\\b", R.drawable.ms_album_f, 0xFF5BC8E8},
            {"keyboard|clavier", R.drawable.mo_keyboard, 0xFFB8BBC0},
            {"color|couleur", R.drawable.mo_colours, 0},
            {"weather|m[ée]t[ée]o", R.drawable.ms_partly_cloudy_day_f, 0xFFFFC23D},
            {"voice|voix|assistant", R.drawable.ms_mic_f, 0xFF2ED0EE},
            {"steering|volant", R.drawable.mo_steer, 0xFFE8E8EA},
            {"\\bfan\\b|ventil", R.drawable.ms_mode_fan, 0xFF5BC8E8},
            {"file|fichier", R.drawable.ms_folder_f, 0xFFFFC23D},
            {"chrome|browser|navigateur", R.drawable.ms_language, 0xFF4C8DF6},
            {"play store", R.drawable.ms_shop_f, 0xFF3DDC84},
            {"quickpic|gallery|galerie|photo", R.drawable.ms_photo_library_f, 0xFFB07CFF},
            {"\\baux\\b|hdmi", R.drawable.ms_cable, 0xFFE8E8EA},
            {"theme|th[èe]me", R.drawable.ms_palette_f, 0xFFFF3048},
            {"boot", R.drawable.ms_power_settings_new, 0xFFB07CFF},
            {"apk", R.drawable.ms_install_desktop_f, 0xFF3DDC84},
            {"^google$", R.drawable.ms_search, 0xFFE8E8EA},
            {"manual|manuel", R.drawable.ms_menu_book_f, 0xFFFF8A1E},
            {"dofun|game|jeu", R.drawable.ms_sports_esports_f, 0xFFB07CFF},
            {"settings|param[èe]tres|r[ée]glages", R.drawable.ms_settings_f, 0xFFB8BBC0},
    };
    private static final List<Pattern> PATTERNS = new ArrayList<>();
    static {
        for (Object[] s : STYLES) PATTERNS.add(Pattern.compile((String) s[0], Pattern.CASE_INSENSITIVE));
    }

    static Style styleFor(String label) {
        for (int i = 0; i < STYLES.length; i++)
            if (PATTERNS.get(i).matcher(label).find()) return new Style((int) STYLES[i][1], (int) STYLES[i][2]);
        return null;
    }

    /** Default content of each slot: first app whose label matches one of the keywords. */
    private static final String CAMERA = "d3d|360|avm";
    static final Map<String, String> DEFAULTS = new LinkedHashMap<>();
    static {
        DEFAULTS.put("top0", "bluetooth|phone|t[ée]l[ée]phone");
        DEFAULTS.put("top1", "^music$|^musique$");
        DEFAULTS.put("top2", "^radio$");
        DEFAULTS.put("top3", CAMERA);
        DEFAULTS.put("bot0", "^dsp$|equali");
        DEFAULTS.put("bot1", "ambient");
        DEFAULTS.put("bot2", "^color$");
        DEFAULTS.put("bot3", "^voice$");
        DEFAULTS.put("nav", "^maps$|waze");
        DEFAULTS.put("media", "^music$|^musique$");
        DEFAULTS.put("radio", "^radio$");
        DEFAULTS.put("bt", "bluetooth");
        DEFAULTS.put("carplay", "zlink|car ?play|android ?auto");
        DEFAULTS.put("weather", "weather|m[ée]t[ée]o");
        DEFAULTS.put("speed", "car ?info");
        DEFAULTS.put("start", "^color$");   // opened behind the home screen at each start
    }

    /** Drawer order on first launch: the apps used while driving come first. */
    private static final String[] FIRST = {"bluetooth", "^radio$", "^music$", "^maps$", "zlink", "spotify", "youtube",
            "^video$", "car ?info", "d3d", "^dsp$", "^settings$", "car ?settings", "ambient", "weather", "^voice$",
            "steering", "^fan$", "file", "chrome", "play store", "quickpic", "^aux$", "theme"};

    private static List<AppInfo> cache;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("launcher", Context.MODE_PRIVATE); }

    static synchronized void invalidate() { cache = null; }

    static synchronized List<AppInfo> all(Context c) {
        if (cache != null) return cache;
        PackageManager pm = c.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<AppInfo> out = new ArrayList<>();
        SharedPreferences p = prefs(c);
        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
            ComponentName cn = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            if (cn.getPackageName().equals(c.getPackageName())) continue;
            String name = String.valueOf(r.loadLabel(pm));
            out.add(new AppInfo(p.getString("rename_" + cn.flattenToShortString(), name), name, cn, sharp(r, pm)));
        }
        cache = out;
        return out;
    }

    /** The unit says 160 dots per inch: Android would hand out pictures of 48 pixels, blurred once enlarged. */
    private static Drawable sharp(ResolveInfo r, PackageManager pm) {
        try {
            Drawable d = pm.getResourcesForApplication(r.activityInfo.applicationInfo).getDrawableForDensity(r.getIconResource(), 480, null);
            if (d != null) return d;
        } catch (Exception | OutOfMemoryError e) { /* the usual one */ }
        return r.loadIcon(pm);
    }

    /** The launcher's own settings, as a shortcut for the places of the two bars. */
    static AppInfo own(Context c) {
        return own(c, "Launcher", SettingsActivity.class.getName(), R.drawable.sliders_violet);
    }

    private static AppInfo own(Context c, String name, String page, int sign) {
        ComponentName cn = new ComponentName(c.getPackageName(), page);
        return new AppInfo(prefs(c).getString("rename_" + cn.flattenToShortString(), name), name, cn, c.getDrawable(sign));
    }

    static final String PERFORMANCE = "performance", CAR = "voiture";   // not real screens: pages of the home screen, opened by it

    /** Our own icons in the menu: renamed, moved and hidden like the apps. */
    static List<AppInfo> mine(Context c) {
        return Arrays.asList(own(c, "Performance", PERFORMANCE, R.drawable.mo_perf), own(c, "Voiture", CAR, R.drawable.mib_car), own(c));
    }

    static boolean isPage(Context c, AppInfo a, String page) { return isOwn(c, a) && a.cn.getClassName().equals(page); }

    /** All but the settings: once hidden, nothing would lead to the list that brings an icon back. */
    static boolean canHide(Context c, AppInfo a) { return !isPage(c, a, SettingsActivity.class.getName()); }

    static boolean isOwn(Context c, AppInfo a) { return a != null && a.cn.getPackageName().equals(c.getPackageName()); }

    /** Apps offered for a place, by name; the launcher's settings come first for the icons of the bars. */
    static List<AppInfo> choices(Context c, String place) {
        List<AppInfo> l = new ArrayList<>(all(c));
        Collections.sort(l, (x, y) -> x.label.compareToIgnoreCase(y.label));
        if (place != null && (place.startsWith("top") || place.startsWith("bot"))) l.add(0, own(c));
        return l;
    }

    static AppInfo find(Context c, String key) {
        if (key == null || key.isEmpty()) return null;
        if (key.equals(own(c).key())) return own(c);
        for (AppInfo a : all(c)) if (a.key().equals(key)) return a;
        return null;
    }

    static AppInfo matchFirst(Context c, String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        for (AppInfo a : all(c)) if (p.matcher(a.name.toLowerCase(Locale.ROOT)).find()) return a;
        return null;
    }

    /** Icons of the top bar that follow a default app until the driver gives them another one. */
    private static final Map<String, String> FOLLOWS = new LinkedHashMap<>();
    static { FOLLOWS.put("top0", "bt"); FOLLOWS.put("top1", "media"); FOLLOWS.put("top2", "radio"); }

    /** App assigned to a slot; resolves the default the first time. Returns null for an emptied slot. */
    static AppInfo slot(Context c, String id) {
        SharedPreferences p = prefs(c);
        if (!p.contains("slot_" + id)) {
            String same = FOLLOWS.get(id);
            if (same != null && p.contains("slot_" + same)) return slot(c, same);
            String re = DEFAULTS.get(id);
            AppInfo a = re == null ? null : matchFirst(c, re);
            return a;
        }
        return find(c, p.getString("slot_" + id, ""));
    }

    /** Once: the fifth place of the top bar has become the button of the car. What was there takes an empty place, else that of Car info, which the button replaces. */
    static void neon(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.contains("neon_once")) p.edit().putBoolean("neon_once", true).putInt("tile_look", Ui.NEON).putInt("mon_tile", Board.NEON).apply();   // once: the look chosen by the user takes over from the former one
    }

    static void fourPlaces(Context c) {
        SharedPreferences p = prefs(c);
        if (p.contains("four_places")) return;
        p.edit().putBoolean("four_places", true).apply();
        AppInfo last = p.contains("slot_top4") ? find(c, p.getString("slot_top4", "")) : matchFirst(c, CAMERA);
        if (last == null) return;
        String free = null;
        for (int i = 3; i >= 0; i--) {
            AppInfo a = slot(c, "top" + i);
            if (a != null && a.key().equals(last.key())) return;
            if (a == null || free == null && a.name.toLowerCase(Locale.ROOT).matches(".*car ?info.*")) free = "top" + i;
        }
        if (free != null) setSlot(c, free, last);
    }

    static void setSlot(Context c, String id, AppInfo a) {
        prefs(c).edit().putString("slot_" + id, a == null ? "" : a.key()).apply();
    }

    static Set<String> hidden(Context c) { return new HashSet<>(prefs(c).getStringSet("hidden", new HashSet<>())); }

    static void setHidden(Context c, String key, boolean hide) {
        Set<String> h = hidden(c);
        if (hide) h.add(key); else h.remove(key);
        prefs(c).edit().putStringSet("hidden", h).apply();
    }

    /** Visible apps in drawer order. New apps are appended at the end. */
    static List<AppInfo> ordered(Context c) {
        List<AppInfo> apps = new ArrayList<>(all(c)), mine = mine(c);
        apps.addAll(mine);
        Set<String> hidden = hidden(c);
        apps.removeIf(a -> hidden.contains(a.key()));
        String saved = prefs(c).getString("order", null);
        List<String> order = saved == null ? defaultOrder(apps) : new ArrayList<>(Arrays.asList(saved.split(";")));
        List<AppInfo> out = new ArrayList<>();
        for (String k : order) for (AppInfo a : apps) if (a.key().equals(k)) { out.add(a); break; }
        List<AppInfo> rest = new ArrayList<>(apps);
        rest.removeAll(out);
        List<AppInfo> last = new ArrayList<>(mine);   // never moved: at the end
        last.retainAll(rest);
        rest.removeAll(mine);
        Collections.sort(rest, (x, y) -> x.label.compareToIgnoreCase(y.label));
        out.addAll(rest);
        out.addAll(last);
        return out;
    }

    private static List<String> defaultOrder(List<AppInfo> apps) {
        List<String> out = new ArrayList<>();
        for (String re : FIRST) {
            Pattern p = Pattern.compile(re, Pattern.CASE_INSENSITIVE);
            for (AppInfo a : apps) if (!out.contains(a.key()) && p.matcher(a.name).find()) { out.add(a.key()); break; }
        }
        return out;
    }

    static void saveOrder(Context c, List<AppInfo> list) {
        StringBuilder b = new StringBuilder();
        for (AppInfo a : list) b.append(a.key()).append(';');
        prefs(c).edit().putString("order", b.toString()).apply();
    }

    static boolean launch(Context c, AppInfo a) {
        if (a == null) return false;
        if (a.cn.getPackageName().equals(Tw.PKG_RADIO)) StockRadio.chosen = true;
        try {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.cn)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            MainActivity.left();
            c.startActivity(i, options(WINDOWING_FULLSCREEN, null));   // a nav app left in the tile window opens big again
            return true;
        } catch (Exception e) {
            Ui.toast(c, "Impossible d'ouvrir " + a.label);
            return false;
        }
    }

    static final int WINDOWING_FULLSCREEN = 1, WINDOWING_FREEFORM = 5;

    /**
     * Launch options with a windowing mode. ActivityOptions.setLaunchWindowingMode() is hidden, but its bundle key
     * ("android.activity.windowingMode", AOSP 9 to 14) is read by the system for any caller: no hidden API call needed.
     * Freeform (5) + bounds is how the stock DoFun launcher puts the map in its tile.
     */
    static android.os.Bundle options(int windowingMode, android.graphics.Rect bounds) {
        android.app.ActivityOptions o = android.app.ActivityOptions.makeBasic();
        if (bounds != null) o.setLaunchBounds(bounds);
        android.os.Bundle b = o.toBundle();
        b.putInt("android.activity.windowingMode", windowingMode);
        return b;
    }

    /** Same, without the opening zoom: the nav window must seem never to have left its tile. */
    static android.os.Bundle still(Context c, int windowingMode, android.graphics.Rect bounds) {
        android.os.Bundle b = options(windowingMode, bounds);
        b.putAll(android.app.ActivityOptions.makeCustomAnimation(c, 0, 0).toBundle());
        b.putInt("android.activity.windowingMode", windowingMode);
        return b;
    }
}
