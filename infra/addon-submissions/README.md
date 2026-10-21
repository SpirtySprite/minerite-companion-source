# Dépôts des extensions

Worker privé pour le stockage et la validation, route `/minerite-companion/api/addons/*`. Les pages statiques sont publiées séparément. Les sources et contacts ne sont jamais envoyés par le catalogue public. Les dépôts ne sont pas chargés ni exécutés par le service.

Les fichiers sont stockés dans un espace KV distinct, sans activer R2 ni modifier les statistiques de téléchargement. Limites applicatives : sources ZIP 16 Mio, JAR 8 Mio, PNG facultatif 512 Kio et 1 024 pixels par côté, formulaire 25 Mio. Les archives sont contrôlées avant enregistrement : structure, chemins, chiffrement, nombre de fichiers et taille décompressée. Ces contrôles ne remplacent pas la revue humaine. Le JAR doit déclarer une extension Companion et le ZIP doit contenir ses sources Java.

Les versions publiées de l’API et les limites de Cloudflare restent à surveiller. Le service suit les quotas du compte Workers/KV ; une limite ou une panne renvoie une erreur, jamais une confirmation d’envoi. KV est à cohérence éventuelle : prévoir jusqu’à environ une minute pour la visibilité d’une publication ou d’un retrait dans d’autres régions. Les sources restent privées pendant toute cette durée. Le téléchargement d’un JAR approuvé ne nécessite pas de compte GitHub.

## Déploiement

`wrangler deploy -c infra/addon-submissions/wrangler.jsonc`

Définir le secret `ADMIN_TOKEN` avec au moins 32 caractères aléatoires. Ne jamais le mettre dans le site public ou dans Git. La route d’administration est refusée si ce secret est absent. Les requêtes POST publiques sont limitées à deux par minute et par adresse au niveau du point de présence Cloudflare ; elles exigent l’origine exacte du site et un formulaire multipart borné en mémoire.

## Revue

Le fichier local ignoré `.env.addon-admin` contient un objet JSON avec `endpoint` et `token`. Ne pas l’ajouter à Git, le distribuer ou le montrer dans les journaux. Un exemplaire de récupération doit rester dans le gestionnaire de mots de passe du propriétaire ; le secret peut aussi être renouvelé depuis Cloudflare.

```sh
node infra/addon-submissions/moderate.mjs list
node infra/addon-submissions/moderate.mjs download <id>
node infra/addon-submissions/moderate.mjs approve <id> --reviewed
node infra/addon-submissions/moderate.mjs reject <id> Raison du refus
```

La revue porte sur les deux archives exactes. Vérifier les empreintes, les sources, la correspondance entre JAR et sources, la licence, les dépendances et les accès fichiers/réseau/mixins. Ne jamais lancer un JAR inconnu dans l’instance personnelle pour le vérifier. Le formulaire n’est pas une vérification de propriété d’un pseudo ou d’un identifiant Fabric ; contrôler l’identité des auteurs avant d’accepter un nouveau projet ou une mise à jour.

L’approbation publie seulement les métadonnées publiques et l’accès au JAR. La source ZIP et le contact restent accessibles uniquement avec le secret. Le catalogue du site est distinct du catalogue Lua du jeu : approuver un JAR sur le site ne l’exécute pas et ne l’installe pas dans les clients. Les JAR Java nécessitent toujours un redémarrage. Le dépôt Lua n’est pas encore accepté par ce formulaire.

L’API privée permet aussi `DELETE /admin/submissions/<id>` pour supprimer un dépôt et ses fichiers. Ne pas supprimer de projet réel sans demande du propriétaire ou décision de modération. Aucune action ou page d’administration n’est liée depuis le site public.

## Vérification

`node --test infra/addon-submissions/worker.test.mjs`

Les contrôles navigateur se font avec le Worker local et la même origine pour la page et `/api/addons/*`. Vérifier en particulier qu’un dépôt en attente ne peut pas être téléchargé publiquement, que le code source et le contact n’apparaissent jamais dans le catalogue, et qu’une erreur conserve les champs du formulaire.

Références : https://developers.cloudflare.com/kv/api/read-key-value-pairs/ et https://developers.cloudflare.com/kv/api/write-key-value-pairs/
