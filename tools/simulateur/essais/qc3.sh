# combien de temps la carte met a revenir dans sa tuile apres le plein ecran (photos toutes les 0,4 s environ, sans film)
. /data/local/tmp/lib.sh; logcat -c; ms() { read u r < /proc/uptime; echo ${u%.*}${u#*.}0; }
for p in 0 1; do page $p; sleep 3; t 1200 44; sleep 1; t 560 212; sleep 2.5; input keyevent HOME; a=$(ms); for i in 1 2 3 4 5 6 7 8; do s qc3_$p$i; echo "$p$i : $(( $(ms)-a )) ms"; done; done; fin
