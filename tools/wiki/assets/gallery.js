/* Design gallery: a large blueprint viewer (sketch ↔ model slider, color variants) fed by the sheet grid. */
(function () {
  'use strict';
  const viewer = document.querySelector('[data-bp-viewer]');
  if (!viewer) return;
  const stage = viewer.querySelector('.bp-stage');
  const range = viewer.querySelector('.bp-range');
  const model = viewer.querySelector('[data-bp-model]');
  const variants = viewer.querySelector('[data-bp-variants]');
  const element = viewer.querySelector('[data-bp-element]');
  const profile = viewer.querySelector('[data-bp-profile]');
  const cards = [...document.querySelectorAll('.bp-card[data-key]')];
  // Absolute, because url() inside custom properties would otherwise resolve against the stylesheet folder.
  const base = new URL(model.style.getPropertyValue('--lines').replace(/url\(|\)|["']/g, '').replace(/[^/]+\/lines\.png$/, ''), document.baseURI).href;
  let current = null;

  function setReveal(value) { stage.style.setProperty('--reveal', value + '%'); }
  range.addEventListener('input', () => setReveal(range.value));
  ['pointerdown', 'touchstart'].forEach(type => range.addEventListener(type, () => stage.classList.add('is-dragging'), { passive: true }));
  ['pointerup', 'pointercancel', 'touchend', 'blur'].forEach(type => range.addEventListener(type, () => stage.classList.remove('is-dragging')));
  // First view: the sketch is laid down, then the model sweeps in up to the middle.
  if (!matchMedia('(prefers-reduced-motion: reduce)').matches) {
    setReveal(100);
    const intro = new IntersectionObserver(entries => {
      if (!entries[0].isIntersecting) return;
      intro.disconnect();
      setTimeout(() => setReveal(range.value), 900);
    }, { threshold: 0.4 });
    intro.observe(stage);
  }

  function setVariant(key, variant) {
    model.style.setProperty('--color', `url(${base}${key}/${variant}.png)`);
    variants.querySelectorAll('.bp-variant').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.variant === String(variant))));
  }

  function select(card, scroll) {
    const d = card.dataset; current = d.key;
    viewer.querySelectorAll('[data-bp]').forEach(node => { const v = d[node.dataset.bp]; if (v !== undefined) node.textContent = v; });
    model.style.setProperty('--lines', `url(${base}${d.key}/lines.png)`);
    element.className = 'element-badge ' + d.element;
    element.textContent = d.element.charAt(0).toUpperCase() + d.element.slice(1);
    profile.href = d.profile;
    const label = variants.dataset.label || '';
    variants.innerHTML = '';
    for (let i = 0; i < Number(d.variants); i++) {
      const b = document.createElement('button');
      b.type = 'button'; b.className = 'bp-variant'; b.dataset.variant = i; b.setAttribute('aria-label', `${label} ${i + 1}`);
      const img = document.createElement('img'); img.src = `${base}${d.key}/${i}.png`; img.alt = ''; img.width = 44; img.height = 44;
      b.appendChild(img); variants.appendChild(b);
    }
    setVariant(d.key, 0);
    cards.forEach(c => c.classList.toggle('is-selected', c === card));
    viewer.classList.remove('bp-swap'); void viewer.offsetWidth; viewer.classList.add('bp-swap');
    if (scroll) viewer.scrollIntoView({ behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth', block: 'start' });
  }

  variants.addEventListener('click', e => { const b = e.target.closest('.bp-variant'); if (b && current) setVariant(current, b.dataset.variant); });
  cards.forEach(card => card.addEventListener('click', e => {
    if (e.metaKey || e.ctrlKey || e.shiftKey || e.button !== 0) return;
    e.preventDefault(); select(card, true); history.replaceState(null, '', '#' + card.id);
  }));

  const filters = [...document.querySelectorAll('.bp-filter')];
  filters.forEach(button => button.addEventListener('click', () => {
    filters.forEach(b => b.setAttribute('aria-pressed', String(b === button)));
    const f = button.dataset.filter;
    document.querySelectorAll('.bp-card[data-key]').forEach(c => { c.hidden = f !== 'all' && c.dataset.element !== f; });
  }));
  const toggle = document.querySelector('[data-bp-models]');
  if (toggle) toggle.addEventListener('change', () => document.body.classList.toggle('bp-show-models', toggle.checked));

  const initial = location.hash && document.getElementById(location.hash.slice(1));
  const first = initial && initial.matches('.bp-card[data-key]') ? initial : cards.find(c => c.dataset.key === 'komainu') || cards[0];
  if (first) select(first, Boolean(initial));
})();
