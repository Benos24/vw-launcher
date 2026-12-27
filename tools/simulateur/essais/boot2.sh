# le vrai programme de demarrage d'Android joue notre archive : posee par-dessus celle d'origine (montage passager, rien n'est modifie)
cd /data/local/tmp; Z=/data/local/tmp/cercle.zip; chmod 644 $Z; chcon u:object_r:system_file:s0 $Z
for f in bootanimation bootanimation-dark; do mount -o bind $Z /product/media/$f.zip; done
N=$(getprop debug.sf.nobootanimation); setprop debug.sf.nobootanimation 0; logcat -c; setprop service.bootanim.exit 0; start bootanim; for i in 1 2 3 4 5; do screencap -p > /data/local/tmp/ba$i.png; sleep .6; done
sleep 4; dumpsys meminfo $(pidof bootanimation) | grep -E "TOTAL PSS|TOTAL:|Graphics|GL mtrack" | head -4
screencap -p > ba6.png; setprop service.bootanim.exit 1; sleep .25; screencap -p > ba7.png
for i in 1 2 3 4 5 6 7 8; do pidof bootanimation >/dev/null || break; sleep .3; done; pidof bootanimation && echo "ENCORE LA" || echo "termine apres la demande de fin"
stop bootanim; setprop debug.sf.nobootanimation "${N:-0}"; for f in bootanimation bootanimation-dark; do umount /product/media/$f.zip; done
logcat -d | grep -iE "bootanim" | grep -viE "avc|init" | cut -c1-170 | head -14; mount | grep -c "product/media"
