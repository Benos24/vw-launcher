# maquettes de couleurs : $1 = fond (0 studio 1 anthracite 2 teinte), $2 couleur, $3 jour, $4 nom ; accueil + page voiture
. /data/local/tmp/lib.sh; logcat -c
input keyevent HOME; sleep 1; kill -STOP $(pidof $P)
grep -vE 'name="(day|accent|ground|bg_black)"' $X | sed "s#</map>#    <boolean name=\"day\" value=\"$3\" />\n    <int name=\"accent\" value=\"$2\" />\n    <int name=\"ground\" value=\"$1\" />\n</map>#" > x.xml; sync; cat x.xml > $X; sleep .3; cat x.xml > $X
kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 7; s uc_$4_1; input swipe 900 300 300 300 160; sleep 1.5; s uc_$4_2; fin
