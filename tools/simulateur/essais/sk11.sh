# tuile audio en haut, choisie dans les reglages. 1 reglages, 2 musique, 3 volume, 4 autre morceau pendant le volume, 5 radio nuit, 6 zones des applis, 7 remis en bas
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
mu() { am broadcast -a com.tw.music.info --es musicTitle "$1" --es musicaArtist Artiste --es musicPath /data/local/tmp/large.mp3 >/dev/null; }
input keyevent HOME; sleep 1.5
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 905 52; sleep .8; t 1050 619; sleep .8; s sk11_1; t 1090 418; sleep 1; echo "regle $(grep media_top $X)"; input keyevent HOME; sleep 1.5; for i in 1 2 3; do input swipe 300 300 900 300 160; sleep .5; done
am broadcast -a fake --ei src 3 >/dev/null; b --ei source 3; mu Premier; sleep 3.5; s sk11_2
v 14 58; sleep .6; s sk11_3; mu "Deuxieme titre"; sleep .5; s sk11_4; sleep 3
t 1083 676; am broadcast -a fake --ei src 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 2; s sk11_5; t 1083 676; sleep 1
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 126 219; sleep 1; s sk11_6; input keyevent HOME; fin
