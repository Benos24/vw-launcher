package ma.passat.mib;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.view.KeyEvent;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static ma.passat.mib.Ui.*;

/** Launcher settings, MIB4 style: cyan menu on the left, list of rows on the right. */
public class SettingsActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout list;
    private int section;
    private static final String[] SECTIONS = {"Général", "Autorisations", "Applis par défaut", "Apparence", "Raccourcis", "Menu des applis", "Mises à jour", "Système"};
    private static final int[] SECTION_ICONS = {R.drawable.ms_settings, R.drawable.ms_verified_user, R.drawable.ms_check, R.drawable.ms_palette, R.drawable.ms_apps, R.drawable.ms_edit, R.drawable.ms_download, R.drawable.ms_info};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Apps.prefs(this);
        Ui.init(this);
    }

    @Override protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        LinearLayout root = row(this);
        root.setGravity(Gravity.TOP);
        root.setBackgroundColor(0xFF000000);
        root.setPadding(px(28), px(24), px(24), 0);
        LinearLayout menu = col(this);
        LinearLayout back = row(this);
        back.addView(icon(this, R.drawable.ms_arrow_back, WHITE, 30));
        TextView bt = text(this, "Retour", 20, WHITE, false);
        bt.setPadding(px(14), 0, 0, 0);
        back.addView(bt);
        back.setPadding(px(20), 0, 0, px(14));
        back.setOnClickListener(v -> finish());
        back.setMinimumHeight(px(56));
        menu.addView(back);
        for (int i = 0; i < SECTIONS.length; i++) {
            final int s = i;
            LinearLayout item = row(this);
            boolean sel = i == section;
            item.setPadding(px(22), 0, px(12), 0);
            if (sel) item.setBackground(box(prefs.getInt("accent", 0xFF2ED0EE), 3, 0, 0));
            int fg = sel ? 0xFF06242D : WHITE;
            item.addView(icon(this, SECTION_ICONS[i], fg, 30));
            TextView t = text(this, SECTIONS[i], 20, fg, sel);
            t.setPadding(px(16), 0, 0, 0);
            item.addView(t);
            item.setOnClickListener(v -> { section = s; build(); });
            menu.addView(item, lp(250, 72));
        }
        root.addView(menu, lp(260, -1));
        ScrollView sv = new ScrollView(this);
        list = col(this);
        list.setPadding(px(44), 0, px(20), px(40));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(0, -1, 1));
        TextView h = text(this, "Réglages du launcher – " + SECTIONS[section], 28, WHITE, true);
        h.setPadding(0, px(10), 0, px(18));
        list.addView(h);
        switch (section) {
            case 0: general(); break;
            case 1: permissions(); break;
            case 2: defaults(); break;
            case 3: appearance(); break;
            case 4: shortcuts(); break;
            case 5: drawer(); break;
            case 6: updates(); break;
            default: system(); break;
        }
        setContentView(root);
    }

    // ---------------------------------------------------------------- rows

    private TextView rowSummary;

    private LinearLayout item(String title, String summary, View.OnClickListener l) {
        LinearLayout r = row(this);
        r.setMinimumHeight(px(84));
        r.setPadding(0, px(10), 0, px(10));
        LinearLayout tx = col(this);
        tx.addView(text(this, title, 26, WHITE, false));
        rowSummary = text(this, summary == null ? "" : summary, 18, GREY, false);
        rowSummary.setSingleLine(false);
        if (summary != null && !summary.isEmpty()) tx.addView(rowSummary);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (l != null) {
            r.addView(icon(this, R.drawable.ms_chevron_right, WHITE, 34));
            r.setOnClickListener(l);
        }
        list.addView(r);
        View line = new View(this);
        line.setBackgroundColor(0xFF26282C);
        list.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, px(1.5f))));
        return r;
    }

    private void toggle(String title, String summary, String key, boolean def) {
        LinearLayout r = item(title, summary, null);
        Switch s = new Switch(this);
        s.setChecked(prefs.getBoolean(key, def));
        s.setOnCheckedChangeListener((b, on) -> { prefs.edit().putBoolean(key, on).putBoolean("dirty", true).apply(); });
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());
    }

    // ---------------------------------------------------------------- sections

    private boolean isDefaultHome() {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && getPackageName().equals(r.activityInfo.packageName);
    }

    private void general() {
        toggle("Ouvrir au démarrage de l'écran", "Relance le launcher à l'allumage, même si l'écran remet son launcher d'origine", "boot_start", true);
        toggle("Navigation dans la tuile", "Waze ou Maps en direct sur l'accueil ; sinon la tuile ouvre l'appli en plein écran", "nav_window", true);
        toggle("Format 24 heures", "Sinon 1:50 PM", "h24", true);
        toggle("Titre au-dessus de la voiture", "Texte centré au-dessus de la voiture, sur la page voiture", "car_title_on", true);
        item("Texte du titre", prefs.getString("car_title", "Welcome Amine"), v -> {
            android.widget.EditText e = new android.widget.EditText(this);
            e.setSingleLine(true);
            e.setText(prefs.getString("car_title", "Welcome Amine"));
            new Ui.Dlg(this).setTitle("Texte du titre").setView(e)
                    .setPositiveButton("OK", (d, w) -> { prefs.edit().putString("car_title", e.getText().toString().trim()).putBoolean("dirty", true).apply(); build(); })
                    .setNegativeButton("Annuler", null).show();
        });
        item("Adresse Domicile", prefs.getString("addr_home", "Non définie"), v -> address("home", "Domicile"));
        item("Adresse Travail", prefs.getString("addr_work", "Non définie"), v -> address("work", "Travail"));
    }

    /** Everything Android has to grant, one after the other, in the order to do them at install. */
    private void permissions() {
        TextView hint = text(this, "À faire une seule fois à l'installation. Chaque ligne indique « Autorisé » quand c'est bon.", 18, GREY, false);
        hint.setSingleLine(false);
        hint.setPadding(0, 0, 0, px(10));
        list.addView(hint);
        item("1. Launcher par défaut",
                isDefaultHome() ? "Autorisé : s'ouvre avec le bouton Accueil et au démarrage" : "Appuyez pour le choisir",
                v -> makeDefault());
        boolean overlay = Settings.canDrawOverlays(this);
        item("2. Démarrage automatique", overlay ? "Autorisé : peut s'ouvrir seul (allumage, après mise à jour)"
                        : "Appuyez puis activez « Afficher par-dessus les autres applis »",
                v -> open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))));
        boolean awake = getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        item("3. Jamais en veille", awake ? "Autorisé : l'écran ne ferme pas le launcher en arrière-plan" : "Appuyez puis acceptez",
                v -> open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + getPackageName()))));
        boolean loc = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        item("4. Localisation (vitesse et météo)", loc ? "Autorisé" : "Appuyez pour autoriser",
                v -> requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1));
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        boolean media = s != null && s.contains(getPackageName());
        item("5. Titre en cours (lecteur)", media ? "Autorisé : titre, artiste, pochette et source sur l'accueil"
                        : "Appuyez puis activez « VW Launcher » dans la liste",
                v -> open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));
        String acc = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean back = acc != null && acc.contains(getPackageName() + "/");
        item("6. Fonctions de l'accueil", back ? "Autorisé : tuile GPS, démarrage, bouton Retour et touches du volant"
                        : "Appuyez puis activez « VW Launcher » (laissez « Raccourci » désactivé)",
                v -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        boolean canInstall = getPackageManager().canRequestPackageInstalls();
        item("7. Mises à jour par Internet", canInstall ? "Autorisé : les mises à jour s'installent seules"
                        : "Appuyez puis activez « Autoriser cette source »",
                v -> open(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + getPackageName()))));
        String line = sleepLine();
        if (line != null) item("8. Rester ouvert contact coupé", (back ? "Appuyez puis cochez « VW Launcher » dans la liste" : "Appuyez, ouvrez « " + line + " », puis cochez « VW Launcher »")
                        + " : l'écran ne le fermera plus pendant sa veille",
                v -> sleepList(line));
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

    private void address(String key, String title) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setText(prefs.getString("addr_" + key, ""));
        new Ui.Dlg(this).setTitle("Adresse " + title).setView(e)
                .setPositiveButton("OK", (d, w) -> { prefs.edit().putString("addr_" + key, e.getText().toString().trim()).putBoolean("dirty", true).apply(); build(); })
                .setNegativeButton("Annuler", null).show();
    }

    private static final String[] ACCENT_NAMES = {"Cyan (MIB4)", "Bleu", "Turquoise", "Vert", "Orange", "Rouge", "Violet", "Blanc"};
    private static final int[] ACCENTS = {0xFF2ED0EE, 0xFF3E7BFF, 0xFF19C2B0, 0xFF3DDC84, 0xFFFF8A1E, 0xFFFF3048, 0xFFB07CFF, 0xFFE8E8EA};
    private static final String[] BG_NAMES = {"Noir (MIB4)", "Bleu nuit", "Graphite"};

    private void appearance() {
        int a = prefs.getInt("accent", ACCENTS[0]);
        String an = ACCENT_NAMES[0];
        for (int i = 0; i < ACCENTS.length; i++) if (ACCENTS[i] == a) an = ACCENT_NAMES[i];
        item("Couleur d'accent", an + " : bouton Accueil, menu, sélection",
                v -> choose("Couleur d'accent", ACCENT_NAMES, i -> prefs.edit().putInt("accent", ACCENTS[i]).putBoolean("dirty", true).apply()));
        item("Fond", BG_NAMES[Math.min(2, prefs.getInt("bg", 0))],
                v -> choose("Fond", BG_NAMES, i -> prefs.edit().putInt("bg", i).putBoolean("dirty", true).apply()));
        toggle("Icônes style VW", "Icônes colorées sur fond noir pour les applis connues ; sinon icônes d'origine", "vw_icons", true);
        toggle("Plein écran", "Masque la barre système de l'écran (heure, retour, accueil)", "immersive", false);
        String[] styles = {"A – Intégré (icône, titre · artiste, progression)", "B – Carte (pochette, étiquette de source)", "C – Bandeau source (RADIO, CARPLAY…)"};
        item("Style du lecteur (page voiture)", styles[Math.min(2, prefs.getInt("mini_style", 0))],
                v -> choose("Style du lecteur", styles, i -> prefs.edit().putInt("mini_style", i).putBoolean("dirty", true).apply()));
        toggle("Mode nuit avec les phares", "Phares allumés : carte sombre et accueil moins lumineux", "night_dim", true);
    }

    private void learnWheelKey() {
        if (!HomeService.running) {
            toast(this, "Activez d'abord « Fonctions de l'accueil » (Autorisations, ligne 6)");
            return;
        }
        AlertDialog d = new Ui.Dlg(this)
                .setTitle("Touche du volant").setMessage("Appuyez maintenant sur la touche du volant à utiliser…")
                .setNegativeButton("Annuler", (x, w) -> HomeService.learn = null).create();
        HomeService.learn = code -> {
            d.dismiss();
            if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_HOME) { toast(this, "Cette touche ne peut pas être réaffectée"); return; }
            pickApp(this, "Appli pour la touche " + KeyEvent.keyCodeToString(code).replace("KEYCODE_", ""), false, app -> {
                if (app == null) return;
                Apps.setSlot(this, HomeService.swcSlot(code), app);
                build();
            });
        };
        d.show();
    }

    interface Index { void on(int i); }

    private void choose(String title, String[] items, Index cb) {
        new Ui.Dlg(this).setTitle(title)
                .setItems(items, (d, w) -> { cb.on(w); build(); }).show();
    }

    private static final String[][] SLOTS = {
            {"top0", "Barre du haut – icône 1"}, {"top1", "Barre du haut – icône 2"}, {"top2", "Barre du haut – icône 3"},
            {"top3", "Barre du haut – icône 4"}, {"top4", "Barre du haut – icône 5"}, {"top5", "Barre du haut – icône 6"},
            {"bot0", "Barre du bas – gauche 1"}, {"bot1", "Barre du bas – gauche 2"},
            {"bot2", "Barre du bas – droite 1"}, {"bot3", "Barre du bas – droite 2"}};

    private static final String[][] DEFAULT_APPS = {
            {"nav", "GPS", "Seule appli affichée dans la tuile Navigation"},
            {"radio", "Radio", "Ouverte par la tuile Musique quand la radio joue"},
            {"media", "Musique", "Lancée par le bouton lecture"},
            {"bt", "Bluetooth", "Ouverte par la tuile Musique quand le son vient du téléphone"},
            {"carplay", "CarPlay / Android Auto", "Affiché dans la tuile Musique quand il joue"},
            {"weather", "Météo", "Ouverte par la tuile Météo"},
            {"speed", "Infos voiture", "Ouverte par la tuile Boussole"}};

    private void defaults() {
        TextView hint = text(this, "La tuile Musique n'affiche que la radio, la musique, le Bluetooth et CarPlay choisis ici : les autres applis qui jouent du son sont ignorées.", 18, GREY, false);
        hint.setSingleLine(false);
        hint.setPadding(0, 0, 0, px(10));
        list.addView(hint);
        for (String[] s : DEFAULT_APPS) slotRow(s[0], s[1], s[2]);
    }

    private void slotRow(String id, String title, String help) {
        Apps.AppInfo a = Apps.slot(this, id);
        String name = a == null ? "Aucune" : a.label;
        item(title, help == null ? a == null ? "Vide" : a.label : name + " — " + help, v -> pickApp(this, title, true, app -> {
            Apps.setSlot(this, id, app);
            prefs.edit().putBoolean("dirty", true).apply();
            build();
        }));
    }

    private void shortcuts() {
        TextView hint = text(this, "Astuce : appui long sur une icône pour changer son appli ; appui long sur une tuile pour changer son appli ou la remplacer par un widget Android.", 18, GREY, false);
        hint.setSingleLine(false);
        hint.setPadding(0, 0, 0, px(10));
        list.addView(hint);
        item("Touche du volant → appli", "Appuyez ici, puis sur une touche du volant : elle ouvrira l'appli choisie au lieu de son action habituelle",
                v -> learnWheelKey());
        java.util.Map<String, ?> all = prefs.getAll();
        for (String k : all.keySet()) {
            if (!k.startsWith("slot_swc_")) continue;
            final String slot = k.substring(5);
            Apps.AppInfo app = Apps.slot(this, slot);
            item("Touche volant " + KeyEvent.keyCodeToString(Integer.parseInt(slot.substring(4))).replace("KEYCODE_", ""),
                    (app == null ? "Appli introuvable" : "Ouvre " + app.label) + " — appuyez pour rendre son action d'origine",
                    v -> { prefs.edit().remove(k).apply(); build(); });
        }
        for (String[] s : SLOTS) slotRow(s[0], s[1], null);
    }

    private void drawer() {
        Set<String> hidden = Apps.hidden(this);
        item("Applis masquées", hidden.isEmpty() ? "Aucune" : hidden.size() + " appli(s) masquée(s)", v -> hiddenDialog());
        item("Réinitialiser l'ordre des applis", "Remet les applis de conduite en premier", v -> {
            prefs.edit().remove("order").apply();
            Ui.toast(this, "Ordre réinitialisé");
        });
        item("Trier par ordre alphabétique", "Range toutes les applis de A à Z", v -> {
            List<Apps.AppInfo> l = Apps.ordered(this);
            Collections.sort(l, (x, y) -> x.label.compareToIgnoreCase(y.label));
            Apps.saveOrder(this, l);
            Ui.toast(this, "Applis triées de A à Z");
        });
        item("Réinitialiser les noms", "Annule tous les renommages", v -> {
            SharedPreferences.Editor e = prefs.edit();
            for (String k : prefs.getAll().keySet()) if (k.startsWith("rename_")) e.remove(k);
            e.putBoolean("dirty", true).apply();
            Ui.toast(this, "Noms d'origine rétablis");
        });
        TextView hint = text(this, "Dans le menu des applis : glissez pour changer de page, appui long sur une appli pour la déplacer, la renommer, la masquer ou la désinstaller.", 18, GREY, false);
        hint.setSingleLine(false);
        hint.setPadding(0, px(16), 0, 0);
        list.addView(hint);
    }

    private void hiddenDialog() {
        List<Apps.AppInfo> all = new ArrayList<>(Apps.all(this));
        Collections.sort(all, (x, y) -> x.label.compareToIgnoreCase(y.label));
        Set<String> hidden = Apps.hidden(this);
        String[] names = new String[all.size()];
        boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) { names[i] = all.get(i).label; checked[i] = hidden.contains(all.get(i).key()); }
        new Ui.Dlg(this).setTitle("Cocher les applis à masquer")
                .setMultiChoiceItems(names, checked, (d, w, on) -> checked[w] = on)
                .setPositiveButton("OK", (d, w) -> {
                    for (int i = 0; i < all.size(); i++) Apps.setHidden(this, all.get(i).key(), checked[i]);
                    build();
                }).setNegativeButton("Annuler", null).show();
    }

    private void updates() {
        item("Version installée", "VW Launcher " + Updater.currentVersion(this), null);
        String repo = Updater.repo(this);
        item("Dépôt GitHub des mises à jour", repo.isEmpty() ? "Non configuré : appuyez pour saisir « compte/dépôt »" : repo, v -> {
            android.widget.EditText e = new android.widget.EditText(this);
            e.setText(Updater.repo(this));
            e.setHint("compte/depot");
            new Ui.Dlg(this).setTitle("Dépôt GitHub").setView(e)
                    .setPositiveButton("OK", (d, w) -> { prefs.edit().putString("update_repo", e.getText().toString().trim()).apply(); build(); })
                    .setNegativeButton("Annuler", null).show();
        });
        LinearLayout r = item("Rechercher une mise à jour maintenant", "Nécessite une connexion Internet", null);
        final TextView status = rowSummary;
        if (status.getParent() == null) ((LinearLayout) r.getChildAt(0)).addView(status);
        r.addView(icon(this, R.drawable.ms_download, WHITE, 34));
        r.setOnClickListener(v -> Updater.check(this, true, status::setText));
        toggle("Vérification automatique", "Toutes les 6 h et dès que l'écran se connecte à Internet", "update_auto", true);
        toggle("Installation automatique", "Installe sans demander quand une nouvelle version est trouvée", "update_install", true);
        TextView hint = text(this, "La première mise à jour peut afficher une confirmation d'Android ; les suivantes s'installent seules.", 18, GREY, false);
        hint.setSingleLine(false);
        hint.setPadding(0, px(16), 0, 0);
        list.addView(hint);
    }

    private void system() {
        item("Réglages Android", "Ouvre les paramètres de l'écran", v -> open(new Intent(Settings.ACTION_SETTINGS)));
        item("Choisir un autre launcher", "Revenir au launcher d'origine de l'écran", v -> {
            if (!open(new Intent(Settings.ACTION_HOME_SETTINGS))) open(new Intent(Settings.ACTION_SETTINGS));
        });
        item("Tout réinitialiser", "Efface raccourcis, ordre, noms, adresses et couleurs", v ->
                new Ui.Dlg(this).setTitle("Tout réinitialiser ?")
                        .setMessage("Tous les réglages du launcher seront effacés.")
                        .setPositiveButton("Réinitialiser", (d, w) -> { prefs.edit().clear().putBoolean("dirty", true).apply(); build(); })
                        .setNegativeButton("Annuler", null).show());
        String ver = "1.0";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) { }
        item("Rapport de diagnostic", "État de la radio, de la musique et de la fenêtre GPS : à prendre en photo si quelque chose ne marche pas", v ->
                new Ui.Dlg(this).setTitle("Diagnostic " + Updater.currentVersion(this)).setMessage(prefs.getString("report", "Revenez à l'accueil puis réessayez"))
                        .setPositiveButton("Fermer", null).setNeutralButton("Effacer la mémoire GPS", (d, w) ->
                        prefs.edit().remove("nav_task").remove("nav_tasks").remove("nav_window_failed").remove("tw_opening").apply()).show());
        item("Version", "VW Launcher " + ver + " – style MIB4 pour Passat CC", null);
    }
}
