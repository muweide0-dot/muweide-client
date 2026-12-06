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
  on(channel, cb) {
    if (!EVENTS.includes(channel)) return;
    ipcRenderer.on(channel, (_e, data) => cb(data));
  },
});
