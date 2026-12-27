# Temps entre « Valider » et l'ecran mis a jour : nuit vers jour, puis retour ; photos toutes les 0,5 s
. /data/local/tmp/lib.sh
logcat -c
set1; sleep 1
t 126 128; sleep 1; t 590 50; sleep 1
t 1058 554; sleep 1; s a_brouillon_jour
t 1080 418; s b0; sleep .5; s b1; sleep .5; s b2; sleep 1; s b3; sleep 2; s b4
t 555 554; sleep 1; s c_brouillon_nuit
t 1080 418; sleep 1; s d_nuit; sleep 2; s d_nuit2
logcat -d | grep -E "Skipped|Davey" | grep -v "D/" | cut -c1-140 | tail -8
fin
