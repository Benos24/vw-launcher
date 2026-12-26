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
        ok("valeurs", c.left + " " + c.right + " " + c.fan + " " + c.ac + c.sync + c.rear + c.front + c.auto + " " + c.screen + c.chest + c.feet + " " + c.seatLeft + c.seatRight, "20.0 22.5 4 truetruetruefalsefalse falsetruetrue 21");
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
        c.frame(37, b(3)); ok("son", c.beep, 1);
        ok("vide", c.frame(34, b()) + c.frame(34, null), 0);
        Cabin w = new Cabin(); ok("diagnostic vide", w.heard(), "Trames : aucune\nClim reçue : rien");
        w.frame(64, b(168)); w.frame(33, b(0x45, 0x74, 5, 10, 2)); w.frame(65, b(2)); w.frame(65, b(2)); ok("diagnostic", w.heard(), "Trames : 33×1 64×1 65×2, eau 90 °C\nClim reçue : 45 74 05 0A 02");
        System.out.println(bad == 0 ? "Cabin : tout est bon" : bad + " erreur(s)");
        System.exit(bad == 0 ? 0 : 1);
    }
}
