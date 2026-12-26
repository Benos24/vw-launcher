. /data/local/tmp/lib.sh; ff() { dumpsys window 2>/dev/null | grep -m1 mCurrentFocus | grep -oE '(navimods|tw).radio'; }
sleep 30; for w in 1 7; do input keyevent HOME; sleep $w; am start -n com.tw.radio/.A >/dev/null 2>&1; o=""; for i in 1 2 3 4 5 6 7 8; do sleep .4; o="$o $(ff)"; done; echo "Accueil $w s avant :$o"; done
timeout 5 logcat -d -v time -t 2500 | grep -E "START u0.*(radio|HOME)|ackground.*activ|witch" | cut -c1-260 | tail -9; input keyevent HOME; fin
