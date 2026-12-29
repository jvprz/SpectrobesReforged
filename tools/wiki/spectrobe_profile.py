"""A Spectrobe's own page: what it looks like, its numbers once, its evolution line and how to get it."""
from html import escape
from lineage import UI as LINE_UI, LOCALES, custom_parts, look_selector, load, upgrade_item

T = {
'en': dict(upgrades='Upgrades', found='Found in the {stone}, a mystery stone that sometimes comes out when you excavate a raw fossil of its element.', back='All Spectrobes', stats='Stats', note='Base → maximum, before training and fossil quality. “Per level” is how much the stat can grow each level.',
           stat='Stat', base='Base', max='Maximum', inc='Per level', hp='HP', attack='Attack', defense='Defense', speed='Speed', charge='Charge',
           line='Evolution line', obtain='How to get it', companion='As a companion', ability='Ability', scan='Scan radius', move='Move speed',
           charge_speed='Charge speed', support='Support', none='None', blocks='blocks',
           evolves='Evolves into {to}.', minerals=' It needs {n} minerals.', level=' It needs level {n}.', battles=' It needs {n} battles won.',
           soon='Evolves into {to}, which is not in the mod yet.',
           child='{name} is a {element} Child. It follows you as a companion and senses buried fossils and minerals.',
           adult='{name} is a {element} Adult, the evolved form of {child}. It fights beside you with its own attacks and ability.',
           get_child='Find a {element} raw fossil, excavate it and awaken the {name} fossil in the incubator. Where and how deep you dig decides which species a fossil becomes.',
           get_adult='Raise a {child} and evolve it.',
           care='Manage it from the Prizmod. It brings you Spectrobe minerals it finds on the ground; collect them before it eats them. Children cannot be hurt.',
           temporary='This species still uses temporary artwork.'),
'es': dict(upgrades='Mejoras', found='Salen de la {stone}, una piedra misteriosa que a veces aparece al excavar un fósil en bruto de su elemento.', back='Todos los Spectrobes', stats='Estadísticas', note='Base → máximo, antes del entrenamiento y la calidad del fósil. «Por nivel» es cuánto puede crecer la estadística en cada nivel.',
           stat='Estadística', base='Base', max='Máximo', inc='Por nivel', hp='Vida', attack='Ataque', defense='Defensa', speed='Velocidad', charge='Carga',
           line='Línea evolutiva', obtain='Cómo conseguirlo', companion='Como compañero', ability='Habilidad', scan='Radio de escaneo', move='Velocidad',
           charge_speed='Velocidad de carga', support='Apoyo', none='Ninguno', blocks='bloques',
           evolves='Evoluciona a {to}.', minerals=' Necesita {n} minerales.', level=' Necesita nivel {n}.', battles=' Necesita {n} combates ganados.',
           soon='Evoluciona a {to}, que aún no está en el mod.',
           child='{name} es una cría de elemento {element}. Te sigue como compañero y detecta fósiles y minerales enterrados.',
           adult='{name} es un adulto de elemento {element}, la forma evolucionada de {child}. Combate a tu lado con sus propios ataques y su habilidad.',
           get_child='Encuentra un fósil en bruto {element}, excávalo y despierta el fósil de {name} en la incubadora. Dónde y a qué profundidad caves decide qué especie sale.',
           get_adult='Cría un {child} y haz que evolucione.',
           care='Gestiónalo desde el Prizmod. Te trae los minerales de Spectrobe que encuentra en el suelo; recógelos antes de que se los coma. Las crías no reciben daño.',
           temporary='Esta especie aún usa recursos provisionales.'),
'fr': dict(upgrades='Améliorations', found='On les trouve dans la {stone}, une pierre mystère qui apparaît parfois en fouillant un fossile brut de son élément.', back='Tous les Spectrobes', stats='Statistiques', note='Base → maximum, avant entraînement et qualité du fossile. « Par niveau » indique de combien la statistique peut augmenter à chaque niveau.',
           stat='Statistique', base='Base', max='Maximum', inc='Par niveau', hp='PV', attack='Attaque', defense='Défense', speed='Vitesse', charge='Charge',
           line='Lignée d’évolution', obtain='Obtention', companion='En compagnon', ability='Capacité', scan='Rayon de détection', move='Vitesse',
           charge_speed='Vitesse de charge', support='Soutien', none='Aucun', blocks='blocs',
           evolves='Évolue en {to}.', minerals=' Il faut {n} minéraux.', level=' Il faut le niveau {n}.', battles=' Il faut {n} combats gagnés.',
           soon='Évolue en {to}, qui n’est pas encore dans le mod.',
           child='{name} est un Enfant d’élément {element}. Il vous suit en compagnon et repère les fossiles et minéraux enfouis.',
           adult='{name} est un Adulte d’élément {element}, la forme évoluée de {child}. Il combat à vos côtés avec ses propres attaques et sa capacité.',
           get_child='Trouvez un fossile brut {element}, fouillez-le et éveillez le fossile de {name} dans l’incubateur. L’endroit et la profondeur où vous creusez décident de l’espèce.',
           get_adult='Élevez un {child} et faites-le évoluer.',
           care='Gérez-le depuis le Prizmod. Il vous rapporte les minéraux Spectrobe trouvés au sol ; récupérez-les avant qu’il ne les mange. Les Enfants ne subissent pas de dégâts.',
           temporary='Cette espèce utilise encore des ressources provisoires.'),
'de': dict(upgrades='Upgrades', found='Sie stecken im {stone}, einem Rätselstein, der manchmal beim Ausgraben eines Rohfossils seines Elements auftaucht.', back='Alle Spectrobes', stats='Werte', note='Basis → Maximum, vor Training und Fossilqualität. „Pro Level“ ist, wie stark der Wert pro Level wachsen kann.',
           stat='Wert', base='Basis', max='Maximum', inc='Pro Level', hp='KP', attack='Angriff', defense='Verteidigung', speed='Tempo', charge='Laden',
           line='Entwicklungslinie', obtain='Erhalt', companion='Als Begleiter', ability='Fähigkeit', scan='Scanradius', move='Bewegungstempo',
           charge_speed='Ladetempo', support='Unterstützung', none='Keine', blocks='Blöcke',
           evolves='Entwickelt sich zu {to}.', minerals=' Benötigt {n} Mineralien.', level=' Benötigt Level {n}.', battles=' Benötigt {n} gewonnene Kämpfe.',
           soon='Entwickelt sich zu {to}, das noch nicht im Mod ist.',
           child='{name} ist ein Kind des Elements {element}. Es folgt dir als Begleiter und spürt vergrabene Fossilien und Mineralien auf.',
           adult='{name} ist ein Erwachsener des Elements {element}, die entwickelte Form von {child}. Es kämpft mit eigenen Angriffen und seiner Fähigkeit an deiner Seite.',
           get_child='Finde ein rohes {element}-Fossil, grabe es aus und erwecke das Fossil von {name} im Inkubator. Wo und wie tief du gräbst, bestimmt die Art.',
           get_adult='Ziehe ein {child} auf und entwickle es.',
           care='Verwalte es im Prizmod. Es bringt dir Spectrobe-Mineralien, die es am Boden findet; nimm sie, bevor es sie frisst. Kinder nehmen keinen Schaden.',
           temporary='Diese Art nutzt noch vorläufige Grafiken.'),
'it': dict(upgrades='Potenziamenti', found='Si trovano nella {stone}, una pietra misteriosa che a volte compare scavando un fossile grezzo del suo elemento.', back='Tutti gli Spectrobes', stats='Statistiche', note='Base → massimo, prima di allenamento e qualità del fossile. «Per livello» è quanto può crescere la statistica a ogni livello.',
           stat='Statistica', base='Base', max='Massimo', inc='Per livello', hp='PV', attack='Attacco', defense='Difesa', speed='Velocità', charge='Carica',
           line='Linea evolutiva', obtain='Come ottenerlo', companion='Come compagno', ability='Abilità', scan='Raggio di scansione', move='Velocità',
           charge_speed='Velocità di carica', support='Supporto', none='Nessuno', blocks='blocchi',
           evolves='Si evolve in {to}.', minerals=' Servono {n} minerali.', level=' Serve il livello {n}.', battles=' Servono {n} battaglie vinte.',
           soon='Si evolve in {to}, che non è ancora nel mod.',
           child='{name} è un Cucciolo di elemento {element}. Ti segue come compagno e rileva fossili e minerali sepolti.',
           adult='{name} è un Adulto di elemento {element}, la forma evoluta di {child}. Combatte al tuo fianco con attacchi e abilità propri.',
           get_child='Trova un fossile grezzo {element}, scavalo e risveglia il fossile di {name} nell’incubatrice. Dove e quanto in profondità scavi decide la specie.',
           get_adult='Alleva un {child} e fallo evolvere.',
           care='Gestiscilo dal Prizmod. Ti porta i minerali Spectrobe che trova a terra; raccoglili prima che li mangi. I Cuccioli non subiscono danni.',
           temporary='Questa specie usa ancora risorse provvisorie.'),
'pt-BR': dict(upgrades='Melhorias', found='Saem da {stone}, uma pedra misteriosa que às vezes aparece ao escavar um fóssil bruto do seu elemento.', back='Todos os Spectrobes', stats='Estatísticas', note='Base → máximo, antes do treino e da qualidade do fóssil. “Por nível” é quanto a estatística pode crescer a cada nível.',
           stat='Estatística', base='Base', max='Máximo', inc='Por nível', hp='Vida', attack='Ataque', defense='Defesa', speed='Velocidade', charge='Carga',
           line='Linha evolutiva', obtain='Como obter', companion='Como companheiro', ability='Habilidade', scan='Raio de escaneamento', move='Velocidade',
           charge_speed='Velocidade de carga', support='Suporte', none='Nenhum', blocks='blocos',
           evolves='Evolui para {to}.', minerals=' Precisa de {n} minerais.', level=' Precisa do nível {n}.', battles=' Precisa de {n} batalhas vencidas.',
           soon='Evolui para {to}, que ainda não está no mod.',
           child='{name} é um Filhote de elemento {element}. Segue você como companheiro e detecta fósseis e minerais enterrados.',
           adult='{name} é um Adulto de elemento {element}, a forma evoluída de {child}. Luta ao seu lado com ataques e habilidade próprios.',
           get_child='Encontre um fóssil bruto {element}, escave-o e desperte o fóssil de {name} na incubadora. Onde e a que profundidade você cava decide a espécie.',
           get_adult='Crie um {child} e faça-o evoluir.',
           care='Gerencie-o pelo Prizmod. Ele traz minerais Spectrobe que encontra no chão; recolha-os antes que ele os coma. Filhotes não sofrem dano.',
           temporary='Esta espécie ainda usa recursos provisórios.'),
}


def _line(key, chain, bundled, ui, t):
    items = []
    for stage, member in zip(['child', 'adult', 'evolved'], chain):
        label = escape(ui[stage])
        if member in bundled:
            current = ' aria-current="page"' if member == key else ''
            items.append(f'<li><a href="spectrobe-{member}.html"{current}><img src="__GALLERY_ASSETS__/{member}/0.png" alt="" width="72" height="72" loading="lazy">'
                         f'<span>{escape(member.capitalize())}</span><small>{label}</small></a></li>')
        else:
            items.append(f'<li class="is-missing"><span class="profile-line-empty" aria-hidden="true">?</span><span>{escape(member.capitalize())}</span>'
                         f'<small>{label} · {escape(ui["soon"])}</small></li>')
    return '<ol class="profile-line" role="list">' + ''.join(items) + '</ol>'


def spectrobe_profile(root, species, language, every, bundled):
    t = T[language]; ui = LINE_UI[language]; key = species['key']; name = key.capitalize()
    element = species['type'].capitalize(); stage = species.get('stage', 'child'); stats = species['stats']
    names = load(root / f'src/main/resources/assets/spectrobesreforged/lang/{LOCALES[language]}.json')
    child = next((s['key'] for s in bundled.values() if s.get('evolution', {}).get('to') == key), None)

    lead = t['adult' if stage == 'adult' else 'child'].format(name=name, element=element, child=(child or '?').capitalize())
    facts = []
    ability = names.get(f'spectrobesreforged.ability.{key}')
    if ability: facts.append((t['ability'], ability))
    facts.append((t['scan'], f"{species['range'] * 2} {t['blocks']}"))
    facts.append((t['move'], stats.get('move_speed', 0)))
    facts.append((t['charge_speed'], stats.get('charge_speed', 0)))
    support = [f"{t[field]} +{value}" for field, value in stats.get('support', {}).items() if value]
    facts.append((t['support'], ' · '.join(support) or t['none']))
    facts_html = ''.join(f'<div><dt>{escape(str(label))}</dt><dd>{escape(str(value))}</dd></div>' for label, value in facts)
    selector = look_selector(root, species, ui, names, custom_parts(root), ids=True)
    top = (f'<section class="profile-top">'
           f'<figure class="profile-look" data-form-card data-base="__GALLERY_ASSETS__/{key}/">'
           f'<img src="__GALLERY_ASSETS__/{key}/0.png" alt="{escape(name)}" width="240" height="240" data-form-image data-anim>'
           + (f'<figcaption>{selector}</figcaption>' if selector else '') + '</figure>'
           f'<div class="profile-summary"><p class="creature-badges"><span class="element-badge {species["type"]}">{escape(element)}</span>'
           f'<span class="profile-status">{escape(ui[stage])}</span></p><p class="profile-lead">{escape(lead)}</p>'
           f'<dl class="profile-facts">{facts_html}</dl></div></section>')

    rows = ''.join(f'<tr><th scope="row">{escape(t[field])}</th><td class="numeric">{stats[field]["base"]}</td><td class="numeric">{stats[field]["max"]}</td>'
                   f'<td class="numeric">+{stats[field]["increment"]}</td></tr>' for field in ['hp', 'attack', 'defense'])
    table = (f'<div class="profile-stats"><table><thead><tr><th scope="col">{escape(t["stat"])}</th><th scope="col">{escape(t["base"])}</th>'
             f'<th scope="col">{escape(t["max"])}</th><th scope="col">{escape(t["inc"])}</th></tr></thead><tbody>{rows}</tbody></table></div>')

    # The whole line, from its Child.
    first = key
    while True:
        parent = next((s['key'] for s in every.values() if s.get('evolution', {}).get('to') == first), None)
        if not parent: break
        first = parent
    chain = [first]
    while len(chain) < 3 and every.get(chain[-1], {}).get('evolution', {}).get('to'):
        chain.append(every[chain[-1]]['evolution']['to'])
    evolution = species.get('evolution', {}); target = evolution.get('to')
    sentence = ''
    if target and target in bundled:
        sentence = t['evolves'].format(to=f'<a href="spectrobe-{target}.html">{escape(target.capitalize())}</a>')
        for field, text in [('minerals_required', 'minerals'), ('level_required', 'level'), ('battles_required', 'battles')]:
            if evolution.get(field, 0) > 0: sentence += t[text].format(n=evolution[field])
    # A target that is not in the mod yet is already marked in the line itself.

    if stage == 'adult':
        get = t['get_adult'].replace('{child}', f'<a href="spectrobe-{child}.html">{escape(child.capitalize())}</a>') if child else ''
    else:
        get = escape(t['get_child'].format(name=name, element=element))

    body = ['# ' + name, f'<p class="profile-back"><a href="spectrobes.html">← {escape(t["back"])}</a></p>', top]
    if species.get('model_status', '').startswith('temporary'):
        body.append(f'<p class="profile-note">{escape(t["temporary"])}</p>')
    body += [f'## {t["stats"]} {{#statistics}}', table, f'<p class="profile-small">{escape(t["note"])}</p>',
             f'## {t["line"]} {{#evolution}}', _line(key, chain, bundled, ui, t) + (f'<p>{sentence}</p>' if sentence else ''),
             f'## {t["obtain"]} {{#obtaining}}', f'<p>{get}</p>']
    upgrades = [(form, kind) for form, owner, kind in custom_parts(root) if owner == key]
    if upgrades:
        rows = []
        for form, kind in upgrades:
            item = upgrade_item(key, kind)
            effect = names.get(f'tooltip.spectrobesreforged.part_{kind.lower()}', '').replace('%%', '%').replace('%s', name, 1).replace('%s', form.capitalize(), 1)
            rows.append(f'<li><img src="__GALLERY_ASSETS__/{key}/{item}.png" alt="" width="32" height="32">'
                        f'<span><strong>{escape(names.get("item.spectrobesreforged." + item, item))}</strong><small>{escape(effect)}</small></span></li>')
        stone = names.get('item.spectrobesreforged.mystery_stone_skull', '')
        stone_link = f'<a href="excavation.html#mystery-stones">{escape(stone)}</a>'
        body += [f'## {t["upgrades"]} {{#upgrades}}', '<ul class="profile-upgrades" role="list">' + ''.join(rows) + '</ul>',
                 '<p>' + escape(t['found'].format(stone=stone)).replace(escape(stone), stone_link, 1) + ' ' + escape(names.get('tooltip.spectrobesreforged.part_equip', '')) + '</p>']
    if stage == 'child':
        body += [f'## {t["companion"]} {{#behavior}}', f'<p>{escape(t["care"])}</p>']
    return '\n\n'.join(body)
