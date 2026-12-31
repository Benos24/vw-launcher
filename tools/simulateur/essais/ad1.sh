# Au revoir du 31 decembre 2026 : portes dans la tuile seulement, volume ramene a 5. ad1.sh volume
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }; porte() { b --ei message 1285 --es octets "$1"; }
input keyevent HOME; sleep 1; acc ON; porte "00"; roule 2; b --ei vol $1; sleep 4; roule 0; sleep 3.5; s ad1$1_1_aurevoir
for i in 1 2 3 4 5 6; do b --ei boite 24 --es octets "00 00 00 00"; [ $i = 3 ] && porte "80"; sleep .3; done; sleep 1; s ad1$1_2_porte_ouverte
porte "C8"; sleep .8; s ad1$1_3_portes_coffre; porte "00"; sleep .8; s ad1$1_4_refermees
input tap 300 300; sleep 1; porte "80"; sleep 1.2; s ad1$1_5_ferme_au_doigt_puis_porte
roule 2; sleep 2.5; s ad1$1_6_moteur_porte_ouverte; porte "00"; sleep 2; s ad1$1_7_porte_fermee; roule 0
logcat -d -s FAUXTW | grep volume | cut -c1-90; fin
