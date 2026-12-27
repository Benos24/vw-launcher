# Trajet lent vu une fois : jaune + jour + gauche + Carte valides d'un coup ; puis Bandeau a gauche, puis defaut
. /data/local/tmp/lib.sh
logcat -c
set1; sleep 1
t 126 128; sleep 1; t 590 50; sleep 1
t 1132 492; sleep 1; t 1058 554; sleep 1
t 777 50; sleep 1; t 757 492; sleep 1; t 1058 554; sleep 1
t 1080 418; sleep .5; s a1; sleep .5; s a2; sleep 1; s a3
t 959 492; sleep 1; t 1080 418; sleep 1; s b_bandeau
input keyevent HOME; sleep 2; s c_bandeau_accueil
logcat -d | grep -E "Skipped|Davey|ANR in" | cut -c1-120 | tail -8
fin
