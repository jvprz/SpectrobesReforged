# Réglages et serveurs

Les préférences personnelles ne modifient que votre propre jeu. Les réglages du monde et du serveur décident du gameplay pour tout le monde.

!!! glance "Où les trouver"
    - **En jeu** Échap → Spectrobes
    - **Liste des mods** Mods → Spectrobes Reforged → Configuration
    - **Votre fichier** `config/spectrobesreforged-client.toml`
    - **Fichier du monde** `<world>/serverconfig/spectrobesreforged-server.toml`

## Préférences personnelles

| Réglage | Par défaut | Effet |
| --- | --- | --- |
| Particules des vortex | Élevée | Densité des particules des vortex |
| Volume des effets | 100 % | Volume des effets du mod, du scanner, de l’éveil et des sons des Krawl |
| Volume du scanner | 100 % | Sons du scanner uniquement |
| Signaux du scanner | Visuel et son | Afficher les signaux, jouer les sons, ou les deux |
| Explications de fouille | Activé | Descriptions d’outils plus longues dans la table de fouille |
| Réduire les mouvements des interfaces | Désactivé | Moins de décorations animées dans la table de fouille et le Prizmod |
| Afficher les médailles près du nom du Spectrobe | Activé | Affiche les badges de médailles à côté des noms des Spectrobes |
| Entrée de l’éveil | Sons du jeu | Pilote l’incubateur avec les sons du jeu ou votre microphone, avec options de périphérique et de sensibilité |

## HUD du compagnon

Ouvrez **Échap → Spectrobes → Placer le HUD**. Faites glisser l’aperçu pour le déplacer, utilisez la molette ou − / + pour le redimensionner (50–150 %, 85 % par défaut), basculez les emplacements d’équipe entre ligne et colonne, ou réinitialisez-le. Ces réglages sont enregistrés sur votre ordinateur.

## Réglages du serveur {#server-settings}

En solo, votre monde est son propre serveur. Sur un serveur dédié, modifiez le fichier du monde et redémarrez.

| Réglage | Par défaut | Effet |
| --- | --- | --- |
| Vortex naturels | Activé | Les vortex apparaissent d’eux-mêmes. Les vortex invoqués fonctionnent toujours. |
| Intervalle de recherche | 60 s | Temps entre deux vérifications d’apparition |
| Probabilité de tentative | 0.5 | Chance qu’une vérification tente de placer un vortex |
| Pause personnelle | 5 min | Temps de calme après avoir trouvé un vortex ou terminé un raid |
| Vitesse des vortex | 3,5 blocs/s | Vitesse à laquelle les vortex poursuivent |
| Limite de vortex | 32 | Nombre maximal de vortex chargés par dimension |
| `safeRadius` | 48 | Aucun vortex à cette distance d’un point de réapparition. 0 le désactive. |
| `dayDiscoveryMultiplier` | 0.5 | Chance d’apparition le jour. 1 la rend identique à celle de la nuit. |
| `scanCooldownSeconds` | 8 | Temps de recharge du scanner, 0–60 secondes |
| `livingCompanions` | Activé | Vie des compagnons : salutations, détours et réactions |
| `fetchMinerals` | Activé | Les compagnons ramassent les minéraux proches et vous les rapportent |
| `mineralPatienceSeconds` | 30 | Temps qu’attend un compagnon avant de manger un minéral qu’il porte |

## Multijoueur

- Le serveur et tous les joueurs doivent utiliser la **même version du mod**, avec Minecraft 1.21.1, NeoForge, GeckoLib et Java 21.
- Installez **Curios** des deux côtés si vous voulez l’emplacement du Prizmod.
- Le serveur vérifie chaque action du Prizmod, échange, repas et scan, pour que les joueurs ne puissent pas agir sur les Spectrobes des autres.
- Les données des espèces et des Krawl se synchronisent à la connexion et après `/reload`.
