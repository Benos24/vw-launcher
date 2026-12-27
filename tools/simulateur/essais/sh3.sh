. /data/local/tmp/lib.sh; input keyevent HOME; sleep 1; input swipe 900 400 300 400 160; sleep 1; input swipe 900 400 300 400 160; sleep 1; t 763 121; sleep 1
for e in 60 A0 00; do b --ei boite 65 --es octets "01 $e"; sleep 1.6; s al_$e; done; fin
