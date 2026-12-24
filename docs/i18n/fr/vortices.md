# Vortex

Des vortex Krawl noirs et violets parcourent la surface. Touchez-en un et un raid commence : battez toutes les vagues pour gagner des minéraux et de l’XP.

!!! glance "En bref"
    - **Où** En extérieur dans l’Overworld, jamais près de votre lit
    - **Poursuite** Vous détecte à 64 blocs, se déplace à 5 blocs/s
    - **Raid** Trois Krawl par joueur, jusqu’à 16 joueurs
    - **Récompense** Minéraux de statistiques et XP pour chaque participant

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Apparition des vortex {#discovery-in-survival}

Quand vous êtes en extérieur, le jeu vérifie toutes les **20 secondes**, avec **50 % de chances**, s’il peut placer un vortex à **32–48 blocs** sur un terrain naturel dégagé. Une vérification ne garantit pas un vortex : le terrain, les autres joueurs et les vortex proches peuvent l’empêcher.

- Nécessite la difficulté Facile, Normale ou Difficile et `doMobSpawning` activé.
- Pas quand vous êtes sous terre, en Créatif ou en spectateur.
- Après en avoir trouvé un, ou après un raid, vous avez **60 secondes de calme**.
- Un vortex inactif disparaît au bout de 20 minutes.

## Foyer sûr et journées calmes {#safe-home}

Tant que les Spectrobes ne peuvent pas combattre, les vortex restent loin de chez vous :

- **Foyer sûr :** aucun vortex n’apparaît à moins de **48 blocs** de votre point de réapparition (lit ou ancre de réapparition), et un vortex qui vous poursuit abandonne tant que vous êtes dans cette zone.
- **Journées calmes :** le jour, les vortex sont **deux fois moins fréquents**. La nuit et les orages gardent la chance complète.

## Krawl par biome {#krawl-by-biome}

Le biome où apparaît un vortex fixe les Krawl qu’il contient, pour toutes les vagues.

| Climat | Krawl | Exemples |
| --- | --- | --- |
| Chaud | Blovant · Corona | Désert, savane, badlands, jungles |
| Tempéré | Viblova · Aurora | Plaines, forêts, marais |
| Froid | Blova · Flash | Biomes enneigés, taïgas, pics gelés |

Les biomes absents des listes de biomes à fossiles utilisent leur température : **1.0 ou plus → Corona**, **moins de 0.2 → Flash**, sinon Aurora. Cela inclut les biomes ajoutés par d’autres mods.

{{BIOMES}}

## La poursuite

Un vortex vous suit à environ **5 blocs par seconde** : marcher ne suffit pas, sprinter oui. Il franchit les marches d’un bloc, les dalles et les escaliers, mais les grands murs, l’eau et les falaises peuvent l’arrêter. Il continue de vous poursuivre jusqu’à **80 blocs** si personne d’autre n’est plus proche. Les flèches rebondissent sur un vortex inactif.

## Raids {#encounter-rules}

Toucher un vortex lance un raid, avec une barre indiquant les Krawl restants.

- Chaque joueur vivant à **32 blocs** ou moins rejoint le raid et ajoute **trois Krawl**, jusqu’à 16 joueurs et 48 Krawl.
- Battez **tous les Krawl de toutes les vagues** pour gagner. Les Krawl ne lâchent rien eux-mêmes ; les récompenses sont versées à la fin.
- Seul, mourir met fin au raid sans récompense. En groupe, il continue tant que quelqu’un est en vie, mais votre pénalité de mort reste.
- Votre Enfant attend rangé en sécurité pendant le raid et revient ensuite.

| Joueurs | Minéraux C chacun | Minéraux B chacun | XP chacun |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Les minéraux sont Puissance, Défense ou Vitalité au hasard. Chaque mort retire vos minéraux B, un minéral C (en en gardant au moins un) et divise votre XP. Un raid sans aucune mort peut aussi donner de la nourriture A ou A+, une graine (10 %) ou un Evolve M (1 %). Les joueurs hors ligne à la fin reçoivent leur récompense à leur prochaine connexion.

## Test rapide {#quick-test}

Sur un terrain dégagé en Facile, Normale ou Difficile, lancez ceci et passez en Survie :

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Les propriétaires de serveur peuvent modifier l’apparition, la vitesse, le rayon sûr et la fréquence de jour dans les [réglages du serveur](settings.md#server-settings).
