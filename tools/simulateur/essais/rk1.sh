. /data/local/tmp/lib.sh; logcat -c
# comme dans la voiture : fenetres d'origine coupees, messages 1285 / 1287 / 1289 seulement
settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0; settings put system SYSTEM_FRONT_FRADAR 1
page 0
b --ei message 1285 --es octets "00"; b --ei message 1289 --es octets "44 74 0F 0F 00 00"; b --ei message 1287 --es octets "FF FF FF FF 64 FF FF FF FF 64"
sleep .5; s a_rien
b --ei message 1289 --es octets "44 75 0F 11 00 21"; sleep 1.2; s b_clim; t 640 300; sleep .6
b --ei message 1285 --es octets "40"; sleep 1.2; s c_porte; b --ei boite 65 --es octets "01 20"; sleep .5; s d_porte_reste; b --ei message 1285 --es octets "88"; sleep .7; s e_porte_coffre; b --ei message 1285 --es octets "00"; sleep 1.6
b --ei message 1287 --es octets "FF 0A 28 5A 64 FF FF 32 FF 64"; sleep .9; s f_radar; b --ei message 1287 --es octets "FF FF FF FF 64 FF FF FF FF 64"; sleep 4; s g_fini
am start -a android.settings.SETTINGS >/dev/null; sleep 2.5
b --ei message 1289 --es octets "40 73 0E 11 00 00"; sleep 1.2; s h_clim_appli; t 640 300; sleep .5; b --ei message 1285 --es octets "20"; sleep 1.2; s i_porte_appli; b --ei message 1285 --es octets "00"; sleep 1.4; b --ei message 1287 --es octets "0A FF FF FF 64 FF FF FF FF 64"; sleep .9; s j_radar_appli
input keyevent HOME; fin
