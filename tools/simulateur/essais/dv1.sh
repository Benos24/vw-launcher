# demonstration de l'onglet voiture, 1 : Conduite. Arret, acceleration a 130, freinage (boucle de 40 s de la fausse voiture). Film dv1.mp4, photos dv1a a dv1d
. /data/local/tmp/lib.sh; logcat -c; cp $X avant_dv.xml; b --ei rouler 0; input keyevent HOME; sleep 1
screenrecord --time-limit 58 --bit-rate 6000000 dv1.mp4 & F=$!
sleep 1; b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true; sleep 1; t 1080 676; sleep 1.5; t 248 44; sleep 1.5; t 110 140; sleep 5; s dv1a; sleep 9; s dv1b; sleep 13; s dv1c; sleep 6; s dv1d
t 157 44; sleep 4; s dv1e; t 157 44; wait $F; fin
