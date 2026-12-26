# gestes en rafale sur Performance, porte ouverte par-dessus, puis launcher sans service ni autorisation (pages dans sa propre fenetre)
. /data/local/tmp/lib.sh; logcat -c; rm -f pu*.png; page 0; b --ei rouler 1 --ei rythme 600 --ez gros true; t 899 676; sleep .6
for i in 1 2 3 4 5 6; do input swipe 640 420 640 230 60; input swipe 235 250 235 420 60; input swipe 1045 420 1045 230 60; input swipe 800 400 400 400 60; input swipe 640 420 640 230 60; input swipe 400 400 800 400 60; done; sleep 1.2; s pu1; grep -o 'perf_gauges">[0-9]*' $X
t 899 676; t 899 676; t 1123 44; t 899 676; sleep 1.2; s pu2; b --ei boite 65 --es octets "01 21"; sleep 1.2; s pu3; b --ei boite 65 --es octets "01 20"; sleep 2; input keyevent HOME; sleep 1.5; s pu4
settings put secure enabled_accessibility_services ''; appops set $P SYSTEM_ALERT_WINDOW deny; sleep 1; am start -n com.tw.radio/.A >/dev/null 2>&1; sleep 1.5; input keyevent HOME; sleep 4; s pu5; t 899 660; sleep 1.5; s pu6; input swipe 300 400 900 400 200; sleep 1.2; s pu7; t 899 660; sleep .8; t 899 660; sleep 1.5; s pu8
appops set $P SYSTEM_ALERT_WINDOW allow; settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 2; fin
