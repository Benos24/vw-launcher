# retour d'une autre appli par la touche Accueil, trois fois. wa2.sh nom page(0 tuiles, 1 voiture) [charge]
. /data/local/tmp/lib.sh; logcat -c; page $2; F=/data/local/tmp
command screenrecord --time-limit 16 --bit-rate 12000000 $F/wa2_$1.mp4 & R=$!; sleep 1
K=""; i=0; while [ $i -lt ${3:-0} ]; do (while :; do :; done) & K="$K $!"; i=$((i+1)); done
for i in 1 2 3; do am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 2.2; input keyevent HOME; sleep 2.4; done
[ -n "$K" ] && kill $K; wait $R; s wa2; fin
