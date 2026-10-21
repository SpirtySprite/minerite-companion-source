# Statistiques des téléchargements du site

Le Worker s’exécute uniquement devant `/minerite-companion/downloads/*`. Les fichiers restent sur le site et la réponse d’origine est transmise sans modification. Le compteur enregistre les requêtes GET de fichiers JAR servies avec un statut 200. Les vérifications HEAD, erreurs, réponses 304 et reprises partielles sont exclues.

Il s’agit de téléchargements démarrés, pas de joueurs uniques ni d’installations confirmées. Un nouveau téléchargement complet du même fichier est compté à nouveau ; les robots peuvent également être comptés. Aucune adresse IP, identité, empreinte ou donnée de navigateur n’est stockée. Les compteurs commencent à l’activation ; les anciens téléchargements ne peuvent pas être reconstitués depuis GitHub Pages.

## Activation dans Cloudflare

1. Créer la base D1 `minerite-companion-download-stats` et exécuter `schema.sql` dans sa console.
2. Créer le Worker avec `worker.mjs`, puis lui attribuer la liaison D1 `DOWNLOAD_STATS` vers cette base.
3. Ajouter uniquement la route `plugins.voidwake.fr/minerite-companion/downloads/*` sur la zone `voidwake.fr`. Garder les adresses workers.dev et de prévisualisation désactivées. Le DNS du site doit rester proxifié.
4. Télécharger une fois un JAR depuis le site et vérifier que le compteur augmente. Une panne du compteur ne doit pas empêcher le téléchargement.

La configuration Wrangler pointe vers la base déployée. La route du tableau de bord est configurée en « Fail open (proceed) » pour maintenir les téléchargements si le compteur est indisponible. Les journaux d’invocation et les URL workers.dev/de prévisualisation sont désactivés. Aucun accès administrateur ni lien de gestion ne doit être ajouté au site public.

## Consulter les chiffres

Dans Cloudflare → D1 → minerite-companion-download-stats → Console :

```sql
SELECT COALESCE(SUM(downloads), 0) AS total_site FROM download_counts;
SELECT version, SUM(downloads) AS downloads FROM download_counts GROUP BY version ORDER BY downloads DESC;
SELECT day, SUM(downloads) AS downloads FROM download_counts GROUP BY day ORDER BY day DESC;
SELECT COALESCE(SUM(downloads), 0) AS last_7_days FROM download_counts WHERE day >= date('now', '-6 days');
```

Les compteurs GitHub restent séparés : ils concernent les fichiers de release, notamment les mises à jour du client. Additionner uniquement les assets JAR, jamais les fichiers SHA256SUMS.

Documentation : https://developers.cloudflare.com/workers/configuration/routing/routes/ et https://developers.cloudflare.com/d1/worker-api/prepared-statements/

## État du déploiement

Activé le 20 octobre 2026. Vérification réelle : un téléchargement de 1.44.0 incrémente le compteur à 1 ; une requête HEAD ne l’incrémente pas. Ce premier téléchargement correspond au contrôle technique, pas à un joueur. Les actions d’administration ne sont accessibles que dans Cloudflare.

La source du Worker accepte les fichiers 26.2 et 26.3 depuis la mise à jour du 21 octobre 2026. Le Worker Cloudflare doit être redéployé pour activer le comptage 26.3 ; le déploiement précédent ne compte que les fichiers 26.2. Cette étape reste à faire après la reprise du contrôle du navigateur.
