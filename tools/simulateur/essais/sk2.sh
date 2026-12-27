# porte ouverte au demarrage : une photo toutes les ~0,5 s apres la relance (service d'accessibilite absent 16 s, comme apres un plantage)
. /data/local/tmp/lib.sh; logcat -c
b --ei message 1285 --es octets "00"; input keyevent HOME; sleep 1; kill -9 $(pidof $P); sleep .3; input keyevent HOME
for i in 1 2 3 4 5 6; do b --ei message 1285 --es octets "$1" & sleep .45; screencap -p > sk2_$i.png; cut -d' ' -f1 /proc/uptime; done; wait
dumpsys window windows | grep -E "Window #|ty=" | grep -A1 "passat" | grep -c "ty="; sleep 14; screencap -p > sk2_7.png; b --ei message 1285 --es octets "00"; fin
