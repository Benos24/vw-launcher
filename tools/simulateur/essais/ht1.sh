# Conduite / Etat descend du haut et remonte : sur les tuiles, puis sur la voiture (film)
. /data/local/tmp/lib.sh; logcat -c; input keyevent HOME; sleep 1; for i in 1 2; do input swipe 300 300 900 300 160; sleep .6; done; sleep 1
screenrecord --time-limit 11 --bit-rate 12000000 ht_film_long.mp4 & sleep 1.5
t 248 44; sleep 2; t 248 44; sleep 1.5; t 157 44; sleep 1.3; t 248 44; sleep 1.8; t 248 44; wait; fin
