# page Performance : 0 a 100 tout a droite, en direct puis garde ; plein ecran ; appui long sur la vitesse moyenne
. /data/local/tmp/lib.sh; logcat -c; home; acc ON; sleep 18; t 899 676; sleep 1.5; s tj2_1; b --ei rouler 1 --ei rythme 386 --ez gros true; sleep 8; s tj2_2; sleep 4; s tj2_3; sleep 6; s tj2_4
input tap 640 320; sleep .12; input tap 640 320; sleep 1.5; s tj2_5; input swipe 450 640 450 640 800; sleep 1.2; s tj2_6; input tap 30 350; sleep 1; input tap 640 320; sleep .12; input tap 640 320; sleep 1.2; s tj2_7; t 899 676; sleep 1; home; fin
