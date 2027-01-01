# demonstration, 2 : Etat. Tout va bien, puis lave-glace vide, frein desserre, ceinture detachee, 6 litres (20 s de filtre voulu). Film dv2.mp4, photos dv2a a dv2f
. /data/local/tmp/lib.sh; v() { b --ei rouler 57 --ei etat $1 --ei litres $2 --ei rythme 600 --ez gros true; }
v 32 42; sleep .5; t 1080 676; sleep 1.5; t 248 44; sleep 2
screenrecord --time-limit 75 --bit-rate 6000000 dv2.mp4 & F=$!
v 32 42; sleep 1; t 110 224; sleep 11; s dv2a; v 96 42; sleep 4; s dv2b; v 224 42; sleep 4; s dv2c; v 224 6; sleep 25; s dv2d; v 192 6; sleep 4; s dv2e; v 32 42; sleep 3; s dv2f
kill -2 $F; wait $F; fin
