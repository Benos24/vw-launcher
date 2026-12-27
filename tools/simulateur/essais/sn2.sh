# Couleur touchee juste apres « Theme par defaut » quand rien n'a change : est-elle prise ?
. /data/local/tmp/lib.sh
logcat -c; logcat -b events -c
set1; sleep 1; t 126 128; sleep 1; t 590 50; sleep 1; s a
t 1089 294; sleep 1; s b_defaut
t 890 492; sleep 1; s c_rouge
t 555 554; sleep 1; s d_nuit
t 1080 418; sleep 1; s e_valide
home; page 0; sleep 1.5; s f_tuiles; page 1; sleep 1; s g_voiture
fin
