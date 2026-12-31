# plein ecran, puis touche Accueil, balayages, et reouverture : l'etat du bouton et de la page doivent suivre
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
t 899 676; sleep 1.6; dd 640 330; sleep .1; dd 640 330; sleep .1; dd 640 330; sleep 1.5; s vf_1plein
input keyevent HOME; sleep 1.5; s vf_2accueil; input swipe 300 400 900 400 160; sleep .7; s vf_3balaye1; input swipe 300 400 900 400 160; sleep .7; s vf_4balaye2
t 899 676; sleep 1.6; s vf_5ouvre; dd 640 330; sleep 2; s vf_6plein; t 899 676; sleep 1; s vf_7appui; dd 640 330; sleep 1.5; s vf_8
fin
