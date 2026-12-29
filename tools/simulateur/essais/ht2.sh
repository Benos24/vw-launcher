# une seule fenetre a la fois, retour a la page de depart ; appuis pendant le mouvement. Une photo par etape.
. /data/local/tmp/lib.sh; logcat -c; n=0; f() { sleep 1.1; n=$((n+1)); s ht2_$n; }
input keyevent HOME; sleep 1; for i in 1 2; do input swipe 300 300 900 300 160; sleep .6; done
t 248 44; t 248 44; f                 # 1 tuiles
t 248 44; t 899 676; f                # 2 performance (prise pendant la descente)
t 248 44; t 899 676; t 248 44; f      # 3 Conduite
input swipe 900 300 300 300 160; f    # 4 Etat
t 899 676; f; t 899 676; f            # 5 performance, 6 tuiles
t 899 676; sleep 1; t 248 44; f; t 248 44; f    # 7 Conduite (Etat), 8 tuiles
t 899 676; f; input keyevent HOME; f  # 9 performance, 10 tuiles
t 899 676; sleep 1; input swipe 300 300 900 300 160; f   # 11 voiture (doigt)
t 248 44; sleep 1; t 899 676; sleep 1; t 899 676; f   # 12 voiture
t 899 676; t 157 44; f; t 157 44; f   # 13 voiture, 14 tuiles
t 248 44; sleep .8; t 157 44; f; t 899 676; sleep .15; t 899 676; f   # 15 voiture, 16 voiture
fin
