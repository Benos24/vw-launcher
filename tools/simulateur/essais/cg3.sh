# ouverture de ZLINK (ou de l'horloge) depuis Conduite, filmee, deux fois ; 70 s apres acc ON pour que l'appli du demarrage soit passee. cg3.sh nom [charge]
. /data/local/tmp/lib.sh; logcat -c; home; b --ei rouler 1 --ei rythme 600 --ez gros true; t 247 44; sleep 2; command screenrecord --time-limit 16 --bit-rate 12000000 $PWD/cg3.mp4 & R=$!; sleep 1
K=""; i=0; while [ $i -lt ${2:-0} ]; do (while :; do :; done) & K="$K $!"; i=$((i+1)); done
for i in 1 2; do am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 2.5; input keyevent HOME; sleep 2.2; t 247 44; sleep 2; done
[ -n "$K" ] && kill $K; wait $R; t 247 44; sleep 1; home; s cg3_fin; fin
