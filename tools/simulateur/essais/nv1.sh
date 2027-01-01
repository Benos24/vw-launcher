# nouvelles pages voiture : Conduite, Etat, Info (4 vues). nv1.sh vitesse
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
input keyevent HOME; sleep 1; acc ON; roule ${1:-50}; sleep 4; t 248 44; sleep .9; s a_arrivee; sleep 3; s b_conduite
t 110 224; sleep .7; s c_vers_etat; sleep .9; s d_scanner; sleep 5; s e_etat; t 110 308; sleep 1.6; s f_vers_info; sleep 3; s g_moteur
for i in 1 2 3; do t $((916+96*i)) 572; sleep 3.2; s h_info$i; done; t 110 140; sleep 4; s i_retour; logcat -d | grep -E "FATAL|AndroidRuntime|VW  " | head; fin
