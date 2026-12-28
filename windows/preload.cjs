const {contextBridge, ipcRenderer} = require('electron');
contextBridge.exposeInMainWorld('SamrAndroid', {
  saveJson: data => ipcRenderer.invoke('samr:save', data),
  printPage: () => ipcRenderer.invoke('samr:print')
});
