# siege chauffant : memoire pendant le trajet, et images en retard sur le trajet seul
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; mem() { dumpsys meminfo $P | awk -v n="$1" '/TOTAL PSS/{print n, int($3/1024), "Mo"}'; }; input keyevent HOME; sleep 1; acc ON; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; air "00 10 11 13 00 00"; sleep 3; mem repos
air "40 54 0B 13 00 00"; sleep 5; dumpsys gfxinfo $P reset >/dev/null; air "40 54 0B 13 00 30"; sleep 4; dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:" | head -2; sleep 5
air "40 54 0B 13 00 00"; sleep 5; air "40 54 0B 13 00 30"; sleep .9; mem siege_debut; sleep .4; mem siege_milieu; sleep 6; mem apres; sleep 5; mem fermee; logcat -d | grep -E "W VW" | tail -3; fin
