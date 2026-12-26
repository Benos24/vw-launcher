# menu : ordre, renommer, masquer, réglage Applis (tri, origine, volant)
. /data/local/tmp/lib.sh; logcat -c; page 0; cp $X avmenu.xml
A() { input swipe 370 230 370 230 900; sleep .9; }
t 640 676; sleep 1; s qe6_0; A; t 980 260; sleep .8; s qe6_1; input keyevent HOME; sleep 1; t 640 676; sleep 1; A; t 700 490; sleep 1.2; input text "Bis"; sleep .5; s qe6_2; input keyevent HOME; sleep 1.2; home
set1; t 128 404; sleep .8; t 368 240; sleep .6; s qe6_3; t 1060 124; sleep .6; s qe6_4; t 1180 51; sleep .7; s qe6_5; t 1050 51; sleep .6; t 1210 124; sleep .8; s qe6_6; input keyevent HOME; sleep 1; t 640 676; sleep 1; s qe6_7; t 640 676; sleep .6
set1; t 128 590; sleep .7; t 520 621; sleep .8; s qe6_8; fin
