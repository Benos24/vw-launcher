# animations : ouverture de Performance (perf), clim plein milieu (clim) ou en bandeau dans une appli (bande) ; films regardes image par image
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp; settings put system AIR_POPUP_WINDOW 1
A() { b --ei message 1289 --es octets "$1"; }
case "$1" in
perf) page 1; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 3; command screenrecord --time-limit 7 --bit-rate 12000000 $F/rm1_perf.mp4 & sleep 1.2; t 899 676; sleep 4; t 899 676; wait;;
*) [ $1 = clim ] && page 1 || { am start -a android.settings.SETTINGS >/dev/null; sleep 2; }
A "44 74 0F 0F 00 00"; sleep .4; command screenrecord --time-limit 9 --bit-rate 12000000 $F/rm1_$1.mp4 & sleep 1.2; A "44 75 0F 11 00 21"; sleep 1.7; A "60 D7 12 13 A0 33"; sleep 1.7; A "00 52 10 13 00 00"; sleep 1.7; A "40 73 00 2F 00 10"; wait; input keyevent HOME;;
esac; fin
