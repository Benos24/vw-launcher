# raccourci des Reglages touche 0,3 s, 1 s et 2,5 s apres Accueil (en venant des Reglages) : photo 3 s apres ; 4 : par une commande, 1 s
. /data/local/tmp/lib.sh; n=0
for d in 0.3 1 2.5 c; do n=$((n+1))
 input keyevent HOME; sleep 2; am start -W -n $P/.SettingsActivity >/dev/null; sleep 1.5
 input keyevent HOME; if [ $d = c ]; then sleep 1; am start -W -n $P/.SettingsActivity >/dev/null; else sleep $d; t 338 676; fi
 sleep 3; s sk19_$n; dumpsys activity activities 2>/dev/null > a.txt; grep "topResumedActivity" a.txt | grep -o "u0 [^ ]*" | tr '\n' ' '; echo $d
done; input keyevent HOME; fin
