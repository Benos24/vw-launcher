# titre en Sarabun : 1 et 2 jour / nuit, 3 texte long avec accents, 4 apercu des reglages
. /data/local/tmp/lib.sh; . ./reglage.sh; logcat -c
v() { input swipe 900 300 300 300 160; sleep 1.2; }
input keyevent HOME; sleep 1; v; s sk15_1; t 1083 676; sleep 1.2; s sk15_2; t 1083 676; sleep 1
regle '    <string name="car_title">Bonne journée à toute la famille Ç</string>' car_title; v; s sk15_3
regle '' car_title
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 1174 153; sleep 1; s sk15_4; input keyevent HOME; fin
