// Gemeinsame Helfer für alle Seiten: Übersetzung, Seitenwechsel, Skin-Kopf, DOM-Bau
(() => {
  const dict = { de: {}, en: {} };
  const App = {
    pages: {},
    state: { settings: null, info: null },
    $: (id) => document.getElementById(id),
    addI18n(d) { for (const l of ['de', 'en']) Object.assign(dict[l], d[l]); },
    t: (k) => dict[App.state.settings?.language || 'de'][k] ?? k,

    // h('div', { class: 'x', onclick: fn }, 'Text', childNode) – alles per textContent, nie innerHTML
    h(tag, attrs = {}, ...kids) {
      const el = document.createElement(tag);
      for (const [k, v] of Object.entries(attrs)) {
        if (k.startsWith('on')) el[k] = v; else if (v != null && v !== false) el.setAttribute(k, v === true ? '' : v);
      }
      el.append(...kids.flat().filter((x) => x != null));
      return el;
    },

    onRender: [],
    render() {
      const s = App.state.settings;
      document.documentElement.lang = s.language;
      document.body.dataset.theme = s.theme;
      document.body.classList.toggle('no-anim', !s.animations);
      document.querySelectorAll('[data-i18n]').forEach((el) => (el.textContent = App.t(el.dataset.i18n)));
      document.querySelectorAll('[data-i18n-ph]').forEach((el) => (el.placeholder = App.t(el.dataset.i18nPh)));
      App.$('clientVersion').textContent = 'v' + App.state.info.version;
      App.onRender.forEach((fn) => fn());
    },

    async saveSettings(patch) {
      const r = await api.updateSettings(patch);
      if (r.ok) { App.state.settings = r.settings; App.render(); }
      return r;
    },

    show(page) {
      document.querySelectorAll('.page').forEach((p) => p.classList.toggle('hidden', p.id !== 'page-' + page));
      document.querySelectorAll('.nav').forEach((n) => n.classList.toggle('active', n.dataset.page === page));
      App.pages[page]?.show?.();
    },

    // Zeichnet das Gesicht (inkl. zweiter Schicht) aus der Skin-Textur
    drawHead(canvas, skinUrl) {
      const ctx = canvas.getContext('2d');
      ctx.imageSmoothingEnabled = false;
      ctx.fillStyle = '#8B35FF'; ctx.fillRect(0, 0, 8, 8);
      if (!skinUrl) return;
      const img = new Image();
      img.onload = () => { ctx.drawImage(img, 8, 8, 8, 8, 0, 0, 8, 8); ctx.drawImage(img, 40, 8, 8, 8, 0, 0, 8, 8); };
      img.src = skinUrl;
    },

    // Rückmeldung unter einem Formular
    say(el, text, isError) { el.textContent = text; el.className = 'msg' + (isError ? ' err' : ''); },
  };
  window.App = App;
})();
