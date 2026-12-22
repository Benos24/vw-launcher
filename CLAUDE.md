# VW Launcher – notes de projet

- Utilisateur francophone (Benos24) : répondre en français.
- Appareil cible : écran TS10S (UIS7862S, Android 13, 1280×720), Passat CC. Le launcher ne modifie que l'accueil et le menu ; les applis de l'écran (Radio, Bluetooth, Car info, ZLINK…) gardent leur interface.
- Pas de nom ni de logo Volkswagen protégé dans l'interface : style MIB4 « inspiré », icônes Material Symbols.
- Java pur, UI construite en code (`Ui.px()` met à l'échelle les mesures de la maquette 1280×720). Pas d'AndroidX.
- Build : `./build.sh` (aapt2 + javac -source 8 + d8 de build-tools 35 + apksigner). Le d8 de build-tools 34 plante sur les classes internes.
- Signature : `release.keystore` n'est PAS dans le dépôt ; l'utilisateur en garde une copie. Sans la même clé, les mises à jour sont refusées par Android.
- Publication : bump `versionCode`/`versionName`, build, `releases/VW-Launcher-X.Y.apk`, `update.json`, push sur `main`.
- Auto-tests : `tools/StyleCheck.java` (icônes par nom d'appli, comparaison de versions).
- Écran = plateforme **Topway** (`com.tw.*`), pas FYT. `Tw.java` : service `com.tw.service.xt` (volume, source, touches radio/BT), diffusions `com.tw.music` / `com.tw.bt`, `TWUtil` (fréquence, muet, phares ; seule écriture : rendre le son à la radio, `keepPlaying`).
- `NavWindow.java` : fenêtre libre + `moveTaskToFront(numéro, dimensions)`. Le numéro est déduit en encadrant l'ouverture de deux tâches vides (`NavMark`), mais il est FAUX si l'appli était déjà ouverte : tous les candidats sont gardés et chaque ordre part à tous. Ne jamais « oublier » un numéro. Android 13 ignore « plein écran » sur une fenêtre déjà ouverte : ne pas revenir à `startActivity`. `holdNav()` : à appeler dès qu'une appli s'ouvre.
- Le launcher d'origine (`com.dofun.variety`) est chiffré (360 Jiagu) : seuls manifeste et ressources se lisent.
- `HomeService` = service d'accessibilité « VW Launcher ». Son raccourci Android affiche un bouton flottant : dire à l'utilisateur de laisser « Raccourci » désactivé.
- Tests : émulateur gardé ouvert pendant toute la session (demande de l'utilisateur), un seul démarrage ; essais groupés.
- L'utilisateur est en plein écran : ne jamais réserver de place fixe à la barre système, ne jamais mettre de fond noir ou de fausse carte à la place du GPS.
- `HomeService.sees()` peut répondre faux à tort sur cet écran : ne s'en servir que quand il répond vrai.
- `Sheet.java` : la page voiture et le menu sont des fenêtres au-dessus de la carte ; la carte ne bouge jamais quand on change de page. Ne pas revenir à cacher / remontrer la carte.
- Barre système : Android 13 la force dès qu'une fenêtre libre est visible (`DisplayPolicy.mForceShowSystemBars`). Seule parade : notre barre du haut dans une fenêtre `TYPE_ACCESSIBILITY_OVERLAY` (service « VW Launcher » requis). Dans ce cas ne pas demander `SYSTEM_UI_FLAG_FULLSCREEN`, sinon Android redimensionne l'accueil à chaque fois.
