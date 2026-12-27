# fenetres dans une couleur : $1 jour, $2 couleur, $3 nom. fe_nom_1..6 : clim, porte, radar, volume appli, volume accueil musique, radio
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
f() { b --ei boite $1 --es octets "$2"; }
for k in SYSTEM_FRONT_FRADAR AIR_POPUP_WINDOW SYSTEM_DOOR2; do settings put system $k 0; done
kill -STOP $(pidof $P); mets boolean day $1; mets int accent $2; kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 4
f 65 "01 20"; f 33 "45 74 05 0a 02"; sleep 1.3; s fe_$3_1; f 65 "01 21"; sleep 1.5; s fe_$3_2; f 65 "01 20"; sleep 2.5
b --ei message 1287 --es octets "FF 20 40 FF 64 FF 20 FF FF 64"; sleep 1.3; s fe_$3_3; b --ei message 1287 --es octets "FF FF FF FF 64 FF FF FF FF 64"; sleep 3
am broadcast -a fake --ei src 3 >/dev/null; b --ei source 3; am broadcast -a com.tw.music.info --es musicTitle "Un titre de chanson vraiment très long" --es musicaArtist Artiste --es musicPath /data/local/tmp/large.mp3 >/dev/null; sleep 1
v 9 58; sleep .8; s fe_$3_5; sleep 3
monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2; v 14 58; sleep 1; s fe_$3_4; sleep 2.5; input keyevent HOME; sleep 1.5
am broadcast -a fake --ei src 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 1.2; v 16 58; sleep .8; s fe_$3_6; fin
