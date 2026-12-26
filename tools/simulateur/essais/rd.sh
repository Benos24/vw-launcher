. /data/local/tmp/lib.sh; ff() { dumpsys window 2>/dev/null | grep -m1 mCurrentFocus | grep -oE '(navimods|tw).radio' | head -1; }
o() { am start -n com.tw.radio/.A >/dev/null 2>&1; sleep 2.3; echo "$1 : $(ff)"; }
for i in 1 2 3 4 5; do o "ouverture $i"; done; input keyevent HOME; sleep 52; o "une minute plus tard"; input keyevent HOME; fin
