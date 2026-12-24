"""In-game screenshots for the guides, as {{SHOT_*}} placeholders with localized captions.

The images live in assets/screens and are taken with the development-only WikiScreenshotTour
(`./gradlew runClient -PwikiShots=1`), then cropped. The interface in them is shown in Spanish.
"""
from html import escape

CAPTIONS = {
    'en': {'guide': 'The explorer’s guide, ticking steps from your progress',
           'ruins': 'Ancient ruins: three pillars still carry the Corona, Aurora and Flash symbols',
           'crater': 'A meteorite crater with its obsidian core and ship wreckage on the rim',
           'species': 'Komainu, Spiko, Vilar, Segu, Inkana, Nagu, Zoza and Dongor',
           'flying': 'Aoi, Kubaku and Shakin hovering low over the ground',
           'scan': 'A scan ring marking a buried fossil (orange) and mineral (light blue)',
           'excavation': 'The excavation table, ready to dig a raw Corona fossil',
           'incubator': 'An awakening in progress, with the color meter and countdown',
           'prizmod': 'The Prizmod with a companion equipped',
           'index': 'The species index: one row per evolution line',
           'vortex': 'A Krawl vortex waiting on the surface'},
    'es': {'guide': 'La guía del explorador, marcando los pasos según tu progreso',
           'ruins': 'Ruinas antiguas: tres pilares conservan los símbolos de Corona, Aurora y Flash',
           'crater': 'Un cráter de meteorito con su núcleo de obsidiana y restos de nave en el borde',
           'species': 'Komainu, Spiko, Vilar, Segu, Inkana, Nagu, Zoza y Dongor',
           'flying': 'Aoi, Kubaku y Shakin flotando bajo sobre el suelo',
           'scan': 'Un anillo de escaneo marcando un fósil (naranja) y un mineral (azul claro) enterrados',
           'excavation': 'La mesa de excavación, lista para excavar un fósil Corona en bruto',
           'incubator': 'Un despertar en marcha, con el medidor de color y la cuenta atrás',
           'prizmod': 'El Prizmod con un compañero equipado',
           'index': 'El índice de especies: una fila por línea evolutiva',
           'vortex': 'Un vórtice Krawl esperando en la superficie'},
    'fr': {'guide': 'Le guide de l’explorateur, qui coche les étapes selon votre progression',
           'ruins': 'Ruines anciennes : trois piliers portent encore les symboles Corona, Aurora et Flash',
           'crater': 'Un cratère de météorite avec son cœur d’obsidienne et des débris de vaisseau',
           'species': 'Komainu, Spiko, Vilar, Segu, Inkana, Nagu, Zoza et Dongor',
           'flying': 'Aoi, Kubaku et Shakin volant au ras du sol',
           'scan': 'Un anneau de scan signale un fossile (orange) et un minerai (bleu clair) enfouis',
           'excavation': 'La table de fouille, prête à dégager un fossile Corona brut',
           'incubator': 'Un éveil en cours, avec la jauge de couleur et le compte à rebours',
           'prizmod': 'Le Prizmod avec un compagnon équipé',
           'index': 'L’index des espèces : une ligne par lignée d’évolution',
           'vortex': 'Un vortex Krawl qui attend à la surface'},
    'de': {'guide': 'Der Leitfaden für Entdecker hakt Schritte nach deinem Fortschritt ab',
           'ruins': 'Alte Ruinen: Drei Säulen tragen noch die Symbole von Corona, Aurora und Flash',
           'crater': 'Ein Meteoritenkrater mit Obsidiankern und Raumschiffwrack am Rand',
           'species': 'Komainu, Spiko, Vilar, Segu, Inkana, Nagu, Zoza und Dongor',
           'flying': 'Aoi, Kubaku und Shakin schweben dicht über dem Boden',
           'scan': 'Ein Scanring markiert ein vergrabenes Fossil (orange) und ein Mineral (hellblau)',
           'excavation': 'Der Ausgrabungstisch mit einem rohen Corona-Fossil',
           'incubator': 'Eine laufende Erweckung mit Farbanzeige und Countdown',
           'prizmod': 'Das Prizmod mit einem ausgerüsteten Begleiter',
           'index': 'Der Artenindex: eine Zeile pro Entwicklungslinie',
           'vortex': 'Ein Krawl-Wirbel wartet an der Oberfläche'},
    'it': {'guide': 'La guida dell’esploratore, che spunta i passi in base ai tuoi progressi',
           'ruins': 'Rovine antiche: tre pilastri portano ancora i simboli di Corona, Aurora e Flash',
           'crater': 'Un cratere di meteorite con il nucleo di ossidiana e i rottami di una nave',
           'species': 'Komainu, Spiko, Vilar, Segu, Inkana, Nagu, Zoza e Dongor',
           'flying': 'Aoi, Kubaku e Shakin che fluttuano bassi sul terreno',
           'scan': 'Un anello di scansione segnala un fossile (arancione) e un minerale (azzurro) sepolti',
           'excavation': 'Il tavolo di scavo, pronto per un fossile Corona grezzo',
           'incubator': 'Un risveglio in corso, con l’indicatore di colore e il conto alla rovescia',
           'prizmod': 'Il Prizmod con un compagno equipaggiato',
           'index': 'L’indice delle specie: una riga per linea evolutiva',
           'vortex': 'Un vortice Krawl in attesa in superficie'},
    'pt-BR': {'guide': 'O guia do explorador, marcando os passos pelo seu progresso',
           'ruins': 'Ruínas antigas: três pilares ainda trazem os símbolos de Corona, Aurora e Flash',
              'crater': 'Uma cratera de meteorito com núcleo de obsidiana e destroços de nave na borda',
              'species': 'Komainu, Spiko, Vilar, Segu, Inkana, Nagu, Zoza e Dongor',
              'flying': 'Aoi, Kubaku e Shakin flutuando baixo sobre o chão',
              'scan': 'Um anel de escaneamento marca um fóssil (laranja) e um mineral (azul-claro) enterrados',
              'excavation': 'A mesa de escavação, pronta para escavar um fóssil Corona bruto',
              'incubator': 'Um despertar em andamento, com o medidor de cor e a contagem regressiva',
              'prizmod': 'O Prizmod com um companheiro equipado',
              'index': 'O índice de espécies: uma linha por linha evolutiva',
              'vortex': 'Um vórtice Krawl esperando na superfície'},
}

SIZES = {}


def figure(name, caption, wide=True):
    css = 'shot' + (' shot-ui' if not wide else '')
    return (f'<figure class="{css}"><a href="__WIKI_ASSETS__/screens/{name}.jpg"><img src="__WIKI_ASSETS__/screens/{name}.jpg" '
            f'alt="{escape(caption, quote=True)}" loading="lazy"></a><figcaption>{escape(caption)}</figcaption></figure>')


def screenshots(language):
    c = CAPTIONS.get(language, CAPTIONS['en'])
    ui = {'excavation', 'incubator', 'prizmod', 'index', 'guide'}
    result = {f'SHOT_{name.upper()}': figure(name, text, name not in ui) for name, text in c.items()}
    result['SHOT_SITES'] = '<div class="shot-pair">' + figure('ruins', c['ruins']) + figure('crater', c['crater']) + '</div>'
    result['SHOT_PRIZMOD_PAIR'] = '<div class="shot-pair">' + figure('prizmod', c['prizmod'], False) + figure('index', c['index'], False) + '</div>'
    return result
