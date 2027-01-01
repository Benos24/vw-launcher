# reafficher, puis menu d'origine
. ./lib.sh; home; set1; t 120 328; sleep 1; t 1040 111; sleep .9; t 240 199; sleep .8; s sg; t 1130 660; sleep .9; s sh; t 1194 111; sleep .8; t 865 392; sleep .9; s si; t 1130 660; sleep .9; s sj; grep -E -o 'name="(order|hidden|name_[^"]*)"' $X; fin
