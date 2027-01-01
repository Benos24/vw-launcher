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

import static ma.passat.mib.Ui.*;

/**
 * Launcher settings, for somebody who has never seen them: six subjects on the left, a short list for each, one question at a time behind each line.
 * What changes the look or the menu waits for « Valider », always in the same band at the bottom. Follows the day / night mode.
 */
public class SettingsActivity extends Activity {
    private static final String[] PAGES = {"Apparence", "Accueil", "Applis", "GPS", "Autorisations", "Système"};
    static final int LOOKS = 0, HOME = 1, APPS = 2, GPS = 3, RIGHTS = 4, SYSTEM = 5;
    private static final int[] PAGE_ICONS = {R.drawable.ms_palette_f, R.drawable.ms_home_f, R.drawable.ms_apps_f, R.drawable.ms_navigation_f, R.drawable.ms_verified_user_f, R.drawable.ms_settings_f};
    private static final int CYAN = 0xFF2ED0EE;
    private static final int[] ACCENTS = {CYAN, 0xFF3E7BFF, 0xFF19C2B0, 0xFF3DDC84, 0xFFFF8A1E, 0xFFFF3048, 0xFFB07CFF, 0xFFE8E8EA, 0xFFFFC62E, 0xFFFF5FA8};
    private static final String[] ACCENT_NAMES = {"Cyan", "Bleu", "Turquoise", "Vert", "Orange", "Rouge", "Violet", "Blanc", "Jaune", "Rose"};

    private SharedPreferences prefs;
    private FrameLayout root;
    private LinearLayout page, band;
    private View chooser;           // list of apps lying over the page
    private int section, sub, apps, places;   // subject, page opened from its list (0 = the list), tab of Applis, of Accueil
    private Car car;               // while the car data page (in Système) is shown
    private CarLink link;          // the same, through TWUtil
    private boolean carPage, light, bootPage;   // bootPage: BootFiles
    private int bg, rail, ink, soft, card, edge, track, ok, warn, acc, onAcc;

    @SuppressWarnings("unchecked") @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Apps.prefs(this);
        Ui.init(this);
        if (b != null) { section = b.getInt("section"); sub = b.getInt("sub"); apps = b.getInt("apps"); places = b.getInt("places"); order = b.getStringArrayList("order"); shown = b.getInt("shown"); window = b.getInt("window"); draft = (java.util.HashMap<String, Object>) b.getSerializable("draft"); carPage = b.getBoolean("car"); }
        else section = Math.max(0, Math.min(PAGES.length - 1, getIntent().getIntExtra("section", 0)));
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("section", section);
        b.putInt("sub", sub);
        b.putInt("apps", apps);
        b.putInt("places", places);
        b.putStringArrayList("order", order);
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
        else if (below()) up();
        else leave(super::onBackPressed);
    }

    private boolean below() { return carPage || bootPage || sub > 0; }

    /** From a page to the list it was opened from. */
    private void up() {
        if (carPage || bootPage) carPage = bootPage = false; else sub = 0;
        refresh();
        arrive();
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
        LinearLayout back = railRow(R.drawable.ms_close, "Fermer", false);
        back.setOnClickListener(v -> leave(this::finish));
        menu.addView(back, lp(-1, 64));
        boolean todo = false;
        for (Grant g : grants()) todo |= !g.ok;
        for (int i = 0; i < PAGES.length; i++) {
            final int s = i;
            FrameLayout f = new FrameLayout(this);
            LinearLayout it = railRow(PAGE_ICONS[i], PAGES[i], i == section);
            it.setOnClickListener(v -> leave(() -> { section = s; sub = 0; carPage = bootPage = false; build(); arrive(); }));
            f.addView(it, new FrameLayout.LayoutParams(-1, -1));
            if (i == RIGHTS && todo) {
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
        r.addView(menu, lp(244, -1));
        View line = new View(this);
        line.setBackgroundColor(edge);
        r.addView(line, new LinearLayout.LayoutParams(Math.max(1, px(1)), -1));
        page = col(this);
        LinearLayout right = col(this);
        right.setPadding(px(25), px(16), px(24), 0);
        right.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        band = row(this);
        band.setPadding(px(22), 0, px(10), 0);
        LinearLayout.LayoutParams bp = at(-1, 80, 0, 8);
        bp.bottomMargin = px(12);
        right.addView(band, bp);
        r.addView(right, new LinearLayout.LayoutParams(0, -1, 1));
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
        TextView t = say(name, 19.5f, on ? 700 : 600, on ? onAcc : ink);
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
        arrange = null;
        closeCar();
        switch (section) {
            case LOOKS: looks(); break;
            case HOME: home(); break;
            case APPS: applications(); break;
            case GPS: navigation(); break;
            case RIGHTS: permissions(); break;
            default: if (carPage) carData(); else if (bootPage) bootFiles(); else system();
        }
        band();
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
        if (below()) {
            FrameLayout b = new FrameLayout(this);
            b.setBackground(circle(card, edge, 2));
            b.addView(icon(this, R.drawable.ms_arrow_back, ink, 34), new FrameLayout.LayoutParams(px(34), px(34), Gravity.CENTER));
            pressRound(b);
            b.setContentDescription("Retour");
            b.setOnClickListener(v -> up());
            h.addView(b, lp(56, 56));
            h.addView(gap(this, 18));
        }
        h.addView(say(title, 32, 800, ink), new LinearLayout.LayoutParams(0, -2, 1));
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
        p.title = yes("car_title_on", true) ? str("car_title", Ui.TITLE).trim() : "";
        return p;
    }

    /** Lines of one subject in one single box, a thin rule between them. */
    private View group(float h, List<View> l) {
        LinearLayout g = col(this);
        g.setBackground(box(card, 20, edge, 2));
        g.setClipToOutline(true);
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) { View rule = new View(this); rule.setBackgroundColor(edge); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, px(1.5f))); p.leftMargin = px(76); g.addView(rule, p); }
            g.addView(l.get(i), lp(-1, h));
        }
        return g;
    }

    private LinearLayout line(int icon, String title, String help, View right, Runnable r) {
        LinearLayout l = item(icon, title, help, right, r);
        l.setBackground(frame(false));
        return l;
    }

    /** One line: picture, title, one short sentence, and what is on the right. */
    private LinearLayout item(int icon, String title, String help, View right, Runnable r) {
        LinearLayout l = row(this);
        l.setPadding(px(20), 0, px(20), 0);
        l.addView(icon(this, icon, acc, 38));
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

    // ---------------------------------------------------------------- appearance

    // Everything chosen here is a draft, seen at once on the picture, and only applied to the launcher by « Valider » in the band at the bottom.
    private java.util.HashMap<String, Object> draft = new java.util.HashMap<>();
    private java.util.ArrayList<String> order;    // menu of the apps being arranged, keys; null = as saved
    private int shown = Preview.HOME, window = Popup.CLIMATE;   // what the picture shows

    private Object now(String key, Object def) { Object o = draft.get(key); if (o == null) o = prefs.getAll().get(key); return o != null && o.getClass() == def.getClass() ? o : def; }
    private int num(String key, int def) { return (Integer) now(key, def); }
    private boolean yes(String key, boolean def) { return (Boolean) now(key, def); }
    private String str(String key, String def) { return (String) now(key, def); }

    private void put(String key, Object v, Object def) {
        Object was = prefs.getAll().get(key);
        if (v.equals(was == null ? def : was)) draft.remove(key); else draft.put(key, v);
    }

    private boolean clean() { return draft.isEmpty() && order == null; }

    private void apply() {
        SharedPreferences.Editor e = prefs.edit().putBoolean("dirty", true);
        boolean windows = false;
        for (java.util.Map.Entry<String, Object> x : draft.entrySet()) {
            Object v = x.getValue();
            if (v instanceof Boolean) e.putBoolean(x.getKey(), (Boolean) v); else if (v instanceof String) e.putString(x.getKey(), (String) v); else e.putInt(x.getKey(), (Integer) v);
            for (int w = 0; w < 4; w++) windows |= x.getKey().equals(Popups.key(w));
        }
        if (order != null) {
            java.util.HashSet<String> away = new java.util.HashSet<>();
            for (Apps.AppInfo a : every()) if (!order.contains(a.key())) away.add(a.key());
            e.putStringSet("hidden", away).putString("order", String.join(";", order) + ";");
        }
        e.apply();
        draft.clear();
        order = null;
        String advice = windows ? unitAdvice() : "";
        if (advice.startsWith("À")) new Dlg(this, "Fenêtres d'origine du TS10").message(advice + ".\nCe réglage est celui de l'écran, pas du launcher.").key("Plus tard", null).mainKey("Ouvrir", this::unitCar).show();
    }

    private void drop() { draft.clear(); order = null; }

    /** Leaves for another page: choices not yet applied are not lost without a word. */
    private void leave(Runnable go) {
        if (clean()) { go.run(); return; }
        new Dlg(this, "Valider vos choix ?").message("Vos changements ne sont pas encore appliqués.")
                .key("Abandonner", () -> { drop(); go.run(); }).mainKey("Valider", () -> { apply(); go.run(); }).show();
    }

    /** The band at the bottom: always the same place, only there when something waits to be applied. */
    private void band() {
        boolean room = section == LOOKS || section == APPS && apps == 0;
        band.removeAllViews();
        band.setVisibility(!room ? View.GONE : clean() ? section == APPS ? View.GONE : View.INVISIBLE : View.VISIBLE);   // the list of apps takes the place meanwhile
        if (!room || clean()) return;
        band.setBackground(box(card, 20, acc, 3));
        band.addView(say("Vos changements ne sont pas encore appliqués", 20, 700, ink), new LinearLayout.LayoutParams(0, -2, 1));
        View no = button(0, "Annuler", false), go = button(R.drawable.ms_check, "Valider", true);
        no.setOnClickListener(v -> { drop(); refresh(); });
        go.setOnClickListener(v -> { if (clean()) return; apply(); build(); Ui.toast(this, "C'est appliqué"); });
        band.addView(no, lp(150, 60));
        band.addView(go, at(220, 60, 12, 0));
    }

    /** The look the launcher was designed with. The day / night choice and the windows are left as they are. */
    private static final Object[][] ORIGINAL = {{"accent", CYAN}, {"bg_black", false}, {"ground", Paper.FIRST}, {"mini_style", 0}, {"mini_on", true}, {"apps_left", false}, {"foot_metal", true}, {"top_info", 0}, {"tile_look", Ui.NEON}, {"media_own", false}, {"media_top", false}, {"bye", Goodbye.TILES},
            {"mon_style", Monitor.PLAIN}, {"mon_tile", Monitor.NEON}, {"mon_dial", Dials.METAL}, {"car_page", 0}};

    private static final String[] LOOK_NAMES = {"Couleurs", "Barres", "Heure et message", "Tuiles de l'accueil", "Page voiture", "Performance", "Fenêtres d'alerte", "Écran « Au revoir »"};
    private static final int[] LOOK_ICONS = {R.drawable.ms_palette_f, R.drawable.ms_view_carousel_f, R.drawable.mo_clock, R.drawable.ms_widgets_f, R.drawable.mib_car, R.drawable.mo_perf, R.drawable.ms_car_gear_f, R.drawable.ms_power_settings_new_f};
    private static final int[] FIRST_SEEN = {Preview.HOME, Preview.CAR, Preview.HOME, Preview.HOME, Preview.DRIVING, Preview.GAUGES, 0, Preview.BYE};
    private static final int[] SHOWN = {Preview.HOME, Preview.CAR, Preview.DRIVING, Preview.GAUGES}, WHAT = {Popup.CLIMATE, Popup.SENSORS, Popup.DOORS, Popup.VOLUME};
    private static final int WIDE = 580;           // of the picture

    private void looks() {
        if (sub > 0) { look(sub - 1); return; }
        View def = button(R.drawable.ms_restart_alt, "Thème par défaut", false);
        def.setOnClickListener(v -> {
            for (Object[] o : ORIGINAL) put((String) o[0], o[1], o[1]);
            if (draft.isEmpty()) Ui.toast(this, "C'est déjà le thème par défaut");
            refresh();
        });
        def.setLayoutParams(lp(-2, 54));
        head(PAGES[LOOKS], def);
        LinearLayout r = row(this), both = col(this);
        r.setGravity(Gravity.TOP);
        List<View> l = new ArrayList<>();
        for (int i = 0; i < LOOK_NAMES.length; i++) {
            final int n = i;
            l.add(item(LOOK_ICONS[i], LOOK_NAMES[i], null, more(), () -> { sub = n + 1; shown = FIRST_SEEN[n]; refresh(); arrive(); }));
        }
        r.addView(group(62.5f, l), share(-2, 0));
        for (int w : new int[]{Preview.HOME, Preview.CAR}) {
            FrameLayout f = framed(preview(w, yes("day", false)), 450);
            both.addView(f, at(458, 450 * 9 / 16f + 8, 0, w == Preview.HOME ? 0 : 12));
        }
        r.addView(both, at(458, -2, 22, 0));
        page.addView(r, at(-1, -2, 0, 12));
    }

    private FrameLayout framed(View v, float w) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(frame(false));
        f.setPadding(px(4), px(4), px(4), px(4));
        f.addView(v, new FrameLayout.LayoutParams(px(w), px(w * 9 / 16)));
        return f;
    }

    /** One subject: the picture, the main choice on its right, the small ones under it. Never more than four questions. */
    private void look(int n) {
        head(LOOK_NAMES[n], null);
        LinearLayout r = row(this), left = col(this), main = col(this);
        r.setGravity(Gravity.TOP);
        left.addView(framed(n == 6 ? windowShown() : pageShown(), WIDE), lp(WIDE + 8, WIDE * 9 / 16f + 8));
        if (n == 0) {
            colours(left);
            LinearLayout l = option(left, null);
            String[] names = {"Tuiles", "Voiture", "Conduite", "Performance"};
            for (int i = 0; i < 4; i++) { final int s = SHOWN[i]; add(l, names[i], shown == s, () -> { shown = s; refresh(); }); }
            stack(main, "Mode", "day", false, new Object[]{false, true}, "Sombre", "Clair");
            String[] grounds = {"Studio", "Anthracite", "Teinté", "Noir en mode sombre"};   // three greys, or plain black at night: two preferences
            int on = yes("bg_black", false) ? 3 : Paper.known(num("ground", Paper.FIRST));
            title(main, "Fond");
            for (int i = 0; i < 4; i++) {
                final int g = i;
                big(main, grounds[i], g == on, () -> { put("bg_black", g == 3, false); if (g < 3) put("ground", g, Paper.FIRST); refresh(); });
            }
        } else if (n == 1) {
            boolean on = yes("mini_on", true);
            int style = Math.min(2, num("mini_style", 0));
            String[] looks = {"Intégré", "Carte", "Bandeau", "Masqué"};
            title(main, "Lecteur de musique");
            for (int i = 0; i < 4; i++) {
                final int s = i;
                big(main, looks[i], i == 3 ? !on : on && style == i, () -> { put("mini_on", s < 3, true); if (s < 3) put("mini_style", s, 0); shown = Preview.CAR; refresh(); });
            }
            choice(left, "Applis du haut", "apps_left", false, new Object[]{true, false}, "À gauche", "À droite");
            choice(left, "Applis du bas", "foot_metal", true, new Object[]{true, false}, "En gris", "En couleur");
        } else if (n == 2) {
            stack(main, "À côté de l'heure", "top_info", 0, new Object[]{0, 1, 2, 3}, "Rien", "Date", "Température", "Date et température");
            choice(left, "Format", "h24", true, new Object[]{true, false}, "24 heures", "12 heures");
            LinearLayout l = option(left, "Message");
            boolean on = yes("car_title_on", true);
            add(l, "Affiché", on, () -> { put("car_title_on", true, true); shown = Preview.CAR; refresh(); });
            add(l, "Masqué", !on, () -> { put("car_title_on", false, true); shown = Preview.CAR; refresh(); });
            if (on) add(l, "Modifier", false, this::message);
        } else if (n == 3) {
            stack(main, "Style", "tile_look", Ui.NEON, new Object[]{Ui.NEON, Ui.RAISED, LIKE_BAR, TWO_LINES, OUTLINE, BEVEL}, "Néon", "Relief", "Comme les barres", "Deux lignes", "Contour fin", "Biseau");
            choice(left, "Tuile musique", "media_top", false, new Object[]{true, false}, "En haut", "En bas");
            choice(left, "Sa couleur", "media_own", false, new Object[]{false, true}, "Celle du thème", "Celle de la source");
        } else if (n == 4) {
            stack(main, "Conduite, État, Infos", "car_page", 0, new Object[]{0, 1}, "Voiture en 3D", "Tuiles");
            if (num("car_page", 0) == 1) tiles(main, left);
        } else if (n == 5) {
            stack(main, "Jauges", "mon_dial", Dials.METAL, new Object[]{0, 1}, "Relief", "Sport");
            tiles(main, left);
        } else if (n == 6) {
            LinearLayout l = option(left, null);
            String[] names = {"Climatisation", "Radar", "Portes", "Volume"};
            for (int i = 0; i < 4; i++) { final int w = WHAT[i]; add(l, names[i], window == w, () -> { window = w; refresh(); }); }
            String[][] kinds = {{"Planche de bord", "Bandeau en bas", "Celle du TS10"}, {"Avec texte", "Sans texte", "Petite fenêtre", "Celle du TS10"}, {"En grand", "Petite fenêtre", "Celle du TS10"}, {"Cadran", "Celle du TS10"}};
            Object[][] values = {{0, 1, Popup.OFF}, {Popup.BIG, Popup.BARE, Popup.SMALL, Popup.OFF}, {0, 1, Popup.OFF}, {0, Popup.OFF}};
            for (int i = 0; i < 4; i++) if (window == WHAT[i]) stack(main, names[i], Popups.key(window), Popup.BIG, values[i], kinds[i]);
            if (window != Popup.VOLUME) choice(left, "Images", Popup.LOOK, 0, new Object[]{0, 1}, "En 3D", "Dessinées");
        } else stack(main, "À la coupure du contact", "bye", Goodbye.TILES, new Object[]{Goodbye.TILES, Goodbye.CENTRED, Goodbye.OFF}, "Avec l'état de la voiture", "Message seul", "Rien");
        r.addView(left, lp(WIDE + 8, -2));
        r.addView(main, share(-2, 26));
        page.addView(r, at(-1, -2, 0, 12));
    }

    /** The tiles of the drawn pages: Performance, and Conduite / État without the 3D car. */
    private void tiles(LinearLayout main, LinearLayout left) {
        stack(main, "Style des tuiles", "mon_tile", Monitor.NEON, new Object[]{Monitor.NEON, Monitor.GLASS, Monitor.RELIEF, Monitor.BEVEL}, "Néon", "Verre", "Relief", "Biseau");
        choice(left, "Couleurs", "mon_style", Monitor.PLAIN, new Object[]{Monitor.PLAIN, Monitor.COLOURS}, "Assorties", "Variées");
    }

    private void message() {
        Dlg d = new Dlg(this, "Message au-dessus de la voiture");
        d.field(str("car_title", Ui.TITLE), "", android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                .key("Annuler", null).mainKey("OK", () -> { put("car_title", d.typed(), Ui.TITLE); shown = Preview.CAR; refresh(); }).show();
    }

    private void title(LinearLayout to, String s) { to.addView(say(s, 20, 700, ink), at(-2, -2, 2, to.getChildCount() == 0 ? 2 : 20)); }

    /** One answer of the main choice, on its own line. */
    private void big(LinearLayout to, String name, boolean on, Runnable r) {
        LinearLayout l = row(this);
        l.setPadding(px(20), 0, px(16), 0);
        l.setBackground(on ? box(acc, 14, 0, 0) : box(card, 14, edge, 2));
        l.addView(say(name, 19, on ? 800 : 600, on ? onAcc : ink), new LinearLayout.LayoutParams(0, -2, 1));
        if (on) l.addView(icon(this, R.drawable.ms_check, onAcc, 28));
        l.setContentDescription(name);
        press(l, 14);
        l.setOnClickListener(v -> r.run());
        to.addView(l, at(-1, 56, 0, 9));
    }

    private void stack(LinearLayout to, String label, String key, Object def, Object[] values, String... names) {
        title(to, label);
        for (int i = 0; i < values.length; i++) { final Object v = values[i]; big(to, names[i], v.equals(now(key, def)), () -> pick(key, v, def)); }
    }

    /** A small choice under the picture: label on the left, null for none, answers beside it. */
    private LinearLayout option(LinearLayout to, String label) {
        LinearLayout l = row(this);
        l.addView(say(label == null ? "" : label, 19, 700, ink), lp(label == null ? 0 : 156, -2));
        to.addView(l, at(-1, 54, 0, to.getChildCount() == 1 ? 18 : 12));
        return l;
    }

    private void add(LinearLayout l, String name, boolean on, Runnable r) {
        TextView t = say(name, l.getChildCount() < 4 && name.length() < 12 ? 18 : 17, on ? 800 : 600, on ? onAcc : ink);
        t.setGravity(Gravity.CENTER);
        t.setBackground(on ? box(acc, 14, 0, 0) : box(card, 14, edge, 2));
        t.setContentDescription(name);
        press(t, 14);
        t.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, px(54), name.length() > 10 ? 1.25f : 1);
        p.leftMargin = px(l.getChildCount() == 1 ? 0 : 8);
        l.addView(t, p);
    }

    private void choice(LinearLayout to, String label, String key, Object def, Object[] values, String... names) {
        LinearLayout l = option(to, label);
        for (int i = 0; i < values.length; i++) { final Object v = values[i]; add(l, names[i], v.equals(now(key, def)), () -> pick(key, v, def)); }
    }

    private void pick(String key, Object v, Object def) {
        put(key, v, def);
        if (key.equals("top_info") || key.equals("h24")) shown = Preview.HOME;   // the picture goes to a page where the choice is seen
        refresh();
        if ((key.equals("car_page") || key.equals(Popup.LOOK)) && v.equals(0) && !Pack.installed(this)) Ui.toast(this, "Les images 3D ne sont pas installées");
    }

    private void colours(LinearLayout to) {
        LinearLayout l = row(this);
        int now = num("accent", CYAN);
        for (int i = 0; i < ACCENTS.length; i++) {
            final int a = ACCENTS[i];
            FrameLayout f = new FrameLayout(this), d = new FrameLayout(this);
            if (now == a) f.setBackground(circle(0, ink, 4));
            d.setBackground(light && a == 0xFFE8E8EA ? circle(a, soft, 2) : circle(a, 0, 0));   // white on the pale page of the day: it needs an edge
            if (now == a) d.addView(icon(this, R.drawable.ms_check, 0xFF000000, 28), new FrameLayout.LayoutParams(px(28), px(28), Gravity.CENTER));
            f.addView(d, new FrameLayout.LayoutParams(px(42), px(42), Gravity.CENTER));
            f.setContentDescription(ACCENT_NAMES[i]);
            f.setOnClickListener(v -> { put("accent", a, CYAN); refresh(); });
            FrameLayout place = new FrameLayout(this);
            place.addView(f, new FrameLayout.LayoutParams(px(56), px(56), Gravity.CENTER));
            l.addView(place, share(56, 0));
        }
        to.addView(l, at(-1, 56, 0, 18));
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
                TextView t = lines(say("Rien à la coupure du contact", 24, 700, day ? Ui.DARK : Ui.WHITE));
                t.setGravity(Gravity.CENTER);
                f.addView(t, new FrameLayout.LayoutParams(-1, -1));
                return f;
            }
            b = new Goodbye(this, null, l, true);
        }
        else if (shown == Preview.DRIVING) { Monitor m = num("car_page", 0) == 0 && Cockpit.film(this) != null ? Cockpit.example(this) : new Monitor(this, null); m.shownTab = Monitor.DRIVING; b = m; }
        else { Performance p = new Performance(this, null); p.look = num("mon_dial", Dials.METAL); b = p; }
        b.tile = num("mon_tile", Monitor.NEON);
        b.style = num("mon_style", Monitor.PLAIN);
        b.byDay = day;
        b.accent = shade(day);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, shown == Preview.BYE ? -1 : -2);
        if (shown != Preview.BYE) p.topMargin = px(85f * WIDE / 1280);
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
        p.look = num(Popup.LOOK, 0);
        boolean day = yes("day", false);
        p.byDay = day;
        p.accent = shade(day);
        p.level = 14;
        p.sound = "Musique";
        p.logo = getDrawable(R.drawable.ms_music_note_f).mutate();
        p.logoTint = Ui.INK;
        android.graphics.drawable.Drawable under = new Paper(px(WIDE), px(WIDE * 9 / 16f), 0, shade(day), day, Paper.known(num("ground", Paper.FIRST)));
        p.setBackground(under);
        return p;
    }

    // ---------------------------------------------------------------- home

    private static final String[][] SOUNDS = {{"radio", "Radio"}, {"media", "Musique"}, {"bt", "Bluetooth"}, {"carplay", "CarPlay"}};

    private void home() {
        head(PAGES[HOME], tabs(places, i -> places = i, "Emplacements", "Musique et radio"));
        if (places == 1) {
            intro("Quelle appli ouvrir pour chaque source ?");
            List<View> l = new ArrayList<>();
            for (String[] x : SOUNDS) {
                Apps.AppInfo a = Apps.slot(this, x[0]);
                LinearLayout end = row(this);
                end.addView(say(a == null ? "Aucune appli" : a.label, 20, 600, soft));
                end.addView(app(a, 60), at(60, 60, 18, 0));
                end.addView(more(), at(36, 36, 10, 0));
                l.add(item(x[0].equals("radio") ? R.drawable.ms_radio_f : x[0].equals("media") ? R.drawable.ms_music_note_f : x[0].equals("bt") ? R.drawable.ms_bluetooth : R.drawable.mo_phone, x[1], null, end, () -> chooseFor(x[0], "Appli " + x[1])));
            }
            page.addView(group(96, l), at(-1, -2, 0, 16));
            return;
        }
        intro("Touchez un emplacement pour choisir son appli");
        float w = 930, k = w / 1280;
        FrameLayout f = framed(preview(Preview.HOME, light), w);
        for (Object[] z : Preview.bar(prefs.getBoolean("apps_left", false))) f.addView(zone((String) z[0], "Icône de la barre", 11, 3), spot((int) z[1] - 35, (int) z[2] - 36, 70, 72, k));
        String[] names = {"Appli GPS", "Appli de la tuile Météo", "Appli de la tuile Boussole", "Appli de musique"};
        for (int i = 0; i < 4; i++) {
            Object[] z = Preview.TILES[i];
            f.addView(zone((String) z[0], names[i], 14, 3.5f), spot((int) z[1], (int) z[2] + Preview.shift((String) z[0], prefs.getBoolean("media_top", false)), (int) z[3] - (int) z[1], (int) z[4] - (int) z[2], k));
        }
        LinearLayout.LayoutParams p = at(w + 8, w * 9 / 16 + 8, 0, 14);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(f, p);
    }

    private void intro(String s) { page.addView(say(s, 21, 600, ink), at(-1, -2, 0, 8)); }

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

    // ---------------------------------------------------------------- navigation

    private void navigation() {
        head(PAGES[GPS], null);
        boolean tile = prefs.getBoolean("nav_window", true) && !prefs.getBoolean("nav_window_failed", false);
        LinearLayout r = row(this);
        for (int i = 0; i < 2; i++) {
            final boolean in = i == 0;
            r.addView(pick(preview(in ? Preview.HOME : Preview.MAP, light), 262, in ? "Dans une tuile de l'accueil" : "En plein écran", 0, tile == in,
                    () -> set(prefs.edit().putBoolean("nav_window", in).remove("nav_window_failed"))), share(-2, i * 18));
        }
        page.addView(r, at(-1, -2, 0, 10));
        Apps.AppInfo now = Apps.slot(this, "nav");
        LinearLayout end = row(this);
        end.addView(say(now == null ? "Aucune" : now.label, 20, 600, soft));
        end.addView(app(now, 50), at(50, 50, 16, 0));
        end.addView(more(), at(36, 36, 10, 0));
        List<View> l = new ArrayList<>();
        l.add(item(R.drawable.ms_navigation_f, "Appli GPS", null, end, () -> chooseFor("nav", "Appli GPS")));
        l.add(item(R.drawable.ms_dark_mode_f, "Suivre le mode clair / sombre", "Dans Waze : « Identique aux réglages du téléphone »", knob(prefs.getBoolean("gps_night", true)), () -> flip("gps_night")));
        if (!tile) for (String[] x : new String[][]{{"home", "Domicile"}, {"work", "Travail"}}) {   // the two address buttons are on the drawn map: the real one covers their place
            String at = prefs.getString("addr_" + x[0], "");
            l.add(item(x[0].equals("home") ? R.drawable.ms_home_f : R.drawable.ms_work_f, x[1], at.isEmpty() ? "Ajouter une adresse" : at, more(), () -> ask("Adresse " + x[1], "addr_" + x[0], "")));
        }
        page.addView(group(tile ? 88 : 66, l), at(-1, -2, 0, 18));
    }

    // ---------------------------------------------------------------- apps

    private List<Apps.AppInfo> every() {
        List<Apps.AppInfo> l = new ArrayList<>(Apps.all(this));
        l.addAll(Apps.mine(this));
        return l;
    }

    /** The menu as it will be: the draft, else as saved. */
    private List<Apps.AppInfo> menu() {
        if (order == null) return Apps.ordered(this);
        List<Apps.AppInfo> l = new ArrayList<>(), all = every();
        for (String k : order) for (Apps.AppInfo a : all) if (a.key().equals(k)) { l.add(a); break; }
        return l;
    }

    private void draftMenu(List<Apps.AppInfo> l) {
        order = new java.util.ArrayList<>();
        for (Apps.AppInfo a : l) order.add(a.key());
        java.util.ArrayList<String> saved = new java.util.ArrayList<>();
        for (Apps.AppInfo a : Apps.ordered(this)) saved.add(a.key());
        if (order.equals(saved)) order = null;
        band();
    }

    private void applications() {
        head(PAGES[APPS], tabs(apps, i -> apps = i, "Menu des applis", "Volant"));
        if (apps == 1) { wheel(); return; }
        List<Apps.AppInfo> seen = menu(), away = every();
        java.util.HashSet<String> keys = new java.util.HashSet<>();
        for (Apps.AppInfo a : seen) keys.add(a.key());
        away.removeIf(a -> keys.contains(a.key()));
        Collections.sort(away, (x, y) -> x.label.compareToIgnoreCase(y.label));
        LinearLayout r = row(this);
        r.addView(say("Maintenez une appli, puis déplacez-la", 21, 600, ink), new LinearLayout.LayoutParams(0, -2, 1));
        if (!away.isEmpty()) {
            View out = button(R.drawable.ms_visibility_off_f, "Masquées (" + away.size() + ")", false);
            out.setOnClickListener(v -> hiddenApps(away));
            r.addView(out, lp(-2, 54));
        }
        View sort = button(0, "Ranger", false);
        sort.setOnClickListener(v -> new Dlg(this, "Ranger le menu")
                .card(R.drawable.ms_arrow_downward, "De A à Z", null, () -> {
                    List<Apps.AppInfo> l = menu();
                    Collections.sort(l, (x, y) -> x.label.compareToIgnoreCase(y.label));
                    draftMenu(l);
                    refresh();
                })
                .card(R.drawable.ms_restart_alt, "Menu d'origine", "Ordre, noms, applis masquées", this::firstMenu).show());
        r.addView(sort, at(-2, 54, 12, 0));
        page.addView(r, at(-1, 54, 0, 6));
        Arrange g = new Arrange(this, seen, new Arrange.Host() {
            @Override public View cell(Apps.AppInfo a) {
                LinearLayout c = col(SettingsActivity.this);
                c.setGravity(Gravity.CENTER);
                c.addView(app(a, 84), lp(84, 84));
                TextView t = say(a.label, 18, 700, ink);
                t.setGravity(Gravity.CENTER);
                c.addView(t, at(-1, -2, 0, 9));
                c.setPadding(px(6), 0, px(6), 0);
                return c;
            }
            @Override public TextView title(String s) { return say(s, 18, 700, soft); }
            @Override public void tap(Apps.AppInfo a) { appMenu(a); }
            @Override public void moved(List<Apps.AppInfo> l) { draftMenu(l); }
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1);
        p.topMargin = px(8);
        page.addView(g, p);
        arrange = g;
        int y = scrolled;
        scrolled = 0;
        if (y > 0) g.post(() -> g.scrollTo(0, y));
    }

    private Arrange arrange;
    private int scrolled;   // place in the list, kept when it is made again

    private void stay() { scrolled = arrange == null ? 0 : arrange.getScrollY(); refresh(); }

    private void appMenu(Apps.AppInfo a) {
        Dlg d = new Dlg(this, a.label).card(R.drawable.ms_edit_f, "Renommer", null, () -> rename(a));
        if (Apps.canHide(this, a)) d.card(R.drawable.ms_visibility_off_f, "Masquer", null, () -> {
            List<Apps.AppInfo> l = menu();
            l.removeIf(x -> x.key().equals(a.key()));
            draftMenu(l);
            stay();
        });
        d.show();
    }

    private void rename(Apps.AppInfo a) {
        Dlg d = new Dlg(this, "Renommer");
        d.field(a.label, a.name, android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                .key("Annuler", null).key("Nom d'origine", () -> rename(a, "")).mainKey("OK", () -> rename(a, d.typed())).show();
    }

    private void rename(Apps.AppInfo a, String name) {
        SharedPreferences.Editor e = prefs.edit().putBoolean("dirty", true);
        if (name.isEmpty()) e.remove("rename_" + a.key()); else e.putString("rename_" + a.key(), name);
        e.apply();
        Apps.invalidate();
        stay();
    }

    private void firstMenu() {
        new Dlg(this, "Remettre le menu d'origine ?").message("L'ordre et les noms d'origine reviennent, et les applis masquées réapparaissent.")
                .key("Annuler", null).mainKey("Remettre", () -> {
                    SharedPreferences.Editor e = prefs.edit().remove("order").remove("hidden");
                    for (String k : prefs.getAll().keySet()) if (k.startsWith("rename_")) e.remove(k);
                    e.apply();
                    Apps.invalidate();
                    order = null;
                    set(prefs.edit());
                }).show();
    }

    /** Apps taken out of the menu: a touch puts one back, at the end. */
    private void hiddenApps(List<Apps.AppInfo> away) {
        choose("Touchez pour réafficher", "Tout réafficher", away, a -> {
            List<Apps.AppInfo> l = menu();
            for (Apps.AppInfo x : away) if (a == null || x == a) l.add(x);
            draftMenu(l);
            stay();
        });
    }

    private static String keyName(int code) { return "Touche " + KeyEvent.keyCodeToString(code).replace("KEYCODE_", "").replace('_', ' ').toLowerCase(java.util.Locale.ROOT); }

    private void wheel() {
        intro("Une touche du volant peut ouvrir une appli");
        List<View> l = new ArrayList<>();
        for (String k : new java.util.TreeSet<>(prefs.getAll().keySet())) {
            if (!k.startsWith("slot_swc_")) continue;
            String slot = k.substring(5);
            Apps.AppInfo a = Apps.slot(this, slot);
            LinearLayout end = row(this);
            if (a != null) end.addView(app(a, 60), lp(60, 60));
            View out = button(R.drawable.ms_delete, "Retirer", false);
            out.setOnClickListener(v -> set(prefs.edit().remove(k)));
            end.addView(out, at(-2, 58, 16, 0));
            l.add(item(R.drawable.ms_steering_wheel_heat, keyName(Integer.parseInt(slot.substring(4))), a == null ? "Appli introuvable" : "Ouvre " + a.label, end, null));
        }
        l.add(item(R.drawable.ms_add, "Ajouter une touche", "Appuyez sur la touche, puis choisissez son appli", more(), this::learnWheelKey));
        ScrollView sv = new ScrollView(this);
        sv.addView(group(96, l));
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
        List<View> todo = new ArrayList<>(), done = new ArrayList<>();
        for (Grant g : l) {
            TextView go = say("Activer", 19, 700, onAcc);
            go.setGravity(Gravity.CENTER);
            go.setBackground(box(acc, 14, 0, 0));
            go.setLayoutParams(lp(130, 50));
            LinearLayout yes = row(this);
            yes.addView(say(g.done, 19, 700, ok));
            yes.addView(icon(this, R.drawable.ms_check, ok, 30), at(30, 30, 10, 0));
            (g.ok ? done : todo).add(item(g.icon, g.title, g.ok ? null : g.hint, g.ok ? yes : go, g.open));
        }
        head(PAGES[RIGHTS], todo.isEmpty() ? say("Tout est prêt", 24, 800, ok) : null);
        LinearLayout c = col(this);
        if (!todo.isEmpty()) {
            sub(c, "À activer", 4);
            c.addView(group(84, todo), at(-1, -2, 0, 10));
            if (!done.isEmpty()) sub(c, "Déjà prêt", 22);
        }
        if (!done.isEmpty()) c.addView(group(todo.isEmpty() ? 70 : 62, done), at(-1, -2, 0, 10));
        c.setPadding(0, 0, 0, px(20));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(c);
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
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

    private static final int UPDATES = 1, START = 2, DIM = 3, ADVANCED = 4;

    private void system() {
        switch (sub) { case UPDATES: updates(); return; case START: atStart(); return; case DIM: dimmed(); return; case ADVANCED: advanced(); return; }
        head(PAGES[SYSTEM], null);
        List<View> l = new ArrayList<>();
        l.add(item(R.drawable.ms_download, "Mises à jour", null, value("Version " + Updater.currentVersion(this)), () -> to(UPDATES)));
        Apps.AppInfo a = Apps.slot(this, "start");
        l.add(item(R.drawable.ms_power_settings_new, "Au démarrage", null, value(a == null ? "" : "Ouvre " + a.label), () -> to(START)));
        l.add(item(R.drawable.ms_dark_mode_f, "Assombrir l'écran la nuit", null, value(prefs.getBoolean("night_dim", true) ? "Activé" : "Désactivé"), () -> to(DIM)));
        l.add(item(R.drawable.ms_settings_f, "Réglages avancés", null, more(), () -> to(ADVANCED)));
        l.add(item(R.drawable.ms_info_f, "À propos", null, more(), () -> new Dlg(this, "À propos").message("Voiture en 3D : « Volkswagen Passat Facelift CC 2008-2016 » de szymonpasterczyk734. Roues : « Volkswagen Passat CC » de Nieve5677. Modèles de sketchfab.com, modifiés, sous licence CC BY 4.0.\nsketchfab.com/models/0c91dd904d43473bb60f68be0137b0ca\nsketchfab.com/models/9655958045b6483f9c049a9bf8c1f98a").mainKey("Fermer", null).show()));
        page.addView(group(88, l), at(-1, -2, 0, 14));
    }

    private void to(int s) { sub = s; refresh(); arrive(); }

    private View value(String s) {
        LinearLayout r = row(this);
        r.addView(say(s, 20, 600, soft));
        r.addView(more(), at(36, 36, 10, 0));
        return r;
    }

    private void updates() {
        head("Mises à jour", null);
        List<View> l = new ArrayList<>();
        View find = button(0, "Rechercher", true);
        LinearLayout now = item(R.drawable.ms_download, "Version " + Updater.currentVersion(this), "Touchez « Rechercher » pour voir s'il existe une nouvelle version", find, null);
        TextView state = (TextView) ((ViewGroup) now.getChildAt(1)).getChildAt(1);
        lines(state).setMaxLines(2);
        find.setLayoutParams(lp(-2, 60));
        find.setOnClickListener(v -> Updater.check(this, true, state::setText));
        l.add(now);
        boolean auto = prefs.getBoolean("update_auto", true) && prefs.getBoolean("update_install", true);
        l.add(item(R.drawable.ms_restart_alt, "Installer automatiquement", null, knob(auto), () -> set(prefs.edit().putBoolean("update_auto", !auto).putBoolean("update_install", !auto))));
        page.addView(group(110, l), at(-1, -2, 0, 14));
    }

    /** The app opened behind the home screen at each start, and how long after. */
    private void atStart() {
        head("Au démarrage", null);
        List<View> l = new ArrayList<>();
        l.add(item(R.drawable.ms_power_settings_new, "Ouvrir l'accueil dès l'allumage", null, knob(prefs.getBoolean("boot_start", true)), () -> flip("boot_start")));
        Apps.AppInfo a = Apps.slot(this, "start");
        LinearLayout end = row(this);
        end.addView(say(a == null ? "Aucune" : a.label, 20, 600, soft));
        if (a != null) end.addView(app(a, 52), at(52, 52, 16, 0));
        end.addView(more(), at(36, 36, 10, 0));
        l.add(item(R.drawable.ms_apps_f, "Lancer aussi une appli", "Elle s'ouvre derrière l'accueil", end, () -> chooseFor("start", "Appli lancée au démarrage")));
        if (a != null) l.add(item(R.drawable.mo_chrono, "Délai avant de la lancer", null, steps("start_delay", MainActivity.START_DELAY, new int[]{5, 10, 20, 30}, "5 s", "10 s", "20 s", "30 s"), null));
        page.addView(group(100, l), at(-1, -2, 0, 14));
    }

    private void dimmed() {
        head("Assombrir l'écran la nuit", null);
        boolean dim = prefs.getBoolean("night_dim", true);
        List<View> l = new ArrayList<>();
        l.add(item(R.drawable.ms_lightbulb_f, "Quand les phares sont allumés", null, knob(dim), () -> flip("night_dim")));
        if (dim) l.add(item(R.drawable.ms_dark_mode_f, "Force", null, steps("night_level", 35, new int[]{20, 35, 55}, "Faible", "Moyenne", "Forte"), null));
        page.addView(group(100, l), at(-1, -2, 0, 14));
    }

    private View steps(String key, int def, int[] values, String... names) {
        LinearLayout r = row(this);
        r.addView(new View(this), lp(0, 0));   // add() leaves the first place to a label
        int now = prefs.getInt(key, def);
        for (int i = 0; i < values.length; i++) { final int v = values[i]; add(r, names[i], now == v, () -> set(prefs.edit().putInt(key, v))); }
        r.setLayoutParams(lp(names.length * 118, 54));
        return r;
    }

    private void advanced() {
        head("Réglages avancés", null);
        List<View> l = new ArrayList<>();
        l.add(item(R.drawable.ms_settings_f, "Réglages Android", null, more(), () -> open(new Intent(Settings.ACTION_SETTINGS))));
        l.add(item(R.drawable.ms_home_f, "Changer de launcher", "Pour revenir à celui d'origine", more(), () -> { if (!open(new Intent(Settings.ACTION_HOME_SETTINGS))) open(new Intent(Settings.ACTION_SETTINGS)); }));
        l.add(item(R.drawable.ms_car_gear_f, "Fenêtres d'origine du TS10", unitAdvice(), more(), this::unitCar));
        l.add(item(R.drawable.ms_power_settings_new, "Logo et animation de démarrage", null, more(), () -> { bootPage = true; refresh(); arrive(); }));   // BootFiles
        l.add(item(R.drawable.ms_speed_f, "Infos voiture", "Page d'essai, en direct", more(), () -> { carPage = true; refresh(); arrive(); }));
        l.add(item(R.drawable.ms_car_repair_f, "Diagnostic", "À prendre en photo en cas de problème", more(), this::report));
        l.add(item(R.drawable.ms_delete, "Tout remettre à zéro", null, more(), () -> new Dlg(this, "Tout remettre à zéro ?")
                .message("Raccourcis, applis choisies, adresses, couleurs et noms seront effacés.")
                .key("Annuler", null).redKey("Remettre à zéro", this::reset).show()));
        page.addView(group(82, l), at(-1, -2, 0, 10));
    }

    /** BootFiles: the start-up logo and animation, laid where the unit's own apps take them. */
    private void bootFiles() {
        head("Logo et animation", null);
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
        drop();
        build();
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
