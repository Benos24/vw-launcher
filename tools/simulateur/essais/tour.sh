# tour des ecrans, $1 = nom : 1 voiture, 2 tuiles, 3 Conduite, 4 Etat, 5 portes, 6 clim, 7 radar, 8 volume, 9 Au revoir
. /data/local/tmp/lib.sh; logcat -c
S() { s to_$1_$2; }
F="b --ei boite 65 --es octets"
$F "01 00"; page 1; S $1 1; t 1123 44; sleep 1.2; S $1 2
t 248 44; sleep 1.3; S $1 3; input swipe 900 300 300 300 160; sleep 1.3; S $1 4
$F "01 21"; sleep 1.5; S $1 5; $F "01 00"; sleep 1.8
t 991 676; sleep 1; S $1 8; sleep 5
acc OFF; sleep .9; S $1 9; acc ON; sleep 1.2
fin
