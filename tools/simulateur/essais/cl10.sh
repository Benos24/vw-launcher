# demonstration de la clim : tous les boutons l'un apres l'autre, filmee (clim.mp4)
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; sleep $2; }; logcat -c; input keyevent HOME; sleep 1; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; air "00 10 11 13 00 00" 1.5
screenrecord --bit-rate 16000000 --time-limit 75 clim.mp4 & F=$!; sleep 1
air "40 54 11 13 00 00" 5; air "40 54 0B 13 00 00" 5; air "40 54 15 15 00 00" 4.5; air "40 34 15 15 00 00" 5; air "40 54 15 15 00 00" 5; air "40 94 15 15 00 00" 5; air "40 94 15 15 80 00" 5.5; air "60 54 15 15 00 00" 5.5; air "40 54 15 15 40 00" 6.5; air "40 54 15 15 40 30" 5; air "58 54 15 15 00 00" 7.5
pkill -2 screenrecord; wait $F; sleep 1; ls -la clim.mp4; fin
