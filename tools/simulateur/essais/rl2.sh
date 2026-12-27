# fenetres clim, portes et clim par-dessus une appli : films a l'ouverture et a la fermeture (rien de perime, rien d'intermediaire). $1 = clim, portes ou appli
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
film() { command screenrecord --time-limit $2 --bit-rate 8000000 $F/rl2_$1.mp4 & R=$!; sleep 1.3; }
settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0
clim() { am broadcast -a fausse.radio --ei boite 33 --ez brut true --es octets "$1" >/dev/null; }
case "$1" in clim) page 1; clim "45 74 05 0a 02"; sleep 9; film clim 13; clim "45 72 09 0c 02"; sleep .6; clim "41 72 09 0c 02"; wait $R;;
portes) page 1; film portes 9; b --ei message 1285 --es octets "40"; sleep 1.5; b --ei message 1285 --es octets "C0"; sleep 1.5; b --ei message 1285 --es octets "00"; wait $R;;
appli) am start -a android.settings.SETTINGS >/dev/null; sleep 2.5; film appli 13; clim "45 76 0a 0b 02"; sleep .6; b --ei message 1285 --es octets "40"; sleep 1.5; b --ei message 1285 --es octets "00"; wait $R; input keyevent HOME;; esac
fin
