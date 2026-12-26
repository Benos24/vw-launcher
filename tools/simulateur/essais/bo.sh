. /data/local/tmp/lib.sh; f() { b --ei boite $1 --es octets "$2"; }
i=0; while [ -z "$(pidof $P)" ] && [ $i -lt 40 ]; do sleep .5; i=$((i+1)); done; sleep 4; f 65 "01 20"; f 65 "01 21"
for i in 1 2 3 4 5 6 7 8; do sleep 1.3; s bo$i; f 65 "01 21"; done; f 65 "01 20"; sleep 2; s bo9; fin
