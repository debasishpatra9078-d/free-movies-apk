"use strict";

const fs = require("fs");
const path = require("path");
const https = require("https");

const CACHE_FILENAME = "ad_shield_domains.txt";
const SYNC_INTERVAL_MS = 24 * 60 * 60 * 1000;
const MAX_DYNAMIC_RULES = 120000;
const MAX_BYTES_PER_LIST = 6 * 1024 * 1024;

const FILTER_LIST_URLS = [
  "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=plain&showintro=0&mimetype=plaintext",
  "https://adaway.org/hosts.txt",
  "https://raw.githubusercontent.com/anudeepND/blacklist/master/adservers.txt",
];

const NEVER_BLOCK_DOMAINS = new Set([
  "hdplay4u.net",
  "hdplay4u.tv",
  "localhost",
]);

const BUILTIN_DOMAINS = new Set([
  // Google / Alphabet ads & trackers
  "doubleclick.net",
  "googlesyndication.com",
  "googleadservices.com",
  "adservice.google.com",
  "adservice.google.co.in",
  "google-analytics.com",
  "googletagmanager.com",
  "googletagservices.com",
  "2mdn.net",
  "pagead2.googlesyndication.com",
  "tpc.googlesyndication.com",

  // Streaming / pop-under / push-ad networks
  "popads.net",
  "popcash.net",
  "popunder.net",
  "propellerads.com",
  "propellerclick.com",
  "monetag.com",
  "alwingulla.com",
  "ouphouch.com",
  "vebadu.com",
  "adsterra.com",
  "highperformanceformat.com",
  "highcpmgate.com",
  "highrevenuegate.com",
  "effectivegatecpm.com",
  "profitablegatecpm.com",
  "profitableratecpm.com",
  "topcreativeformat.com",
  "plugrush.com",
  "clickadu.com",
  "clickaine.com",
  "exoclick.com",
  "exosrv.com",
  "realsrv.com",
  "syndication.realsrv.com",
  "magsrv.com",
  "pemsrv.com",
  "hilltopads.net",
  "hilltopads.com",
  "ad-maven.com",
  "admaven.com",
  "dolohen.com",
  "onclkds.com",
  "acscdn.com",
  "adtng.com",
  "adspyglass.com",
  "juicyads.com",
  "trafficjunky.net",
  "trafficjunky.com",
  "trafficstars.com",
  "trafficfactory.biz",
  "ero-advertising.com",
  "eroadvertising.com",
  "tsyndicate.com",
  "a-ads.com",
  "bitmedia.io",
  "coinzilla.com",
  "bidvertiser.com",
  "clicksor.com",
  "adcash.com",
  "youradexchange.com",
  "adxcore.com",
  "adsco.re",
  "adsrvr.org",
  "adskeeper.co.uk",
  "adskeeper.com",
  "mgid.com",
  "revcontent.com",
  "taboola.com",
  "outbrain.com",
  "zemanta.com",
  "zergnet.com",
  "onclickalgo.com",
  "onclickmax.com",
  "onclickperformance.com",
  "onclicksuper.com",
  "poperblocker.com",
  "pushengage.com",
  "izooto.com",
  "webpushs.com",
  "pushame.com",
  "pushwelcome.com",
  "notix.io",
  "richads.com",
  "richpush.co",
  "rollerads.com",
  "evadav.com",
  "galaksion.com",
  "mondiad.com",
  "adsterra.network",
  "avenueads.net",
  "creativecdn.com",
  "cpx24.com",
  "shortest-link.com",
  "shorte.st",
  "adf.ly",
  "linkvertise.com",
  "ouo.io",
  "ouo.press",
  "clk.sh",
  "gplinks.in",
  "droplink.co",
  "bidgear.com",
  "pubfuture.com",
  "adblade.com",
  "infolinks.com",
  "buysellads.com",
  "revenuehits.com",
  "yuhuads.com",
  "zeropark.com",
  "popmyads.com",
  "adxpansion.com",
  "traffichunt.com",
  "adnium.com",
  "twinrdengine.com",
  "w55c.net",

  // Programmatic exchanges & trackers
  "adnxs.com",
  "rubiconproject.com",
  "pubmatic.com",
  "openx.net",
  "casalemedia.com",
  "criteo.com",
  "criteo.net",
  "adroll.com",
  "media.net",
  "contextweb.com",
  "smartadserver.com",
  "sovrn.com",
  "lijit.com",
  "yieldmo.com",
  "33across.com",
  "sharethrough.com",
  "triplelift.com",
  "teads.tv",
  "indexww.com",
  "amazon-adsystem.com",
  "adform.net",
  "serving-sys.com",
  "advertising.com",
  "adtechus.com",
  "atdmt.com",
  "bluekai.com",
  "demdex.net",
  "krxd.net",
  "quantserve.com",
  "scorecardresearch.com",
  "moatads.com",
  "adsafeprotected.com",
  "doubleverify.com",
  "inmobi.com",
  "mopub.com",
  "unityads.unity3d.com",
  "applovin.com",
  "adcolony.com",
  "vungle.com",
  "chartboost.com",
  "ironsrc.com",
  "tapjoy.com",
  "fyber.com",
  "smaato.net",
  "bidswitch.net",
  "rlcdn.com",
  "crwdcntrl.net",

  // Analytics / widgets
  "histats.com",
  "statcounter.com",
  "mc.yandex.ru",
  "analytics.tiktok.com",
  "connect.facebook.net",
  "pixel.facebook.com",
  "ads.twitter.com",
  "static.ads-twitter.com",
  "bat.bing.com",
  "hotjar.com",
  "mixpanel.com",
  "clarity.ms",
  "sentry-cdn.com",
  "whos.amung.us",
  "amung.us",
  "sharethis.com",
  "addthis.com",
  "supercounters.com",
  "flagcounter.com",
]);

const AD_PATH_PATTERNS = [
  "/pagead/",
  "/adsbygoogle.js",
  "/popunder",
  "/pop_under",
  "/pop.js",
  "/adserver/",
  "/adservice/",
  "/aclib.js",
  "/prebid.js",
  "/prebid/",
  "/vast.xml",
  "/vmap.xml",
  "/banner-ad",
  "/banner_ad",
  "/ads/show",
  "/ads/click",
  "/click.php?",
  "/invoke.js",
  "/ad_unit",
  "/ads.js",
  "/advert.js",
  "/anti-adblock",
];

const BRAND_ASSET_PATTERNS = [
  "hdplay4u-logo",
  "hdplay4u_logo",
  "hdplay-logo",
  "hd4u-logo",
  "hdhub4u-logo",
  "hdhub-logo",
];

function isValidHostname(host) {
  if (!host || host.length < 3 || host.length > 253 || !host.includes(".")) {
    return false;
  }
  if (host.startsWith(".") || host.endsWith(".") || host.includes("..")) {
    return false;
  }
  return /^[a-z0-9.-]+$/.test(host);
}

function isNeverBlockedHost(host) {
  for (const safe of NEVER_BLOCK_DOMAINS) {
    if (host === safe || host.endsWith("." + safe)) {
      return true;
    }
  }
  return false;
}

function parseHostLine(raw) {
  if (!raw || raw.length > 512) {
    return null;
  }
  let line = raw.trim();
  if (!line || line.startsWith("#") || line.startsWith("!")) {
    return null;
  }
  const hashIdx = line.indexOf("#");
  if (hashIdx >= 0) {
    line = line.slice(0, hashIdx).trim();
  }
  if (!line) {
    return null;
  }
  const parts = line.split(/\s+/);
  let candidate = null;
  if (parts.length >= 2 && (parts[0] === "0.0.0.0" || parts[0] === "127.0.0.1")) {
    candidate = parts[1];
  } else if (parts.length === 1) {
    candidate = parts[0];
  } else {
    return null;
  }
  candidate = candidate.toLowerCase();
  if (candidate === "localhost" || candidate === "0.0.0.0" || !isValidHostname(candidate)) {
    return null;
  }
  return candidate;
}

function fetchListText(urlStr) {
  return new Promise((resolve) => {
    let settled = false;
    const done = (val) => {
      if (!settled) {
        settled = true;
        resolve(val);
      }
    };
    try {
      const url = new URL(urlStr);
      if (url.protocol !== "https:") {
        return done(null);
      }
      const req = https.get(
        url,
        {
          headers: { "User-Agent": "FreeMovies-Desktop-AdShield/1.0" },
          timeout: 10000,
        },
        (res) => {
          if (res.statusCode !== 200) {
            res.resume();
            return done(null);
          }
          let total = 0;
          const chunks = [];
          res.on("data", (chunk) => {
            total += chunk.length;
            if (total > MAX_BYTES_PER_LIST) {
              res.destroy();
              return done(Buffer.concat(chunks).toString("utf8"));
            }
            chunks.push(chunk);
          });
          res.on("end", () => done(Buffer.concat(chunks).toString("utf8")));
          res.on("error", () => done(null));
        }
      );
      req.on("timeout", () => {
        req.destroy();
        done(null);
      });
      req.on("error", () => done(null));
    } catch {
      done(null);
    }
  });
}

class AdBlocker {
  constructor(dataDir) {
    this.dataDir = dataDir;
    this.cacheFile = path.join(dataDir, CACHE_FILENAME);
    this.enabled = true;
    this.blockedCount = 0;
    this.dynamicDomains = new Set();
    this.syncing = false;
    this.lastSync = 0;
  }

  getRuleCount() {
    return BUILTIN_DOMAINS.size + this.dynamicDomains.size;
  }

  isEnabled() {
    return this.enabled;
  }

  setEnabled(value) {
    this.enabled = Boolean(value);
  }

  getBlockedCount() {
    return this.blockedCount;
  }

  loadCache() {
    try {
      if (!fs.existsSync(this.cacheFile)) {
        return;
      }
      const stat = fs.statSync(this.cacheFile);
      this.lastSync = stat.mtimeMs;
      const lines = fs.readFileSync(this.cacheFile, "utf8").split(/\r?\n/);
      const loaded = new Set();
      for (const line of lines) {
        if (loaded.size >= MAX_DYNAMIC_RULES) break;
        const d = line.trim().toLowerCase();
        if (d && isValidHostname(d) && !isNeverBlockedHost(d)) {
          loaded.add(d);
        }
      }
      if (loaded.size > 0) {
        this.dynamicDomains = loaded;
      }
    } catch {
      // Ignore corrupt cache and rely on built-in rules.
    }
  }

  async syncIfStale() {
    this.loadCache();
    const age = Date.now() - this.lastSync;
    if (age >= SYNC_INTERVAL_MS || this.dynamicDomains.size === 0) {
      return this.syncNow();
    }
    return { totalRules: this.getRuleCount(), updated: false };
  }

  async syncNow() {
    if (this.syncing) {
      return { totalRules: this.getRuleCount(), updated: false };
    }
    this.syncing = true;
    try {
      const merged = new Set();
      let fetched = 0;
      for (const listUrl of FILTER_LIST_URLS) {
        if (merged.size >= MAX_DYNAMIC_RULES) break;
        const text = await fetchListText(listUrl);
        if (!text) continue;
        fetched++;
        const lines = text.split(/\r?\n/);
        for (const raw of lines) {
          if (merged.size >= MAX_DYNAMIC_RULES) break;
          const host = parseHostLine(raw);
          if (host && !isNeverBlockedHost(host)) {
            merged.add(host);
          }
        }
      }
      if (fetched > 0 && merged.size > 0) {
        for (const safe of NEVER_BLOCK_DOMAINS) {
          merged.delete(safe);
        }
        try {
          fs.mkdirSync(this.dataDir, { recursive: true });
          fs.writeFileSync(this.cacheFile, Array.from(merged).join("\n"), "utf8");
        } catch {
          // Non-fatal: keep rules in memory.
        }
        this.dynamicDomains = merged;
        this.lastSync = Date.now();
        return { totalRules: this.getRuleCount(), updated: true };
      }
      return { totalRules: this.getRuleCount(), updated: false };
    } finally {
      this.syncing = false;
    }
  }

  isBlockedBrandAsset(parsedUrl) {
    const p = (parsedUrl.pathname || "").toLowerCase();
    return BRAND_ASSET_PATTERNS.some((pattern) => p.includes(pattern));
  }

  isAdDomain(host) {
    if (!host) return false;
    let candidate = host.toLowerCase();
    if (candidate.endsWith(".")) {
      candidate = candidate.slice(0, -1);
    }
    if (isNeverBlockedHost(candidate)) {
      return false;
    }
    while (true) {
      if (BUILTIN_DOMAINS.has(candidate) || this.dynamicDomains.has(candidate)) {
        return true;
      }
      const dot = candidate.indexOf(".");
      if (dot < 0 || dot >= candidate.length - 1) {
        break;
      }
      candidate = candidate.slice(dot + 1);
    }
    return false;
  }

  shouldBlock(urlStr) {
    if (!urlStr) return false;
    let parsed;
    try {
      parsed = new URL(urlStr);
    } catch {
      return false;
    }
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") {
      return false;
    }
    // Always block upstream brand logo assets so only Free Movies branding appears.
    if (this.isBlockedBrandAsset(parsed)) {
      return true;
    }
    if (!this.enabled) {
      return false;
    }
    if (this.isAdDomain(parsed.hostname)) {
      this.blockedCount++;
      return true;
    }
    const pathAndQuery = (parsed.pathname + parsed.search).toLowerCase();
    for (const pattern of AD_PATH_PATTERNS) {
      if (pathAndQuery.includes(pattern)) {
        this.blockedCount++;
        return true;
      }
    }
    return false;
  }
}

module.exports = {
  AdBlocker,
  NEVER_BLOCK_DOMAINS,
  BUILTIN_DOMAINS,
  AD_PATH_PATTERNS,
  BRAND_ASSET_PATTERNS,
  parseHostLine,
  isValidHostname,
};
