# lancer plus d'une minute apres l'ouverture du launcher : touche Accueil, Retour, doigt sur Performance
. /data/local/tmp/lib.sh; logcat -c; n=0; f() { sleep 1.1; n=$((n+1)); s ht5_$n; }
input keyevent HOME; sleep 1; for i in 1 2; do input swipe 300 300 900 300 160; sleep .6; done
t 899 676; sleep 1; input keyevent HOME; f    # 1 tuiles
t 248 44; sleep 1; t 899 676; sleep 1; input keyevent BACK; f   # 2 tuiles
t 899 676; sleep 1; input swipe 300 300 900 300 160; f   # 3 voiture
t 248 44; sleep 1; t 899 676; sleep 1; t 899 676; f   # 4 voiture
fin
