# Explorer et scanner

Les fossiles sont enfouis dans tout l’Overworld. L’endroit où vous creusez décide de leur propriété, la profondeur décide de leur rareté possible, et le scanner de votre compagnon vous indique où creuser.

!!! glance "En bref"
    - **Outil** Pioche en fer ou mieux
    - **Corona** Biomes chauds
    - **Aurora** Biomes tempérés
    - **Flash** Biomes froids
    - **Espèces rares** Plus profond sous terre et dans leurs biomes favoris
    - **Les trouver** Appuyez sur **R** pour scanner avec votre compagnon

## Où chercher {#where-to-look}

Chaque propriété apparaît dans son propre groupe de biomes. Les fossiles minés donnent un **fossile brut** à nettoyer sur la [table de fouille](excavation.md).

{{BIOMES}}

| Couche | Où | Par chunk |
| --- | --- | --- |
| Poches peu profondes | 3–10 blocs sous la surface, jamais à découvert | 3 |
| Pierre | Y 0 à 72 | 3 |
| Ardoise des abîmes | Y -64 à -1 | 1 |

Ce sont des tentatives, pas des garanties : le terrain doit s’y prêter. La nouvelle génération n’apparaît que dans les chunks que vous n’avez pas encore explorés.

## Profondeur et rareté {#rarity}

L’espèce d’un fossile est décidée au moment où vous le minez. Les espèces qui ont besoin de plus de minéraux pour évoluer sont **plus rares**, et plus le fossile était enfoui profondément, plus les chances d’en obtenir un rare sont bonnes.

{{DIAGRAM_DEPTH}}

| Rareté | Espèces |
| --- | --- |
| Commune | Aoi, Bartor, Danawa, Inkana, Kasumi, Kubaku, Mesa, Mossari, Nagu, Segu, Shakin, Spiko, Tenkro, Zoza |
| Peu commune | Gejio, Harumi, Komainu, Masetto, Samukabu |
| Rare | Dongor, Grilda, Vilar |

!!! tip "Chasser une espèce rare"
    Près de la surface, une espèce rare apparaît environ une fois sur cent fossiles ; dans l’ardoise des abîmes, c’est plutôt une fois sur dix-sept. Creusez profond dans son biome favori pour avoir les meilleures chances.

## Biomes favoris {#favorite-biomes}

Au sein de sa propriété, chaque espèce est **trois fois plus fréquente** dans ses biomes favoris. Voyagez pour compléter votre index.

{{FAVORITE_BIOMES}}

## Poches géologiques {#environmental-raws}

Certains biomes cachent aussi de petites poches enfouies faites de leur propre roche, avec un minerai de fossile ou de minéral au centre. Elles donnent des pièces brutes qui conservent leur terrain dans la table de fouille.

| Poche | Biomes | Contenu |
| --- | --- | --- |
| Glace bleue | Biomes enneigés et gelés | Fossiles Flash, minéraux Flashium |
| Grès | Désert | Fossiles Corona, minéraux Coronium |
| Grès rouge | Badlands | Fossiles Corona, minéraux Coronium |
| Boue | Marais, marais de mangroves | Fossiles Aurora, minéraux Aurorium |

{{ENVIRONMENTAL_ITEMS}}

## Ruines et cratères {#fossil-sites}

{{SHOT_SITES}}

Deux types de sites rassemblent des fossiles au même endroit. Ils n’apparaissent que sur un terrain assez plat et sec, dans les biomes à fossiles.

!!! note "Ruines anciennes"
    Des ruines de pierre à moitié enterrées, avec quatre piliers brisés. Trois portent encore les symboles de Corona, Aurora et Flash. Un **coffre est enterré trois blocs sous l’autel central** : il contient un fossile de la propriété locale, avec une préférence pour les espèces rares, ainsi que des minéraux. D’autres fossiles sont cachés dans le sol alentour.

!!! note "Cratère de météorite"
    Une rare cuvette calcinée au cœur d’obsidienne. Ses parois renferment des **fossiles des trois propriétés** et de bons minerais de minéraux. L’épave d’un vaisseau gît sur le bord, à côté d’un coffre à moitié enterré.

## Scanner {#scanning}

{{SHOT_SCAN}}

Votre compagnon Enfant peut détecter les fossiles et minéraux enfouis.

!!! steps ""
    1. Placez un Enfant dans l’emplacement de compagnon du Prizmod et attendez qu’il apparaisse.
    2. Tenez-vous près de lui et appuyez sur **R**.
    3. Il s’arrête, émet un anneau et marque ce qu’il a trouvé : **orange** pour les fossiles, **bleu clair** pour les minéraux.

- Le rayon est centré sur votre compagnon et dépend de son espèce : voir la colonne *Rayon du scanner* de la [liste des Spectrobes](spectrobes.md).
- Il cherche jusqu’à **64 blocs** de profondeur et marque au plus **12 minerais** par scan.
- Après un scan, votre scanner **se recharge pendant 8 secondes**. Le HUD indique quand il est prêt.
- Les compagnons volants descendent en planant et se posent avant de scanner.

!!! tip "Rien trouvé ?"
    Déplacez-vous sur un nouveau terrain et scannez à nouveau : le minerai est peut-être hors du rayon ou à plus de 64 blocs de profondeur. Vérifiez que le compagnon est sorti et que **R** n’est pas attribuée à autre chose.
