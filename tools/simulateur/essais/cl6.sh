# clim et portes redemandées pile pendant que la page s'efface : l'image doit continuer à vivre
. /data/local/tmp/lib.sh; m() { b --ei message $1 --es octets "$2"; }; W=$(settings get system AIR_POPUP_WINDOW); settings put system AIR_POPUP_WINDOW 4; logcat -c; input keyevent HOME; sleep 2
n=0; for d in 1.80 1.86 1.90 1.94 1.98 2.02 2.06 2.10 2.14 2.18 2.24 2.40; do n=$((n+1)); m 1289 "40 54 0B 19 00 00"; sleep $d; m 1289 "40 34 0B 19 00 00"; sleep 1.0; screencap -p r${n}_1.png; sleep .25; screencap -p r${n}_2.png; sleep 2.2; done
[ "$W" = null ] && settings delete system AIR_POPUP_WINDOW || settings put system AIR_POPUP_WINDOW $W
for d in 2.6 2.9 3.1 3.3; do m 1285 "40"; sleep 2; m 1285 "00"; sleep $d; n=$((n+1)); m 1285 "80"; sleep .5; screencap -p r${n}_1.png; sleep .1; screencap -p r${n}_2.png; sleep 1; m 1285 "00"; sleep 4; done
logcat -d | grep -E "FATAL|AndroidRuntime|W VW" | head -5; settings get system AIR_POPUP_WINDOW; fin
