# radar avec texte : les phrases les plus longues, puis le mode jour, puis la page de reglages
. /data/local/tmp/lib.sh; logcat -c; page 1
rad() { b --ei message 1287 --es octets "$1"; }
rad "FF 28 5A FF 64 FF 18 FF FF 64"; sleep .8; s a_deux; rad "FF FF FF FF 64 FF FF FF FF 64"; sleep .5; s b_rien; sleep 2.5
t 1037 676; sleep 1.5; rad "FF 28 5A FF 64 FF FF FF FF 64"; sleep .8; s c_jour; t 257 496; sleep .8; s d_jour_muet; t 257 496; sleep .3; t 125 496; sleep 1; t 1037 676; sleep 1; fin
