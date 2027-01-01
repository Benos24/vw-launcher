# clim : le siège juste après la lunette (l'image restait figée)
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; logcat -c; input keyevent HOME; sleep 1; air "40 54 0B 19 00 00"; sleep 9; air "40 54 0B 19 40 00"; sleep 8; s s1; air "40 54 0B 19 00 00"; sleep 1; s s2; air "40 54 0B 19 00 30"; for i in 3 4 5 6; do sleep 1.2; s s$i; done; sleep 3; air "40 34 0B 19 00 30"; sleep 2; s s7
logcat -d | grep -E "VW|AndroidRuntime|Adreno|EGL|GL " | tail -20; fin
