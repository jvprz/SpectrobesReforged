# Próximas novedades

> **Todavía no publicado.** Todo lo de esta página está terminado en desarrollo, pero **no está en la versión de CurseForge (0.7.0-beta)**. Llegará con la **0.9.0-beta**, el último gran paso antes de la 1.0, y algún detalle aún puede cambiar. Las secciones de la wiki que describen estas novedades llevan el aviso **Llegará en la 0.9.0-beta**.

## Jugar en compañía {#multiplayer}

### Intercambio de Spectrobes {#trading}

Dos jugadores a menos de 8 bloques pueden intercambiar Spectrobes desde sus Prizmod. Elige **Intercambiar**, escoge a un jugador cercano y envía la solicitud; la otra persona responde desde su propio Prizmod. Cada uno ofrece un Spectrobe del almacén y revisa la especie, variante, nivel, estadísticas, calidad y origen del otro. Ambos pulsan **Preparado** y después **Confirmar intercambio**. Cambiar una oferta borra las confirmaciones.

Alejarse, cerrar el Prizmod, morir o desconectarse cancela el intercambio sin que nadie pierda nada. Al completarse, dos estelas de energía viajan entre los jugadores. Los nuevos despertares guardan quién los despertó y ese origen viaja con el Spectrobe. [Guía completa de intercambios](prizmod.md#trading).

### Mesas de excavación protegidas {#excavation-tables}

La primera persona que abre una mesa de excavación la reserva. Si hay más jugadores conectados, elige **Privada** o **Compartir (+3)** antes de trabajar: compartir deja ayudar a hasta tres jugadores más a menos de 8 bloques. Cada pieza pertenece a quien la depositó; solo esa persona puede retirarla, extraer el resultado y recogerlo, incluso tras reiniciar. Ni las tolvas ni romper la mesa permiten saltárselo.

El reconocimiento compartido también es más justo: solo progresan quienes trabajaron de verdad en la pieza y están cerca al extraerla. Quien la depositó recibe la experiencia normal y los ayudantes, la mitad. [Excavación cooperativa](getting-started.md#cooperative-excavation).

### Incubadoras reservadas {#incubators}

Abrir una incubadora la reserva. Otro jugador no puede abrirla ni romperla mientras está en uso, y las tolvas ya no pueden meter ni sacar objetos de incubadoras ni de mesas de excavación.

### Logros multijugador {#advancements}

Una rama nueva, **Mejor en compañía**, aparece cuando hay dos jugadores conectados a la vez, en LAN o en servidor, y queda desbloqueada para ese mundo. Tiene cinco objetivos: excavar juntos, recuperar juntos un fósil con medalla perfecta, completar un intercambio, ganar una incursión de vórtice con dos o más jugadores y conseguirlos todos. [Lista de logros](advancements.md#multiplayer-branch).

## Tus compañeros {#companions}

### Índice de especies {#species-index}

Un botón **Índice** nuevo en el Prizmod lista todas las especies por número. Las que has tenido muestran su retrato y sus tres colores, que se rellenan según los encuentras; el resto aparece como siluetas **???**. Intercambiar un Spectrobe conserva su entrada, y los mundos existentes rellenan el índice con los Spectrobes que ya tienes. [Índice de especies](prizmod.md#species-index).

### Nueve especies más con diseño propio {#designs}

**Quince especies** tienen ya su propio modelo, textura y animaciones, frente a las seis anteriores: Komainu, Spiko, Vilar, Segu, Inkana, Shakin, Zoza, Nagu, Dongor, Aoi, Bartor, Tenkro, Kubaku, Grilda y Masetto. Míralas en la [lista de Spectrobes](spectrobes.md) y en la [galería de diseños](gallery.md).

### Child con más vida {#child-life}

Con el comportamiento de compañero vivo activado, dos child tranquilos cerca de sus dueños pueden acercarse y saludarse unos segundos, y después esperan 30–50 segundos antes de otro encuentro. También dan pequeños rodeos seguros mientras te siguen. Nada de esto cambia estadísticas ni interrumpe el escaneo, la alimentación o el seguimiento. Cada especie tiene ahora su propio temperamento, velocidad de reacción, grito y forma de cargar minerales. [Saludos entre child](prizmod.md#child-greetings).

## Exploración {#exploration}

### Recarga del escáner {#scanner}

Tras escanear, el escáner se recarga durante **8 segundos**. El tiempo es personal: cambiar de child o de dimensión no lo reinicia. El HUD muestra **Escáner [tecla]** cuando está listo, los segundos que faltan mientras recarga y **Ocupado** cuando tu compañero no puede escanear, por ejemplo si lleva un mineral. Quien administre el servidor puede ajustarlo de 0 a 60 segundos con `scanCooldownSeconds`. Los anillos del escaneo además se ven más suaves y cuestan menos de dibujar.

### Hogar seguro y días más tranquilos {#vortices}

Mientras los Spectrobes no puedan luchar, los vórtices Krawl se mantienen lejos de donde vives: no aparece ningún vórtice natural a menos de **48 bloques** de tu cama o ancla de reaparición, y un vórtice deja de perseguirte mientras estés dentro de esa zona. De día se encuentran vórtices la mitad de veces; de noche y con tormenta, igual que antes. Ambas cosas se ajustan con `safeRadius` y `dayDiscoveryMultiplier`. [Hogar seguro](vortices.md#safe-home).

### Las menas de minerales se pican como la piedra {#ores}

Las menas de minerales tardan ahora lo mismo en picarse que la roca que las rodea: las de piedra como la piedra y las de pizarra profunda como la pizarra profunda. Sus partículas y colores no cambian.

## Mods opcionales {#integrations}

- **JEI:** páginas con lo que puede revelar cada pieza en bruto en la mesa de excavación, la especie que despierta cada fósil y cómo usar minerales y Prizmod.
- **Jade:** al mirar una incubadora ves el fósil, el progreso del despertar, la señal y el color; al mirar un Spectrobe ves su etapa, elemento y dueño, y su nivel y PS si el dueño está conectado.

Ambos son opcionales; Spectrobes Reforged funciona igual sin ellos. [Detalles de las integraciones](getting-started.md#integrations).

## Rendimiento y correcciones {#fixes}

- Las mesas de excavación y el Prizmod envían solo lo que cambia en lugar de todo el estado, lo que alivia los servidores con mucha actividad.
- Dibujado más ligero de compañeros, Krawl, HUD y anillos de escaneo.
- Los Krawl conservan su especie, tamaño y vida al recargar un mundo.
- Los vórtices que quedaban huérfanos de un encuentro descargado se eliminan solos.
- Menos mensajes repetidos de solicitudes de intercambio y límites más estrictos a las peticiones de alimentar repetidas.
- El aldeano excavador tiene un aspecto renovado.
- Esta wiki estrena diseño.

## Antes de actualizar {#updating}

Tus mundos y Spectrobes se conservan. Como cambia el protocolo de red, **el servidor y todos los jugadores deben usar la misma versión nueva**: un cliente actualizado no puede entrar en un servidor antiguo, ni al revés.
