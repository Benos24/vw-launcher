# Essai moteur : a la main « $1 » = page (ou sont les boutons), puis « essai R X Y » : moteur coupe, puis essai complet, reponse R (0 ignore, 1 neuf, 2 repete, 3 se bloque), bouton Essai moteur en X Y
. /data/local/tmp/lib.sh; logcat -c
diag() { set1; t 118 580; sleep 1; t 1186 51; sleep 1; t 980 405; sleep 1.5; }
case $1 in page) b --ei rouler 0; diag; s a_diag; t $2 $3; sleep 1; s b_demande;;
essai) b --ei rouler 0; b --ei rouler 2 --ei etat ${5:-0} --ei rythme 600 --ei reponse $2; sleep 5; logcat -c; diag; t $3 $4; sleep .8; t 830 529; sleep 6; s c_debut; sleep 11; s d_milieu; sleep 13; s e_fin; echo "questions $(logcat -d -s FAUXTW | grep -c '65, 2\]')";; esac; fin
