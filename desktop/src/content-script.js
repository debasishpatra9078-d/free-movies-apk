"use strict";

const FM_FAVICON_DATA_URI =
  "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'%3E" +
  "%3Cdefs%3E%3ClinearGradient id='g' x1='0' y1='0' x2='1' y2='1'%3E" +
  "%3Cstop offset='0' stop-color='%237c3aed'/%3E" +
  "%3Cstop offset='0.5' stop-color='%23ec4899'/%3E" +
  "%3Cstop offset='1' stop-color='%2306b6d4'/%3E%3C/linearGradient%3E%3C/defs%3E" +
  "%3Crect width='64' height='64' rx='16' fill='%230b0a24'/%3E" +
  "%3Ccircle cx='32' cy='32' r='22' fill='url(%23g)' fill-opacity='0.42' stroke='%23a5f3fc' stroke-width='2.5'/%3E" +
  "%3Cpath d='M26 21l18 11-18 11z' fill='%23fff'/%3E%3C/svg%3E";

const UI_THEME_SCRIPT = String.raw`(function(){
  try {
    window.__fmDesktopBar = true;
    if (!document.getElementById('fm-ui-css')) {
      var s = document.createElement('style');
      s.id = 'fm-ui-css';
      s.type = 'text/css';
      s.textContent =
        'html,body{background:#080808!important;}' +
        '::-webkit-scrollbar{width:8px;height:8px;}' +
        '::-webkit-scrollbar-track{background:#08071a;}' +
        '::-webkit-scrollbar-thumb{background:linear-gradient(180deg,rgba(124,58,237,0.68),rgba(6,182,212,0.68));border-radius:999px;}' +
        '::-webkit-scrollbar-thumb:hover{background:linear-gradient(180deg,#7c3aed,#06b6d4);}' +
        '.topbar{background:#080808!important;border-bottom:1.5px solid transparent!important;border-image:linear-gradient(90deg,rgba(124,58,237,0.72),rgba(236,72,153,0.48),rgba(6,182,212,0.72)) 1!important;padding:10px 20px 8px!important;row-gap:8px!important;}' +
        '.menu-btn{border:1.5px solid transparent!important;border-radius:12px!important;background-image:linear-gradient(135deg,#17143b,#0f0e28),linear-gradient(135deg,rgba(255,255,255,0.92),rgba(124,58,237,0.75),rgba(125,211,252,0.92))!important;background-origin:border-box!important;background-clip:padding-box,border-box!important;box-shadow:0 0 12px rgba(124,58,237,0.28),inset 0 1px 0 rgba(255,255,255,0.16)!important;}' +
        '.menu-btn span{background:linear-gradient(90deg,#ffffff,#b6f6ff,#c4b5fd)!important;box-shadow:0 0 5px rgba(165,243,252,0.55)!important;}' +
        '.topbar .search,.search{border:1.5px solid transparent!important;background-image:linear-gradient(135deg,#12102a,#0d0c22),linear-gradient(135deg,rgba(255,255,255,0.78),rgba(124,58,237,0.6),rgba(236,72,153,0.44),rgba(125,211,252,0.82))!important;background-origin:border-box!important;background-clip:padding-box,border-box!important;box-shadow:0 0 12px rgba(6,182,212,0.16)!important;}' +
        '.search .search-icon{color:#a5f3fc!important;fill:#a5f3fc!important;}' +
        '@media (min-width:961px){' +
        '.main-wrap{max-width:1680px!important;margin-left:auto!important;margin-right:auto!important;padding-left:22px!important;padding-right:22px!important;}' +
        '.filters{margin-top:0!important;margin-bottom:16px!important;gap:10px!important;flex-wrap:wrap!important;}' +
        '.card,.poster-card{transition:transform .2s ease,box-shadow .2s ease,border-color .2s ease!important;}' +
        '.card:hover,.poster-card:hover{transform:translateY(-3px)!important;border-color:rgba(165,243,252,0.78)!important;box-shadow:0 10px 26px rgba(124,58,237,0.28),0 0 14px rgba(6,182,212,0.22)!important;}' +
        '}' +
        '.sidebar-backdrop{background:rgba(4,3,14,0.72)!important;backdrop-filter:blur(6px)!important;-webkit-backdrop-filter:blur(6px)!important;}' +
        '.sidebar{background:linear-gradient(180deg,#0f0d28 0%,#08071a 100%)!important;border-right:1.5px solid rgba(125,211,252,0.45)!important;box-shadow:12px 0 36px rgba(5,3,24,0.85),2px 0 18px rgba(124,58,237,0.22)!important;padding:16px 12px 20px!important;gap:12px!important;}' +
        '.side-toggle{border:1.5px solid transparent!important;border-radius:12px!important;background-image:linear-gradient(135deg,#17143b,#0f0e28),linear-gradient(135deg,rgba(255,255,255,0.85),rgba(124,58,237,0.7),rgba(125,211,252,0.85))!important;background-origin:border-box!important;background-clip:padding-box,border-box!important;color:#b6f6ff!important;min-height:42px!important;padding:8px 14px!important;}' +
        '.side-nav{gap:6px!important;}' +
        '.side-link{min-height:42px!important;border-radius:12px!important;padding:10px 14px!important;color:#d4d4f7!important;border:1px solid rgba(125,211,252,0.14)!important;background:rgba(255,255,255,0.025)!important;}' +
        '.side-link:hover,.side-link:focus-visible{background:rgba(124,58,237,0.22)!important;border-color:rgba(165,243,252,0.42)!important;color:#fff!important;}' +
        '.side-link.is-active{background:linear-gradient(90deg,#7c3aed 0%,#ec4899 52%,#06b6d4 100%)!important;border-color:rgba(255,255,255,0.45)!important;color:#fff!important;box-shadow:0 4px 16px rgba(124,58,237,0.38)!important;}' +
        '.side-browse{border-top:1px solid rgba(125,211,252,0.28)!important;padding-top:10px!important;gap:6px!important;scrollbar-width:none!important;}' +
        '.side-browse::-webkit-scrollbar{display:none!important;}' +
        '.side-fold{border-radius:10px!important;min-height:40px!important;padding:9px 12px!important;color:#a5f3fc!important;border:1px solid rgba(125,211,252,0.16)!important;background:rgba(124,58,237,0.08)!important;}' +
        '.side-section:not(.is-collapsed) .side-fold{background:rgba(124,58,237,0.2)!important;border-color:rgba(165,243,252,0.4)!important;color:#fff!important;}' +
        '.side-item{min-height:38px!important;border-radius:10px!important;padding:8px 12px!important;color:#d6d9f0!important;}' +
        '.side-item:hover,.side-item.is-active{background:rgba(6,182,212,0.18)!important;color:#fff!important;}' +
        '.side-count{background:rgba(124,58,237,0.28)!important;color:#b6f6ff!important;border:1px solid rgba(125,211,252,0.28)!important;border-radius:999px!important;padding:1px 8px!important;font-size:.72rem!important;font-weight:600!important;}' +
        '.filter-pill,.btn-ghost,.pager-btn,.pager-num,.hero-chip,.badge-chip,.card,.poster-card{border-color:rgba(125,211,252,0.38)!important;}' +
        '.filter-pill,.btn-ghost{box-shadow:0 0 8px rgba(124,58,237,0.15)!important;}' +
        '.filter-pill.is-active,.filter-pill-logo.is-active{border-color:#a5f3fc!important;box-shadow:0 0 0 1.5px rgba(165,243,252,0.85) inset,0 0 12px rgba(6,182,212,0.3)!important;}' +
        '.hero,.poster{border-color:rgba(165,243,252,0.32)!important;}' +
        '.topbar-logo,.topbar .logo,header .logo,.site-logo,.navbar-brand,.brand,.brand-logo,.app-logo,' +
        '.sidebar-brand,.sidebar-logo,.side-brand,.side-logo,.watermark,.site-watermark,.brand-badge,' +
        'a[aria-label*="hdplay" i],a[aria-label*="hd4u" i],a[aria-label*="hdhub" i],' +
        'a[title*="hdplay" i],a[title*="hd4u" i],a[title*="hdhub" i],' +
        'img[src*="hdplay" i],img[alt*="hdplay" i],img[title*="hdplay" i],' +
        'img[src*="hd4u" i],img[alt*="hd4u" i],img[title*="hd4u" i],' +
        'img[src*="hdhub" i],img[alt*="hdhub" i],img[title*="hdhub" i],img[data-fm-replaced],' +
        'header img[src*="logo" i],.topbar img[src*="logo" i],.sidebar img[src*="logo" i],footer img,' +
        '#nprogress,.nprogress,.loading-bar,.pace,.pace-progress,.page-loader,#preloader,[role="progressbar"],' +
        'a[href*="t.me"],a[href*="telegram"],.telegram,.telegram-float,.tg-float,.whatsapp-float,' +
        '[class*="telegram" i],[id*="telegram" i],img[src*="telegram" i],img[alt*="telegram" i],' +
        'footer,#footer,.footer,.site-footer,.page-footer,.bottom-bar,.bottom-nav,.bottom-menu,' +
        '.sticky-bottom,.fixed-bottom,[role="contentinfo"],.disclaimer,.copyright,' +
        'iframe[src*="hdhub4u"],iframe[src*="hdplay4u"]' +
        '{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;max-height:0!important;margin:0!important;padding:0!important;overflow:hidden!important;pointer-events:none!important;}';
      (document.head || document.documentElement).appendChild(s);
    }

    var BRAND_RE = /(hd\s*play\s*4\s*u|hdplay4u|hd\s*hub\s*4\s*u|hdhub4u|hd4u)(\.[a-z0-9.-]+)?/gi;
    var FM_ICON = ` + JSON.stringify(FM_FAVICON_DATA_URI) + String.raw`;

    function scrubText(str) {
      if (!str || !BRAND_RE.test(str)) return str;
      BRAND_RE.lastIndex = 0;
      return str.replace(BRAND_RE, 'Free Movies');
    }

    function scrubBrand() {
      try {
        if (document.title) {
          var nt = scrubText(document.title).replace(/\s*[|\-–—•]+\s*$/, '').trim();
          if (nt && nt !== document.title) {
            document.title = nt;
          } else if (/hd\s*play|hd\s*hub|hd4u/i.test(document.title)) {
            document.title = 'Free Movies';
          }
        }
        if (document.head) {
          var manifests = document.head.querySelectorAll('link[rel="manifest"]');
          for (var mf = 0; mf < manifests.length; mf++) {
            if (manifests[mf].parentNode) manifests[mf].parentNode.removeChild(manifests[mf]);
          }
          var icons = document.head.querySelectorAll('link[rel*="icon" i],link[rel="apple-touch-icon"]');
          var hasFmIcon = false;
          for (var ic = 0; ic < icons.length; ic++) {
            if (icons[ic].getAttribute('data-fm-icon') === '1') {
              hasFmIcon = true;
              continue;
            }
            icons[ic].setAttribute('href', FM_ICON);
            icons[ic].setAttribute('type', 'image/svg+xml');
            icons[ic].setAttribute('data-fm-icon', '1');
            hasFmIcon = true;
          }
          if (!hasFmIcon) {
            var ln = document.createElement('link');
            ln.rel = 'icon';
            ln.type = 'image/svg+xml';
            ln.href = FM_ICON;
            ln.setAttribute('data-fm-icon', '1');
            document.head.appendChild(ln);
          }
          var metas = document.head.querySelectorAll('meta[property="og:site_name"],meta[property="og:title"],meta[name="twitter:title"],meta[name="application-name"],meta[name="apple-mobile-web-app-title"],meta[name="author"],meta[name="description"]');
          for (var mt = 0; mt < metas.length; mt++) {
            var mc = metas[mt].getAttribute('content');
            if (mc) {
              var nm = scrubText(mc);
              if (nm !== mc) metas[mt].setAttribute('content', nm);
            }
          }
        }
        var logos = document.querySelectorAll('.topbar-logo,.topbar .logo,header .logo,.site-logo,.navbar-brand,.sidebar-brand,.sidebar-logo,.side-brand,.side-logo,img[src*="hdplay" i],img[alt*="hdplay" i],img[title*="hdplay" i],img[src*="hdhub" i],img[alt*="hdhub" i],img[title*="hdhub" i],img[src*="hd4u" i],img[alt*="hd4u" i],header img[src*="logo" i],.topbar img[src*="logo" i],.sidebar img[src*="logo" i]');
        for (var i = 0; i < logos.length; i++) {
          if (logos[i].closest && logos[i].closest('.filter-pill-logo')) continue;
          logos[i].style.setProperty('display', 'none', 'important');
          logos[i].style.setProperty('visibility', 'hidden', 'important');
        }
        var attrEls = document.querySelectorAll('[aria-label],[title],[placeholder],[alt]');
        var attrs = ['aria-label', 'title', 'placeholder', 'alt'];
        for (var ae = 0; ae < Math.min(attrEls.length, 400); ae++) {
          for (var ai = 0; ai < attrs.length; ai++) {
            var av = attrEls[ae].getAttribute(attrs[ai]);
            if (av) {
              var nav = scrubText(av);
              if (nav !== av) attrEls[ae].setAttribute(attrs[ai], nav);
            }
          }
        }
        var root = document.body || document.documentElement;
        if (root) {
          var w = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null, false);
          var n;
          while ((n = w.nextNode())) {
            if (n.nodeValue) {
              BRAND_RE.lastIndex = 0;
              if (BRAND_RE.test(n.nodeValue)) {
                var pe = n.parentElement;
                if (pe && !/^(SCRIPT|STYLE|TEXTAREA|INPUT)$/i.test(pe.tagName)) {
                  BRAND_RE.lastIndex = 0;
                  n.nodeValue = n.nodeValue.replace(BRAND_RE, 'Free Movies');
                }
              }
            }
          }
        }
      } catch (e) {}
    }

    scrubBrand();
    if (!window.__fmUiObserver && window.MutationObserver) {
      window.__fmUiObserver = new MutationObserver(function() {
        if (window.__fmTimer) return;
        window.__fmTimer = setTimeout(function() {
          window.__fmTimer = null;
          scrubBrand();
        }, 180);
      });
      window.__fmUiObserver.observe(document.documentElement, { childList: true, subtree: true });
      ['pushState', 'replaceState'].forEach(function(fn) {
        var _o = history[fn];
        if (_o) {
          history[fn] = function() {
            var r = _o.apply(this, arguments);
            setTimeout(scrubBrand, 40);
            return r;
          };
        }
      });
      window.addEventListener('popstate', function() { setTimeout(scrubBrand, 40); });
      window.addEventListener('hashchange', function() { setTimeout(scrubBrand, 40); });
    }
  } catch (e) {}
})();`;

const AD_SHIELD_SCRIPT = String.raw`(function(){
  try {
    window.__fmAdBlockOn = true;
    if (!window.__fmShield) {
      window.__fmShield = true;
      var _origOpen = window.open;
      window.open = function() {
        if (window.__fmAdBlockOn) return null;
        return _origOpen ? _origOpen.apply(this, arguments) : null;
      };
      if (window.Notification) {
        try {
          var _origNP = Notification.requestPermission;
          Notification.requestPermission = function() {
            if (window.__fmAdBlockOn) return Promise.resolve('denied');
            return _origNP ? _origNP.apply(this, arguments) : Promise.resolve('default');
          };
        } catch (e) {}
      }
      if (navigator.sendBeacon) {
        var _sb = navigator.sendBeacon.bind(navigator);
        navigator.sendBeacon = function(u, d) {
          if (window.__fmAdBlockOn && /doubleclick|googlesyndication|popads|adsterra|exoclick|histats|analytics|yandex|propeller|monetag|hilltop|clickadu|admaven/i.test(String(u))) {
            return true;
          }
          return _sb(u, d);
        };
      }
    }
    if (!document.getElementById('fm-shield-css')) {
      var s = document.createElement('style');
      s.id = 'fm-shield-css';
      s.type = 'text/css';
      s.textContent =
        'ins.adsbygoogle,.adsbygoogle,[data-ad-slot],[data-ad-client],[data-ad-format],[data-popunder],[data-anchor-status],' +
        '.ad-banner,.banner-ad,.ad-container,.ad-wrapper,.ad-overlay,.ad-box,.ad-slot,.ad-unit,' +
        '.ad-pop,.ad-popup,.ad-sticky,.sticky-footer-ad,.fixed-ad,.floating-banner,.bottom-popup,.pop-bottom,' +
        '.popup-ad,.floating-ad,.sticky-ad,.interstitial-ad,.native-ad,.sponsored-ad,.grippy-host,' +
        '.push-popup,.notification-popup,.ad-toast,.promo-popup,.bottom-banner,.btm-banner,.btm-ad,#btm-ad,#bottom-ad,#anchor-ad,' +
        '#ad-overlay,#popup-ad,#floating-ad,#sticky-ad,#banner-ad,#ad-banner,#ads-container,#at-cv-lightbox,' +
        '[id^="aswift_"],[id^="google_ads"],iframe[name^="google_ads"],iframe[id^="aswift"],' +
        '[class*="ad-bottom" i],[id*="ad-bottom" i],[class*="bottom-ad" i],[id*="bottom-ad" i],' +
        '[class*="popunder" i],[id*="popunder" i],[class*="vignette" i],[id*="vignette" i],' +
        '[class*="push-notif" i],[id*="push-notif" i],[class*="interstitial" i],[id*="interstitial" i],' +
        'div[style*="position:fixed"][style*="bottom"],div[style*="position: fixed"][style*="bottom"],' +
        'aside[style*="position:fixed"][style*="bottom"],aside[style*="position: fixed"][style*="bottom"],' +
        'iframe[style*="position:fixed"],iframe[style*="position: fixed"],' +
        'iframe[src*="doubleclick.net"],iframe[src*="googlesyndication.com"],' +
        'iframe[src*="adsterra"],iframe[src*="highperformanceformat"],' +
        'iframe[src*="exoclick"],iframe[src*="popads"],iframe[src*="popcash"],' +
        'iframe[src*="propellerads"],iframe[src*="juicyads"],' +
        'iframe[src*="mgid.com"],iframe[src*="taboola.com"],iframe[src*="outbrain.com"],' +
        'iframe[src*="monetag"],iframe[src*="clickadu"],iframe[src*="hilltopads"],' +
        'iframe[src*="ad-maven"],iframe[src*="trafficjunky"],iframe[src*="tsyndicate"],' +
        'iframe[src*="effectivegatecpm"],iframe[src*="profitablegatecpm"],iframe[src*="acscdn"],iframe[src*="realsrv"]' +
        '{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;max-height:0!important;margin:0!important;padding:0!important;overflow:hidden!important;opacity:0!important;pointer-events:none!important;}';
      (document.head || document.documentElement).appendChild(s);
    }
    function isProtected(el) {
      if (!el || el === document.body || el === document.documentElement) return true;
      if (el.matches('.topbar,.topbar *,.sidebar,.sidebar *,.sidebar-backdrop,.menu-btn,.main-wrap,.catalog')) return true;
      if (el.tagName === 'VIDEO' || el.querySelector('video,.topbar,.sidebar,.main-wrap,.catalog')) return true;
      return false;
    }
    function hasExternalLink(el, curHost) {
      var links = el.querySelectorAll('a[href]');
      for (var i = 0; i < links.length; i++) {
        var h = (links[i].getAttribute('href') || '').trim();
        if (/^https?:\/\//i.test(h)) {
          try {
            var u = new URL(h);
            if (u.hostname && u.hostname !== curHost) return true;
          } catch (e) {
            return true;
          }
        }
      }
      return false;
    }
    function hideAdNode(el) {
      try {
        el.style.setProperty('display', 'none', 'important');
        el.style.setProperty('visibility', 'hidden', 'important');
        el.style.setProperty('opacity', '0', 'important');
        el.style.setProperty('height', '0px', 'important');
        el.style.setProperty('pointer-events', 'none', 'important');
        if (el.tagName === 'IFRAME' && el.parentNode) el.parentNode.removeChild(el);
      } catch (e) {}
    }
    function killBottomAds() {
      if (!window.__fmAdBlockOn) return;
      try {
        var vh = window.innerHeight || document.documentElement.clientHeight || 800;
        var vw = window.innerWidth || document.documentElement.clientWidth || 1280;
        var curHost = location.hostname || '';
        var cands = document.querySelectorAll('body > div,body > aside,body > section,body > iframe,body > ins,iframe,[style*="fixed"],[style*="sticky"]');
        for (var i = 0; i < Math.min(cands.length, 350); i++) {
          var el = cands[i];
          if (isProtected(el)) continue;
          var cs = getComputedStyle(el);
          if (cs.display === 'none' || cs.visibility === 'hidden') continue;
          var pos = cs.position;
          if (pos !== 'fixed' && pos !== 'sticky') continue;
          var r = el.getBoundingClientRect();
          if (r.width < 50 || r.height < 18) continue;
          var z = parseInt(cs.zIndex, 10);
          if (isNaN(z)) z = 0;
          var nearBottom = r.bottom >= vh - 180 && r.top >= vh * 0.28 && r.height <= Math.min(360, vh * 0.58);
          var isHighOverlay = el.parentElement === document.body && z >= 9999 && r.width >= vw * 0.3;
          if (!nearBottom && !isHighOverlay) continue;
          var isAdFrame = el.tagName === 'IFRAME' || !!el.querySelector('iframe,ins,.adsbygoogle,[data-ad-slot],[data-ad-client]');
          var hasExt = hasExternalLink(el, curHost);
          var hasClose = /[×✕✖]|\b(close|skip|dismiss)\b/i.test((el.textContent || '').slice(0, 120));
          var hasAdWord = /\b(ad|ads|sponsored|telegram|install|download\s*app|casino|bet|bonus|win|free\s*spin|claim|allow\s*notif|18\+|rummy|poker|ludo|aviator)\b/i.test(el.textContent || '');
          var isGhost = parseFloat(cs.opacity) < 0.08 && z >= 500;
          if (isAdFrame || hasExt || z >= 999 || (hasClose && el.querySelector('img,a')) || hasAdWord || isGhost) {
            hideAdNode(el);
          }
        }
      } catch (e) {}
    }
    window.__fmKillBottomAds = killBottomAds;
    killBottomAds();
    if (!window.__fmAdObserver && window.MutationObserver) {
      window.__fmAdObserver = new MutationObserver(function() {
        if (!window.__fmAdBlockOn) return;
        if (window.__fmAdScanTimer) return;
        window.__fmAdScanTimer = setTimeout(function() {
          window.__fmAdScanTimer = null;
          killBottomAds();
        }, 120);
      });
      window.__fmAdObserver.observe(document.documentElement, { childList: true, subtree: true });
    }
    if (!window.__fmAdInterval) {
      window.__fmAdInterval = setInterval(function() {
        if (window.__fmAdBlockOn) killBottomAds();
      }, 650);
    }
  } catch (e) {}
})();`;

const DISABLE_AD_SHIELD_SCRIPT =
  "window.__fmAdBlockOn=false;var el=document.getElementById('fm-shield-css');if(el&&el.parentNode)el.parentNode.removeChild(el);";

module.exports = {
  UI_THEME_SCRIPT,
  AD_SHIELD_SCRIPT,
  DISABLE_AD_SHIELD_SCRIPT,
  FM_FAVICON_DATA_URI,
};
