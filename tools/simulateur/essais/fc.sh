. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }; q() { settings put system $1 $2; }
pick() { set1; t 128 125; sleep .4; t 1050 51; sleep .8; t $1 $2; sleep .7; }
for x in 390 640 880; do pick $x 410; done; s fc01_reglage; q SYSTEM_FRONT_FRADAR 1; pick 640 546; s fc02_origine; t 640 410; sleep .5; input keyevent HOME; sleep 1.5; home
f 33 "45 74 05 0a 02"; sleep 1; s fc03_bandeau; t 1092 676; sleep .7; t 1092 676; sleep 1; f 34 "00 03 04 07"; sleep 1; s fc04_radar; sleep 3; f 65 "01 3f"; sleep 1; s fc05_tout_ouvert; f 65 "01 20"; sleep 1.6
t 1092 676; sleep 1; f 33 "40 11 00 1f 00"; sleep 1; s fc06_jour_bandeau; am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 2; f 33 "00 10 0a 0a 00"; sleep 1; s fc07_eteinte_appli; f 23 "00"; f 35 "02 05 00 00"; sleep .8; s fc08_avant_appli; sleep 3; input keyevent HOME; sleep 1.5; t 1092 676; sleep .8
for x in 390 640 880; do pick $x 200; done; input keyevent HOME; sleep 1.5; q AIR_POPUP_WINDOW 4; f 33 "45 74 05 0a 02"; sleep 1.2; s fc09_a_1s2; sleep 1.6; s fc10_a_2s8; q AIR_POPUP_WINDOW 0
acc ON; sleep 9.6; f 65 "01 21"; sleep 1.2; s fc11_demarrage; sleep 3; s fc12_apres; f 65 "01 20"; sleep 1.5; fin; logcat -d -s FAUXTW | grep -c 198
