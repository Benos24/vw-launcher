# VW Launcher

Launcher Android au style Volkswagen MIB4 pour l'écran TS10S (UIS7862S, Android 13, 1280×720) de la Passat CC.

## Mises à jour par Internet
Le launcher lit `update.json` à la racine de la branche `main`. Si `version` est plus récente que la version installée,
il télécharge l'APK indiqué par `apk` et l'installe. Vérification toutes les 6 h et dès que l'écran se connecte à Internet,
ou à la demande : Réglages du launcher → Mises à jour.

Publier une version :
1. augmenter `versionCode` et `versionName` dans `AndroidManifest.xml` ;
2. `./build.sh` (signé avec `release.keystore`, gardé hors du dépôt) ;
3. copier l'APK dans `releases/VW-Launcher-X.Y.apk` et mettre `update.json` à jour.

## Compilation
Sans Gradle : Android SDK `platforms;android-33` et `build-tools;35.0.0` dans `/opt/android`, puis `./build.sh`.
Icônes : Material Symbols (Apache 2.0), converties par `tools/icons.py`.
