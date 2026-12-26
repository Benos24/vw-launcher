. /data/local/tmp/lib.sh; page 2; t 899 676; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 14; s m2a; kill $(pidof $P); sleep 3.5; b --ei rouler 60 --ei rythme 600 --ez gros true; page 2; t 899 676; sleep 1.5; s m2b
t 899 676; sleep .6; t 517 121; sleep 1; for k in 1 2 3 4 5 6; do t 1092 676; sleep .8; s m2n$k; done; b --ei rouler 0; fin
