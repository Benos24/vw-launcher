# reperes : fenetres Ranger, Renommer, touche du volant, Theme par defaut, Tout remettre a zero
. ./lib.sh; cp $X avant_rs.xml; home; set1; t 120 328; sleep 1.2; t 1194 111; sleep .9; s ra; input keyevent BACK; sleep .6; t 353 280; sleep .8; s rb; input keyevent BACK; sleep .6
t 1193 47; sleep .9; s rc; t 640 200; sleep 1; s rd; input keyevent BACK; sleep .6; t 120 130; sleep .8; t 1120 47; sleep .9; s re; input keyevent BACK; sleep .6; s rf
t 120 580; sleep .8; t 640 405; sleep .9; t 640 620; sleep .9; s rh; input keyevent BACK; fin
