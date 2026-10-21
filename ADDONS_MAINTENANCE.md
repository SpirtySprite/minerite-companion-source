# Extensions Companion — API v1

La documentation destinée aux auteurs est dans `docs/developers.html`. Le projet de départ se trouve dans `addon-examples/session-notebook`. Le catalogue public est un registre d’approbation, pas une plateforme où les auteurs peuvent publier directement.

## Revue et publication

1. Lire le manifeste et l’intégralité de `main.lua`. Vérifier les accès déclarés, la fréquence des callbacks, les commandes envoyées, la consommation de mémoire et le respect des règles du serveur. Ne pas charger un script inconnu pour l’examiner.
2. Tester la version dans une instance de développement isolée, avec les deux versions de Minecraft annoncées. Vérifier l’arrêt à la désactivation, les réglages, les erreurs et la réactivation.
3. Conserver un numéro de version unique et immuable par extension. Toute modification des fichiers exige un nouveau numéro, même après une correction mineure.
4. Déposer l’archive approuvée dans `docs/addons/<id>-<version>.zip` du dépôt public de distribution. Elle contient directement `addon.json`, `main.lua` et éventuellement `README.md`.
5. Ajouter une entrée à `docs/addon-catalogue.json` : `manifest` complet, `file` relatif, `size` en octets et `sha256` de l’archive exacte. Conserver les anciennes entrées approuvées afin que les joueurs puissent continuer à les utiliser.
6. Déployer le site puis vérifier le téléchargement et son empreinte. Les nouvelles versions apparaissent après actualisation du catalogue. Leur installation reste une action explicite du joueur.

Exemple d’entrée :

```json
{
  "manifest": {"api":1,"id":"exemple","name":"Exemple","author":"Auteur","version":"1.0.0","description":"Description","minecraft":["26.2","26.3"],"permissions":["hud"]},
  "file": "addons/exemple-1.0.0.zip",
  "size": 1234,
  "sha256": "empreinte SHA-256 de 64 caractères hexadécimaux"
}
```

Les écritures dans le dépôt de distribution sont réservées aux mainteneurs autorisés. Une issue de demande de publication ne vaut pas approbation et ne déclenche aucune installation. Une aide automatisée à la revue ne garantit pas l’innocuité du code.

## Retirer une version

Ajouter son SHA-256 à l’objet `revoked` du catalogue, avec une raison lisible. Les clients en ligne actualisent le catalogue environ toutes les 60 secondes et arrêtent la version concernée. Une panne réseau conserve la dernière décision connue : il n’est pas possible de joindre immédiatement un client hors ligne.

Pour arrêter toutes les extensions, le contrôle de modules existant accepte l’identifiant `addons`. Les règles peuvent cibler une plage de versions du Companion. Le mode développeur ne contourne pas cet arrêt global.

## Compilation et ressources

`packageStarterAddon` produit une archive reproductible. `prepareAddonCatalogue` génère son catalogue et son empreinte dans `build/generated/addon-resources`. L’archive et son catalogue sont identiques entre Minecraft 26.2 et 26.3. Le script de publication fusionne ce catalogue de départ avec les entrées existantes et conserve les révocations administratives.

Le moteur LuaJ est embarqué dans le JAR par Loom. Sa licence figure dans `third-party/luaj/LICENSE`. Ne pas retirer les mentions légales des dépendances.

## Portée de la bêta

Installation à chaud, modules Lua, réglages, minuteries, événements, touches, HUD, écrans structurés, préréglages visuels et stockage scalaire. Les archives ne contiennent ni JAR, ni bibliothèque native, ni code Java. Les budgets d’exécution limitent les boucles et la récursion mais ne fournissent pas une isolation mémoire complète du processus Minecraft. La revue avant publication reste obligatoire.

## Migration du format des versions

Les clients publiés avant cette branche considèrent tout suffixe après un tiret comme une préversion. Ils ne proposeront donc pas automatiquement une future version nommée `-minor-stable` ou `-major-stable` lorsque le mode développeur est désactivé. La prochaine publication stable devra prévoir une installation manuelle initiale ou une version de transition utilisant l’ancien format. La présente branche corrige la classification et le classement des nouveaux noms ; elle ne modifie pas les anciens JAR déjà distribués.


## API Java native v1

Le package public `fr.minerite.companion.api` est distribué séparément : `javaApiJar`, `javaApiSourcesJar` et `packageJavaStarter`. Ces archives ne contiennent pas le code privé de Companion. Le projet de départ compile avec ce SDK et les dépendances Minecraft/Fabric uniquement ; `verifyJavaStarter` le vérifie dans chaque compilation. Le script de publication copie uniquement ces SDK et le projet public dans `docs/sdk/`, jamais le JAR complet de sources.

Les points d’entrée Fabric `minerite-companion` sont chargés à CLIENT_STARTED. L’identité est liée au conteneur Fabric. Les modules gérés bénéficient des réglages, événements, HUD, raccourcis et arrêts administratifs globaux `addons`. Un échec de callback arrête le module concerné. Java n’est pas isolé : les callbacks Fabric indépendants, mixins et threads de l’extension restent sa responsabilité. Une révocation Lua par empreinte ne bloque pas un JAR Fabric arbitraire.

Cette préversion installe les JAR Java manuellement dans `mods/`, avec redémarrage. Elle ne prétend pas les télécharger depuis le catalogue Lua. Avant une distribution native en jeu, prévoir une approbation du JAR exact, la validation des dépendances, l’installation après fermeture et la suppression de l’ancien JAR sans créer de doublon Fabric.

Test d’intégration natif : `gradlew -PjavaApiSmoke runClient`, puis la même commande avec `-Pminecraft_version=26.3`. Une extension indépendante compilée contre le SDK vérifie activation, arrêt, reprise, abonnements, persistance scalaire, validation, copie des instantanés et isolement d’une erreur. Elle ferme uniquement son client de développement à la fin. Le journal contient `JAVA_API_RUNTIME_PROBE_PASSED`. Ne jamais publier l’extension de test.


## Contrat Java : ajout de comportements et personnalisation visuelle

L’API ne retourne aucun contrôleur des modules intégrés ou d’une autre extension. L’identité d’un module est toujours qualifiée par son conteneur Fabric. Une extension peut utiliser Minecraft/Fabric pour créer de nouveaux comportements ; les instantanés Companion sont copiés. Toute soumission modifiant la logique de modules existants, accédant aux classes privées `kiru.swing.*` ou ciblant ces classes par mixin/réflexion doit être refusée. Le client Java natif ne peut pas garantir techniquement ce contrat pour un JAR arbitraire installé manuellement.

Les thèmes et dispositions HUD sont des exceptions visuelles prises en charge. `Module.hudLayout` possède ses remplacements de position et d’échelle ; le rendu les combine uniquement pour les modules actifs. Les fichiers de disposition personnels, les options de visibilité et la logique des modules restent inchangés. En cas de conflit, le dernier module actif enregistré gagne. L’éditeur affiche et modifie les réglages personnels sans les remplacements d’extension.
