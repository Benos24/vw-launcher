# film des fenetres : portes, radar, clim, menu, jour / nuit. au3.sh film
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; p() { b --ei message 1285 --es octets "$1"; }; p 00; home; sleep 1; r() { b --ei message 1287 --es octets "$1"; }
screenrecord --time-limit 24 --bit-rate 20000000 au3.mp4 & F=$!; sleep 1.5; p 40; sleep 2; p C0; sleep 2; p 00; sleep 3.5; for i in 1 2 3; do r "FF 20 40 FF 64 FF FF FF FF 64"; sleep .5; done; r "FF FF FF FF 64 FF FF FF FF 64"; sleep 4; t 157 44; sleep 2.2; t 157 44; sleep 2; pkill -2 screenrecord; wait $F; fin
