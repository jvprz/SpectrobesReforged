# Premiers pas

D’une installation neuve à votre premier compagnon dès votre première session : il suffit de matériaux de début de partie, d’une géode et d’un fossile.

!!! glance "En bref"
    - **Minecraft** 1.21.1 avec NeoForge 21.1.219 ou plus récent
    - **Requis** GeckoLib 4.8.3+ et Java 21
    - **Facultatif** Curios (emplacement supplémentaire), JEI et Jade
    - **Premier objectif** Fabriquer un Prizmod et un incubateur, puis éveiller un fossile

## Installation

!!! steps ""
    1. Créez une instance Minecraft **1.21.1** avec **NeoForge**.
    2. Téléchargez Spectrobes Reforged sur [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged).
    3. Installez **GeckoLib** pour NeoForge 1.21.1. La plupart des launchers proposent de l’ajouter automatiquement.
    4. Si vous installez à la main, placez les deux fichiers JAR dans le dossier `mods` de l’instance.
    5. Lancez le jeu et créez un monde.

!!! warning "Avant une mise à jour"
    Ne gardez qu’une seule version de Spectrobes Reforged dans le dossier `mods` et sauvegardez vos mondes avant chaque mise à jour. Sur un serveur, le serveur et tous les joueurs doivent utiliser la même version.

## Fabriquer votre équipement

Il vous faut trois blocs et objets pour jouer. Le livre de recettes les débloque au fil de votre progression, mais vous pouvez toujours les fabriquer à la main.

### Prizmod

Votre appareil de collection. Il ouvre la réserve de vos Spectrobes, l’emplacement de compagnon et l’équipe, et sert à échanger, consulter l’index et donner des minéraux.

{{PRIZMOD_RECIPE}}

Combinez un Prizmod avec n’importe quelle teinture pour changer sa couleur. Votre collection vous appartient, pas à l’objet : changer la couleur d’un Prizmod ou le perdre n’efface jamais vos Spectrobes.

### Table de fouille

Les fossiles bruts doivent y être nettoyés avant de pouvoir s’éveiller. Voir [Fouiller](excavation.md).

{{EXCAVATION_RECIPE}}

### Incubateur

Donne vie à un fossile propre. Il se fabrique avec des matériaux du début de partie (verre, éclats d’améthyste d’une géode, redstone, fer et cuivre) et il faut un signal de redstone pour le faire fonctionner.

{{INCUBATOR_RECIPE}}

## Votre premier compagnon

!!! steps ""
    1. Minez un minerai de fossile avec une pioche en fer ou mieux. Votre compagnon pourra [les détecter](fossils.md#scanning) plus tard ; pour le premier, cherchez sous terre dans n’importe quel [biome à fossiles](fossils.md#where-to-look).
    2. Nettoyez le fossile brut sur la **table de fouille** jusqu’à au moins 90 %, puis extrayez-le.
    3. Posez l’**incubateur** avec un espace libre à sa gauche et alimentez-le en redstone, par exemple avec un levier.
    4. Insérez le fossile propre, appuyez sur **Démarrer** et maintenez l’alimentation environ 10 secondes.
    5. Ouvrez votre **Prizmod** : le nouveau Spectrobe est dans l’emplacement de compagnon et apparaît à côté de vous.

!!! tip "Tester en Créatif"
    `/give @s spectrobesreforged:komainu_fossil` donne un fossile propre que vous pouvez mettre directement dans l’incubateur.

## Commandes

| Touche | Action |
| --- | --- |
| **R** | Votre compagnon scanne le sol |
| **G** | Ouvre votre Prizmod (équipé ou transporté) |
| **Échap → Spectrobes** | Disposition du HUD, préférences et avis |

Réattribuez les deux touches dans **Options → Commandes → Assignation des touches → Spectrobes Reforged**. Elles sont inactives pendant que vous écrivez dans le chat ou qu’un autre écran est ouvert.

## Mods facultatifs {#integrations}

- **Curios API** ([9.5.1+1.21.1](https://modrinth.com/mod/curios/version/yohfFbgD)) ajoute un emplacement **Prizmod** qui n’occupe pas votre inventaire. Sans lui, gardez le Prizmod dans votre inventaire ou en seconde main. En multijoueur, installez-le sur le serveur et sur chaque client.
- **JEI** montre ce que chaque spécimen brut peut révéler, en quelle espèce s’éveille chaque fossile, et comment fonctionnent les minéraux et les Prizmods.
- **Jade** montre le fossile, la progression et la couleur dans un incubateur, ainsi que le stade, l’élément et le propriétaire d’un Spectrobe.

Spectrobes Reforged fonctionne entièrement sans aucun d’eux.

{{ITEM_CREDITS}}
