# tuile Service : a regler, appui long, saisie, decompte, jaune, rouge
. /data/local/tmp/lib.sh; logcat -c
f() { b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 $1 2A"; sleep .5; }
input keyevent HOME; sleep 1; t 248 44; sleep 1.2; input swipe 900 300 300 300 160; sleep 1.2
f "02 2C 2C"; s sl1_1
input swipe 124 555 124 555 800; sleep 1.5; s sl1_2
input text 5430; sleep .6; s sl1_3; dumpsys input_method | grep -m1 mInputShown
fin
