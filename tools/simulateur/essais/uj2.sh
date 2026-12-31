# le fondu nuit/jour se fait-il sous l'image (fenetre de plus pendant le fondu) ? puis un film de deux bascules
. /data/local/tmp/lib.sh; logcat -c
page 1; w() { dumpsys window windows | grep -c "ty=ACCESSIBILITY_OVERLAY"; }; echo "avant $(w)"; t 1092 676; for i in 1 2 3 4; do echo "pendant $(w)"; done; sleep 1; echo "apres $(w)"
screenrecord --time-limit 5 --bit-rate 20000000 uj2.mp4 & sleep 1.2; t 1092 676; sleep 1.7; t 1092 676; wait; fin
