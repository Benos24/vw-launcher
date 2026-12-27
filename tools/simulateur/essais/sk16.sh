# reglages ouverts au calme (1), puis juste apres un arret force du launcher (2 a 4) : rien ne doit rester par-dessus
. /data/local/tmp/lib.sh; logcat -c
o() { am start -W -n $P/.SettingsActivity >/dev/null; }
q() { dumpsys activity activities | grep -E "^ *\* Task|mLastReportedConfig|topResumed|bounds=|mBounds" | grep -E "Task\{|topResumed" | head -6; }
input keyevent HOME; sleep 1; o; sleep 1; t 1174 153; sleep 1; s sk16_1; q
input keyevent HOME; sleep .5; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 6; o; sleep 1.2; s sk16_2; q; sleep 2; s sk16_3; q; sleep 5; s sk16_4
input keyevent HOME; sleep 1; fin
