# ombre pres de la pochette du lecteur du haut, mode clair : allers et retours, puis le coin de la barre a chaque fois
. ./lib.sh; home; grep -o 'name="day" value="[a-z]*"' $X
b --ei morceau 1 2>/dev/null; input swipe 300 400 900 400 160; sleep .5; input swipe 1000 200 300 200 200; sleep 1.5; s om0
i=1; while [ $i -le 6 ]; do
 case $((i%3)) in 1) set1; input keyevent BACK;; 2) am start -a android.settings.SETTINGS >/dev/null; sleep 1.5; input keyevent HOME;; 0) input swipe 300 400 900 400 200; sleep .8; input swipe 1000 200 300 200 200;; esac
 sleep 1.6; s om$i; i=$((i+1)); done; fin
