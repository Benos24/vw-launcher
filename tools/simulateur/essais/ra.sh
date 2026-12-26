. /data/local/tmp/lib.sh; f() { dumpsys window | grep mCurrentFocus | grep -oE '[a-zA-Z0-9.]+/[A-Za-z0-9.]+'; }
rr() { set1; input keyevent HOME; sleep .8; grep -o 'Au contact[^&]*' $X | head -1; }
rr; acc ON; sleep 1; am start -n com.tw.radio/.A >/dev/null; for i in 1 2 3; do sleep 1; f; done; rr; am force-stop com.tw.radio; am start -n com.tw.radio/.A >/dev/null; for i in 1 2 3; do sleep 1; f; done; rr
fin
