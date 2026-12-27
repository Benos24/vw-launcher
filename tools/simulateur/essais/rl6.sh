# radar : boutons Fermer et Son, traits qui glissent. $1 = choix (reglages photographies) | film nom (approche filmee, son coupe puis Fermer) ; $2 = nom ; $3 $4 = haut-parleur ; $5 $6 = croix ; $7 = appli pour la petite fenetre
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0
rad() { b --ei message 1287 --es octets "$1"; }
case "$1" in choix) set1; i=0; while [ $i -lt 9 ]; do s choix_$i; input swipe 900 600 900 160 500; sleep .5; i=$((i+1)); done;;
film) if [ -n "$7" ]; then monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2.5; else page 1; fi
rad "FF FF FF FF 64 FF FF FF FF 64"; command screenrecord --time-limit 12 --bit-rate 12000000 $F/rl6_$2.mp4 & R=$!; sleep 1.3
for v in 58 4C 40 34 28 1C 10 06; do rad "FF $v 5A FF 64 FF FF FF FF 64"; sleep .3; done; s ${2}_1
t $3 $4; sleep .3; rad "FF 10 5A FF 64 FF FF FF FF 64"; sleep .5; s ${2}_2; t $3 $4; sleep .3; rad "FF 20 5A FF 64 FF FF FF FF 64"; sleep .5; s ${2}_3
t $5 $6; sleep .8; s ${2}_4; wait $R; input keyevent HOME;; esac
fin
