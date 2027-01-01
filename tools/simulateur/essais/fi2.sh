. /data/local/tmp/lib.sh; input keyevent HOME; sleep 1; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; t 248 44; sleep 2; screenrecord --time-limit 27 --bit-rate 9000000 demo2.mp4 &
sleep 1; t 248 44; sleep 5; t 110 224; sleep 6; t 110 308; sleep 3.7; for i in 1 2 3; do t $((916+96*i)) 572; sleep 2.7; done; wait; fin
