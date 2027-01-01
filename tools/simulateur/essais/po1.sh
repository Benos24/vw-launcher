# nouvelles fenetres : portes puis radar, plein ecran. po1.sh
. /data/local/tmp/lib.sh; logcat -c; porte() { b --ei message 1285 --es octets "$1"; }; radar() { b --ei message 1287 --es octets "$1"; }
input keyevent HOME; sleep 1; acc ON; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; porte "00"; sleep 4
porte "40"; sleep .45; s a_ouvre; sleep 1.3; s b_avg; porte "C0"; sleep 2; s c_avant; porte "C8"; sleep 2; s d_coffre; porte "00"; sleep .6; s e_ferme; sleep .4; s e_ferme2; sleep 3
R="FF 20 40 FF 64 FF FF FF FF 64"; radar "$R"; sleep .8; s g_radar1; radar "$R"; sleep .5; s g_radar2
R="FF FF FF FF 20 40 60 70 FF 64"; radar "$R"; sleep .8; radar "$R"; sleep .9; s h_radar3; R="FF 20 40 FF 20 40 60 70 FF 64"; radar "$R"; sleep .8; radar "$R"; sleep .9; s i_radar4
logcat -d | grep -E "FATAL|AndroidRuntime|W VW" | head; fin
