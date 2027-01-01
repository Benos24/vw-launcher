# Volume mis a 10 a l'arret du moteur, plus fort ou plus bas avant. vb1.sh
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
input keyevent HOME; sleep 1
for v in 22 4 10; do acc ON; roule 2; b --ei vol $v; sleep 4; log -t FAUXTW "== volume avant : $v"; roule 0; sleep 3.5; s vb1_$v; input tap 300 300; sleep 1; done
logcat -d -s FAUXTW | grep volume | cut -c1-110; fin
