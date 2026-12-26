# ferme tout a fait le simulateur (jamais adb reboot)
. "$(dirname "$0")/commun.sh"; timeout 10 $A shell sync; timeout 10 $A emu kill >/dev/null
for i in $(seq 1 30); do tasklist | grep -qi "qemu-system\|emulator.exe" || break; sleep 1; done; tasklist | grep -i "qemu\|emulator" || echo "ferme"
