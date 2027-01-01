# clim en 3D : dessins de la fenetre par seconde, retards, ligne du diagnostic. cc1.sh
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; logcat -c; home; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 16; t 247 44; sleep 2; air "40 54 15 15 00 00"; sleep 9
dumpsys gfxinfo $P reset >/dev/null; air "40 94 15 15 00 00"; sleep 3; air "40 34 17 15 00 00"; sleep 3; air "40 54 18 17 00 10"; sleep 3
dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|percentile" | head -6; s cc1_clim; sleep 6; s cc1_fin; home; fin
