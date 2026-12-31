# « Au revoir » au rallumage, comme sur le film du 30 decembre 2026 : l'ecran s'eteint sans que rien ne soit dit a Android. ua1.sh 1 muet, contact remis | 2 ACC_OFF recu | 3 le boitier s'endort avant que l'arret soit vu
. /data/local/tmp/lib.sh; logcat -c
roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
input keyevent HOME; sleep 1; acc ON; roule 2; sleep 3; s ua$1_1_route
if [ $1 = 3 ]; then roule 0; sleep 7.5; roule -1; sleep 2.5; s ua$1_2_remis; roule 2; sleep 1.5; s ua$1_3_relance; fin; exit; fi
roule -1; sleep 2.5; s ua$1_2_arret; roule 0; [ $1 = 2 ] && acc OFF; sleep 1.5; s ua$1_3_noir; sleep 8.5
s ua$1_4_avant_retour; roule -1; sleep .7; s ua$1_5_contact; sleep 2; s ua$1_6_contact2; [ $1 = 2 ] && acc ON; roule 2; sleep 2; s ua$1_7_relance; fin
