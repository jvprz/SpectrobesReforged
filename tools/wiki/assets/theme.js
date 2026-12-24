(function () {
  'use strict';
  const root = document.documentElement;
  const preference = window.matchMedia('(prefers-color-scheme: dark)');
  let saved = null;
  try { saved = localStorage.getItem('spectrobes-wiki-theme'); } catch (_) {}
  let manual = saved === 'light' || saved === 'dark';
  function apply(theme) {
    root.dataset.theme = theme;
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.content = theme === 'dark' ? '#060b1f' : '#f4f7fd';
    const button = document.querySelector('#theme-toggle');
    if (button) {
      button.hidden = false;
      const ui = window.WIKI_UI || {};
      const label = theme === 'dark' ? (ui.light || 'Light mode') : (ui.dark || 'Dark mode');
      if (!button.hasAttribute('data-icon')) button.textContent = label;
      button.setAttribute('aria-label', label); button.title = label;
    }
  }
  apply(manual ? saved : (preference.matches ? 'dark' : 'light'));
  document.addEventListener('DOMContentLoaded', function () {
    apply(root.dataset.theme);
    const button = document.querySelector('#theme-toggle');
    if (!button) return;
    button.addEventListener('click', function () {
      const next = root.dataset.theme === 'dark' ? 'light' : 'dark';
      manual = true;
      apply(next);
      try { localStorage.setItem('spectrobes-wiki-theme', next); } catch (_) {}
    });
  });
  preference.addEventListener('change', function (event) {
    if (!manual) apply(event.matches ? 'dark' : 'light');
  });
})();
