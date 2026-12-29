# Ajustes y servidores

Las preferencias personales solo cambian tu partida. Los ajustes del mundo y del servidor deciden el juego para todos.

!!! glance "Dónde están"
    - **En el juego** Esc → Spectrobes
    - **Lista de mods** Mods → Spectrobes Reforged → Configuración
    - **Tu archivo** `config/spectrobesreforged-client.toml`
    - **Archivo del mundo** `<world>/serverconfig/spectrobesreforged-server.toml`

## Preferencias personales

| Ajuste | Por defecto | Efecto |
| --- | --- | --- |
| Partículas de los vórtices | Alta | Densidad de partículas de los vórtices |
| Volumen de efectos | 100 % | Volumen de los efectos del mod, del escáner, del despertar y de los Krawl |
| Volumen del escáner | 100 % | Solo los sonidos del escáner |
| Avisos del escáner | Visuales y sonido | Mostrar señales, reproducir sonidos o ambos |
| Explicaciones de excavación | Activado | Descripciones más largas de las herramientas en la mesa de excavación |
| Reducir movimiento de interfaces | Desactivado | Menos decoración en movimiento en la mesa de excavación y el Prizmod |
| Medallas junto al nombre | Activado | Mostrar las medallas junto al nombre de los Spectrobes |
| Entrada del despertar | Sonidos del juego | Mover la incubadora con los sonidos del juego o con tu micrófono, con opciones de dispositivo y sensibilidad |

## HUD del compañero

Abre **Esc → Spectrobes → Colocar HUD**. Arrastra la vista previa para moverlo, usa la rueda o − / + para cambiar su tamaño (50–150 %, por defecto 100 %), elige la esquina en la que va (abajo a la izquierda por defecto; en las esquinas de abajo la cría va encima del equipo y en las de arriba, debajo) o restablécelo. Junto a la barra de objetos sube por encima de los corazones y el hambre si fuera a taparlos. Estos ajustes se guardan en tu ordenador.

## Ajustes del servidor {#server-settings}

En un jugador, tu mundo es su propio servidor. En un servidor dedicado, edita el archivo del mundo y reinicia.

| Ajuste | Por defecto | Efecto |
| --- | --- | --- |
| Vórtices naturales | Activado | Los vórtices aparecen solos. Los invocados con comandos siempre funcionan. |
| Intervalo de aparición | 60 s | Tiempo entre comprobaciones |
| Probabilidad de intento | 0,5 | Probabilidad de que una comprobación intente colocar un vórtice |
| Pausa personal | 5 min | Tiempo de calma tras encontrar un vórtice o terminar una incursión |
| Velocidad del vórtice | 3,5 bloques/s | A qué velocidad persiguen |
| Límite de vórtices | 32 | Máximo de vórtices cargados por dimensión |
| `safeRadius` | 48 | Sin vórtices a esta distancia de un punto de reaparición. 0 lo desactiva. |
| `dayDiscoveryMultiplier` | 0,5 | Probabilidad de día. 1 la deja igual que de noche. |
| `scanCooldownSeconds` | 8 | Recarga del escáner, de 0 a 60 segundos |
| `livingCompanions` | Activado | Vida de los compañeros: saludos, rodeos y reacciones |
| `fetchMinerals` | Activado | Los compañeros recogen minerales cercanos y te los traen |
| `mineralPatienceSeconds` | 30 | Cuánto espera un compañero antes de comerse un mineral que lleva |
| `vortexDimensions` | `minecraft:overworld` | Dimensiones donde los vórtices aparecen solos. Los invocados funcionan en cualquiera. |
| `vortexBiomeBlacklist` | Vacía | Ids o etiquetas (`#…`) de biomas donde los vórtices nunca aparecen solos. No afecta a los invocados. |
| `logTrades` | Activado | Una línea en el registro del servidor por cada intercambio del Prizmod completado |

### Combate {#battle-settings}

Ajustan los [combates](vortices.md#battles) contra los Krawl.

| Ajuste | Por defecto | Efecto |
| --- | --- | --- |
| `typeAdvantage` | 1,5 | Daño contra la propiedad a la que vence |
| `typeDisadvantage` | 0,67 | Daño contra la propiedad que la vence |
| `krawlPower` | 0,6 | Cuánto golpean los Krawl a los Spectrobes comparado con los jugadores |
| `spectrobePower` | 2,4 | Potencia del golpe básico de un Spectrobe |
| `restBetweenMovesTicks` | 30 | Ticks que descansa un Spectrobe del equipo tras cada movimiento (20 ticks = 1 s) |
| `abilityChargePerHit` | 12 | Carga de habilidad, sobre 100, que suma cada golpe tuyo a un Krawl |
| `abilityChargePerSpeedPoint` | 3 | Carga extra por golpe por cada punto de velocidad de carga |

## Multijugador

- El servidor y todos los jugadores deben usar **la misma versión del mod**, con Minecraft 1.21.1, NeoForge, GeckoLib y Java 21.
- Instala **Curios** en ambos lados si quieres el hueco del Prizmod.
- El servidor comprueba cada acción del Prizmod, intercambio, comida y escaneo, así que nadie puede actuar sobre los Spectrobes de otro.
- Los datos de especies y Krawl se sincronizan al entrar y tras `/reload`.
- El servidor guarda [copias del Prizmod](commands.md#prizmod-backups) automáticas de cada jugador, que los operadores pueden restaurar.
