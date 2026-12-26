# un geste juste quand l'appli du demarrage (Color) s'ouvre derriere l'accueil. $1 = page de depart, $2 = geste : perf | page | glisse | son | menu (film qb2.mp4)
. /data/local/tmp/lib.sh; logcat -c; rm -f qb2*.png; b --ei rouler 50 --ei rythme 600 --ez gros true; page $1; acc ON; sleep 8.3
screenrecord --bit-rate 14000000 --time-limit 9 qb2.mp4 & i=0; while [ $i -lt 40 ] && ! logcat -d -b events -s wm_on_resume_called | grep -q ColorAct; do sleep .1; i=$((i+1)); done
case $2 in perf) t 899 676;; off) t 899 676; sleep .5; t 763 121;; page) t 1123 44;; glisse) input swipe 300 400 900 400 160;; son) b --ei vol 17;; menu) t 1216 44;; esac
sleep .8; s qb2a; sleep 1.2; s qb2b; sleep 2; s qb2c; wait; t 640 400; sleep .5; input keyevent HOME; sleep 2; s qb2d; fin
