# balayage juste apres une validation (applis a gauche puis a droite, 3 fois) : page atteinte apres Accueil + 2 balayages ; doit toujours etre les tuiles
. /data/local/tmp/lib.sh; logcat -c; page 1
for n in 1 2 3; do for x in 1058 657; do set1; sleep .6; t 126 128; sleep .6; t 777 50; sleep .6; t $x 554; sleep .6; t 1080 418; sleep 1.2; home; sleep 1; s ${n}_$x; t 1123 44; [ $x = 1058 ] && t 157 44; sleep 1.2; done; done
fin
