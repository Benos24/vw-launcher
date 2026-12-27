# appuis perdus ? $1 fois : Diagnostic, Essai moteur, puis Annuler $2 s apres ; chaque fenetre doit s'ouvrir et se fermer
. /data/local/tmp/lib.sh; logcat -c; w() { dumpsys window windows > ta2.txt; grep -c "Window #.*SettingsActivity" ta2.txt; }
set1; t 118 580; sleep 1; t 1186 51; sleep 1; a=0; r=0; i=0
while [ $i -lt $1 ]; do t 980 405; sleep .8; [ $(w) = 2 ] || a=$((a+1)); t 700 86; sleep $2; t 450 529; sleep .6; [ $(w) = 1 ] || { r=$((r+1)); [ $r = 1 ] && s reste; input keyevent BACK; sleep .6; }; i=$((i+1)); done
echo "sur $1 : Diagnostic pas ouvert $a, Essai ou Annuler sans effet $r"; input keyevent HOME; fin
