# case « Veille de l'ecran » des Autorisations : ouvre la bonne liste du TS10 (fausse appli carsetting)
. /data/local/tmp/lib.sh; logcat -c; am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; t 125 493; sleep 1; s bye7_1
uiautomator dump /data/local/tmp/u.xml >/dev/null 2>&1; m=$(sed 's/<node/\n<node/g' u.xml | grep 'text="Veille de' | grep -oE 'bounds="\[[0-9]+,[0-9]+' | grep -oE '[0-9]+,[0-9]+'); echo "case en $m"; t ${m%,*} ${m#*,}; sleep 5; s bye7_2; input keyevent BACK; sleep 1; input keyevent HOME; fin
