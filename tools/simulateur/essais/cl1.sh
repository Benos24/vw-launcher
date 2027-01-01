# clim en 3D : chaque bouton, une capture en plein trajet. cl1.sh [groupe]
. /data/local/tmp/lib.sh; logcat -c; air() { b --ei message 1289 --es octets "$1"; }
input keyevent HOME; sleep 1; acc ON; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; sleep 3
case $1 in
1) air "00 10 11 13 00 00"; sleep 5; air "40 54 11 13 00 00"; for i in 1 2 3 4; do sleep .7; s a_ouvre$i; done; sleep 2; air "40 54 0B 13 00 00"; sleep 1.7; s b_temp; sleep 4
   air "40 34 0B 13 00 00"; sleep 1.8; s c_pieds; sleep 4.5; air "40 94 0B 19 00 00"; sleep 1.9; s d_vitre; sleep 5.5;;
2) air "40 54 0B 19 00 00"; sleep 9; air "40 54 0B 19 80 00"; sleep 1.7; s e_degivre; sleep 6; air "40 54 0B 19 00 00"; sleep 1; air "40 54 0B 19 40 00"; sleep 3.6; s f_lunette; sleep 6
   air "60 54 0B 19 00 00"; sleep 2.6; s g_recycle; sleep 5; air "20 54 0B 19 00 00"; sleep 1; air "60 54 0B 19 00 00"; sleep 2.6; s h_ac; sleep 4;;
3) air "40 54 0B 19 00 00"; sleep 9; air "58 54 0B 19 00 00"; for i in 1 2 3 4; do sleep 1; s i_auto$i; done; sleep 5; air "58 54 0B 19 00 30"; sleep 2.2; s j_siege; sleep 5; air "58 54 0B 1F 00 30"; sleep 1.6; s k_passager; sleep 4.5
   air "58 54 13 13 00 30"; sleep 1.6; s l_sync; sleep 4.5; air "00 10 13 13 00 00"; sleep 1.5; s m_arret; sleep 1.4; s m_arret2;;
esac
logcat -d | grep -E "FATAL|AndroidRuntime|W VW" | head; fin
