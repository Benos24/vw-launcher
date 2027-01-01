# moyenne et autonomie apres mise a jour : memoire fausse de la 5.5 (58 l en 229 km) ; mo1.sh pose | voir
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh
if [ "$1" = pose ]; then regle '    <string name="drive">3;10.5;21;0;58.0;40.0;0.0,73.4,46.8,31.8,23.7,19.6;142100.0,0.0,20.0 142200.0,30.0,25.0 142329.0,58.0,33.7 ;1798815606036;14420.5;1015.4;37.3;125.4;320.0;3215.0;0.0;0.0;40.0</string>' drive; grep -o 'name="drive">.\{60\}' $X; exit; fi
logcat -c; home; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 2; t 247 44; sleep 3; s mo_conduite; t 90 309; sleep 2; s mo_infos; t 247 44; sleep 1; b --ei rouler 0; home
grep -o 'Réservoir[^&]*' $X | head -1; grep -c box_test $X; fin
