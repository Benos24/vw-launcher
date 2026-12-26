# contact mis pendant Performance (Color s'ouvre derriere), apercus du theme, puis sans service ni autorisation
. /data/local/tmp/lib.sh; logcat -c; rm -f pi*.png; page 0; b --ei rouler 50 --ei rythme 600 --ez gros true; t 899 676; sleep 1; acc OFF; sleep .5; acc ON; for i in 1 2 3 4 5 6 7; do sleep 1.7; dumpsys activity activities | grep -m1 -o 'topResumed.*u0 [^ ]*' | sed 's/.*u0 //'; done | uniq; s pi1; sleep 2; s pi2
t 899 676; sleep 1; set1; t 128 125; sleep .5; t 536 51; sleep 1.2; s pi3; input keyevent HOME; sleep 2
settings put secure enabled_accessibility_services ''; appops set $P SYSTEM_ALERT_WINDOW deny; sleep 1; am start -n com.tw.radio/.A >/dev/null 2>&1; sleep 1.5; input keyevent HOME; sleep 9; s pi4
appops set $P SYSTEM_ALERT_WINDOW allow; settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 2; fin
