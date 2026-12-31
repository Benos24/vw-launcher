# Jour / nuit avec une carte qui suit en retard, filme. nj5.sh retard_ms suffixe [cas] : quatre appuis ; cas double : deux appuis rapides ; doigt : balayage pendant ; radar : fenetre pendant
. /data/local/tmp/lib.sh; logcat -c; grep -q "name=\"day\" value=\"true\"" $X && cmd uimode night no >/dev/null || cmd uimode night yes >/dev/null; sleep 1.5; am broadcast -a fausse.waze --ei retard $1 >/dev/null; home; sleep 2; s nj$2_0
suit() { cmd uimode night $1 >/dev/null; }   # sur le TS10 le poste le fait lui-meme
screenrecord --bit-rate 16000000 --time-limit 22 nj$2.mp4 & sleep 1.5; settings put system show_touches 1
N=1; grep -q "name=\"day\" value=\"true\"" $X && N=0; for i in 1 2 3 4; do
 if [ $N = 1 ]; then V=no; N=0; else V=yes; N=1; fi
 case $3 in double) t 1092 676; sleep .3; t 1092 676; sleep 3;; doigt) t 1092 676; suit $V; sleep .15; input swipe 1000 200 300 200 200; sleep 1.5; input swipe 300 400 900 400 160; sleep 1.5;;
 radar) t 1092 676; suit $V; b --ei message 1287 --es octets "FF 20 40 FF 64 FF FF FF FF 64"; sleep 3;; *) t 1092 676; suit $V; sleep 4;; esac; done
settings put system show_touches 0; wait; fin; logcat -d -s CARTE | grep -c "couleurs changees"
