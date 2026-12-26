# Dépannage

Des réponses rapides aux problèmes les plus courants. Si le vôtre n’y figure pas, [signalez-le](#report-an-issue).

## Le jeu ne démarre pas

Vérifiez Minecraft **1.21.1**, un **NeoForge** récent, **Java 21** et la version **NeoForge 1.21.1** de **GeckoLib**. Retirez les versions en double du mod, et essayez une instance propre avant d’accuser un autre mod.

## Je ne peux pas rejoindre un serveur

Le serveur et votre jeu doivent utiliser exactement la même version de Spectrobes Reforged.

## L’incubateur n’est pas alimenté

Il a besoin d’un signal de redstone sur l’une des deux moitiés, pas de combustible ni de câbles d’énergie. Les deux moitiés doivent être intactes et la zone chargée. Voir [Éveiller](awakening.md#if-it-does-not-work).

## Mon compagnon a disparu

!!! steps ""
    1. Ouvrez le Prizmod et vérifiez qu’un Enfant se trouve dans l’emplacement de compagnon.
    2. Attendez quelques secondes : un compagnon disparu est ramené automatiquement.
    3. Rangez-le dans la réserve puis remettez-le pour l’actualiser.

N’utilisez pas `/spectrobes give` pour le récupérer : cela crée une nouvelle entrée.

## Le scanner ne fait rien

Vérifiez que **R** est attribuée à **Scanner** et pas à un autre mod, que votre compagnon est sorti et que vous êtes près de lui. Il est peut-être aussi encore en recharge : le HUD indique les secondes restantes. Voir [scanner](fossils.md#scanning).

## Un minéral n’a aucun effet

Il doit être utilisé sur votre propre compagnon. Ses statistiques sont peut-être déjà au maximum de l’espèce, ou le niveau déjà atteint. Le diamant n’a pas encore d’effet.

## « Prêt à évoluer » mais rien ne se passe

L’évolution n’est pas encore jouable. La progression affichée compare seulement les minéraux, le niveau et les combats aux conditions futures.

## Signaler un problème {#report-an-issue}

Publiez dans **#bug-reports** sur [Discord](https://discord.gg/zCSxWk4CtJ) ou ouvrez une [issue GitHub](https://github.com/jvprz/SpectrobesReforged/issues) avec :

- Les versions du mod, de Minecraft, de NeoForge et de GeckoLib.
- Solo ou serveur, et les autres mods ou datapacks utilisés.
- Les étapes exactes, ce que vous attendiez et ce qui s’est passé.
- Des captures d’écran et la partie utile de `latest.log` ou du rapport de plantage.

!!! warning "Avant de partager un log"
    Retirez les informations personnelles, les adresses de serveur, les tokens et les URL de webhook.
