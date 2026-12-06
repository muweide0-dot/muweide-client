const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('api', {
  getSettings: () => ipcRenderer.invoke('settings:get'),
  updateSettings: (patch) => ipcRenderer.invoke('settings:update', patch),
  listVersions: () => ipcRenderer.invoke('versions:list'),
  pickDir: () => ipcRenderer.invoke('dialog:pickDir'),
  appInfo: () => ipcRenderer.invoke('app:info'),
});
