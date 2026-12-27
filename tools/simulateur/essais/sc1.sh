# Reglages, page Affichage : les cinq onglets, une couleur choisie puis validee ($1 = x de la pastille), puis les quatre accueils
. /data/local/tmp/lib.sh
logcat -c
sleep 3; set1; sleep 1
t 126 128; sleep 1
s a_ouverture
t $1 492; sleep 1
s b_couleur
t 777 50; sleep 1
s c_barre
t 933 50; sleep 1
s c_tuiles
t 1050 50; sleep 1
s c_moniteur
t 1190 50; sleep 1
s c_fenetres
t 1080 413; sleep 2
s d_valide
input keyevent HOME; sleep 2
s e_voiture
t 1032 44; sleep 2
s f_conduite
t 899 676; sleep 2
s g_perf
t 1123 44; sleep 1; page 0; sleep 3
s h_tuiles
fin
