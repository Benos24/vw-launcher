. /data/local/tmp/lib.sh; logcat -c
# essentiel : volume accueil et appli, menu, changement de page, moniteur, performance, jour, reglages fenetres
b --ei rouler 1 --ei rythme 600 --ez gros true; page 0; b --ei vol 14; sleep .7; s a_volume; sleep 3
t 640 676; sleep 1; s b_menu; t 640 676; sleep .8
t 1123 44; sleep 1.2; t 1123 44; sleep 1.6; s c_conduite; t 763 121; sleep 1.4; s d_etat
t 899 676; sleep 1.5; s e_performance; input swipe 900 300 300 300 250; sleep 1.2; s f_offroad; t 899 676; sleep 1.2
t 1092 676; sleep 1; s g_jour; b --ei message 1289 --es octets "00 11 0F 0F 00 00"; b --ei message 1289 --es octets "44 75 0F 11 00 21"; sleep 1.1; s h_clim_jour; t 640 300; sleep .6
b --ei message 1285 --es octets "10"; sleep 1.1; s i_porte_jour; b --ei message 1285 --es octets "00"; sleep 1.6; t 1092 676; sleep 1
am start -a android.settings.SETTINGS >/dev/null; sleep 2.2; b --ei vol 9; sleep .8; s j_volume_appli; sleep 2.6; input keyevent HOME; sleep 1.5; s k_retour; fin
