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

### Étape 4 — Marques et textes : PAS COMMENCÉ
Écran/dialogue "À propos" (même style que le dialogue de licence existant) : mention non-
officielle + liste des jeux cités avec leur détenteur de marque (vérifier chaque propriétaire,
signaler ceux incertains plutôt que deviner). Belote : jeu traditionnel, pas de détenteur de
marque. Traductions des nouveaux textes dans les 9 langues (sauf les 7 noms de jeux, non traduits
comme `logo_title`).

### Étape 5 — Vérifications : PAS COMMENCÉ
Tests unitaires purs Kotlin (pas de dépendance Android) du moteur de règles : fin de partie +
gagnant pour les 7 jeux, cas d'égalité (ex aequo), scores négatifs, mode équipes.
`./gradlew.bat assembleFossRelease assemblePlayRelease testFossDebugUnitTest` doivent passer.
Récapitulatif final + liste des captures d'écran à refaire pour le store (l'écran d'accueil change
la première impression de l'app).
