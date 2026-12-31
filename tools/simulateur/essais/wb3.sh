# film de la fermeture de « Au revoir » quand la voiture reparle. wb3.sh nom
. /data/local/tmp/lib.sh; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
home; acc ON; roule 2; sleep 3; roule 0; sleep 7; screenrecord --time-limit 6 --bit-rate 12M $1.mp4 & sleep 1; roule -1; sleep 3; roule 2; wait; fin
