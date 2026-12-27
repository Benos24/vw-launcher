# fatigue le simulateur comme de vrais essais (gestes, fenetres, films, photos) et mesure toutes les 3 min : endurance.sh minutes
. "$(dirname "$0")/commun.sh"; fin=$(( $(date +%s) + ${1:-33}*60 )); d=$(date +%s)
cat > $O/fatigue.sh <<'D'
. /data/local/tmp/lib.sh; f=$(( $(date +%s) + 110 )); while [ $(date +%s) -lt $f ]; do
screenrecord --time-limit 8 --bit-rate 12000000 fat.mp4 & home; for x in 1 2 3; do input swipe 1000 400 300 400 200; sleep .3; input swipe 300 400 1000 400 200; sleep .3; done; wait
b --ei boite 33 --es octets "01 01 02 03 04"; sleep 1; set1; input keyevent HOME; sleep .5; for x in 1 2 3; do screencap -p > f$x.png; done; done; rm -f fat.mp4 f1.png f2.png f3.png
D
envoie "$O/fatigue.sh"
while [ $(date +%s) -lt $fin ]; do timeout 150 $A shell sh $T/fatigue.sh >/dev/null 2>&1; n=$(( ($(date +%s)-d)/60 )); bash "$E/mesure.sh" "endurance_${n}min" | tr '\n' '|' | cut -c1-520; echo; nvidia-smi --query-gpu=memory.used,utilization.gpu,temperature.gpu --format=csv,noheader 2>/dev/null; done; bash "$E/sain.sh"; $A shell '. /data/local/tmp/lib.sh; fin'
