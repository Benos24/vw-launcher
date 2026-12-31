package ma.passat.mib;

import android.Manifest;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static ma.passat.mib.Ui.*;

/** Launcher settings: six pages on the left, everything on one screen, a small picture for each choice. Follows the day / night mode. */
public class SettingsActivity extends Activity {
    private static final String[] PAGES = {"Affichage", "Accueil", "Navigation", "Applis", "Autorisations", "Système"};
    private static final int[] PAGE_ICONS = {R.drawable.ms_palette_f, R.drawable.ms_home_f, R.drawable.ms_navigation_f, R.drawable.ms_apps_f, R.drawable.ms_verified_user_f, R.drawable.ms_settings_f};
    private static final int CYAN = 0xFF2ED0EE;
    private static final int[] ACCENTS = {CYAN, 0xFF3E7BFF, 0xFF19C2B0, 0xFF3DDC84, 0xFFFF8A1E, 0xFFFF3048, 0xFFB07CFF, 0xFFE8E8EA, 0xFFFFC62E, 0xFFFF5FA8};
    private static final String[] ACCENT_NAMES = {"Cyan", "Bleu", "Turquoise", "Vert", "Orange", "Rouge", "Violet", "Blanc", "Jaune", "Rose"};
    private static final Pattern MAPS = Pattern.compile("maps|waze|navi|gps|igo|sygic|here|tomtom|osmand", Pattern.CASE_INSENSITIVE);

    private SharedPreferences prefs;
    private FrameLayout root;
    private LinearLayout page;
    private View chooser;           // list of apps lying over the page
    private int section, look, apps, sys;   // page shown, tab of Affichage, of Applis, of Système
    private Car car;               // while the car data page (in Système) is shown
    private CarLink link;          // the same, through TWUtil
    private boolean carPage, light, bootPage;   // bootPage: BootFiles
    private int bg, rail, ink, soft, card, edge, track, ok, warn, acc, onAcc;

    @SuppressWarnings("unchecked") @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Apps.prefs(this);
        Ui.init(this);
        if (b != null) { section = b.getInt("section"); look = b.getInt("look"); apps = b.getInt("apps"); sys = b.getInt("sys"); shown = b.getInt("shown"); window = b.getInt("window"); draft = (java.util.HashMap<String, Object>) b.getSerializable("draft"); carPage = b.getBoolean("car"); }
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("section", section);
        b.putInt("look", look);
        b.putInt("apps", apps);
        b.putInt("sys", sys);
        b.putInt("shown", shown);
        b.putInt("window", window);
        b.putSerializable("draft", draft);
        b.putBoolean("car", carPage);
    }

    static boolean front;   // this screen is the one shown
    @Override protected void onStart() { super.onStart(); front = true; }
    @Override protected void onStop() { super.onStop(); front = false; }
    @Override protected void onResume() { super.onResume(); build(); }

    @Override protected void onPause() { super.onPause(); closeCar(); if (boxTest != null) boxTest.stop("écran quitté"); if (learning != null) learning.quit(); HomeService.learn = null; }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) fullScreen(); }

    @Override public void onBackPressed() { 
        if (chooser != null) closeChooser();
        else if (carPage) { carPage = false; build(); }
        else if (bootPage) { bootPage = false; build(); }
        else leave(super::onBackPressed);
    }

    /** No closing animation: the picture of this screen once stayed over the home screen, under its bar, while the map was coming back. */
    @Override public void finish() { super.finish(); overridePendingTransition(0, 0); }

    private void fullScreen() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void colours() {
        int a = prefs.getInt("accent", CYAN);
        light = prefs.getBoolean("day", false);
        bg = light ? 0xFFDDE4EA : 0xFF15161A;
        rail = light ? 0xFFC7D2DA : 0xFF0D0E10;
        ink = light ? DARK : WHITE;
        soft = light ? 0xFF2C4350 : 0xFFC9D6DC;
        card = light ? 0xFFEEF5F9 : 0xFF202227;
        edge = light ? 0xFF9DBCCD : 0xFF3A3E46;
        track = light ? 0xFFA9BFCB : 0xFF33444E;
        ok = light ? 0xFF0B7A3C : 0xFF3DDC84;
        warn = light ? 0xFFA84300 : 0xFFFF9A3C;
        acc = light ? deep(a) : a;
        onAcc = light ? WHITE : 0xFF04222B;
        bg = tone(bg, acc);
        rail = tone(rail, acc);
        card = tone(card, acc);
        edge = tone(edge, acc);
        track = tone(track, acc);
    }

    /** The whole screen, after a change of colour or a return from another screen. */
    private void build() {
        colours();
        chooser = null;
        root = new FrameLayout(this);
        root.setBackgroundColor(bg);
        LinearLayout r = row(this);
        r.setGravity(Gravity.TOP);
        LinearLayout menu = col(this);
        menu.setBackgroundColor(rail);
        menu.setPadding(px(14), px(16), px(14), 0);
        LinearLayout back = railRow(R.drawable.ms_arrow_back, "Retour", false);
        back.setOnClickListener(v -> leave(this::finish));
        menu.addView(back, lp(-1, 64));
        boolean todo = false;
        for (Grant g : grants()) todo |= !g.ok;
        for (int i = 0; i < PAGES.length; i++) {
            final int s = i;
            FrameLayout f = new FrameLayout(this);
            LinearLayout it = railRow(PAGE_ICONS[i], PAGES[i], i == section);
            it.setOnClickListener(v -> leave(() -> { section = s; carPage = bootPage = false; build(); arrive(); }));
            f.addView(it, new FrameLayout.LayoutParams(-1, -1));
            if (i == 4 && todo) {
                View dot = new View(this);
                dot.setBackground(circle(warn, rail, 2));
                FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(18), px(18));
                p.leftMargin = px(42);
                p.topMargin = px(17);
                f.addView(dot, p);
            }
            LinearLayout.LayoutParams p = lp(-1, 84);
            p.topMargin = px(7);
            menu.addView(f, p);
        }
        r.addView(menu, lp(252, -1));
        View line = new View(this);
        line.setBackgroundColor(edge);
        r.addView(line, new LinearLayout.LayoutParams(Math.max(1, px(1)), -1));
        page = col(this);
        page.setPadding(px(25), px(20), px(24), 0);
        r.addView(page, new LinearLayout.LayoutParams(0, -1, 1));
        root.addView(r, new FrameLayout.LayoutParams(-1, -1));
        root.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);   // fingers only, see Sheet
        setContentView(root);
        fullScreen();
        refresh();
    }

    private LinearLayout railRow(int icon, String name, boolean on) {
        LinearLayout r = row(this);
        r.setPadding(px(16), 0, px(6), 0);
        if (on) r.setBackground(box(acc, 16, 0, 0));
        r.addView(icon(this, icon, on ? onAcc : ink, 36));
        TextView t = say(name, 20, on ? 800 : 600, on ? onAcc : ink);
        t.setPadding(px(14), 0, 0, 0);
        r.addView(t);
        press(r, 16);
        return r;
    }

    private void arrive() {
        page.setAlpha(0);
        page.animate().alpha(1).setDuration(150);
    }

    /** The page alone, after a choice. */
    private void refresh() {
        page.removeAllViews();
        closeCar();
        switch (section) {
            case 0: display(); break;
            case 1: home(); break;
            case 2: navigation(); break;
            case 3: applications(); break;
            case 4: permissions(); break;
            default: if (carPage) carData(); else if (bootPage) bootFiles(); else system();
        }
    }

    /** Saved, applied to the home screen when it comes back, shown here at once. */
    private void set(SharedPreferences.Editor e) { e.putBoolean("dirty", true).apply(); refresh(); }

    // ---------------------------------------------------------------- pieces

    private TextView say(String s, float size, int weight, int colour) {
        TextView t = text(this, s, size, colour, false);
        t.setTypeface(Ui.montserrat(this, weight));
        return t;
    }

    private TextView lines(TextView t) { t.setSingleLine(false); t.setLineSpacing(px(3), 1); return t; }

    private static LinearLayout.LayoutParams at(float w, float h, float left, float top) {
        LinearLayout.LayoutParams p = lp(w, h);
        p.leftMargin = px(left);
        p.topMargin = px(top);
        return p;
    }

    private static LinearLayout.LayoutParams share(float h, float left) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, h < 0 ? (int) h : px(h), 1);
        p.leftMargin = px(left);
        return p;
    }

    private void head(String title, View right) {
        LinearLayout h = row(this);
        h.addView(say(title, 34, 800, ink), new LinearLayout.LayoutParams(0, -2, 1));
        if (right != null) h.addView(right);
        page.addView(h, lp(-1, 62));
    }

    private void sub(ViewGroup to, String s, float top) { to.addView(say(s, 22, 700, ink), at(-2, -2, 0, top)); }

    private interface Index { void on(int i); }

    private View tabs(int on, Index cb, String... names) {
        LinearLayout r = row(this);
        r.setBackground(box(card, 18, edge, 1));
        r.setPadding(px(5), px(5), px(5), px(5));
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            TextView t = say(names[i], 20, 700, i == on ? onAcc : ink);
            t.setGravity(Gravity.CENTER);
            t.setPadding(px(24), 0, px(24), 0);
            if (i == on) t.setBackground(box(acc, 14, 0, 0));
            press(t, 14);
            t.setOnClickListener(v -> { cb.on(n); refresh(); });
            r.addView(t, lp(-2, 52));
        }
        return r;
    }

    private GradientDrawable frame(boolean on) { return box(card, 18, on ? acc : edge, on ? 4 : 2); }

    private LinearLayout button(int icon, String name, boolean strong) {
        LinearLayout b = row(this);
        b.setGravity(Gravity.CENTER);
        b.setPadding(px(22), 0, px(22), 0);
        b.setBackground(strong ? box(acc, 16, 0, 0) : box(card, 16, edge, 2));
        int fg = strong ? onAcc : ink;
        if (icon != 0) { b.addView(icon(this, icon, fg, 28)); b.addView(gap(this, 10)); }
        b.addView(say(name, 20, 700, fg));
        press(b, 16);
        return b;
    }

    /** A choice shown by its picture, its name under it. */
    private View pick(View picture, float h, String name, int icon, boolean on, Runnable r) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(frame(on));
        f.setClipToOutline(true);
        f.setPadding(px(4), px(4), px(4), px(4));
        LinearLayout l = col(this);
        l.addView(picture, lp(-1, h));
        LinearLayout n = row(this);
        n.setPadding(px(16), 0, px(10), 0);
        if (icon != 0) { n.addView(icon(this, icon, ink, 28)); n.addView(gap(this, 12)); }
        n.addView(say(name, 21, 700, ink), new LinearLayout.LayoutParams(0, -2, 1));
        if (on) n.addView(tick());
        l.addView(n, lp(-1, 48));
        f.addView(l, new FrameLayout.LayoutParams(-1, -2));
        press(f, 18);
        f.setOnClickListener(v -> r.run());
        f.setContentDescription(name);
        return f;
    }

    private View tick() {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(circle(acc, 0, 0));
        f.addView(icon(this, R.drawable.ms_check, onAcc, 26), new FrameLayout.LayoutParams(px(26), px(26), Gravity.CENTER));
        f.setLayoutParams(lp(34, 34));
        return f;
    }

    private Preview preview(int what, boolean day) {
        Preview p = new Preview(this, what);
        p.day = day;
        p.ground = Paper.known(num("ground", Paper.FIRST));
        p.black = yes("bg_black", false);
        p.accent = shade(day);
        p.h24 = yes("h24", true);
        p.info = num("top_info", 0) & 3;
        p.mediaTop = yes("media_top", false);
        p.metal = yes("foot_metal", true);
        p.left = yes("apps_left", false);
        p.bare = !yes("mini_on", true);
        p.player = Math.min(2, num("mini_style", 0));
        p.tiles = num("tile_look", Ui.NEON);
        p.own = yes("media_own", false);
        p.title = prefs.getBoolean("car_title_on", true) ? prefs.getString("car_title", Ui.TITLE).trim() : "";
        return p;
    }

    /** One line: picture, title, one short sentence, and what is on the right. */
    private LinearLayout line(int icon, String title, String help, View right, Runnable r) {
        LinearLayout l = row(this);
        l.setBackground(frame(false));
        l.setPadding(px(20), 0, px(20), 0);
        l.addView(icon(this, icon, acc, 42));
        LinearLayout tx = col(this);
        tx.setPadding(px(18), 0, px(14), 0);
        tx.addView(say(title, 21, 700, ink));
        if (help != null) {
            TextView h = say(help, 18, 600, soft);
            h.setPadding(0, px(6), 0, 0);
            tx.addView(h);
        }
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (right != null) l.addView(right);
        if (r != null) { press(l, 18); l.setOnClickListener(v -> { moved = title; r.run(); moved = null; }); }
        ViewGroup k = right == null || !title.equals(moved) ? null : right.findViewWithTag(KNOB);
        if (k != null) {   // it slides from the side it was on
            View dot = k.getChildAt(0);
            dot.setTranslationX(px("Activé".contentEquals(k.getContentDescription()) ? -32 : 32));
            dot.animate().translationX(0).setDuration(160);
        }
        return l;
    }

    private String moved;   // title of the line just pressed
    private static final String KNOB = "knob";

    private View more() { return icon(this, R.drawable.ms_chevron_right, ink, 36); }

    private View knob(boolean on) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(box(on ? acc : track, 22, 0, 0));
        View k = new View(this);
        k.setBackground(circle(WHITE, 0, 0));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(34), px(34), Gravity.CENTER_VERTICAL | (on ? Gravity.RIGHT : Gravity.LEFT));
        p.leftMargin = p.rightMargin = px(5);
        f.addView(k, p);
        f.setLayoutParams(lp(76, 44));
        f.setContentDescription(on ? "Activé" : "Désactivé");
        f.setTag(KNOB);
        return f;
    }

    private void flip(String key) { set(prefs.edit().putBoolean(key, !prefs.getBoolean(key, true))); }

    private View app(Apps.AppInfo a, float size) {
        if (a != null) return appIcon(this, a, size);
        FrameLayout f = new FrameLayout(this);
        f.addView(icon(this, R.drawable.ms_add, soft, size * .6f), new FrameLayout.LayoutParams(px(size * .6f), px(size * .6f), Gravity.CENTER));
        return f;
    }

    private void ask(String title, String key, String def) {
        Dlg d = new Dlg(this, title);
        d.field(prefs.getString(key, def), "", android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                .key("Annuler", null).mainKey("OK", () -> set(prefs.edit().putString(key, d.typed()))).show();
    }

    // ---------------------------------------------------------------- list of apps

    private void closeChooser() {
        View v = chooser;
        FrameLayout from = root;
        chooser = null;
        v.animate().alpha(0).setDuration(120).withEndAction(() -> from.removeView(v));
    }

    /** All the apps as a grid. empty: the place may be left without an app. */
    private void choose(String title, boolean empty, String place, Picked cb) { choose(title, empty ? "Aucune" : null, Apps.choices(this, place), cb); }

    /** all: button on the title line, answers null. */
    private void choose(String title, String all, List<Apps.AppInfo> list, Picked cb) {
        if (chooser != null) root.removeView(chooser);
        FrameLayout over = new FrameLayout(this);
        over.setBackgroundColor(0xB8000000);
        over.setOnClickListener(v -> { if (chooser == over) closeChooser(); });
        LinearLayout box = col(this);
        box.setBackground(box(bg, 24, edge, 2));
        box.setPadding(px(28), px(18), px(28), px(10));
        box.setClickable(true);
        LinearLayout h = row(this);
        h.addView(say(title, 30, 800, ink), new LinearLayout.LayoutParams(0, -2, 1));
        if (all != null) {
            View none = button(0, all, false);
            none.setOnClickListener(v -> { if (chooser != over) return; closeChooser(); cb.on(null); });
            h.addView(none, lp(-2, 60));
        }
        View no = button(0, "Annuler", false);
        no.setOnClickListener(v -> { if (chooser == over) closeChooser(); });
        h.addView(no, at(-2, 60, 14, 0));
        box.addView(h, lp(-1, 70));
        ScrollView sv = new ScrollView(this);
        sv.addView(grid(list, 6, (a, cell) -> {
            cell.addView(app(a, 88), lp(88, 88));
            TextView t = lines(say(a.label, 18, 700, ink));
            t.setMaxLines(2);
            t.setGravity(Gravity.CENTER);
            cell.addView(t, at(-1, -2, 0, 10));
            press(cell, 16);
            cell.setOnClickListener(v -> { if (chooser != over) return; closeChooser(); cb.on(a); });
        }, 156));
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        over.addView(box, new FrameLayout.LayoutParams(px(1000), px(620), Gravity.CENTER));
        chooser = over;
        root.addView(over, new FrameLayout.LayoutParams(-1, -1));
        over.setAlpha(0);
        over.animate().alpha(1).setDuration(150);
    }

    private List<Apps.AppInfo> sorted() {
        List<Apps.AppInfo> l = new ArrayList<>(Apps.all(this));
        Collections.sort(l, (x, y) -> x.label.compareToIgnoreCase(y.label));
        return l;
    }

    private interface Cell { void fill(Apps.AppInfo a, LinearLayout cell); }

    private View grid(List<Apps.AppInfo> l, int across, Cell c, float h) {
        LinearLayout g = col(this);
        LinearLayout r = null;
        for (int i = 0; i < (l.size() + across - 1) / across * across; i++) {
            if (i % across == 0) g.addView(r = row(this), at(-1, h, 0, i == 0 ? 0 : 14));
            LinearLayout cell = col(this);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(px(6), 0, px(6), 0);
            r.addView(cell, share(h, i % across == 0 ? 0 : 14));
            if (i < l.size()) c.fill(l.get(i), cell);
        }
        return g;
    }

    private void chooseFor(String slot, String title) {
        choose(title, true, slot, a -> { Apps.setSlot(this, slot, a); set(prefs.edit()); });
    }

    // ---------------------------------------------------------------- pages

    // The look is chosen in a draft, seen at once on the big picture, and only applied to the launcher by « Valider ».
    private java.util.HashMap<String, Object> draft = new java.util.HashMap<>();
    private int shown = Preview.HOME, window = Popup.CLIMATE;   // what the big picture shows

    private int num(String key, int def) { Object o = draft.get(key); return o != null ? (Integer) o : prefs.getInt(key, def); }
    private boolean yes(String key, boolean def) { Object o = draft.get(key); return o != null ? (Boolean) o : prefs.getBoolean(key, def); }

    private void put(String key, Object v, Object def) {
        Object now = def instanceof Boolean ? (Object) prefs.getBoolean(key, (Boolean) def) : (Object) prefs.getInt(key, (Integer) def);
        if (v.equals(now)) draft.remove(key); else draft.put(key, v);
    }

    private void apply() {
        SharedPreferences.Editor e = prefs.edit().putBoolean("dirty", true);
        boolean windows = false;
        for (java.util.Map.Entry<String, Object> x : draft.entrySet()) {
            if (x.getValue() instanceof Boolean) e.putBoolean(x.getKey(), (Boolean) x.getValue()); else e.putInt(x.getKey(), (Integer) x.getValue());
            for (int w = 0; w < 4; w++) windows |= x.getKey().equals(Popups.key(w));
        }
        e.apply();
        draft.clear();
        String advice = windows ? unitAdvice() : "";
        if (advice.startsWith("À")) new Dlg(this, "Fenêtres d'origine du TS10").message(advice + ".\nCe réglage est celui de l'écran, pas du launcher.").key("Plus tard", null).mainKey("Ouvrir", this::unitCar).show();
    }

    /** Leaves the look for another page: choices not yet applied are not lost without a word. */
    private void leave(Runnable go) {
        if (draft.isEmpty()) { go.run(); return; }
        new Dlg(this, "Valider vos choix ?").message("Vos changements ne sont pas encore appliqués.")
                .key("Abandonner", () -> { draft.clear(); go.run(); }).mainKey("Valider", () -> { apply(); go.run(); }).show();
    }

    /** The look the launcher was designed with. The day / night choice and the windows are left as they are. */
    private static final Object[][] ORIGINAL = {{"accent", CYAN}, {"bg_black", false}, {"ground", Paper.FIRST}, {"mini_style", 0}, {"mini_on", true}, {"apps_left", false}, {"foot_metal", true}, {"top_info", 0}, {"tile_look", Ui.NEON}, {"media_own", false}, {"media_top", false}, {"bye", Goodbye.TILES},
            {"mon_style", Monitor.PLAIN}, {"mon_tile", Monitor.NEON}, {"mon_dial", Dials.METAL}};

    private static final String[] VIEWS = {"Tuiles", "Voiture", "Conduite", "Performance"}, WINDOWS = {"Climatisation", "Radar", "Portes", "Volume"};
    private static final int[] SHOWN = {Preview.HOME, Preview.CAR, Preview.DRIVING, Preview.GAUGES}, WHAT = {Popup.CLIMATE, Popup.SENSORS, Popup.DOORS, Popup.VOLUME};

    private void display() {
        head(PAGES[0], tabs(look, i -> { look = i; shown = new int[]{Preview.HOME, Preview.CAR, Preview.HOME, Preview.DRIVING, shown}[i]; }, "Couleur", "Barres", "Tuiles", "Moniteur", "Fenêtres"));
        LinearLayout top = row(this);
        FrameLayout screen = new FrameLayout(this);
        screen.setBackground(frame(false));
        screen.setPadding(px(4), px(4), px(4), px(4));
        screen.addView(look == 4 ? windowShown() : pageShown(), new FrameLayout.LayoutParams(px(620), px(349)));
        top.addView(screen, lp(628, 357));
        LinearLayout side = col(this);
        side.addView(say(look == 4 ? "Fenêtre affichée" : "Page affichée", 20, 700, ink));
        String[] names = look == 4 ? WINDOWS : VIEWS;
        int[] pages = SHOWN.clone();
        if (look == 3) { names = names.clone(); names[0] = "Au revoir"; pages[0] = Preview.BYE; }
        LinearLayout r = null;
        for (int i = 0; i < 4; i++) {
            final int n = i;
            if (i % 2 == 0) side.addView(r = row(this), at(-1, 50, 0, i == 0 ? 10 : 8));
            r.addView(chip(names[i], 18, look == 4 ? window == WHAT[i] : shown == pages[i], () -> { if (look == 4) window = WHAT[n]; else shown = pages[n]; refresh(); }), share(50, i % 2 * 8));
        }
        side.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        boolean changed = !draft.isEmpty();
        LinearLayout go = button(R.drawable.ms_check, "Valider mon choix", changed), no = button(0, "Annuler", false), def = button(R.drawable.ms_restart_alt, "Thème par défaut", false);
        go.setOnClickListener(v -> { if (draft.isEmpty()) return; apply(); build(); Ui.toast(this, "C'est appliqué"); });
        no.setOnClickListener(v -> { if (draft.isEmpty()) return; draft.clear(); refresh(); });
        def.setOnClickListener(v -> {
            for (Object[] o : ORIGINAL) put((String) o[0], o[1], o[1]);
            if (draft.isEmpty()) Ui.toast(this, "C'est déjà le thème par défaut");
            refresh();
        });
        if (!changed) { go.setAlpha(.45f); no.setAlpha(.45f); }
        side.addView(def, at(-1, 50, 0, 0));
        side.addView(no, at(-1, 50, 0, 8));
        side.addView(go, at(-1, 66, 0, 8));
        top.addView(side, share(357, 18));
        page.addView(top, at(-1, 357, 0, 12));
        LinearLayout o = col(this);
        if (look == 0) { colourRow(o); choice(o, "Mode", "day", false, new Object[]{false, true}, "Nuit", "Jour"); backdrop(o); }
        else if (look == 1) {
            boolean on = yes("mini_on", true);
            int style = Math.min(2, num("mini_style", 0));
            LinearLayout l = option(o, "Lecteur");
            String[] looks = {"Intégré", "Carte", "Bandeau", "Masqué"};
            for (int i = 0; i < 4; i++) {
                final int n = i;
                add(l, looks[i], i == 3 ? !on : on && style == i, () -> { put("mini_on", n < 3, true); if (n < 3) put("mini_style", n, 0); shown = Preview.CAR; refresh(); });
            }
            l = option(o, "Applis du haut");   // two choices on one line: the page must fit the screen
            fill(l, "apps_left", false, new Object[]{false, true}, "À droite", "À gauche");
            LinearLayout.LayoutParams gap = lp(158, -2);
            gap.leftMargin = px(28);
            l.addView(say("Applis du bas", 20, 700, ink), gap);
            fill(l, "foot_metal", true, new Object[]{true, false}, "En gris", "En couleur");
            choice(o, "Heure", "h24", true, new Object[]{true, false}, "24 heures", "12 heures");
            choice(o, "Infos en haut", "top_info", 0, new Object[]{0, 1, 2, 3}, "Rien", "Date", "Température", "Les deux");
        } else if (look == 2) {
            choice(o, "Style", "tile_look", Ui.NEON, new Object[]{Ui.NEON, Ui.RAISED, LIKE_BAR, TWO_LINES, OUTLINE, BEVEL}, "Néon", "Relief", "Barres", "Deux lignes", "Contour fin", "Biseau");
            choice(o, "Lecteur", "media_own", false, new Object[]{false, true}, "Couleur choisie", "Selon la source");
            choice(o, "Tuile audio", "media_top", false, new Object[]{false, true}, "En bas", "En haut");
        } else if (look == 3) {
            choice(o, "Tuiles", "mon_tile", Monitor.NEON, new Object[]{Monitor.NEON, Monitor.GLASS, Monitor.RELIEF, Monitor.BEVEL}, "Néon", "Verre", "Relief", "Biseau");
            choice(o, "Couleurs", "mon_style", Monitor.PLAIN, new Object[]{Monitor.PLAIN, Monitor.COLOURS}, "Assorties", "Variées");
            choice(o, "Jauges", "mon_dial", Dials.METAL, new Object[]{0, 1}, "Relief", "Sport");
            choice(o, "Au revoir", "bye", Goodbye.TILES, new Object[]{Goodbye.TILES, Goodbye.CENTRED, Goodbye.OFF}, "Avec tuiles", "Centré", "Aucun");
        } else {
            String[][] kinds = {{"Planche", "Bandeau", "D'origine"}, {"Texte", "Voiture", "Fenêtre", "D'origine"}, {"En grand", "Fenêtre", "D'origine"}, {"Cadran", "D'origine"}};
            Object[][] values = {{0, 1, Popup.OFF}, {Popup.BIG, Popup.BARE, Popup.SMALL, Popup.OFF}, {0, 1, Popup.OFF}, {0, Popup.OFF}};
            for (int w = 0; w < 4; w++) choice(o, WINDOWS[w], Popups.key(WHAT[w]), Popup.BIG, values[w], kinds[w]);
        }
        page.addView(o, at(-1, -2, 0, 14));
    }

    /** Background: three greys, or plain black at night. Two preferences on one line. */
    private void backdrop(LinearLayout to) {
        LinearLayout l = option(to, "Fond");
        String[] names = {"Studio", "Anthracite", "Teinté", "Noir la nuit"};
        int now = yes("bg_black", false) ? 3 : Paper.known(num("ground", Paper.FIRST));
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            add(l, names[i], n == now, () -> { put("bg_black", n == 3, false); if (n < 3) put("ground", n, Paper.FIRST); refresh(); });
        }
    }

    /** Label on the left; the choices are added on its right. */
    private LinearLayout option(LinearLayout to, String label) {
        LinearLayout l = row(this);
        l.addView(say(label, 20, 700, ink), lp(180, -2));
        to.addView(l, at(-1, 54, 0, to.getChildCount() == 0 ? 0 : 9));
        return l;
    }

    private View chip(String name, float size, boolean on, Runnable r) {
        TextView t = say(name, size, on ? 800 : 600, on ? onAcc : ink);
        t.setGravity(Gravity.CENTER);
        t.setBackground(on ? box(acc, 14, 0, 0) : box(card, 14, edge, 2));
        t.setContentDescription(name);
        press(t, 14);
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private void add(LinearLayout l, String name, boolean on, Runnable r) { l.addView(chip(name, 19, on, r), share(54, l.getChildCount() == 1 ? 0 : 10)); }

    private void choice(LinearLayout to, String label, String key, Object def, Object[] values, String... names) { fill(option(to, label), key, def, values, names); }

    private void fill(LinearLayout l, String key, Object def, Object[] values, String... names) {
        Object now = def instanceof Boolean ? (Object) yes(key, (Boolean) def) : (Object) num(key, (Integer) def);
        for (int i = 0; i < values.length; i++) {
            final Object v = values[i];
            add(l, names[i], v.equals(now), () -> { put(key, v, def); lookAt(key); refresh(); });
        }
    }

    /** The picture goes to a page where the choice just made can be seen. */
    private void lookAt(String key) {
        if (key.equals("bye")) shown = Preview.BYE;
        else if (key.equals("mon_dial")) shown = Preview.GAUGES;
        else if (key.equals("mon_tile") || key.equals("mon_style")) { if (shown != Preview.GAUGES) shown = Preview.DRIVING; }
        else if (key.equals("tile_look") || key.equals("media_own") || key.equals("top_info") || key.equals("media_top")) shown = Preview.HOME;
        for (int w : WHAT) if (key.equals(Popups.key(w))) window = w;
    }

    private void colourRow(LinearLayout to) {
        LinearLayout l = option(to, "Couleur");
        int now = num("accent", CYAN);
        for (int i = 0; i < ACCENTS.length; i++) {
            final int a = ACCENTS[i];
            FrameLayout f = new FrameLayout(this), d = new FrameLayout(this);
            if (now == a) f.setBackground(circle(0, ink, 4));
            d.setBackground(light && a == 0xFFE8E8EA ? circle(a, soft, 2) : circle(a, 0, 0));   // white on the pale page of the day: it needs an edge
            if (now == a) d.addView(icon(this, R.drawable.ms_check, 0xFF000000, 28), new FrameLayout.LayoutParams(px(28), px(28), Gravity.CENTER));
            f.addView(d, new FrameLayout.LayoutParams(px(40), px(40), Gravity.CENTER));
            f.setContentDescription(ACCENT_NAMES[i]);
            f.setOnClickListener(v -> { put("accent", a, CYAN); refresh(); });
            l.addView(f, at(54, 54, i == 0 ? 0 : 27, 0));
        }
    }

    private View pageShown() {
        boolean day = yes("day", false);
        if (shown == Preview.HOME || shown == Preview.CAR) return preview(shown, day);
        FrameLayout f = new FrameLayout(this);
        f.addView(preview(Preview.CAR_BARS, day), new FrameLayout.LayoutParams(-1, -1));
        Board b;
        if (shown == Preview.BYE) {
            int l = num("bye", Goodbye.TILES);
            if (l == Goodbye.OFF) {
                TextView t = lines(say("Rien de plus à la coupure du contact", 24, 700, day ? Ui.DARK : Ui.WHITE));
                t.setGravity(Gravity.CENTER);
                f.addView(t, new FrameLayout.LayoutParams(-1, -1));
                return f;
            }
            b = new Goodbye(this, null, l, true);
        }
        else if (shown == Preview.DRIVING) { Monitor m = new Monitor(this, null); m.shownTab = Monitor.DRIVING; b = m; }
        else { Performance p = new Performance(this, null); p.look = num("mon_dial", Dials.METAL); b = p; }
        b.tile = num("mon_tile", Monitor.NEON);
        b.style = num("mon_style", Monitor.PLAIN);
        b.byDay = day;
        b.accent = shade(day);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, shown == Preview.BYE ? -1 : -2);
        if (shown != Preview.BYE) p.topMargin = px(85 * 620 / 1280f);
        f.addView(b, p);
        return f;
    }

    private View windowShown() {
        int style = num(Popups.key(window), Popup.BIG);
        if (style != Popup.OFF) return window(window, style);
        TextView t = lines(say("Fenêtre d'origine du TS10", 24, 700, soft));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private int shade(boolean day) { int a = num("accent", CYAN); return day ? deep(a) : a; }

    /** What is left to do in the unit's settings for the choices above, with the names it writes on its own screen. */
    private String unitAdvice() {
        String[][] names = {{"tw_air_popup_window", "Air conditioning display"}, {"reverse_front_radar", "Front radar display"}, {"disable_door", "Door display"}};
        String cut = "", back = "";
        for (int w = 0; w < 3; w++) {
            boolean ours = Popups.style(this, w) != Popup.OFF, off = Popups.unitOff(this, w);
            if (w == Popup.SENSORS) ours = false;   // always left on: switched off, the sensors flickered on the reversing camera (seen in the car, 26 December 2026)
            if (ours == off) continue;
            String n = names[w][1];
            try {
                android.content.res.Resources r = getPackageManager().getResourcesForApplication(UNIT_SETTINGS);
                n = r.getString(r.getIdentifier(names[w][0], "string", UNIT_SETTINGS));
            } catch (Exception ignored) { }
            if (ours) cut += (cut.isEmpty() ? "" : ", ") + n; else back += (back.isEmpty() ? "" : ", ") + n;
        }
        return !back.isEmpty() ? "À rallumer : " + back : !cut.isEmpty() ? "À couper : " + cut : "Bien réglées, rien à changer";
    }

    /** Line « Original » of the unit's settings, no code asked: its own windows are switched off there. */
    private void unitCar() {
        open(new Intent("com.tw.xtsetting").setClassName(UNIT_SETTINGS, UNIT_SETTINGS + ".ui.MainActivity").putExtra("carsetting.fragment", "originalCarFragment"));
    }

    private Popup window(int what, int style) {
        Cabin s = new Cabin();
        s.left = 19; s.right = 23.5f; s.fan = 4; s.chest = s.feet = s.ac = s.rear = true; s.seatRight = 2;
        s.open[0] = s.ajar = true;
        s.behind[2] = 4; s.behind[3] = 7;
        Popup p = new Popup(this, what, style, s);
        p.sample = true;
        boolean day = yes("day", false);
        p.byDay = day;
        p.accent = shade(day);
        p.level = 14;
        p.sound = "Musique";
        p.logo = getDrawable(R.drawable.ms_music_note_f).mutate();
        p.logoTint = Ui.INK;
        android.graphics.drawable.Drawable under = new Paper(px(620), px(349), 0, shade(day), day, Paper.known(num("ground", Paper.FIRST)));
        p.setBackground(under);
        return p;
    }

    private static final String[][] SOUNDS = {{"radio", "Radio"}, {"media", "Musique"}, {"bt", "Bluetooth"}, {"carplay", "CarPlay"}};

    private void home() {
        head(PAGES[1], null);
        LinearLayout t = row(this);
        t.addView(say("Touchez la zone à changer", 22, 700, ink), lp(728, -2));
        t.addView(say("Sons de la tuile", 22, 700, ink), at(-2, -2, 18, 0));
        page.addView(t, at(-1, -2, 0, 14));
        LinearLayout r = row(this);
        float k = 720f / 1280;
        FrameLayout f = new FrameLayout(this);
        f.setBackground(frame(false));
        f.setPadding(px(4), px(4), px(4), px(4));
        f.addView(preview(Preview.HOME, light), new FrameLayout.LayoutParams(px(720), px(405)));
        for (Object[] z : Preview.bar(prefs.getBoolean("apps_left", false))) f.addView(zone((String) z[0], "Icône de la barre", 9, 2.5f), spot((int) z[1] - 35, (int) z[2] - 36, 70, 72, k));
        String[] names = {"Appli GPS", "Appli de la tuile Météo", "Appli de la tuile Boussole", "Appli de musique"};
        for (int i = 0; i < 4; i++) {
            Object[] z = Preview.TILES[i];
            f.addView(zone((String) z[0], names[i], 14, 3.5f), spot((int) z[1], (int) z[2] + Preview.shift((String) z[0], prefs.getBoolean("media_top", false)), (int) z[3] - (int) z[1], (int) z[4] - (int) z[2], k));
        }
        r.addView(f, lp(728, 413));
        LinearLayout s = col(this);
        for (int i = 0; i < SOUNDS.length; i++) {
            final String[] x = SOUNDS[i];
            Apps.AppInfo a = Apps.slot(this, x[0]);
            LinearLayout l = row(this);
            l.setBackground(frame(false));
            l.setPadding(px(14), 0, px(10), 0);
            l.addView(app(a, 60), lp(60, 60));
            LinearLayout tx = col(this);
            tx.setPadding(px(14), 0, 0, 0);
            tx.addView(say(x[1], 20, 700, ink));
            TextView n = say(a == null ? "Aucune appli" : a.label, 18, 600, soft);
            n.setPadding(0, px(4), 0, 0);
            tx.addView(n);
            l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            press(l, 18);
            l.setOnClickListener(v -> chooseFor(x[0], "Appli " + x[1]));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1);
            if (i > 0) p.topMargin = px(12);
            s.addView(l, p);
        }
        r.addView(s, share(413, 18));
        page.addView(r, at(-1, -2, 0, 12));
        LinearLayout end = row(this);
        View write = button(R.drawable.ms_edit, "Modifier", false);
        write.setOnClickListener(v -> ask("Titre au-dessus de la voiture", "car_title", Ui.TITLE));
        end.addView(write, lp(-2, 54));
        end.addView(gap(this, 18));
        end.addView(knob(prefs.getBoolean("car_title_on", true)));
        page.addView(line(R.drawable.mib_car, "Titre au-dessus de la voiture", "« " + prefs.getString("car_title", Ui.TITLE) + " »", end, () -> flip("car_title_on")), at(-1, 88, 0, 14));
        page.addView(say("Sur l'accueil, un appui long sur une tuile permet aussi d'y mettre un widget Android.", 18, 600, soft), at(-1, -2, 0, 12));
    }

    private View zone(String slot, String title, float radius, float stroke) {
        View v = new View(this);
        GradientDrawable g = box(0, radius, 0, 0);
        g.setStroke(px(stroke), acc, px(9), px(6));
        v.setBackground(g);
        press(v, radius);
        v.setContentDescription(title);
        v.setOnClickListener(x -> chooseFor(slot, title));
        return v;
    }

    private static FrameLayout.LayoutParams spot(float l, float t, float w, float h, float k) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(w * k), px(h * k));
        p.leftMargin = px(l * k);
        p.topMargin = px(t * k);
        return p;
    }

    private void navigation() {
        head(PAGES[2], null);
        boolean tile = prefs.getBoolean("nav_window", true) && !prefs.getBoolean("nav_window_failed", false);
        float tall = tile ? 96 : 80;   // full screen: one row more, for the addresses
        LinearLayout r = row(this);
        for (int i = 0; i < 2; i++) {
            final boolean in = i == 0;
            r.addView(pick(preview(in ? Preview.HOME : Preview.MAP, light), tile ? 236 : 234, in ? "Dans la tuile" : "En plein écran", 0, tile == in,
                    () -> set(prefs.edit().putBoolean("nav_window", in).remove("nav_window_failed"))), share(-2, i * 18));
        }
        page.addView(r, at(-1, -2, 0, 14));
        sub(page, "Appli GPS", tile ? 18 : 8);
        Apps.AppInfo now = Apps.slot(this, "nav");
        List<Apps.AppInfo> l = new ArrayList<>();
        if (now != null) l.add(now);
        for (Apps.AppInfo a : sorted()) if (l.size() < 3 && a != now && MAPS.matcher(a.name).find()) l.add(a);
        LinearLayout g = row(this);
        for (int i = 0; i <= 3; i++) {
            if (i > l.size()) { g.addView(new View(this), share(tall, 14)); continue; }
            Apps.AppInfo a = i < l.size() ? l.get(i) : null;
            LinearLayout c = row(this);
            c.setBackground(frame(a != null && a == now));
            c.setPadding(px(14), 0, px(12), 0);
            c.addView(app(a, 60), lp(60, 60));
            TextView t = say(a == null ? "Autre" : a.label, 20, 700, ink);
            t.setPadding(px(14), 0, px(6), 0);
            c.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            if (a != null && a == now) c.addView(tick());
            press(c, 18);
            c.setOnClickListener(v -> { if (a == null) chooseFor("nav", "Appli GPS"); else { Apps.setSlot(this, "nav", a); set(prefs.edit()); } });
            g.addView(c, share(tall, i == 0 ? 0 : 14));
        }
        page.addView(g, at(-1, -2, 0, 12));
        page.addView(line(R.drawable.ms_dark_mode_f, "Le GPS suit le jour / nuit", "Waze réglé « Identique aux réglages du téléphone »", knob(prefs.getBoolean("gps_night", true)), () -> flip("gps_night")), at(-1, tall, 0, tile ? 16 : 14));
        if (tile) return;   // the two address buttons are on the drawn map: the real one covers their place
        LinearLayout h = row(this);
        String[][] to = {{"home", "Domicile"}, {"work", "Travail"}};
        for (int i = 0; i < 2; i++) {
            final String[] x = to[i];
            String at = prefs.getString("addr_" + x[0], "");
            h.addView(line(i == 0 ? R.drawable.ms_home_f : R.drawable.ms_work_f, x[1], at.isEmpty() ? "Ajouter une adresse" : at, more(),
                    () -> ask("Adresse " + x[1], "addr_" + x[0], "")), share(tall, i * 18));
        }
        page.addView(h, at(-1, -2, 0, 14));
    }

    private void applications() {
        head(PAGES[3], tabs(apps, i -> apps = i, "Menu", "Volant"));
        if (apps == 1) { wheel(); return; }
        LinearLayout r = row(this);
        r.addView(say("Touchez pour masquer", 22, 700, ink), new LinearLayout.LayoutParams(0, -2, 1));
        Set<String> hidden = Apps.hidden(this);
        List<Apps.AppInfo> seen = sorted(), away = sorted();
        seen.removeIf(a -> hidden.contains(a.key()));
        away.removeIf(a -> !hidden.contains(a.key()));
        View out = button(R.drawable.ms_visibility_off_f, away.isEmpty() ? "Aucune masquée" : "Masquées (" + away.size() + ")", !away.isEmpty());
        out.setAlpha(away.isEmpty() ? .45f : 1);
        out.setOnClickListener(v -> { if (!away.isEmpty()) hiddenApps(); });
        r.addView(out, lp(-2, 58));
        View az = button(0, "Trier A à Z", false), back = button(R.drawable.ms_restart_alt, "D'origine", false);
        az.setOnClickListener(v -> {
            List<Apps.AppInfo> l = Apps.ordered(this);
            Collections.sort(l, (x, y) -> x.label.compareToIgnoreCase(y.label));
            Apps.saveOrder(this, l);
            prefs.edit().putBoolean("dirty", true).apply();
            toast(this, "Applis triées de A à Z");
        });
        back.setOnClickListener(v -> new Dlg(this, "Remettre le menu d'origine ?").message("L'ordre et les noms d'origine reviennent, et les applis masquées réapparaissent.")
                .key("Annuler", null).mainKey("Remettre", () -> {
                    SharedPreferences.Editor e = prefs.edit().remove("order").remove("hidden");
                    for (String k : prefs.getAll().keySet()) if (k.startsWith("rename_")) e.remove(k);
                    e.apply();
                    Apps.invalidate();
                    set(prefs.edit());
                }).show());
        r.addView(az, at(-2, 58, 14, 0));
        r.addView(back, at(-2, 58, 14, 0));
        page.addView(r, at(-1, -2, 0, 14));
        ScrollView sv = new ScrollView(this);
        sv.addView(grid(seen, 5, (a, cell) -> {
            cell.setBackground(frame(false));
            View i = app(a, 76);
            cell.addView(i, lp(76, 76));
            TextView t = say(a.label, 19, 700, ink);
            t.setGravity(Gravity.CENTER);
            cell.addView(t, at(-1, -2, 0, 10));
            press(cell, 18);
            cell.setOnClickListener(v -> {
                Apps.setHidden(this, a.key(), true);
                scrolled = sv.getScrollY();
                set(prefs.edit());
                Ui.toast(this, a.label + " : masquée");
            });
        }, 148));
        sv.setPadding(0, 0, 0, px(16));
        sv.setClipToPadding(false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1);
        p.topMargin = px(16);
        page.addView(sv, p);
        int y = scrolled;
        scrolled = 0;
        if (y > 0) sv.post(() -> sv.scrollTo(0, y));
    }

    private int scrolled;   // place in the list, kept when an app leaves it

    /** Apps taken out of the menu: a touch puts one back. */
    private void hiddenApps() {
        Set<String> hidden = Apps.hidden(this);
        List<Apps.AppInfo> l = sorted();
        l.removeIf(a -> !hidden.contains(a.key()));
        if (l.isEmpty()) return;
        choose("Touchez pour réafficher", "Tout réafficher", l, a -> {
            for (Apps.AppInfo x : l) if (a == null || x == a) Apps.setHidden(this, x.key(), false);
            set(prefs.edit());
            if (a != null) hiddenApps();
        });
    }

    private static String keyName(int code) { return "Touche " + KeyEvent.keyCodeToString(code).replace("KEYCODE_", "").replace('_', ' ').toLowerCase(java.util.Locale.ROOT); }

    private void wheel() {
        sub(page, "Touches du volant", 16);
        LinearLayout l = col(this);
        for (String k : new java.util.TreeSet<>(prefs.getAll().keySet())) {
            if (!k.startsWith("slot_swc_")) continue;
            String slot = k.substring(5);
            Apps.AppInfo a = Apps.slot(this, slot);
            LinearLayout end = row(this);
            if (a != null) end.addView(app(a, 60), lp(60, 60));
            View out = button(R.drawable.ms_delete, "Retirer", false);
            out.setOnClickListener(v -> set(prefs.edit().remove(k)));
            end.addView(out, at(-2, 58, 16, 0));
            l.addView(line(R.drawable.ms_steering_wheel_heat, keyName(Integer.parseInt(slot.substring(4))), a == null ? "Appli introuvable" : "Ouvre " + a.label, end, null), at(-1, 96, 0, 0));
            l.addView(gap(this, 14));
        }
        l.addView(line(R.drawable.ms_add, "Ajouter une touche", "Appuyez sur une touche du volant, puis choisissez son appli", more(), this::learnWheelKey), at(-1, 96, 0, 0));
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1);
        p.topMargin = px(12);
        page.addView(sv, p);
    }

    private Dlg learning;   // waits for a key of the wheel: only while this screen is in front

    private void learnWheelKey() {
        if (!HomeService.running) {
            toast(this, "Activez d'abord « Fonctions de l'accueil » dans Autorisations");
            return;
        }
        Dlg d = new Dlg(this, "Touche du volant").message("Appuyez maintenant sur la touche du volant à utiliser…").key("Annuler", null);
        learning = d;
        d.setOnDismissListener(x -> { if (learning == d) { HomeService.learn = null; learning = null; } });
        HomeService.learn = code -> {
            if (learning != d || isDestroyed()) return;   // left meanwhile
            d.quit();
            if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_HOME) { toast(this, "Cette touche ne peut pas être réaffectée"); return; }
            choose(keyName(code), false, null, app -> { Apps.setSlot(this, HomeService.swcSlot(code), app); refresh(); });
        };
        d.show();
    }

    // ---------------------------------------------------------------- permissions

    /** One thing Android has to grant: ok when done, else hint says what to do on the screen it opens. */
    private static final class Grant {
        final int icon;
        final String title, hint;
        final boolean ok;
        final Runnable open;
        String done = "Prêt";
        Grant(int icon, String title, boolean ok, String hint, Runnable open) { this.icon = icon; this.title = title; this.ok = ok; this.hint = hint; this.open = open; }
    }

    private List<Grant> grants() {
        android.net.Uri me = android.net.Uri.parse("package:" + getPackageName());
        List<Grant> l = new ArrayList<>();
        l.add(new Grant(R.drawable.ms_home_f, "Launcher par défaut", isDefaultHome(), "Choisissez VW Launcher", this::makeDefault));
        l.add(new Grant(R.drawable.ms_power_settings_new, "Démarrage seul", Settings.canDrawOverlays(this), "Activez « par-dessus les autres applis »",
                () -> open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, me))));
        l.add(new Grant(R.drawable.ms_restart_alt, "Reste actif", getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()), "Acceptez la demande",
                () -> open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me))));
        l.add(new Grant(R.drawable.ms_location_on_f, "Position", checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED, "Météo, boussole, altitude", () -> {
                    refusedBefore = shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION);
                    requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
                }));
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        l.add(new Grant(R.drawable.ms_music_note_f, "Titre en cours", s != null && s.contains(getPackageName()), "Activez VW Launcher",
                () -> open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));
        String acs = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        l.add(new Grant(R.drawable.ms_widgets_f, "Fonctions de l'accueil", acs != null && acs.contains(getPackageName() + "/"), "Activez VW Launcher, laissez « Raccourci » désactivé",
                () -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        l.add(new Grant(R.drawable.ms_download, "Mises à jour", getPackageManager().canRequestPackageInstalls(), "Activez « Autoriser cette source »",
                () -> open(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, me))));
        String line = sleepLine();
        if (line != null) {   // Android does not let us read that list: only that the driver went there
            Grant g = new Grant(R.drawable.ms_directions_car_f, "Veille de l'écran", prefs.getBoolean("sleep_seen", false),
                    HomeService.running ? "« " + line + " » : cochez VW Launcher" : "Ouvrez « " + line + " », cochez VW Launcher",
                    () -> { prefs.edit().putBoolean("sleep_seen", true).apply(); sleepList(line); });
            g.done = "Déjà ouvert";
            l.add(g);
        }
        return l;
    }

    private boolean refusedBefore;

    /** Refused twice, Android does not ask any more and answers no by itself: only the page of the app can still change it. */
    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code != 1 || r.length == 0 || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || refusedBefore || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) return;
        if (open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()))))
            toast(this, "Touchez Autorisations, puis Position");
    }

    private void permissions() {
        List<Grant> l = grants();
        int done = 0;
        for (Grant g : l) if (g.ok) done++;
        head(PAGES[4], say(done == l.size() ? "Tout est prêt" : done + " sur " + l.size() + " prêtes", 24, 800, done == l.size() ? ok : warn));
        LinearLayout r = null;
        for (int i = 0; i < 8; i++) {
            if (i % 4 == 0) page.addView(r = row(this), at(-1, 246, 0, i == 0 ? 16 : 14));
            if (i >= l.size()) { r.addView(new View(this), share(246, 14)); continue; }
            Grant g = l.get(i);
            LinearLayout c = col(this);
            c.setBackground(g.ok ? frame(false) : box(card, 18, warn, 4));
            c.setPadding(px(18), px(18), px(12), px(16));
            c.addView(icon(this, g.icon, acc, 50));
            c.addView(lines(say(g.title, 21, 700, ink)), at(-1, -2, 0, 12));
            if (!g.ok) c.addView(lines(say(g.hint, 18, 600, soft)), at(-1, -2, 0, 6));
            c.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            LinearLayout e = row(this);
            e.addView(icon(this, g.ok ? R.drawable.ms_check : R.drawable.ms_arrow_forward, g.ok ? ok : warn, 30));
            e.addView(gap(this, 8));
            e.addView(say(g.ok ? g.done : "À activer", 20, 800, g.ok ? ok : warn));
            c.addView(e);
            press(c, 18);
            c.setOnClickListener(v -> g.open.run());
            r.addView(c, share(246, i % 4 == 0 ? 0 : 14));
        }
        page.addView(say("Touchez une case : le bon réglage de l'écran s'ouvre directement.", 20, 600, ink), at(-1, -2, 0, 18));
    }

    private boolean isDefaultHome() {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && getPackageName().equals(r.activityInfo.packageName);
    }

    private static final String UNIT_SETTINGS = "com.dofun.carsetting";

    /** The unit's own page listing the apps it must not close in its sleep: it opens one page above, the service presses the line. */
    private void sleepList(String line) {
        if (open(new Intent("com.tw.xtsetting").setClassName(UNIT_SETTINGS, UNIT_SETTINGS + ".ui.MainActivity").putExtra("carsetting.fragment", "originalFragment")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK))) HomeService.press(UNIT_SETTINGS, line);
    }

    /** Name of that line in the language of the unit; null when this unit has no such setting. */
    private String sleepLine() {
        try {
            android.content.res.Resources r = getPackageManager().getResourcesForApplication(UNIT_SETTINGS);
            return r.getString(r.getIdentifier("sleep_white_list_title", "string", UNIT_SETTINGS));
        } catch (Exception e) { return null; }
    }

    private void makeDefault() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                try { startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), 2); return; }
                catch (Exception ignored) { } // some head units lack the role dialog: fall through to Android settings
            }
        }
        if (!open(new Intent(Settings.ACTION_HOME_SETTINGS))) open(new Intent(Settings.ACTION_SETTINGS));
    }

    private boolean open(Intent i) {
        try { startActivity(i); return true; }
        catch (Exception e) { Ui.toast(this, "Écran indisponible sur cet appareil"); return false; }
    }

    // ---------------------------------------------------------------- system

    private void system() {
        head(PAGES[5], tabs(sys, i -> sys = i, "Général", "Avancé"));
        if (sys == 1) { advanced(); return; }
        LinearLayout u = row(this);
        u.setBackground(frame(false));
        u.setPadding(px(22), 0, px(22), 0);
        u.addView(icon(this, R.drawable.ms_download, acc, 54));
        LinearLayout tx = col(this);
        tx.setPadding(px(20), 0, px(14), 0);
        tx.addView(say("VW Launcher " + Updater.currentVersion(this), 25, 800, ink));
        TextView state = lines(say("Touchez « Rechercher » pour voir s'il existe une nouvelle version", 18, 600, soft));
        state.setMaxLines(2);
        tx.addView(state, at(-1, -2, 0, 6));
        u.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        View find = button(0, "Rechercher", true);
        find.setOnClickListener(v -> Updater.check(this, true, state::setText));
        u.addView(find, lp(-2, 62));
        page.addView(u, at(-1, 112, 0, 18));
        boolean auto = prefs.getBoolean("update_auto", true) && prefs.getBoolean("update_install", true);
        two(line(R.drawable.ms_download, "Mise à jour auto", "S'installe seule", knob(auto), () -> set(prefs.edit().putBoolean("update_auto", !auto).putBoolean("update_install", !auto))),
                line(R.drawable.ms_power_settings_new, "Ouvrir au démarrage", "Dès l'allumage", knob(prefs.getBoolean("boot_start", true)), () -> flip("boot_start")));
        boolean dim = prefs.getBoolean("night_dim", true);
        two(atStart(), line(R.drawable.ms_lightbulb_f, "Assombrir la nuit", "Quand les phares sont allumés", knob(dim), () -> flip("night_dim")));
        if (!dim) return;
        LinearLayout levels = row(this);
        int now = prefs.getInt("night_level", 35);
        Object[][] steps = {{"Faible", 20}, {"Moyenne", 35}, {"Forte", 55}};
        for (Object[] s : steps) levels.addView(chip((String) s[0], 19, now == (int) s[1], () -> set(prefs.edit().putInt("night_level", (int) s[1]))), at(130, 54, 10, 0));
        page.addView(line(R.drawable.ms_dark_mode_f, "Force de l'assombrissement", null, levels, null), at(-1, 100, 0, 16));
    }

    private void advanced() {
        two(line(R.drawable.ms_settings_f, "Réglages Android", "Ceux de l'écran", more(), () -> open(new Intent(Settings.ACTION_SETTINGS))),
                line(R.drawable.ms_home_f, "Autre launcher", "Revenir à celui d'origine", more(), () -> { if (!open(new Intent(Settings.ACTION_HOME_SETTINGS))) open(new Intent(Settings.ACTION_SETTINGS)); }));
        page.addView(line(R.drawable.ms_car_gear_f, "Fenêtres d'origine du TS10", unitAdvice(), more(), this::unitCar), at(-1, 100, 0, 16));
        two(line(R.drawable.ms_speed_f, "Infos voiture", "Page d'essai, en direct", more(), () -> { carPage = true; refresh(); arrive(); }),
                line(R.drawable.ms_car_repair_f, "Diagnostic", "À prendre en photo", more(), this::report));
        two(line(R.drawable.ms_power_settings_new, "Logo et animation", "Au démarrage du TS10", more(), () -> { bootPage = true; refresh(); arrive(); }),   // BootFiles
                line(R.drawable.ms_restart_alt, "Tout remettre à zéro", "Efface tous vos choix", more(), () -> new Dlg(this, "Tout remettre à zéro ?")
                .message("Raccourcis, applis choisies, adresses, couleurs et noms seront effacés.")
                .key("Annuler", null).redKey("Remettre à zéro", this::reset).show()));
    }

    /** BootFiles: the start-up logo and animation, laid where the unit's own apps take them. */
    private void bootFiles() {
        View out = button(R.drawable.ms_arrow_back, "Système", false);
        out.setOnClickListener(v -> { bootPage = false; refresh(); });
        LinearLayout r = row(this);
        r.addView(out, lp(-2, 54));
        head("Logo et animation", r);
        boolean may = BootFiles.allowed(), logo = may && BootFiles.there(BootFiles.LOGOS), anim = may && BootFiles.there(BootFiles.ANIMATION);
        page.addView(line(R.drawable.ms_settings_f, "1. Autoriser la copie", may ? "C'est fait" : "Activez l'accès aux fichiers pour VW Launcher, puis revenez", may ? icon(this, R.drawable.ms_check, ok, 40) : more(), () -> open(BootFiles.allow(this))), at(-1, 100, 0, 18));
        page.addView(line(R.drawable.ms_car_gear_f, "2. Installer le logo", "Touchez l'image avec une moitié de logo, en haut à droite", copied(logo),
                () -> lay(BootFiles.LOGOS, BootFiles.LOGO_APP, "Touchez l'image avec une moitié de logo, en haut à droite")), at(-1, 100, 0, 16));
        page.addView(line(R.drawable.ms_restart_alt, "3. Installer l'animation", "Avec l'application du TS10 : les étapes s'affichent d'abord", copied(anim), this::animation), at(-1, 100, 0, 16));
        if (logo || anim) page.addView(line(R.drawable.ms_delete, "4. Effacer les copies", "Quand le démarrage est bon : le logo et l'animation installés restent", more(),
                () -> { BootFiles.erase(); refresh(); }), at(-1, 100, 0, 16));
    }

    /** Copied, not installed: only the unit's app knows that. */
    private View copied(boolean done) { return done ? say("Copié", 20, 800, ok) : more(); }

    private void animation() {
        if (!BootFiles.allowed()) { open(BootFiles.allow(this)); return; }
        new Dlg(this, "Installer l'animation").message("1. Glissez le doigt du haut de l'écran vers le bas, touchez « Menu », puis OK.\n2. Mot de passe : Topway (T majuscule), puis OK.\n3. Touchez « vw-cercle », puis OK.\n4. Attendez 2 minutes, puis redémarrez.\n« Android », dans la même liste, remet celle d'origine.")
                .key("Annuler", null).mainKey("Ouvrir", () -> lay(BootFiles.ANIMATION, BootFiles.ANIMATION_APP, "Glissez du haut vers le bas, Menu, OK, mot de passe : Topway")).show();
    }

    private boolean laying;

    private void lay(String[] files, Intent app, String hint) {
        if (!BootFiles.allowed()) { open(BootFiles.allow(this)); return; }
        if (laying) return;
        laying = true;
        new Thread(() -> {
            String no = null;
            try { BootFiles.copy(this, files); } catch (Exception e) { no = String.valueOf(e.getMessage()); }
            String failed = no;
            runOnUiThread(() -> {
                laying = false;
                if (isFinishing()) return;
                if (failed != null) { toast(this, "Copie impossible : " + failed); return; }
                refresh();
                if (open(app)) toast(this, hint);
            });
        }).start();
    }

    /** The app opened behind the home screen at each start, and how long after. */
    private View atStart() {
        Apps.AppInfo a = Apps.slot(this, "start");
        int now = prefs.getInt("start_delay", MainActivity.START_DELAY);
        View after = null;
        if (a != null) {
            after = button(0, "Après " + now + " s", false);
            after.setOnClickListener(v -> set(prefs.edit().putInt("start_delay", now < 10 ? 10 : now < 20 ? 20 : now < 30 ? 30 : 5)));
            after.setLayoutParams(lp(-2, 58));
        }
        return line(R.drawable.ms_apps_f, "Au démarrage", a == null ? "Aucune appli" : "Lance " + a.label, after, () -> chooseFor("start", "Appli ouverte derrière l'accueil"));
    }

    private void reset() {
        android.appwidget.AppWidgetHost host = new android.appwidget.AppWidgetHost(this, MainActivity.WIDGETS);
        SharedPreferences.Editor e = prefs.edit().clear();
        for (java.util.Map.Entry<String, ?> x : prefs.getAll().entrySet()) {
            if (x.getKey().startsWith("widget_")) host.deleteAppWidgetId((Integer) x.getValue());
            // not a choice of the driver: without these numbers the open GPS takes three seconds to come back
            if (x.getKey().equals("nav_tasks") || x.getKey().equals("nav_task_pkg")) e.putString(x.getKey(), (String) x.getValue());
            if (x.getKey().equals("nav_task_boot")) e.putInt(x.getKey(), (Integer) x.getValue());
        }
        e.putBoolean("dirty", true).apply();
        Apps.invalidate();
        build();
    }

    private void two(View a, View b) {
        LinearLayout r = row(this);
        r.addView(a, share(100, 0));
        r.addView(b, share(100, 16));
        page.addView(r, at(-1, -2, 0, 16));
    }

    private void closeCar() {
        if (car != null) car.close();
        if (link != null) link.close();
        car = null;
        link = null;
    }

    /** Trial page: everything the car's service can give, as it comes, on one screen to photograph. */
    private void carData() {
        Car mine = car = new Car(this);
        CarLink direct = link = new CarLink(this);
        LinearLayout r = row(this);
        TextView state = say("", 22, 800, ink);
        r.addView(state);
        View out = button(R.drawable.ms_arrow_back, "Système", false);
        out.setOnClickListener(v -> { carPage = false; refresh(); });
        r.addView(out, at(-2, 54, 20, 0));
        head("Infos voiture", r);
        page.addView(say(mine.programs(), 17, 700, ink), at(-1, -2, 0, 2));
        LinearLayout all = row(this);
        all.setGravity(Gravity.TOP);
        int n = mine.infos.length, rows = (n + 3) / 4;
        TextView[] values = new TextView[n];
        LinearLayout column = null;
        for (int i = 0; i < n; i++) {
            if (i % rows == 0) { column = col(this); all.addView(column, share(-2, i == 0 ? 0 : 10)); }
            LinearLayout cell = row(this);
            cell.setBackground(box(card, 10, edge, 1));
            cell.setPadding(px(10), 0, px(10), 0);
            cell.addView(say(mine.infos[i].name, 17, 600, ink));
            values[i] = say("–", 18, 800, ink);
            values[i].setGravity(Gravity.RIGHT);
            cell.addView(values[i], new LinearLayout.LayoutParams(0, -2, 1));
            column.addView(cell, at(-1, 42, 0, i % rows == 0 ? 0 : 5));
        }
        page.addView(all, at(-1, -2, 0, 8));
        LinearLayout key = row(this);
        key.addView(say("Vert : envoyé par la voiture", 17, 700, ok));
        key.addView(say("Orange : lu, à vérifier", 17, 700, warn), at(-2, -2, 30, 0));
        int blue = light ? 0xFF0A50E0 : 0xFF5FA0FF;
        TextView utilState = say("", 17, 700, blue);
        key.addView(utilState, at(-2, -2, 30, 0));
        page.addView(key, at(-1, -2, 0, 7));
        mine.open();
        direct.open();
        page.post(new Runnable() {
            @Override public void run() {
                if (car != mine) return;
                int got = 0;
                for (int i = 0; i < n; i++) {
                    Car.Info x = mine.infos[i];
                    String unit = x.name.equals("Extérieur") ? direct.outside : x.name.equals("Vitesse") ? direct.speed
                            : x.name.equals("Régime") ? direct.rpm : x.name.equals("Batterie") ? direct.battery : null;
                    String s = unit != null ? unit : x.sent != null ? x.sent : x.read;
                    if (s != null) got++;
                    values[i].setText(s == null ? "–" : s);
                    values[i].setTextColor(s == null ? ink : unit != null ? blue : x.sent != null ? ok : warn);
                }
                utilState.setText("Bleu : " + direct.state());
                state.setText(mine.connected() ? "Connecté, " + got + " sur " + n : mine.state());
                state.setTextColor(mine.connected() ? ok : warn);
                page.postDelayed(this, 250);
            }
        });
    }

    /** ZLINK says REFRESH_JEPG, documented nowhere: does it leave a picture (the cover?) where others can read it? Only its place and its age. */
    private String lastPicture() {
        try (android.database.Cursor c = getContentResolver().query(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, new String[]{"_data", "date_modified"}, null, null, "date_modified DESC")) {
            return c == null || !c.moveToFirst() ? "aucune" : c.getString(0) + ", il y a " + (System.currentTimeMillis() / 1000 - c.getLong(1)) + " s";
        } catch (Exception e) { return "refusé"; }
    }

    private void report() {
        Dlg d = new Dlg(this, "Diagnostic " + Updater.currentVersion(this));
        LinearLayout both = row(this);   // side by side, keys beside the title: everything on one photo
        both.setGravity(android.view.Gravity.TOP);
        both.setBaselineAligned(false);
        String[] parts = prefs.getString("report", "Revenez à l'accueil puis réessayez").split("(?=MONITEUR\n)");
        if (parts[0].contains("REFRESH_JEPG")) parts[0] = parts[0].trim() + "\nDernière image : " + lastPicture();
        if (prefs.contains("box_test")) parts[parts.length - 1] = parts[parts.length - 1].replaceFirst("\n\nNAVIGATION", java.util.regex.Matcher.quoteReplacement("\nEssai moteur : " + prefs.getString("box_test", "") + "\n\nNAVIGATION"));
        TextView[] texts = new TextView[parts.length];
        for (int i = 0; i < parts.length; i++) {
            TextView t = texts[i] = d.say(parts[i].trim(), 20, 600, d.ink);
            t.setTypeface(MainActivity.narrow());
            t.setSingleLine(false);
            t.setLineSpacing(px(2), 1);
            t.setPadding(i == 0 ? 0 : px(24), 0, 0, 0);
            both.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        int high = 0, room = getWindow().getDecorView().getHeight() - px(24 + 18 + 72 + 26);   // margins and title of the window
        for (int size = 20; size >= 14; size--) {   // the largest size that holds; below, it scrolls
            high = 0;
            for (TextView t : texts) {
                t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
                t.measure(View.MeasureSpec.makeMeasureSpec(px(1256 - 56) / texts.length, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
                high = Math.max(high, t.getMeasuredHeight());
            }
            if (high <= room) break;
        }
        d.body(both, 1256)
                .corner(0, "Essai moteur", this::askTest)
                .corner(0, "Effacer la mémoire GPS", () -> {
                    prefs.edit().remove("nav_task").remove("nav_tasks").remove("nav_window_failed").remove("nav_fails").remove("tw_opening").remove("tw_crashes").remove(CarLink.MARK).putBoolean("dirty", true).apply();
                    MainActivity.forget();
                    toast(this, "Mémoire effacée. Fermez aussi le GPS une fois dans les applis récentes.");
                })
                .corner(0, "Fermer", null).show();
    }

    private BoxTest boxTest;

    /** Trial agreed with the owner, parked only: what to do first, then nothing is sent before « Commencer ». */
    private void askTest() {
        new Dlg(this, "Essai moteur").message("Voiture à l'arrêt, dehors, sur P, frein à main serré, moteur allumé.\n\n"
                + "1. Pendant 10 secondes, donnez de petits coups d'accélérateur.\n"
                + "2. Pendant 10 secondes, refaites-les et appuyez sur volume + et − au volant.\n"
                + "3. Attendez la fin, puis prenez l'écran en photo.\n\nL'essai s'arrête seul au moindre problème.")
                .key("Annuler", null).mainKey("Commencer", this::runTest).show();
    }

    private void runTest() {
        Tw tw = MainActivity.link();
        String no = tw == null ? "revenez à l'accueil puis réessayez" : tw.testRefusal();
        if (no != null) { new Dlg(this, "Essai impossible").message("Rien n'a été envoyé : " + no + ".").key("Fermer", null).show(); return; }
        Dlg d = new Dlg(this, "Essai moteur");
        LinearLayout body = col(this);
        TextView step = d.say("", 34, 800, d.ink), count = d.say("", 26, 700, d.ink), figures = d.say("", 23, 600, d.ink);
        step.setSingleLine(false);
        figures.setSingleLine(false);
        figures.setLineSpacing(px(8), 1);
        android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.col(Ui.ACCENT)));
        body.addView(step, at(-1, -2, 0, 6));
        body.addView(count, at(-1, -2, 0, 12));
        body.addView(bar, at(-1, 16, 0, 18));
        body.addView(figures, at(-1, -2, 0, 22));
        BoxTest t = boxTest = tw.startTest();
        d.setOnDismissListener(x -> t.stop("fenêtre fermée"));
        d.body(body, 1000).key("Fermer", null).show();
        body.post(new Runnable() {
            @Override public void run() {
                long now = android.os.SystemClock.elapsedRealtime();
                step.setText(t.title(now));
                bar.setProgress(Math.round(t.done(now) * 1000));
                count.setText(t.over() ? "Prenez cet écran en photo" : "Encore " + t.left(now) + " s");
                figures.setText(t.details());
                figures.setVisibility(t.over() ? View.VISIBLE : View.INVISIBLE);   // the averages mean nothing before the end
                if (!t.over() && d.isShowing()) body.postDelayed(this, 100);
            }
        });
    }
}
