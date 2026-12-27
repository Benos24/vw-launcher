. /data/local/tmp/lib.sh; logcat -c; input keyevent HOME; sleep 2
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
F="am broadcast -a fake --ei src"
mus() { am broadcast -a com.tw.music.info --es musicTitle "'$1'" --es musicaArtist "'$2'" --es musicPath $3 >/dev/null; }
settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0
$F 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 1.5
monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 3
v 9 58; sleep 1.3; s va_radio; sleep 4
$F 3 >/dev/null; b --ei source 3; mus "Titre court" "Artiste" /data/local/tmp/large.mp3; sleep 1.5
v 10 58; sleep 1.3; s va_mus; mus "Un titre de chanson vraiment très long pour voir comment il se coupe sur deux lignes" "Deuxième artiste" /data/local/tmp/large.mp3; sleep .8; v 11 58; sleep .6; s va_long; sleep 4
v 0 58; sleep 1.3; s va_zero; v 9 58; sleep 4; input keyevent HOME; fin
