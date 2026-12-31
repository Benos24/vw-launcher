# voiture laissee plus d'une minute, rien n'est dit a Android ; au retour la clim parle la premiere : pas d'« Au revoir »
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
input keyevent HOME; sleep 1; acc ON; roule 2; sleep 3; roule 0; sleep 50; s wd_1_a50s; sleep 16; s wd_2_a66s
b --ei message 1289 --es octets "00 11 11 11 00 00"; roule -1; sleep .3; s wd_3_retour; sleep 1.2; s wd_4_retour2; roule 2; sleep 1; s wd_5_relance; fin
