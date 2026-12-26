# vraie touche du volant (clavier uinput, F5 = 63) apprise puis utilisée partout ; vraie touche Retour (158)
. /data/local/tmp/lib.sh; logcat -c; page 0
F=/data/local/tmp/tuyau; rm -f $F; mkfifo $F; (uinput - < $F >/dev/null 2>&1 &); exec 3>$F
echo '{"id":1,"command":"register","name":"Volant","vid":4660,"pid":22136,"bus":"usb","configuration":[{"type":100,"data":[1]},{"type":101,"data":[158,63]}]}' >&3; sleep 4; home
K() { echo "{\"id\":1,\"command\":\"inject\",\"events\":[1,$1,1,0,0,0]}" >&3; sleep .08; echo "{\"id\":1,\"command\":\"inject\",\"events\":[1,$1,0,0,0,0]}" >&3; }
set1; sleep 1; t 128 404; sleep 1; s qe9_0; t 1186 51; sleep .8; t 700 185; sleep 1; K 63; sleep 1.2; s qe9_1; t 839 212; sleep 1; s qe9_2; input keyevent HOME; sleep 1.2; page 0; K 63; sleep 2; s qe9_3; K 158; sleep 1.5; s qe9_4
home; page 1; t 899 676; sleep 1; K 63; sleep 2; s qe9_5; home; page 1; t 899 676; sleep 1; K 158; sleep 1; s qe9_6; t 640 676; sleep 1; K 158; sleep 1; s qe9_7; set1; K 158; sleep 1.2; s qe9_8
set1; t 128 404; sleep .8; t 1186 51; sleep .8; s qe9_9; grep -oE 'slot_[a-z_]*[0-9]+">[^<]*' $X; exec 3>&-; input keyevent HOME; sleep 1; fin
