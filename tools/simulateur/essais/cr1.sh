# cas rares des pages 3D. cr1.sh etat | appli | jour | recul
. /data/local/tmp/lib.sh; logcat -c; air() { b --ei message 1289 --es octets "$1"; }; porte() { b --ei message 1285 --es octets "$1"; }; radar() { for i in 1 2 3; do b --ei message 1287 --es octets "$1"; sleep .3; done; }
input keyevent HOME; sleep 1; [ $1 = etat ] || { acc ON; sleep 12; }; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; porte "00"; air "00 10 0B 1F 00 00"; sleep 5
case $1 in
etat) t 248 44; sleep 4; s 00; dumpsys gfxinfo $P reset >/dev/null; t 110 224; sleep 3; dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|99th|Number Missed" | sed -n 1,4p | tr '\n' ' '; echo; s 01;;
appli) am start -a android.settings.SETTINGS >/dev/null; sleep 2; porte "40"; sleep 2; s 00_porte; porte "00"; sleep 3.5; radar "FF 20 40 FF 64 05 FF FF FF 64"; s 01_radar; sleep 4; air "40 54 0B 19 00 00"; sleep 1.5; s 02_clim; sleep 8; s 03_fini; input keyevent HOME; sleep 2; s 04_accueil;;
jour) am start -n $P/.SettingsActivity >/dev/null; sleep 1.5; t 1062 555; sleep .5; t 1090 418; sleep 1; input keyevent HOME; sleep 5; t 248 44; sleep 4; s 00; t 110 308; sleep 3.5; s 01; porte "40"; sleep 2; s 02; porte "00"; sleep 4; air "40 54 0B 19 00 00"; sleep 8; s 03; am start -n $P/.SettingsActivity >/dev/null; sleep 1.5; t 727 555; sleep .5; t 1090 418; sleep 1; input keyevent HOME; sleep 3; s 04;;
recul) air "40 54 0B 19 00 00"; sleep 2; rev 1; sleep 2; s 00_camera; air "40 94 0B 19 80 00"; radar "FF 20 40 FF 64 05 FF FF FF 64"; s 01_camera; rev 0; sleep 1.5; s 02_apres; sleep 1.5; porte "40"; sleep .3; air "40 54 0B 19 80 00"; sleep 2; s 03_porte; porte "00"; sleep 5; s 04_fin;;
esac
logcat -d | grep -E "FATAL|W VW" | head -3; fin
