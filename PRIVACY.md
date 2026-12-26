# Politique de confidentialité

Dernière mise à jour : décembre 2026.

**Basic Card Score ne collecte, ne transmet et ne partage aucune donnée personnelle.**

- Aucun compte, aucune authentification.
- Aucune permission réseau (l'application ne demande pas la permission Internet — voir
  `app/src/main/AndroidManifest.xml`) : elle n'a techniquement aucun moyen d'envoyer quoi
  que ce soit à qui que ce soit.
- Aucun traqueur, aucune bibliothèque d'analytics, aucune publicité, aucun achat intégré.
- Les seules données enregistrées sont les noms des joueurs et l'objectif de points, stockées
  localement sur l'appareil (DataStore Preferences). L'historique des manches en cours n'est
  pas conservé. Rien de tout cela ne quitte jamais l'appareil.
- Désinstaller l'application supprime définitivement ces données.

### Version web (PWA)

La même politique s'applique à la version web (`https://thorvald-fr.github.io/BasicCardScore/`) :
aucune collecte, aucun compte, aucun traqueur, aucune bibliothèque ni police chargée depuis un
service tiers — tout est servi depuis ce dépôt. Les mêmes données (noms des joueurs, objectif de
points, et la fermeture éventuelle du bandeau d'installation) sont stockées uniquement dans le
`localStorage` du navigateur, jamais transmises ailleurs. Un service worker met en cache les
fichiers de l'application pour un fonctionnement hors ligne — il ne met en cache que les fichiers
de ce dépôt, rien d'autre. Vider les données de navigation pour ce site supprime définitivement
ces données.

## Contact

Pour toute question concernant cette politique, ouvrir une *issue* sur le dépôt GitHub du
projet.

---

# Privacy Policy

Last updated: December 2026.

**Basic Card Score does not collect, transmit, or share any personal data.**

- No account, no authentication.
- No network permission (the app does not request the Internet permission — see
  `app/src/main/AndroidManifest.xml`): it has no technical means of sending anything to
  anyone.
- No tracker, no analytics library, no ads, no in-app purchases.
- The only data saved is player names and the target score, stored locally on the device
  (DataStore Preferences). Round-by-round history for the current game is not persisted.
  None of this ever leaves the device.
- Uninstalling the app permanently deletes this data.

### Web version (PWA)

The same policy applies to the web version (`https://thorvald-fr.github.io/BasicCardScore/`): no
collection, no account, no tracker, no font or library loaded from a third-party service —
everything is served from this repository. The same data (player names, target score, and
whether the install banner was dismissed) is stored only in the browser's `localStorage`, never
sent anywhere. A service worker caches the app's own files for offline use — it caches nothing
but files from this repository. Clearing browsing data for this site permanently deletes this
data.

## Contact

For any question about this policy, open an issue on the project's GitHub repository.
