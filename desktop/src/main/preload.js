const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('rhythm', {
  call: async (name, ...args) => { const r = await ipcRenderer.invoke('call', name, args); if (r.error) throw new Error(r.error); return r.value; },
  on: (name, fn) => ipcRenderer.on(name, (_, data) => fn(data)),
});
