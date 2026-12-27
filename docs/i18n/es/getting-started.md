# Primeros pasos

De la instalación a tu primer compañero en tu primera partida: solo hacen falta materiales de los primeros días, una geoda y un fósil.

!!! glance "De un vistazo"
    - **Minecraft** 1.21.1 con NeoForge 21.1.219 o superior
    - **Obligatorio** GeckoLib 4.8.3+ y Java 21
    - **Opcional** Curios (hueco extra), JEI y Jade
    - **Primer objetivo** Fabricar un Prizmod y una incubadora y despertar un fósil

## Instalar

!!! steps ""
    1. Crea una instancia de Minecraft **1.21.1** con **NeoForge**.
    2. Descarga Spectrobes Reforged desde [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged).
    3. Instala **GeckoLib** para NeoForge 1.21.1. La mayoría de launchers lo añaden solos.
    4. Si instalas a mano, pon los dos JAR en la carpeta `mods` de la instancia.
    5. Abre el juego y crea un mundo.

!!! warning "Antes de actualizar"
    Deja solo una versión de Spectrobes Reforged en la carpeta `mods` y haz copia de tus mundos antes de actualizar. En un servidor, el servidor y todos los jugadores deben usar la misma versión.

## Fabrica tu equipo

Necesitas tres cosas para jugar. El libro de recetas las desbloquea según avanzas, pero siempre puedes fabricarlas a mano.

### Prizmod

Tu dispositivo de colección. Abre tu almacén de Spectrobes, el hueco del compañero y el equipo, y desde él intercambias, consultas el índice y das minerales.

{{PRIZMOD_RECIPE}}

Combina un Prizmod con cualquier tinte para cambiarle el color. Tu colección es tuya, no del objeto: cambiar el color o perder el Prizmod nunca borra tus Spectrobes.

### Mesa de excavación

Aquí se limpian los fósiles en bruto antes de poder despertarlos. Consulta [Excavar](excavation.md).

{{EXCAVATION_RECIPE}}

### Incubadora

Da vida a un fósil limpio. Se fabrica con materiales de los primeros días (cristal, fragmentos de amatista de una geoda, redstone, hierro y cobre) y necesita una señal de redstone para funcionar.

{{INCUBATOR_RECIPE}}

## Tu primer compañero

!!! steps ""
    1. Mina una mena de fósil con un pico de hierro o mejor. Más adelante tu compañero podrá [escanearlas](fossils.md#scanning); para la primera, busca bajo tierra en cualquier [bioma con fósiles](fossils.md#where-to-look).
    2. Limpia el fósil en bruto en la **mesa de excavación** hasta llegar al 90 % o más y extráelo.
    3. Coloca la **incubadora** con un hueco libre a su izquierda y dale redstone, por ejemplo con una palanca.
    4. Mete el fósil limpio, pulsa **Iniciar** y mantenla con energía unos 10 segundos.
    5. Abre tu **Prizmod**: el nuevo Spectrobe está en el hueco del compañero y aparece a tu lado.

!!! tip "Probar en Creativo"
    `/give @s spectrobesreforged:komainu_fossil` te da un fósil limpio que puedes meter directamente en la incubadora.

## Controles

| Tecla | Acción |
| --- | --- |
| **R** | Tu compañero escanea el suelo |
| **G** | Abre tu Prizmod (equipado o en el inventario) |
| **Esc → Spectrobes** | Diseño del HUD, preferencias y comentarios |

Cambia las teclas en **Opciones → Controles → Asignación de teclas → Spectrobes Reforged**. No hacen nada mientras escribes en el chat o tienes otra pantalla abierta.

## Mods opcionales {#integrations}

- **Curios API** ([9.5.1+1.21.1](https://modrinth.com/mod/curios/version/yohfFbgD)) añade un hueco de **Prizmod** que no ocupa inventario. Sin él, lleva el Prizmod en el inventario o en la mano secundaria. En multijugador, instálalo en el servidor y en todos los clientes.
- **JEI** muestra qué puede salir de cada pieza en bruto, en qué especie se convierte cada fósil y cómo funcionan los minerales y los Prizmod.
- **Jade** muestra el fósil, el progreso y el color dentro de una incubadora, y la etapa, propiedad y dueño de un Spectrobe.

Spectrobes Reforged funciona perfectamente sin ninguno de ellos.

{{ITEM_CREDITS}}
