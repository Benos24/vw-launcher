# menu : renommer, trier de A à Z, menu d'origine, page Volant
. /data/local/tmp/lib.sh; logcat -c; page 0
t 640 676; sleep 1; input swipe 370 230 370 230 900; sleep .9; t 376 490; sleep 1.3; input text "Bis"; sleep .7; s qe7_1; input keyevent ENTER; sleep 1; s qe7_2; input keyevent HOME; sleep 1.2; t 640 676; sleep 1; s qe7_3; t 640 676; sleep .6
set1; t 128 404; sleep .8; t 902 124; sleep .7; s qe7_4; input keyevent HOME; sleep 1; t 640 676; sleep 1; s qe7_5; t 640 676; sleep .6
set1; t 128 404; sleep .8; t 1186 51; sleep .8; s qe7_6; t 1070 51; sleep .6; t 1210 124; sleep .8; t 824 430; sleep .9; s qe7_7; input keyevent HOME; sleep 1; t 640 676; sleep 1; s qe7_8; t 640 676; sleep .6; grep -oE '"(app_|order|hidden|name_)[^/]*' $X | head; fin
