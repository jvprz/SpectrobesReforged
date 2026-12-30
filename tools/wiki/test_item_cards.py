"""Integration checks for illustrated recipes across current wiki editions."""
from pathlib import Path
import unittest
import test_build
from locales import LANGUAGE_NAMES

class IllustratedRecipesTest(unittest.TestCase):
    setUpClass = classmethod(test_build.WikiEditionsTest.setUpClass.__func__)
    tearDownClass = classmethod(test_build.WikiEditionsTest.tearDownClass.__func__)
    def test_all_bundled_recipes_are_displayed_in_every_current_language(self):
        expected={p.stem for p in (Path(__file__).resolve().parents[2]/'src/main/resources/data/spectrobesreforged/recipe').glob('*.json')}
        import re
        for language in LANGUAGE_NAMES:
            folder=self.output if language=='en' else self.output/language
            pages=''.join((folder/(slug+'.html')).read_text(encoding='utf-8') for slug in ['getting-started','prizmod','minerals','awakening','vortices'])
            shown=set(re.findall(r'data-recipe="([^"]+)"',pages))
            self.assertEqual(expected,shown,language)
            self.assertNotIn('__ITEM_ASSETS__',pages)
            self.assertIn('image',pages)

    def test_tools_and_results_have_local_sprites_and_nine_crafting_slots(self):
        from html.parser import HTMLParser
        class Cards(HTMLParser):
            def __init__(self):super().__init__();self.slots=0;self.cards=0
            def handle_starttag(self,tag,attrs):
                attrs=dict(attrs)
                self.slots+=attrs.get('class')=='craft-slot'
                self.cards+='data-recipe' in attrs
        for language in LANGUAGE_NAMES:
            folder=self.output if language=='en' else self.output/language
            parser=Cards()
            text=(folder/'getting-started.html').read_text(encoding='utf-8')
            parser.feed(text)
            self.assertEqual(3,parser.cards)
            self.assertEqual(27,parser.slots)
            # The tool tables live on the Excavate guide.
            tools=(folder/'excavation.html').read_text(encoding='utf-8')
            for tool in ['drill','blower','recovery','piton','fire','water','vacuum','blower_s','giga','blast']:
                self.assertIn('/item/excavation/'+tool+'.png',tools)

    def test_block_recipes_use_local_transparent_model_renders(self):
        from PIL import Image
        for namespace, key in [('spectrobesreforged','excavation_table'),('minecraft','glass'),('minecraft','oak_planks')]:
            with Image.open(self.output/'assets/items/rendered'/namespace/(key+'.png')) as icon:
                self.assertEqual((64,64),icon.size)
                self.assertEqual('RGBA',icon.mode)
                self.assertEqual((0,255),icon.getchannel('A').getextrema())
        for language in LANGUAGE_NAMES:
            folder=self.output if language=='en' else self.output/language
            page=(folder/'getting-started.html').read_text(encoding='utf-8')
            for key in ['excavation_table']:
                self.assertIn('/rendered/spectrobesreforged/'+key+'.png',page)
            self.assertIn('/item/incubator.png',page)
            self.assertNotIn('/rendered/spectrobesreforged/incubator.png',page)
            self.assertNotIn('calibrated_sculk_sensor',page)
            self.assertIn('/rendered/minecraft/glass.png',page)

    def test_concept_renders_exist_for_every_finished_child(self):
        for key in ['komainu','spiko','zoza','nagu','dongor','aoi','bartor','tenkro','kubaku','grilda','samukabu','kasumi','mossari','harumi','gejio','danawa','mesa']:
            for file in ['lines.png','0.png','2.png']:
                self.assertTrue((self.output/'assets/concept'/key/file).is_file(),key+file)

    def test_grouped_navigation_has_four_sections_and_one_active_guide(self):
        import re
        for language in LANGUAGE_NAMES:
            folder=self.output if language=='en' else self.output/language
            page=(folder/'spectrobes.html').read_text(encoding='utf-8')
            nav=re.search(r'<nav class="guide-nav".*?</nav>',page,re.S)[0]
            self.assertEqual(4,nav.count('class="nav-group"'))
            self.assertEqual(1,nav.count('aria-current="page"'))
            self.assertEqual(17,len(re.findall('<a href=',nav)))
            self.assertIn('spectrobes.html" aria-current="page"',nav)

    def test_krawl_gallery_uses_all_eight_real_designs_in_every_language(self):
        for language in LANGUAGE_NAMES:
            folder=self.output if language=='en' else self.output/language
            page=(folder/'krawl.html').read_text(encoding='utf-8')
            keys=[f.stem for f in sorted((Path(__file__).resolve().parents[2]/'src/main/resources/data/spectrobesreforged/entity/krawl').glob('*.json'))]
            # Every Krawl appears in its family card; a second form (swar_flash) shares its base's row behind a button.
            forms=[k for k in keys if any(k.startswith(o+'_') for o in keys)]
            self.assertEqual(len(keys)-len(forms),page.count('data-family-member'))
            self.assertEqual(len(forms)*2,page.count('data-href="krawl-'))
            for key in keys:
                self.assertIn('/gallery/krawl/'+key+'.png',page)
                self.assertTrue((self.output/'assets/concept'/('krawl-'+key)/'0.png').is_file())

    def test_evolution_lines_show_every_child_and_each_part_render(self):
        import json
        root=Path(__file__).resolve().parents[2]
        data=root/'src/main/resources/data/spectrobesreforged/entity/spectrobe'
        species=[json.loads(f.read_text(encoding='utf-8')) for f in data.glob('*.json')]
        children=[s for s in species if s.get('stage','child')=='child']
        for language in LANGUAGE_NAMES:
            folder=self.output if language=='en' else self.output/language
            page=(folder/'spectrobes.html').read_text(encoding='utf-8')
            self.assertEqual(len(children),page.count('class="species-line"'))
            self.assertEqual(len(species),page.count('data-form-card'))
        for part,owner in [('spincher','spikan'),('spinker','spikan'),('zozitike','zozane'),('zozitank','zozane'),('shasharp','shakor'),('shaspear','shakor'),('komahalo','komanoto'),('komarupin','komanoto')]:
            kind='attack' if part in ('spincher','zozitike','shasharp','komahalo') else 'defense'
            self.assertTrue((self.output/'assets/gallery'/owner/f'{owner}_{kind}_upgrade.png').is_file(),part)
            for color in range(3):
                self.assertTrue((self.output/'assets/gallery'/owner/f'{part}_{color}.png').is_file(),part)
        spikan=(self.output/'es/spectrobe-spikan.html').read_text(encoding='utf-8')
        self.assertIn('Mejora de ataque de Spikan',spikan)
        self.assertIn('transforma a Spikan en Spincher',spikan)

if __name__=='__main__': unittest.main()
