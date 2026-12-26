# comme qc5, avec un appui sur la carte (encore voilee) juste avant que l'appli s'ouvre
. /data/local/tmp/lib.sh; logcat -c
for m in 1 2 3 4; do home; sleep 3; t 1200 44; sleep 1; t 560 212; sleep 1.6; input keyevent HOME; sleep .9; t 230 580; am start -n com.android.settings/.Settings >/dev/null 2>&1
for i in 1 2; do sleep 1.1; s qc6_$m$i; done; dumpsys activity activities 2>/dev/null | grep -m1 topResumed; done; input keyevent HOME; fin
