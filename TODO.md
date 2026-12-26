# TODO

Idées de fonctionnalités à développer (voir aussi « Règles de travail générales » dans `CLAUDE.md` : ne pas implémenter sans demande explicite).

## Gestion de plusieurs jeux — plan validé

Objectif principal de ce projet, cloné depuis BasicFlipScore (compteur de points mono-jeu pour
Flip 7). Plan validé avec l'utilisateur, par étapes, un commit par étape. **Ce plan a été perdu
une fois** entre deux sessions (discuté uniquement en conversation, jamais écrit dans le dépôt) —
d'où sa présence ici : tenir cette section à jour à chaque étape plutôt que de compter sur
l'historique de conversation.

### Étape 1 — Renommage et nettoyage : FAIT
`applicationId`/`namespace`/nom/sous-titre, flavors foss/play, signature `key.properties`,
`release.yml`, suppression du contenu Flip 7, CLAUDE.md réécrit. Deux écarts résiduels trouvés et
corrigés dans une session suivante : `versionName` passé à `1.0.0`, suppression de
`gradle/gradle-daemon-jvm.properties` (régénéré par un sync IDE, jamais suivi par git).

### Étape 2 — Modèle de jeux (`GameRules`) : FAIT (modèle seul)
`ui/games/GameRules.kt` (pur Kotlin, sans dépendance Android, pour rester testable en JUnit pur à
l'étape 5) : `WinDirection` (HIGHEST/LOWEST), `EndCondition` (TARGET/FIXED_ROUNDS), `GameCategory`
(regroupement de l'écran d'accueil, indépendant du sens de victoire — ex. Skull King est HIGHEST
mais catégorisé "Plis et paris", pas "le plus haut gagne"), `GameRules` (id, nom non traduit,
catégorie, sens, condition de fin, objectif/nombre de manches par défaut, scores négatifs
autorisés, mode équipes), `GameCatalog` avec les 7 jeux de la v1 :

| Jeu | Catégorie | Sens | Fin | Objectif/manches | Négatifs | Équipes |
|---|---|---|---|---|---|---|
| Flip 7 | Course aux points | HIGHEST | TARGET | 200 | non | non |
| Uno | Course aux points | HIGHEST | TARGET | 500 | non | non |
| Skyjo | Le moins de points | LOWEST | TARGET | 100 | oui | non |
| 6 qui prend | Le moins de points | LOWEST | TARGET | 66 | non | non |
| Papayoo | Le moins de points | LOWEST | FIXED_ROUNDS | 0 (= nb. de joueurs) | non | non |
| Skull King | Plis et paris | HIGHEST | FIXED_ROUNDS | 10 | oui | non |
| Belote | En équipes | HIGHEST | TARGET | 1000 | non | oui |

**Règle de fin de partie et de victoire généralisée, validée avec l'utilisateur** (remplace la
règle "premier de la liste à franchir l'objectif" encore utilisée par `GameViewModel.winner`
aujourd'hui — pas encore câblée, voir étape 3 ci-dessous) :
- TARGET : la partie se termine dès qu'un joueur atteint ou dépasse l'objectif (seuil franchi).
  Le **gagnant est le meilleur total selon le sens du jeu** parmi tous les joueurs à ce
  moment-là (le plus haut pour HIGHEST, le plus bas pour LOWEST) — **pas forcément celui qui a
  déclenché la fin** en étant le premier à franchir le seuil. Ça s'applique aussi bien à
  HIGHEST+TARGET (Flip 7, Uno, Belote) qu'à LOWEST+TARGET (Skyjo, 6 qui prend) : la logique est
  désormais la même pour les deux sens, alors qu'aujourd'hui seul LOWEST aurait ce comportement.
- FIXED_ROUNDS (Papayoo, Skull King) : fin après N manches jouées (N = nombre de joueurs pour
  Papayoo) ; gagnant = meilleur total selon le sens du jeu parmi tous les joueurs.
- **Égalité réelle sur le meilleur total : victoire partagée (ex aequo)**, pas de départage par
  l'ordre de la liste des joueurs. Bannière du type « Égalité : Alice et Bob gagnent la partie ! »,
  podium cohérent (deux joueurs à la 1ère place). *(Décision qui annule et remplace une réponse
  précédente de l'utilisateur, qui avait d'abord validé un départage par l'ordre de la liste.)*

### Étape 3 — Interface : FAIT
Pas de sélecteur de jeu en haut de l'écran de score (c'était le plan initial) — remplacé par un
**écran d'accueil** séparé, sur demande explicite de l'utilisateur :
- FAIT : `HomeScreen.kt` liste les 7 jeux groupés par catégorie (titres de catégorie traduits
  dans les 9 langues) avec un rappel de règle par jeu (ex. « Objectif 200 · le plus haut gagne »),
  bouton de tri « Par catégorie » / « A → Z » mémorisé (DataStore), carte « Reprendre : <jeu> »
  si une partie est en cours (basé sur un flag `gameInProgress` persisté — l'historique des
  manches lui-même n'est pas persisté), confirmation avant de changer de jeu en cours de partie
  (scores réinitialisés, joueurs conservés). `AppRoot.kt` bascule accueil/score via un état dans
  `GameViewModel` + `BackHandler` (pas de Navigation Compose, volontairement, pour 2 écrans).
  Menu « Conditions et licence »/dons déplacé de l'écran de score vers l'accueil ; l'écran de
  score a maintenant une flèche retour vers l'accueil à la place. Titres de catégorie resserrés/
  mis en valeur (labelLarge majuscules couleur primary) après un retour utilisateur sur la première
  capture.
- FAIT : règle de victoire généralisée câblée dans `GameViewModel` — `isGameOver` lit
  `GameRules.endCondition` (TARGET : un joueur atteint/dépasse l'objectif ; FIXED_ROUNDS :
  `roundsPlayed` atteint le nombre de manches, corrige au passage un bug latent où un jeu
  FIXED_ROUNDS terminait la partie dès qu'un total dépassait ce nombre). `winners` (liste) lit
  `GameRules.winDirection` pour trouver le(s) meilleur(s) total(aux) parmi tous les joueurs — plus
  "premier de la liste à franchir le seuil". Égalité réelle → victoire partagée (bannière
  `winner_banner_tie`, 9 langues, et podium qui regroupe les joueurs à égalité sur une même
  marche ; noms joints via `android.icu.text.ListFormatter`, localisé sans ressource
  supplémentaire). Podium trié selon `winDirection` (ascendant pour LOWEST) au lieu de toujours
  décroissant. Testé sur appareil réel : Skyjo (LOWEST+TARGET, le premier à franchir l'objectif ne
  gagne pas), égalité à deux, Skull King (FIXED_ROUNDS, ne termine plus après une seule manche).
- FAIT : affichage « Manche {jouées}/{N} » pour les jeux FIXED_ROUNDS — le champ objectif passe
  en pleine largeur, libellé « Nombre de manches » avant la 1ère manche puis « Manche X/N »
  ensuite (l'indicateur « Tours joués » séparé disparaît pour ces jeux, l'info est dans ce
  libellé). Les jeux TARGET gardent l'affichage inchangé. Signe "-" autorisé dans la saisie des
  manches (`PlayerRow` : `RoundChip`/`RoundInputChip`) uniquement quand `allowNegativeScores` est
  vrai pour le jeu sélectionné (`sanitizeScoreInput`, un seul "-" en tête). Testé sur appareil
  réel : Skull King affiche « Manche 1/2 », Skyjo accepte "-12", Flip 7 rejette le "-".
- FAIT : mode équipes (Belote) — `GameViewModel.applyTeamsRoster()` ramène la liste à exactement
  2 entrées en entrant dans un jeu `teamsMode` (garde les 2 premières, noms personnalisés
  préservés ; un nom encore par défaut est rebaptisé "Équipe 1"/"Équipe 2"). Pas de bouton
  ajouter/supprimer (addPlayer() no-op en mode équipes, bouton masqué ; suppression déjà masquée
  d'elle-même par `canRemove`). Chaque ligne a en plus un champ libre "membres" (`PlayerState
  .members`, ex. "Alice et Bob", texte descriptif non structuré, persisté dans DataStore comme
  les noms). Testé sur appareil réel : entrée dans Belote depuis un jeu à 3 joueurs (ramené à 2,
  noms/membres conservés), scores et victoire d'équipe corrects, persistance après redémarrage.

### Étape 4 — Marques et textes : FAIT
Dialogue "À propos" (`AboutDialog`, même style que `LicenseDialog`), ouvert depuis une nouvelle
entrée de menu "À propos" dans `OverflowMenu` (accueil). Contenu (`about_text`) : mention que
l'app est un outil indépendant et non officiel, puis la liste des 7 jeux avec leur éditeur/
détenteur de marque — **chaque propriétaire vérifié par recherche avant d'écrire le texte**, pas
deviné :
- Flip 7 — The Op Games (USAopoly). Quelques fiches revendeur citent aussi "Catch Up Games" ou
  "Randolph" sans explication (éditions régionales probables, non élucidé) — The Op Games retenu
  comme éditeur principal.
- Uno — Mattel, Inc. (marque déposée USPTO confirmée, dépôt 1974, enregistrée 1975).
- Skyjo — Magilano. Nuance trouvée mais non résolue : le dépôt de marque USPTO lui-même est au nom
  d'un individu, Alexander Bernhardt (le créateur du jeu), pas de la société Magilano — "Magilano"
  retenu dans le texte comme éditeur, plus reconnaissable publiquement.
- 6 qui prend! — Amigo Spiele (éditeur allemand d'origine), édition française distribuée par
  Gigamic — les deux sont cités plutôt que de trancher, l'ambiguïté (plusieurs éditions
  régionales sous des noms différents : Take 5, Take 6, Mayfair Games aux USA...) ne permettant
  pas de désigner un seul propriétaire avec certitude.
- Papayoo — Gigamic. L'attribution à Bruno Cathala envisagée avant vérification s'est révélée
  **non fondée** (aucune source ne le relie au jeu) et a été abandonnée ; le designer crédité par
  Gigamic est "GB Concept", non expliqué davantage.
- Skull King — Grandpa Beck's Games, Inc. (marque déposée USPTO confirmée, 2017/2021).
- Belote — jeu traditionnel, sans éditeur ni détenteur de marque (déjà établi).

**Correction du 2026-12-26** (avant passage du dépôt en public, demande explicite de l'utilisateur après une nouvelle vérification) : Flip 7 → « USAopoly, Inc. (The Op) » (au lieu de « The Op Games ») ; Skyjo → « Magilano (Alexander Bernhardt) » (le nom du créateur, déposant de la marque USPTO, ajouté entre parenthèses plutôt que tranché contre Magilano) ; 6 qui prend! → « AMIGO Spiel + Freizeit » (au lieu de « Amigo Spiele », raison sociale exacte de l'éditeur allemand), édition française Gigamic conservée ; Belote → la précision « sans éditeur ni détenteur de marque » supprimée, ne reste que « jeu traditionnel » (jugée redondante). Liste et titre (« Jeux cités et leurs éditeurs ») mis à jour dans les 9 langues de `about_text`, dans le README (FR/EN) et dans `Version PWA/js/i18n.js` — les trois doivent toujours rester identiques (voir « Internationalisation » dans `CLAUDE.md`).

Texte traduit dans les 9 langues (noms de jeux et d'éditeurs non traduits, comme `logo_title`).
Testé sur appareil réel : le dialogue s'ouvre depuis le menu ⋮ de l'accueil, affiche le texte
correctement (défilement si besoin) et se ferme avec "Fermer".

### Étape 5 — Vérifications : FAIT
Logique de fin de partie/gagnant extraite de `GameViewModel` vers un nouvel objet pur
`RulesEngine` (`ui/games/GameRules.kt`) qui n'opère que sur des totaux (`List<Int>`), le nombre de
manches jouées et un `GameRules` — aucune dépendance Android/Compose. `GameViewModel.isGameOver`/
`.winners` délèguent désormais à `RulesEngine` (comportement inchangé). `RulesEngineTest.kt`
(`app/src/test`, JUnit pur) : 17 tests couvrant fin de partie + gagnant pour les 7 jeux, égalité
(victoire partagée), scores négatifs (Skyjo, Skull King), mode équipes (Belote, 2 totaux), et les
cas limites (objectif non défini, partie en cours, aucun joueur). `./gradlew.bat
assembleFossRelease assemblePlayRelease testFossDebugUnitTest` passent (R8 minifyEnabled inclus).
Modification touchant la détection de victoire → vérifiée sur appareil réel après refactor
(Flip 7, égalité 205/205 → bannière « Égalité : ... gagnent la partie ! », comportement identique
à avant le refactor).

**Récapitulatif final — les 5 étapes du plan multi-jeux sont terminées** : renommage (étape 1),
modèle `GameRules`/`GameCatalog` + règle de victoire généralisée (étape 2), écran d'accueil +
navigation + affichage par jeu (Manche X/N, scores négatifs) + mode équipes (étape 3), dialogue
"À propos" avec marques vérifiées (étape 4), moteur de règles extrait et testé (étape 5). L'app
gère maintenant réellement 7 jeux de cartes différents, plus seulement Flip 7 comme à l'origine
du clonage depuis BasicFlipScore. *(Note résolue le 2026-12-26 : `CLAUDE.md` décrit maintenant
correctement cet état terminé dans son paragraphe « Origine ».)*

## Passage en public, PWA et release v1.0.0 (2026-12-26) — FAIT

Plan en 6 étapes exécuté en une session, avec deux points d'arrêt explicites (audit avant passage
en public, tag avant release) :

1. Corrections des mentions de marques (voir ci-dessus) reportées dans l'app, le README et la PWA.
2. Version/changelog vérifiés (`versionCode = 1`, `versionName = "1.0.0"`), `fastlane/metadata/
   android/{en-US,fr-FR}/changelogs/1.txt` étoffés (ne contenaient qu'« Initial release. » /
   « Première version. »), builds release + tests passés, commits poussés.
3. Audit de **tout** l'historique git (pas seulement HEAD) pour secrets/données personnelles —
   rien trouvé, aucune réécriture d'historique nécessaire.
4. Dépôt passé en public (`gh repo edit --visibility public`), description + topics posés.
5. PWA (`Version PWA/`, déjà créée dans une session précédente) déployée sur GitHub Pages via
   `.github/workflows/pages.yml` — voir « Version PWA (web) » dans `CLAUDE.md` pour le détail
   technique (manifest/service worker sous le sous-chemin `/BasicCardScore/`, stratégie de cache,
   bandeau d'installation, script `check_i18n.py`).
6. Tag `v1.0.0` créé par l'utilisateur (jamais par Claude, point d'arrêt explicite) une fois les 4
   secrets de signature confirmés présents — `release.yml` a construit et publié les APK `foss`/
   `play` signés.

Corrections faites après coup sur ce même socle : bug du bandeau d'installation PWA (clés de
traduction `install_banner_*` absentes de toutes les langues, affichait la clé brute — voir
« Version PWA (web) » dans `CLAUDE.md`), mise à jour des actions GitHub dépréciées dans
`release.yml` (`checkout@v4`→`v7`, `setup-java@v4`→`v6`, `action-gh-release@v2`→`v3`).

**Captures d'écran du store toujours à refaire** (voir section suivante) — pas traité par ce
rollout, qui ne touchait pas aux métadonnées store F-Droid/Play.

**Captures d'écran du store refaites (2026-12-26) — FAIT** : les captures
`fastlane/metadata/android/{en-US,fr-FR}/images/` (obsolètes, encore "Basic Flip Score" d'avant le
clonage — voir l'historique de cette section ci-avant) ont été entièrement remplacées par des
captures réelles de l'app actuelle, prises sur l'appareil Xiaomi connecté (`adb shell input` +
`uiautomator dump` pour piloter l'app, rognage automatique de la barre de statut/navigation),
dans les deux langues (`en-US` et `fr-FR`), joueurs "Alex"/"Sam"/"Jo" :
1. `phoneScreenshots/1.png` — écran d'accueil groupé par catégorie, partie fraîche (pas de bannière
   « Reprendre »).
2. `phoneScreenshots/2.png` — Flip 7 (TARGET) en cours, 2 manches jouées, 3 joueurs.
3. `phoneScreenshots/3.png` — Skull King (FIXED_ROUNDS) en cours, 3 manches jouées, scores négatifs
   affichés.
4. `phoneScreenshots/4.png` — écran de victoire Flip 7 avec bannière, paillettes et podium 3 joueurs.
5. `phoneScreenshots/5.png` — Belote en mode équipes ("Nord-Sud"/"Est-Ouest", champ « membres »,
   case à cocher "Belote" cochée).
6. `phoneScreenshots/6.png` — Skyjo (TARGET, le plus bas gagne) en cours, score négatif affiché.
7. `phoneScreenshots/7.png` — **montage** composite (nouveau, demandé en plus des captures
   standard) : les 4 écrans de jeu ci-dessus recadrés en grille 2×2 sous le titre « 7 jeux de
   cartes, un seul compteur » / « 7 card games, one scorekeeper », pour illustrer la variété des
   jeux en un seul visuel.
`featureGraphic.png` (les deux langues, `fr-FR` n'en avait pas jusqu'ici) également refait : logo
actuel (extrait pixel-perfect d'une vraie capture plutôt que redessiné à la main) + nom + sous-titre
localisé, sur le fond encre du thème sombre.

**Écart doc/code trouvé en capturant la copie d'écran FIXED_ROUNDS** : `CLAUDE.md` et ce fichier
décrivaient un libellé « Manche X/N » en pleine largeur une fois une manche jouée pour les jeux
FIXED_ROUNDS (Skull King, Papayoo). Le code réel (`ScoreScreen.kt`) n'affiche jamais ça : c'est
systématiquement la même mise en page à deux champs côte à côte que pour TARGET (« Nombre de
manches » + un compteur « Manches jouées » séparé, jamais fusionnés) — `rounds_played_label` est
utilisé indifféremment des deux côtés, et la clé `round_progress_label` (`%1$d`/`%2$d`, censée
produire "Manche X/N") n'est référencée nulle part dans le code Kotlin : ressource morte.
Capturé tel quel (comportement réel, pas la description obsolète) — à corriger (documentation ou
implémentation, au choix de l'utilisateur) lors d'une prochaine session.

**Corrections d'interface avant la v1.0.0 (2026-12-26) — FAIT**, demandées par l'utilisateur après
relecture des captures ci-dessus :
1. Le sous-titre (`logo_subtitle`, affiché à côté du logo) passait sur deux lignes dans certaines
   langues sur l'écran de score (moins de place qu'à l'accueil à cause de la flèche retour). Ajout
   d'une nouvelle ressource `logo_subtitle_compact` (« compteur de points » / "score counter",
   sans le "pour jeux de cartes"/"for card games") dans les 9 langues + côté PWA (`i18n.js`),
   utilisée uniquement sur l'écran de score (`AppLogo(compact = true)` en Kotlin,
   `logoHtml(true)` en JS) ; l'accueil garde le sous-titre complet. `maxLines = 1` +
   `TextOverflow.Ellipsis` ajouté par sécurité (Kotlin) et `white-space: nowrap` +
   `text-overflow: ellipsis` + `min-width: 0` sur `.logo-row`/`.logo-text` (CSS) pour ne plus
   jamais wrapper même si une traduction future est trop longue.
2. Incohérence de vocabulaire trouvée **uniquement en français** (les 8 autres langues étaient déjà
   cohérentes — vérifié explicitement) : `rounds_count_label` disait déjà « Nombre de manches »
   mais `rounds_played_label` disait « Tours joués » et `end_round` disait « Fin de tour ».
   Renommés en « Manches jouées » et « Fin de manche » (`values-fr/strings.xml` + PWA `i18n.js`).
3. Pour les jeux TARGET où le plus bas gagne (Skyjo, 6 qui prend — `WinDirection.LOWEST`), le
   champ au-dessus de l'objectif disait « Objectif de points » comme les jeux où le plus haut
   gagne, ce qui prêtait à confusion (un score plus bas que l'« objectif » est une victoire, pas un
   échec). Nouvelle ressource `target_score_label_lowest` (« Fin de partie à » / "Game ends at",
   dans les 9 langues + PWA), utilisée à la place de `target_score_label` quand
   `game.winDirection == LOWEST` (Kotlin : `ScoreScreen.kt` ; JS : `app.js` `renderScoreHtml`).
   Papayoo (LOWEST mais FIXED_ROUNDS) n'est pas concerné, il utilise `rounds_count_label`.
Vérifié sur l'appareil réel (écran Skyjo en français) et dans Edge headless (PWA, français et
anglais) avant commit — voir capture montrée à l'utilisateur dans la conversation.

**Captures d'écran du store re-refaites (2026-12-27) — FAIT**, demandé explicitement par
l'utilisateur (« Refais tous les screens ») car les 3 corrections d'interface ci-dessus changent du
texte visible sur plusieurs des captures prises le 2026-12-26 (sous-titre, « Manches jouées »/« Fin
de manche », « Fin de partie à » pour Skyjo) — les captures `bc845cb` étaient donc devenues
obsolètes. Même méthode que la fois précédente (appareil Xiaomi réel, `adb shell input`,
rognage `(0, 102, largeur, 2276)`), mêmes joueurs "Alex"/"Sam"/"Jo", nouvelles valeurs de points
pour varier visuellement (Flip 7 : 87/65/52 puis 68/92/71 puis 78/50/40 ; Skull King : 40/-10/30 ;
Belote : 46+bonus/116 ; Skyjo : -2/15/8) :
1-6. Mêmes 6 écrans que la liste du 2026-12-26 ci-dessus (accueil, Flip 7 en cours, Skull King en
   cours, victoire Flip 7 + podium, Belote équipes, Skyjo en cours), recapturés dans les deux
   langues — `phoneScreenshots/1.png` (accueil) s'est avéré pixel-identique à l'ancienne capture
   (aucune des 3 corrections ne touche l'écran d'accueil) et n'a donc pas changé malgré la
   recapture.
7. Montage reconstruit à partir de 4 des captures fraîches (accueil, Flip 7 victoire+podium, Skyjo,
   Belote — sélection différente de celle du 2026-12-26, qui prenait les 4 écrans de jeu sans
   l'accueil) plutôt que des 7 captures de capture d'écran brutes : bannière de titre colorée
   (jaune/sarcelle/orange/rouge, couleurs `CardYellow`/`CardTeal`/`CardOrange`/`CardRed` du thème)
   par tuile au lieu du bandeau de titre unique précédent, grille 2×2, hauteur de chaque tuile
   ajustée au contenu réel (pas de bande vide en bas).
Pas de nouveau tag `vX.Y.Z` (seules les métadonnées store changent, pas le code ni la
`versionCode`).
