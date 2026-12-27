# defauts vus dans la voiture avec la 5.1 (videos du 26 decembre 2026) : films du recul, du radar et du volume. Vert = camera, violet = fenetre d'origine (ne doit jamais se voir)
# jamais de « wait » nu ici : il attendrait la fin du film. $1 = recul, radar ou volume (tout si vide)
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
film() { command screenrecord --time-limit $2 --bit-rate 8000000 $F/rl1_$1.mp4 & R=$!; sleep 1.3; }
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
cam() { r1 --ei camera $1 & a=$!; am broadcast -a fake --ei reverse $1 >/dev/null; wait $a; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
rad() { b --ei message 1287 --es octets "$1"; }
VIDE="FF FF FF FF 64 FF FF FF FF 64"
settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0   # comme dans la voiture
case "$1" in recul|"") page 1; rad "$VIDE"; film recul 11
cam 1; sleep 2; rad "FF 20 40 FF 64 FF 20 FF FF 64"; sleep .5; cam 0; r1 --ei fenetre 3600
for i in 1 2 3 4; do rad "FF 20 40 FF 64 FF 2$i FF FF 64"; sleep .2; done; rad "$VIDE"; wait $R;; esac
case "$1" in radar|"") page 1; rad "$VIDE"; sleep 1; film radar 9
rad "FF 0A 28 5A 64 FF FF 32 FF 64"; r1 --ei fenetre 3600; sleep .3; rad "FF 0C 28 5A 64 FF FF 32 FF 64"; sleep 1; rad "$VIDE"; wait $R;; esac
case "$1" in volume|"") am start -a android.settings.SETTINGS >/dev/null; sleep 2.5; film volume 8
v 9 58; sleep .4; v 10 58; sleep .4; v 12 58; wait $R; film volume2 5; v 7 0; wait $R; input keyevent HOME;; esac
case "$1" in tard) page 1; film tard 14; rad "FF 0A 28 5A 64 FF FF 32 FF 64"; r1 --ei fenetre 3000; sleep 4.5; rad "$VIDE"; r1 --ei fenetre 3000; wait $R;; esac   # obstacle, silence, puis « rien » : celle d'origine se rouvre 3 s
case "$1" in doigt) page 1; film doigt 8; rad "FF 0A 28 5A 64 FF FF 32 FF 64"; r1 --ei fenetre 1900; sleep 1.4; t 640 360; wait $R;; esac   # touche : la notre attend le depart de celle d'origine
fin
