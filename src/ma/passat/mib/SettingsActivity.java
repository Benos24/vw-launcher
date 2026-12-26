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
    private static final int[] ACCENTS = {CYAN, 0xFF3E7BFF, 0xFF19C2B0, 0xFF3DDC84, 0xFFFF8A1E, 0xFFFF3048, 0xFFB07CFF, 0xFFE8E8EA};
    private static final String[] ACCENT_NAMES = {"Cyan", "Bleu", "Turquoise", "Vert", "Orange", "Rouge", "Violet", "Blanc"};
    private static final int[] GROUNDS = {0xFF000000, 0xFF050B14, 0xFF111214};
    private static final Pattern MAPS = Pattern.compile("maps|waze|navi|gps|igo|sygic|here|tomtom|osmand", Pattern.CASE_INSENSITIVE);

    private SharedPreferences prefs;
    private FrameLayout root;
    private LinearLayout page;
    private View chooser;           // list of apps lying over the page
    private int section, look, apps;   // page shown, tab of Affichage, tab of Applis
    private Car car;               // while the car data page (in Système) is shown
    private CarLink link;          // the same, through TWUtil
    private boolean carPage, light;
    private int bg, rail, ink, soft, card, edge, track, ok, warn, acc, onAcc;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Apps.prefs(this);
        Ui.init(this);
        if (b != null) { section = b.getInt("section"); look = b.getInt("look"); apps = b.getInt("apps"); carPage = b.getBoolean("car"); }
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("section", section);
        b.putInt("look", look);
        b.putInt("apps", apps);
        b.putBoolean("car", carPage);
    }

    static boolean front;   // this screen is the one shown
    @Override protected void onStart() { super.onStart(); front = true; }
    @Override protected void onStop() { super.onStop(); front = false; }
    @Override protected void onResume() { super.onResume(); build(); }

    @Override protected void onPause() { super.onPause(); closeCar(); if (learning != null) learning.quit(); HomeService.learn = null; }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) fullScreen(); }

    @Override public void onBackPressed() { 
        if (chooser != null) closeChooser();
        else if (carPage) { carPage = false; build(); }
        else super.onBackPressed();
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
        bg = light ? 0xFFD9E4EB : ground();
        rail = light ? 0xFFC7D6DF : 0xFF060D12;
        ink = light ? DARK : WHITE;
        soft = light ? 0xFF2C4350 : 0xFFC9D6DC;
        card = light ? 0xFFEEF5F9 : 0xFF0B151C;
        edge = light ? 0xFF9DBCCD : 0xFF1C3A4A;
        track = light ? 0xFFA9BFCB : 0xFF33444E;
        ok = light ? 0xFF0B7A3C : 0xFF3DDC84;
        warn = light ? 0xFFA84300 : 0xFFFF9A3C;
        acc = light ? deep(a) : a;
        onAcc = light ? WHITE : 0xFF04222B;
    }

    private int ground() { return GROUNDS[Math.min(2, prefs.getInt("bg", 0))]; }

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
        back.setOnClickListener(v -> finish());
        menu.addView(back, lp(-1, 64));
        boolean todo = false;
        for (Grant g : grants()) todo |= !g.ok;
        for (int i = 0; i < PAGES.length; i++) {
            final int s = i;
            FrameLayout f = new FrameLayout(this);
            LinearLayout it = railRow(PAGE_ICONS[i], PAGES[i], i == section);
            it.setOnClickListener(v -> { section = s; carPage = false; build(); arrive(); });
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
            default: if (carPage) carData(); else system();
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

    private Preview preview(int what, boolean day, int ground) {
        Preview p = new Preview(this, what);
        int a = prefs.getInt("accent", CYAN);
        p.day = day;
        p.ground = ground;
        p.accent = day ? deep(a) : a;
        p.h24 = prefs.getBoolean("h24", true);
        p.vw = prefs.getBoolean("vw_icons", true);
        p.player = Math.min(2, prefs.getInt("mini_style", 0));
        p.tiles = prefs.getInt("tile_look", Ui.RAISED);
        p.title = prefs.getBoolean("car_title_on", true) ? prefs.getString("car_title", "Welcome Amine").trim() : "";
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
        if (a != null) return appIcon(this, a, size, prefs.getBoolean("vw_icons", true));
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
    private void choose(String title, boolean empty, String place, Picked cb) {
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
        if (empty) {
            View none = button(R.drawable.ms_close, "Aucune", false);
            none.setOnClickListener(v -> { if (chooser != over) return; closeChooser(); cb.on(null); });
            h.addView(none, lp(-2, 60));
        }
        View no = button(0, "Annuler", false);
        no.setOnClickListener(v -> { if (chooser == over) closeChooser(); });
        h.addView(no, at(-2, 60, 14, 0));
        box.addView(h, lp(-1, 70));
        ScrollView sv = new ScrollView(this);
        sv.addView(grid(Apps.choices(this, place), 6, (a, cell) -> {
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

    private void display() {
        head(PAGES[0], tabs(look, i -> look = i, "Thème", "Tuiles", "Lecteur", "Moniteur", "Fenêtres", "Détails"));
        if (look == 0) theme(); else if (look == 1) tiles(); else if (look == 2) player(); else if (look == 3) monitor(); else if (look == 4) windows(); else details();
    }

    /** The look the launcher was designed with. The day / night choice is left as it is. */
    private boolean original() {
        return prefs.getInt("accent", CYAN) == CYAN && prefs.getInt("bg", 0) == 0 && prefs.getInt("mini_style", 0) == 0
                && prefs.getInt("tile_look", Ui.RAISED) == Ui.RAISED && prefs.getBoolean("vw_icons", true)
                && prefs.getInt("mon_style", Monitor.PLAIN) == Monitor.PLAIN && prefs.getInt("mon_tile", Monitor.GLASS) == Monitor.GLASS
                && prefs.getInt("mon_dial", Dials.METAL) == Dials.METAL;
    }

    private void theme() {
        LinearLayout r = row(this);
        for (int i = 0; i < 2; i++) {
            final boolean day = i == 1;
            r.addView(pick(preview(Preview.HOME, day, ground()), -2, day ? "Jour" : "Nuit", day ? R.drawable.ms_sunny_f : R.drawable.ms_dark_mode_f, light == day,
                    () -> { prefs.edit().putBoolean("day", day).apply(); build(); }), share(-2, i * 18));
        }
        page.addView(r, at(-1, -2, 0, 18));
        LinearLayout b = row(this);
        b.setGravity(Gravity.TOP);
        LinearLayout left = col(this);
        sub(left, "Couleur", 0);
        LinearLayout dots = null;
        for (int i = 0; i < ACCENTS.length; i++) {
            final int a = ACCENTS[i];
            boolean on = prefs.getInt("accent", CYAN) == a;
            if (i % 4 == 0) left.addView(dots = row(this), at(-1, 62, 0, i == 0 ? 8 : 2));
            FrameLayout f = new FrameLayout(this);
            if (on) f.setBackground(circle(0, ink, 4));
            FrameLayout d = new FrameLayout(this);
            d.setBackground(circle(a, 0, 0));
            if (on) d.addView(icon(this, R.drawable.ms_check, 0xFF000000, 32), new FrameLayout.LayoutParams(px(32), px(32), Gravity.CENTER));
            f.addView(d, new FrameLayout.LayoutParams(px(48), px(48), Gravity.CENTER));
            f.setContentDescription(ACCENT_NAMES[i]);
            f.setOnClickListener(v -> { prefs.edit().putInt("accent", a).putBoolean("dirty", true).apply(); build(); });
            dots.addView(f, at(62, 62, i % 4 == 0 ? 0 : 17, 0));
        }
        boolean mine = original();
        LinearLayout def = button(mine ? R.drawable.ms_check : R.drawable.ms_restart_alt, "Thème par défaut", false);
        if (mine) def.setBackground(box(card, 16, acc, 4));
        def.setOnClickListener(v -> {
            prefs.edit().remove("accent").remove("bg").remove("mini_style").remove("tile_look").remove("vw_icons").remove("mon_style").remove("mon_tile").remove("mon_dial").putBoolean("dirty", true).apply();
            build();
        });
        left.addView(def, at(300, 58, 0, 10));
        b.addView(left, lp(326, -2));
        LinearLayout right = col(this);
        sub(right, "Fond du mode nuit", 0);
        LinearLayout g = row(this);
        String[] names = {"Noir", "Bleu nuit", "Graphite"};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            g.addView(pick(preview(Preview.CAR, false, GROUNDS[i]), 112, names[i], 0, Math.min(2, prefs.getInt("bg", 0)) == i,
                    () -> { prefs.edit().putInt("bg", n).putBoolean("dirty", true).apply(); build(); }), share(-2, i == 0 ? 0 : 14));
        }
        right.addView(g, at(-1, -2, 0, 12));
        b.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(b, at(-1, -2, 0, 16));
    }

    private void tiles() {
        sub(page, "Style des tuiles", 14);
        String[] names = {"Comme les barres", "Deux lignes", "Contour fin", "Biseau", "Relief"};
        int[] order = {Ui.RAISED, LIKE_BAR, TWO_LINES, OUTLINE, BEVEL};
        LinearLayout r = null;
        for (int i = 0; i < 6; i++) {
            if (i % 3 == 0) page.addView(r = row(this), at(-1, -2, 0, i == 0 ? 12 : 14));
            if (i == 5) { r.addView(new View(this), share(1, 14)); break; }
            final int n = order[i];
            Preview p = preview(Preview.PAIR, light, ground());
            p.tiles = n;
            r.addView(pick(p, -2, names[n], 0, prefs.getInt("tile_look", Ui.RAISED) == n, () -> set(prefs.edit().putInt("tile_look", n))), share(-2, i % 3 * 14 > 0 ? 14 : 0));
        }
    }

    private void player() {
        sub(page, "Lecteur en haut de la page voiture", 16);
        LinearLayout r = row(this);
        r.setGravity(Gravity.TOP);
        LinearLayout l = col(this);
        String[] names = {"Intégré", "Carte", "Bandeau"};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            Preview p = preview(Preview.PLAYER, light, ground());
            p.player = i;
            l.addView(pick(p, 88, names[i], 0, Math.min(2, prefs.getInt("mini_style", 0)) == i, () -> set(prefs.edit().putInt("mini_style", n))), at(-1, -2, 0, i == 0 ? 0 : 14));
        }
        r.addView(l, share(-2, 0));
        LinearLayout f = col(this);
        f.setBackground(frame(false));
        f.setClipToOutline(true);
        f.setPadding(px(3), px(3), px(3), px(3));
        f.addView(preview(Preview.CAR, light, ground()), lp(494, 278));
        r.addView(f, at(500, 284, 18, 0));
        page.addView(r, at(-1, -2, 0, 12));
    }

    /** Third page of the home screen and performance page: their tiles, their colours, the gauges, all seen from near. Each row follows the choice made in the other. */
    private void monitor() {
        int tile = prefs.getInt("mon_tile", Monitor.GLASS), style = prefs.getInt("mon_style", Monitor.PLAIN);
        sub(page, "Tuiles du moniteur", 16);
        String[] tiles = {"Verre", "Relief", "Biseau"}, colours = {"Bleu", "Couleurs"};
        LinearLayout r = row(this);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            r.addView(pick(sample(i, style, true), -2, tiles[i], 0, tile == i, () -> set(prefs.edit().putInt("mon_tile", n))), share(-2, i == 0 ? 0 : 14));
        }
        page.addView(r, at(-1, -2, 0, 10));
        LinearLayout heads = row(this);
        r = row(this);
        LinearLayout a = col(this), b = col(this);
        sub(a, "Couleurs du moniteur", 16);
        sub(b, "Jauges de Performance", 16);
        heads.addView(a, share(-2, 0));
        heads.addView(b, share(-2, 14));
        page.addView(heads, at(-1, -2, 0, 0));
        String[] looks = {"Relief", "Sport"};
        for (int i = 0; i < 2; i++) {
            final int n = i;
            r.addView(pick(sample(tile, i, false), -2, colours[i], 0, style == i, () -> set(prefs.edit().putInt("mon_style", n))), share(-2, i == 0 ? 0 : 14));
        }
        int look = prefs.getInt("mon_dial", Dials.METAL);
        for (int i = 0; i < 2; i++) {
            final int n = i;
            Performance d = new Performance(this, null);
            d.look = i;
            r.addView(pick(dress(d, tile, style, true), -2, looks[i], 0, look == i, () -> set(prefs.edit().putInt("mon_dial", n))), share(-2, 14));
        }
        page.addView(r, at(-1, -2, 0, 10));
    }

    private Board sample(int tile, int style, boolean first) {
        Monitor m = new Monitor(this, null);
        m.shownTab = first ? Monitor.STATE : Monitor.DRIVING;
        return dress(m, tile, style, true);
    }

    private Board dress(Board m, int tile, int style, boolean near) {
        m.tile = tile;
        m.style = style;
        m.near = near;
        m.byDay = light;
        int a = prefs.getInt("accent", CYAN);
        m.accent = light ? deep(a) : a;
        m.setBackgroundColor(light ? 0xFFC6D6E0 : ground());
        return m;
    }

    /** Our windows instead of the unit's: air conditioning, parking sensors, doors, volume over the other apps. */
    private void windows() {
        String[] titles = {"Climatisation", "Radar", "Portes", "Volume (applis)"};
        String[][] names = {{"Planche", "Bandeau"}, {"Plein milieu", "Fenêtre"}, {"Plein milieu", "Fenêtre"}, {"Cadran"}};
        LinearLayout r = row(this);
        r.setGravity(Gravity.TOP);
        for (int w = 0; w < 4; w++) {
            final String key = Popups.key(w);
            int now = Popups.style(this, w);
            LinearLayout l = col(this);
            sub(l, titles[w], 0);
            for (int i = 0; i < names[w].length; i++) {
                final int n = i;
                l.addView(pick(window(w, i), -2, names[w][i], 0, now == i, () -> set(prefs.edit().putInt(key, n))), at(-1, -2, 0, i == 0 ? 10 : 12));
            }
            LinearLayout stock = button(now == Popup.OFF ? R.drawable.ms_check : 0, "D'origine", now == Popup.OFF);
            stock.setPadding(0, 0, 0, 0);
            stock.setOnClickListener(v -> set(prefs.edit().putInt(key, Popup.OFF)));
            l.addView(stock, at(-1, 54, 0, 12));
            r.addView(l, share(-2, w == 0 ? 0 : 14));
        }
        page.addView(r, at(-1, -2, 0, 14));
        page.addView(line(R.drawable.ms_car_gear_f, "Fenêtres d'origine du TS10", unitAdvice(), more(), this::unitCar), at(-1, 84, 0, 14));
    }

    /** What is left to do in the unit's settings for the choices above, with the names it writes on its own screen. */
    private String unitAdvice() {
        String[][] names = {{"tw_air_popup_window", "Air conditioning display"}, {"reverse_front_radar", "Front radar display"}, {"disable_door", "Door display"}};
        String cut = "", back = "";
        for (int w = 0; w < 3; w++) {
            boolean ours = Popups.style(this, w) != Popup.OFF, off = Popups.unitOff(this, w);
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
        p.byDay = light;
        int a = prefs.getInt("accent", CYAN);
        p.accent = light ? deep(a) : a;
        p.level = 14;
        p.sound = "Musique";
        p.logo = getDrawable(R.drawable.ms_music_note_f).mutate();
        p.logoTint = Ui.INK;
        p.setBackgroundColor(light ? 0xFFC6D6E0 : ground());
        return p;
    }

    private void details() {
        LinearLayout r = row(this);
        r.setGravity(Gravity.TOP);
        LinearLayout a = col(this), b = col(this);
        sub(a, "Heure", 0);
        sub(b, "Icônes", 0);
        LinearLayout hours = row(this), icons = row(this);
        for (int i = 0; i < 2; i++) {
            final boolean first = i == 0;
            TextView t = say(first ? "13:50" : "1:50", 46, 800, ink);
            t.setGravity(Gravity.CENTER);
            hours.addView(pick(t, 100, first ? "24 heures" : "12 heures", 0, prefs.getBoolean("h24", true) == first,
                    () -> set(prefs.edit().putBoolean("h24", first))), share(-2, first ? 0 : 14));
            LinearLayout three = row(this);
            three.setGravity(Gravity.CENTER);
            int n = 0;
            for (Apps.AppInfo x : Apps.ordered(this)) if (Apps.styleFor(x.name) != null && n < 3)
                three.addView(appIcon(this, x, 58, first), at(58, 58, n++ == 0 ? 0 : 10, 0));
            icons.addView(pick(three, 100, first ? "Style VW" : "D'origine", 0, prefs.getBoolean("vw_icons", true) == first,
                    () -> set(prefs.edit().putBoolean("vw_icons", first))), share(-2, first ? 0 : 14));
        }
        a.addView(hours, at(-1, -2, 0, 12));
        b.addView(icons, at(-1, -2, 0, 12));
        r.addView(a, share(-2, 0));
        r.addView(b, share(-2, 22));
        page.addView(r, at(-1, -2, 0, 16));
        LinearLayout end = row(this);
        View write = button(R.drawable.ms_edit, "Modifier", false);
        write.setOnClickListener(v -> ask("Titre au-dessus de la voiture", "car_title", "Welcome Amine"));
        end.addView(write, lp(-2, 58));
        end.addView(gap(this, 18));
        end.addView(knob(prefs.getBoolean("car_title_on", true)));
        page.addView(line(R.drawable.ms_directions_car_f, "Titre au-dessus de la voiture", "« " + prefs.getString("car_title", "Welcome Amine") + " »", end, () -> flip("car_title_on")), at(-1, 96, 0, 24));
        boolean dim = prefs.getBoolean("night_dim", true);
        page.addView(line(R.drawable.ms_lightbulb_f, "Assombrir avec les phares", "Phares allumés : accueil moins lumineux", knob(dim), () -> flip("night_dim")), at(-1, 96, 0, 14));
        if (!dim) return;
        LinearLayout levels = row(this);
        int now = prefs.getInt("night_level", 35);
        Object[][] steps = {{"Faible", 20}, {"Moyenne", 35}, {"Forte", 55}};
        for (Object[] s : steps) {
            View x = button(0, (String) s[0], now == (int) s[1]);
            x.setOnClickListener(v -> set(prefs.edit().putInt("night_level", (int) s[1])));
            levels.addView(x, at(-2, 58, 12, 0));
        }
        page.addView(line(R.drawable.ms_sunny_f, "Luminosité phares allumés", null, levels, null), at(-1, 96, 0, 14));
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
        f.addView(preview(Preview.HOME, light, ground()), new FrameLayout.LayoutParams(px(720), px(405)));
        for (Object[] z : Preview.BAR) f.addView(zone((String) z[0], "Icône de la barre", 9, 2.5f), spot((int) z[1] - 35, (int) z[2] - 36, 70, 72, k));
        String[] names = {"Appli GPS", "Appli de la tuile Météo", "Appli de la tuile Boussole", "Appli de musique"};
        for (int i = 0; i < 4; i++) {
            Object[] z = Preview.TILES[i];
            f.addView(zone((String) z[0], names[i], 14, 3.5f), spot((int) z[1], (int) z[2], (int) z[3] - (int) z[1], (int) z[4] - (int) z[2], k));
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
        page.addView(lines(say("La tuile Musique n'affiche que les quatre sons choisis à droite.\nSur l'accueil, un appui long sur une tuile permet aussi d'y mettre un widget Android.", 20, 600, ink)), at(-1, -2, 0, 18));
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
            r.addView(pick(preview(in ? Preview.HOME : Preview.MAP, light, ground()), tile ? 236 : 234, in ? "Dans la tuile" : "En plein écran", 0, tile == in,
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
        r.addView(say("Touchez une appli pour la masquer", 22, 700, ink), new LinearLayout.LayoutParams(0, -2, 1));
        View az = button(0, "Trier de A à Z", false), back = button(R.drawable.ms_restart_alt, "Menu d'origine", false);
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
        r.addView(az, lp(-2, 58));
        r.addView(back, at(-2, 58, 14, 0));
        page.addView(r, at(-1, -2, 0, 14));
        Set<String> hidden = Apps.hidden(this);
        ScrollView sv = new ScrollView(this);
        sv.addView(grid(sorted(), 5, (a, cell) -> {
            cell.setBackground(frame(false));
            View i = app(a, 76);
            cell.addView(i, lp(76, 76));
            TextView t = say(a.label, 19, 700, ink);
            t.setGravity(Gravity.CENTER);
            cell.addView(t, at(-1, -2, 0, 10));
            Index show = off -> {
                i.setAlpha(off == 1 ? .25f : 1);
                t.setText(off == 1 ? "Masquée" : a.label);
                t.setTextColor(off == 1 ? warn : ink);
                cell.setContentDescription(a.label + (off == 1 ? ", masquée" : ""));
            };
            show.on(hidden.contains(a.key()) ? 1 : 0);
            press(cell, 18);
            cell.setOnClickListener(v -> {   // in place: the list does not jump
                boolean hide = !Apps.hidden(this).contains(a.key());
                Apps.setHidden(this, a.key(), hide);
                prefs.edit().putBoolean("dirty", true).apply();
                show.on(hide ? 1 : 0);
            });
        }, 148));
        sv.setPadding(0, 0, 0, px(16));
        sv.setClipToPadding(false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1);
        p.topMargin = px(16);
        page.addView(sv, p);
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
            Grant g = new Grant(R.drawable.ms_directions_car_f, "Contact coupé", prefs.getBoolean("sleep_seen", false),
                    HomeService.running ? "Cochez VW Launcher dans la liste" : "Ouvrez « " + line + " », cochez VW Launcher",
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
        head(PAGES[5], null);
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
        two(line(R.drawable.ms_settings_f, "Réglages Android", "Ceux de l'écran", more(), () -> open(new Intent(Settings.ACTION_SETTINGS))),
                line(R.drawable.ms_home_f, "Autre launcher", "Revenir à celui d'origine", more(), () -> { if (!open(new Intent(Settings.ACTION_HOME_SETTINGS))) open(new Intent(Settings.ACTION_SETTINGS)); }));
        two(line(R.drawable.ms_speed_f, "Infos voiture", "Page d'essai, en direct", more(), () -> { carPage = true; refresh(); arrive(); }),
                line(R.drawable.ms_car_repair_f, "Diagnostic", "À prendre en photo", more(), this::report));
        two(line(R.drawable.ms_restart_alt, "Tout remettre à zéro", "Demande confirmation", more(), () -> new Dlg(this, "Tout remettre à zéro ?")
                        .message("Raccourcis, applis choisies, adresses, couleurs et noms seront effacés.")
                        .key("Annuler", null).redKey("Remettre à zéro", this::reset).show()), atStart());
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
                .corner(0, "Effacer la mémoire GPS", () -> {
                    prefs.edit().remove("nav_task").remove("nav_tasks").remove("nav_window_failed").remove("nav_fails").remove("tw_opening").remove("tw_crashes").remove(CarLink.MARK).putBoolean("dirty", true).apply();
                    MainActivity.forget();
                    toast(this, "Mémoire effacée. Fermez aussi le GPS une fois dans les applis récentes.");
                })
                .corner(0, "Fermer", null).show();
    }
}