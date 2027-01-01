# meme instant du zoom pare-brise, air tout fin puis a demi-finesse (version mesuree)
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; home; acc ON; b --ei rouler 0; sleep 6
for c in 94 54; do for m in 0 1; do
  if [ $m = 1 ]; then touch /data/local/tmp/mode0; chmod 644 /data/local/tmp/mode0; else rm -f /data/local/tmp/mode0; fi
  air "40 34 15 15 00 00"; sleep 8; air "40 $c 15 15 00 00"; sleep 2.2; s gv3_${c}_$m; sleep 6
done; done; rm -f /data/local/tmp/mode0; home; fin
