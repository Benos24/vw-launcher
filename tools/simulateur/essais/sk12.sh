# tuile audio en haut, volume : 1 titre change, 2 station change, 3 jour/nuit pendant le volume ; puis remise en bas : 4, et volume : 5
. /data/local/tmp/lib.sh; logcat -c
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
mu() { am broadcast -a com.tw.music.info --es musicTitle "$1" --es musicaArtist Artiste --es musicPath /data/local/tmp/large.mp3 >/dev/null; }
input keyevent HOME; sleep 1; for i in 1 2 3; do input swipe 300 300 900 300 160; sleep .4; done
am broadcast -a fake --ei src 3 >/dev/null; b --ei source 3; mu Premier; sleep 3.5; v 14 58; sleep .4; mu Autre; sleep .7; s sk12_1; sleep 3
am broadcast -a fake --ei src 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 3.5; v 13 58; sleep .4; b --ei freq 9150 --es rds MEDI1; sleep .7; s sk12_2; sleep 3
v 12 58; sleep .3; t 1083 676; sleep .8; s sk12_3; sleep 3; t 1083 676; sleep 1
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 905 52; sleep .8; t 650 619; sleep .8; t 1090 418; sleep 1; input keyevent HOME; sleep 5; s sk12_4; v 11 58; sleep .7; s sk12_5; grep media_top $X; sleep 2; fin
