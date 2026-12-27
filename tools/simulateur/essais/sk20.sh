# logo Wi-Fi : 1 connecte, 2 coupe, 3 coupe dans l'autre mode, 4 reconnecte
. /data/local/tmp/lib.sh; logcat -c
input keyevent HOME; sleep 1; for i in 1 2; do input swipe 300 300 900 300 160; sleep .6; done; s sk20_1
svc wifi disable; svc data disable; sleep 3; s sk20_2; t 1083 676; sleep 1.2; s sk20_3
svc wifi enable; svc data enable; i=0; while [ $i -lt 15 ] && ! dumpsys connectivity 2>/dev/null | grep -q "Active default network: [0-9]"; do sleep 1; i=$((i+1)); done; sleep 2; s sk20_4; t 1083 676; fin
