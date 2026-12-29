"""The site's front page (index.html of each current edition): what the mod is, where to get it, the roadmap."""
import json
from html import escape
from locales import LANGUAGE_NAMES, UI
from site_footer import site_footer, ANALYTICS

CURSEFORGE = 'https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged'
DISCORD = 'https://discord.gg/zCSxWk4CtJ'
GITHUB = 'https://github.com/jvprz/SpectrobesReforged'
X_URL = 'https://x.com/SpectrobesMod'
RELEASE_NAME = 'Awakening'

T = {
'en': dict(guide='Guide', gallery='Gallery', new='New', h1a='Dig up the past.', h1b='Awaken your companions.',
  lead='A Minecraft mod inspired by Spectrobes. Excavate fossils, awaken them with sound and explore the world at their side.',
  cta='Download on CurseForge', read='Read the guide', specs='Minecraft 1.21.1 · NeoForge · Free and open source',
  how='How it plays', how_title='From fossil to companion, in four steps.',
  steps=[('Explore','22 species spread across biomes, depths, ruins and craters.'),('Excavate','Clean every fossil at the table without breaking it.'),('Awaken','The sounds around it decide its color.'),('Raise','It follows you, finds treasure and grows with you.')],
  splits=[('Exploration','Every species has its place in the world.','The rarest wait deep down. Each one prefers certain biomes, and ancient ruins and meteorite craters hold unique finds.','Where to look','fossils'),
          ('Companions','Creatures with a character of their own.','Each species has its own voice, temperament and way of moving. Some even fly.','Meet the species','spectrobes'),
          ('Together','Better with friends.','Dig at the same table, trade Spectrobes and seal vortices as a group.','Play together','prizmod')],
  hint='Hover to color', child='Child', blocks='bl.',
  cards=[('Better together','Trades, shared tables and reserved incubators.'),('In 6 languages','The mod and the guide in English, Spanish, French, German, Italian and Portuguese.'),('Original designs','Every model, texture and sound is made from scratch.')],
  road='Roadmap', road_title='A story in three chapters.', road_count='<b>Chapter 1</b> of 3 · complete', chapter='Chapter', now='Now', soon='Coming soon', later='Later on',
  ch1='Awakening', ch1_text='From fossil to companion: find, excavate, awaken and raise all 22 Children.',
  ch1_items=['Fossils, ruins and craters','Excavation and awakening','Companions and Prizmod','Playing together','Krawl and vortices'], ch1_todo='',
  locked='To be revealed', ch2='Your Children won’t stay small forever.', ch3='What comes next… is still a secret.',
  news='What’s new', changes='See changes', summary='Twelve new Krawl, calmer vortices, prism cubes and an easier incubator.',
  closing='Start your expedition.', download='Download', about='About the project', license='MIT license', komainu='Komainu, one of the mod’s Children'),
'es': dict(guide='Guía', gallery='Galería', new='Nuevo', h1a='Desentierra el pasado.', h1b='Despierta a tus compañeros.',
  lead='Un mod de Minecraft inspirado en Spectrobes. Excava fósiles, despiértalos con sonido y explora el mundo a su lado.',
  cta='Descargar en CurseForge', read='Leer la guía', specs='Minecraft 1.21.1 · NeoForge · Gratis y de código abierto',
  how='Cómo se juega', how_title='Del fósil al compañero, en cuatro pasos.',
  steps=[('Explora','22 especies repartidas por biomas, profundidades, ruinas y cráteres.'),('Excava','Limpia cada fósil en la mesa sin romperlo.'),('Despierta','El sonido de alrededor decide su color.'),('Cría','Te sigue, busca tesoros y crece contigo.')],
  splits=[('Exploración','Cada especie tiene su lugar en el mundo.','Las más raras esperan en lo hondo. Cada una prefiere ciertos biomas, y las ruinas antiguas y los cráteres de meteorito guardan hallazgos únicos.','Dónde buscar','fossils'),
          ('Compañeros','Criaturas con carácter propio.','Cada especie tiene su voz, su temperamento y su forma de moverse. Algunas incluso vuelan.','Conoce las especies','spectrobes'),
          ('En compañía','Mejor con amigos.','Excava en la misma mesa, intercambia Spectrobes y sella vórtices en grupo.','Jugar juntos','prizmod')],
  hint='Pasa el ratón', child='Cría', blocks='bl.',
  cards=[('Mejor en compañía','Intercambios, mesas compartidas e incubadoras reservadas.'),('En 6 idiomas','El mod y la guía, en español, inglés, francés, alemán, italiano y portugués.'),('Diseños originales','Todos los modelos, texturas y sonidos están hechos desde cero.')],
  road='Hoja de ruta', road_title='Una historia en tres capítulos.', road_count='<b>Capítulo 1</b> de 3 · completo', chapter='Capítulo', now='Ahora', soon='Próximamente', later='Más adelante',
  ch1='Despertar', ch1_text='Del fósil al compañero: encontrar, excavar, despertar y criar a las 22 crías.',
  ch1_items=['Fósiles, ruinas y cráteres','Excavación y despertar','Compañeros y Prizmod','Jugar en compañía','Krawl y vórtices'], ch1_todo='',
  locked='Por desvelar', ch2='Tus crías no se quedarán pequeñas para siempre.', ch3='Lo que viene después… aún es un secreto.',
  news='Novedades', changes='Ver cambios', summary='Doce Krawl nuevos, vórtices más tranquilos, cubos prisma y una incubadora más fácil.',
  closing='Empieza tu expedición.', download='Descargar', about='Sobre el proyecto', license='Licencia MIT', komainu='Komainu, una de las crías del mod'),
'fr': dict(guide='Guide', gallery='Galerie', new='Nouveau', h1a='Déterrez le passé.', h1b='Éveillez vos compagnons.',
  lead='Un mod Minecraft inspiré de Spectrobes. Fouillez des fossiles, éveillez-les par le son et explorez le monde à leurs côtés.',
  cta='Télécharger sur CurseForge', read='Lire le guide', specs='Minecraft 1.21.1 · NeoForge · Gratuit et open source',
  how='Comment on joue', how_title='Du fossile au compagnon, en quatre étapes.',
  steps=[('Explorez','22 espèces réparties entre biomes, profondeurs, ruines et cratères.'),('Fouillez','Dégagez chaque fossile à la table sans le briser.'),('Éveillez','Les sons alentour décident de sa couleur.'),('Élevez','Il vous suit, trouve des trésors et grandit avec vous.')],
  splits=[('Exploration','Chaque espèce a sa place dans le monde.','Les plus rares attendent en profondeur. Chacune préfère certains biomes, et les ruines anciennes et les cratères de météorite cachent des trouvailles uniques.','Où chercher','fossils'),
          ('Compagnons','Des créatures avec leur propre caractère.','Chaque espèce a sa voix, son tempérament et sa façon de bouger. Certaines volent même.','Découvrir les espèces','spectrobes'),
          ('À plusieurs','Mieux entre amis.','Fouillez à la même table, échangez des Spectrobes et scellez des vortex en groupe.','Jouer ensemble','prizmod')],
  hint='Survolez pour colorer', child='Enfant', blocks='bl.',
  cards=[('Mieux à plusieurs','Échanges, tables partagées et incubateurs réservés.'),('En 6 langues','Le mod et le guide en français, anglais, espagnol, allemand, italien et portugais.'),('Designs originaux','Chaque modèle, texture et son est créé de zéro.')],
  road='Feuille de route', road_title='Une histoire en trois chapitres.', road_count='<b>Chapitre 1</b> sur 3 · terminé', chapter='Chapitre', now='Maintenant', soon='Bientôt', later='Plus tard',
  ch1='Éveil', ch1_text='Du fossile au compagnon : trouver, fouiller, éveiller et élever les 22 Enfants.',
  ch1_items=['Fossiles, ruines et cratères','Fouille et éveil','Compagnons et Prizmod','Jouer à plusieurs','Krawl et vortex'], ch1_todo='',
  locked='À dévoiler', ch2='Vos Enfants ne resteront pas petits pour toujours.', ch3='La suite… reste un secret.',
  news='Nouveautés', changes='Voir les changements', summary='Douze nouveaux Krawl, des vortex plus calmes, des cubes prisme et un incubateur plus simple.',
  closing='Commencez votre expédition.', download='Télécharger', about='À propos du projet', license='Licence MIT', komainu='Komainu, l’un des Enfants du mod'),
'de': dict(guide='Leitfaden', gallery='Galerie', new='Neu', h1a='Grab die Vergangenheit aus.', h1b='Erwecke deine Begleiter.',
  lead='Ein Minecraft-Mod, inspiriert von Spectrobes. Grabe Fossilien aus, erwecke sie mit Klang und erkunde die Welt an ihrer Seite.',
  cta='Auf CurseForge herunterladen', read='Leitfaden lesen', specs='Minecraft 1.21.1 · NeoForge · Kostenlos und quelloffen',
  how='So wird gespielt', how_title='Vom Fossil zum Begleiter, in vier Schritten.',
  steps=[('Erkunden','22 Arten, verteilt auf Biome, Tiefen, Ruinen und Krater.'),('Ausgraben','Lege jedes Fossil am Tisch frei, ohne es zu zerbrechen.'),('Erwecken','Die Geräusche ringsum bestimmen seine Farbe.'),('Aufziehen','Er folgt dir, findet Schätze und wächst mit dir.')],
  splits=[('Erkundung','Jede Art hat ihren Platz in der Welt.','Die seltensten warten in der Tiefe. Jede bevorzugt bestimmte Biome, und alte Ruinen und Meteoritenkrater bergen einzigartige Funde.','Wo suchen','fossils'),
          ('Begleiter','Wesen mit eigenem Charakter.','Jede Art hat ihre Stimme, ihr Temperament und ihre Art, sich zu bewegen. Manche fliegen sogar.','Arten kennenlernen','spectrobes'),
          ('Gemeinsam','Besser mit Freunden.','Grabt am selben Tisch, tauscht Spectrobes und versiegelt Wirbel als Gruppe.','Zusammen spielen','prizmod')],
  hint='Zum Einfärben überfahren', child='Kind', blocks='Bl.',
  cards=[('Gemeinsam besser','Tauschen, geteilte Tische und reservierte Inkubatoren.'),('In 6 Sprachen','Mod und Leitfaden auf Deutsch, Englisch, Spanisch, Französisch, Italienisch und Portugiesisch.'),('Eigene Designs','Jedes Modell, jede Textur und jeder Sound ist selbst gemacht.')],
  road='Fahrplan', road_title='Eine Geschichte in drei Kapiteln.', road_count='<b>Kapitel 1</b> von 3 · abgeschlossen', chapter='Kapitel', now='Jetzt', soon='Demnächst', later='Später',
  ch1='Erwachen', ch1_text='Vom Fossil zum Begleiter: alle 22 Kinder finden, ausgraben, erwecken und aufziehen.',
  ch1_items=['Fossilien, Ruinen und Krater','Ausgrabung und Erwecken','Begleiter und Prizmod','Gemeinsam spielen','Krawl und Wirbel'], ch1_todo='',
  locked='Noch geheim', ch2='Deine Kinder bleiben nicht für immer klein.', ch3='Was danach kommt … ist noch ein Geheimnis.',
  news='Neuigkeiten', changes='Änderungen ansehen', summary='Zwölf neue Krawl, ruhigere Wirbel, Prismenwürfel und ein einfacherer Inkubator.',
  closing='Beginne deine Expedition.', download='Herunterladen', about='Über das Projekt', license='MIT-Lizenz', komainu='Komainu, eines der Kinder des Mods'),
'it': dict(guide='Guida', gallery='Galleria', new='Novità', h1a='Dissotterra il passato.', h1b='Risveglia i tuoi compagni.',
  lead='Una mod di Minecraft ispirata a Spectrobes. Scava fossili, risvegliali con il suono ed esplora il mondo al loro fianco.',
  cta='Scarica su CurseForge', read='Leggi la guida', specs='Minecraft 1.21.1 · NeoForge · Gratuita e open source',
  how='Come si gioca', how_title='Dal fossile al compagno, in quattro passi.',
  steps=[('Esplora','22 specie distribuite tra biomi, profondità, rovine e crateri.'),('Scava','Pulisci ogni fossile al tavolo senza romperlo.'),('Risveglia','I suoni intorno decidono il suo colore.'),('Alleva','Ti segue, trova tesori e cresce con te.')],
  splits=[('Esplorazione','Ogni specie ha il suo posto nel mondo.','Le più rare aspettano in profondità. Ognuna preferisce certi biomi, e le rovine antiche e i crateri di meteorite nascondono scoperte uniche.','Dove cercare','fossils'),
          ('Compagni','Creature con un carattere tutto loro.','Ogni specie ha la sua voce, il suo temperamento e il suo modo di muoversi. Alcune volano persino.','Scopri le specie','spectrobes'),
          ('Insieme','Meglio con gli amici.','Scavate allo stesso tavolo, scambiate Spectrobes e sigillate vortici in gruppo.','Giocare insieme','prizmod')],
  hint='Passa sopra per colorare', child='Cucciolo', blocks='bl.',
  cards=[('Meglio insieme','Scambi, tavoli condivisi e incubatrici riservate.'),('In 6 lingue','La mod e la guida in italiano, inglese, spagnolo, francese, tedesco e portoghese.'),('Design originali','Ogni modello, texture e suono è creato da zero.')],
  road='Tabella di marcia', road_title='Una storia in tre capitoli.', road_count='<b>Capitolo 1</b> di 3 · completato', chapter='Capitolo', now='Ora', soon='Prossimamente', later='Più avanti',
  ch1='Risveglio', ch1_text='Dal fossile al compagno: trovare, scavare, risvegliare e allevare tutti i 22 cuccioli.',
  ch1_items=['Fossili, rovine e crateri','Scavo e risveglio','Compagni e Prizmod','Giocare insieme','Krawl e vortici'], ch1_todo='',
  locked='Da svelare', ch2='I tuoi cuccioli non resteranno piccoli per sempre.', ch3='Quello che viene dopo… è ancora un segreto.',
  news='Novità', changes='Vedi le modifiche', summary='Dodici nuovi Krawl, vortici più tranquilli, cubi prisma e un’incubatrice più facile.',
  closing='Inizia la tua spedizione.', download='Scarica', about='Il progetto', license='Licenza MIT', komainu='Komainu, uno dei cuccioli della mod'),
'pt-BR': dict(guide='Guia', gallery='Galeria', new='Novo', h1a='Desenterre o passado.', h1b='Desperte seus companheiros.',
  lead='Um mod de Minecraft inspirado em Spectrobes. Escave fósseis, desperte-os com som e explore o mundo ao lado deles.',
  cta='Baixar no CurseForge', read='Ler o guia', specs='Minecraft 1.21.1 · NeoForge · Grátis e de código aberto',
  how='Como se joga', how_title='Do fóssil ao companheiro, em quatro passos.',
  steps=[('Explore','22 espécies espalhadas por biomas, profundidades, ruínas e crateras.'),('Escave','Limpe cada fóssil na mesa sem quebrá-lo.'),('Desperte','Os sons ao redor decidem a cor dele.'),('Crie','Ele segue você, encontra tesouros e cresce com você.')],
  splits=[('Exploração','Cada espécie tem seu lugar no mundo.','As mais raras esperam nas profundezas. Cada uma prefere certos biomas, e ruínas antigas e crateras de meteorito guardam achados únicos.','Onde procurar','fossils'),
          ('Companheiros','Criaturas com personalidade própria.','Cada espécie tem sua voz, seu temperamento e seu jeito de se mover. Algumas até voam.','Conheça as espécies','spectrobes'),
          ('Em grupo','Melhor com amigos.','Escavem na mesma mesa, troquem Spectrobes e selem vórtices em grupo.','Jogar junto','prizmod')],
  hint='Passe o mouse para colorir', child='Filhote', blocks='bl.',
  cards=[('Melhor em grupo','Trocas, mesas compartilhadas e incubadoras reservadas.'),('Em 6 idiomas','O mod e o guia em português, inglês, espanhol, francês, alemão e italiano.'),('Designs originais','Todos os modelos, texturas e sons são feitos do zero.')],
  road='Roteiro', road_title='Uma história em três capítulos.', road_count='<b>Capítulo 1</b> de 3 · completo', chapter='Capítulo', now='Agora', soon='Em breve', later='Mais adiante',
  ch1='Despertar', ch1_text='Do fóssil ao companheiro: encontrar, escavar, despertar e criar os 22 filhotes.',
  ch1_items=['Fósseis, ruínas e crateras','Escavação e despertar','Companheiros e Prizmod','Jogar em grupo','Krawl e vórtices'], ch1_todo='',
  locked='A revelar', ch2='Seus filhotes não vão ficar pequenos para sempre.', ch3='O que vem depois… ainda é segredo.',
  news='Novidades', changes='Ver mudanças', summary='Doze Krawl novos, vórtices mais calmos, cubos prisma e uma incubadora mais fácil.',
  closing='Comece sua expedição.', download='Baixar', about='Sobre o projeto', license='Licença MIT', komainu='Komainu, um dos filhotes do mod'),
}

def icon(body):
    return f'<svg class="ico" viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">{body}</svg>'

ICONS = dict(
    x='<svg class="ico" viewBox="0 0 24 24" aria-hidden="true" fill="currentColor"><path d="M17.8 3h3.1l-6.8 7.8L22 21h-6.2l-4.9-6.4L5.3 21H2.2l7.3-8.3L2 3h6.4l4.4 5.8zm-1.1 16.2h1.7L7.4 4.7H5.6z"/></svg>',
    discord=icon('<path d="m8 5-3 1C3 9 2 13 2 17l5 2 1-2m8-12 3 1c2 3 3 7 3 11l-5 2-1-2M7 7c3-1 7-1 10 0M7 16c3 2 7 2 10 0"/><ellipse cx="8.5" cy="12" rx="1.5" ry="2" fill="currentColor" stroke="none"/><ellipse cx="15.5" cy="12" rx="1.5" ry="2" fill="currentColor" stroke="none"/>'),
    github=icon('<path d="M9 19c-4.3 1.4-4.3-2.5-6-3m12 5v-3.5c0-1 .1-1.4-.5-2 2.8-.3 5.5-1.4 5.5-6a4.6 4.6 0 0 0-1.3-3.2 4.2 4.2 0 0 0-.1-3.2s-1.1-.3-3.5 1.3a12.3 12.3 0 0 0-6.2 0C6.5 2.8 5.4 3.1 5.4 3.1a4.2 4.2 0 0 0-.1 3.2A4.6 4.6 0 0 0 4 9.5c0 4.6 2.7 5.7 5.5 6-.6.6-.6 1.2-.5 2V21"/>'),
    theme=icon('<circle cx="12" cy="12" r="8"/><path d="M12 4a8 8 0 0 1 0 16z" fill="currentColor" stroke="none"/>'),
    download=icon('<path d="M12 4v11m-4-4 4 4 4-4M5 20h14"/>'),
    compass=icon('<circle cx="12" cy="12" r="9"/><path d="m15.5 8.5-2 5-5 2 2-5z"/>'),
    chisel=icon('<path d="M9.5 14.5 4 20"/><path d="m14 4 6 6-5.5 5.5-6-6z"/><path d="m12 8 4 4"/>'),
    spark=icon('<path d="M12 3v3M12 18v3M3 12h3M18 12h3"/><path d="m12 7.5 1.6 2.9L16.5 12l-2.9 1.6L12 16.5l-1.6-2.9L7.5 12l2.9-1.6z"/>'),
    heart=icon('<path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"/>'),
    users=icon('<circle cx="9" cy="8" r="3.2"/><path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16 5.2a3.2 3.2 0 0 1 0 5.6M18 14.4c1.8.8 3 2.6 3 5.6"/>'),
    globe=icon('<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.5 2.5 3.8 5.5 3.8 9S14.5 18.5 12 21c-2.5-2.5-3.8-5.5-3.8-9S9.5 5.5 12 3z"/>'),
    pen=icon('<path d="M4 20l4-1 11-11-3-3L5 16z"/><path d="m14 7 3 3"/>'),
    lock=icon('<rect x="5" y="11" width="14" height="9" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>'),
    check=icon('<path d="m5 12.5 4.5 4.5L19 7.5"/>'),
    dot=icon('<circle cx="12" cy="12" r="4"/>'),
    arrow=icon('<path d="M5 12h14m-5-5 5 5-5 5"/>'),
)

SPLIT_SPECIES = [('nagu', 'Flash'), ('segu', 'Aurora'), ('vilar', 'Corona')]


def blueprint(asset, key, number, name, caption, size, hint, blocks, language='en'):
    height = f'{size:g}' if language == 'en' else f'{size:g}'.replace('.', ',')
    return (f'<div class="sheet" tabindex="0"><span class="sheet-cap"><b>Fig. {number}</b> {escape(name)}</span>'
            f'<span class="sheet-dim"><span>{height} {escape(blocks)}</span></span>'
            f'<div class="sheet-fig"><div class="sheet-model" style="--lines:url({asset}/concept/{key}/lines.png);--color:url({asset}/concept/{key}/0.png)"><i class="ink"></i><i class="paint"></i></div></div>'
            f'<i class="plot"></i><span class="sheet-hint">{escape(hint)}</span><span class="sheet-meta">{escape(caption)}</span></div>')


def depth(level):
    """Depth gauge for a stratum. Fossils in the mod depend on depth, so the page is laid out as a dig."""
    return f'<span class="depth" aria-hidden="true"><i></i>Y {level}</span>'


def render_landing(language, asset, asset_url, version, sizes, editions_for_language):
    t = T[language]; ui = UI[language]
    lang_options = ''.join(f'<option data-language="{code}" value="{escape(url)}"{" selected" if code == language else ""}>{escape(LANGUAGE_NAMES[code])}</option>' for code, url in editions_for_language)
    alternates = ''.join(f'<link rel="alternate" hreflang="{code}" href="{escape(url)}">' for code, url in editions_for_language)
    redirect = ''
    if language == 'en':
        # Root front page: send first-time visitors to their browser language; a choice made in a selector wins.
        urls = json.dumps({code: url for code, url in editions_for_language if code != 'en'})
        redirect = ('<script>(function(){var u=' + urls + ',c=null;try{c=localStorage.getItem("spectrobes-language")}catch(e){}'
                    'if(!c){var l=navigator.languages||[navigator.language||""];for(var i=0;i<l.length;i++){var b=String(l[i]).toLowerCase(),k=b.split("-")[0];'
                    'k=k==="pt"?"pt-BR":k;if(k==="en"||u[k]){c=k;break}}}'
                    'if(c&&u[c])location.replace(u[c]+location.hash)})();</script>')
    # The four steps really are a sequence, so they keep their numbers.
    steps = ''.join(f'<li class="step"><span class="step-n">{n}</span><span class="step-icon">{ICONS[ic]}</span><h3>{escape(a)}</h3><p>{escape(b)}</p></li>'
                    for n, ((a, b), ic) in enumerate(zip(t['steps'], ['compass', 'chisel', 'spark', 'heart']), 1))
    splits = ''
    for n, ((label, title, text, link, href), (key, element)) in enumerate(zip(t['splits'], SPLIT_SPECIES)):
        sheet = blueprint(asset, key, n + 2, key.capitalize(), f'{element} · {t["child"]}', sizes.get(key, {}).get('height', 1), t['hint'], t['blocks'], language)
        splits += (f'<div class="split{" rev" if n % 2 else ""}">{sheet}<div class="split-copy"><h3>{escape(title)}</h3>'
                   f'<p>{escape(text)}</p><a class="more" href="{href}.html">{escape(link)}{ICONS["arrow"]}</a></div></div>')
    # Bento: tile size follows importance, so the release leads and the project's traits follow.
    krawl = ''.join(f'<img src="{asset}/gallery/krawl/{k}.png" alt="" width="120" height="120" loading="lazy">' for k in ['plasova', 'swarmec', 'swatwig'])
    species = ''.join(f'<img src="{asset}/gallery/{k}/0.png" alt="" width="48" height="48" loading="lazy">' for k in ['komainu', 'aoi', 'zoza', 'nagu', 'segu', 'vilar'])
    traits = ''.join(f'<li class="tile b-small{" b-wide" if n == 2 else ""}"><span class="tile-icon">{ICONS[ic]}</span><b>{escape(a)}</b><span class="soft">{escape(b)}</span>'
                     + (f'<i class="tile-lines" style="--lines:url({asset}/concept/nagu/lines.png)" aria-hidden="true"></i>' if n == 2 else '') + '</li>'
                     for n, ((a, b), ic) in enumerate(zip(t['cards'], ['users', 'globe', 'pen'])))
    bento = (f'<li class="tile b-news"><a class="tile-link" href="upcoming.html"><span class="kicker">{escape(version)} {RELEASE_NAME}</span><b>{escape(t["summary"])}</b>'
             f'<span class="more">{escape(t["changes"])}{ICONS["arrow"]}</span><span class="krawl" aria-hidden="true">{krawl}</span></a></li>'
             f'<li class="tile b-species"><b>{escape(t["steps"][0][0])}</b><span class="soft">{escape(t["steps"][0][1])}</span><span class="row" aria-hidden="true">{species}</span></li>'
             + traits)
    specs = ''.join(f'<li>{escape(part)}</li>' for part in t['specs'].split(' · '))
    done = ''.join(f'<li>{ICONS["check"]}{escape(item)}</li>' for item in t['ch1_items']) + (f'<li class="todo">{ICONS["dot"]}{escape(t["ch1_todo"])}</li>' if t['ch1_todo'] else '')
    # Later chapters are still rock nobody has dug into.
    locked = lambda n, tag, tease: (f'<li class="chapter locked"><p class="chapter-num">{escape(t["chapter"])} {n} <em>{escape(tag)}</em></p>'
                                    f'<h3 class="chapter-locked">{ICONS["lock"]}{escape(t["locked"])}</h3><p>{escape(tease)}</p></li>')
    roadmap = (f'<li class="chapter now"><p class="chapter-num">{escape(t["chapter"])} 1 <em>1.0</em></p>'
               f'<h3>{escape(t["ch1"])}</h3><p>{escape(t["ch1_text"])}</p><ul>{done}</ul></li>'
               + locked(2, t['soon'], t['ch2']) + locked(3, t['later'], t['ch3']))
    fossil = f'<div class="fossil" style="--lines:url({asset}/concept/komainu/lines.png)" aria-hidden="true"><i class="ink"></i></div>'
    return f'''<!doctype html>
<html lang="{language}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">{redirect}{alternates}
<title>Spectrobes Reforged · {escape(t["h1a"])} {escape(t["h1b"])}</title>
<meta name="description" content="{escape(t["lead"])}">
<meta property="og:title" content="Spectrobes Reforged"><meta property="og:description" content="{escape(t["lead"])}"><meta property="og:image" content="{asset}/concept/komainu/0.png">
<meta name="theme-color" content="#0b171d"><link rel="icon" href="{asset_url('icon.png')}" type="image/png">
<link rel="preload" href="{asset}/fonts/Lexend-Variable.woff2" as="font" type="font/woff2" crossorigin>
<link rel="preload" href="{asset}/concept/komainu/0.png" as="image" fetchpriority="high">
<script src="{asset_url('theme.js')}"></script><link rel="stylesheet" href="{asset_url('landing.css')}"><link rel="stylesheet" href="{asset_url('footer.css')}"><script src="{asset_url('motion.js')}" defer></script>{ANALYTICS}</head>
<body class="landing">
<header class="l-header glass"><div class="wrap l-bar">
  <a class="l-brand" href="index.html"><img src="{asset_url('icon.png')}" alt="" width="48" height="48"><span><b>Spectrobes</b><small>Reforged</small></span></a>
  <nav class="l-nav" aria-label="Spectrobes Reforged">
    <a class="text-link" href="guide.html">{escape(t["guide"])}</a><a class="text-link" href="gallery.html">{escape(t["gallery"])}</a>
    <a class="icon-link" href="{DISCORD}" aria-label="Discord" title="Discord">{ICONS["discord"]}</a>
    <a class="icon-link" href="{GITHUB}" aria-label="GitHub" title="GitHub">{ICONS["github"]}</a>
    <a class="icon-link" href="{X_URL}" aria-label="X (Twitter)" title="X: @SpectrobesMod">{ICONS["x"]}</a>
    <button class="icon-link" id="theme-toggle" type="button" data-icon aria-label="{escape(ui["theme"])}" title="{escape(ui["theme"])}">{ICONS["theme"]}</button>
    <a class="btn btn-small" href="{CURSEFORGE}">{escape(t["download"])}</a>
  </nav>
</div></header>
<main>
<section class="hero">
  <div class="wrap hero-grid">
    <div class="hero-copy">
      <a class="release-tag" href="upcoming.html"><b>{escape(t["new"])}</b> {escape(version)} {RELEASE_NAME}</a>
      <h1><span>{escape(t["h1a"])}</span> <span>{escape(t["h1b"])}</span></h1>
      <p class="lead">{escape(t["lead"])}</p>
      <div class="actions"><a class="btn btn-solid" href="{CURSEFORGE}">{ICONS["download"]}{escape(t["cta"])}</a><a class="btn btn-line" href="guide.html">{escape(t["read"])}</a></div>
      <ul class="specs">{specs}</ul>
    </div>
    <div class="hero-art"><img src="{asset}/concept/komainu/0.png" alt="{escape(t["komainu"])}" width="640" height="640" fetchpriority="high"></div>
  </div>
</section>
<section class="stratum s-1" aria-labelledby="news-title">{depth(64)}
  <div class="wrap"><h2 id="news-title">{escape(t["news"])}</h2><ul class="bento">{bento}</ul></div>
</section>
<section class="stratum s-2" aria-labelledby="how-title">{depth(32)}
  <div class="wrap">
    <div class="dig-head"><h2 id="how-title">{escape(t["how_title"])}</h2>{fossil}</div>
    <ol class="steps">{steps}</ol>
  </div>
</section>
<section class="stratum s-3" aria-label="{escape(t["splits"][0][0])}">{depth(0)}
  <div class="wrap">{splits}</div>
</section>
<section class="stratum s-4" aria-labelledby="road-title">{depth("−32")}
  <div class="wrap">
    <div class="road-head"><h2 id="road-title">{escape(t["road_title"])}</h2><p class="road-count">{t["road_count"]}</p></div>
    <ol class="road">{roadmap}</ol>
  </div>
</section>
<section class="stratum s-5" aria-labelledby="closing-title">{depth("−64")}
  <div class="wrap closing"><h2 id="closing-title">{escape(t["closing"])}</h2><div class="actions"><a class="btn btn-solid" href="{CURSEFORGE}">{ICONS["download"]}{escape(t["download"])}</a><a class="btn btn-line" href="guide.html">{escape(t["read"])}</a></div></div>
</section>
</main>
{site_footer(language, asset, asset_url("icon.png"), version, lang_options)}
</body></html>'''
