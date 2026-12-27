# carte grise pendant Color, petite fenetre du radar sur une appli (violet = fenetre d'origine 920 x 460, jamais visible)
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
case "$1" in contact) page 0; sleep 4; acc ON; sleep 7; command screenrecord --time-limit 12 --bit-rate 12000000 $F/rl5_contact.mp4;;
carplay) page 0; sleep 4; am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null; sleep 1; acc ON; sleep 10; command screenrecord --time-limit 12 --bit-rate 12000000 $F/rl5_carplay.mp4 & R=$!; sleep 1.3; input keyevent HOME; wait $R;;
radar) monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2
for h in 58 0; do b --ei message 1287 --es octets "FF 0A 28 5A 64 FF FF 32 FF 64"; r1 --ei fenetre 2500 --ei barre $h; sleep 1; s radar_$h; sleep 4.5; done
r1 --ei fenetre 2500; sleep .7; s temoin; input keyevent HOME;; esac
logcat -d -s FAUXCOLOR | tail -3; fin
