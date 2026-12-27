# retour d'une appli par la touche Accueil. $1 = 1 page voiture, 0 tuiles, p Performance ouverte
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
if [ $1 = p ]; then page 1; t 899 676; sleep 1.3; else page $1; sleep 1; fi
# jamais avec les Reglages d Android : ils masquent expres les fenetres des autres applis
monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 3
command screenrecord --time-limit 5 --bit-rate 12000000 $F/rl3_$1.mp4 & R=$!; sleep 1.3; input keyevent HOME; wait $R; fin
