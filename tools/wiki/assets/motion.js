/* Small, deliberate motion shared by the front page and the wiki: blueprint sheets (and the buried fossil)
   draw their strokes the first time they are seen. Content is never hidden waiting for a script.
   Everything is skipped when the reader prefers reduced motion. */
(function () {
  'use strict';
  const root = document.documentElement;
  // Inline custom properties like --lines:url(assets/...) are resolved against the stylesheet that uses them
  // (assets/*.css) in Chromium, which doubles the folder. Make them absolute against the page instead.
  document.querySelectorAll('[style*="url("]').forEach(el => {
    el.setAttribute('style', el.getAttribute('style').replace(/url\((['"]?)(?![a-z][a-z0-9+.-]*:|\/|#)([^'")]+)['"]?\)/gi,
      (match, quote, path) => 'url(' + new URL(path, document.baseURI).href + ')'));
  });
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) return;
  root.classList.add('motion');
  const sheets = document.querySelectorAll('.sheet, .bp-sheet, .bp-stage, .fossil');
  const draw = new IntersectionObserver(entries => entries.forEach(entry => {
    if (!entry.isIntersecting) return;
    entry.target.classList.add('is-drawn'); draw.unobserve(entry.target);
  }), { threshold: 0.25 });
  sheets.forEach(sheet => {
    // Sheets already on screen at load are drawn at once, so nothing above the fold starts empty.
    const box = sheet.getBoundingClientRect();
    if (box.top < innerHeight && box.bottom > 0) { sheet.classList.add('will-draw', 'is-drawn'); return; }
    sheet.classList.add('will-draw'); draw.observe(sheet);
  });
})();
