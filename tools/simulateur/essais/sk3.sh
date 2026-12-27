# tuile CarPlay et page voiture : $1 jour, $2 couleur, $3 nom, $4 fond noir. sk3_nom_1 titre court, 2 long, 3 sans titre, 4 page voiture, 5 apres le bouton jour/nuit
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
m() { am broadcast -a fausse.morceau --es titre "$1" --es artiste "$2" --ei duree 200000 --ei position 65000 --ei etat 1 >/dev/null; sleep 1; }
input keyevent HOME; sleep .5; kill -STOP $(pidof $P); mets boolean day $1; mets int accent $2; mets boolean bg_black $4; kill -9 $(pidof $P); sleep .5; input keyevent HOME; sleep 7
s sk3_$3_4; t 1083 676; sleep 1.2; s sk3_$3_5; t 1083 676; sleep 1; input swipe 300 300 900 300 160; sleep .8
am broadcast -a fake --ei src 0 >/dev/null; b --ei source 0; $Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; sleep 4; s sk3_$3_3
m Zahri Inkonnu; s sk3_$3_1; m "Un nom de morceau beaucoup trop long" "Un autre artiste"; s sk3_$3_2
$Z DISCONNECT >/dev/null; fin
