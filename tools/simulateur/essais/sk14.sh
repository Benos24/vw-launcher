# titre au-dessus du toit : 1 et 2 texte par defaut (jour / nuit), 3 apercu des reglages, 4 texte long, 5 et 6 sans texte (fonds de maquette)
. /data/local/tmp/lib.sh; . ./reglage.sh; logcat -c
regle "    <string name=\"slot_bot3\">$P/.SettingsActivity</string>" slot_bot3; grep slot_bot3 $X
v() { input swipe 900 300 300 300 160; sleep 1; }
regle "$(printf '    <string name="car_title">\342\200\213</string>')" car_title; v; s sk14_5; t 1083 676; sleep 1.2; s sk14_6
regle '    <string name="car_title">Bonne route et bon voyage Amine</string>' car_title; v; s sk14_4
regle '' car_title; v; s sk14_1; t 1083 676; sleep 1.2; s sk14_2
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 1160 153; sleep 1; s sk14_3; input keyevent HOME; fin
