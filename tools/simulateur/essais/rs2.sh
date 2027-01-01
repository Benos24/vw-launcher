# Ranger (A a Z, valider, origine), renommer, masquer puis reafficher
. ./lib.sh; logcat -c; o() { echo "$1 : $(grep -o 'name="\(order\|hidden\|names\?\|label[^"]*\)">[^<]*' $X | cut -c1-170 | tr '\n' ' ')"; }; home; set1; t 120 328; sleep 1.2; o avant
t 1194 111; sleep .8; t 430 392; sleep .8; s sa; t 1130 660; sleep 1.2; o az; s sb
t 353 280; sleep .8; t 430 392; sleep 1; input text X; sleep .5; s sc; input keyevent BACK; sleep .6; s sd; input keyevent BACK; sleep .5
t 353 280; sleep .8; t 849 392; sleep .8; t 1130 660; sleep 1; o masque; s se; t 1040 111; sleep .9; s sf; fin
