# Commandes

Tout se trouve sous `/spectrobes`. `info` est accessible à tous les joueurs ; le reste demande les droits d’opérateur ou les commandes activées. Lancez-les en tant que joueur ; seules `raid` et `prizmod` fonctionnent aussi depuis la console du serveur.

## Rapport du compagnon

```text
/spectrobes info
```

Affiche votre compagnon (espèce, couleur, niveau, statistiques et identifiant), la taille de votre équipe et les versions du mod, de Minecraft et de NeoForge. **Cliquez sur la première ligne pour le copier** et collez-le dans un rapport de bug.

## Donner un Spectrobe

```text
/spectrobes give <species> [color]
```

Ajoute à votre **réserve** une entrée de niveau 1 avec les statistiques de base. La couleur vaut 0, 1 ou 2 (0 par défaut). Placez-la dans l’emplacement de compagnon du Prizmod pour l’utiliser. Elle est enregistrée dans l’index du Prizmod et compte donc pour les progrès de collection.

```text
/spectrobes give komainu
/spectrobes give segu 2
```

## Soigner les Spectrobes équipés

```text
/spectrobes heal
```

Rend tous leurs PV à l’emplacement de compagnon et aux six emplacements d’équipe. La réserve n’est pas concernée.

## Trouver ruines et cratères

```text
/spectrobes locate ruins
/spectrobes locate crater
```

Indique les ruines anciennes ou le cratère de météorite les plus proches dans un rayon d’environ 1 600 blocs. Cliquez sur les coordonnées pour préremplir une commande de téléportation. `/locate` ne les trouve pas, car ce ne sont pas des structures. Si ce terrain n’a pas encore été généré, le résultat est une prédiction : le site n’y apparaît que si le sol est assez plat et sec.

## Vortex

```text
/spectrobes vortex spawn [blovant|viblova|blova]
/spectrobes vortex clear [radius]
```

`spawn` crée un vortex six blocs devant vous ; ajoutez `blovant` (Corona), `viblova` (Aurora) ou `blova` (Flash) pour choisir son Krawl, sinon il prend celui du biome. `clear` supprime tous les vortex dans un rayon de 64 blocs, ou du rayon indiqué ; un raid en cours est annulé.

`/givespectrobe` et `/spectrobehealth` fonctionnent toujours comme raccourcis.

## Raids {#raids}

```text
/spectrobes raid list
/spectrobes raid cancel <player>
```

`list` affiche chaque raid en cours avec sa dimension, la position du vortex, les joueurs, les Krawl restants et la durée écoulée. `cancel` annule le raid auquel participe ce joueur ; personne ne reçoit de récompense.

## Sauvegardes du Prizmod {#prizmod-backups}

```text
/spectrobes prizmod <player> show
/spectrobes prizmod <player> backups
/spectrobes prizmod <player> restore <file>
```

- `show` affiche l’équipe du joueur avec niveau et PV, son Enfant et le nombre de chaque espèce qu’il possède.
- `backups` liste ses copies enregistrées, de la plus récente à la plus ancienne. Cliquez sur l’une d’elles pour préremplir la commande de restauration.
- `restore` remplace sa collection par cette copie. Elle demande le niveau de permission 3 et est refusée pendant un raid ou un échange. La collection actuelle est d’abord enregistrée comme nouvelle sauvegarde : une restauration peut donc être annulée.

Le joueur doit être connecté. Le serveur enregistre une copie du Prizmod de chaque joueur à la connexion, à la déconnexion et toutes les 30 minutes de jeu, seulement s’il a changé. Les cinq plus récentes par joueur sont conservées dans `<world>/spectrobesreforged/prizmod_backups/<uuid>/`.

## Commandes vanilla utiles

```text
/give @s spectrobesreforged:white_prizmod
/give @s spectrobesreforged:incubator
/give @s spectrobesreforged:excavation_table
/give @s spectrobesreforged:komainu_fossil
/place feature spectrobesreforged:ancient_ruins
/place feature spectrobesreforged:meteor_crater
```

`/place feature` construit le site là où vous vous trouvez : utilisez-la sur un terrain plat et sec, dans un biome à fossiles.
