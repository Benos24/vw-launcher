# fluidité de la clim 3D, bouton par bouton (pas de film : il fausse la mesure). cl4.sh 1|2
. /data/local/tmp/lib.sh; logcat -c; tard() { logcat -d -s VWC | tail -1 | grep -oE "late [0-9]+" | cut -c6-; }
a() { l0=$(tard); dumpsys gfxinfo $P reset >/dev/null; b --ei message 1289 --es octets "$2"; sleep $3; echo "$1 : pas en retard $(( $(tard) - ${l0:-0} )) sur $(($3*60)) ; page $(dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|99th|Number Missed" | sed -n 1,4p | cut -d: -f2 | tr '\n' ' ')"; }
input keyevent HOME; sleep 2
if [ $1 = 1 ]; then a ouvre0 "00 54 0B 19 00 00" 2; a ouverture "40 54 0B 19 00 00" 6; a pieds "40 34 0B 19 00 00" 6; a vitre "40 94 0B 19 00 00" 7; a degivrage "40 94 0B 19 80 00" 7; a lunette "40 94 0B 19 C0 00" 7
else a rappel "40 54 0B 19 00 00" 7; a recyclage "60 54 0B 19 00 00" 6; a ac "20 54 0B 19 00 00" 5; a auto "38 54 0B 19 00 00" 7; a siege "38 54 0B 19 00 30" 5; a passager "38 54 0B 1F 00 30" 5; a arret "00 10 0B 1F 00 00" 4; fi
dumpsys meminfo $P | grep -E "TOTAL PSS|Graphics:|GL mtrack|EGL"; logcat -d | grep -E "FATAL|W VW" | head -3; fin
