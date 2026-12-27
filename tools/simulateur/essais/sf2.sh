# defauts vus en voiture avec la 5.2 : films. $1 = relais (volume de l'accueil puis appli) | retour (volume d'une appli puis accueil) | recul | hesite (capteur en limite) | clim (dont eteinte). Violet = fenetre d'origine
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
film() { command screenrecord --time-limit $2 --bit-rate 8000000 $F/sf2_$1.mp4 & R=$!; sleep 1.3; }
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
cam() { r1 --ei camera $1 & a=$!; am broadcast -a fake --ei reverse $1 >/dev/null; wait $a; }
rad() { b --ei message 1287 --es octets "$1"; }
settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0
case "$1" in relais) home; sleep 1.5; film relais 6; v 9 58; sleep .3; v 10 58; sleep .3; am start -n com.waze/$(cmd package resolve-activity --brief com.waze | tail -1 | cut -d/ -f2) >/dev/null; wait $R; input keyevent HOME;;
retour) monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2.5; film retour 6; v 9 58; sleep .3; v 10 58; sleep .3; input keyevent HOME; wait $R;;
recul) home; sleep 1.5; rad "FF FF FF FF 64 FF FF FF FF 64"; film recul 9; cam 1; sleep 2.5; rad "FF 20 40 FF 64 FF 20 FF FF 64"; sleep .5; cam 0; for i in 1 2 3; do rad "FF 20 40 FF 64 FF 2$i FF FF 64"; sleep .2; done; wait $R;;
hesite) home; film hesite 8; for i in 1 2 3 4 5; do rad "FF FF FF 60 64 FF FF FF FF 64"; sleep .35; rad "FF FF FF FF 64 FF FF FF FF 64"; sleep .35; done; wait $R;;
clim) home; c() { b --ei message 1289 --es octets "$1"; }; c "44 74 13 13 00 00"; c "44 74 14 13 00 00"; sleep 1.5; s sf2_clim1; c "04 10 15 15 00 00"; sleep 1.5; s sf2_clim2; am start -a android.settings.SETTINGS >/dev/null; sleep 2; c "44 74 13 13 00 00"; sleep 1.5; s sf2_clim3; c "04 10 15 15 00 00"; sleep 1.5; s sf2_clim4; input keyevent HOME;;
color) kill -9 $(pidof $P); sleep .5; input keyevent HOME; sleep 9; film color 14; i=0; while [ $i -lt 60 ] && ! dumpsys activity activities | grep -q "ResumedActivity.*com.tw.color"; do sleep .1; i=$((i+1)); done; cam 1; sleep 3; cam 0; wait $R; dumpsys activity activities | grep -m1 "ResumedActivity";; esac
fin
