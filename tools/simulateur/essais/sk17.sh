# bouton « Voiture » de l'apercu : premier appui a 3 s (1), deuxieme (2), puis retour et reprise a 1 s (3)
. /data/local/tmp/lib.sh
o() { am start -W -n $P/.SettingsActivity >/dev/null; }
input keyevent HOME; sleep 1; o; sleep 3; t 1174 153; sleep 1; s sk17_1; t 1174 153; sleep 1; s sk17_2
input keyevent HOME; sleep 1; o; sleep 3; t 1005 211; sleep 1; s sk17_3; input keyevent HOME; fin
