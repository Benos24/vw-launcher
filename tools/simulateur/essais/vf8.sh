# ouvrir Performance (fermee juste avant de facons differentes : $1 = accueil | balaye | bouton) puis double appui, plusieurs fois : le plein ecran doit venir a chaque fois
. /data/local/tmp/lib.sh; logcat -c
p() { screencap $PWD/z.raw; dd if=z.raw bs=4 skip=$((4+1280*676+899)) count=1 2>/dev/null | od -An -tx1 | tr -d ' \n'; }
for n in 1 2 3 4 5 6; do page 0; t 899 676; sleep 1.6; case $1 in accueil) input keyevent HOME;; balaye) input swipe 300 330 1000 330 200;; bouton) t 899 676;; esac; sleep 1.5
[ $1 = accueil ] && page 0; t 899 676; sleep 1.6; a=$(p); d 0,0,50,640,330 0,150,50,640,330; sleep 1.5; b=$(p); [ $b = $a ] && { r=RATE; s rate_$n; } || r=plein; echo "$n $a $b $r"; [ $r = RATE ] && done; rm z.raw; s fin; fin
