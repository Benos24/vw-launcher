# touche Accueil sur Performance normale, puis en plein ecran
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
t 899 676; sleep 1.6; s vf_1page; input keyevent HOME; sleep 1.5; s vf_2accueil
dumpsys activity activities | grep -m1 ResumedActivity; page 0; t 899 676; sleep 1.6; dd 640 330; sleep 2; s vf_3plein; input keyevent HOME; sleep 1.5; s vf_4accueil
input keyevent HOME; sleep 1.5; s vf_5accueil_encore; page 0; s vf_6fin; fin
