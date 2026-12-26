# une appli s'ouvre pendant que la carte revient du plein ecran : l'accueil doit s'effacer tout de suite. $1 = delai apres Accueil
. /data/local/tmp/lib.sh; logcat -c
w() { dumpsys window windows | grep -E "Window #|mFrame=|isVisible=|isOnScreen" | grep -A3 "VW Launcher" | tr '\n' ' ' | grep -oE "Window #[0-9]+|frame=\[[^ ]*|isVisible=[a-z]+" | tr '\n' ' '; echo; dumpsys activity activities | grep -m1 topResumed; }
for m in ext bar; do home; sleep 3; t 1200 44; sleep 1; t 560 212; sleep 2; input keyevent HOME; sleep $1
if [ $m = ext ]; then am start -n com.android.settings/.Settings >/dev/null 2>&1; else t 60 676; fi
for i in 1 2 3 4 5; do sleep .4; s qc5_$m$i; done; w; done; input keyevent HOME; fin
