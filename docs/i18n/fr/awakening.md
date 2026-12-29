# Éveiller

L’incubateur transforme un fossile propre en Spectrobe vivant. Le son qu’il entend tout à la fin décide de la couleur.

!!! glance "En bref"
    - **Il faut** Un fossile propre et un signal de redstone
    - **Durée** 200 ticks, environ 10 secondes
    - **Couleur** Fixée par le signal au dernier tick
    - **Résultat** Un nouveau Spectrobe dans votre emplacement de compagnon ou votre réserve

{{INCUBATOR_RECIPE}}

Combinez un incubateur avec n’importe quelle teinture pour changer sa couleur.

{{INCUBATOR_DYE_RECIPES}}

{{SHOT_INCUBATOR}}

## Installer la machine

!!! steps ""
    1. Posez l’incubateur : il occupe le bloc visé et celui à sa **gauche**, ou à sa droite si la gauche est prise, et a besoin d’espace libre au-dessus. Un bloc posé dessus se place un bloc plus haut, comme sur une dalle. Boutons et leviers se posent sur ses côtés et à l’arrière.
    2. Donnez à l’une ou l’autre moitié un **signal de redstone**, par exemple un levier ou une torche de redstone.
    3. Utilisez-le pour ouvrir son écran.

Il n’a besoin ni de combustible ni de câbles d’énergie : « Non alimenté » signifie simplement qu’il ne reçoit pas de redstone.

## Éveiller un fossile

!!! steps ""
    1. Placez un fossile propre dans l’emplacement et appuyez sur **Démarrer**.
    2. Maintenez l’alimentation pendant que la barre se remplit. Une coupure met l’éveil en pause.
    3. Les trois dernières secondes font l’objet d’un compte à rebours 3–2–1.
    4. Le fossile est consommé et le Spectrobe va dans votre **emplacement de compagnon** s’il est vide, sinon dans la **réserve**.

Seul le joueur qui a lancé l’éveil peut l’annuler avec **Arrêter**, et le fossile n’est pas perdu. Ouvrir l’incubateur le réserve : personne d’autre ne peut l’ouvrir ou le casser tant qu’il est utilisé, même si vous vous déconnectez.

Si vous êtes à plus de 16 blocs ou dans une autre dimension quand l’éveil se termine, un message dans le chat vous indique quel Spectrobe s’est éveillé et où se trouve l’incubateur. Avec [Jade](getting-started.md#integrations), viser l’une ou l’autre moitié affiche le fossile, la progression et la couleur prévue.

## Choisir la couleur {#color}

L’incubateur écoute les sons proches et les convertit en un signal de **0 à 16**. Seule la valeur au **dernier tick** compte.

{{DIAGRAM_COLORS}}

- Le **silence** donne la variante 0, les couleurs d’origine. Le son n’est jamais nécessaire pour le minuteur.
- Les sons du jeu à proximité (pas, portes, blocs musicaux…) donnent de brefs pics.
- Un **jukebox** qui joue à moins de 16 blocs donne un signal continu et changeant, qui dépend du morceau et de la distance.
- L’indicateur affiche le signal actuel, la variante prévue et sa source. Surveillez-le pendant le compte à rebours.

!!! tip "Utiliser votre microphone"
    Par défaut, le signal vient des sons du jeu. Dans **Échap → Spectrobes → Réglages de l’éveil**, vous pouvez passer l’entrée sur votre **microphone**, choisir le périphérique, régler sa sensibilité et le tester : parlez doucement, normalement ou fort pour chaque couleur. L’audio reste sur votre ordinateur ; seul le niveau du signal est envoyé.

Vous pouvez changer la couleur d’un Spectrobe plus tard avec [Chroma](minerals.md#chroma).

## Si ça ne fonctionne pas {#if-it-does-not-work}

| Problème | À vérifier |
| --- | --- |
| « Non alimenté » | Un signal de redstone doit atteindre l’une des deux moitiés. |
| Démarrer est grisé | Insérez un fossile ; un autre éveil est peut-être déjà en cours. |
| La barre est pleine mais rien n’arrive | Le joueur qui a lancé l’éveil doit être en ligne, et l’incubateur chargé et alimenté. |
| Le Spectrobe n’apparaît pas | Ouvrez le [Prizmod](prizmod.md) et vérifiez l’emplacement de compagnon. |
