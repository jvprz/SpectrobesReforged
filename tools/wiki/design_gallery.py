"""Localized design gallery generated from the bundled creature geometry and textures."""
from pathlib import Path
from html import escape
import hashlib
import json
import shutil
from block_icons import BlockIcons

LABELS = {
'en': ['Current designs','Temporary models','Color variants','Static previews of the models and textures currently bundled with the mod.','These species still use temporary artwork; this is not their final design.'],
'es': ['Diseños actuales','Modelos provisionales','Variantes de color','Vistas estáticas de los modelos y texturas que incluye actualmente el mod.','Estas especies siguen usando recursos provisionales; no representan su diseño definitivo.'],
'fr': ['Designs actuels','Modèles provisoires','Variantes de couleur','Aperçus statiques des modèles et textures actuellement inclus dans le mod.','Ces espèces utilisent encore des ressources provisoires, et non leur design définitif.'],
'de': ['Aktuelle Designs','Vorläufige Modelle','Farbvarianten','Statische Vorschauen der derzeit im Mod enthaltenen Modelle und Texturen.','Diese Arten nutzen noch vorläufige Ressourcen, nicht ihr endgültiges Design.'],
'it': ['Design attuali','Modelli provvisori','Varianti di colore','Anteprime statiche dei modelli e delle texture attualmente inclusi nel mod.','Queste specie usano ancora risorse provvisorie, non il loro design definitivo.'],
'pt-BR': ['Designs atuais','Modelos provisórios','Variantes de cor','Prévias estáticas dos modelos e texturas incluídos atualmente no mod.','Estas espécies ainda usam recursos provisórios, não o design definitivo.']}

PORTRAITS = {'en':'Prizmod icons','es':'Iconos del Prizmod','fr':'Icônes du Prizmod','de':'Prizmod-Symbole','it':'Icone Prizmod','pt-BR':'Ícones do Prizmod'}
KOMAINU_ANIMATIONS = {'en': 'Komainu: handmade walking, running, curiosity, sitting, happiness, eating and independent blinking animations; carried minerals attach to the mouth. Static preview. Experimental companion playtest.', 'es': 'Komainu: animaciones hechas a mano para caminar, correr, investigar, sentarse, alegrarse, comer y parpadear de forma independiente; lleva los minerales en la boca. Vista estática. Prueba experimental de compañeros.', 'fr': 'Komainu : animations artisanales de marche, course, curiosité, assise, joie, repas et clignement indépendant ; minerais portés dans la bouche. Aperçu statique. Test expérimental des compagnons.', 'de': 'Komainu: handgemachte Animationen für Gehen, Rennen, Neugier, Sitzen, Freude, Fressen und unabhängiges Blinzeln; Mineralien werden im Maul getragen. Statische Vorschau. Experimenteller Begleitertest.', 'it': 'Komainu: animazioni fatte a mano per camminata, corsa, curiosità, seduta, felicità, pasto e battito delle palpebre indipendente; minerali trasportati in bocca. Anteprima statica. Prova sperimentale dei compagni.', 'pt-BR': 'Komainu: animações feitas à mão para andar, correr, investigar, sentar, demonstrar alegria, comer e piscar de forma independente; minerais carregados na boca. Prévia estática. Teste experimental de companheiros.'}
KOMAINU_NEW_EXPRESSIONS = {'en': 'New experimental clips: occasional playful hop and mouth movement synchronized with its cry. Happy now includes its own eye expression.', 'es': 'Nuevas animaciones experimentales: salto juguetón ocasional y movimiento de boca sincronizado con su grito. La alegría incluye ahora su propia expresión de ojos.', 'fr': 'Nouvelles animations expérimentales : petit saut occasionnel et bouche synchronisée avec le cri. La joie possède sa propre expression des yeux.', 'de': 'Neue experimentelle Animationen: gelegentlicher spielerischer Sprung und Mundbewegung zum Ruf. Freude hat einen eigenen Augenausdruck.', 'it': 'Nuove animazioni sperimentali: salto giocoso occasionale e bocca sincronizzata con il verso. La felicità include una propria espressione degli occhi.', 'pt-BR': 'Novas animações experimentais: salto brincalhão ocasional e boca sincronizada com o grito. A alegria inclui sua própria expressão dos olhos.'}
ZOZA_ANIMATIONS = {
'en':'Includes idle, walking and scanning animations. The gallery shows a static pose.',
'es':'Incluye animaciones de reposo, movimiento y escaneo. La galería muestra una pose estática.',
'fr':'Comprend les animations de repos, de marche et de détection. La galerie montre une pose statique.',
'de':'Mit Ruhe-, Lauf- und Suchanimationen. Die Galerie zeigt eine statische Pose.',
'it':'Include animazioni di riposo, camminata e scansione. La galleria mostra una posa statica.',
'pt-BR':'Inclui animações de repouso, movimento e busca. A galeria mostra uma pose estática.'}

NAGU_ANIMATIONS = {'en': 'Nagu has its own model, three color variants and Prizmod portraits. Includes walking, running, curiosity, happiness, eating, jumping, blinking and cry animations; carried minerals attach to its mouth. Static preview.', 'es': 'Nagu tiene modelo propio, tres variantes de color y retratos para el Prizmod. Incluye animaciones de caminar, correr, curiosidad, alegría, comer, saltar, parpadear y gritar; lleva los minerales en la boca. Vista estática.', 'fr': 'Nagu possède son propre modèle, trois variantes de couleur et des portraits Prizmod. Animations de marche, course, curiosité, joie, repas, saut, clignement et cri ; minerais portés dans la bouche. Aperçu statique.', 'de': 'Nagu hat ein eigenes Modell, drei Farbvarianten und Prizmod-Porträts. Animationen für Gehen, Rennen, Neugier, Freude, Fressen, Springen, Blinzeln und Rufen; Mineralien werden im Maul getragen. Statische Vorschau.', 'it': 'Nagu ha un modello proprio, tre varianti di colore e ritratti Prizmod. Animazioni di camminata, corsa, curiosità, felicità, pasto, salto, battito delle palpebre e verso; trasporta minerali in bocca. Anteprima statica.', 'pt-BR': 'Nagu tem modelo próprio, três variantes de cor e retratos Prizmod. Animações de caminhada, corrida, curiosidade, alegria, refeição, salto, piscar e grito; carrega minerais na boca. Prévia estática.'}

AOI_ANIMATIONS = {'en': 'Aoi has its own model, three color variants and Prizmod portraits. Includes idle, walking, running, scanning, curiosity, happiness, eating, carrying, jumping and blinking animations. Static preview.', 'es': 'Aoi tiene modelo propio, tres variantes de color y retratos para el Prizmod. Incluye animaciones de reposo, caminar, correr, escanear, curiosidad, alegría, comer, transportar, saltar y parpadear. Vista estática.', 'fr': 'Aoi possède son propre modèle, trois variantes de couleur et des portraits Prizmod. Animations de repos, marche, course, détection, curiosité, joie, repas, transport, saut et clignement. Aperçu statique.', 'de': 'Aoi hat ein eigenes Modell, drei Farbvarianten und Prizmod-Porträts. Animationen für Ruhe, Gehen, Rennen, Suchen, Neugier, Freude, Fressen, Tragen, Springen und Blinzeln. Statische Vorschau.', 'it': 'Aoi ha un modello proprio, tre varianti di colore e ritratti Prizmod. Animazioni di riposo, camminata, corsa, scansione, curiosità, felicità, pasto, trasporto, salto e battito delle palpebre. Anteprima statica.', 'pt-BR': 'Aoi tem modelo próprio, três variantes de cor e retratos Prizmod. Animações de repouso, caminhada, corrida, busca, curiosidade, alegria, refeição, transporte, salto e piscar. Prévia estática.'}

def load(path): return json.loads(path.read_text(encoding='utf-8-sig'))

def geometry(root, key, texture, family="spectrobe", pose=None):
    """Bake Bedrock cuboids with GeckoLib 4's handedness, UVs and pivot order.

    pose optionally maps bone names to animation offsets ({'rotation','position','scale'}),
    applied like GeckoLib: scale and rotate around the pivot, then move the bone."""
    import math
    geo=load(root/f'src/main/resources/assets/spectrobesreforged/geo/entity/{family}/{key}.geo.json')['minecraft:geometry'][0]
    width=geo['description']['texture_width'];height=geo['description']['texture_height']
    bones={b['name']:b for b in geo['bones']};quads=[];pose=pose or {}
    def rotations(node,motion=None):
        pivot=node.get('pivot',[0,0,0]);pivot=[-pivot[0],pivot[1],pivot[2]];motion=motion or {}
        out=[]
        scale=motion.get('scale')
        if scale and any(abs(s-1)>1e-9 for s in scale):out.append({'scale':scale,'origin':pivot})
        extra=motion.get('rotation',[0,0,0])
        out+=[{'axis':axis,'angle':(angle+delta)*(-1 if axis!='z' else 1),'origin':pivot}
              for axis,angle,delta in zip('xyz',node.get('rotation',[0,0,0]),extra) if angle+delta]
        position=motion.get('position')
        if position and any(position):out.append({'translate':[-position[0],position[1],position[2]]})
        return out
    for bone in bones.values():
        chain=[];current=bone;seen=set()
        while current:
            if current['name'] in seen: raise ValueError('Cyclic geometry bones')
            seen.add(current['name']);chain+=rotations(current,pose.get(current['name']));current=bones.get(current.get('parent'))
        if bone.get('neverRender'):continue
        for cube in bone.get('cubes',[]):
            ox,y,z=cube['origin'];dx,dy,dz=cube['size'];x=-ox-dx
            inflate=cube.get('inflate',bone.get('inflate',0));X=x+dx+inflate;Y=y+dy+inflate;Z=z+dz+inflate
            x-=inflate;y-=inflate;z-=inflate
            vertices={'west':[(x,Y,Z),(x,Y,z),(x,y,Z)],'east':[(X,Y,z),(X,Y,Z),(X,y,z)],
                'north':[(x,Y,z),(X,Y,z),(x,y,z)],'south':[(X,Y,Z),(x,Y,Z),(X,y,Z)],
                'up':[(x,Y,Z),(X,Y,Z),(x,Y,z)],'down':[(x,y,z),(X,y,z),(x,y,Z)]}
            normals={'west':[-1,0,0],'east':[1,0,0],'north':[0,0,-1],'south':[0,0,1],'up':[0,1,0],'down':[0,-1,0]}
            uv=cube.get('uv',[0,0]);box=isinstance(uv,list);mirror=bool(cube.get('mirror',False))
            if box:
                u,v=uv;w,h,d=map(math.floor,(dx,dy,dz))
                rect={'west':[u+d+w,v+d,d,h],'east':[u,v+d,d,h],'north':[u+d,v+d,w,h],
                    'south':[u+d+w+d,v+d,w,h],'up':[u+d,v+d,w,-d],'down':[u+d+w,v+d,w,-d]}
            else:rect={face:[*spec['uv'],*spec['uv_size']] for face,spec in uv.items()}
            transforms=rotations(cube)+chain+[{'axis':'y','angle':180,'origin':[0,0,0]}]
            zero=BlockIcons.rotate([0,0,0],transforms)
            for face,r in rect.items():
                actual=({'west':'east','east':'west'}.get(face,face) if mirror else face)
                if mirror and not box:actual={'up':'down','down':'up'}.get(actual,actual)
                normal=normals[face].copy()
                if mirror:normal[0]*=-1
                normal=[n-o for n,o in zip(BlockIcons.rotate(normal,transforms),zero)]
                # Coplanar front/back faces (Shakin's fins) must never overdraw
                # each other with conflicting UVs. Match runtime face culling.
                facing=normal[0]*.612372+normal[1]*.5+normal[2]*.612372
                if facing<=1e-8:
                    # A zero-thickness sheet with only one mapped face uses that
                    # same texture from behind (e.g. Grilda's crest and claws).
                    opposite,depth={'east':('west',dx),'west':('east',dx),
                                    'north':('south',dz),'south':('north',dz),
                                    'up':('down',dy),'down':('up',dy)}[face]
                    if facing>=-1e-8 or depth+2*inflate!=0 or opposite in rect:continue
                    normal=[-v for v in normal]
                u,v,uw,vh=r
                if not mirror:u,uw=u+uw,-uw
                points=[BlockIcons.rotate(p,transforms) for p in vertices[actual]]
                quads.append({'points':points,'uv':[u*16/width,v*16/height,(u+uw)*16/width,(v+vh)*16/height],
                    'rotation':0 if box else uv[face].get('uv_rotation',0),
                    'texture':'spectrobesreforged:'+texture,'shade':.75+.25*max(0,normal[1])})
    return {'textures':{},'elements':[],'quads':quads}

def copy_gallery(root, output):
    from animated import IdleRenderer
    renderer=BlockIcons(root);cache={};idle=IdleRenderer(root)
    for p in sorted((root/'src/main/resources/data/spectrobesreforged/entity/spectrobe').glob('*.json')):
        species=load(p);key=species['key']
        # Match SpectrobeModel's actual runtime path, including legacy JSON path typos.
        for color in range(len(species['textures'])):
            texture=f'entity/spectrobe/{key}/{key}_color_{color}'
            if not renderer.resource('spectrobesreforged:'+texture,'textures','.png').is_file(): continue
            model=geometry(root,key,texture)
            digest=hashlib.sha256(json.dumps([{k:v for k,v in q.items() if k!='texture'} for q in model['quads']],sort_keys=True).encode()+renderer.texture('spectrobesreforged:'+texture).tobytes()).hexdigest()
            target=output/key/(str(color)+'.png');target.parent.mkdir(parents=True,exist_ok=True)
            icon_name=key+('' if color==0 else '_color_'+str(color))+'.png'
            icon=root/'src/main/resources/assets/spectrobesreforged/textures/gui/icons'/icon_name
            if icon.is_file():shutil.copy2(icon,output/key/('icon_'+str(color)+'.png'))
            if digest in cache: shutil.copy2(cache[digest],target)
            else: renderer.render(model,target,size=160);cache[digest]=target
            idle.render('spectrobe',key,texture,target.with_suffix('.webp'))
    for p in sorted((root/'src/main/resources/data/spectrobesreforged/entity/krawl').glob('*.json')):
        species=load(p);key=species['key']
        renderer.render(geometry(root,key,'entity/krawl/'+key,family='krawl'),output/'krawl'/(key+'.png'),size=160)
        idle.render('krawl',key,'entity/krawl/'+key,output/'krawl'/(key+'.webp'))

    from lineage import render_parts
    render_parts(root,renderer,output)
    medals=output/'medals';medals.mkdir(parents=True,exist_ok=True)
    for name in ['crown','coop']:
        shutil.copy2(root/f'src/main/resources/assets/spectrobesreforged/textures/gui/medals/{name}.png',medals/(name+'.png'))


GALLERY_UI = {
'en': dict(sketch='Sketch', model='Model', all='All', height='Height', width='Width', length='Length', blocks='blocks', short='bl.', variants='Colors', final='Final design', temporary='Temporary model', profile='View profile', compare='Sketch or model', show_models='Show models', no='No.', child='Child', choose='Pick any sheet to study it here.'),
'es': dict(sketch='Boceto', model='Modelo', all='Todas', height='Alto', width='Ancho', length='Largo', blocks='bloques', short='bl.', variants='Colores', final='Diseño definitivo', temporary='Modelo provisional', profile='Ver ficha', compare='Boceto o modelo', show_models='Ver modelos', no='N.º', child='Cría', choose='Elige cualquier lámina para estudiarla aquí.'),
'fr': dict(sketch='Croquis', model='Modèle', all='Toutes', height='Hauteur', width='Largeur', length='Longueur', blocks='blocs', short='bl.', variants='Couleurs', final='Design définitif', temporary='Modèle provisoire', profile='Voir la fiche', compare='Croquis ou modèle', show_models='Voir les modèles', no='N°', child='Enfant', choose='Choisissez une planche pour l’étudier ici.'),
'de': dict(sketch='Skizze', model='Modell', all='Alle', height='Höhe', width='Breite', length='Länge', blocks='Blöcke', short='Bl.', variants='Farben', final='Endgültiges Design', temporary='Vorläufiges Modell', profile='Steckbrief ansehen', compare='Skizze oder Modell', show_models='Modelle zeigen', no='Nr.', child='Kind', choose='Wähle ein Blatt, um es hier zu betrachten.'),
'it': dict(sketch='Bozzetto', model='Modello', all='Tutte', height='Altezza', width='Larghezza', length='Lunghezza', blocks='blocchi', short='bl.', variants='Colori', final='Design definitivo', temporary='Modello provvisorio', profile='Vedi la scheda', compare='Bozzetto o modello', show_models='Mostra modelli', no='N.', child='Cucciolo', choose='Scegli una tavola per studiarla qui.'),
'pt-BR': dict(sketch='Esboço', model='Modelo', all='Todas', height='Altura', width='Largura', length='Comprimento', blocks='blocos', short='bl.', variants='Cores', final='Design definitivo', temporary='Modelo provisório', profile='Ver ficha', compare='Esboço ou modelo', show_models='Mostrar modelos', no='Nº', child='Filhote', choose='Escolha qualquer prancha para estudá-la aqui.'),
}

_SIZES = {}
def _sizes(root):
    if str(root) not in _SIZES:
        from concept_sheets import sizes
        _SIZES[str(root)] = sizes(root)
    return _SIZES[str(root)]


def _number(value, language):
    text = f'{value:g}'
    return text if language == 'en' else text.replace('.', ',')


def _notes(key, language):
    notes = []
    if key in {'komainu', 'spiko'}: notes.append(KOMAINU_ANIMATIONS[language].replace('Komainu', key.title()) + ' ' + KOMAINU_NEW_EXPRESSIONS[language])
    if key in {'nagu', 'dongor'}: notes.append(NAGU_ANIMATIONS[language].replace('Nagu', key.capitalize()))
    if key in {'aoi', 'bartor', 'tenkro', 'kubaku', 'grilda'}: notes.append(AOI_ANIMATIONS[language].replace('Aoi', key.capitalize()))
    if key == 'zoza': notes.append(ZOZA_ANIMATIONS[language])
    return ' '.join(notes)


def _model(folder, variant=0, extra=''):
    return (f'<span class="bp-model"{extra} style="--lines:url(__WIKI_ASSETS__/concept/{folder}/lines.png);--color:url(__WIKI_ASSETS__/concept/{folder}/{variant}.png)">'
            '<i class="bp-ink"></i><i class="bp-paint"></i></span>')


def _species(root):
    out = [load(p) for p in (root / 'src/main/resources/data/spectrobesreforged/entity/spectrobe').glob('*.json')]
    return sorted(out, key=lambda s: s.get('id', 999))


def _temporary(s):
    return s.get('model_status', '').startswith('temporary')


def gallery(root, language):
    labels = LABELS[language]; g = GALLERY_UI[language]; sizes = _sizes(root)
    species = [s for s in _species(root) if s['key'] in sizes]

    def card(s):
        key = s['key']; info = sizes[key]; pending = _temporary(s); element = s.get('type', '')
        data = {'key': key, 'name': key.capitalize(), 'no': f'{s.get("id", 0):02d}', 'element': element,
                'status': g['temporary'] if pending else g['final'], 'h': _number(info['height'], language),
                'w': _number(info['width'], language), 'l': _number(info['length'], language),
                'variants': str(info['variants']), 'note': _notes(key, language), 'profile': f'spectrobe-{key}.html'}
        attrs = ' '.join(f'data-{k}="{escape(v, quote=True)}"' for k, v in data.items())
        return (f'<a class="bp-card{" bp-temporary" if pending else ""}" id="species-{key}" href="spectrobe-{key}.html" {attrs}>'
                f'<span class="bp-sheet">{_model(key)}<i class="plot"></i><span class="bp-card-no">{escape(g["no"])} {data["no"]}</span>'
                f'<span class="bp-card-h">{data["h"]} {escape(g["short"])}</span></span>'
                f'<span class="bp-card-foot"><b>{escape(data["name"])}</b><span class="bp-dot {element}" title="{element.capitalize()}"></span></span></a>')

    finished = [card(s) for s in species if not _temporary(s)]
    temporary = [card(s) for s in species if _temporary(s)]
    first = next((s for s in species if s['key'] == 'komainu'), species[0]); key = first['key']; info = sizes[key]
    element = first.get('type', ''); no = f'{first.get("id", 0):02d}'
    variants = ''.join(f'<button type="button" class="bp-variant" data-variant="{i}" aria-pressed="{str(i == 0).lower()}" aria-label="{escape(g["variants"])} {i + 1}">'
                       f'<img src="__WIKI_ASSETS__/concept/{key}/{i}.png" alt="" width="44" height="44"></button>' for i in range(info['variants']))
    dims = ''.join(f'<div><dt>{escape(g[label])}</dt><dd><span data-bp="{field}">{_number(info[label], language)}</span> <small>{escape(g["blocks"])}</small></dd></div>'
                   for label, field in (('height', 'h'), ('width', 'w'), ('length', 'l')))
    viewer = (f'<section class="bp-viewer" data-bp-viewer aria-live="polite">'
              f'<div class="bp-stage" style="--reveal:50%"><span class="bp-cap"><b>Fig. <span data-bp="no">{no}</span></b> · <span data-bp="name">{key.capitalize()}</span></span>'
              f'<span class="bp-axis"><span><span data-bp="h">{_number(info["height"], language)}</span> {escape(g["short"])}</span></span>'
              f'<div class="bp-figure">{_model(key, 0, " data-bp-model")}<span class="bp-split" aria-hidden="true"><i></i></span></div><i class="plot"></i>'
              f'<span class="bp-corner bp-corner-l">{escape(g["sketch"])}</span><span class="bp-corner bp-corner-r">{escape(g["model"])}</span>'
              f'<input class="bp-range" type="range" min="0" max="100" value="50" aria-label="{escape(g["compare"])}"></div>'
              f'<div class="bp-info"><p class="bp-no">{escape(g["no"])} <span data-bp="no">{no}</span></p><h2 class="bp-name" data-bp="name">{key.capitalize()}</h2>'
              f'<p class="bp-tags"><span class="element-badge {element}" data-bp-element>{element.capitalize()}</span><span class="bp-tag">{escape(g["child"])}</span>'
              f'<span class="bp-tag" data-bp="status">{escape(g["final"])}</span></p>'
              f'<dl class="bp-dims">{dims}</dl>'
              f'<p class="bp-label">{escape(g["variants"])}</p><div class="bp-variants" data-bp-variants data-label="{escape(g["variants"], quote=True)}">{variants}</div>'
              f'<p class="bp-note" data-bp="note">{escape(_notes(key, language))}</p>'
              f'<a class="bp-profile" data-bp-profile href="spectrobe-{key}.html">{escape(g["profile"])} →</a><p class="bp-choose">{escape(g["choose"])}</p></div>'
              '</section>')
    buttons = []
    for f in ['all', 'corona', 'aurora', 'flash']:
        dot = '' if f == 'all' else f'<i class="bp-dot {f}"></i>'
        buttons.append(f'<button type="button" class="bp-filter" data-filter="{f}" aria-pressed="{str(f == "all").lower()}">{dot}{escape(g["all"] if f == "all" else f.capitalize())}</button>')
    filters = ('<div class="bp-filters" role="toolbar">' + ''.join(buttons)
               + f'<label class="bp-switch"><input type="checkbox" data-bp-models><span>{escape(g["show_models"])}</span></label></div>')
    # Lives inside the Spectrobes page under its own section heading, so its groups are subsections.
    result = (labels[3] + '\n\n' + viewer + '\n\n' + filters + '\n\n### ' + labels[0] + ' {#current-designs}\n\n<div class="bp-grid">' + ''.join(finished) + '</div>')
    if temporary:
        result += '\n\n### ' + labels[1] + ' {#temporary-designs}\n\n' + labels[4] + '\n\n<div class="bp-grid bp-grid-temporary">' + ''.join(temporary) + '</div>'
    return result


def krawl_gallery(root, language):
    g = GALLERY_UI[language]; sizes = _sizes(root); cards = []
    for p in sorted((root / 'src/main/resources/data/spectrobesreforged/entity/krawl').glob('*.json')):
        species = load(p); key = species['key']; element = species['element']; info = sizes.get('krawl-' + key)
        if not info: continue
        cards.append(f'<a class="bp-card bp-krawl" data-krawl="{key}" href="krawl-{key.replace('_', '-')}.html"><span class="bp-sheet">{_model("krawl-" + key)}'
                     f'<span class="bp-card-h">{_number(info["height"], language)} {escape(g["short"])}</span></span>'
                     f'<span class="bp-card-foot"><b>{escape(species["name"])}</b><span class="bp-dot {element}" title="{element.capitalize()}"></span></span></a>')
    return '<div class="bp-grid bp-grid-krawl">' + ''.join(cards) + '</div>'
