# une seule fenetre a la fois : carte > Conduite > Performance > fermer ; voiture > Performance > Conduite > fermer (film)
. /data/local/tmp/lib.sh; logcat -c; input keyevent HOME; sleep 1; for i in 1 2; do input swipe 300 300 900 300 160; sleep .6; done; sleep 1
screenrecord --time-limit 15 --bit-rate 12000000 ht_film_long.mp4 & sleep 1.5
t 248 44; sleep 1.8; t 899 676; sleep 1.8; t 899 676; sleep 1.5; t 157 44; sleep 1.2; t 899 676; sleep 1.8; t 248 44; sleep 1.8; t 248 44; wait; fin
