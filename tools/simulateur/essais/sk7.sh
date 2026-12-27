# ombres, Conduite, Etat : $1 jour, $2 couleur, $3 nom. sk7_nom_1 accueil voiture, 2 Conduite, 3 Etat, 4 tuiles
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
input keyevent HOME; sleep .5; kill -STOP $(pidof $P); mets boolean day $1; mets int accent $2; mets int top_info ${4:-0}; kill -9 $(pidof $P); sleep .5; input keyevent HOME; sleep 6
home; input swipe 900 300 300 300 160; sleep 1.3; s sk7_$3_1; input swipe 900 300 300 300 160; sleep 1.3; s sk7_$3_2; t 763 121; sleep 1.2; s sk7_$3_3; page 0; s sk7_$3_4; fin
