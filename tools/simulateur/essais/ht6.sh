. /data/local/tmp/lib.sh; e() { dumpsys window | grep -m1 mCurrentFocus; input keyevent BACK; sleep 1.1; s ht6_$1; }
input keyevent HOME; sleep 1.2; t 899 676; sleep 1.2; e 1; input keyevent HOME; sleep 1.2
t 248 44; sleep 1; t 899 676; sleep 1.2; e 2; input keyevent HOME; sleep 1.2; fin
