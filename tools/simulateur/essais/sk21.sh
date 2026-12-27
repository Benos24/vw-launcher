# heure et Wi-Fi : 1 et 2 seuls (jour / nuit), 3 date et temperature, 4 applis a droite et seuls, 5 apercu
. /data/local/tmp/lib.sh; . ./reglage.sh; logcat -c
v() { for i in 1 2; do input swipe 300 300 900 300 160; sleep .6; done; }
input keyevent HOME; sleep 1; v; s sk21_1; t 1083 676; sleep 1.2; s sk21_2; t 1083 676
am start -W -n $P/.SettingsActivity >/dev/null; sleep 2; s sk21_5
regle '    <int name="top_info" value="3" />' top_info; v; s sk21_3
regle '' top_info; regle '    <boolean name="apps_left" value="false" />' apps_left; v; s sk21_4
regle '    <boolean name="apps_left" value="true" />' apps_left; fin
