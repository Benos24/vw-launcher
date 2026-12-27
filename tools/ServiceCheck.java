package ma.passat.mib;

/** Countdown of the oil change. */
public class ServiceCheck {
    static void yes(String what, boolean ok) { if (!ok) throw new AssertionError(what); }
    static Service again(Service s) { Service n = new Service(); n.load(s.save()); return n; }

    public static void main(String[] a) {
        Service s = new Service();
        s.odometer(142380); yes("rien de saisi", !s.known() && !s.soon() && !s.now());
        s.set(5430); yes("saisi", s.left() == 5430 && s.changed);
        s = again(s); yes("moteur coupé, relancé", s.left() == 5430);
        s.odometer(142380); yes("départ", s.left() == 5430);
        s.odometer(142381); yes("1 km", s.left() == 5429);
        s.odometer(0); yes("compteur muet", s.left() == 5429);
        s.odometer(142380 + 2429); yes("3001", s.left() == 3001 && !s.soon());
        s.odometer(142380 + 2430); yes("3000 jaune", s.soon() && !s.now());
        s.odometer(142380 + 4430); yes("1000 encore jaune", s.soon() && !s.now());
        s.odometer(142380 + 4431); yes("999 rouge", s.now());
        s = again(s); yes("gardé moteur coupé", s.left() == 999 && s.now());
        s.odometer(142380 + 5530); yes("dépassé", s.left() == -100 && s.now());
        s.set(Service.EVERY); yes("vidange faite", s.left() == 10000 && !s.soon());
        s.odometer(142380 + 5540); s.odometer(142380 + 5550); yes("recompte", s.left() == 9990);
        s.set(99999); yes("borne", s.left() == Service.MOST); s.set(0); yes("zéro", s.known() && s.now());
        for (String bad : new String[]{null, "", "x;1;2", "1;2"}) { s = new Service(); s.load(bad); yes("mémoire abîmée", !s.known()); }
        System.out.println("vidange OK");
    }
}
