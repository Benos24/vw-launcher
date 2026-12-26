. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }; q() { settings put system $1 $2; }; n() { dumpsys window windows | grep -c "Window #.*VW Launcher"; }
home; echo "fenetres avant $(n)"
f 65 "01 21"; sleep .8; t 1092 676; sleep 1; s fb01_porte_jour; t 1003 676; sleep 1; s fb02_porte_page; f 65 "01 20"; sleep 1.6; s fb03_page_apres; t 1003 676; sleep 1
f 33 "45 74 05 0a 02"; sleep 1; s fb04_clim_moniteur_jour; t 640 300; sleep .6; s fb05_fermee; t 1092 676; sleep 1; home
t 640 676; sleep .8; f 34 "00 03 04 07"; sleep .8; s fb06_menu_radar; sleep 3.2; s fb07_menu; t 640 676; sleep .8
input swipe 890 250 890 250 800; sleep 1; f 65 "01 24"; sleep .8; s fb08_dlg_porte; f 65 "01 20"; sleep 1.7; s fb09_dlg; t 60 650; sleep .8
for i in 1 2 3 4 5 6; do f 65 "01 21"; f 34 "00 01 02 03"; f 33 "45 74 05 0a 02"; f 65 "01 20"; b --ei vol $((i+8)); done; sleep .5; s fb10_rafale; sleep 9; s fb11_apres; echo "fenetres apres $(n)"
f 65 "01 21"; sleep .5; input swipe 900 400 300 400 200; sleep .8; s fb12_balaye; f 65 "01 20"; sleep 1.5; fin
