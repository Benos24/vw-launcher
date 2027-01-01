# age de l'image du volume dans les cas de la voiture : ph13.sh suite | clim | carplay (version tracee « PHOTO »)
. /data/local/tmp/lib.sh; logcat -c
v() { log -t PHOTO "### $1"; am broadcast -n com.tw.service/.R1 -a fausse.radio --ei vol $2 --ei haut 58 >/dev/null & am broadcast -a fausse.radio --ei vol $2 >/dev/null; }
home; acc ON; sleep 11; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 2
case $1 in
suite) for i in 1 2 3 4 5; do v "suite $i" $((i+9)); sleep 2.8; done;;
clim) b --ei message 1289 --es octets "40 54 15 15 00 00"; sleep 1; for i in 1 2 3; do b --ei message 1289 --es octets "40 9$i 15 15 00 00"; sleep 4; done; v "pendant la clim" 12; sleep 6; v "apres la clim" 13; sleep 3.5;;
carplay) for i in 1 2 3; do am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null 2>&1; sleep 7; input keyevent HOME; sleep $i; v "retour depuis $i s" $((i+9)); sleep 3.5; done;;
esac
logcat -d -s PHOTO | grep -vE "^---" | cut -c7-18,32-230 | tail -45; home; fin
