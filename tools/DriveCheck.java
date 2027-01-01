package ma.passat.mib;

/** A made-up car driven through frames like those of the real one: what Drive works out is compared with what that car really does.
 * javac -d x src/ma/passat/mib/{Drive,Service}.java tools/DriveCheck.java ; java -cp x ma.passat.mib.DriveCheck */
class DriveCheck {
    static final float[] RATIO = {14.26f, 8.44f, 5.35f, 3.71f, 2.78f, 2.30f};
    static Drive d;
    static long t;
    static int step = 200;
    static double v, km = 142380, tank = 42.5;
    static float tyre = 1;
    static boolean coarse;                                                        // speed told to the km/h

    static byte[] frame(int rpm, double kmh, double bat, int km, int fuel) {
        int s = coarse ? (int) Math.round(kmh) * 100 : (int) Math.round(kmh * 100), b = (int) Math.round(bat * 100);
        return new byte[]{2, (byte) (rpm >> 8), (byte) rpm, (byte) (s >> 8), (byte) s, (byte) (b >> 8), (byte) b, 0, (byte) 170, (byte) (km >> 16), (byte) (km >> 8), (byte) km, (byte) fuel};
    }
    static int rpm(int gear) { return gear == 0 ? 830 : (int) Math.max(830, v * RATIO[gear - 1] * 8.5 * tyre); }
    /** Drives "seconds" at a given acceleration, burning "per100". */
    static void go(double seconds, double a, int gear, double per100) {
        for (int i = 0; i < seconds * 1000 / step; i++) {
            t += step;
            v = Math.max(0, v + a * 3.6 * step / 1000);
            double gone = v / 3600 * step / 1000;
            km += gone;
            tank -= gone * per100 / 100;
            d.frame(frame(rpm(gear), v, 14.1, (int) km, (int) tank), t);
        }
    }
    static void fresh() { d = new Drive(); t = 1_000_000; v = 0; km = 142380; tank = 42.5; step = 200; tyre = 1; coarse = false; }
    static final long NEXT = 9_000_000_000L;   // long after
    static void near(String what, double got, double want, double off) {
        if (!(Math.abs(got - want) <= off)) throw new AssertionError(what + " : " + got + " au lieu de " + want + " +- " + off);
    }
    static void yes(String what, boolean b) { if (!b) throw new AssertionError(what); }

    /** 400 km of hills, the float swinging by 3 litres with the slope, parked askew, filled up once: the 24.6 l/100 seen in the car (1 January 2027) came from adding these swings up. */
    static void hills(int seed) {
        java.util.Random r = new java.util.Random(seed);
        fresh(); step = 600; double x = 0, burnt = 0, phase = r.nextDouble() * 6; int stops = 0;
        while (x < 400) {
            double slope = .03 * (Math.sin(x / .25 + phase) + Math.sin(x / .6) * .8 + Math.sin(x / 1.7) * .5), use;
            v = 60 + 30 * Math.sin(x / 2.3); t += step; x += v / 6000; use = v / 6000 * .065 * Math.max(.1, 1 + slope * 14); tank -= use; burnt += use;
            int g = v < 45 ? 3 : v < 60 ? 4 : v < 75 ? 5 : 6;
            d.frame(frame(rpm(g), Math.round(v), 14, (int) (km + x), (int) (tank + 60 * slope)), t);
            if (x > 20 * (stops + 1)) {
                if (++stops == 11) tank += 30;
                d.stop(); t += 3_600_000; double lean = r.nextDouble() * .1 - .05;
                for (int i = 0; i < 100; i++) d.frame(frame(830, 0, 14, (int) (km + x), (int) (tank + 60 * lean)), t += step);
            }
            if (x > 150) { double real = 100 * burnt / x; near("moyenne en cote, km " + (int) x, d.average(), real, 1.3); near("autonomie en cote, km " + (int) x, d.range(t) / (tank / real * 100), 1, .3); }
        }
        near("moyenne en cote", d.average(), 100 * burnt / x, .5);
    }

    public static void main(String[] a) {
        for (int i = 0; i < 20; i++) hills(i);
        d = new Drive(); d.load("3;NaN;21;0;58.0;40.0;0,73.4,46.8,31.8,23.7,19.6;142000.0,0.0,20.0 142100.0,30.0,23.0 142229.0,58.0,33.0 ;1000;5000;300;90;80;200;3000;0;0;NaN", 2000);   // kept by 5.5
        near("memoire de la 5.5", d.average(), 100 * 13 / 229., .1);
        fresh();
        yes("rien recu", Float.isNaN(d.speed(t)) && d.range(t) < 0 && d.belt(t) < 0 && d.gear(t) == 0 && d.score(t) < 0 && !d.fuelAlert(t) && !d.batteryAlert(t));
        d.frame(new byte[]{2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, t);          // key just turned: nothing measured
        d.frame(null, t); d.frame(new byte[]{2}, t); d.frame(new byte[]{9, 9, 9}, t);
        yes("trame vide", Float.isNaN(d.speed(t)));

        d.frame(frame(2050, 87, 14.1, 142380, 42), t);
        near("vitesse", d.speed(t), 87, .01); near("regime", d.rpm(t), 2050, 0); near("volts", d.volts(t), 14.1, .01);
        near("km", d.km(t), 142380, 0); near("litres", d.litres(t), 42, 0);
        yes("silence", Float.isNaN(d.speed(t + 6000)));
        yes("batterie bonne", !d.batteryAlert(t));
        d.frame(frame(830, 0, 11.7, 142380, 42), t); yes("batterie faible", d.batteryAlert(t));
        d.frame(frame(830, 0, 11.9, 142380, 42), t); yes("batterie juste assez", !d.batteryAlert(t));
        d.frame(new byte[]{3, 64}, t); yes("batterie, dit par la voiture", d.batteryAlert(t));
        d.frame(new byte[]{3, 0}, t); yes("plus d'alerte", !d.batteryAlert(t)); d.frame(frame(2050, 87, 14.1, 142380, 42), t);

        d.frame(new byte[]{1, 32}, t); yes("tout va bien", d.belt(t) == 1 && d.washer(t) == 1 && d.brake(t) == 1 && !d.beltAlert(t));
        d.frame(new byte[]{1, (byte) 192}, t); yes("ceinture, lave-glace, frein", d.beltAlert(t) && d.washer(t) == 0 && d.brake(t) == 0);
        d.frame(frame(830, 0, 14.1, 142380, 9), t + 1000);
        yes("a l'arret, pas d'alerte", !d.beltAlert(t + 1000));

        for (float tr : new float[]{.95f, 1, 1.05f}) for (int g = 1; g <= 6; g++) {   // other tyres, or a dashboard that flatters
            fresh(); tyre = tr; v = 2300 / (RATIO[g - 1] * 8.5 * tr); go(4, 0, g, 6);
            yes("rapport " + g + " pneu " + tr + " -> " + d.gear(t), d.gear(t) == g);
        }

        fresh(); v = 90; go(5, 0, 6, 5);                                          // steady on the flat: 9.6 kW at the wheels
        near("puissance a 90", d.hp(t), 14.5, 2); near("conso a 90", d.instant(t), 4.2, .8); near("acceleration", d.g(t), 0, .002);
        go(3, 1, 6, 5);
        near("couple = puissance", d.nm(t), d.hp(t) * 7024 / d.rpm(t), 1); near("g", d.g(t), .102, .004);
        go(4, -1.5, 6, 0); near("pied leve", d.instant(t), 0, .2); near("puissance nulle", d.hp(t), 0, 0);
        yes("maximum garde", d.maxHp() > 40 && d.maxRpm() > 1500); d.start(NEXT); near("maximum remis a zero", d.maxHp() + d.maxRpm(), 0, 0);

        for (int every : new int[]{50, 100, 200}) {                               // foot down, foot off: the dials have to follow at once
            fresh(); step = every; v = 60; go(4, 0, 4, 5); float calm = d.hp(t);
            go(.4, 1.5, 4, 8); float soon = d.hp(t); go(2, 1.5, 4, 8);
            yes("puissance en 0,4 s, trame " + every + " : " + calm + " " + soon + " " + d.hp(t), soon - calm > .75 * (d.hp(t) - calm));
            go(.4, -1, 4, 0); near("pied leve en 0,4 s, trame " + every, d.hp(t), 0, 1);
        }

        fresh(); v = 90;                                                          // 5 % up: the altitude makes the difference
        for (int i = 0; i < 25; i++) { go(1, 0, 6, 5); d.altitude(100 + i * 25 * .05 + (i % 2 == 0 ? 1 : -1), t); }
        near("cote de 5 %", d.hp(t), 14.5 + 1650 * 9.81 * .05 * 25 / 735.5, 6);

        for (int every : new int[]{100, 200, 500}) {                               // 0 to 100 at a steady 2.7 m/s²: 10.29 s
            fresh(); step = every; go(3, 0, 0, 0); go(6, 2.7, 2, 6);
            yes("defile", d.hundred.running(t)); near("en direct", d.hundred.value(t), 6, .4);
            go(6, 2.7, 4, 6);
            near("0 a 100, une trame toutes les " + every, d.hundred.value(t), 100 / 3.6 / 2.7, every / 1000. + .05);
            yes("fini", !d.hundred.running(t));
        }
        go(8, -4, 4, 0); go(3, 0, 0, 0);
        float kept = d.hundred.value(t);
        go(5, .9, 2, 6); yes("depart tranquille", !d.hundred.running(t)); near("ancien temps garde", d.hundred.value(t), kept, 0);
        go(8, -3, 2, 0); go(3, 2.7, 2, 6); yes("repart", d.hundred.running(t));
        go(1, -3, 2, 0); yes("abandon", !d.hundred.running(t)); near("ancien temps revenu", d.hundred.value(t), kept, 0);
        fresh(); go(60, 0, 0, 0); yes("moyenne avant le depart", Float.isNaN(d.mean(t)));     // 60 s standing do not count, stops on the way do
        v = 60; go(60, 0, 4, 6); near("vitesse moyenne", d.mean(t), 60, 1); v = 0; go(60, 0, 0, 0); near("avec un arret", d.mean(t), 30, 1);
        yes("silence, moyenne", Float.isNaN(d.mean(t + 6000))); d.start(NEXT); yes("nouveau trajet", Float.isNaN(d.mean(t)));
        String s = null;
        fresh(); step = 500; v = 100; go(300, 0, 6, 6);                            // 8 km
        yes("trop tot", Float.isNaN(d.average()) && d.range(t) < 0); go(1200, 0, 6, 6);
        go(5400, 0, 6, 6);
        near("moyenne", d.average(), 6, .35); near("autonomie", d.range(t), d.litres(t) / 6. * 100, 40); near("conso recalee", d.instant(t), 6, .6);
        s = d.save(1000);
        Drive old = d;
        d = new Drive(); d.load(s, 1000); near("moyenne relue", d.average(), old.average(), .05);
        yes("meme memoire", d.save(1000).equals(s));
        tank = 65.5; go(1800, 0, 6, 6); near("apres le plein", d.average(), 6, .5); go(5400, 0, 6, 6); near("plus loin", d.average(), 6, .35);
        float before = d.average();
        for (int i = 0; i < 40; i++) { double full = tank; tank += i % 2 == 0 ? 2 : -2; go(8, 0, 6, 6); tank = full; }   // bends: the level swings
        near("virages", d.average(), before, .3);
        for (String bad : new String[]{null, "", "2;", "2;x;y;z;1;2;3;4;5", "2;a", s.substring(0, s.length() / 2)}) new Drive().load(bad, 0);

        fresh(); go(2, 0, 0, 0); near("note de depart", d.score(t), 100, 0);
        go(12, 1.5, 3, 6); near("depart un peu vif", d.score(t), 92, 6);
        go(3, -7, 3, 0); yes("gros freinage " + d.score(t), d.score(t) < 85 && d.score(t) > 60);
        int low = d.score(t); v = 50; go(120, 0, 4, 6); yes("remonte en deux minutes " + low + " " + d.score(t), d.score(t) > low + (100 - low) / 2 && d.score(t) < 100);
        d.stop(); yes("contact coupe", Float.isNaN(d.speed(t)) && d.score(t) < 0); d.start(NEXT);
        yes(d.report(t), d.report(t).contains("Rythme"));
        // like the real car: a frame every 600 ms, speed to the km/h
        fresh(); step = 600; coarse = true; v = 50; go(6, 0, 4, 6);
        go(1.2, 2, 4, 8); near("acceleration en deux trames", d.g(t) * 9.81, 2, .5);
        near("vitesse entre deux trames", d.speedNow(t + 300), v + 2 * 3.6 * .3, 1); near("regime entre deux trames", d.rpmNow(t + 300), (v + 2.16) * RATIO[3] * 8.5, 60);
        yes("jamais plus loin qu'une trame", d.speedNow(t + 4000) < v + 8);
        go(6, 0, 4, 6); near("vitesse stable, chiffre stable", d.speedNow(t + 500), d.speed(t), .01);
        go(20, -2, 4, 0); near("arret", d.speedNow(t + 500), 0, 0);
        fresh(); go(4, 1, 2, 6); v = 40; go(4, 0, 2, 6); int mid = (int) (40 * 8.5 * 7);   // caught half way from 2 to 3
        d.frame(frame(mid, 40, 14.1, 142380, 42), t += 200); yes("passage annonce " + d.gear(t), d.gear(t) == 3);
        // the trip goes on after a restart of the launcher, not the next day
        fresh(); v = 60; go(100, 0, 4, 6); go(2, -5, 4, 0); float mean = d.mean(t); int note = d.score(t); String kept2 = d.save(1000);
        d = new Drive(); d.load(kept2, 60_000); d.frame(frame(1500, 40, 14.1, 142381, 42), t + 1000); near("trajet repris", d.mean(t + 1000), mean, .5); near("note reprise", d.score(t + 1000), note, 0);
        d = new Drive(); d.load(kept2, 90_000_000); d.frame(frame(1500, 40, 14.1, 142381, 42), t + 1000); yes("autre trajet", Float.isNaN(d.mean(t + 1000)) && d.score(t + 1000) == 100);
        // the note tells quiet driving from hard driving
        fresh(); for (int i = 0; i < 20; i++) { go(10, 1, 3, 6); go(20, 0, 4, 6); go(10, -1, 3, 0); } int calm2 = d.score(t);
        fresh(); for (int i = 0; i < 20; i++) { go(5, 2.6, 2, 9); go(20, 0, 3, 6); go(3.5, -3.7, 2, 0); } int hard2 = d.score(t);
        System.out.println("note : souple " + calm2 + ", brusque " + hard2); yes("notes", calm2 > 95 && hard2 < 80);
        // hills: 5 % up over 1 km, flat, 4 % down over 500 m, with an altitude that wanders like that of a GPS
        java.util.Random dice = new java.util.Random(5);
        fresh(); step = 600; coarse = true; v = 50; float wander = 0; double h = 80;
        yes("pas encore de pente", Float.isNaN(d.slope(t)) && Float.isNaN(d.climbed(t)) && Float.isNaN(d.highest(t)));
        double[][] road = {{1000, .05}, {600, 0}, {500, -.04}, {800, 0}};
        for (double[] part : road) {
            double end = 0; float worst = 0; int late = 0;
            while (end < part[0]) {
                go(1.2, 0, 4, 6); end += v / 3.6 * 1.2; h += v / 3.6 * 1.2 * part[1];
                wander = wander * .97f + (float) dice.nextGaussian() * .35f;
                d.altitude(h + wander, t);
                if (end > 200) worst = Math.max(worst, Math.abs(d.slope(t) - (float) part[1] * 100)); else if (Math.abs(d.slope(t) - part[1] * 100) > 1.5) late = (int) end;
            }
            System.out.println("pente " + part[1] * 100 + " % : juste après " + late + " m, écart au plus " + worst);
            yes("pente affichée", worst < 2.2);
        }
        near("montée", d.climbed(t), 50, 7); near("descente", d.descended(t), 20, 7); near("point le plus haut", d.highest(t), 130, 4);
        float climbed = d.climbed(t), gone = d.descended(t);
        v = 50; for (int i = 0; i < 40; i++) { go(1.2, 0, 4, 6); d.altitude(h + (i > 9 && i < 20 ? -300 : 0), t); }   // the GPS is lost and says anything for a while
        near("saut du GPS", d.climbed(t) + d.descended(t), climbed + gone, 8.1); yes("pente après le saut", Math.abs(d.slope(t)) < 1.5);
        climbed = d.climbed(t); gone = d.descended(t);
        v = 0; for (int i = 0; i < 600; i++) { go(1.2, 0, 0, 0); wander = wander * .97f + (float) dice.nextGaussian() * 1.2f; d.altitude(h + wander, t); }   // 12 min in a jam, a bad sky
        near("à l'arrêt rien ne monte", d.climbed(t) + d.descended(t), climbed + gone, .01);
        String trip = d.save(1000); Drive again = new Drive(); again.load(trip, 2000); again.frame(frame(1500, 40, 14.1, 142381, 42), t);
        near("montée reprise", again.climbed(t), climbed, .01); near("sommet repris", again.highest(t), d.highest(t), .01);
        again = new Drive(); again.load(trip.substring(0, trip.lastIndexOf(';', trip.lastIndexOf(';', trip.lastIndexOf(';') - 1) - 1)), 2000); yes("ancienne mémoire", Float.isNaN(again.highest(t)));
        yes("GPS perdu", Float.isNaN(d.slope(t + 11_000))); d.start(NEXT); yes("nouveau trajet, montée", Float.isNaN(d.climbed(t)));
        near("mer", Drive.sea("$GNGGA,123519,3334.03,N,00735.00,W,1,08,0.9,54.4,M,46.9,M,,*47"), 54.4, .01);
        for (String no : new String[]{null, "", "$GPRMC,1,2", "$GNGGA,1,,,,,0,,,,,,,,*47", "$GNGGA,1,2", "$GNGGA,1,2,N,3,W,1,8,1,x,M,4,M,,"}) yes("pas la mer " + no, Float.isNaN(Drive.sea(no)));
        // the engine stops: at 0 for a moment, or a box that goes quiet; once, never while driving. No Start-Stop on this car
        fresh(); step = 600; v = 0; go(3, 0, 0, 1); yes("moteur en marche", d.ran() && !d.stopped(t + 1700));
        yes("muette", d.stopped(t + 3100) && !d.stopped(t + 3200));
        go(3, 0, 0, 1); yes("reparti", d.ran()); t += 600; d.frame(frame(0, 0, 12.4, 142381, 42), t); yes("trop tôt", !d.stopped(t + 600));
        t += 1000; d.frame(frame(0, 0, 12.4, 142381, 42), t); yes("0 tr/min", d.stopped(t) && !d.stopped(t + 5000));
        go(3, 0, 0, 1); t += 600; d.frame(frame(0, 0, 12.4, 142381, 42), t); t += 600; d.frame(frame(830, 0, 14.1, 142381, 42), t); yes("calé puis relancé", !d.stopped(t + 1000));
        fresh(); step = 600; v = 50; go(3, 0, 4, 5); yes("muette en roulant", !d.stopped(t + 20_000));
        fresh(); d.frame(frame(0, 0, 12.4, 142381, 42), t); yes("contact sans démarrer", !d.stopped(t + 20_000));
        // the trip goes on after a stop of less than two hours, launcher asleep or restarted, as in the car's own computer
        fresh(); v = 60; go(200, 0, 4, 6); d.altitude(100, t); go(60, 0, 4, 6); float m1 = d.mean(t); String cut = d.save(50_000_000); d.stop();
        d.start(50_000_000 + 7_100_000); t += 7_100_000; v = 60; go(1, 0, 4, 6); near("arret d'une heure 58, moyenne", d.mean(t), m1, 1);
        d.save(60_000_000); d.stop(); d.start(60_000_000 + 7_300_000); t += 7_300_000; go(1, 0, 4, 6); yes("arret de deux heures", Float.isNaN(d.mean(t)) && d.score(t) == 100);
        Drive e = new Drive(); e.load(cut, 50_000_000 + 3_600_000); e.start(50_000_000 + 3_605_000); e.frame(frame(1500, 60, 14.1, 142381, 42), t); near("ecran redemarre, une heure", e.mean(t), m1, 1);
        e = new Drive(); e.load(cut, 50_000_000 + 7_300_000); e.start(50_000_000 + 7_305_000); e.frame(frame(1500, 60, 14.1, 142381, 42), t); yes("ecran redemarre, deux heures", Float.isNaN(e.mean(t)));
        for (int l : new int[]{9, 8}) { e = new Drive(); e.frame(frame(830, 0, 14.1, 142381, l), t); yes("reserve " + l, e.fuelAlert(t) == (l == 8)); }
        System.out.println("conduite OK");
    }
}
