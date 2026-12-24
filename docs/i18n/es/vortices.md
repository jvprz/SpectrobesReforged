# Vórtices

Por la superficie vagan vórtices Krawl negros y violetas. Si tocas uno empieza una incursión: derrota todas las oleadas para ganar minerales y XP.

!!! glance "De un vistazo"
    - **Dónde** Al aire libre en el mundo normal, nunca cerca de tu cama
    - **Persecución** Te detecta a 64 bloques y se mueve a 5 bloques/s
    - **Incursión** Tres Krawl por jugador, hasta 16 jugadores
    - **Recompensa** Minerales de estadísticas y XP para cada participante

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Cómo aparecen {#discovery-in-survival}

Mientras estás al aire libre, el juego comprueba cada **20 segundos**, con un **50 % de probabilidad**, si coloca un vórtice a **32–48 bloques** en terreno natural despejado. Una comprobación no garantiza un vórtice: el terreno, otros jugadores y los vórtices cercanos pueden impedirlo.

- Hace falta dificultad Fácil, Normal o Difícil y `doMobSpawning` activado.
- No aparecen si estás bajo tierra, en Creativo o como espectador.
- Tras encontrar uno o terminar una incursión tienes **60 segundos de calma**.
- Un vórtice sin usar desaparece a los 20 minutos.

## Hogar seguro y días tranquilos {#safe-home}

Hasta que los Spectrobes puedan luchar, los vórtices se mantienen lejos de donde vives:

- **Hogar seguro:** no aparece ningún vórtice a menos de **48 bloques** de tu punto de reaparición (cama o nexo de reaparición), y un vórtice que te persigue se rinde mientras estés dentro de esa zona.
- **Días tranquilos:** de día los vórtices aparecen **la mitad** de veces. Las noches y las tormentas mantienen la probabilidad completa.

## Krawl según el bioma {#krawl-by-biome}

El bioma donde aparece un vórtice decide qué Krawl lleva, en todas sus oleadas.

| Clima | Krawl | Ejemplos |
| --- | --- | --- |
| Cálido | Blovant · Corona | Desierto, sabana, badlands, junglas |
| Templado | Viblova · Aurora | Llanuras, bosques, pantanos |
| Frío | Blova · Flash | Biomas nevados, taigas, picos helados |

Los biomas que no están en las listas de biomas con fósiles usan su temperatura: **1,0 o más → Corona**, **menos de 0,2 → Flash** y si no, Aurora. Esto incluye biomas de otros mods.

{{BIOMES}}

## La persecución

Un vórtice te sigue a unos **5 bloques por segundo**: andando no escapas, esprintando sí. Sube escalones de un bloque, losas y escaleras, pero los muros altos, el agua y los acantilados pueden pararlo. Te sigue hasta **80 bloques** si no hay nadie más cerca. Las flechas rebotan en un vórtice inactivo.

## Incursiones {#encounter-rules}

Al tocar un vórtice empieza una incursión con una barra que muestra los Krawl que quedan.

- Todo jugador vivo a menos de **32 bloques** se une y añade **tres Krawl**, hasta 16 jugadores y 48 Krawl.
- Derrota **todos los Krawl de todas las oleadas** para ganar. Los Krawl no sueltan nada por sí solos; las recompensas se reparten al final.
- Si estás solo y mueres, la incursión acaba sin recompensas. En grupo sigue mientras quede alguien vivo, pero tu penalización por morir se mantiene.
- Tu cría espera guardada y a salvo durante la incursión y vuelve al terminar.

| Jugadores | Minerales C cada uno | Minerales B cada uno | XP cada uno |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Los minerales son Power, Defense o Health al azar. Cada muerte te quita los minerales B, un mineral C (siempre te queda al menos uno) y divide tu XP. Una incursión sin muertes puede dar además comida A o A+, una semilla (10 %) o un Evolve M (1 %). Los jugadores desconectados al final reciben su recompensa la próxima vez que entren.

## Prueba rápida {#quick-test}

En terreno abierto y con dificultad Fácil, Normal o Difícil, ejecuta esto y cambia a Supervivencia:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Los dueños de servidores pueden cambiar la aparición, la velocidad, el radio seguro y la frecuencia diurna en los [ajustes del servidor](settings.md#server-settings).
