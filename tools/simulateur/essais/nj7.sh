# Volume pendant le changement jour / nuit, N fois : compte les images ou la carte manque (le logo d'attente au milieu de la tuile)
. /data/local/tmp/lib.sh; logcat -c; am broadcast -a fausse.waze --ei retard 900 >/dev/null; V=yes; grep -q "name=\"day\" value=\"true\"" $X && V=no; cmd uimode night $V >/dev/null; home; sleep 1
for i in 1 2 3 4 5 6; do if [ $V = yes ]; then V=no; else V=yes; fi; t 1092 676; cmd uimode night $V >/dev/null; sleep .$((i % 3 * 2 + 1)); b --ei vol $((10 + i)); sleep 1; s nj7_$i; sleep 4; done
logcat -d -b events | grep -c "wm_add_to_stopping.*waze"; fin
