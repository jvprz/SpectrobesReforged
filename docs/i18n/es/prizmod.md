# Prizmod y compañeros

Usa cualquier Prizmod con clic derecho para abrir tu colección. Todos los colores comparten los mismos datos.

Abre **Mods → Spectrobes Reforged → Configurar** para tus preferencias. Reasigna **R** (escanear) y **G** (abrir Prizmod) en **Opciones → Controles → Asignación de teclas**. G funciona con el Prizmod equipado o con uno que lleves en el inventario o la mano secundaria; no da acceso sin tener el objeto. Los atajos no se activan al escribir en el chat ni dentro de otra pantalla.


## Equipa el Prizmod

**Integración opcional:** [Curios API 9.5.1+1.21.1 para NeoForge](https://modrinth.com/mod/curios/version/yohfFbgD) añade la ranura extra. **Sin Curios**, lleva el Prizmod en el inventario o la mano secundaria y ábrelo con **G** o clic derecho, como antes. Para usar la ranura en multijugador, instala Curios en servidor y clientes. Antes de desinstalar Curios, pasa el objeto equipado al inventario normal.

Abre el inventario y pulsa el **botón de equipo de Curios**. Coloca cualquiera de los dieciséis colores en la ranura **Prizmod**, cierra el inventario y pulsa **G**. No ocupa una casilla normal ni una ranura de armadura. También se mantiene el uso desde el inventario, la mano secundaria y el clic derecho.

Curios también usa G por defecto. Si ambas acciones comparten tecla, G abre el equipo cuando no tienes Prizmod y la colección cuando lo llevas o lo tienes equipado. El botón del inventario siempre permite abrir el equipo; ambas teclas se pueden reasignar.

Curios guarda el equipo. Al morir se respetan sus ajustes del servidor y, por defecto, `keepInventory`. La colección pertenece al jugador, no al objeto: desequiparlo o perderlo no borra los Spectrobes. El accesorio no concede puntos de armadura.

## Colección y controles

El almacén muestra **16 entradas por página**, con botones para avanzar y retroceder. Puedes buscar por nombre, filtrar por elemento o corona y ordenar por nombre o nivel. Haz clic en una ficha para seleccionarla. Los filtros no reordenan los datos guardados.

La ficha muestra fase, elemento, vida, ataque, defensa, nivel, XP, bonus de calidad, minerales y victorias. Usa **Compañero**, **Guardar**, **Equipo** o **Alimentar**. Al alimentar aparecen los minerales de tu inventario: cada clic entrega una unidad en Supervivencia.

El compañero admite un Child vivo. Los seis huecos del equipo aceptan Adult/Evolved; las especies disponibles actualmente son infantiles. Los intercambios validan ambos destinos antes de mover las entradas. La evolución aún no está disponible.

## Índice de especies {#species-index}

> **Llegará en la 0.9.0-beta:** lo siguiente ya está hecho, pero aún no está en CurseForge (la descarga actual es la 0.7.0-beta). Mira todas las [próximas novedades](upcoming.md).

Pulsa **Índice** en la parte superior del Prizmod para ver todas las especies por orden de número. Las que has tenido muestran su retrato, su nombre y las tres variantes de color, rellenas según los colores que hayas visto. Las que aún no has descubierto aparecen como una silueta llamada **???**. La cabecera cuenta las especies y los colores descubiertos.

El índice es un historial: si intercambias un Spectrobe, su entrada se conserva. Despertar, recibir un intercambio y cambiar un color con Chroma registran entradas nuevas. Los mundos existentes rellenan el índice con los Spectrobes que ya tienes la primera vez que se actualiza el Prizmod.

## Calidad y entrenamiento

La integridad del fósil concede **+1% con 70–84, +2% con 85–94 y +3% con 95–100**, redondeando hacia abajo cada estadística base. Una excavación perfecta añade una corona dorada permanente detrás del nombre del fósil y del Spectrobe despierto. Corona y calidad se guardan por separado; las entradas antiguas sin calidad conservan sus estadísticas.

Los elementales C/B/A/A+/S aportan **10/20/40/60/100% base de un nivel** con afinidad coincidente y la mitad con otra afinidad, antes de aplicar la curva por nivel. Power/Defense/Health solo entrenan estadísticas y ya no dan XP. Los minerales mixtos y especiales anteriores conservan sus efectos.

La eficacia de XP de los minerales disminuye gradualmente entre estos puntos: **nivel 1 → 100%, 25 → 80%, 50 → 60%, 75 → 45%, 100 → 35%** del porcentaje base. Por ejemplo, un mineral base del 10% aporta aproximadamente un 6% a nivel 50 (redondeado hacia arriba a XP entera). Si cruza de nivel, la parte restante usa la eficacia del nuevo nivel. Solo se reduce la XP del mineral: sus efectos en estadísticas y el contador de un mineral ingerido no cambian. La XP de combate tampoco cambia. El nivel 100 sigue siendo el máximo y no admite más XP.

Los Child obtienen XP mediante alimentación. Al completar una incursión, cada Adult/Evolved vivo del equipo de cada participante recibe una victoria y hasta 60 XP, reducidos si ese jugador murió. Los Child no reciben XP de batalla. Estos contadores preparan la futura evolución sin activarla.

## Compañeros y guardado

Selecciona un Child vivo y pulsa Compañero. Te sigue y ayuda a escanear. Durante los [encuentros de vórtice](vortices.md) permanece guardado y después regresa. Daños, entrenamiento y colección se conservan. Las entradas sin vida no aparecen. Cambiar de compañero actualiza su entidad. Haz una copia del mundo antes de actualizar.

La entrada seleccionada muestra su modelo 3D animado y su color real junto a las estadísticas. Las tarjetas de la colección conservan sus iconos.

## Referencia de evolución: Beyond the Portals

| Spectrobe | Minerales |
| --- | --- |
| Komainu | 5 |
| Inkana | 4 |
| Vilar | 7 |
| Segu | 4 |
| Spiko | 3 |
| Shakin | 4 |

Solo referencia; la evolución sigue sin estar disponible.


## Crafteo y colores

{{PRIZMOD_RECIPE}}

{{DYE_RECIPES}}

{{ITEM_CREDITS}}


Los compañeros Child no reciben daño de combate ni ambiental: flechas, fuego, lava, caídas, asfixia y ahogamiento incluidos. También se protegen sus PS guardados. Abrir el Prizmod recupera los Child heridos o a cero PS de partidas anteriores, conservando estadísticas, entrenamiento y medallas. Las formas Adult/Evolved mantienen sus reglas de daño. Los Child siguen guardándose durante las incursiones.


## HUD del compañero y equipo

Al equipar un Child aparece un panel compacto del Prizmod arriba a la izquierda, con retrato, medallas, nivel y progreso de XP. Debajo hay seis casillas numeradas para el equipo: los Adult/Evolved asignados muestran retrato y barra de PS. Los huecos vacíos no activan evolución ni combate. La tecla indicada para abrir el Prizmod respeta tus controles. El panel se oculta con F1, depuración, menús o modo espectador, y cuando no hay compañero ni equipo asignados.


## Últimas compilaciones de prueba

Las medallas tienen huecos propios junto a la vista 3D. Pasa el cursor sobre cada icono para ver cómo se obtuvo. En la colección ya no se superponen al retrato.

### Minerales y hallazgos — prueba experimental 14

Los elementales C/B/A/A+/S aportan **10/20/40/60/100% base de un nivel** con afinidad coincidente y la mitad con otra afinidad, antes de aplicar la curva por nivel. Power/Defense/Health solo entrenan estadísticas y ya no dan XP. Los minerales mixtos y especiales anteriores conservan sus efectos.

Semillas: ATQ +1, DEF +1 y PS +10. Límite compartido acumulable de una semilla por nivel, máximo 100, respetando los máximos de la especie; no dan XP. Evolve M completa minerales ingeridos; L alcanza el nivel requerido; B completa el número de combates. Si el requisito no existe o ya está cumplido, no se consume. Los Child actuales solo tienen requisito de minerales: L/B quedan listos para futuras definiciones. Ninguno inicia la evolución.

## Intercambios entre jugadores {#trading}

> **Llegará en la 0.9.0-beta:** lo siguiente ya está hecho, pero aún no está en CurseForge (la descarga actual es la 0.7.0-beta). Mira todas las [próximas novedades](upcoming.md).

Acercaos a 8 bloques o menos con vuestros Prizmods. Desde **Intercambiar**, elige a un jugador cercano para enviar una solicitud. Esa persona abre su Prizmod, pulsa **Intercambiar** y acepta. Las solicitudes caducan a los 30 segundos.

Cada jugador elige un ejemplar de su almacén. El compañero activo y el equipo deben guardarse primero si se quieren intercambiar. Ambos revisan especie, variante, nivel, estadísticas, calidad y procedencia, marcan **Preparado** y después pulsan **Confirmar intercambio**. Cambiar una oferta borra las dos preparaciones y confirmaciones. Los ejemplares solo cambian de colección cuando ambos confirman.

Cerrar el Prizmod, alejarse, morir, desconectarse o perder el acceso al dispositivo cancela el intercambio sin entregar nada. Una sesión aceptada caduca tras dos minutos sin acciones. Los nuevos despertares guardan **Despertado por** con el nombre y la identidad original del jugador; se conserva al entrenar e intercambiar. Los ejemplares anteriores sin ese dato muestran origen desconocido al intercambiarse.

Cuando ambos confirman, se cierra el Prizmod para mostrar dos estelas de energía que viajan entre los jugadores con las partículas de transferencia de la incubadora. Los observadores cercanos también ven el efecto. La animación es visual: los ejemplares ya están entregados antes de empezar.

Durante la selección de un ejemplar, **Volver a las ofertas** o **Esc** regresa a la revisión sin cancelar el intercambio ni modificar lo que ya habías ofrecido. Elegir un ejemplar también regresa a las ofertas. **Cancelar intercambio** es una acción separada.

## Saludos entre child {#child-greetings}

> **Llegará en la 0.9.0-beta:** lo siguiente ya está hecho, pero aún no está en CurseForge (la descarga actual es la 0.7.0-beta). Mira todas las [próximas novedades](upcoming.md).

Con el comportamiento vivo activado, dos child que estén libres y cerca de sus dueños pueden acercarse despacio y mirarse durante un máximo de tres segundos. Utilizan las animaciones de interés y alegría disponibles, con unas pocas partículas y sin sonidos de saludo. También funciona entre compañeros de jugadores distintos.

Cada child espera entre 30 y 50 segundos antes de otro encuentro. El saludo se interrumpe si cualquiera escanea, lleva un mineral, está comiendo, ve un mineral ofrecido o necesita seguir a su dueño. No modifica estadísticas ni consume objetos; el acercamiento utiliza rutas seguras.
