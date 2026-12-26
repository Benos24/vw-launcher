. /data/local/tmp/lib.sh; logcat -b all -c
acc ON; page 2; t 899 676; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 22; s m1a; kill $(pidof $P); sleep 4; page 2; t 899 676; sleep 1; s m1b
t 899 676; sleep .6; t 763 121; sleep 1.5; logcat -d -s FAUXTW:I | grep -v 'write(515' | sort | cut -c60-200 | uniq -c | sort -rn | head -8
b --ei rouler 0; sleep 6; s m1c; t 899 676; sleep 1; s m1d; acc OFF; sleep 1; acc ON; sleep 1.5; s m1e
b --ei rouler 60 --ei litres 6 --ei etat 224 --ei rythme 600; sleep 3; t 899 676; sleep .6; t 763 121; sleep 1.2; s m1f; t 1092 676; sleep 1.2; s m1g; t 517 121; sleep 1.2; s m1h; t 1092 676; sleep 1.2; b --ei rouler 0
fin
