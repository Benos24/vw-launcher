# Reglages ouverts plus ou moins vite apres Accueil : par le raccourci (t) puis par une commande (c) ; dit si la carte est devant 4 s apres
. /data/local/tmp/lib.sh
vu() { dumpsys activity activities | grep "Task{.*maps.*mode=freeform.*sz=1" | grep -o " visible=[a-z]*" | head -1; }
for d in 0.2 0.6 1 1.6; do for m in t c; do
 input keyevent HOME; sleep 2; am start -W -n $P/.SettingsActivity >/dev/null; sleep 1.2
 input keyevent HOME; sleep $d; [ $m = t ] && t 338 676 || am start -W -n $P/.SettingsActivity >/dev/null
 sleep 3; echo "$m $d $(vu) $(dumpsys activity activities | grep -m1 topResumed | grep -o 'mib/[.A-Za-z]*\|maps')"
done; done
