. /data/local/tmp/lib.sh; date; logcat -d -v time -t 8000 | grep -E "ActivityTaskManager: (START|Displayed)|wm_|am_(kill|crash|proc_start).*mib" | tail -8 | cut -c1-210
echo; dumpsys activity activities | grep -E "topResumedActivity|mFocusedApp" | head -3
n=0; f() { n=$((n+1)); s pt4_$n; }
f; t 899 676; sleep 1.5; f; t 248 44; sleep 1.5; f; t 248 44; sleep 1.5; f; t 899 676; sleep 14; f; t 248 44; sleep 1.5; f; t 248 44; sleep 1; fin
