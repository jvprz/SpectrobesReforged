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
    if (meta) meta.content = theme === 'dark' ? '#0b171d' : '#f3f8f8';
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
    // Two states: follow the system, or its opposite. Choosing the scheme the system already uses
    // clears the override, so the site keeps following later system changes.
    button.addEventListener('click', function () {
      const next = root.dataset.theme === 'dark' ? 'light' : 'dark';
      const system = preference.matches ? 'dark' : 'light';
      manual = next !== system;
      apply(next);
      try {
        if (manual) localStorage.setItem('spectrobes-wiki-theme', next);
        else localStorage.removeItem('spectrobes-wiki-theme');
      } catch (_) {}
    });
  });
  window.addEventListener('storage', function (event) {
    if (event.key !== null && event.key !== 'spectrobes-wiki-theme') return;
    let value = null;
    try { value = localStorage.getItem('spectrobes-wiki-theme'); } catch (_) {}
    manual = value === 'light' || value === 'dark';
    apply(manual ? value : (preference.matches ? 'dark' : 'light'));
  });
  preference.addEventListener('change', function (event) {
    if (!manual) apply(event.matches ? 'dark' : 'light');
  });
})();
