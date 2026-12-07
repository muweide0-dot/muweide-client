const { contextBridge, ipcRenderer } = require('electron');

const EVENTS = ['game:progress', 'game:log', 'game:exit'];
const call = (channel) => (...args) => ipcRenderer.invoke(channel, ...args);

contextBridge.exposeInMainWorld('api', {
  getSettings: call('settings:get'),
  updateSettings: call('settings:update'),
  listVersions: call('versions:list'),
  pickDir: call('dialog:pickDir'),
  appInfo: call('app:info'),
  accounts: { list: call('accounts:list'), login: call('accounts:login'), remove: call('accounts:remove'), activate: call('accounts:activate') },
  game: { play: call('game:play'), stop: call('game:stop') },
  modules: { get: call('modules:get'), update: call('modules:update'), reset: call('modules:reset') },
  update: { startup: call('update:startup'), check: call('update:check'), install: call('update:install') },
  mods: { list: call('mods:list'), toggle: call('mods:toggle'), remove: call('mods:remove'), search: call('mods:search'), install: call('mods:install') },
  packs: { list: call('packs:list'), toggle: call('packs:toggle'), remove: call('packs:remove'), import: call('packs:import') },
  on(channel, cb) {
    if (!EVENTS.includes(channel)) return;
    ipcRenderer.on(channel, (_e, data) => cb(data));
  },
});
