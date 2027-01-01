# les dix trajets de la clim en gros plan : cl8.sh nom 1|2 ; photos nom_X, images en retard, erreurs
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; g() { air "$2"; sleep $3; s $N$1; sleep 4; }; N=$1_; logcat -c; input keyevent HOME; sleep 1; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true
if [ $2 = 1 ]; then air "00 10 11 13 00 00"; sleep 3; dumpsys gfxinfo $P reset >/dev/null; g O "40 54 11 13 00 00" 2.4; g R "40 54 15 15 00 00" 1.7; g P "40 34 15 15 00 00" 1.7; g B "40 54 15 15 00 00" 1.7; g V "40 94 15 15 00 00" 1.7
else air "40 94 15 15 00 00"; sleep 4; dumpsys gfxinfo $P reset >/dev/null; g W "40 94 15 15 80 00" 1.7; g C "60 54 15 15 00 00" 1.8; g L "40 54 15 15 40 00" 2.3; air "00 54 15 15 00 00"; sleep 1; g F "40 54 15 15 00 00" 1.7; g A "58 54 15 15 00 00" 3; fi
dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:" | head -2; dumpsys meminfo $P | awk '/TOTAL PSS/{print int($3/1024), "Mo"}'; logcat -d | grep -E "W VW" | tail -3; fin
