# Undercover — jeu de mots à rôles cachés (Android)

Application Android du jeu **Undercover** (version classique française), sur un seul téléphone qu'on se passe.
Interface entièrement en français, sans compte, sans Shizuku, sans débogage, rien ne tourne en arrière-plan.

- Dépôt : https://github.com/monmonint/Undercover
- Télécharger la dernière APK : https://github.com/monmonint/Undercover/releases/latest

## Installation

1. Télécharge `Undercover-X.Y.Z.apk` depuis la dernière release.
2. Ouvre le fichier sur le téléphone et autorise « Installer des applis inconnues » si Android le demande.

Les mises à jour suivantes se font **depuis l'application** : elle vérifie au lancement la dernière release GitHub
(API publique, sans jeton) et affiche « Mise à jour disponible (vX.Y.Z) » avec les notes de version et un bouton
**Mettre à jour** (téléchargement avec progression puis installation). Le bouton **Vérifier les mises à jour**
(écran « À propos et mises à jour ») affiche aussi la version installée.

## ⚠️ Clé de signature permanente — NE JAMAIS LA CHANGER

Toutes les versions sont signées avec la même clé, pour qu'une nouvelle version s'installe par-dessus l'ancienne
sans désinstallation ni perte des mots perso.

- Keystore : `keystore/undercover-release.jks` (alias `undercover`, PKCS12, RSA 4096, valable 100 ans)
- Mots de passe : `keystore/keystore.properties`
- Empreinte SHA-256 du certificat : `C2:14:33:3A:6B:2C:76:84:75:AA:64:1E:98:0F:3D:39:91:75:FB:2F:A0:AA:06:C5:61:8E:9D:1A:DA:90:CA:05`

Le workflow GitHub Actions refuse de publier une APK signée avec une autre clé.
Vérification : `apksigner verify --print-certs Undercover-X.Y.Z.apk`.

## Publier une nouvelle version

1. Dans `app/build.gradle.kts`, augmente `versionCode` (+1) et `versionName` (ex. `1.1.0`).
2. Commit, puis crée et pousse le tag `vX.Y.Z` correspondant au `versionName`.
3. Le workflow `.github/workflows/release.yml` lance les tests, compile, signe avec la clé permanente,
   vérifie l'empreinte et publie la release avec l'asset `Undercover-X.Y.Z.apk`.

En local : `./gradlew testReleaseUnitTest assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.

## Le jeu

- Réglages : nombre de joueurs (3 à 20), noms (ordre modifiable avec les flèches ▲ ▼ ou en glissant la poignée ≡), nombre d'undercovers (conseillé automatiquement), Mr. White activé ou non.
  Les civils doivent rester majoritaires au départ.
- Distribution : chacun maintient son doigt sur la carte pour voir son mot en secret (Mr. White voit « Tu es Mr. White »),
  puis passe le téléphone.
- Tour de description : l'appli affiche l'ordre de parole. Au premier tour, le joueur qui commence est tiré au hasard parmi les joueurs qui ne sont pas Mr. White (Mr. White ne commence jamais).
- Vote : on touche directement le joueur désigné par la table pour l'éliminer.
  En cas d'égalité, on coche les ex æquo : ils redonnent un indice puis la table élimine directement l'un d'eux.
- Le rôle du joueur éliminé est révélé. Si c'est Mr. White, il propose le mot des civils : s'il trouve, il gagne
  (la table peut accepter une réponse proche).
- Victoire : les civils gagnent quand tous les undercovers et Mr. White sont éliminés ; les undercovers gagnent quand
  les intrus encore en jeu (undercovers + Mr. White) sont aussi nombreux que les civils restants.
- Fin de manche : mots et rôles révélés, scores de la soirée, « Nouvelle manche (mêmes joueurs) ».

## Mots

- **1311 paires** intégrées (`app/src/main/assets/words.json`). Sources et liste complète : [docs/SOURCES_MOTS.md](docs/SOURCES_MOTS.md).
- L'appli évite de retirer une paire jouée récemment.

### Importer des mots

Écran **Mes mots / Importer des mots** : bouton **Importer un fichier** (texte, CSV, JSON) ou **Coller du texte**.

Format texte / CSV : une paire par ligne, mots séparés par `;` (ou `,`, tabulation, `/`, `|`) :

```
Café ; Thé
Plage ; Piscine
```

Format JSON :

```json
[["Café", "Thé"], ["Plage", "Piscine"]]
```

ou

```json
[{"civil": "Café", "undercover": "Thé"}]
```

Les paires perso sont conservées sur le téléphone, on peut en supprimer une ou toutes, et les **exporter**
dans un fichier texte. On peut choisir d'utiliser les paires intégrées, les paires perso, ou les deux.

## Développement

Kotlin + Jetpack Compose, minSdk 26, compileSdk 36. Construit avec Gradle 8.14 et JDK 17.
Le dossier `keystore/` contient la clé de signature : ne pas le supprimer ni le remplacer.
`local.properties` (chemin du SDK) n'est pas versionné.
`docs/sources/` garde une copie des pages sources des listes de mots.
