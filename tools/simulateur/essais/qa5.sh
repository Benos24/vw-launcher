# valeurs extremes (nmea.sh 60 237 1234 -1.2 lance a cote) : descente, cap ; voiture muette ; alertes
. /data/local/tmp/lib.sh; logcat -c; rm -f qa5*.png; acc ON; sleep 1; b --ei rouler 50 --ei rythme 600 --ez gros true
page 1; t 899 676; sleep .8; t 763 121; sleep 20; s qa5a; b --ei rouler 0; sleep 7; s qa5b; t 517 121; sleep 1; s qa5c; page 2; s qa5d; t 763 121; sleep 1; s qa5e
b --ei rouler 60 --ei litres 6 --ei etat 224 --ei rythme 600; sleep 3; s qa5f; t 1092 676; sleep 1; s qa5g; t 1092 676; sleep .8; fin
