# Solución de problemas

Respuestas rápidas a los problemas más habituales. Si el tuyo no está, [avísanos](#report-an-issue).

## El juego no arranca

Comprueba Minecraft **1.21.1**, un **NeoForge** reciente, **Java 21** y la versión de **GeckoLib** para **NeoForge 1.21.1**. Quita versiones duplicadas del mod y prueba en una instancia limpia antes de culpar a otro mod.

## No puedo entrar a un servidor

El servidor y tu juego deben usar exactamente la misma versión de Spectrobes Reforged.

## La incubadora no tiene energía

Necesita una señal de redstone en cualquiera de sus mitades, no combustible ni cables de energía. Las dos mitades deben estar enteras y la zona cargada. Consulta [Despertar](awakening.md#if-it-does-not-work).

## Mi compañero no está

!!! steps ""
    1. Abre el Prizmod y comprueba que hay una cría en el hueco del compañero.
    2. Espera unos segundos: un compañero perdido vuelve solo.
    3. Guárdalo en el almacén y vuelve a sacarlo para refrescarlo.

No uses `/spectrobes give` para recuperarlo: eso crea una entrada nueva.

## El escáner no hace nada

Comprueba que la **R** está asignada a **Escanear** y no a otro mod, que tu compañero está fuera y que estás cerca de él. Puede que aún se esté recargando: el HUD muestra los segundos que faltan. Consulta [escanear](fossils.md#scanning).

## Un mineral no hace efecto

Tiene que usarse sobre tu propio compañero. Puede que sus estadísticas ya estén en el máximo de la especie o que ya tenga ese nivel. El diamante aún no tiene efecto.

## Pone "Listo para evolucionar" pero no pasa nada

La evolución todavía no es jugable. El progreso que ves solo compara minerales, nivel y combates con los requisitos futuros.

## Informar de un problema {#report-an-issue}

Escribe en **#bug-reports** en [Discord](https://discord.gg/zCSxWk4CtJ) o abre una [incidencia en GitHub](https://github.com/jvprz/SpectrobesReforged/issues) con:

- Versiones del mod, Minecraft, NeoForge y GeckoLib.
- Un jugador o servidor, y cualquier otro mod o paquete de datos.
- Los pasos exactos, qué esperabas y qué pasó.
- Capturas y la parte relevante de `latest.log` o del informe de error.

!!! warning "Antes de compartir un registro"
    Quita información personal, direcciones de servidores, tokens y URLs de webhooks.
