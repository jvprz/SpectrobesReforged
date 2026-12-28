# Fouiller

Chaque fossile et chaque minéral sort de terre sous forme de spécimen brut. Nettoyez-le sur la table de fouille pour révéler ce qu’il est : plus le travail est soigné, meilleur est le résultat.

{{DIAGRAM_PATH}}

{{SHOT_EXCAVATION}}

!!! glance "En bref"
    - **Entrée** Un fossile brut ou un minéral brut
    - **Objectif** Dégager au moins 90 % sans le briser
    - **Récompense** Un fossile ou un minéral propre, un bonus de qualité et des médailles
    - **Touches** Glisser pour creuser · **I** inventaire · **R** scanner · **E** fermer

## Déterrer un spécimen

!!! steps ""
    1. Placez un spécimen brut dans la table et cliquez trois fois sur la surface pour l’ouvrir.
    2. Retirez la **couverture** (glace, lave, eau, boue ou sable) avec l’outil correspondant.
    3. Maintenez le clic et glissez pour creuser. Continuez à bouger : rester au même endroit accumule de la tension.
    4. Dégagez les sédiments fins et les débris avec le **souffleur**.
    5. Dès **90 %** de dégagement, vous pouvez extraire. Le résultat attend dans la sortie jusqu’à ce que vous le récupériez.

La progression est enregistrée sur l’objet brut : vous pouvez fermer la table, déplacer le spécimen vers une autre table et continuer plus tard. Briser le spécimen le détruit et affiche ses fragments.

## Outils

La table vous prête les six outils de base. Les quatre **outils avancés** (Aspirateur, Souffleur S, Outil Giga et Outil explosif) ne fonctionnent que si vous portez sur vous le véritable objet, vendu par les villageois excavateurs. Survolez un outil pour lire ce qu’il fait.

| Outil | Ce qu’il fait |
| --- | --- |
| {{TOOL_DRILL}} | Retrait de roche équilibré. Continuez à bouger ; relâchez ou soufflez pour réduire la tension. |
| {{TOOL_BLOWER}} | Dégage sans risque le sable, la dernière couche fine, les débris et le gaz. Refroidit aussi la zone. |
| {{TOOL_RECOVERY}} | Restaure 10 points d’intégrité, jusqu’à quatre fois par spécimen. |
| {{TOOL_PITON}} | Brise deux couches de roche sur une grande zone. Évitez les parties exposées. |
| {{TOOL_FIRE}} | Fait fondre une couverture de glace. Surveillez la chaleur et refroidissez avec le souffleur. |
| {{TOOL_WATER}} | Retire une couverture de lave et refroidit la zone. |
| {{TOOL_VACUUM}} | Retire les couvertures d’eau et de boue, les débris troubles et le gaz. |
| {{TOOL_BLOWER_S}} | Dégage la poussière, le gaz, les sédiments et le sable sur toute la surface. |
| {{TOOL_GIGA}} | Dégage instantanément un type que vous avez déjà fouillé à la main. Sans XP de compétence ni médaille. |
| {{TOOL_BLAST}} | 50 % de réussite instantanée, 50 % de destruction. Cliquez deux fois pour confirmer. Sans XP de compétence ni médaille. |

## Qualité et médailles {#quality}

L’intégrité finale devient un bonus permanent sur les statistiques de base du Spectrobe éveillé.

| Intégrité | Bonus de statistiques |
| --- | --- |
| 70–84 | +1 % |
| 85–94 | +2 % |
| 95–100 | +3 % |

- <img class="medal-icon" src="__GALLERY_ASSETS__/medals/crown.png" alt="" width="16" height="16"> **Médaille parfaite** : 100 % dégagé, aucun dégât, en 60 secondes actives au plus. La couronne reste sur le fossile et sur le Spectrobe. À la table, une étoile à côté de la barre de progression décompte les secondes restantes et devient grise si la médaille n’est plus possible ; la barre marque les 90 %.
- <img class="medal-icon" src="__GALLERY_ASSETS__/medals/coop.png" alt="" width="16" height="16"> **Médaille coopérative** : deux joueurs différents ont travaillé sur le spécimen avec leurs outils.

Les médailles sont des souvenirs : elles ne changent jamais les statistiques ni les récompenses. Les fouilles manuelles augmentent aussi votre **compétence de fouille**, que vous conservez en mourant.

## Pierres mystère {#mystery-stones}

Parfois, ce que vous extrayez n’est ni un fossile ni un minéral, mais une **pierre mystère** : environ 3 % des extractions. Les fossiles bruts donnent le Crâne, qui contient une amélioration pour un Adulte de l’élément du fossile ; les minéraux bruts donnent l’une des sept autres. Faites un clic droit avec une pierre pour la briser et récupérer son contenu. Certains coffres de ruines et de cratères en contiennent aussi.

{{MYSTERY_STONES}}

## Fouiller ensemble {#cooperative-excavation}

Le premier joueur qui ouvre une table la réserve. Quand d’autres joueurs sont en ligne, vous choisissez :

- **Privée** : vous seul y travaillez.
- **Partager (+3)** : jusqu’à trois autres joueurs à 8 blocs ou moins peuvent vous rejoindre, chacun avec son curseur coloré.

Chaque spécimen appartient au joueur qui l’a déposé. Lui seul peut le retirer et récupérer le résultat, même après un redémarrage ; ni les entonnoirs ni les autres joueurs qui cassent la table ne peuvent contourner cette règle. Tous ceux qui ont réellement travaillé dessus et sont à proximité lors de l’extraction obtiennent la découverte : le propriétaire reçoit l’XP de compétence normale et les aides la moitié.

## Outils de terrain {#field-tools}

Chaque outil est aussi un véritable objet, avec son propre usage dans le monde et son propre son. Les six outils de base se fabriquent (recettes dans [Entraîner](minerals.md#crafting-recipes)) ; les quatre avancés ne sont vendus que par le [villageois excavateur](#excavator). Réparez-les comme des outils vanilla ou avec l’outil Réparation.

| Outil | Hors de la table |
| --- | --- |
| {{TOOL_DRILL}} | Mine la pierre et les minerais plus vite qu’une pioche en diamant. Elle vrombit et vibre dans votre main, projetant étincelles et poussière au lieu de frapper. |
| {{TOOL_BLOWER}} | Maintenez le clic droit pour repousser les créatures jusqu’à 5 blocs et dégager herbe, fleurs et neige. |
| {{TOOL_RECOVERY}} | Maintenez le clic droit 1,6 s pour restaurer un quart de la durabilité de l’objet dans votre autre main, ou de votre pièce d’armure la plus usée. 24 utilisations, recharge de 10 s. |
| {{TOOL_PITON}} | Mine une zone de 3×3 face à vous, mais laisse en place les minerais de fossile et de minéral pour que vous puissiez les extraire avec soin. Accroupissez-vous pour miner un seul bloc. |
| {{TOOL_FIRE}} | Maintenez le clic droit pour faire fondre tous les types de glace et de neige. Ouvre les poches de fossiles gelées sans toucher aux minerais. |
| {{TOOL_WATER}} | Recueille l’eau, éteint le feu et refroidit la lave. Accroupi + clic droit pour verser. Contient 8 seaux. |
| {{TOOL_BLOWER_S}} | Avancé. Une rafale de 9 blocs qui repousse les créatures et les objets au sol, dégage plantes et neige et éteint le feu. Dans un distributeur, il lance une rafale par impulsion, ou souffle sans arrêt tant qu’il est alimenté. |
| {{TOOL_VACUUM}} | Avancé. Absorbe les sources d’eau et de lave et attire vers vous les objets au sol. Accroupi + clic droit pour verser de l’eau. Contient 16 seaux. |
| {{TOOL_GIGA}} | Avancé. Clic droit sur un minerai d’un type déjà fouillé pour l’obtenir propre à 85 % d’intégrité. 32 utilisations. |
| {{TOOL_BLAST}} | Avancé. Clic droit sur un bloc pour armer une charge ; utilisez l’outil dans les airs pour faire exploser toutes vos charges à moins de 64 blocs (elles explosent d’elles-mêmes au bout de 30 secondes, en bipant). Chaque dépôt a 50 % de chances de sortir propre. 16 charges. |

## Le villageois excavateur {#excavator}

Les villageois excavateurs travaillent à une table de fouille. Ils vendent des matériaux de terrain contre des minéraux élémentaires, et les outils avancés contre ces matériaux.

| Niveau | Offres |
| --- | --- |
| Novice | Metalium ← deux sortes de minéraux (deux offres) |
| Apprenti | Marble ← deux sortes de minéraux (deux offres) |
| Compagnon | Titane ← minéraux · **Souffleur S** ← 3 Marble + 2 Metalium |
| Expert | Titane ← minéraux · **Aspirateur** ← 3 Marble + 2 Metalium |
| Maître | **Outil explosif** ← 2 Titane + 2 Marble · **Outil Giga** ← 4 Titane + 2 Marble |

{{ITEM_CREDITS}}
