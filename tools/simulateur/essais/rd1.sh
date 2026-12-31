# Radar : pendant le changement clair/sombre, moteur tournant ; pendant l'au revoir ; apres l'avoir ferme
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }; radar() { b --ei message 1287 --es octets "FF 20 40 FF 64 FF FF FF FF 64"; }
am broadcast -a fausse.waze --ei retard 900 >/dev/null; home; roule 2; sleep 3; s rd_0
input tap 1092 676; radar; sleep .25; s rd_1_radar_pendant; sleep 1; s rd_2_radar_apres; sleep 4.5; s rd_3_fini
b --ei message 1285 --es octets "80"; sleep 1.2; s rd_4_porte_moteur_tournant; b --ei message 1285 --es octets "00"; sleep 2
roule 0; sleep 3.5; radar; sleep .8; s rd_5_radar_sur_au_revoir; input tap 300 300; sleep 1; radar; sleep 1; s rd_6_radar_au_revoir_ferme
roule 2; sleep 2; fin
