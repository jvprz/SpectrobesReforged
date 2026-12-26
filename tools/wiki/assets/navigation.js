/* Edition controls must describe the loaded page, including after browser Back/Forward. */
'use strict';
const editionSelects = [...document.querySelectorAll('select[data-navigate]')];
function rememberedLanguage() {
  try { return sessionStorage.getItem('wiki-language'); } catch (_) { return null; }
}
function rememberLanguage(language) {
  try { sessionStorage.setItem('wiki-language', language); } catch (_) { /* Storage is optional. */ }
}
function syncEditions() {
  const language = document.documentElement.lang;
  const archived = document.body.dataset.archived === 'true';
  if (!archived) rememberLanguage(language);
  editionSelects.forEach(select => {
    const current = [...select.options].find(option => option.defaultSelected);
    if (current) select.value = current.value;
  });
  // Historical editions are English-only; returning to Current preserves the last chosen language.
  if (archived) {
    const preferred = rememberedLanguage() || language;
    const target = [...document.querySelector('#language').options].find(option =>
      option.dataset.language === preferred && !option.defaultSelected);
    const currentVersion = document.querySelector('#version option[data-current="true"]');
    if (target && currentVersion) {
      currentVersion.value = target.value;
      const original = currentVersion.dataset.originalLabel || currentVersion.textContent;
      currentVersion.dataset.originalLabel = original;
      currentVersion.textContent = original.replace(/ · English$/, '') + ' · ' + target.textContent;
    }
  }
}
syncEditions();
window.addEventListener('pageshow', syncEditions);
editionSelects.forEach(select => {
  select.addEventListener('change', () => {
    const option = select.selectedOptions[0];
    if (!option || !option.value) return;
    if (select.id === 'language') rememberLanguage(option.dataset.language);
    if (select.id === 'language') { try { localStorage.setItem('spectrobes-language', option.dataset.language); } catch (_) { /* optional */ } }
    window.location.assign(option.value);
  });
});
// Header navigation is an accessible drawer; reading stays centered on the page.
// Where the Popover API exists the drawer lives in the top layer: the browser draws its ::backdrop over
// everything and the rest of the page is made inert. Older browsers keep the backdrop button and a focus loop.
const menuButton = document.querySelector('#wiki-menu-toggle');
const drawer = document.querySelector('#wiki-navigation');
const closeButton = document.querySelector('#wiki-menu-close');
const backdrop = document.querySelector('#wiki-nav-backdrop');
const guideMenu = document.querySelector('.guide-menu');
if (menuButton && drawer && closeButton && backdrop) {
  document.documentElement.classList.add('wiki-enhanced');
  menuButton.hidden = false;
  if (guideMenu) guideMenu.open = true;
  drawer.setAttribute('role', 'dialog');
  const topLayer = Object.hasOwn(HTMLElement.prototype, 'popover');
  if (topLayer) drawer.setAttribute('popover', 'manual');
  const isOpen = () => document.body.dataset.menuOpen === 'true';
  // Everything outside the drawer: header, footer and the rest of the page shell.
  const outside = () => [...document.body.children, ...drawer.parentElement.children]
    .filter(element => element !== drawer && !element.contains(drawer) && element.tagName !== 'SCRIPT');
  async function setMenu(open, restoreFocus = true) {
    if (open === isOpen()) return;
    document.body.dataset.menuOpen = String(open);
    menuButton.setAttribute('aria-expanded', String(open));
    if (open) {
      document.querySelectorAll('.contents-popover[open]').forEach(element => { element.open = false; });
      const scrollRegion = drawer.querySelector('.drawer-scroll');
      if (scrollRegion) scrollRegion.scrollTop = 0;
      drawer.setAttribute('aria-modal', 'true');
      if (topLayer) {
        drawer.removeAttribute('data-closing');
        if (!drawer.matches(':popover-open')) drawer.showPopover();
        outside().forEach(element => { element.inert = true; });
      } else backdrop.hidden = false;
      closeButton.focus({preventScroll: true});
      return;
    }
    drawer.removeAttribute('aria-modal');
    if (topLayer) {
      outside().forEach(element => { element.inert = false; });
      // Slide out while still in the top layer, then leave it once the transition has finished.
      drawer.setAttribute('data-closing', '');
      getComputedStyle(drawer).transform;
      const animations = drawer.getAnimations({subtree: true});
      if (animations.length) await Promise.race([Promise.allSettled(animations.map(animation => animation.finished)), new Promise(resolve => setTimeout(resolve, 600))]);
      if (!drawer.hasAttribute('data-closing')) return; // reopened meanwhile
      drawer.removeAttribute('data-closing');
      drawer.hidePopover();
    } else backdrop.hidden = true;
    if (restoreFocus) menuButton.focus();
  }
  menuButton.addEventListener('click', () => setMenu(!isOpen()));
  closeButton.addEventListener('click', () => setMenu(false));
  backdrop.addEventListener('click', () => setMenu(false));
  // The page behind is inert, so any click outside the drawer landed on its ::backdrop.
  document.addEventListener('click', event => {
    if (!topLayer || !isOpen() || menuButton.contains(event.target)) return;
    const box = drawer.getBoundingClientRect();
    const outsideBox = event.clientX < box.left || event.clientX > box.right || event.clientY < box.top || event.clientY > box.bottom;
    if (!drawer.contains(event.target) || (event.target === drawer && outsideBox)) setMenu(false);
  });
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape') {
      if (isOpen()) setMenu(false);
      document.querySelectorAll('.contents-popover[open]').forEach(element => {
        const restore=element.contains(document.activeElement);element.open=false;
        if(restore)element.querySelector('summary').focus();
      });
    }
    if (topLayer || event.key !== 'Tab' || !isOpen()) return;
    const stops = [...drawer.querySelectorAll('a,button,select,input')].filter(element => !element.hidden && element.getClientRects().length);
    if (event.shiftKey && document.activeElement === stops[0]) { event.preventDefault(); stops.at(-1).focus(); }
    else if (!event.shiftKey && document.activeElement === stops.at(-1)) { event.preventDefault(); stops[0].focus(); }
  });
}

// Contents acts as one compact popover: dismiss on selection, outside click or Escape.
for (const contents of document.querySelectorAll('.contents-popover')) {
  contents.addEventListener('click', event => {
    if (event.target.closest('nav a')) contents.open = false;
  });
  document.addEventListener('pointerdown', event => {
    if (contents.open && !contents.contains(event.target)) contents.open = false;
  });
}
