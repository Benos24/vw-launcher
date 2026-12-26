. /data/local/tmp/lib.sh; f() { dumpsys window 2>/dev/null | grep -m1 mCurrentFocus | grep -oE '[a-zA-Z0-9.]+/[A-Za-z0-9.]+'; }
r() { dumpsys activity activities | grep -E "^ *\* Task\{" | grep -oE "A=[0-9]+:[a-z.]+|visible=[a-z]+" | tr '\n' ' '; echo; }
home; acc ON; sleep ${1:-1}; am start -n com.tw.radio/.A >/dev/null 2>&1; for i in 1 2 3 4; do sleep .7; f; done; r
timeout 8 logcat -d -v time -t 3000 | grep -iE "START u0|Background activity|Abort" | cut -c1-230 | tail -4
sleep 4; f; echo "radio d'origine : $(pidof com.tw.radio)"; s rb1; input keyevent HOME; sleep 1; s rb2; fin
