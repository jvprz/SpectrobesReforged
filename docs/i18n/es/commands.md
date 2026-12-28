# Comandos

Todo está bajo `/spectrobes`. `info` lo puede usar cualquier jugador; el resto necesita permisos de operador o trucos activados. Ejecútalos como jugador; solo `raid` y `prizmod` funcionan también desde la consola del servidor.

## Informe del compañero

```text
/spectrobes info
```

Muestra tu compañero (especie, color, nivel, estadísticas e id), el tamaño de tu equipo y las versiones del mod, Minecraft y NeoForge. **Pulsa la primera línea para copiarlo** y pégalo en un reporte de errores.

## Dar un Spectrobe

```text
/spectrobes give <species> [color]
```

Añade a tu **almacén** una entrada de nivel 1 con estadísticas base. El color es 0, 1 o 2 (por defecto 0). Muévela al hueco del compañero en el Prizmod para usarla. Queda registrada en el índice del Prizmod, así que cuenta para los logros de colección.

```text
/spectrobes give komainu
/spectrobes give segu 2
```

## Curar a los Spectrobes equipados

```text
/spectrobes heal
```

Recupera toda la vida del hueco del compañero y de los seis huecos del equipo. No afecta al almacén.

## Encontrar ruinas y cráteres

```text
/spectrobes locate ruins
/spectrobes locate crater
```

Muestra las ruinas antiguas o el cráter de meteorito más cercanos en unos 1600 bloques. Pulsa las coordenadas para rellenar un comando de teletransporte. `/locate` no los encuentra porque no son estructuras. Si ese terreno aún no se ha generado, el resultado es una predicción: el lugar solo aparece si el suelo allí es lo bastante llano y seco.

## Vórtices

```text
/spectrobes vortex spawn [blovant|viblova|blova]
/spectrobes vortex clear [radius]
```

`spawn` crea un vórtice seis bloques delante de ti; añade `blovant` (Corona), `viblova` (Aurora) o `blova` (Flash) para elegir su Krawl, o usará el del bioma. `clear` elimina todos los vórtices en 64 bloques, o en el radio que indiques; si había una incursión en curso, se cancela.

`/givespectrobe` y `/spectrobehealth` siguen funcionando como atajos.

## Incursiones {#raids}

```text
/spectrobes raid list
/spectrobes raid cancel <player>
```

`list` muestra cada incursión activa con su dimensión, la posición del vórtice, los jugadores, los Krawl que quedan y el tiempo transcurrido. `cancel` cancela la incursión en la que está ese jugador; nadie recibe recompensas.

## Copias del Prizmod {#prizmod-backups}

```text
/spectrobes prizmod <player> show
/spectrobes prizmod <player> backups
/spectrobes prizmod <player> restore <file>
```

- `show` muestra el equipo del jugador con nivel y vida, su cría y cuántos tiene de cada especie.
- `backups` lista sus copias guardadas, de la más reciente a la más antigua. Pulsa una para rellenar el comando de restauración.
- `restore` sustituye su colección por esa copia. Necesita nivel de permiso 3 y se rechaza durante una incursión o un intercambio. Antes se guarda la colección actual como copia nueva, así que una restauración se puede deshacer.

El jugador debe estar conectado. El servidor guarda una copia del Prizmod de cada jugador al entrar, al salir y cada 30 minutos de juego, solo si ha cambiado. Se conservan las cinco más recientes por jugador en `<world>/spectrobesreforged/prizmod_backups/<uuid>/`.

## Comandos de Minecraft útiles

```text
/give @s spectrobesreforged:white_prizmod
/give @s spectrobesreforged:incubator
/give @s spectrobesreforged:excavation_table
/give @s spectrobesreforged:komainu_fossil
/place feature spectrobesreforged:ancient_ruins
/place feature spectrobesreforged:meteor_crater
```

`/place feature` construye el lugar donde estás: úsalo en terreno llano y seco de un bioma con fósiles.
