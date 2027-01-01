# defilement en direct : Conduite, Etat, Infos (ses 4 vues), puis retour a Conduite. La voiture roule deja (live.sh)
. /data/local/tmp/lib.sh; t 1080 676; sleep 1.2; t 248 44; sleep 1.2; t 110 140; sleep 7; s to1
t 110 224; sleep 18; s to2; t 110 308; sleep 7; s to3; for x in 1000 1080 1160; do t $x 572; sleep 5; done; s to4; t 110 140; sleep 5; s to5; fin
