# page Performance avec le reste : marche arriere, menu, volume, fenetre des portes, appli puis retour, Accueil, balayage depuis les tuiles, choix garde apres un arret
. /data/local/tmp/lib.sh; logcat -c; rm -f px*.png; page 0; b --ei rouler 1 --ei rythme 600 --ez gros true; t 899 676; sleep 1.2; input swipe 1045 420 1045 200 200; sleep 1.2
rev 1; sleep 1; s px1; rev 0; sleep 1; s px2; t 1216 44; sleep 1; s px3; t 640 676; sleep .8; b --ei vol 12; sleep .5; s px4; sleep 3
am start -n com.tw.radio/.A >/dev/null 2>&1; sleep 2; input keyevent HOME; sleep 2.5; s px5; t 899 676; sleep 1.2; t 640 676; sleep .8; s px6
t 899 676; sleep 1; input swipe 300 400 900 400 200; sleep 1.2; s px7; grep -o 'perf_gauges">[0-9]*' $X
t 899 676; sleep 1; kill $(pidof $P); sleep 5; input keyevent HOME; sleep 2; t 899 676; sleep 1.5; s px8; t 899 676; fin
