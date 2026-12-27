# date et temperature en haut : 0 rien, 1 date, 2 temperature, 3 les deux (applis a gauche), 4 = les deux applis a droite, 5 = temperature applis a droite ; 6 reglages
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
G=$(grep -c 'apps_left" value="true' $X)
un() { input keyevent HOME; sleep .3; kill -STOP $(pidof $P); mets int top_info $2; mets boolean apps_left $3; mets boolean day $4; mets int accent -13709074; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 4; for i in 1 2 3; do input swipe 300 300 900 300 160; sleep .5; done; sleep 1; s sk8_$1; }
un 0 0 true true; un 1 1 true true; un 2 2 true false; un 3 3 true true; un 4 3 false false; un 5 2 false true; un 6 0 $([ $G = 1 ] && echo true || echo false) true
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 690 52; sleep 1; s sk8_7; fin
