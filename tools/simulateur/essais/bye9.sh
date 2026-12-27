# page Diagnostic, avec les lignes de l'extinction
. /data/local/tmp/lib.sh; logcat -c
am start -W -n $P/.SettingsActivity >/dev/null; sleep 2.5; t 125 584; sleep 1.5; t 1188 51; sleep 1
uiautomator dump /data/local/tmp/u.xml >/dev/null 2>&1; m=$(sed 's/<node/\n<node/g' u.xml | grep 'text="Diagnostic' | grep -oE 'bounds="\[[0-9]+,[0-9]+' | grep -oE '[0-9]+,[0-9]+' | head -1); echo "diag en $m"; [ -n "$m" ] && t ${m%,*} ${m#*,}; sleep 1.5; s bye9_1; input keyevent BACK; sleep 1; input keyevent HOME; fin
