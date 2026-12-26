. /data/local/tmp/lib.sh; logcat -c
# marche arriere avec radar, boutons juste apres le retour, retour avec Performance ouverte, diagnostic
page 1; b --ei rouler 1 --ei rythme 600 --ez gros true
b --ei message 1287 --es octets "FF 0A 28 5A 64 FF FF 32 FF 64"; sleep .8; s a_radar; rev 1; b --ei message 1287 --es octets "FF 0A 28 5A 64 FF FF 32 FF 64"; sleep 1; s b_recule; rev 0; sleep 4; s c_apres
am start -a android.settings.SETTINGS >/dev/null; sleep 2.5; input keyevent HOME; sleep .6; t 640 676; sleep 1; s d_menu; t 640 676; sleep 1
t 899 676; sleep 1.2; am start -a android.settings.SETTINGS >/dev/null; sleep 2.5; input keyevent HOME; sleep .5; s e_perf_retour; sleep 1.5; s f_perf_apres
home; b --ei message 1285 --es octets "40"; sleep .4; b --ei message 1285 --es octets "00"; b --ei message 1289 --es octets "44 74 0F 0F 00 00"; b --ei boite 24 --es octets "01 02 03"; sleep 1.6
set1; t 118 580; sleep 1.2; t 1010 493; sleep 1.5; s g_diag; fin; b --ei rouler 0
