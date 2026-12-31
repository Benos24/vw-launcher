# nuit / jour depuis la page des tuiles : delai entre l'appui (rond d'Android) et le changement. wa1.sh nom [charge = boucles qui occupent le processeur, pour imiter le poste]
. /data/local/tmp/lib.sh; logcat -c; settings put system show_touches 1; page 0; sleep 2.5; F=/data/local/tmp
K=""; i=0; while [ $i -lt ${2:-0} ]; do (while :; do :; done) & K="$K $!"; i=$((i+1)); done
command screenrecord --time-limit 10 --bit-rate 12000000 $F/wa1_$1.mp4 & R=$!; sleep 2; for i in 1 2 3; do t 1092 676; sleep 2.4; done; wait $R
[ -n "$K" ] && kill $K; grep -q 'name="day" value="true"' $X && t 1092 676; settings put system show_touches 0; sleep 1; s wa1; fin
