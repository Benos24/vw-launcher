# film de démonstration : Conduite, État, Info puis portes et radar
. /data/local/tmp/lib.sh; m() { b --ei message $1 --es octets "$2"; }
input keyevent HOME; sleep 1; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; sleep 2; screenrecord --time-limit 44 --bit-rate 9000000 demo.mp4 &
sleep 1; t 248 44; sleep 5; t 110 224; sleep 6; t 110 308; sleep 3.5; for i in 1 2 3; do t $((916+96*i)) 572; sleep 2.6; done; t 248 44; sleep 1.2
m 1285 "40"; sleep 2.2; m 1285 "C0"; sleep 2; m 1285 "00"; sleep 4; for i in 1 2 3 4 5 6 7; do m 1287 "FF $(printf %02X $((80-10*i))) 40 FF 64 FF FF FF FF 64"; sleep .4; done; wait; fin
