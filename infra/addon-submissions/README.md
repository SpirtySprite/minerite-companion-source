# Service communautaire privé

Les pages statiques sont publiées séparément du Worker `minerite-companion-addons`. La route `/minerite-companion/api/addons/*` utilise D1 pour les comptes, les droits, les versions et les décisions, et KV pour les archives et les images. R2 n’est pas requis.

## Déploiement

Appliquer `schema.sql` avec `wrangler d1 execute minerite-companion-community --remote --file infra/addon-submissions/schema.sql -c infra/addon-submissions/wrangler.jsonc`, puis déployer avec `wrangler deploy -c infra/addon-submissions/wrangler.jsonc`.

Les secrets privés `ADMIN_TOKEN` et `AUTH_PEPPER` doivent contenir au moins 32 caractères aléatoires. Le fichier local ignoré `.env.addon-admin` conserve `endpoint`, `token` et `authPepper`. Sauvegarder ces valeurs dans un gestionnaire privé. Ne jamais les publier. Modifier le pepper invalide les mots de passe existants.

Les mots de passe utilisent HMAC-SHA256 avec pepper puis PBKDF2-SHA256, un sel aléatoire et 100 000 itérations. Les sessions de sept jours et les codes de récupération sont stockés sous forme d’empreintes. Les cookies sont HttpOnly, Secure en production et SameSite Strict. Les mutations du navigateur exigent l’origine exacte du site. Une récupération ou un changement de mot de passe ferme les anciennes sessions.

## Accès propriétaire

`node infra/addon-submissions/moderate.mjs login` produit un lien de connexion privé, utilisable une seule fois pendant dix minutes. Il ouvre le compte réservé KiruGoldzZz et la page `/moderation`. Définir ensuite un mot de passe depuis `/account` et conserver le code de récupération. L’inscription publique ne peut pas créer ce compte ni attribuer le rôle administrateur.

Les sources et les décisions sont protégées côté serveur. Le compte propriétaire voit un lien de modération dans son espace ; aucun lien d’administration n’est présent pour les visiteurs ou les créateurs ordinaires. Le squelette HTML de la page n’accorde aucun accès aux dossiers.

## Dépôts et décisions

Un compte créateur est nécessaire. Le pseudo public vient du compte connecté ; chaque identifiant Fabric appartient à son premier créateur. Les sources ZIP et le JAR sont envoyés séparément. Limites : formulaire 25 Mio, sources 16 Mio, JAR 8 Mio, PNG 512 Kio et 1 024 pixels par côté, trois captures WebP de 1 Mio chacune. Le navigateur adapte les captures PNG/JPEG/WebP avant envoi.

Le tableau privé permet de télécharger les sources et le JAR, vérifier les empreintes, examiner les dépendances, approuver ou refuser avec une raison, retirer une version et suspendre un projet entier. L’approbation exige une confirmation de revue. Les archives ne sont jamais exécutées par le service. Examiner le code et la correspondance avec le JAR, puis tester dans une instance isolée.

Les métadonnées de publication sont cohérentes dans D1. Les fichiers KV peuvent nécessiter jusqu’à environ une minute pour être disponibles dans une autre région. La décision D1 est vérifiée sur chaque téléchargement : un retrait bloque le téléchargement et la confirmation d’installation. Les ZIP et les coordonnées ne sont jamais publics. Une mise à jour refusée ne remplace pas la version approuvée. Une version publiée est immuable pour ses versions Minecraft ; des JAR distincts peuvent porter la même version pour 26.2 et 26.3.

Les JAR approuvés sont consultables dans le catalogue Java du jeu. Après confirmation, le client vérifie les dépendances et les empreintes. Un programme Java distinct attend la fermeture de Minecraft, vérifie à nouveau l’approbation, sauvegarde l’ancien JAR et installe le nouveau. Java exige un redémarrage. Le retrait du catalogue ne décharge pas un JAR Fabric déjà lancé ; le contrôle global `addons` arrête seulement ses callbacks gérés par Companion. Le dépôt Lua reste distinct.

Le CLI conserve `list`, `download`, `approve --reviewed`, `reject` et `withdraw`. `DELETE /admin/submissions/<id>` sert uniquement au nettoyage autorisé d’un dossier déjà retiré ou non approuvé ; ne pas supprimer de projet réel sans décision explicite.

## Vérifications

`node --test infra/addon-submissions/worker.test.mjs` vérifie les archives et les limites. `community.integration.test.mjs` exige un Worker local avec D1 initialisé, KV et les secrets de test indiqués dans le fichier ; il vérifie les comptes, la récupération, la propriété, la revue, les mises à jour et les retraits. Les tests navigateur utilisent la même origine pour les pages et l’API.
