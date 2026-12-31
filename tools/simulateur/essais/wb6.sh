# nuit/jour, ouvrir la radio, revenir, balayer : en boucle, cherche un blocage. wb6.sh tours
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 2 --ei etat 0 --ei rythme 600 --ez gros true; home; i=0
while [ $i -lt $1 ]; do t 1092 676; sleep .8; t 480 44; sleep 1; input swipe 300 400 900 400 160; sleep .5; input keyevent HOME; sleep 1; input swipe 1000 200 300 200 200; sleep .5; input swipe 300 400 900 400 160; sleep .5; i=$((i+1)); done
echo "$1 tours, pire attente du launcher : $(dumpsys gfxinfo $P | grep -E '99th percentile' | head -1)"; fin
