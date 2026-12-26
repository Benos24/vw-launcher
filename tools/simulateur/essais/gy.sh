. /data/local/tmp/lib.sh; logcat -c
home; sleep 6; t 1200 44; sleep 1; t 560 212; sleep 2.5
rm -f gy1.mp4 gy2.mp4; screenrecord --bit-rate 12000000 --time-limit 5 gy1.mp4 & sleep 1.2; input keyevent HOME; wait
page 1; t 1200 44; sleep 1; t 560 212; sleep 2.5
screenrecord --bit-rate 12000000 --time-limit 5 gy2.mp4 & sleep 1.2; input keyevent HOME; wait; s gy1; page 0; sleep 1; s gy2; fin
