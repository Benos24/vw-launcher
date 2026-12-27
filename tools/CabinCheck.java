package ma.passat.mib;

/** Essais de Cabin.java : javac -encoding UTF-8 -d <dossier> src/ma/passat/mib/Cabin.java tools/CabinCheck.java, puis java -cp <dossier> ma.passat.mib.CabinCheck */
public class CabinCheck {
    private static int bad;
    private static void ok(String what, Object got, Object want) { if (!String.valueOf(got).equals(String.valueOf(want))) { bad++; System.out.println("FAUX " + what + " : " + got + " au lieu de " + want); } }
    private static byte[] b(int... v) { byte[] o = new byte[v.length]; for (int i = 0; i < v.length; i++) o[i] = (byte) v[i]; return o; }

    public static void main(String[] a) {
        Cabin c = new Cabin();
        ok("tout fermé au départ : rien à montrer", c.frame(65, b(1, 32)), Cabin.NOTHING);
        ok("porte avant gauche", c.frame(65, b(1, 33)), Cabin.DOORS);
        ok("phrase", c.sentence(), "Porte avant gauche ouverte");
        ok("même message répété", c.frame(65, b(1, 33)), Cabin.NOTHING);
        ok("ceinture seule : pas une porte", c.frame(65, b(1, 33 | 128)), Cabin.NOTHING);
        String[] s = {"Tout est fermé", null, null, "Portes avant ouvertes", null, "Portes de gauche ouvertes", "2 portes ouvertes", "3 portes ouvertes", null, "2 portes ouvertes", "Portes de droite ouvertes", null, "Portes arrière ouvertes", null, null, "Toutes les portes ouvertes", "Coffre ouvert", "Porte avant gauche et coffre ouverts"};
        for (int i = 0; i < s.length; i++) { c.frame(65, b(1, i)); if (s[i] != null) ok("phrase " + i, c.sentence(), s[i]); }
        c.frame(65, b(1, 31)); ok("tout", c.sentence(), "Portes et coffre ouverts");
        c.frame(65, b(1, 0)); ok("refermé", c.ajar, false);
        c.frame(65, b(1, 1)); c.forget(); ok("contact remis : oublié, puis redit", c.ajar + " " + c.frame(65, b(1, 1)) + " " + c.ajar, "false 1 true"); c.frame(65, b(1, 0));
        c.swap = 1; c.frame(65, b(1, 1)); ok("portes avant échangées", c.sentence(), "Porte avant droite ouverte");
        ok("trame moteur", c.frame(65, b(2, 1, 2)), Cabin.NOTHING);

        ok("clim sans l'ordre d'afficher", c.frame(33, b(0x40, 0x44, 5, 9, 0)), Cabin.NOTHING);
        Cabin n = new Cabin(); ok("clim : premier message, lu sans fenêtre", n.frame(33, b(0x45, 0x74, 5, 9, 0x21)) + " " + n.fan, "0 4");
        ok("clim", c.frame(33, b(0x45, 0x74, 5, 10, 0x21)), Cabin.CLIMATE);
        ok("clim répétée : pas de fenêtre", c.frame(33, b(0x45, 0x74, 5, 10, 0x21)), Cabin.NOTHING);
        ok("valeurs", c.left + " " + c.right + " " + c.fan + " " + c.ac + "" + c.rear + c.front + c.auto + " " + c.screen + c.chest + c.feet + " " + c.seatLeft + c.seatRight, "20.0 22.5 4 truetruefalsefalse falsetruetrue 21");
        c.frame(33, b(0x10, 0x10, 0, 31, 4)); ok("LO, HI, MAX, AUTO", c.left + " " + c.right + " " + c.max + c.auto + c.fan, "-1.0 99.0 truetrue0");
        c.frame(33, b(0, 0x1F, 32, 29)); ok("16 et 32°, ventilation bornée, message court", c.left + " " + c.right + " " + c.fan, "16.0 32.0 7");
        c.frame(33, b(0, 0x11, 200, 35)); ok("code inconnu : ancienne valeur", c.left + " " + c.right, "16.0 17.5");
        ok("message trop court", c.frame(33, b(0, 0x11)), Cabin.NOTHING);

        ok("radar", c.frame(34, b(0, 7, 3, 255)), Cabin.SENSORS);
        ok("le plus proche", c.nearest(), 3);
        ok("255 = rien", c.behind[3], 0);
        c.frame(35, b(1, 0, 0, 0)); ok("devant", c.nearest() + " " + Cabin.any(c.ahead), "1 true");
        c.noSensors(); ok("plus rien", c.nearest(), 0);
        ok("son inconnu", c.beep, -1);
        ok("son montré sans réponse", c.sound() ? 1 : 0, 1);
        c.wish = 0; ok("son coupé demandé", c.sound() ? 1 : 0, 0);
        c.frame(37, b(3)); ok("la voiture a le dernier mot", c.sound() ? 1 : 0, 1);
        c.frame(37, b(3)); ok("son", c.beep, 1);
        ok("vide", c.frame(34, b()) + c.frame(34, null), 0);
        Cabin w = new Cabin(); ok("diagnostic vide", w.heard(), "Trames : aucune\nClim reçue : rien");
        w.frame(64, b(168)); w.frame(33, b(0x45, 0x74, 5, 10, 2)); w.frame(65, b(2)); w.frame(65, b(2)); ok("diagnostic", w.heard(), "Trames : 33×1 64×1 65×2, eau 90 °C\nClim reçue : 45 74 05 0A 02");
        Cabin u = new Cabin();   // messages à part, comme les fenêtres d'origine les lisent
        ok("1285 av. g.", u.unit(1285, b(0x40)) + " " + u.sentence(), "1 Porte avant gauche ouverte");
        ok("1285 av. d.", u.unit(1285, b(0x80)) + " " + u.sentence(), "1 Porte avant droite ouverte");
        ok("1285 ar. g.", u.unit(1285, b(0x10)) + " " + u.sentence(), "1 Porte arrière gauche ouverte");
        ok("1285 ar. d.", u.unit(1285, b(0x20)) + " " + u.sentence(), "1 Porte arrière droite ouverte");
        ok("1285 coffre", u.unit(1285, b(0x08)) + " " + u.sentence(), "1 Coffre ouvert");
        ok("trame 65 qui se tait sur les portes : ne referme rien", u.frame(65, b(1, 32)) + " " + u.ajar, "0 true");
        ok("1285 fermé", u.unit(1285, b(0)) + " " + u.ajar, "1 false");
        ok("1289 premier : pas de fenêtre", u.unit(1289, b(0x44, 0x73, 15, 15, 0, 0)), 0);
        ok("1289 changé", u.unit(1289, b(0x44, 0x74, 15, 16, 0x28, 0x21)) + " " + u.left + " " + u.right + " " + u.fan + " " + u.ac + "" + u.auto + u.recycle + u.max + u.front + " " + u.screen + u.chest + u.feet + " " + u.seatLeft + u.seatRight, "2 21.0 21.5 4 truefalsetruetruefalse falsetruetrue 21");
        ok("1289 éteinte", u.off() + " " + (u.unit(1289, b(0x04, 0x10, 21, 21, 0, 0)) > 0 && u.off()) + " " + u.left, "false true 24.0"); u.unit(1289, b(0x44, 0x74, 15, 16, 0x28, 0x21));
        ok("1289 LO, HI", u.unit(1289, b(0, 0x11, 0, 47, 0xC0, 0)) + " " + u.left + " " + u.right + " " + u.front + u.rear, "2 -1.0 99.0 truetrue");
        ok("1289 Fahrenheit", u.unit(1289, b(0, 0x11, 10, 12, 1, 0)) + " " + u.left, "2 21.0");
        ok("1289 sans l'ordre d'afficher", u.unit(1289, b(0, 1, 10, 12, 1, 0)), 0);
        ok("1287 rien au départ", u.unit(1287, b(255, 255, 255, 255, 100, 255, 255, 255, 255, 100)), 0);
        ok("1287 obstacle", u.unit(1287, b(255, 0, 50, 99, 100, 255, 255, 255, 255, 100)) + " " + java.util.Arrays.toString(u.behind) + u.nearest(), "3 [0, 1, 6, 10]1");
        ok("1287 devant", u.unit(1287, b(0, 0, 0, 0, 0, 100, 20, 255, 255, 100)) + " " + java.util.Arrays.toString(u.behind) + java.util.Arrays.toString(u.ahead), "3 [0, 0, 0, 0][0, 3, 0, 0]");
        ok("1287 plus rien : dit une fois", u.unit(1287, b(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)) + " " + u.unit(1287, b(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)) + u.nearest(), "3 00");
        u.unit(1287, b(255, 0, 50, 99, 100, 255, 255, 255, 255, 100)); u.noSensors(); ok("1287 plus rien, longtemps après l'obstacle", u.unit(1287, b(255, 255, 255, 255, 100, 255, 255, 255, 255, 100)), 3);
        ok("34055 ignoré après 1287", u.unit(0x8507, b(0, 0, 0, 0, 9, 0, 0, 0, 0, 9)) + u.nearest(), 0);
        ok("messages courts", u.unit(1287, b(1)) + u.unit(1289, b(1)) + u.unit(1285, b()), 0);
        System.out.println(bad == 0 ? "Cabin : tout est bon" : bad + " erreur(s)");
        System.exit(bad == 0 ? 0 : 1);
    }
}
