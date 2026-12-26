. /data/local/tmp/lib.sh; logcat -c; g() { grep -o 'slot_start"[^<]*<\?' $X | head -1; }
set1; t 128 580; sleep .8; g; t 1010 621; sleep .8; t 640 5; sleep .6; s pk1_haut; t 60 400; sleep .6; s pk2_gauche
set1; t 128 580; sleep .6; t 1010 621; sleep .8; t 838 200; sleep .8; s pk3_choisi; g
t 1010 621; sleep .8; (t 678 200 &); t 1156 200; sleep .9; s pk4_double; g
t 1010 621; sleep .8; t 838 200; sleep .8; g; s pk5; input keyevent HOME; fin
