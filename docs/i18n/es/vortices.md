# Vórtices

Por la superficie vagan vórtices Krawl negros y violetas. Si tocas uno empieza una incursión: derrota todas las oleadas para ganar minerales y XP.

!!! glance "De un vistazo"
    - **Dónde** Al aire libre en el mundo normal, nunca cerca de tu cama
    - **Persecución** Te detecta a 40 bloques, va a 3,5 bloques/s y se rinde a los 30 s
    - **Incursión** Tres Krawl por jugador, hasta 16 jugadores
    - **Recompensa** Minerales de estadísticas y XP para cada participante

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Cómo aparecen {#discovery-in-survival}

Mientras estás al aire libre, el juego comprueba cada **60 segundos**, con un **50 % de probabilidad**, si coloca un vórtice a **26–36 bloques** sobre suelo natural despejado. De noche sale más o menos uno cada 6–8 minutos. Una comprobación no garantiza un vórtice: el terreno, otros jugadores y los vórtices cercanos pueden impedirlo.

- Hace falta dificultad Fácil, Normal o Difícil y `doMobSpawning` activado.
- No mientras estás bajo tierra o bajo techo, en creativo o como espectador.
- Después de encontrar uno, o de terminar una incursión, tienes **5 minutos de calma**.
- Si llevas un minuto sin tocar nada (AFK), no te aparecen vórtices nuevos.
- Un vórtice sin usar desaparece a los 20 minutos.

## Hogar seguro y días tranquilos {#safe-home}

Hasta que los Spectrobes puedan luchar, los vórtices se mantienen lejos de donde vives:

- **Hogar seguro:** no aparece ningún vórtice a menos de **48 bloques** de tu punto de reaparición (cama o nexo de reaparición), y solo **la mitad** hasta 128 bloques. Un vórtice que te persigue se rinde mientras estés dentro de los 48 bloques.
- **Días tranquilos:** de día los vórtices aparecen **la mitad** de veces. Las noches y las tormentas mantienen la probabilidad completa.
- **Hogueras:** una hoguera encendida a **32 bloques** hace los vórtices un **75 % más raros**. Varias no se suman, y apagadas no cuentan.
- **Hogueras de almas:** una hoguera de almas encendida a **32 bloques** hace lo contrario: los vórtices salen **el triple**, de día igual que de noche, y tu pausa tras un vórtice se reduce a un tercio. Una hoguera normal y una de almas encendidas a la vez se anulan.
- **Cuevas:** bajo tierra o bajo techo nunca te aparecen vórtices, y uno que te persigue se rinde cuando llegas.

## Krawl según el bioma {#krawl-by-biome}

El bioma donde aparece un vórtice decide su propiedad. Cada oleada es de una familia de Krawl elegida al azar, y su jefe es de esa propiedad.

| Clima | Jefe | Ejemplos |
| --- | --- | --- |
| Cálido | Corona · Blovant, Swar, Swarmec | Desierto, sabana, badlands, junglas |
| Templado | Aurora · Viblova, Petrova, Swatrap, Bagrax, Cacswar | Llanuras, bosques, pantanos |
| Frío | Flash · Blova, Pildova, Plasova, Moldova, Swar Flash, Swatrap Flash, Swatwig | Biomas nevados, taigas, picos helados |

Los biomas que no están en las listas de biomas con fósiles usan su temperatura: **1,0 o más → Corona**, **menos de 0,2 → Flash** y si no, Aurora. Esto incluye biomas de otros mods.

{{BIOMES}}

## La persecución

Un vórtice te sigue a unos **3,5 bloques por segundo**: corriendo lo dejas atrás. Te avisa cuando aparece y cuando empieza a perseguirte. Sube escalones de un bloque, losas y escaleras, pero los muros altos, el agua y los acantilados pueden frenarlo. Si te alejas más de **48 bloques** te pierde, y tras **30 segundos** persiguiéndote se rinde y se disipa. Las flechas rebotan en un vórtice inactivo.

## Incursiones {#encounter-rules}

Al tocar un vórtice empieza una incursión con una barra que muestra los Krawl que quedan.

- Todo jugador vivo a menos de **32 bloques** se une y añade **tres Krawl**, hasta 16 jugadores y 48 Krawl.
- Los Krawl salen a **5–6 bloques** en una nube de gas del vórtice y no atacan durante **3 segundos**, para que te prepares.
- Derrota **todos los Krawl de todas las oleadas** para ganar. Los Krawl no sueltan nada por sí solos; las recompensas se reparten al final.
- Si estás solo y mueres, la incursión acaba sin recompensas. En grupo sigue mientras quede alguien vivo, pero tu penalización por morir se mantiene.
- Tu cría espera guardada y a salvo durante la incursión y vuelve al terminar.
- Durante la incursión, arriba en la pantalla aparece un panel morado por cada Krawl que queda en pie, con su vida y su elemento; el líder de cada oleada lleva el nombre en dorado. Con más de seis Krawl, la fila pasa a casillas pequeñas y un «+N» cuenta los que no caben.
- Mientras participas, el cielo se vuelve negro y morado y una niebla morada te rodea. Los jugadores que no están en la incursión no lo ven.
- Con otros jugadores, el HUD muestra los Spectrobes que tienen fuera tus aliados de la incursión, con una barra de vida.
- Si ningún jugador de la incursión sigue cerca durante **20 segundos**, o dura **10 minutos**, la incursión se cancela, también si te vas lejos.
- Tu equipo no se recupera solo. Usa un **pod de curación** (hierro, cristal, cobre y una rodaja de sandía reluciente): súbete 1 segundo llevando el Prizmod y con algún Spectrobe del equipo herido, y en 3 segundos cura a todo el equipo y revive a los debilitados.

{{HEALING_POD_RECIPE}}

- Los **sueros** curan a un Spectrobe: el básico 50 PS, el deluxe 150, el super 250 y el total toda su salud. El suero revivir cura y revive a todo el equipo. Haz clic derecho para usarlo en el Spectrobe que tienes fuera, o usa **Curar** en el Prizmod. Cerca de Krawl hay que esperar 5 segundos entre sueros. Se apilan hasta 16.

{{SERUM_RECIPES}}

| Jugadores | Minerales C cada uno | Minerales B cada uno | XP cada uno |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Los minerales son Power, Defense o Health al azar. Cada muerte te quita los minerales B, un mineral C (siempre te queda al menos uno) y divide tu XP. Una incursión sin muertes puede dar además comida A o A+ o una semilla (10 %). Los jugadores desconectados al final reciben su recompensa la próxima vez que entren.

## Combates {#battles}

Tu Spectrobe pelea solo, pero descansa tras cada movimiento, así que no puede ganar una incursión sin ti: tienes que luchar a su lado.

- **Jefe** 35 % más grande, 75 % más vida, 25 % más daño y Defensa, y cuesta más empujarlo
- **Daño** Un golpe hace la potencia del movimiento × el Ataque del atacante ÷ la Defensa del objetivo × la tabla de propiedades, con una variación de hasta el 10 %. Funciona en los dos sentidos, entre tu Spectrobe y los Krawl.
- **Vida** En el mundo, un Spectrobe tiene de vida una quinta parte de sus PV. El daño que recibe se guarda en el Prizmod.
- **Tus armas** Las armas de Minecraft son neutras: hacen su daño normal y no tienen en cuenta las propiedades.
- **Carga** Cada golpe que das a un Krawl con un Spectrobe fuera llena su carga, más cuanto mayor sea su velocidad de carga. Con la carga llena, pulsa **R** para lanzar su habilidad contra el Krawl al que miras. El HUD muestra la carga.

| Atacante | Fuerte contra (×1,5) | Débil contra (×0,67) |
| --- | --- | --- |
| Corona | Aurora | Flash |
| Aurora | Flash | Corona |
| Flash | Corona | Aurora |

La misma propiedad hace daño normal. Un golpe fuerte suelta chispas brillantes y uno débil, una nube de humo.

## Prueba rápida {#quick-test}

En terreno abierto y con dificultad Fácil, Normal o Difícil, ejecuta esto y cambia a Supervivencia:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Los dueños de servidores pueden cambiar la aparición, la velocidad, el radio seguro y la frecuencia diurna en los [ajustes del servidor](settings.md#server-settings).
