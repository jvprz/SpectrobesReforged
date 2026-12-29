"""The footer shared by the front page and every wiki guide."""
from html import escape
from locales import UI

CURSEFORGE = 'https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged'
DISCORD = 'https://discord.gg/zCSxWk4CtJ'
GITHUB = 'https://github.com/jvprz/SpectrobesReforged'
# Privacy-friendly page counter (no cookies). The script skips localhost previews.
ANALYTICS = '<script data-goatcounter="https://jprimee.goatcounter.com/count" async src="https://gc.zgo.at/count.js"></script>'
PARADE = ['komainu', 'aoi', 'zoza', 'nagu', 'vilar', 'segu', 'bartor', 'dongor']

F = {
'en': dict(tagline='Dig up the past. Awaken your companions.', download='Download on CurseForge', play='Play', explore='Explore', community='Community', project='Project',
           guide='Guide', start='Getting started', gallery='Gallery', species='Spectrobes', krawl='Krawl', report='Report an issue', news='What’s new', about='About', top='Back to top', license='MIT license', privacy='Anonymous visit counts with GoatCounter: no cookies or personal data.'),
'es': dict(tagline='Desentierra el pasado. Despierta a tus compañeros.', download='Descargar en CurseForge', play='Jugar', explore='Explorar', community='Comunidad', project='Proyecto',
           guide='Guía', start='Primeros pasos', gallery='Galería', species='Spectrobes', krawl='Krawl', report='Comunicar un problema', news='Novedades', about='Sobre el proyecto', top='Volver arriba', license='Licencia MIT', privacy='Contamos visitas de forma anónima con GoatCounter: sin cookies ni datos personales.'),
'fr': dict(tagline='Déterrez le passé. Éveillez vos compagnons.', download='Télécharger sur CurseForge', play='Jouer', explore='Explorer', community='Communauté', project='Projet',
           guide='Guide', start='Premiers pas', gallery='Galerie', species='Spectrobes', krawl='Krawl', report='Signaler un problème', news='Nouveautés', about='À propos', top='Haut de page', license='Licence MIT', privacy='Visites comptées anonymement avec GoatCounter : ni cookies ni données personnelles.'),
'de': dict(tagline='Grab die Vergangenheit aus. Erwecke deine Begleiter.', download='Auf CurseForge herunterladen', play='Spielen', explore='Entdecken', community='Community', project='Projekt',
           guide='Leitfaden', start='Erste Schritte', gallery='Galerie', species='Spectrobes', krawl='Krawl', report='Problem melden', news='Neuigkeiten', about='Über das Projekt', top='Nach oben', license='MIT-Lizenz', privacy='Anonyme Besuchszählung mit GoatCounter: keine Cookies, keine personenbezogenen Daten.'),
'it': dict(tagline='Dissotterra il passato. Risveglia i tuoi compagni.', download='Scarica su CurseForge', play='Gioca', explore='Esplora', community='Community', project='Progetto',
           guide='Guida', start='Primi passi', gallery='Galleria', species='Spectrobes', krawl='Krawl', report='Segnala un problema', news='Novità', about='Il progetto', top='Torna su', license='Licenza MIT', privacy='Visite contate in forma anonima con GoatCounter: niente cookie né dati personali.'),
'pt-BR': dict(tagline='Desenterre o passado. Desperte seus companheiros.', download='Baixar no CurseForge', play='Jogar', explore='Explorar', community='Comunidade', project='Projeto',
           guide='Guia', start='Primeiros passos', gallery='Galeria', species='Spectrobes', krawl='Krawl', report='Relatar um problema', news='Novidades', about='Sobre o projeto', top='Voltar ao topo', license='Licença MIT', privacy='Contamos visitas de forma anônima com o GoatCounter: sem cookies nem dados pessoais.'),
}

ARROW_UP = '<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V5m-6 6 6-6 6 6"/></svg>'
DOWNLOAD = '<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M12 4v11m-4-4 4 4 4-4M5 20h14"/></svg>'


def site_footer(language, asset, icon_url, version, language_options='', base=''):
    f = F[language]; ui = UI[language]
    parade = ''.join(f'<span class="sf-mon" style="--lines:url({asset}/concept/{key}/lines.png);--color:url({asset}/concept/{key}/0.png)" title="{key.capitalize()}"><i class="ink"></i><i class="paint"></i></span>' for key in PARADE)
    def column(title, links):
        return f'<div class="sf-col"><h2>{escape(title)}</h2>' + ''.join(f'<a href="{href}">{escape(label)}</a>' for label, href in links) + '</div>'
    columns = (column(f['play'], [('CurseForge', CURSEFORGE), (f['guide'], base + 'guide.html'), (f['start'], base + 'getting-started.html')])
               + column(f['explore'], [(f['gallery'], base + 'gallery.html'), (f['species'], base + 'spectrobes.html'), (f['krawl'], base + 'krawl.html')])
               + column(f['community'], [('Discord', DISCORD), ('GitHub', GITHUB), ('X · @SpectrobesMod', 'https://x.com/SpectrobesMod'), (f['report'], GITHUB + '/issues')])
               + column(f['project'], [(f['news'], base + 'upcoming.html'), (f['about'], base + 'about.html')]))
    select = ''
    if language_options:
        select = (f'<label class="sr-only" for="footer-language">{escape(ui["language"])}</label>'
                  f'<select id="footer-language" class="sf-select" onchange="try{{localStorage.setItem(&quot;spectrobes-language&quot;,this.selectedOptions[0].dataset.language)}}catch(e){{}}location.href=this.value">{language_options}</select>')
    return f'''<footer class="site-footer">
<div class="sf-parade" aria-hidden="true">{parade}</div>
<div class="sf-inner">
<div class="sf-top">
<div class="sf-brand"><a class="sf-logo" href="{base}index.html"><img src="{icon_url}" alt="" width="56" height="56"><span><b>Spectrobes</b><small>Reforged</small></span></a>
<p>{escape(f["tagline"])}</p><a class="sf-cta" href="{CURSEFORGE}">{DOWNLOAD}{escape(f["download"])}</a></div>
<nav class="sf-cols" aria-label="Spectrobes Reforged">{columns}</nav>
</div>
<div class="sf-bottom"><span>Spectrobes Reforged · {escape(version)} · {escape(f["license"])}</span><span class="sf-tools">{select}<a class="sf-top-link" href="#">{escape(f["top"])}{ARROW_UP}</a></span></div>
<p class="sf-disclaimer disclaimer">{escape(ui["disclaimer"])}</p>
<p class="sf-disclaimer sf-privacy"><a href="https://www.goatcounter.com/help/privacy">{escape(f["privacy"])}</a></p>
</div>
</footer>'''
