# Basic Card Score

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/Thorvald-FR/BasicCardScore)](https://github.com/Thorvald-FR/BasicCardScore/releases)

<p align="center"><img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/1.png" alt="Basic Card Score" width="250"></p>

Application Android pour compter les points de plusieurs jeux de cartes — aussi disponible en
[version web (PWA)](https://thorvald-fr.github.io/BasicCardScore/), voir « Version web (PWA) »
ci-dessous.

*A small Android app for scoring several card games — also available as a [web version
(PWA)](https://thorvald-fr.github.io/BasicCardScore/), see "Web version (PWA)" below (English
below).*

## Fonctionnalités

- Écran d'accueil listant 7 jeux de cartes (voir « Jeux pris en charge » ci-dessous), groupés par catégorie ou triés A → Z (préférence mémorisée).
- Chaque jeu a ses propres règles : objectif de points ou nombre de manches fixe, le plus haut ou le plus bas score gagne selon le jeu, scores négatifs autorisés selon le jeu.
- Mode équipes pour les jeux par équipes (Belote) : 2 équipes fixes, avec un champ « membres » libre par équipe.
- Liste de joueurs (nom éditable, score total, historique des manches saisi et corrigeable manche par manche).
- Détection automatique de la victoire — y compris une égalité partagée entre plusieurs joueurs — avec animation de paillettes et podium.
- Redémarrage de partie en conservant les mêmes joueurs.
- Sauvegarde automatique des joueurs, de l'objectif, du jeu sélectionné et du tri préféré (aucune autre donnée) — reprise au prochain démarrage.
- Thème clair/sombre suivant le thème système.
- Interface traduite en 9 langues : anglais, français, espagnol, portugais, hindi, indonésien, russe, allemand, italien.
- 100 % hors ligne : aucune collecte de données, aucun compte, aucune publicité, aucun achat intégré, aucune dépendance Google Play Services.

## Jeux pris en charge

Basic Card Score est un outil de comptage de points indépendant et non officiel. Il n'est produit, approuvé, autorisé ou affilié par aucun éditeur des jeux de cartes listés ci-dessous. Toutes les marques et tous les noms de jeux apparentés appartiennent à leurs propriétaires respectifs (liste identique à celle du dialogue « À propos » de l'app) :

### Jeux cités et leurs éditeurs

- Flip 7 — USAopoly, Inc. (The Op)
- Uno — Mattel
- Skyjo — Magilano (Alexander Bernhardt)
- 6 qui prend ! — AMIGO Spiel + Freizeit (édition française : Gigamic)
- Papayoo — Gigamic
- Skull King — Grandpa Beck's Games
- Belote — jeu traditionnel

## Installation / Téléchargement

- [GitHub Releases](https://github.com/Thorvald-FR/BasicCardScore/releases) — APK signé, publié automatiquement à chaque tag `vX.Y.Z` (`BasicCardScore-vX.Y.Z.apk`, variante `foss`, avec le lien de don). La release contient aussi `BasicCardScore-vX.Y.Z-play.apk` (variante `play`, sans aucun lien de paiement externe — voir « Variantes (flavors) » ci-dessous), signée avec la même clé.
- [<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Thorvald-FR/BasicCardScore)

<!-- Badges à ajouter une fois publié sur ces stores :
[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">](https://f-droid.org/packages/io.github.thorvald_fr.basiccardscore)
[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80">](https://play.google.com/store/apps/details?id=io.github.thorvald_fr.basiccardscore)
-->

Empreinte SHA-256 du certificat de signature, pour vérifier l'APK téléchargé : même keystore que BasicFlipScore, dont ce projet est un clone — `2a51e5addf7fb326ab74a92a38f2268de996a0a90241018b85d5fe03b123b687`.

Vérification : `apksigner verify --print-certs BasicCardScore-vX.Y.Z.apk` (ligne « certificate SHA-256 digest »).

## Version web (PWA)

Une version web (Progressive Web App) de l'application, fonctionnellement identique à l'app Android, est disponible à l'adresse :

**https://thorvald-fr.github.io/BasicCardScore/**

Entièrement hors ligne après la première visite (aucun traqueur, aucune police ni bibliothèque chargée depuis un CDN externe — tout est servi depuis ce dépôt), installable comme une app sur mobile et sur ordinateur :

- **Android (Chrome)** : ouvrir le lien ci-dessus, puis menu ⋮ → « Installer l'application » (ou « Ajouter à l'écran d'accueil »).
- **iPhone/iPad (Safari)** : ouvrir le lien ci-dessus, puis bouton Partager → « Sur l'écran d'accueil ».
- **PC (Chrome/Edge)** : ouvrir le lien ci-dessus, puis cliquer sur l'icône d'installation dans la barre d'adresse.

Le code source de cette version se trouve dans [`Version PWA/`](Version%20PWA/), déployée automatiquement sur GitHub Pages par [`.github/workflows/pages.yml`](.github/workflows/pages.yml) à chaque modification poussée sur `master`.

## Build

Projet Gradle Kotlin/Compose, un seul module `:app`.

```powershell
.\gradlew.bat assembleDebug     # APK debug
.\gradlew.bat assembleRelease   # APK release (R8 minify + shrink resources)
.\gradlew.bat test              # tests unitaires
.\gradlew.bat lint              # Android Lint
```

Prérequis : JDK 17 (aucun téléchargement automatique de toolchain — compatible avec un environnement de build sans accès réseau, comme F-Droid), Android SDK (`compileSdk`/`targetSdk` 37, `minSdk` 26).

La signature de release lit `key.properties` (voir `key.properties.example`, à copier et compléter) ou, en CI, les variables d'environnement `RELEASE_STORE_FILE`/`RELEASE_STORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD` ; en leur absence, l'APK release est simplement produite non signée (F-Droid compile depuis les sources et signe lui-même l'APK qu'il publie, donc ce point ne le concerne pas). Un tag `vX.Y.Z` poussé sur GitHub déclenche `.github/workflows/release.yml`, qui construit l'APK release signée et l'attache à la *release* GitHub correspondante.

### Variantes (flavors)

Deux variantes (`productFlavors`, dimension `distribution`), même `applicationId` :

- **`foss`** — GitHub Releases, F-Droid, Obtainium. Affiche le lien de don (Liberapay/GitHub Sponsors).
- **`play`** — pour Google Play et tout autre store dont la politique interdit les liens de paiement externes. Ne contient **aucun** lien de don ni de paiement externe.

L'APK `-play` (`BasicCardScore-vX.Y.Z-play.apk`) est aussi attachée aux GitHub Releases, signée avec la même clé que l'APK `foss` — utile pour un store autre que Google Play qui interdirait lui aussi ces liens, sans avoir à passer par la Play Console.

```powershell
.\gradlew.bat assembleFossRelease   # APK release foss, publiée par .github/workflows/release.yml
.\gradlew.bat assemblePlayRelease   # APK release play, aussi publiée par .github/workflows/release.yml
.\gradlew.bat bundlePlayRelease     # AAB release play, à envoyer manuellement sur la Play Console
```

## Confidentialité

Voir [`PRIVACY.md`](PRIVACY.md) — en résumé : aucune donnée collectée, aucune permission réseau.

## Licence

Ce projet est distribué sous licence **GNU GPL v3.0 ou ultérieure** — voir [`LICENSE`](LICENSE).

Basic Card Score est un outil non officiel, sans lien avec l'éditeur ou le détenteur des droits d'un jeu de cartes en particulier — voir « Jeux pris en charge » ci-dessus pour le détail par jeu.

## Développement assisté par IA

Le code de cette application a été écrit avec l'assistance de Claude (Anthropic), via Claude Code. Chaque modification a été relue, testée manuellement sur appareil et validée par le développeur, qui en assume l'entière responsabilité.

## Contribuer

Les *issues* et *pull requests* sont bienvenues. Le projet reste volontairement simple (pas de Hilt, pas de Room, pas de multi-module) — merci de garder cet esprit dans vos contributions.

## Soutenir le développeur

[Liberapay](https://liberapay.com/Thorvald-FR) · [GitHub Sponsors](https://github.com/sponsors/Thorvald-FR)

Ces liens n'apparaissent que dans la variante **foss** de l'app (GitHub Releases, F-Droid, Obtainium) — la politique de paiement de Google Play interdit tout lien de don externe direct, donc la variante **play** (Google Play) n'en contient aucun. Voir « Variantes (flavors) » ci-dessus. La version web (PWA) les affiche aussi, étant distribuée comme la variante `foss`.

---

## English

<p align="center"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Basic Card Score" width="250"></p>

An Android app for scoring several card games: a home screen lists 7 card games, each with its own rules (editable target score or a fixed number of rounds, highest or lowest score wins, negative scores allowed depending on the game), grouped by category or sorted A→Z. A teams mode (Belote) handles games played by 2 fixed teams with a free-text "members" field. Each game's score screen has a player list (editable name, running total, round-by-round history that can be corrected after entry), automatic win detection — including ties, which share the win — with a sparkle animation and podium, and "new game" that keeps the same players. Players, the target score, the selected game and the sort preference are saved automatically (no other data) and restored on next launch. Light/dark theme follows the system setting. Translated into 9 languages (English, French, Spanish, Portuguese, Hindi, Indonesian, Russian, German, Italian). Fully offline: no data collection, no account, no ads, no in-app purchases, no Google Play Services dependency.

Built with Kotlin and Jetpack Compose (Material3), single Gradle module `:app`.

### Supported games

Basic Card Score is an independent, unofficial scorekeeping tool. It is not produced, endorsed, licensed or affiliated by the publishers of the card games listed below. All related trademarks and card game names belong to their respective owners (same list as the app's "About" dialog):

### Games mentioned and their publishers

- Flip 7 — USAopoly, Inc. (The Op)
- Uno — Mattel
- Skyjo — Magilano (Alexander Bernhardt)
- 6 qui prend! — AMIGO Spiel + Freizeit (French edition: Gigamic)
- Papayoo — Gigamic
- Skull King — Grandpa Beck's Games
- Belote — traditional game

### Installation / Download

- [GitHub Releases](https://github.com/Thorvald-FR/BasicCardScore/releases) — signed APK, published automatically on every `vX.Y.Z` tag (`BasicCardScore-vX.Y.Z.apk`, `foss` flavor, with the donation link). The release also includes `BasicCardScore-vX.Y.Z-play.apk` (`play` flavor, with no external payment link at all — see "Flavors" below), signed with the same key.
- [<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Thorvald-FR/BasicCardScore)

<!-- Badges to add once published on these stores:
[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">](https://f-droid.org/packages/io.github.thorvald_fr.basiccardscore)
[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80">](https://play.google.com/store/apps/details?id=io.github.thorvald_fr.basiccardscore)
-->

Signing certificate SHA-256 fingerprint, to verify the downloaded APK: same keystore as BasicFlipScore, of which this project is a clone — `2a51e5addf7fb326ab74a92a38f2268de996a0a90241018b85d5fe03b123b687`.

Verification: `apksigner verify --print-certs BasicCardScore-vX.Y.Z.apk` (the "certificate SHA-256 digest" line).

### Web version (PWA)

A web version (Progressive Web App) of the app, functionally identical to the Android app, is available at:

**https://thorvald-fr.github.io/BasicCardScore/**

Fully usable offline after the first visit (no tracker, no font or library loaded from an external CDN — everything is served from this repo), installable like an app on mobile and desktop:

- **Android (Chrome)**: open the link above, then menu ⋮ → "Install app" (or "Add to Home screen").
- **iPhone/iPad (Safari)**: open the link above, then the Share button → "Add to Home Screen".
- **PC (Chrome/Edge)**: open the link above, then click the install icon in the address bar.

The source for this version lives in [`Version PWA/`](Version%20PWA/), deployed automatically to GitHub Pages by [`.github/workflows/pages.yml`](.github/workflows/pages.yml) on every push to `master` that changes it.

### Flavors

Two product flavors (`distribution` dimension), same `applicationId`:

- **`foss`** — GitHub Releases, F-Droid, Obtainium. Shows the donation link (Liberapay/GitHub Sponsors).
- **`play`** — for Google Play and any other store whose policy forbids external payment links. Contains **no** donation or external payment link at all.

The `-play` APK (`BasicCardScore-vX.Y.Z-play.apk`) is also attached to GitHub Releases, signed with the same key as the `foss` APK — useful for a store other than Google Play that also forbids these links, without going through the Play Console.

```powershell
.\gradlew.bat assembleFossRelease   # foss release APK, published by .github/workflows/release.yml
.\gradlew.bat assemblePlayRelease   # play release APK, also published by .github/workflows/release.yml
.\gradlew.bat bundlePlayRelease     # play release AAB, uploaded manually to the Play Console
```

### Support the developer

[Liberapay](https://liberapay.com/Thorvald-FR) · [GitHub Sponsors](https://github.com/sponsors/Thorvald-FR)

These links only appear in the **foss** flavor (GitHub Releases, F-Droid, Obtainium) — Google Play's payment policy forbids direct external donation links, so the **play** flavor (Google Play) has none. See "Flavors" above. The web version (PWA) shows them too, since it's distributed like the `foss` flavor.

### AI-assisted development

The code of this app was written with the assistance of Claude (Anthropic), using Claude Code. Every change was reviewed, manually tested on a device and approved by the developer, who takes full responsibility for it.

### Contributing

Issues and pull requests are welcome. The project stays deliberately simple (no Hilt, no Room, no multi-module) — please keep that spirit in your contributions.

Licensed under **GNU GPL v3.0 or later** — see [`LICENSE`](LICENSE). Privacy policy: [`PRIVACY.md`](PRIVACY.md) — no data collected, no network permission.

Basic Card Score is an unofficial tool, not produced, endorsed, or affiliated with the publisher or rights holder of any specific card game — see "Supported games" above for the breakdown by game.
