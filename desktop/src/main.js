"use strict";

const path = require("path");
const fs = require("fs");
const { app, BrowserWindow, WebContentsView, ipcMain, Menu, session } = require("electron");
const { AdBlocker } = require("./adblocker");
const {
  UI_THEME_SCRIPT,
  AD_SHIELD_SCRIPT,
  DISABLE_AD_SHIELD_SCRIPT,
} = require("./content-script");

const HOME_URL = "https://hdplay4u.net/";
const TOOLBAR_HEIGHT = 52;
const SPLASH_MIN_MS = 1150;
const SPLASH_MAX_MS = 2800;

const DESKTOP_UA =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
const MOBILE_UA =
  "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

let mainWindow = null;
let contentView = null;
let adBlocker = null;
let splashTimer = null;
let splashStartMs = 0;
let badgeInterval = null;
let stateFile = "";

const state = {
  adblockEnabled: true,
  desktopMode: true,
  alwaysOnTop: false,
  fullscreen: false,
  htmlFullscreen: false,
  splashVisible: true,
  errorVisible: false,
  canGoBack: false,
  canGoForward: false,
  blockedCount: 0,
  ruleCount: 0,
  zoomLevel: 0,
  maximized: false,
  bounds: { width: 1280, height: 800 },
};

function isFirstPartyUrl(urlStr) {
  try {
    const parsed = new URL(urlStr);
    if (parsed.protocol !== "https:") return false;
    const lh = parsed.hostname.toLowerCase();
    return (
      lh === "hdplay4u.net" ||
      lh.endsWith(".hdplay4u.net") ||
      lh === "hdplay4u.tv" ||
      lh.endsWith(".hdplay4u.tv")
    );
  } catch {
    return false;
  }
}

function loadConfig() {
  try {
    if (!fs.existsSync(stateFile)) return;
    const raw = JSON.parse(fs.readFileSync(stateFile, "utf8"));
    if (typeof raw.adblockEnabled === "boolean") state.adblockEnabled = raw.adblockEnabled;
    if (typeof raw.desktopMode === "boolean") state.desktopMode = raw.desktopMode;
    if (typeof raw.zoomLevel === "number") state.zoomLevel = raw.zoomLevel;
    if (raw.bounds && typeof raw.bounds.width === "number" && typeof raw.bounds.height === "number") {
      state.bounds = {
        width: Math.max(420, raw.bounds.width),
        height: Math.max(520, raw.bounds.height),
        x: typeof raw.bounds.x === "number" ? raw.bounds.x : undefined,
        y: typeof raw.bounds.y === "number" ? raw.bounds.y : undefined,
      };
    }
  } catch {
    // Ignore invalid config file.
  }
}

function saveConfig() {
  try {
    if (mainWindow && !mainWindow.isDestroyed() && !mainWindow.isMaximized() && !mainWindow.isFullScreen()) {
      state.bounds = mainWindow.getBounds();
    }
    fs.mkdirSync(path.dirname(stateFile), { recursive: true });
    fs.writeFileSync(
      stateFile,
      JSON.stringify(
        {
          adblockEnabled: state.adblockEnabled,
          desktopMode: state.desktopMode,
          zoomLevel: state.zoomLevel,
          bounds: state.bounds,
        },
        null,
        2
      ),
      "utf8"
    );
  } catch {
    // Ignore write failure.
  }
}

function emitState() {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  if (contentView && !contentView.webContents.isDestroyed()) {
    state.canGoBack = contentView.webContents.canGoBack();
    state.canGoForward = contentView.webContents.canGoForward();
  }
  state.blockedCount = adBlocker ? adBlocker.getBlockedCount() : 0;
  state.ruleCount = adBlocker ? adBlocker.getRuleCount() : 0;
  state.maximized = mainWindow.isMaximized();
  mainWindow.webContents.send("fm:state", { ...state });
}

function emitToast(message) {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  mainWindow.webContents.send("fm:toast", message);
}

function layoutContentView() {
  if (!mainWindow || mainWindow.isDestroyed() || !contentView) return;
  const hideContent = state.splashVisible || state.errorVisible;
  if (hideContent) {
    contentView.setVisible(false);
    return;
  }
  const [width, height] = mainWindow.getContentSize();
  const top = state.fullscreen || state.htmlFullscreen ? 0 : TOOLBAR_HEIGHT;
  contentView.setVisible(true);
  contentView.setBounds({
    x: 0,
    y: top,
    width: Math.max(0, width),
    height: Math.max(0, height - top),
  });
}

function dismissSplash() {
  if (!state.splashVisible) return;
  if (splashTimer) {
    clearTimeout(splashTimer);
    splashTimer = null;
  }
  state.splashVisible = false;
  layoutContentView();
  emitState();
}

function showError() {
  state.errorVisible = true;
  layoutContentView();
  dismissSplash();
  emitState();
}

function hideError() {
  if (!state.errorVisible) return;
  state.errorVisible = false;
  layoutContentView();
  emitState();
}

async function injectScripts(wc) {
  if (!wc || wc.isDestroyed()) return;
  const url = wc.getURL();
  try {
    if (isFirstPartyUrl(url)) {
      await wc.executeJavaScript(UI_THEME_SCRIPT, true);
    }
    if (state.adblockEnabled) {
      await wc.executeJavaScript(AD_SHIELD_SCRIPT, true);
    }
  } catch {
    // Page navigated mid-injection; safe to ignore.
  }
}

function toggleAdShield() {
  state.adblockEnabled = !state.adblockEnabled;
  if (adBlocker) adBlocker.setEnabled(state.adblockEnabled);
  saveConfig();
  if (contentView && !contentView.webContents.isDestroyed()) {
    contentView.webContents
      .executeJavaScript(state.adblockEnabled ? AD_SHIELD_SCRIPT : DISABLE_AD_SHIELD_SCRIPT, true)
      .catch(() => {});
  }
  emitState();
  emitToast(
    state.adblockEnabled
      ? `Ad Shield ON • ${state.blockedCount} blocked (${state.ruleCount} rules)`
      : "Ad Shield OFF"
  );
}

function toggleViewMode() {
  state.desktopMode = !state.desktopMode;
  saveConfig();
  if (contentView && !contentView.webContents.isDestroyed()) {
    contentView.webContents.setUserAgent(state.desktopMode ? DESKTOP_UA : MOBILE_UA);
    hideError();
    contentView.webContents.reload();
  }
  emitState();
  emitToast(state.desktopMode ? "Desktop view ON" : "Mobile view ON");
}

function togglePin() {
  state.alwaysOnTop = !state.alwaysOnTop;
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.setAlwaysOnTop(state.alwaysOnTop);
  }
  emitState();
  emitToast(state.alwaysOnTop ? "Pinned on top" : "Unpinned");
}

function toggleFullscreen() {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  state.fullscreen = !mainWindow.isFullScreen();
  mainWindow.setFullScreen(state.fullscreen);
  layoutContentView();
  emitState();
}

function adjustZoom(delta) {
  if (!contentView || contentView.webContents.isDestroyed()) return;
  state.zoomLevel = delta === 0 ? 0 : Math.max(-3, Math.min(3, state.zoomLevel + delta));
  contentView.webContents.setZoomLevel(state.zoomLevel);
  saveConfig();
  const pct = Math.round(Math.pow(1.2, state.zoomLevel) * 100);
  emitToast(`Zoom ${pct}%`);
}

function handleKeyboardShortcut(event, input) {
  if (input.type !== "keyDown") return;
  const key = input.key;
  const ctrl = input.control || input.meta;
  const shift = input.shift;
  const alt = input.alt;
  const wc = contentView ? contentView.webContents : null;

  if (key === "F11") {
    event.preventDefault();
    toggleFullscreen();
  } else if (key === "F5" || (ctrl && key.toLowerCase() === "r")) {
    event.preventDefault();
    if (wc) {
      hideError();
      wc.reload();
    }
  } else if (ctrl && key.toLowerCase() === "h") {
    event.preventDefault();
    if (wc) {
      hideError();
      wc.loadURL(HOME_URL);
    }
  } else if (ctrl && shift && key.toLowerCase() === "s") {
    event.preventDefault();
    toggleAdShield();
  } else if (ctrl && shift && key.toLowerCase() === "d") {
    event.preventDefault();
    toggleViewMode();
  } else if (alt && key === "ArrowLeft" && wc && wc.canGoBack()) {
    event.preventDefault();
    hideError();
    wc.goBack();
  } else if (alt && key === "ArrowRight" && wc && wc.canGoForward()) {
    event.preventDefault();
    hideError();
    wc.goForward();
  } else if (ctrl && (key === "=" || key === "+")) {
    event.preventDefault();
    adjustZoom(0.5);
  } else if (ctrl && key === "-") {
    event.preventDefault();
    adjustZoom(-0.5);
  } else if (ctrl && key === "0") {
    event.preventDefault();
    adjustZoom(0);
  } else if (key === "Escape") {
    if (state.htmlFullscreen && wc) {
      wc.executeJavaScript(
        "(function(){try{if(document.fullscreenElement){document.exitFullscreen();return true;}if(document.webkitFullscreenElement){document.webkitExitFullscreen();return true;}}catch(e){}return false;})()"
      )
        .then((exited) => {
          if (!exited && state.htmlFullscreen) {
            state.htmlFullscreen = false;
            layoutContentView();
            emitState();
          }
        })
        .catch(() => {
          state.htmlFullscreen = false;
          layoutContentView();
          emitState();
        });
    } else if (state.fullscreen) {
      toggleFullscreen();
    }
  }
}

function createWindow() {
  const iconPath = path.join(__dirname, "..", "build", "icon.png");
  const isMac = process.platform === "darwin";

  mainWindow = new BrowserWindow({
    title: "Free Movies",
    width: state.bounds.width,
    height: state.bounds.height,
    x: state.bounds.x,
    y: state.bounds.y,
    minWidth: 420,
    minHeight: 520,
    backgroundColor: "#0B0A24",
    frame: false,
    titleBarStyle: isMac ? "hiddenInset" : "hidden",
    icon: fs.existsSync(iconPath) ? iconPath : undefined,
    webPreferences: {
      preload: path.join(__dirname, "preload-shell.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });

  Menu.setApplicationMenu(null);
  mainWindow.setMenuBarVisibility(false);

  const contentSession = session.fromPartition("persist:freemovies");
  contentSession.setPermissionRequestHandler((_wc, _permission, callback) => callback(false));
  contentSession.setPermissionCheckHandler(() => false);
  contentSession.webRequest.onBeforeRequest({ urls: ["http://*/*", "https://*/*"] }, (details, callback) => {
    if (details.resourceType === "mainFrame") {
      return callback({ cancel: false });
    }
    if (adBlocker.shouldBlock(details.url)) {
      return callback({ cancel: true });
    }
    callback({ cancel: false });
  });

  contentView = new WebContentsView({
    webPreferences: {
      session: contentSession,
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      allowRunningInsecureContent: false,
      spellcheck: false,
    },
  });

  mainWindow.contentView.addChildView(contentView);
  const wc = contentView.webContents;
  wc.setUserAgent(state.desktopMode ? DESKTOP_UA : MOBILE_UA);
  wc.setZoomLevel(state.zoomLevel);

  wc.setWindowOpenHandler(() => ({ action: "deny" }));

  wc.on("will-navigate", (event, urlStr) => {
    try {
      const parsed = new URL(urlStr);
      if (parsed.protocol !== "https:") {
        event.preventDefault();
        return;
      }
      if (adBlocker.shouldBlock(urlStr)) {
        event.preventDefault();
      }
    } catch {
      event.preventDefault();
    }
  });

  wc.on("certificate-error", (event) => {
    event.preventDefault();
    showError();
  });

  wc.on("page-title-updated", (event) => {
    event.preventDefault();
    mainWindow.setTitle("Free Movies");
  });

  wc.on("dom-ready", () => {
    injectScripts(wc);
    emitState();
  });

  wc.on("did-finish-load", () => {
    injectScripts(wc);
    hideError();
    const remaining = Math.max(0, SPLASH_MIN_MS - (Date.now() - splashStartMs));
    const minDelay = setTimeout(dismissSplash, remaining);
    minDelay.unref?.();
    emitState();
  });

  wc.on("did-navigate", () => emitState());
  wc.on("did-navigate-in-page", () => {
    injectScripts(wc);
    emitState();
  });

  wc.on("did-fail-load", (_event, errorCode, _desc, _url, isMainFrame) => {
    if (isMainFrame && errorCode !== -3) {
      showError();
    }
  });

  wc.on("enter-html-full-screen", () => {
    state.htmlFullscreen = true;
    layoutContentView();
    emitState();
  });

  wc.on("leave-html-full-screen", () => {
    state.htmlFullscreen = false;
    layoutContentView();
    emitState();
  });

  wc.on("before-input-event", handleKeyboardShortcut);
  mainWindow.webContents.on("before-input-event", handleKeyboardShortcut);

  mainWindow.on("resize", layoutContentView);
  mainWindow.on("maximize", emitState);
  mainWindow.on("unmaximize", emitState);
  mainWindow.on("enter-full-screen", () => {
    state.fullscreen = true;
    layoutContentView();
    emitState();
  });
  mainWindow.on("leave-full-screen", () => {
    state.fullscreen = false;
    layoutContentView();
    emitState();
  });
  mainWindow.on("close", saveConfig);
  mainWindow.on("closed", () => {
    if (badgeInterval) clearInterval(badgeInterval);
    if (splashTimer) clearTimeout(splashTimer);
    mainWindow = null;
    contentView = null;
  });

  mainWindow.loadFile(path.join(__dirname, "shell.html"));
  layoutContentView();

  splashStartMs = Date.now();
  splashTimer = setTimeout(dismissSplash, SPLASH_MAX_MS);
  wc.loadURL(HOME_URL);

  badgeInterval = setInterval(() => {
    if (!mainWindow || mainWindow.isDestroyed()) return;
    const count = adBlocker.getBlockedCount();
    if (count !== state.blockedCount) {
      emitState();
    }
  }, 1500);
}

function registerIpc() {
  ipcMain.handle("fm:nav", (_event, action) => {
    if (!contentView || contentView.webContents.isDestroyed()) return;
    const wc = contentView.webContents;
    if (action === "back" && wc.canGoBack()) {
      hideError();
      wc.goBack();
    } else if (action === "forward" && wc.canGoForward()) {
      hideError();
      wc.goForward();
    } else if (action === "reload") {
      hideError();
      wc.reload();
    } else if (action === "home") {
      hideError();
      wc.loadURL(HOME_URL);
    }
    emitState();
  });

  ipcMain.handle("fm:toggle-shield", () => toggleAdShield());
  ipcMain.handle("fm:sync-filters", async () => {
    emitToast("Updating ad filter lists…");
    const result = await adBlocker.syncNow();
    emitState();
    emitToast(
      result.updated
        ? `Updated! ${result.totalRules} ad rules active`
        : `Using ${result.totalRules} active rules`
    );
    return result;
  });
  ipcMain.handle("fm:toggle-view-mode", () => toggleViewMode());
  ipcMain.handle("fm:toggle-pin", () => togglePin());
  ipcMain.handle("fm:toggle-fullscreen", () => toggleFullscreen());
  ipcMain.handle("fm:zoom", (_event, delta) => adjustZoom(Number(delta) || 0));
  ipcMain.handle("fm:clear-cache", async () => {
    if (!contentView) return;
    await contentView.webContents.session.clearCache();
    emitToast("Cache cleared");
  });
  ipcMain.handle("fm:dismiss-splash", () => dismissSplash());
  ipcMain.handle("fm:get-state", () => ({ ...state }));
  ipcMain.handle("fm:win", (_event, action) => {
    if (!mainWindow || mainWindow.isDestroyed()) return;
    if (action === "minimize") mainWindow.minimize();
    else if (action === "maximize") {
      if (mainWindow.isMaximized()) mainWindow.unmaximize();
      else mainWindow.maximize();
    } else if (action === "close") mainWindow.close();
  });
}

const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.setName("Free Movies");
  app.on("second-instance", () => {
    if (mainWindow) {
      if (mainWindow.isMinimized()) mainWindow.restore();
      mainWindow.focus();
    }
  });

  app.whenReady().then(() => {
    const dataDir = app.getPath("userData");
    stateFile = path.join(dataDir, "config.json");
    loadConfig();

    adBlocker = new AdBlocker(dataDir);
    adBlocker.setEnabled(state.adblockEnabled);
    adBlocker.loadCache();
    adBlocker.syncIfStale().then((result) => {
      emitState();
      if (result.updated) {
        emitToast(`Ad Shield updated • ${result.totalRules} rules`);
      }
    });

    registerIpc();
    createWindow();

    app.on("activate", () => {
      if (BrowserWindow.getAllWindows().length === 0) {
        createWindow();
      }
    });
  });

  app.on("window-all-closed", () => {
    if (process.platform !== "darwin") {
      app.quit();
    }
  });
}
