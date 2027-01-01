# menu d'origine confirme ; vraie touche du volant F6 apprise, utilisee, puis retiree. uinput : code Linux 64 = F6
. ./lib.sh; input keyevent HOME; sleep 5; set1; t 120 328; sleep 1; t 1194 111; sleep .8; t 865 392; sleep .9; t 829 432; sleep 1.2; s ua; echo "reste : $(grep -E -o 'name="(order|hidden)"' $X)"
F=$PWD/tuyau; rm -f $F; mkfifo $F; (uinput - < $F >/dev/null 2>&1 &); exec 3>$F
echo '{"id":1,"command":"register","name":"Volant","vid":4660,"pid":22136,"bus":"usb","configuration":[{"type":100,"data":[1]},{"type":101,"data":[158,64]}]}' >&3; sleep 4
K() { echo "{\"id\":1,\"command\":\"inject\",\"events\":[1,$1,1,0,0,0]}" >&3; sleep .08; echo "{\"id\":1,\"command\":\"inject\",\"events\":[1,$1,0,0,0,0]}" >&3; }
t 1193 47; sleep .8; t 640 268; sleep .9; K 64; sleep 1.2; s ub; t 430 200; sleep 1; s uc; grep -oE 'slot_swc[a-z_]*[0-9]+">[^<]*' $X; input keyevent HOME; sleep 1.5; K 64; sleep 2.5; s ud; input keyevent HOME; sleep 5; set1; t 120 328; sleep .8; t 1193 47; sleep .8; t 1165 268; sleep .8; s ue; grep -oE 'slot_swc[a-z_]*[0-9]+">[^<]*' $X; exec 3>&-; input keyevent BACK; fin
