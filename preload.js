const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('api', {
  login: (name, pw) => ipcRenderer.invoke('login', name, pw),
  register: (name, pw) => ipcRenderer.invoke('register', name, pw),
});
