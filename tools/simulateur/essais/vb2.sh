# volume a 10 au contact : 22 remis par le poste (muet de panneau), retouche au doigt respectee, mode appel. vb2.sh
. /data/local/tmp/lib.sh; logcat -c; input keyevent HOME; sleep 1; b --ei vol 22; sleep 1; acc OFF; sleep 1
log -t FAUXTW "== contact, poste a 22"; acc ON; sleep .7; b --ei vol 20; sleep 2; log -t FAUXTW "== remis a 20 par le poste 0,7 s apres ; puis doigt a 16"; b --ei vol 16; sleep 11; log -t FAUXTW "== fin 1"
acc OFF; sleep .5; acc ON; sleep 13; log -t FAUXTW "== fin 2 (16 doit etre redevenu 10)"; grep volume_ $X; logcat -d -s FAUXTW | grep -i vol | cut -c1-110; s vb2; fin
