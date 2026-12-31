# Le film du 31 decembre 2026 (13 h 20) a la seconde : le poste ne dit rien quand la cle revient avant 13 s. cb1.sh 1 : la clim dit la cle retiree | 2 : clim muette, seuls les messages au contact | 3 : un mot de clim seulement au contact | 4 : cle remise 2,5 s apres | 5 : contact a un cran, portes et ceinture, il reste
# noir reel : 3 a 3,3 s apres la cle retiree ; rallumage 3,5 a 5,5 s apres la cle remise
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
clim() { b --ei message 1289 --es octets "$1"; }; radar() { for i in 1 2 3 4 5 6 7 8; do b --ei message 1287 --es octets "FF FF FF FF 64 FF FF FF FF 64"; sleep .15; done; }
input keyevent HOME; sleep 1; acc ON; clim "40 90 11 11 00 00"; roule 2; sleep 3; roule 0; sleep 4; s cb1$1_1_aurevoir
case $1 in
1) sleep 6; clim "00 10 11 11 00 00"; sleep 2; s cb1$1_2_encore_allume; sleep 5.5; s cb1$1_3_cle_remise; clim "40 90 11 11 00 00"; radar; s cb1$1_4_rallumage;;
2) sleep 13; s cb1$1_2_avant; radar; s cb1$1_4_rallumage;;
3) sleep 13; clim "40 90 11 11 00 00"; sleep .5; clim "40 91 11 11 00 00"; sleep 2; s cb1$1_4_deux_s_apres;;
4) sleep 3; clim "00 10 11 11 00 00"; sleep 2.5; s cb1$1_2_avant; clim "40 90 11 11 00 00"; radar; sleep 1.5; s cb1$1_4_rallumage;;
5) for i in 1 2 3; do b --ei message 1285 --es octets "40"; sleep .5; done; b --ei boite 65 --es octets "01 A0"; sleep 2; b --ei message 1285 --es octets "00"; sleep 1; b --ei boite 65 --es octets "01 20"; sleep 8; s cb1$1_4_reste;;
esac
roule 2; sleep 2.5; s cb1$1_9_moteur; roule 0; b --ei message 1285 --es octets "00"; b --ei boite 65 --es octets "01 20"; fin
