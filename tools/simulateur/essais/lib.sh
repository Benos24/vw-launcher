cd /data/local/tmp; T0=$(date "+%m-%d %H:%M:%S.000"); P=ma.passat.mib; X=/data/data/$P/shared_prefs/launcher.xml
t() { input tap $1 $2; }; s() { screencap -p > $1.png; }; b() { am broadcast -a fausse.radio "$@" >/dev/null; }
d() { CLASSPATH=/data/local/tmp/doigts.jar app_process / Doigts "$@"; }
home() { input keyevent HOME; sleep 1.5; for i in 1 2; do input swipe 300 400 900 400 160; sleep .7; done; }
page() { home; i=0; while [ $i -lt $1 ]; do input swipe 1000 200 300 200 200; sleep 1.1; i=$((i+1)); done; }   # par le geste : juste que les applis soient a gauche ou a droite
rev() { am broadcast -a fake --ei reverse $1 >/dev/null; }
acc() { am broadcast -a com.unisound.intent.action.ACC_$1 >/dev/null; }
set1() { am start -n $P/.SettingsActivity >/dev/null; sleep 1.6; }
b() { case "$*" in *"--ei boite 33 "*) case "$*" in *"--ez brut"*) ;; *) am broadcast -a fausse.radio --ei boite 33 --es octets "00 00 00 00 00" >/dev/null;; esac;; esac; am broadcast -a fausse.radio "$@" >/dev/null; }
fin() { echo "erreurs $(timeout 5 logcat -d -b crash -t 400 | grep -c "Process: $P") anr $(timeout 6 logcat -d -b events -t "$T0" | grep -c "am_anr.*$P")"; }
# jamais de nom court pour un film ni « screencap -p nom » : Android recevrait « file://nom » a indexer et balaierait tout le disque, en boucle
screenrecord() { set -- $(echo "$*" | sed "s# \([^ /]*\.mp4\)# $PWD/\1#"); command screenrecord "$@"; }
