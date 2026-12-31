# double appui pour le plein ecran de Performance : combien de fois sur 12 est-il pris, a la suite, a des vitesses differentes
. /data/local/tmp/lib.sh; logcat -c; page 0
p() { screencap $PWD/z.raw; dd if=z.raw bs=4 skip=$((4+1280*676+899)) count=1 2>/dev/null | od -An -tx1 | tr -d ' \n'; dd if=z.raw bs=4 skip=$((4+1280*86+640)) count=1 2>/dev/null | od -An -tx1; }
b --ei rouler 2; t 899 676; sleep 1.6; echo "page   $(p)"
for g in 100 150 250 350 450 540 700; do d 0,0,40,640,300 0,$g,40,640,300; sleep 1.2; echo "$g plein  $(p)"; d 0,0,40,640,300 0,$g,40,640,300; sleep 1.2; echo "$g petit  $(p)"; done
rm -f z.raw; s fin; b --ei rouler 0; sleep 6; s apres; fin
