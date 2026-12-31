"use strict";

const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("freeMoviesShell", {
  navBack: () => ipcRenderer.invoke("fm:nav", "back"),
  navForward: () => ipcRenderer.invoke("fm:nav", "forward"),
  navReload: () => ipcRenderer.invoke("fm:nav", "reload"),
  navHome: () => ipcRenderer.invoke("fm:nav", "home"),
  toggleShield: () => ipcRenderer.invoke("fm:toggle-shield"),
  syncFilters: () => ipcRenderer.invoke("fm:sync-filters"),
  toggleViewMode: () => ipcRenderer.invoke("fm:toggle-view-mode"),
  togglePin: () => ipcRenderer.invoke("fm:toggle-pin"),
  toggleFullscreen: () => ipcRenderer.invoke("fm:toggle-fullscreen"),
  zoom: (delta) => ipcRenderer.invoke("fm:zoom", delta),
  clearCache: () => ipcRenderer.invoke("fm:clear-cache"),
  dismissSplash: () => ipcRenderer.invoke("fm:dismiss-splash"),
  winAction: (action) => ipcRenderer.invoke("fm:win", action),
  getState: () => ipcRenderer.invoke("fm:get-state"),
  onState: (handler) => {
    const wrapped = (_event, payload) => handler(payload);
    ipcRenderer.on("fm:state", wrapped);
    return () => ipcRenderer.removeListener("fm:state", wrapped);
  },
  onToast: (handler) => {
    const wrapped = (_event, message) => handler(message);
    ipcRenderer.on("fm:toast", wrapped);
    return () => ipcRenderer.removeListener("fm:toast", wrapped);
  },
});
