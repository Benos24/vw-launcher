. /data/local/tmp/lib.sh; logcat -c; G=com.google.android.apps.maps
am start -n $P/.MainActivity >/dev/null; sleep 4; home; sleep 6; t 1200 44; sleep 1; t 560 212; sleep 2.5
rm -f gx.mp4; screenrecord --bit-rate 12000000 --time-limit 6 gx.mp4 & sleep 1.2; input keyevent HOME; wait; s gx1; fin
