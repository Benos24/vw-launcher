# la fausse NavRadio passe-t-elle devant : ouverte directement, puis par-dessus la radio d'origine
. /data/local/tmp/lib.sh; ff() { dumpsys window 2>/dev/null | grep mCurrentFocus | grep -oE "[a-z.]+/[A-Za-z.]+"; }
home; sleep 6; am start -n com.navimods.radio/.A | tail -2; sleep 1.5; echo "directe : $(ff)"; s qc7_1; home; sleep 6
logcat -b all -c; am start -n com.tw.radio/.A >/dev/null 2>&1; for i in 1 2 3 4 5 6; do sleep .5; echo "$(ff)"; done
logcat -d -b events -b system -b main | grep -E "START u0|wm_(create|restart|resume|pause|finish|stop|task_moved|set_resumed|new_intent)|Backgr|bal|BAL|navimods" | grep -vE "MediaSession|Notif" | cut -c1-220 | head -40; input keyevent HOME; fin
