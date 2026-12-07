# Mine de poche

Mine de poche est un jeu de progression local intégré au Companion. Ses monnaies et bonus concernent ce jeu uniquement. Ils ne donnent pas de ressources ou d’effets sur Minerite.

## Commencer

Ouvrez **Modules > Jeux > Mine de poche**, ou utilisez son bouton dans le menu principal. Un raccourci peut être attribué dans les commandes de Minecraft.

**Jouer** rassemble le minerai à frapper, la prochaine étape à atteindre et deux achats utiles. Cliquez sur le minerai ou appuyez sur Espace. La puissance de votre pioche correspond aux dégâts par clic ; celle de votre équipe aux dégâts produits chaque seconde.

## Développer l’exploitation

**Atelier** contient l’équipe, la forge et les recherches. Recrutez des ouvriers et machines, renforcez les clics ou la production, puis suivez les branches de recherche. Les conditions de déblocage sont affichées. Les améliorations ne deviennent pas toutes disponibles au début.

**Découvertes** contient les régions, les butins et les objectifs. Pour avancer dans une région, développez les ateliers de la précédente et remplissez les conditions indiquées. Les objectifs donnent des récompenses à récupérer.

Le jeu contient six régions, douze types d’ateliers, vingt-quatre améliorations, dix-huit recherches, vingt missions, vingt-quatre succès et vingt-quatre cartes.

## Monnaies et butins

Les crédits financent l’exploitation. Les gemmes et l’essence servent aux améliorations avancées et à certains paquets. Les éclats astraux proviennent principalement des ascensions. Les couronnes financent les branches d’héritage.

- Un butin de mine est gagné tous les 500 blocs observés pendant votre minage sur Minerite. Les blocs antérieurs ne sont pas récupérés.
- Un sac de prospection est gagné tous les 100 coups de pioche acceptés dans le clicker. Certains paliers de blocs en donnent également. Il peut aussi être acheté en crédits.
- Les géodes et caches ancestrales se débloquent en explorant et peuvent être achetées avec leurs monnaies indiquées.

Chaque paquet donne trois cartes. Les doubles améliorent automatiquement leurs effets aux paliers 1, 3, 6, 10, 20, 40, 80, 160, 320 et 640 exemplaires. Les paquets gagnés n’augmentent pas les prix. Les achats augmentent seulement le prix de leur propre famille.

## Ascension et héritage

**Héritage** présente deux nouveaux départs, chacun avec son récapitulatif et une confirmation.

L’ascension demande 25 milliards de crédits produits durant l’expédition. Elle donne des éclats astraux et conserve les cartes, recherches, reliques et récompenses déjà récupérées. Les machines, régions et améliorations ordinaires repartent du début.

Fonder un héritage demande plusieurs ascensions et une réserve d’éclats. Les conditions affichées progressent avec les héritages. Les couronnes débloquent trois branches permanentes. Les monnaies, machines et recherches ordinaires sont réinitialisées ; cartes, reliques, objectifs et héritage sont conservés.

## Sauvegarde

La progression est enregistrée dans `config/minerite-clicker/progress.json`. Les machines produisent pendant l’absence à 50 % de leur rendement, pour huit heures maximum. Désactiver le module suspend la progression.

**Nouvelle partie**, dans Héritage, demande une confirmation distincte et conserve d’abord une archive de la partie précédente dans `config/minerite-clicker/archives`. Aucune partie existante n’est automatiquement effacée lors de cette mise à jour.


## Le camp : des activités liées entre elles

**Camp > Contrats** propose trois types de missions renouvelables : frapper, extraire des blocs ou recruter. Un seul contrat peut être actif. Chaque contrat demande aussi au moins 20 frappes manuelles après son acceptation. Les récompenses donnent des fragments, une ration et, tous les trois contrats, un sceau. Le contrat ou l’épreuve active reste visible à côté de la mine.

**Camp > Les Abysses** est une expédition à choix, sans attente imposée. Après votre premier contrat, dépensez une ration puis choisissez un passage à chaque étape. La galerie balisée est sûre ; les veines et ruines rapportent davantage avec un risque annoncé. Vous pouvez rentrer après chaque étape. Un incident vous ramène avec la moitié du butin. Terminer toutes les étapes donne un sceau supplémentaire.

**Camp > Métiers et artefacts** permet de choisir un métier gratuitement entre les expéditions : tailleur pour les clics, ingénieur pour les machines, éclaireur pour les gains et la sécurité. Fabriquez et améliorez six artefacts avec les fragments, puis choisissez lesquels équiper. Deux attaches sont disponibles au début. Les objets conservés dans le camp ne sont pas effacés par les nouveaux départs. Les fragments peuvent aussi financer un rituel de 50 frappes renforcées.

**Camp > Épreuves** se débloque après une ascension. Chaque épreuve commence une nouvelle expédition sans versement d’éclats et demande confirmation. La pioche seule interdit les machines, Sans pouvoirs coupe les bonus automatiques d’éclats et les pouvoirs temporaires, Sous pression double la résistance des minerais. Une victoire donne des sceaux, fragments et rations. Les objectifs augmentent après chaque victoire. Quitter une épreuve repart dans une expédition normale sans récompense.

## Quatre nouveaux départs

L’ascension et l’héritage restent accessibles dans **Héritage**. Deux couches supplémentaires apparaissent aussi dans **Camp > Destin** :

- **Renaissance** : trois nouveaux héritages depuis la précédente renaissance, six sceaux et au moins une épreuve terminée. Elle donne des cœurs, ouvre six savoirs, ajoute de la profondeur aux expéditions et réinitialise les progrès ordinaires ainsi que les couronnes disponibles et talents d’héritage.
- **Singularité** : trois nouvelles renaissances, vingt sceaux et une victoire de chaque type d’épreuve dans votre carrière. Elle donne des étoiles noires et ouvre six maîtrises cosmiques. Elle réinitialise aussi les cœurs disponibles et les savoirs de renaissance.

Les maîtrises cosmiques peuvent ajouter une attache d’artefact, ouvrir deux étapes supplémentaires dans les Abysses, monter la forge au rang 8 ou améliorer les contrats. Ces effets changent les possibilités du camp. Les maîtrises cosmiques déjà achetées survivent aux singularités.

Les cartes, artefacts, fragments, rations, contrats et statistiques du camp sont conservés à travers ces nouveaux départs. Les sceaux demandés sont consommés. Chaque confirmation décrit ce qui repart du début. **Nouvelle partie** reste une action distincte qui archive la sauvegarde puis recommence tout.

Les anciennes parties sont reprises automatiquement. Le format de sauvegarde du camp est versionné pour empêcher les anciennes versions du mod de réécrire une partie contenant ces nouveaux systèmes.
