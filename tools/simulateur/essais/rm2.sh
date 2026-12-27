# clim : ouverture filmee, fluidite, puis de jour (accueil, bandeau, Performance)
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp; settings put system AIR_POPUP_WINDOW 1
A() { b --ei message 1289 --es octets "$1"; }
page 1; A "44 74 0F 0F 00 00"; sleep 9.5
command screenrecord --time-limit 3 --bit-rate 12000000 $F/rm2.mp4 & sleep 1.2; A "44 D5 0F 11 00 21"; wait; sleep 7
dumpsys gfxinfo $P reset >/dev/null; A "44 76 12 11 00 21"; sleep 2; A "60 73 10 12 00 12"; sleep 2; dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|90th p" | sed 's/  */ /g' | tr '\n' ' '; echo
sleep 6.5; t 1083 676; sleep 1.5; A "44 D5 0F 11 80 21"; sleep 1.5; s a_jour; t 640 300; sleep .6; t 899 676; sleep 1.8; s b_perf_jour; t 899 676; sleep .6
am start -a android.settings.SETTINGS >/dev/null; sleep 2; A "60 73 10 12 00 12"; sleep 1.3; s c_bande_jour; t 640 300; input keyevent HOME; sleep 1.5; t 1083 676; sleep 1; fin
