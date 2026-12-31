# petit message (« Temps efface ») : vu sur la page Performance et en plein ecran ? puis double appui sur un titre, triple appui, double appui au bord, deux doigts
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
t 899 676; sleep 1.6; d 0,0,900,480,580,480,580; sleep .4; s a_message_page; sleep 2.5
dd 640 330; sleep 1.2; s b_plein; d 0,0,900,480,610,480,610; sleep .4; s c_message_plein; sleep 2.5
dd 640 330; sleep 1; dd 200 120; sleep 1; s d_double_sur_titre
d 0,0,50,640,330,640,330 0,150,50,640,330,640,330 0,300,50,640,330,640,330; sleep 1.2; s e_triple
dd 640 330; sleep 1; s f_apres; dd 1262 300; sleep 1; s g_bord
fin
