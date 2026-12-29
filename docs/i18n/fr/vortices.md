# Vortex

Des vortex Krawl noirs et violets parcourent la surface. Touchez-en un et un raid commence : battez toutes les vagues pour gagner des minéraux et de l’XP.

!!! glance "En bref"
    - **Où** En extérieur dans l’Overworld, jamais près de votre lit
    - **Poursuite** Vous détecte à 40 blocs, se déplace à 3,5 blocs/s et abandonne après 30 s
    - **Raid** Trois Krawl par joueur, jusqu’à 16 joueurs
    - **Récompense** Minéraux de statistiques et XP pour chaque participant

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Apparition des vortex {#discovery-in-survival}

Quand vous êtes en extérieur, le jeu vérifie toutes les **60 secondes**, avec **50 % de chances**, s’il place un vortex à **26–36 blocs** sur un sol naturel dégagé. La nuit, cela fait environ un vortex toutes les 6 à 8 minutes. Une vérification ne garantit pas un vortex : le terrain, les autres joueurs et les vortex proches peuvent l’empêcher.

- Nécessite la difficulté Facile, Normale ou Difficile et `doMobSpawning` activé.
- Pas quand vous êtes sous terre ou sous un toit, en Créatif ou en spectateur.
- Après en avoir trouvé un, ou terminé un raid, vous avez **5 minutes de calme**.
- Si vous n’avez touché à rien depuis une minute (AFK), aucun nouveau vortex n’apparaît pour vous.
- Un vortex inactif disparaît au bout de 20 minutes.

## Foyer sûr et journées calmes {#safe-home}

Tant que les Spectrobes ne peuvent pas combattre, les vortex restent loin de chez vous :

- **Foyer sûr :** aucun vortex n’apparaît à moins de **48 blocs** de votre point de réapparition (lit ou ancre de réapparition), et seulement **deux fois moins** jusqu’à 128 blocs. Un vortex qui vous poursuit abandonne tant que vous êtes dans la zone de 48 blocs.
- **Journées calmes :** le jour, les vortex sont **deux fois moins fréquents**. La nuit et les orages gardent la chance complète.
- **Feux de camp :** un feu de camp allumé à **32 blocs** rend les vortex **75 % plus rares**. Plusieurs ne se cumulent pas, et éteints ils ne font rien.
- **Feux de camp des âmes :** un feu de camp des âmes allumé à **32 blocs** fait l’inverse : les vortex sont **trois fois plus probables**, de jour comme de nuit, et votre pause après un vortex est réduite au tiers. Un feu de camp et un feu des âmes allumés ensemble s’annulent.
- **Grottes :** aucun vortex n’apparaît pour vous sous terre ou sous un toit, et un vortex qui vous poursuit abandonne quand vous y arrivez.

## Krawl par biome {#krawl-by-biome}

Le biome où apparaît un vortex fixe sa propriété. Chaque vague vient d’une famille de Krawl tirée au hasard, et son chef a cette propriété.

| Climat | Chef | Exemples |
| --- | --- | --- |
| Chaud | Corona · Blovant, Swar, Swarmec | Désert, savane, badlands, jungles |
| Tempéré | Aurora · Viblova, Petrova, Swatrap, Bagrax, Cacswar | Plaines, forêts, marais |
| Froid | Flash · Blova, Pildova, Plasova, Moldova, Swar Flash, Swatrap Flash, Swatwig | Biomes enneigés, taïgas, pics gelés |

Les biomes absents des listes de biomes à fossiles utilisent leur température : **1.0 ou plus → Corona**, **moins de 0.2 → Flash**, sinon Aurora. Cela inclut les biomes ajoutés par d’autres mods.

{{BIOMES}}

## La poursuite

Un vortex vous suit à environ **3,5 blocs par seconde** : en sprintant, vous le distancez. Il vous prévient quand il apparaît et quand il commence à vous poursuivre. Il franchit les marches d’un bloc, les dalles et les escaliers, mais les grands murs, l’eau et les falaises peuvent l’arrêter. Au-delà de **48 blocs** il vous perd, et après **30 secondes** de poursuite il abandonne et se dissipe. Les flèches rebondissent sur un vortex inactif.

## Raids {#encounter-rules}

Toucher un vortex lance un raid, avec une barre indiquant les Krawl restants.

- Chaque joueur vivant à **32 blocs** ou moins rejoint le raid et ajoute **trois Krawl**, jusqu’à 16 joueurs et 48 Krawl.
- Les Krawl surgissent à **5–6 blocs** dans un nuage de gaz du vortex et retiennent leurs attaques pendant **3 secondes**, le temps de vous préparer.
- Battez **tous les Krawl de toutes les vagues** pour gagner. Les Krawl ne lâchent rien eux-mêmes ; les récompenses sont versées à la fin.
- Seul, mourir met fin au raid sans récompense. En groupe, il continue tant que quelqu’un est en vie, mais votre pénalité de mort reste.
- Votre Enfant attend rangé en sécurité pendant le raid et revient ensuite.
- Pendant le raid, le haut de l’écran affiche un panneau violet pour chaque Krawl encore debout, avec sa vie et son élément ; le chef de chaque vague a son nom en or. Au-delà de six Krawl, la rangée passe en petites cases et un « +N » compte ceux qui ne tiennent pas.
- Tant que vous participez, le ciel devient noir et violet et un brouillard violet vous entoure. Les joueurs hors du raid ne le voient pas.
- Avec d’autres joueurs, le HUD liste les Spectrobes sortis par vos alliés du raid, avec une barre de vie.
- Si aucun joueur du raid ne reste à portée pendant **20 secondes**, ou s'il dure **10 minutes**, le raid est annulé, même si vous partez loin.
- Votre équipe ne récupère pas toute seule. Utilisez une **capsule de soin** (fer, verre, cuivre et une tranche de pastèque scintillante) : montez dessus 1 seconde avec votre Prizmod et un Spectrobe blessé dans l'équipe : en 3 secondes, elle soigne toute l'équipe et ranime les membres K.O.

{{HEALING_POD_RECIPE}}

- Les **sérums** soignent un Spectrobe : le basique 50 PV, le deluxe 150, le super 250 et le total tous ses PV. Le sérum de réanimation soigne et ranime toute l'équipe. Clic droit pour l'utiliser sur le Spectrobe sorti, ou **Soigner** dans le Prizmod. Près des Krawl, il faut attendre 5 secondes entre deux sérums. Ils s'empilent jusqu'à 16.

{{SERUM_RECIPES}}

| Joueurs | Minéraux C chacun | Minéraux B chacun | XP chacun |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Les minéraux sont Puissance, Défense ou Vitalité au hasard. Chaque mort retire vos minéraux B, un minéral C (en en gardant au moins un) et divise votre XP. Un raid sans aucune mort peut aussi donner de la nourriture A ou A+ ou une graine (10 %). Les joueurs hors ligne à la fin reçoivent leur récompense à leur prochaine connexion.

## Combats {#battles}

Votre Spectrobe se bat seul, mais il marque une pause après chaque coup et ne peut donc pas gagner un raid sans vous : vous devez combattre à ses côtés.

- **Chef** 35 % plus grand, 75 % de vie et 25 % de dégâts et de Défense en plus, plus dur à repousser
- **Dégâts** Un coup inflige la puissance de l’attaque × l’Attaque de l’attaquant ÷ la Défense de la cible × l’avantage de propriété, avec jusqu’à 10 % de variation. Cela vaut dans les deux sens, entre votre Spectrobe et les Krawl.
- **Vie** Dans le monde, un Spectrobe a un cinquième de ses PV en vie. Les dégâts subis sont conservés dans le Prizmod.
- **Vos armes** Les armes de Minecraft sont neutres : elles infligent leurs dégâts normaux et ignorent les propriétés.
- **Charge** Chaque coup que vous portez à un Krawl pendant qu’un Spectrobe est sorti remplit sa charge, davantage si sa vitesse de charge est élevée. Charge pleine, appuyez sur **R** pour déchaîner sa capacité sur le Krawl que vous visez. Le HUD affiche la charge.

| Attaquant | Fort contre (×1,5) | Faible contre (×0,67) |
| --- | --- | --- |
| Corona | Aurora | Flash |
| Aurora | Flash | Corona |
| Flash | Corona | Aurora |

La même propriété inflige des dégâts normaux. Un coup fort projette des étincelles vives, un coup faible un nuage de fumée.

## Test rapide {#quick-test}

Sur un terrain dégagé en Facile, Normale ou Difficile, lancez ceci et passez en Survie :

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Les propriétaires de serveur peuvent modifier l’apparition, la vitesse, le rayon sûr et la fréquence de jour dans les [réglages du serveur](settings.md#server-settings).
