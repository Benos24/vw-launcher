# ouvre le simulateur depuis le SSD et attend qu'il soit pret (a lancer en tache de fond : il vit autant que ce script). ouvre.sh [options en plus]
. "$(dirname "$0")/commun.sh"; S=/c/Dev/VW-Simulateur/Sdk; export ANDROID_HOME="$(cygpath -w $S)" ANDROID_SDK_ROOT="$(cygpath -w $S)"
tasklist | grep -qi qemu-system && { echo "deja ouvert"; exit 1; }
exec $S/emulator/emulator.exe -avd VW_Launcher -no-snapshot -no-boot-anim -gpu ${GPU:-host} -feature ${OPT:--Vulkan,-HostComposition,-GLDMA,-GLDMA2,-GLAsyncSwap,-GLDirectMem,NoDelayCloseColorBuffer} -cores 6 -no-metrics -crash-report-mode never "$@"
