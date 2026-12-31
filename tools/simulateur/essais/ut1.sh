# nuit / jour malmene : appuis rapides, marche arriere, volume, page qui change, menu ; rien ne doit rester pose sur l'ecran
. /data/local/tmp/lib.sh; logcat -c; w() { dumpsys window windows | grep -c "VW Launcher"; }
page 0; echo "fenetres avant $(w)"; for i in 1 2 3 4 5 6 7; do t 1092 676; sleep .12; done; sleep 1.5; s ut_1rafale7
t 1092 676; sleep .25; rev 1; sleep 1; s ut_2camera; rev 0; sleep 2.5; s ut_3apres
t 1092 676; b --ei vol 9; sleep .7; s ut_4volume; sleep 3
t 1092 676; sleep .1; input swipe 900 300 300 300 160; sleep 1.5; s ut_5page; input swipe 900 300 300 300 160; sleep 1.5; s ut_6page
t 1092 676; sleep .1; t 64 44; sleep 1.2; s ut_7menu; input keyevent HOME; sleep 1
t 1092 676; sleep .15; input keyevent HOME; sleep 1.2; s ut_8fin; echo "fenetres apres $(w)"; grep -o 'name="day" value="[a-z]*"' $X; fin
