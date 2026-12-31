# CarPlay relie sans que ZLINK l'ait annonce au launcher (film du 31 decembre 2026) : « Au revoir » doit voir le telephone ; puis retour depuis CarPlay
. /data/local/tmp/lib.sh; logcat -c; home; Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 7; home
am broadcast -a fausse.morceau --es titre "Couci Couca" --es artiste "Draganov, TIF" --ei duree 153000 --ei position 41000 --ei etat 1 >/dev/null; sleep 1
b --ei rouler 2 --ei etat 0 --ei rythme 600 --ez gros true; sleep 3; s wc_1; b --ei rouler 0; sleep 5; s wc_2; b --ei rouler 2; sleep 2; s wc_3; b --ei rouler 0
am force-stop com.zjinnova.zlink; $Z DISCONNECT >/dev/null; fin
