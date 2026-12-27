# retour sur les tuiles depuis une appli : combien de temps la carte reste cachee
. /data/local/tmp/lib.sh; logcat -c; page 0; sleep 4
for n in 1 2; do am start -a android.settings.SETTINGS >/dev/null; sleep 3.5; command screenrecord --bit-rate 16000000 --time-limit 4 $PWD/rn3_$n.mp4 & sleep 1; input keyevent HOME; wait; sleep 1.5; done; s fin; fin
