# simulation en direct : la voiture roule en boucle, avec lave-glace vide, frein desserre, ceinture detachee, 6 litres ; ouvre Etat. Arret : --ei rouler 0
. /data/local/tmp/lib.sh; b --ei rouler 1 --ei etat 224 --ei litres 6 --ei rythme 600 --ez gros true; t 1080 676; sleep 1.2; t 248 44; sleep 1.5; t 110 224; sleep 6; s live; fin; ps -ef | grep -E "dv[12].sh|screenrecord" | grep -v grep
