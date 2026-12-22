# Primeros pasos

Necesitas **Minecraft 1.21.1**, **NeoForge 21.1.219 o posterior**, **GeckoLib 4.8.3 o posterior para NeoForge 1.21.1** y **Java 21**.

Descarga el mod desde [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged). Coloca el JAR y GeckoLib en la carpeta `mods` de tu instancia NeoForge. Mantén una sola versión del mod y realiza una copia del mundo.

## Integraciones opcionales {#integrations}

> **Llegará en la 0.9.0-beta:** lo siguiente ya está hecho, pero aún no está en CurseForge (la descarga actual es la 0.7.0-beta). Mira todas las [próximas novedades](upcoming.md).

Spectrobes Reforged funciona por sí solo; estos mods añaden ayuda extra si están instalados:

- **JEI** (Just Enough Items, 19.39 o una 19.x compatible con tu NeoForge): la página **Excavación** muestra qué puede revelar cada espécimen en bruto y la página **Despertar** muestra la especie de cada fósil. Los minerales y los Prizmod tienen páginas de información sobre cómo usarlos.
- **Jade:** al mirar una incubadora ves el fósil que contiene, el progreso del despertar, la señal captada y el color que daría. Al mirar un Spectrobe ves su etapa, su elemento y su dueño, y además su nivel y sus PS si el dueño está conectado. Instala Jade también en el servidor para ver los datos del servidor.

## Fabrica tu equipo {#craft-your-equipment}

### Prizmod blanco {#white-prizmod}

{{PRIZMOD_RECIPE}}

Produce un Prizmod blanco. Combínalo con un tinte para cambiarlo a cualquiera de los 16 colores: la colección pertenece al jugador y se conserva.

### Incubadora {#incubator}

{{INCUBATOR_RECIPE}}

Produce una incubadora; necesita señal de redstone para funcionar.

Colócala con dos espacios horizontales libres, introduce un fósil de Komainu y pulsa iniciar. El proceso dura unos 10 segundos con alimentación. Abre el Prizmod para comprobar la entrada. La tecla de escaneo predeterminada es **R**; puedes cambiarla en los controles. Las recetas existen desde 0.6.0-beta.1. El mod sigue el idioma de Minecraft.

## Prueba de excavación {#excavation}

**0.6.2-beta.3**

Introduce un fósil en bruto o un mineral C/B/A/A+ en bruto. Haz tres clics para abrir la superficie y retira la cubierta ambiental con la herramienta adecuada. Mantén y arrastra para excavar; limpia sedimento fino y restos con el soplador. Extrae desde el **90%**. **R** activa el escáner y Los diez útiles de Beyond the Portals aparecen como iconos alrededor de la excavación central. **I** alterna entre excavación e inventario. Reparador, Giga y explosivo actúan una vez por clic; el explosivo exige otro clic de confirmación. Pasa el ratón por los botones para consultar sus funciones.

La recuperación manual concede una habilidad de excavación propia y registra el tipo exacto en tu catálogo. Giga exige haber recuperado antes ese tipo y no concede experiencia ni corona. La habilidad se conserva al morir. Las cuatro reparaciones pertenecen a la pieza incluso si la cambias de mesa. Tiempo, cubierta, capas, tensión, calor, gas y progreso viajan con la pieza. La corona exige **100%, sin daño y en 60 segundos activos**; se conserva al despertar, pero aún no permite evolución adulta.

{{EXCAVATION_RECIPE}}



| Herramienta | Función |
| --- | --- |
| {{TOOL_DRILL}} | Retira roca de forma equilibrada. Mueve el cursor; suelta o sopla para bajar la tensión. |
| {{TOOL_BLOWER}} | Limpia arena, la capa fina, restos y gas sin dañar. También enfría la zona. |
| {{TOOL_RECOVERY}} | Repara 10 de integridad, hasta cuatro usos por pieza. No recupera una corona perdida por daño. |
| {{TOOL_PITON}} | Rompe dos capas de roca en una zona amplia. Evita el objeto descubierto. |
| {{TOOL_FIRE}} | Derrite la capa de hielo. Vigila el calor y enfría con el soplador. |
| {{TOOL_WATER}} | Retira la capa de lava y enfría la zona de trabajo. |
| {{TOOL_VACUUM}} | Retira agua y barro, residuos turbios y gas. |
| {{TOOL_BLOWER_S}} | Limpia polvo, gas, sedimento fino y arena de toda la superficie. |
| {{TOOL_GIGA}} | Descubre automáticamente un tipo que ya hayas excavado a mano. Sin experiencia ni corona. |
| {{TOOL_BLAST}} | 50% de extracción instantánea y 50% de destrucción. Sin experiencia ni corona. Haz clic dos veces para confirmar. |

La piedra, la tierra y las cubiertas ambientales usan texturas de bloques de Minecraft. El polvo suelto se distingue por su tono claro y el aviso del cursor indica el material y la herramienta. Romper un fósil o mineral consume la pieza, retira su imagen y muestra fragmentos con un aviso de pérdida. La excavación sin terminar se conserva al cerrar; el resultado fallido también queda claro al reabrir la mesa.

### Bolsas geológicas — 0.6.2-beta.6

Los depósitos ambientales ahora crean una pequeña bolsa enterrada con una mena central, sin necesitar que ya exista su material anfitrión. Hielo (Flash) solo en biomas nevados o congelados; arenisca (Corona) solo en desierto; arenisca roja (Corona) solo en badlands, badlands boscosas y erosionadas; barro (Aurora) solo en pantano y manglar. Las cuatro familias incluyen minerales C/B/A/A+. Los parches miden 5–7 bloques de ancho y 3–5 de alto, con el centro 5–9 bloques bajo la altura de superficie. Sustituyen terreno natural seleccionado, nunca aire, fluidos, otras menas ni troncos. La cubierta central debe caber en terreno sólido permitido y dentro de su familia de biomas.

| ID | Fósil / Fossil | C / B / A / A+ |
| --- | --- | --- |
| `frozen` | `frozen_flash_fossil_ore` | `frozen_flashium_ore` |
| `sandy` | `sandy_corona_fossil_ore` | `sandy_coronium_ore` |
| `red_sandy` | `red_sandy_corona_fossil_ore` | `red_sandy_coronium_ore` |
| `muddy` | `muddy_aurora_fossil_ore` | `muddy_aurorium_ore` |

Fósiles: 2 intentos por chunk. Minerales: C 1/2, B 1/4, A 1/12 y A+ 1/32 intentos por chunk. Los intentos pueden fallar si el terreno no sirve. Solo afecta a chunks nuevos. Se mantienen las menas subterráneas normales por temperatura. Las piezas conservan su geología, incluida arena/arenisca roja en la mesa; las excavaciones existentes mantienen sus capas guardadas.




{{ITEM_CREDITS}}


## Ajustes

Abre **Mods → Spectrobes Reforged → Configurar** para tus preferencias. Reasigna **R** (escanear) y **G** (abrir Prizmod) en **Opciones → Controles → Asignación de teclas**. G funciona con el Prizmod equipado o con uno que lleves en el inventario o la mano secundaria; no da acceso sin tener el objeto. Los atajos no se activan al escribir en el chat ni dentro de otra pantalla.

[Ajustes y servidores](settings.md).


**Integración opcional:** [Curios API 9.5.1+1.21.1 para NeoForge](https://modrinth.com/mod/curios/version/yohfFbgD) añade la ranura extra. **Sin Curios**, lleva el Prizmod en el inventario o la mano secundaria y ábrelo con **G** o clic derecho, como antes. Para usar la ranura en multijugador, instala Curios en servidor y clientes. Antes de desinstalar Curios, pasa el objeto equipado al inventario normal.

Abre el inventario y pulsa el **botón de equipo de Curios**. Coloca cualquiera de los dieciséis colores en la ranura **Prizmod**, cierra el inventario y pulsa **G**. No ocupa una casilla normal ni una ranura de armadura. También se mantiene el uso desde el inventario, la mano secundaria y el clic derecho.


## Excavación cooperativa {#cooperative-excavation}

> **Llegará en la 0.9.0-beta:** lo siguiente ya está hecho, pero aún no está en CurseForge (la descarga actual es la 0.7.0-beta). Mira todas las [próximas novedades](upcoming.md).

La primera persona que abre la mesa la reserva inmediatamente. En multijugador debe elegir **Privada** o **Compartir (+3)** antes de trabajar; jugando a solas es privada automáticamente. Compartir admite hasta tres colaboradores más que abran la mesa a 8 bloques o menos. La sesión sigue compartida al terminar una pieza: otro participante puede depositar la suya sin que todos tengan que salir.

Cada pieza pertenece a quien la deposita: solo esa persona puede retirar el bruto, extraer el resultado y recogerlo. La propiedad se guarda si cierra, se desconecta o se reinicia el servidor. Las tolvas y la rotura por otros jugadores no permiten saltarse esta protección. Los cursores de colores y las reservas de herramientas siguen permitiendo trabajar con herramientas diferentes a la vez. Si quien gestiona la sesión sale, otro participante que permanece en ella pasa a gestionarla; la propiedad de las piezas no cambia.

**E** cierra la interfaz como en Minecraft. Cambia de pestaña con sus botones o con **I**.

Hay **un único resultado**, que se extrae una sola vez. Cada colaborador elegible recibe una vez la XP de excavación y el registro del descubrimiento; mirar no cuenta. Cerrar conserva el progreso de la pieza. El servidor comprueba reservas, distancia y acciones. [Reglas y premios de incursión](vortices.md#encounter-rules).


Dos jugadores distintos deben utilizar herramientas con éxito en la misma pieza para obtener el recuerdo cooperativo <img class="medal-icon" src="__GALLERY_ASSETS__/medals/coop.png" alt="Medalla cooperativa" width="16" height="16">. Abrir la mesa sin trabajar no cuenta. Se conserva en el fósil o mineral limpio y en el Spectrobe despierto, junto a la corona si corresponde. No modifica estadísticas, XP ni recompensas.


[Reconocimiento de excavación compartida](advancements.md): solo reciben progreso quienes hayan usado herramientas con éxito en esa pieza y estén vivos, conectados y a 8 bloques o menos al extraerla. El propietario que haya trabajado obtiene la XP normal; los colaboradores reciben la mitad, con un mínimo de 1 cuando hay recompensa. Quien solo mira, deposita o extrae sin trabajar no recibe XP ni descubrimiento. La extracción automática no concede progreso manual. Se mantiene una única pieza de salida.


La mesa nueva se orienta hacia quien la coloca. El objeto limpio tiene prioridad visual en la bandeja. Puede esperar una pieza en bruto en la entrada, pero no se puede trabajar hasta recoger la salida; la mesa vacía no muestra nada.


Los iconos se llaman **Medalla perfecta** (<img class="medal-icon" src="__GALLERY_ASSETS__/medals/crown.png" alt="Medalla perfecta" width="16" height="16">) y **Medalla cooperativa** (<img class="medal-icon" src="__GALLERY_ASSETS__/medals/coop.png" alt="Medalla cooperativa" width="16" height="16">). El objeto muestra únicamente sus nombres; los requisitos se consultan en esta guía.


## Soplador de mano

Mantén clic derecho: empuja mobs hasta 5 bloques. No atraviesa paredes; consume durabilidad.

## Herramientas portátiles

Los diez objetos ya tienen crafteos y funciones fuera de la mesa. La mesa sigue proporcionando sus herramientas virtuales sin consumir estos objetos. Las recetas están en [Minerales y recetas](minerals.md). Puedes combinar dos herramientas gastadas mediante la reparación vanilla.

| Herramienta | Fuera de la mesa de excavación |
| --- | --- |
| {{TOOL_DRILL}} | Taladro: pica piedra y menas más rápido que un pico de diamante. Pierde durabilidad al picar. |
| {{TOOL_BLOWER}} | Mantén clic derecho: empuja mobs hasta 5 bloques. No atraviesa paredes; consume durabilidad. |
| {{TOOL_RECOVERY}} | Mantén clic derecho durante 1,6 s: recupera 2 corazones. 24 usos; espera de 30 s. |
| {{TOOL_PITON}} | Pica un bloque: rompe un área de 3×3 según la dirección de la mirada. Un punto de durabilidad por bloque; agáchate para picar solo uno. |
| {{TOOL_FIRE}} | Mantén clic derecho: derrite hielo y nieve. No limpia menas congeladas. Consume durabilidad. |
| {{TOOL_WATER}} | Mantén clic derecho: recoge agua, apaga fuego y enfría lava o magma. Agáchate + clic derecho para verter agua. Depósito: 8 cubos. |
| {{TOOL_BLOWER_S}} | Mantén clic derecho: ráfaga amplia de 7 bloques que empuja mobs y limpia nieve superficial. Consume más durabilidad. |
| {{TOOL_VACUUM}} | Mantén clic derecho: absorbe bloques fuente de agua y agua de bloques anegados. Agáchate + clic derecho para vaciar. Depósito: 16 cubos. |
| {{TOOL_GIGA}} | Clic derecho sobre una mena: extrae una pieza limpia que ya hayas excavado a mano. Integridad 85 %; 32 usos; sin medallas ni XP de excavación. |
| {{TOOL_BLAST}} | Clic derecho sobre un bloque: coloca una carga con mecha de 3 s. Radio de bloques: 2,5. Cada depósito tiene 50 % de salir limpio o perderse. 16 cargas; sin medallas. |

> **Llegará en la 0.9.0-beta:** lo siguiente ya está hecho, pero aún no está en CurseForge (la descarga actual es la 0.7.0-beta). Mira todas las [próximas novedades](upcoming.md).

Las tolvas no pueden introducir ni extraer objetos de la mesa de excavación ni de la incubadora, aunque estén libres. La incubadora se reserva al abrirla: otro jugador no puede abrirla ni romper ninguna de sus dos mitades mientras esté ocupada. Cerrar la interfaz libera una incubadora inactiva; un despertar o una entrega en curso sigue reservado a su dueño, incluso si se desconecta o se guarda el mundo.
