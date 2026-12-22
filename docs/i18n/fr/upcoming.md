# Nouveautés à venir

> **Pas encore publié.** Tout ce qui figure sur cette page est terminé en développement mais **n’est pas dans la version disponible sur CurseForge (0.7.0-beta)**. Ces nouveautés arriveront avec la **0.9.0-beta**, dernière grande étape avant la 1.0, et certains détails peuvent encore changer.

## Jouer ensemble {#multiplayer}

### Échanger des Spectrobes {#trading}

Deux joueurs à moins de 8 blocs peuvent échanger des Spectrobes depuis leur Prizmod. Choisissez **Échanger**, sélectionnez un joueur proche et envoyez une demande ; l’autre joueur répond depuis son propre Prizmod. Chacun propose un Spectrobe du stockage et examine l’espèce, la variante, le niveau, les statistiques, la qualité et l’origine de l’autre. Les deux choisissent **Prêt**, puis **Confirmer l’échange**. Modifier une offre annule les confirmations.

S’éloigner, fermer le Prizmod, mourir ou se déconnecter annule l’échange sans perte. Un échange réussi fait voyager deux traînées d’énergie entre les joueurs. Les nouveaux éveils enregistrent qui les a éveillés, et cette origine suit le Spectrobe.

### Tables d’excavation protégées {#excavation-tables}

Le premier joueur qui ouvre une table d’excavation la réserve. Si d’autres joueurs sont connectés, choisissez **Privée** ou **Partager (+3)** avant de travailler : le partage permet à trois joueurs de plus, à moins de 8 blocs, d’aider. Chaque spécimen appartient au joueur qui l’a déposé ; lui seul peut le retirer, extraire le résultat et le récupérer, même après un redémarrage. Ni les entonnoirs ni la destruction de la table ne permettent de contourner cette règle.

Le crédit partagé est aussi plus juste : seuls les joueurs qui ont vraiment travaillé sur le spécimen et sont proches lors de l’extraction progressent. Le propriétaire reçoit l’expérience normale, les aides la moitié.

### Incubateurs réservés {#incubators}

Ouvrir un incubateur le réserve. Un autre joueur ne peut ni l’ouvrir ni le casser pendant son utilisation, et les entonnoirs ne peuvent plus insérer ni retirer d’objets des incubateurs ou des tables d’excavation.

### Progrès multijoueur {#advancements}

Une nouvelle branche, **Mieux à plusieurs**, apparaît dès que deux joueurs sont connectés en même temps, en LAN ou sur un serveur, et reste débloquée pour ce monde. Elle compte cinq objectifs : excaver ensemble, récupérer ensemble un fossile avec médaille parfaite, réussir un échange, gagner un raid de vortex à deux joueurs ou plus, et tous les obtenir. Voir les [progrès](advancements.md).

## Vos compagnons {#companions}

### Index des espèces {#species-index}

Un nouveau bouton **Index** dans le Prizmod liste toutes les espèces par numéro. Celles que vous avez possédées affichent leur portrait et leurs trois couleurs, remplies à mesure que vous les trouvez ; les autres apparaissent en silhouettes **???**. Échanger un Spectrobe conserve son entrée, et les mondes existants remplissent l’index avec les Spectrobes que vous possédez déjà.

### Neuf espèces de plus avec leur propre design {#designs}

**Quinze espèces** ont désormais leur propre modèle, texture et animations, contre six auparavant : Komainu, Spiko, Vilar, Segu, Inkana, Shakin, Zoza, Nagu, Dongor, Aoi, Bartor, Tenkro, Kubaku, Grilda et Masetto. Voir la [liste des Spectrobes](spectrobes.md) et la [galerie](gallery.md).

### Des Child plus vivants {#child-life}

Avec le comportement de compagnon vivant activé, deux Child au repos près de leurs propriétaires peuvent s’approcher et se saluer quelques secondes, puis attendre 30 à 50 secondes avant une autre rencontre. Ils font aussi de petits détours sûrs en vous suivant. Rien de cela ne modifie les statistiques ni n’interrompt le scan, l’alimentation ou le suivi. Chaque espèce a maintenant son propre tempérament, sa vitesse de réaction, son cri et sa façon de porter les minéraux.

## Exploration {#exploration}

### Recharge du scanner {#scanner}

Après un scan, le scanner se recharge pendant **8 secondes**. Le délai est personnel : changer de Child ou de dimension ne le réinitialise pas. Le HUD affiche **Scan [touche]** quand il est prêt, les secondes restantes pendant la recharge et **Occupé** quand votre compagnon ne peut pas scanner, par exemple s’il porte un minéral. Les administrateurs peuvent le régler de 0 à 60 secondes avec `scanCooldownSeconds`. Les anneaux du scan sont aussi plus fluides et moins coûteux à afficher.

### Foyer sûr et journées plus calmes {#vortices}

Tant que les Spectrobes ne peuvent pas combattre, les vortex Krawl restent loin de chez vous : aucun vortex naturel n’apparaît à moins de **48 blocs** de votre lit ou ancre de réapparition, et un vortex cesse de vous poursuivre tant que vous êtes dans cette zone. Le jour, les vortex sont deux fois moins fréquents ; la nuit et pendant les orages, rien ne change. Les deux se règlent avec `safeRadius` et `dayDiscoveryMultiplier`. Voir les [vortex](vortices.md).

### Les minerais se minent comme la pierre {#ores}

Les minerais de minéraux se minent désormais aussi vite que la roche qui les entoure : ceux de pierre comme la pierre, ceux d’ardoise des abîmes comme l’ardoise des abîmes. Particules et couleurs ne changent pas.

## Mods optionnels {#integrations}

- **JEI :** pages indiquant ce que chaque spécimen brut peut révéler à la table d’excavation, l’espèce qu’éveille chaque fossile et comment utiliser minéraux et Prizmod.
- **Jade :** en regardant un incubateur, vous voyez le fossile, la progression de l’éveil, le signal et la couleur ; en regardant un Spectrobe, son stade, son élément et son propriétaire, ainsi que son niveau et ses PV si le propriétaire est connecté.

Les deux sont optionnels ; Spectrobes Reforged fonctionne aussi sans eux.

## Performances et corrections {#fixes}

- Les tables d’excavation et le Prizmod n’envoient plus que ce qui change, ce qui soulage les serveurs chargés.
- Affichage plus léger des compagnons, des Krawl, du HUD et des anneaux de scan.
- Les Krawl conservent leur espèce, leur taille et leur santé après le rechargement d’un monde.
- Les vortex orphelins d’une rencontre déchargée disparaissent d’eux-mêmes.
- Moins de messages de demande d’échange répétés et des limites plus strictes sur les demandes d’alimentation répétées.
- Le villageois excavateur a un nouveau look.
- Ce wiki a un nouveau design.

## Avant de mettre à jour {#updating}

Vos mondes et vos Spectrobes sont conservés. Le protocole réseau change : **le serveur et tous les joueurs doivent utiliser la même nouvelle version**. Un client à jour ne peut pas rejoindre un ancien serveur, et inversement.
