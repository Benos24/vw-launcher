# comme la voiture : flocon de 4 a 6 degres, reserve a 8 litres, trajet garde si moins de 2 h
. /data/local/tmp/lib.sh; logcat -c; D=/data/data/$P/shared_prefs/launcher.xml
input keyevent HOME; sleep 1; acc ON; sleep 1
b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 02 2C 2C 09"; sleep .8; s vo_7
trajet() { grep -o '"drive">[^<]*' $D | cut -d'>' -f2 | awk -F';' '{print "'"$1"' metres " $10 " note " $12}'; }
b --ei rouler 60 --ei rythme 600 --ei litres 8 --ei etat 32; sleep 10; s vo_8; b --ei rouler 0; sleep .3
acc OFF; sleep 1; trajet "coupe :"; acc ON; sleep 1; b --ei rouler 60 --ei rythme 600 --ei litres 8 --ei etat 32; sleep 5; s vo_9; b --ei rouler 0; acc OFF; sleep 1; trajet "repris :"
acc ON; fin
