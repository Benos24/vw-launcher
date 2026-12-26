# renommer pour de vrai puis nom d'origine ; touche du volant apprise et utilisée ; raccourci du haut changé puis remis
. /data/local/tmp/lib.sh; logcat -c; page 0
R() { t 640 676; sleep 1; input swipe 370 230 370 230 900; sleep .9; t 376 490; sleep 1.3; }
R; input text "Bis"; sleep .6; t 874 324; sleep 1.2; s qe8_1; home; R; t 636 324; sleep 1.2; s qe8_2; home
set1; t 128 404; sleep .8; t 1186 51; sleep .6; t 700 185; sleep 1; s qe8_3; input keyevent 131; sleep 1; s qe8_4; t 640 200; sleep 1; s qe8_5; input keyevent HOME; sleep 1.2; page 0; input keyevent 131; sleep 1.8; s qe8_6; input keyevent HOME; sleep 2
set1; t 128 218; sleep .8; t 859 154; sleep 1; s qe8_7; input keyevent HOME; sleep 1; grep -oE '"(key|slot)[^/]*' $X; fin
