# Extensions Companion · API v1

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


## Migration de l’identité Fabric

À partir de 1.46.0-major-beta.3, l’identifiant principal est `minerite_companion`. `kiru_pickaxe_swing` subsiste dans `provides` uniquement pour satisfaire les dépendances d’anciennes extensions. Les nouveaux projets utilisent le nouvel identifiant. Le point d’entrée privé est `kiru.swing.MineriteCompanion` et la configuration s’appelle `minerite-companion.mixins.json`. Les espaces de noms des ressources et les fichiers de préférences existants ne sont pas déplacés.

Le nouvel installateur valide les JAR des deux identités et leurs points d’entrée respectifs. Les anciens installateurs déjà publiés imposent l’ancien identifiant et ne peuvent pas installer directement un JAR portant le nouveau. La première mise à jour majeure exige donc un remplacement manuel initial (retirer l’ancien JAR, installer le nouveau), sauf publication ultérieure d’une version de transition explicitement prévue. Ne pas annoncer une migration automatique des anciens clients. Les mises à jour après cette installation utilisent le nouvel identifiant. Le test Fabric déclare les deux dépendances pour vérifier l’alias dans le véritable résolveur.

Validation de migration : clients Fabric réels sur 26.2 et 26.3 avec une extension Java compilée contre le SDK beta.2 (dépendance sous l’ancien identifiant), et sonde dépendant de l’ancien identifiant avec une borne de version. Vérification des métadonnées et de l’absence de l’ancienne classe et de l’ancien fichier de mixins dans les JAR produits.

Le test de compatibilité binaire beta.2 utilise ItemStack.EMPTY dans l’ancienne signature à cinq arguments : le modèle beta.2 créait une pile trop tôt avant la connexion. Le SDK beta.3 ajoute Definition.item pour déclarer l’icône sans créer de pile et conserve le constructeur historique. Le hub résout également ses icônes uniquement au rendu en jeu. La sonde ouvre le hub sans monde pour couvrir cette régression.

## Site communautaire et dépôts directs

Déployés le 21 octobre 2026 : navigation commune, catalogue communautaire et formulaire Java. Le Worker `minerite-companion-addons` utilise un espace KV privé distinct et la route `/minerite-companion/api/addons/*`. Aucune activation R2 ni nouvelle offre payante. Les commandes de revue et le contrat de stockage sont décrits dans `infra/addon-submissions/README.md`. Le secret local `.env.addon-admin` est ignoré par Git ; ne jamais le copier dans le site public.

Validation : neuf tests du service ; contrôle navigateur de huit pages à 1440 et 390 pixels ; soumission, approbation, téléchargement et suppression dans le runtime Cloudflare local ; dépôt réel privé depuis le formulaire publié avec comparaison des octets du ZIP et du JAR, refus des téléchargements publics et de la liste administrative sans secret, puis suppression du dépôt de test. Le contrôle Gradle vérifie aussi les changements de ponctuation dans le client. Les JAR de la version stable ne sont pas remplacés par cette publication du site.

## Catalogue Java et portail créateur

La bêta 1.46.0-major-beta.4 ajoute le catalogue Java approuvé dans le jeu, avec validation des dépendances, téléchargement confirmé et installation après fermeture du processus. Le programme d’installation vérifie à nouveau l’approbation, conserve une sauvegarde et refuse les doublons ou les JAR modifiés. La mise à jour du Companion et les installations Java ne peuvent pas être préparées simultanément.

Les comptes créateurs, pages de projet et décisions sont gérés dans D1 par le service décrit dans `infra/addon-submissions/README.md`. Le propriétaire accède au tableau privé par un lien à usage unique généré par `moderate.mjs login`, puis peut configurer son mot de passe. Chaque mise à jour conserve le propriétaire de l’identifiant Fabric et exige une nouvelle approbation.
