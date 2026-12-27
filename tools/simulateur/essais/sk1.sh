# les 4 choix de la 5.4 : $1 jour, $2 couleur, $3 nom. sk_nom_1 accueil, 2 page voiture, 3 grande porte, 4 petite porte
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
for k in AIR_POPUP_WINDOW SYSTEM_DOOR2; do settings put system $k 0; done
input keyevent HOME; sleep 1; kill -STOP $(pidof $P); mets boolean day $1; mets int accent $2; kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 9
s sk_$3_1; input swipe 900 300 300 300 160; sleep 1.3; s sk_$3_2
b --ei message 1285 --es octets "A8"; sleep 1.4; s sk_$3_3; b --ei message 1285 --es octets "00"; sleep 2.6
monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2; b --ei message 1285 --es octets "A8"; sleep 1.4; s sk_$3_4; b --ei message 1285 --es octets "00"; sleep 1; input keyevent HOME; fin
