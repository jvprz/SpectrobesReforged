/* Gentle motion shared by the front page and the wiki: scroll reveals, sheets that draw themselves,
   a header that settles on scroll. Everything is skipped when the reader prefers reduced motion. */
(function () {
  'use strict';
  const root = document.documentElement;
  // Inline custom properties like --lines:url(assets/...) are resolved against the stylesheet that uses them
  // (assets/*.css) in Chromium, which doubles the folder. Make them absolute against the page instead.
  document.querySelectorAll('[style*="url("]').forEach(el => {
    el.setAttribute('style', el.getAttribute('style').replace(/url\((['"]?)(?![a-z][a-z0-9+.-]*:|\/|#)([^'")]+)['"]?\)/gi,
      (match, quote, path) => 'url(' + new URL(path, document.baseURI).href + ')'));
  });
  // Headers gain a hairline and blur once the page moves: a scroll-driven animation in CSS,
  // with this listener only for browsers that lack one.
  const header = document.querySelector('.l-header, .topbar');
  if (header && !(window.CSS && CSS.supports('(animation-timeline: scroll()) and (animation-range: 0% 100%)'))) {
    const update = () => header.classList.toggle('is-scrolled', window.scrollY > 8);
    update(); window.addEventListener('scroll', update, { passive: true });
  }
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) return;
  root.classList.add('motion');

  const groups = [
    '.hero-copy > *', '.block > .label', '.block > h2', '.road-head', '.steps > .step', '.split > *', '.cards > .card',
    '.road > .chapter', '.release', '.closing > *',
    'article > h2', 'article > .table-scroll', 'article > .admonition', 'article > .shot', 'article > .shot-pair',
    'article > .diagram', 'article > .news-grid', '.news-card', '.bp-grid > .bp-card', '.recipe-card', '.creature-facts > div'
  ];
  const seen = new Set();
  const items = [];
  groups.forEach(selector => document.querySelectorAll(selector).forEach(el => {
    if (seen.has(el)) return; seen.add(el); items.push(el);
  }));
  // Siblings that enter together cascade a little.
  const order = new Map();
  items.forEach(el => {
    const parent = el.parentElement; const n = order.get(parent) || 0; order.set(parent, n + 1);
    el.style.setProperty('--d', Math.min(n, 8) * 70 + 'ms');
    el.setAttribute('data-r', '');
  });
  const reveal = new IntersectionObserver(entries => entries.forEach(entry => {
    if (!entry.isIntersecting) return;
    entry.target.classList.add('is-in'); reveal.unobserve(entry.target);
  }), { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });
  items.forEach(el => reveal.observe(el));

  // Blueprint sheets draw their strokes the first time they are seen.
  const sheets = document.querySelectorAll('.sheet, .bp-sheet, .bp-stage');
  const draw = new IntersectionObserver(entries => entries.forEach(entry => {
    if (!entry.isIntersecting) return;
    entry.target.classList.add('is-drawn'); draw.unobserve(entry.target);
  }), { threshold: 0.25 });
  sheets.forEach(sheet => { sheet.classList.add('will-draw'); draw.observe(sheet); });

})();
