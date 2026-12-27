// Applies language and theme before first paint. A file (not inline) so a strict CSP can allow it.
(function () {
  var root = document.documentElement;
  var lang = null, theme = null;
  try {
    lang = localStorage.getItem('ako_lang');
    theme = localStorage.getItem('ako_theme');
  } catch (e) {}
  if (lang !== 'ar' && lang !== 'fr') lang = /^ar/i.test(navigator.language) ? 'ar' : 'fr';
  if (theme !== 'light' && theme !== 'dark') {
    theme = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  root.lang = lang;
  root.dir = lang === 'ar' ? 'rtl' : 'ltr';
  root.setAttribute('data-theme', theme);
})();
