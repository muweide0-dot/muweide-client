// Update-Hinweis und manuelle Suche
(() => {
  const { $, t } = App;
  App.addI18n({
    de: { update_install: 'Jetzt aktualisieren', auto_update: 'Automatisch nach Updates suchen', check_update: 'Nach Updates suchen',
      update_available: 'Version %v ist verfügbar.', up_to_date: 'Du hast die neueste Version.', update_dev: 'Im Entwicklungsmodus gibt es keine Updates.',
      update_ok: 'Update auf Version %v erfolgreich installiert.', update_failed: 'Das Update auf Version %v wurde nicht installiert, Version %r läuft weiter.', update_busy: 'Lade und prüfe Update …' },
    en: { update_install: 'Update now', auto_update: 'Check for updates automatically', check_update: 'Check for updates',
      update_available: 'Version %v is available.', up_to_date: 'You have the latest version.', update_dev: 'No updates in development mode.',
      update_ok: 'Successfully updated to version %v.', update_failed: 'The update to version %v was not installed, version %r keeps running.', update_busy: 'Downloading and verifying update …' },
  });
  const banner = (text) => { $('updateText').textContent = text; $('updateBanner').classList.remove('hidden'); };

  async function check(manual) {
    const r = await api.update.check();
    if (!r.ok) { if (manual) App.say($('updateMsg'), r.error, true); return; }
    if (r.available) { banner(t('update_available').replace('%v', r.version)); $('updateInstall').classList.remove('hidden'); App.say($('updateMsg'), t('update_available').replace('%v', r.version)); }
    else if (manual) App.say($('updateMsg'), r.dev ? t('update_dev') : t('up_to_date'));
  }
  $('checkUpdate').onclick = () => check(true);
  $('updateInstall').onclick = async () => {
    $('updateInstall').disabled = true; banner(t('update_busy'));
    const r = await api.update.install();
    if (!r.ok) { $('updateInstall').disabled = false; banner(r.error); }
  };

  App.afterStart = async () => {
    const s = await api.update.startup();
    if (s.result === 'success') banner(t('update_ok').replace('%v', s.version));
    if (s.result === 'failed') banner(t('update_failed').replace('%v', s.to).replace('%r', s.running));
    if (App.state.settings.autoUpdate) check(false);
  };
})();
