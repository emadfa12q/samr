const {app, BrowserWindow, ipcMain, dialog} = require('electron');
const path = require('path');
const fs = require('fs/promises');
let win;
app.setName('SAMR');
function createWindow() {
  win = new BrowserWindow({width: 1280, height: 850, minWidth: 760, minHeight: 550,
    title: 'SAMR 3.2', icon: path.join(__dirname,'app','icon.ico'),
    webPreferences: {preload: path.join(__dirname,'preload.cjs'), contextIsolation: true, nodeIntegration: false, sandbox: true}});
  win.removeMenu();
  win.webContents.setWindowOpenHandler(() => ({action:'deny'}));
  win.webContents.on('will-navigate', (event, url) => {if (!url.startsWith('file://'+path.join(__dirname,'app','index.html').replace(/\\/g,'/'))) event.preventDefault();});
  win.webContents.session.on('will-download', (event, item) => {
    const name = item.getFilename();
    const dest = dialog.showSaveDialogSync(win, {defaultPath: name});
    if (!dest) {event.preventDefault(); return;}
    item.setSavePath(dest);
  });
  win.loadFile(path.join(__dirname,'app','index.html'));
}
app.whenReady().then(createWindow);
app.on('window-all-closed', () => app.quit());
ipcMain.handle('samr:save', async (event, data) => {
  if (!win || event.sender !== win.webContents || typeof data !== 'string' || data.length > 20000000) return false;
  const result = await dialog.showSaveDialog(win,{defaultPath:'SAMR-reports.json',filters:[{name:'JSON',extensions:['json']}]});
  if (result.canceled || !result.filePath) return false;
  try {await fs.writeFile(result.filePath,data,'utf8'); return true;} catch(e) {dialog.showErrorBox('SAMR', 'Could not save file.'); return false;}
});
ipcMain.handle('samr:print', async event => {
  if (win && event.sender === win.webContents) win.webContents.print({silent:false,printBackground:true});
});
