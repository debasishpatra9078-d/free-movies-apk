package com.freemovies.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.webkit.WebResourceResponse;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Local ad, pop-under, redirect, tracker blocker and Free Movies UI/branding engine.
 *
 * Combines:
 *  1. Built-in instant blocklist (works offline from launch).
 *  2. Auto-updating public filter lists cached locally on device.
 *  3. Narrow URL-path filters for ad scripts, VAST/VMAP tags, and upstream brand logo assets.
 *  4. Responsive aurora UI theme (phone + tablet + desktop) and full branding scrubber.
 */
final class AdBlocker {

    interface SyncCallback {
        void onComplete(int totalRules, boolean updated);
    }

    private static final byte[] EMPTY_BYTES = new byte[0];
    private static final String CACHE_FILE = "ad_shield_domains.txt";
    private static final String PREF_LAST_SYNC = "ad_shield_last_sync";
    private static final long SYNC_INTERVAL_MS = 24L * 60L * 60L * 1000L;
    private static final int MAX_DYNAMIC_RULES = 120_000;

    private static final String[] FILTER_LIST_URLS = new String[]{
            "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=plain&showintro=0&mimetype=plaintext",
            "https://adaway.org/hosts.txt",
            "https://raw.githubusercontent.com/anudeepND/blacklist/master/adservers.txt"
    };

    private static final Set<String> NEVER_BLOCK_DOMAINS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "hdplay4u.net",
            "hdplay4u.tv",
            "localhost"
    )));

    private static final Set<String> BUILTIN_DOMAINS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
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
            "flagcounter.com"
    )));

    private static final String[] AD_PATH_PATTERNS = new String[]{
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
            "/anti-adblock"
    };

    // Upstream brand logo asset paths blocked at the network layer so they never even download.
    private static final String[] BRAND_ASSET_PATTERNS = new String[]{
            "hdplay4u-logo",
            "hdplay4u_logo",
            "hdplay-logo",
            "hd4u-logo",
            "hdhub4u-logo",
            "hdhub-logo"
    };

    // Inline Free Movies aurora play favicon replacing any upstream site favicon/apple-touch-icon.
    private static final String FM_FAVICON_DATA_URI =
            "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'%3E"
                    + "%3Cdefs%3E%3ClinearGradient id='g' x1='0' y1='0' x2='1' y2='1'%3E"
                    + "%3Cstop offset='0' stop-color='%237c3aed'/%3E"
                    + "%3Cstop offset='0.5' stop-color='%23ec4899'/%3E"
                    + "%3Cstop offset='1' stop-color='%2306b6d4'/%3E%3C/linearGradient%3E%3C/defs%3E"
                    + "%3Crect width='64' height='64' rx='16' fill='%230b0a24'/%3E"
                    + "%3Ccircle cx='32' cy='32' r='22' fill='url(%23g)' fill-opacity='0.42' stroke='%23a5f3fc' stroke-width='2.5'/%3E"
                    + "%3Cpath d='M26 21l18 11-18 11z' fill='%23fff'/%3E%3C/svg%3E";

    // Always-on UI theme + responsive phone/tablet/desktop styling + complete branding scrubber.
    static final String UI_THEME_SCRIPT =
            "(function(){"
                    + "try{"
                    + "if(!document.getElementById('fm-ui-css')){"
                    + "var s=document.createElement('style');"
                    + "s.id='fm-ui-css';"
                    + "s.type='text/css';"
                    + "s.textContent="
                    + "'html,body{background:#080808!important;}"
                    + "video{filter:none!important;opacity:1!important;}"
                    + "::-webkit-scrollbar{width:8px;height:8px;}"
                    + "::-webkit-scrollbar-track{background:#08071a;}"
                    + "::-webkit-scrollbar-thumb{background:linear-gradient(180deg,rgba(124,58,237,0.68),rgba(6,182,212,0.68));border-radius:999px;}"
                    + "::-webkit-scrollbar-thumb:hover{background:linear-gradient(180deg,#7c3aed,#06b6d4);}"
                    + ".topbar{background:#080808!important;"
                    + "border-bottom:1.5px solid transparent!important;"
                    + "border-image:linear-gradient(90deg,rgba(124,58,237,0.72),rgba(236,72,153,0.48),rgba(6,182,212,0.72)) 1!important;"
                    + "padding-top:10px!important;padding-bottom:8px!important;"
                    + "padding-left:12px!important;padding-right:12px!important;row-gap:8px!important;}"
                    + ".menu-btn{border:1.5px solid transparent!important;"
                    + "border-radius:12px!important;"
                    + "background-image:linear-gradient(135deg,#17143b,#0f0e28),linear-gradient(135deg,rgba(255,255,255,0.92),rgba(124,58,237,0.75),rgba(125,211,252,0.92))!important;"
                    + "background-origin:border-box!important;"
                    + "background-clip:padding-box,border-box!important;"
                    + "box-shadow:0 0 12px rgba(124,58,237,0.28),inset 0 1px 0 rgba(255,255,255,0.16)!important;}"
                    + ".menu-btn span{background:linear-gradient(90deg,#ffffff,#b6f6ff,#c4b5fd)!important;"
                    + "box-shadow:0 0 5px rgba(165,243,252,0.55)!important;}"
                    + ".topbar .search,.search{border:1.5px solid transparent!important;"
                    + "background-image:linear-gradient(135deg,#12102a,#0d0c22),linear-gradient(135deg,rgba(255,255,255,0.78),rgba(124,58,237,0.6),rgba(236,72,153,0.44),rgba(125,211,252,0.82))!important;"
                    + "background-origin:border-box!important;"
                    + "background-clip:padding-box,border-box!important;"
                    + "box-shadow:0 0 12px rgba(6,182,212,0.16)!important;}"
                    + ".search .search-icon{color:#a5f3fc!important;fill:#a5f3fc!important;}"
                    // Phone layout (<= 960px)
                    + "@media (max-width:960px){"
                    + ".main-wrap{padding-left:10px!important;padding-right:10px!important;}"
                    + ".catalog,.series-page,.series-list,.series-grid,.series-detail,.series-section,.watch-page,.detail{margin-top:0!important;padding-top:0!important;}"
                    + ".series-page,.series-list,.series-grid,.series-detail,.watch-page,.detail{padding-left:10px!important;padding-right:10px!important;box-sizing:border-box!important;}"
                    + ".main-wrap .series-page,.main-wrap .series-list,.main-wrap .series-grid,.main-wrap .series-detail,.main-wrap .watch-page,.main-wrap .detail{padding-left:0!important;padding-right:0!important;}"
                    + ".series-page>.hero,.series-detail>.hero,.detail>.hero,.main-wrap>.hero,.series-hero{margin-top:0!important;}"
                    + ".filters{margin-top:0!important;margin-bottom:12px!important;padding-bottom:2px!important;gap:8px!important;}"
                    + ".filter-pill{min-height:36px!important;font-size:.82rem!important;}"
                    + ".filter-pill-logo{padding:4px 10px!important;}"
                    + "}"
                    // Tablet / Desktop wide-screen layout (>= 961px)
                    + "@media (min-width:961px){"
                    + ".topbar{padding-left:20px!important;padding-right:20px!important;}"
                    + ".main-wrap{max-width:1680px!important;margin-left:auto!important;margin-right:auto!important;padding-left:20px!important;padding-right:20px!important;}"
                    + ".filters{margin-top:0!important;margin-bottom:16px!important;gap:10px!important;flex-wrap:wrap!important;}"
                    + ".card,.poster-card{transition:transform .2s ease,box-shadow .2s ease,border-color .2s ease!important;}"
                    + ".card:hover,.poster-card:hover{transform:translateY(-3px)!important;border-color:rgba(165,243,252,0.78)!important;box-shadow:0 10px 26px rgba(124,58,237,0.28),0 0 14px rgba(6,182,212,0.22)!important;}"
                    + "}"
                    // Optimized 3-lines sidebar drawer
                    + ".sidebar-backdrop{background:rgba(4,3,14,0.72)!important;backdrop-filter:blur(6px)!important;-webkit-backdrop-filter:blur(6px)!important;}"
                    + ".sidebar{background:linear-gradient(180deg,#0f0d28 0%,#08071a 100%)!important;"
                    + "border-right:1.5px solid rgba(125,211,252,0.45)!important;"
                    + "box-shadow:12px 0 36px rgba(5,3,24,0.85),2px 0 18px rgba(124,58,237,0.22)!important;"
                    + "padding:16px 12px 20px!important;gap:12px!important;}"
                    + ".side-toggle{border:1.5px solid transparent!important;border-radius:12px!important;"
                    + "background-image:linear-gradient(135deg,#17143b,#0f0e28),linear-gradient(135deg,rgba(255,255,255,0.85),rgba(124,58,237,0.7),rgba(125,211,252,0.85))!important;"
                    + "background-origin:border-box!important;background-clip:padding-box,border-box!important;"
                    + "color:#b6f6ff!important;min-height:42px!important;padding:8px 14px!important;}"
                    + ".side-nav{gap:6px!important;}"
                    + ".side-link{min-height:42px!important;border-radius:12px!important;padding:10px 14px!important;"
                    + "color:#d4d4f7!important;border:1px solid rgba(125,211,252,0.14)!important;background:rgba(255,255,255,0.025)!important;}"
                    + ".side-link:hover,.side-link:focus-visible{background:rgba(124,58,237,0.22)!important;border-color:rgba(165,243,252,0.42)!important;color:#fff!important;}"
                    + ".side-link.is-active{background:linear-gradient(90deg,#7c3aed 0%,#ec4899 52%,#06b6d4 100%)!important;"
                    + "border-color:rgba(255,255,255,0.45)!important;color:#fff!important;box-shadow:0 4px 16px rgba(124,58,237,0.38)!important;}"
                    + ".side-browse{border-top:1px solid rgba(125,211,252,0.28)!important;padding-top:10px!important;gap:6px!important;scrollbar-width:none!important;}"
                    + ".side-browse::-webkit-scrollbar{display:none!important;}"
                    + ".side-fold{border-radius:10px!important;min-height:40px!important;padding:9px 12px!important;"
                    + "color:#a5f3fc!important;border:1px solid rgba(125,211,252,0.16)!important;background:rgba(124,58,237,0.08)!important;}"
                    + ".side-section:not(.is-collapsed) .side-fold{background:rgba(124,58,237,0.2)!important;border-color:rgba(165,243,252,0.4)!important;color:#fff!important;}"
                    + ".side-item{min-height:38px!important;border-radius:10px!important;padding:8px 12px!important;color:#d6d9f0!important;}"
                    + ".side-item:hover,.side-item.is-active{background:rgba(6,182,212,0.18)!important;color:#fff!important;}"
                    + ".side-count{background:rgba(124,58,237,0.28)!important;color:#b6f6ff!important;border:1px solid rgba(125,211,252,0.28)!important;"
                    + "border-radius:999px!important;padding:1px 8px!important;font-size:.72rem!important;font-weight:600!important;}"
                    // Outer borders across the rest of the UI
                    + ".filter-pill,.btn-ghost,.pager-btn,.pager-num,.hero-chip,.badge-chip,.card,.poster-card{"
                    + "border-color:rgba(125,211,252,0.38)!important;}"
                    + ".filter-pill,.btn-ghost{box-shadow:0 0 8px rgba(124,58,237,0.15)!important;}"
                    + ".filter-pill.is-active,.filter-pill-logo.is-active{border-color:#a5f3fc!important;"
                    + "box-shadow:0 0 0 1.5px rgba(165,243,252,0.85) inset,0 0 12px rgba(6,182,212,0.3)!important;}"
                    + ".hero,.poster{border-color:rgba(165,243,252,0.32)!important;}"
                    // Hide ALL upstream logos, branding badges, Telegram/WhatsApp clutter, web loaders, and footers
                    + ".topbar-logo,.topbar .logo,header .logo,.site-logo,.navbar-brand,.brand,.brand-logo,.app-logo,"
                    + ".sidebar-brand,.sidebar-logo,.side-brand,.side-logo,.watermark,.site-watermark,.brand-badge,"
                    + "a[aria-label*=\"hdplay\" i],a[aria-label*=\"hd4u\" i],a[aria-label*=\"hdhub\" i],"
                    + "a[title*=\"hdplay\" i],a[title*=\"hd4u\" i],a[title*=\"hdhub\" i],"
                    + "img[src*=\"hdplay\" i],img[alt*=\"hdplay\" i],img[title*=\"hdplay\" i],"
                    + "img[src*=\"hd4u\" i],img[alt*=\"hd4u\" i],img[title*=\"hd4u\" i],"
                    + "img[src*=\"hdhub\" i],img[alt*=\"hdhub\" i],img[title*=\"hdhub\" i],img[data-fm-replaced],"
                    + "header img[src*=\"logo\" i],.topbar img[src*=\"logo\" i],.sidebar img[src*=\"logo\" i],footer img,"
                    + "#nprogress,.nprogress,.loading-bar,.pace,.pace-progress,.page-loader,#preloader,[role=\"progressbar\"],"
                    + "a[href*=\"t.me\"],a[href*=\"telegram\"],.telegram,.telegram-float,.tg-float,.whatsapp-float,"
                    + "[class*=\"telegram\" i],[id*=\"telegram\" i],img[src*=\"telegram\" i],img[alt*=\"telegram\" i],"
                    + "footer,#footer,.footer,.site-footer,.page-footer,.bottom-bar,.bottom-nav,.bottom-menu,"
                    + ".sticky-bottom,.fixed-bottom,[role=\"contentinfo\"],.disclaimer,.copyright,"
                    + "iframe[src*=\"hdhub4u\"],iframe[src*=\"hdplay4u\"]"
                    + "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;"
                    + "max-height:0!important;margin:0!important;padding:0!important;overflow:hidden!important;"
                    + "pointer-events:none!important;}';"
                    + "(document.head||document.documentElement).appendChild(s);"
                    + "}"
                    + "function syncTopGap(){"
                    + "try{"
                    + "var tb=document.querySelector('.topbar');"
                    + "if(!tb)return;"
                    + "var tbCs=getComputedStyle(tb);"
                    + "if(tbCs.display==='none'||tbCs.visibility==='hidden')return;"
                    + "var tbRect=tb.getBoundingClientRect();"
                    + "if(tbRect.height<10)return;"
                    + "var sr=tb.querySelector('.search');"
                    + "var gap=8;"
                    + "if(sr){"
                    + "var srRect=sr.getBoundingClientRect();"
                    + "if(srRect.height>0){"
                    + "var measured=Math.round(tbRect.bottom-srRect.bottom);"
                    + "if(measured>=2&&measured<=32)gap=measured;"
                    + "}"
                    + "}"
                    + "var pos=tbCs.position;"
                    + "var isOverlayTb=(pos==='fixed'||pos==='sticky'||pos==='absolute');"
                    + "var topPad=isOverlayTb?Math.round(tbRect.height):0;"
                    + "function isVis(el){if(!el)return false;var c=getComputedStyle(el);return c.display!=='none'&&c.visibility!=='hidden';}"
                    + "function setImp(el,p,v){if(el.style.getPropertyValue(p)!==v||el.style.getPropertyPriority(p)!=='important')el.style.setProperty(p,v,'important');}"
                    + "var activeTop=[];var activeGap=[];"
                    + "var mwList=document.querySelectorAll('.main-wrap');"
                    + "var wrap=null;"
                    + "for(var i=0;i<mwList.length;i++){if(isVis(mwList[i])){wrap=mwList[i];break;}}"
                    + "if(!wrap){"
                    + "var alts=document.querySelectorAll('main,.content,.series-page,.series-detail,.detail,.watch-page');"
                    + "for(var a=0;a<alts.length;a++){"
                    + "if(isVis(alts[a])&&!alts[a].closest('.sidebar,.topbar')){wrap=alts[a];break;}"
                    + "}"
                    + "}"
                    + "var fls=document.querySelectorAll('.filters');"
                    + "var anyFilterVis=false;"
                    + "for(var f=0;f<fls.length;f++){"
                    + "if(isVis(fls[f])&&!fls[f].closest('.sidebar,.topbar')){"
                    + "anyFilterVis=true;"
                    + "setImp(fls[f],'margin-top','0px');"
                    + "setImp(fls[f],'padding-top',gap+'px');"
                    + "if(fls[f].getAttribute('data-fm-gap')!=='1')fls[f].setAttribute('data-fm-gap','1');"
                    + "activeGap.push(fls[f]);"
                    + "}"
                    + "}"
                    + "var wrapTop=topPad;"
                    + "if(!anyFilterVis&&wrap){"
                    + "var target=null;"
                    + "var cands=wrap.querySelectorAll('.series-page,.series-list,.series-grid,.series-detail,.series-section,.catalog,.hero,.series-hero,.detail,.watch-page,.section-head,.page-title');"
                    + "for(var c=0;c<cands.length;c++){"
                    + "if(isVis(cands[c])&&!cands[c].closest('.sidebar,.topbar')){target=cands[c];break;}"
                    + "}"
                    + "if(!target&&wrap.children){"
                    + "for(var k=0;k<wrap.children.length;k++){"
                    + "var ch=wrap.children[k];"
                    + "if(isVis(ch)&&ch!==tb&&!/^(SCRIPT|STYLE|LINK)$/i.test(ch.tagName)){target=ch;break;}"
                    + "}"
                    + "}"
                    + "if(!target||target===wrap){wrapTop=topPad+gap;}"
                    + "else{"
                    + "setImp(target,'margin-top','0px');"
                    + "setImp(target,'padding-top',gap+'px');"
                    + "if(target.getAttribute('data-fm-gap')!=='1')target.setAttribute('data-fm-gap','1');"
                    + "activeGap.push(target);"
                    + "}"
                    + "}"
                    + "if(wrap&&wrapTop>0){"
                    + "setImp(wrap,'padding-top',wrapTop+'px');"
                    + "if(wrap.getAttribute('data-fm-top')!=='1')wrap.setAttribute('data-fm-top','1');"
                    + "activeTop.push(wrap);"
                    + "}"
                    + "var prevTop=document.querySelectorAll('[data-fm-top]');"
                    + "for(var pt=0;pt<prevTop.length;pt++){if(activeTop.indexOf(prevTop[pt])===-1){prevTop[pt].style.removeProperty('padding-top');prevTop[pt].removeAttribute('data-fm-top');}}"
                    + "var prevGap=document.querySelectorAll('[data-fm-gap]');"
                    + "for(var pg=0;pg<prevGap.length;pg++){if(activeGap.indexOf(prevGap[pg])===-1){prevGap[pg].style.removeProperty('padding-top');prevGap[pg].style.removeProperty('margin-top');prevGap[pg].removeAttribute('data-fm-gap');}}"
                    + "}catch(e){}"
                    + "}"
                    + "function isExplicitMovieUrl(p,q,h){"
                    + "var np=(p||'').toLowerCase().replace(/\\/+$/,'');"
                    + "var qh=((q||'')+(h||'')).toLowerCase();"
                    + "if(/^\\/(movies?|films?|bollywood|hollywood|south|hindi|dual-audio)(\\/|$)/i.test(np))return true;"
                    + "if(/[?&]type=(movie|movies|film)(&|$)/i.test(q||''))return true;"
                    + "if(/#movie/i.test(qh))return true;"
                    + "return false;"
                    + "}"
                    + "function isElShown(el){"
                    + "if(!el)return false;"
                    + "var cs=getComputedStyle(el);"
                    + "if(cs.display==='none'||cs.visibility==='hidden'||parseFloat(cs.opacity)<0.15)return false;"
                    + "var r=el.getBoundingClientRect();"
                    + "return r.width>10&&r.height>10;"
                    + "}"
                    + "function isSeriesPage(p,q,h){"
                    + "var np=(p||'').toLowerCase().replace(/\\/+$/,'');"
                    + "if(/^\\/(web[-_]?series|series|tv[-_]?shows?|tv|shows?)(\\/|$)/i.test(np))return true;"
                    + "if(/\\/(seasons?|episodes?)(\\/|$)/i.test(np))return true;"
                    + "if(/[?&](type=(series|tv|show|web[-_]?series)|episode=|season=)/i.test(q||''))return true;"
                    + "if(/#(series|tv)/i.test(h||''))return true;"
                    + "var b=document.body;"
                    + "if(b&&(b.classList.contains('is-series')||b.classList.contains('is-series-demo')||b.classList.contains('is-series-detail')||b.classList.contains('series-open')))return true;"
                    + "var activeTabs=document.querySelectorAll('.side-link.is-active,.side-item.is-active,.filter-pill.is-active,[aria-current=\"page\"]');"
                    + "for(var t=0;t<activeTabs.length;t++){"
                    + "var at=((activeTabs[t].textContent||'')+' '+(activeTabs[t].getAttribute('href')||'')).toLowerCase();"
                    + "if(/\\b(web\\s*series|tv\\s*shows?|series)\\b/i.test(at))return true;"
                    + "}"
                    + "var sel='.series-page,.series-detail,.series-list,.series-grid,.episodes,.episode-list,#episodes,.season-list,.seasons,[data-type=\"series\"].detail,[class*=\"episode-list\" i],[class*=\"ep-list\" i],[class*=\"season-list\" i]';"
                    + "var dlgs=document.querySelectorAll('[role=\"dialog\"],.modal,.detail-modal,.watch-modal,.overlay,.sheet,.player-overlay');"
                    + "for(var d=0;d<dlgs.length;d++){"
                    + "var dlg=dlgs[d];"
                    + "if(!isElShown(dlg))continue;"
                    + "if(dlg.querySelector(sel))return true;"
                    + "var dtxt=(dlg.innerText||dlg.textContent||'').slice(0,5000);"
                    + "if(/\\b\\d+\\s+episodes?\\b|\\b\\d+\\.\\s*episode\\s*\\d+\\b/i.test(dtxt))return true;"
                    + "if(/\\bseason\\s*\\d+\\b/i.test(dtxt)&&/\\bepisodes?\\b/i.test(dtxt))return true;"
                    + "}"
                    + "if(b&&b.querySelector(sel)){"
                    + "var nodes=b.querySelectorAll(sel);"
                    + "for(var i=0;i<nodes.length;i++){"
                    + "var nd=nodes[i];"
                    + "if(nd.closest('.sidebar,.related,.recommendations,.similar,.card,.poster-card'))continue;"
                    + "if(isElShown(nd))return true;"
                    + "}"
                    + "}"
                    + "if(b){"
                    + "var headings=b.querySelectorAll('h1,h2,h3,h4,.section-title,.page-title,.heading,.episodes-title,button,option');"
                    + "var sawEpisodes=false,sawSeason=false;"
                    + "for(var j=0;j<Math.min(headings.length,120);j++){"
                    + "var el=headings[j];"
                    + "if(el.children&&el.children.length>3)continue;"
                    + "if(el.closest('.sidebar,.related,.recommendations,.similar,.card,.poster-card,.topbar'))continue;"
                    + "var tx=(el.textContent||'').trim();"
                    + "if(!tx||tx.length>42)continue;"
                    + "if(/^\\d+\\s+episodes?$/i.test(tx)||/^\\d+\\.\\s*episode\\s*\\d+$/i.test(tx))return true;"
                    + "if(/^(all\\s+)?episodes?$/i.test(tx))sawEpisodes=true;"
                    + "if(/^season\\s*\\d+$/i.test(tx))sawSeason=true;"
                    + "if(sawEpisodes&&sawSeason)return true;"
                    + "}"
                    + "}"
                    + "return false;"
                    + "}"
                    + "function isHomeUrl(p,q){"
                    + "var np=(p||'').toLowerCase().replace(/\\/+$/,'');"
                    + "return (np===''||np==='/')&&!/[?&](watch|episode|season|detail|id)=|[?&]type=(series|tv|show|web[-_]?series)(&|$)/i.test(q||'');"
                    + "}"
                    + "function isTopSlotBlank(tb,mb){"
                    + "try{"
                    + "var vw=window.innerWidth||document.documentElement.clientWidth||360;"
                    + "var dlgs=document.querySelectorAll('[role=\"dialog\"],.modal,.detail-modal,.watch-modal,.overlay,.sheet,.player-overlay');"
                    + "for(var d=0;d<dlgs.length;d++){"
                    + "var dlg=dlgs[d];"
                    + "if(!isElShown(dlg))continue;"
                    + "var dr=dlg.getBoundingClientRect();"
                    + "if(dr.top<60&&dr.bottom>12&&dr.height>120)return false;"
                    + "}"
                    + "if(tb){"
                    + "var tcs=getComputedStyle(tb);"
                    + "if(tcs.display==='none'||tcs.visibility==='hidden'||parseFloat(tcs.opacity)<0.5)return false;"
                    + "}"
                    + "if(!document.elementFromPoint)return true;"
                    + "var xs=[Math.min(vw-72,92),Math.min(vw-72,136),Math.min(vw-72,180)];"
                    + "var cy=mb?Math.max(12,Math.min(52,Math.round(mb.getBoundingClientRect().top+mb.getBoundingClientRect().height*0.5))):28;"
                    + "for(var i=0;i<xs.length;i++){"
                    + "var cx=Math.max(62,Math.round(xs[i]));"
                    + "var hit=document.elementFromPoint(cx,cy);"
                    + "if(!hit||hit===document.documentElement||hit===document.body)continue;"
                    + "if(hit===tb||(tb&&tb.contains(hit))){"
                    + "var tn=(hit.tagName||'').toUpperCase();"
                    + "if(tn==='IMG'||tn==='INPUT'||tn==='BUTTON'||tn==='A'||tn==='SVG')return false;"
                    + "continue;"
                    + "}"
                    + "var htn=(hit.tagName||'').toUpperCase();"
                    + "if(htn==='IMG'||htn==='VIDEO'||htn==='CANVAS'||htn==='INPUT'||htn==='BUTTON')return false;"
                    + "if(hit.closest&&hit.closest('.hero,.poster,.detail,.watch-page,.player-overlay,.modal,[role=\"dialog\"]'))return false;"
                    + "var hcs=getComputedStyle(hit);"
                    + "if(hcs.backgroundImage&&hcs.backgroundImage!=='none')return false;"
                    + "}"
                    + "return true;"
                    + "}catch(e){return true;}"
                    + "}"
                    + "function getStoredSeriesFlag(){"
                    + "try{return sessionStorage.getItem('__fmSeriesView')==='1';}catch(e){return !!window.__fmSeriesDetailClicked;}"
                    + "}"
                    + "function setStoredSeriesFlag(v){"
                    + "window.__fmSeriesDetailClicked=!!v;"
                    + "try{sessionStorage.setItem('__fmSeriesView',v?'1':'0');}catch(e){}"
                    + "}"
                    + "function findSectionHeadingText(el){"
                    + "var sec=el.closest('section,.row,.shelf,.catalog-section,.grid-section,.home-section');"
                    + "if(sec){"
                    + "var hd=sec.querySelector('h1,h2,h3,h4,.section-title,.row-title,.heading');"
                    + "if(hd)return (hd.textContent||'').trim();"
                    + "var ps=sec.previousElementSibling;"
                    + "if(ps&&/^(H[1-4]|DIV|HEADER)$/.test(ps.tagName))return (ps.textContent||'').trim();"
                    + "}"
                    + "var cur=el.parentElement;"
                    + "for(var k=0;k<4&&cur&&cur!==document.body;k++){"
                    + "var prev=cur.previousElementSibling;"
                    + "if(prev&&/^H[1-4]$/.test(prev.tagName))return (prev.textContent||'').trim();"
                    + "cur=cur.parentElement;"
                    + "}"
                    + "return '';"
                    + "}"
                    + "function isMovieElement(el){"
                    + "if(!el)return false;"
                    + "var href=(el.getAttribute('href')||'').toLowerCase();"
                    + "var dtype=(el.getAttribute('data-type')||'').toLowerCase();"
                    + "if(dtype==='movie'||dtype==='film')return true;"
                    + "if(/\\/(movies?|films?|bollywood|hollywood|south|hindi|dual-audio)(\\/|$)|[?&]type=movie/i.test(href))return true;"
                    + "var ht=findSectionHeadingText(el);"
                    + "if(/\\bmovies?\\b/i.test(ht)&&!/\\b(series|tv|show)\\b/i.test(ht))return true;"
                    + "return false;"
                    + "}"
                    + "function isSeriesElement(el){"
                    + "if(!el)return false;"
                    + "var href=(el.getAttribute('href')||'').toLowerCase();"
                    + "var dtype=(el.getAttribute('data-type')||'').toLowerCase();"
                    + "var cls=((el.className&&el.className.toString?el.className.toString():'')||'').toLowerCase();"
                    + "if(dtype==='series'||dtype==='tv'||dtype==='show')return true;"
                    + "if(/series|tv-show|webseries/.test(cls))return true;"
                    + "if(/\\/(web[-_]?series|series|tv[-_]?shows?|tv|shows?|seasons?|episodes?)(\\/|$)|[?&](type=(series|tv|show|web[-_]?series)|episode=|season=)/i.test(href))return true;"
                    + "var txt=(el.textContent||'').toLowerCase();"
                    + "if(/\\b(web\\s*series|tv\\s*series|tv\\s*show|season\\s*\\d+|seasons|all\\s*episodes?|\\d+\\s+episodes?|episode\\s*\\d+|s\\d{1,2}\\s*e\\d{1,2}|s\\d{1,2}\\b)\\b/i.test(txt))return true;"
                    + "var ht=findSectionHeadingText(el);"
                    + "if(/\\b(web\\s*)?series\\b|\\btv\\s*shows?\\b/i.test(ht))return true;"
                    + "return false;"
                    + "}"
                    + "function setChrome(show){"
                    + "if(window.__fmLastChrome===show)return;"
                    + "window.__fmLastChrome=show;"
                    + "if(window.FreeMoviesApp&&window.FreeMoviesApp.setChromeVisible){"
                    + "window.FreeMoviesApp.setChromeVisible(show);"
                    + "}"
                    + "}"
                    + "function syncChrome(){"
                    + "try{"
                    + "if(window.__fmDesktopBar){return;}"
                    + "var b=document.body;"
                    + "var p=(location.pathname||'').toLowerCase();"
                    + "var q=(location.search||'').toLowerCase();"
                    + "var h=(location.hash||'').toLowerCase();"
                    + "var menuOpen=!!(b&&b.classList.contains('sidebar-open'));"
                    + "var isMovie=isExplicitMovieUrl(p,q,h);"
                    + "var onHome=isHomeUrl(p,q);"
                    + "var isSeries=isSeriesPage(p,q,h);"
                    + "if(isMovie&&!isSeries){setStoredSeriesFlag(false);}"
                    + "var tb=document.querySelector('.topbar');"
                    + "var mb=document.querySelector('.topbar .menu-btn,.menu-btn');"
                    + "var topBlank=isTopSlotBlank(tb,mb);"
                    + "if(onHome&&!isSeries&&topBlank){setStoredSeriesFlag(false);}"
                    + "var storedSeries=!isMovie&&!onHome&&getStoredSeriesFlag();"
                    + "var hide=!!(menuOpen||isSeries||storedSeries||!topBlank);"
                    + "setChrome(!hide);"
                    + "if(!hide&&mb&&window.FreeMoviesApp&&window.FreeMoviesApp.syncMenuPosition){"
                    + "var mr=mb.getBoundingClientRect();"
                    + "if(mr.width>10&&mr.height>10&&mr.top>=-60&&mr.top<=160){"
                    + "var sig=Math.round(mr.top)+','+Math.round(mr.right)+','+Math.round(mr.height);"
                    + "if(window.__fmLastMenuPos!==sig){window.__fmLastMenuPos=sig;window.FreeMoviesApp.syncMenuPosition(mr.top,mr.right,mr.height);}"
                    + "}"
                    + "}"
                    + "}catch(e){}"
                    + "}"
                    + "function syncMediaWithPhone(){"
                    + "try{"
                    + "var medias=document.querySelectorAll('video,audio');"
                    + "for(var i=0;i<medias.length;i++){"
                    + "var m=medias[i];"
                    + "if(!m.__fmVolSynced){"
                    + "m.__fmVolSynced=true;"
                    + "m.addEventListener('play',function(){try{if(!this.muted&&this.volume<0.99)this.volume=1;}catch(e){}});"
                    + "m.addEventListener('loadedmetadata',function(){try{if(!this.muted&&this.volume<0.99)this.volume=1;}catch(e){}});"
                    + "}"
                    + "if(!m.muted&&m.volume<0.99){m.volume=1;}"
                    + "}"
                    + "}catch(e){}"
                    + "}"
                    + "function scheduleSyncChrome(){"
                    + "if(window.__fmSyncTimer)return;"
                    + "window.__fmSyncTimer=setTimeout(function(){window.__fmSyncTimer=null;syncChrome();},100);"
                    + "}"
                    // Complete branding scrub: remove all HDPlay4u / HDHub4U / HD4U names, logos, favicons, meta tags, and attributes
                    + "var BRAND_RE=/(hd\\s*play\\s*4\\s*u|hdplay4u|hd\\s*hub\\s*4\\s*u|hdhub4u|hd4u)(\\.[a-z0-9.-]+)?/gi;"
                    + "var FM_ICON=\"" + FM_FAVICON_DATA_URI + "\";"
                    + "function scrubText(str){"
                    + "if(!str||!BRAND_RE.test(str))return str;"
                    + "BRAND_RE.lastIndex=0;"
                    + "return str.replace(BRAND_RE,'Free Movies');"
                    + "}"
                    + "function scrubBrand(){"
                    + "try{"
                    + "if(document.title){"
                    + "var nt=scrubText(document.title).replace(/\\s*[|\\-–—•]+\\s*$/,'').trim();"
                    + "if(nt&&nt!==document.title){document.title=nt;}"
                    + "else if(/hd\\s*play|hd\\s*hub|hd4u/i.test(document.title)){document.title='Free Movies';}"
                    + "}"
                    // Replace upstream favicons & remove upstream web app manifest
                    + "if(document.head){"
                    + "var manifests=document.head.querySelectorAll('link[rel=\"manifest\"]');"
                    + "for(var mf=0;mf<manifests.length;mf++){if(manifests[mf].parentNode)manifests[mf].parentNode.removeChild(manifests[mf]);}"
                    + "var icons=document.head.querySelectorAll('link[rel*=\"icon\" i],link[rel=\"apple-touch-icon\"]');"
                    + "var hasFmIcon=false;"
                    + "for(var ic=0;ic<icons.length;ic++){"
                    + "if(icons[ic].getAttribute('data-fm-icon')==='1'){hasFmIcon=true;continue;}"
                    + "icons[ic].setAttribute('href',FM_ICON);"
                    + "icons[ic].setAttribute('type','image/svg+xml');"
                    + "icons[ic].setAttribute('data-fm-icon','1');"
                    + "hasFmIcon=true;"
                    + "}"
                    + "if(!hasFmIcon){"
                    + "var ln=document.createElement('link');"
                    + "ln.rel='icon';ln.type='image/svg+xml';ln.href=FM_ICON;ln.setAttribute('data-fm-icon','1');"
                    + "document.head.appendChild(ln);"
                    + "}"
                    + "var metas=document.head.querySelectorAll('meta[property=\"og:site_name\"],meta[property=\"og:title\"],meta[name=\"twitter:title\"],meta[name=\"application-name\"],meta[name=\"apple-mobile-web-app-title\"],meta[name=\"author\"],meta[name=\"description\"]');"
                    + "for(var mt=0;mt<metas.length;mt++){"
                    + "var mc=metas[mt].getAttribute('content');"
                    + "if(mc){var nm=scrubText(mc);if(nm!==mc)metas[mt].setAttribute('content',nm);}"
                    + "}"
                    + "}"
                    // Hide all upstream logos / brand elements (while leaving OTT platform filter logos intact)
                    + "var logos=document.querySelectorAll('.topbar-logo,.topbar .logo,header .logo,.site-logo,.navbar-brand,.sidebar-brand,.sidebar-logo,.side-brand,.side-logo,img[src*=\"hdplay\" i],img[alt*=\"hdplay\" i],img[title*=\"hdplay\" i],img[src*=\"hdhub\" i],img[alt*=\"hdhub\" i],img[title*=\"hdhub\" i],img[src*=\"hd4u\" i],img[alt*=\"hd4u\" i],header img[src*=\"logo\" i],.topbar img[src*=\"logo\" i],.sidebar img[src*=\"logo\" i]');"
                    + "for(var i=0;i<logos.length;i++){"
                    + "if(logos[i].closest&&logos[i].closest('.filter-pill-logo'))continue;"
                    + "logos[i].style.setProperty('display','none','important');"
                    + "logos[i].style.setProperty('visibility','hidden','important');"
                    + "}"
                    // Scrub visible attributes (aria-label, title, placeholder, alt) without touching href/src
                    + "var attrEls=document.querySelectorAll('[aria-label],[title],[placeholder],[alt]');"
                    + "var attrs=['aria-label','title','placeholder','alt'];"
                    + "for(var ae=0;ae<Math.min(attrEls.length,400);ae++){"
                    + "for(var ai=0;ai<attrs.length;ai++){"
                    + "var av=attrEls[ae].getAttribute(attrs[ai]);"
                    + "if(av){var nav=scrubText(av);if(nav!==av)attrEls[ae].setAttribute(attrs[ai],nav);}"
                    + "}"
                    + "}"
                    // Scrub all text nodes
                    + "var root=document.body||document.documentElement;"
                    + "if(root){"
                    + "var w=document.createTreeWalker(root,NodeFilter.SHOW_TEXT,null,false);"
                    + "var n;"
                    + "while((n=w.nextNode())){"
                    + "if(n.nodeValue){"
                    + "BRAND_RE.lastIndex=0;"
                    + "if(BRAND_RE.test(n.nodeValue)){"
                    + "var pe=n.parentElement;"
                    + "if(pe&&!/^(SCRIPT|STYLE|TEXTAREA|INPUT)$/i.test(pe.tagName)){"
                    + "BRAND_RE.lastIndex=0;"
                    + "n.nodeValue=n.nodeValue.replace(BRAND_RE,'Free Movies');"
                    + "}"
                    + "}"
                    + "}"
                    + "}"
                    + "}"
                    + "}catch(e){}"
                    + "}"
                    + "scrubBrand();syncTopGap();syncChrome();syncMediaWithPhone();"
                    + "if(!window.__fmChromePoll){window.__fmChromePoll=setInterval(function(){syncChrome();syncMediaWithPhone();},800);}"
                    + "if(!window.__fmUiObserver&&window.MutationObserver){"
                    + "window.__fmUiObserver=new MutationObserver(function(){"
                    + "scheduleSyncChrome();"
                    + "if(window.__fmTimer)return;"
                    + "window.__fmTimer=setTimeout(function(){window.__fmTimer=null;scrubBrand();syncTopGap();syncChrome();syncMediaWithPhone();},180);"
                    + "});"
                    + "window.__fmUiObserver.observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class','style']});"
                    + "if(window.ResizeObserver){"
                    + "var _tb=document.querySelector('.topbar');"
                    + "if(_tb){new ResizeObserver(function(){syncTopGap();scheduleSyncChrome();}).observe(_tb);}"
                    + "}"
                    + "['pushState','replaceState'].forEach(function(fn){"
                    + "var _o=history[fn];"
                    + "if(_o){history[fn]=function(){var r=_o.apply(this,arguments);setTimeout(function(){scrubBrand();syncTopGap();syncChrome();},40);return r;};}"
                    + "});"
                    + "window.addEventListener('resize',function(){syncTopGap();scheduleSyncChrome();});"
                    + "window.addEventListener('scroll',scheduleSyncChrome,{passive:true});"
                    + "window.addEventListener('transitionend',scheduleSyncChrome,true);"
                    + "window.addEventListener('animationend',scheduleSyncChrome,true);"
                    + "window.addEventListener('popstate',function(){if(isHomeUrl(location.pathname,location.search)||isExplicitMovieUrl(location.pathname,location.search,''))setStoredSeriesFlag(false);setTimeout(function(){scrubBrand();syncTopGap();syncChrome();},40);});"
                    + "window.addEventListener('hashchange',function(){setTimeout(function(){scrubBrand();syncTopGap();syncChrome();},40);});"
                    + "document.addEventListener('click',function(e){"
                    + "try{"
                    + "var el=e.target&&e.target.closest?e.target.closest('a,button,.card,.poster-card,.side-link,.side-item,.filter-pill'):null;"
                    + "if(el){"
                    + "if(isSeriesElement(el)){"
                    + "setStoredSeriesFlag(true);"
                    + "setChrome(false);"
                    + "}else if(isMovieElement(el)||/^(home|all)$/i.test((el.textContent||'').trim())){"
                    + "setStoredSeriesFlag(false);"
                    + "}"
                    + "}"
                    + "setTimeout(function(){scrubBrand();syncTopGap();syncChrome();},80);"
                    + "setTimeout(function(){scrubBrand();syncTopGap();syncChrome();},320);"
                    + "}catch(err){}"
                    + "},true);"
                    + "}"
                    + "}catch(e){}"
                    + "})();";

    // Toggleable Ad Shield script (applied ONLY when Ad Shield is ON).
    static final String AD_SHIELD_SCRIPT =
            "(function(){"
                    + "try{"
                    + "window.__fmAdBlockOn=true;"
                    + "if(!window.__fmShield){"
                    + "window.__fmShield=true;"
                    + "var _origOpen=window.open;"
                    + "window.open=function(){if(window.__fmAdBlockOn)return null;return _origOpen?_origOpen.apply(this,arguments):null;};"
                    + "if(window.Notification){"
                    + "try{var _origNP=Notification.requestPermission;Notification.requestPermission=function(){if(window.__fmAdBlockOn)return Promise.resolve('denied');return _origNP?_origNP.apply(this,arguments):Promise.resolve('default');};}catch(e){}"
                    + "}"
                    + "if(navigator.sendBeacon){"
                    + "var _sb=navigator.sendBeacon.bind(navigator);"
                    + "navigator.sendBeacon=function(u,d){"
                    + "if(window.__fmAdBlockOn&&/doubleclick|googlesyndication|popads|adsterra|exoclick|histats|analytics|yandex|propeller|monetag|hilltop|clickadu|admaven/i.test(String(u)))return true;"
                    + "return _sb(u,d);};"
                    + "}"
                    + "}"
                    + "if(!document.getElementById('fm-shield-css')){"
                    + "var s=document.createElement('style');"
                    + "s.id='fm-shield-css';"
                    + "s.type='text/css';"
                    + "s.textContent="
                    + "'ins.adsbygoogle,.adsbygoogle,[data-ad-slot],[data-ad-client],[data-ad-format],[data-popunder],[data-anchor-status],"
                    + ".ad-banner,.banner-ad,.ad-container,.ad-wrapper,.ad-overlay,.ad-box,.ad-slot,.ad-unit,"
                    + ".ad-pop,.ad-popup,.ad-sticky,.sticky-footer-ad,.fixed-ad,.floating-banner,.bottom-popup,.pop-bottom,"
                    + ".popup-ad,.floating-ad,.sticky-ad,.interstitial-ad,.native-ad,.sponsored-ad,.grippy-host,"
                    + ".push-popup,.notification-popup,.ad-toast,.promo-popup,.bottom-banner,.btm-banner,.btm-ad,#btm-ad,#bottom-ad,#anchor-ad,"
                    + "#ad-overlay,#popup-ad,#floating-ad,#sticky-ad,#banner-ad,#ad-banner,#ads-container,#at-cv-lightbox,"
                    + "[id^=\"aswift_\"],[id^=\"google_ads\"],iframe[name^=\"google_ads\"],iframe[id^=\"aswift\"],"
                    + "[class*=\"ad-bottom\" i],[id*=\"ad-bottom\" i],[class*=\"bottom-ad\" i],[id*=\"bottom-ad\" i],"
                    + "[class*=\"popunder\" i],[id*=\"popunder\" i],[class*=\"vignette\" i],[id*=\"vignette\" i],"
                    + "[class*=\"push-notif\" i],[id*=\"push-notif\" i],[class*=\"interstitial\" i],[id*=\"interstitial\" i],"
                    + "div[style*=\"position:fixed\"][style*=\"bottom\"],div[style*=\"position: fixed\"][style*=\"bottom\"],"
                    + "aside[style*=\"position:fixed\"][style*=\"bottom\"],aside[style*=\"position: fixed\"][style*=\"bottom\"],"
                    + "iframe[style*=\"position:fixed\"],iframe[style*=\"position: fixed\"],"
                    + "iframe[src*=\"doubleclick.net\"],iframe[src*=\"googlesyndication.com\"],"
                    + "iframe[src*=\"adsterra\"],iframe[src*=\"highperformanceformat\"],"
                    + "iframe[src*=\"exoclick\"],iframe[src*=\"popads\"],iframe[src*=\"popcash\"],"
                    + "iframe[src*=\"propellerads\"],iframe[src*=\"juicyads\"],"
                    + "iframe[src*=\"mgid.com\"],iframe[src*=\"taboola.com\"],iframe[src*=\"outbrain.com\"],"
                    + "iframe[src*=\"monetag\"],iframe[src*=\"clickadu\"],iframe[src*=\"hilltopads\"],"
                    + "iframe[src*=\"ad-maven\"],iframe[src*=\"trafficjunky\"],iframe[src*=\"tsyndicate\"],"
                    + "iframe[src*=\"effectivegatecpm\"],iframe[src*=\"profitablegatecpm\"],iframe[src*=\"acscdn\"],iframe[src*=\"realsrv\"]"
                    + "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;"
                    + "max-height:0!important;margin:0!important;padding:0!important;overflow:hidden!important;"
                    + "opacity:0!important;pointer-events:none!important;}';"
                    + "(document.head||document.documentElement).appendChild(s);"
                    + "}"
                    + "function isProtected(el){"
                    + "if(!el||el===document.body||el===document.documentElement)return true;"
                    + "if(el.matches('.topbar,.topbar *,.sidebar,.sidebar *,.sidebar-backdrop,.menu-btn,.main-wrap,.catalog'))return true;"
                    + "if(el.tagName==='VIDEO'||el.querySelector('video,.topbar,.sidebar,.main-wrap,.catalog'))return true;"
                    + "return false;"
                    + "}"
                    + "function hasExternalLink(el,curHost){"
                    + "var links=el.querySelectorAll('a[href]');"
                    + "for(var i=0;i<links.length;i++){"
                    + "var h=(links[i].getAttribute('href')||'').trim();"
                    + "if(/^https?:\\/\\//i.test(h)){"
                    + "try{var u=new URL(h);if(u.hostname&&u.hostname!==curHost)return true;}catch(e){return true;}"
                    + "}"
                    + "}"
                    + "return false;"
                    + "}"
                    + "function hideAdNode(el){"
                    + "try{"
                    + "el.style.setProperty('display','none','important');"
                    + "el.style.setProperty('visibility','hidden','important');"
                    + "el.style.setProperty('opacity','0','important');"
                    + "el.style.setProperty('height','0px','important');"
                    + "el.style.setProperty('pointer-events','none','important');"
                    + "if(el.tagName==='IFRAME'&&el.parentNode){el.parentNode.removeChild(el);}"
                    + "}catch(e){}"
                    + "}"
                    + "function killBottomAds(){"
                    + "if(!window.__fmAdBlockOn)return;"
                    + "try{"
                    + "var vh=window.innerHeight||document.documentElement.clientHeight||800;"
                    + "var vw=window.innerWidth||document.documentElement.clientWidth||400;"
                    + "var curHost=location.hostname||'';"
                    + "var cands=document.querySelectorAll('body > div,body > aside,body > section,body > iframe,body > ins,iframe,[style*=\"fixed\"],[style*=\"sticky\"]');"
                    + "for(var i=0;i<Math.min(cands.length,350);i++){"
                    + "var el=cands[i];"
                    + "if(isProtected(el))continue;"
                    + "var cs=getComputedStyle(el);"
                    + "if(cs.display==='none'||cs.visibility==='hidden')continue;"
                    + "var pos=cs.position;"
                    + "if(pos!=='fixed'&&pos!=='sticky')continue;"
                    + "var r=el.getBoundingClientRect();"
                    + "if(r.width<50||r.height<18)continue;"
                    + "var z=parseInt(cs.zIndex,10);"
                    + "if(isNaN(z))z=0;"
                    + "var nearBottom=(r.bottom>=vh-180&&r.top>=vh*0.28&&r.height<=Math.min(360,vh*0.58));"
                    + "var isHighOverlay=(el.parentElement===document.body&&z>=9999&&r.width>=vw*0.3);"
                    + "if(!nearBottom&&!isHighOverlay)continue;"
                    + "var isAdFrame=(el.tagName==='IFRAME'||!!el.querySelector('iframe,ins,.adsbygoogle,[data-ad-slot],[data-ad-client]'));"
                    + "var hasExt=hasExternalLink(el,curHost);"
                    + "var hasClose=/[×✕✖]|\\b(close|skip|dismiss)\\b/i.test((el.textContent||'').slice(0,120));"
                    + "var hasAdWord=/\\b(ad|ads|sponsored|telegram|install|download\\s*app|casino|bet|bonus|win|free\\s*spin|claim|allow\\s*notif|18\\+|rummy|poker|ludo|aviator)\\b/i.test((el.textContent||''));"
                    + "var isGhost=(parseFloat(cs.opacity)<0.08&&z>=500);"
                    + "if(isAdFrame||hasExt||z>=999||(hasClose&&el.querySelector('img,a'))||hasAdWord||isGhost){"
                    + "hideAdNode(el);"
                    + "}"
                    + "}"
                    + "}catch(e){}"
                    + "}"
                    + "window.__fmKillBottomAds=killBottomAds;"
                    + "killBottomAds();"
                    + "if(!window.__fmAdObserver&&window.MutationObserver){"
                    + "window.__fmAdObserver=new MutationObserver(function(){"
                    + "if(!window.__fmAdBlockOn)return;"
                    + "if(window.__fmAdScanTimer)return;"
                    + "window.__fmAdScanTimer=setTimeout(function(){window.__fmAdScanTimer=null;killBottomAds();},120);"
                    + "});"
                    + "window.__fmAdObserver.observe(document.documentElement,{childList:true,subtree:true});"
                    + "}"
                    + "if(!window.__fmAdInterval){"
                    + "window.__fmAdInterval=setInterval(function(){if(window.__fmAdBlockOn)killBottomAds();},650);"
                    + "}"
                    + "}catch(e){}"
                    + "})();";

    private volatile Set<String> dynamicDomains = Collections.emptySet();
    private final AtomicInteger blockedCount = new AtomicInteger(0);
    private final AtomicBoolean syncing = new AtomicBoolean(false);
    private volatile boolean enabled = true;

    boolean isEnabled() {
        return enabled;
    }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    int getBlockedCount() {
        return blockedCount.get();
    }

    int getRuleCount() {
        return BUILTIN_DOMAINS.size() + dynamicDomains.size();
    }

    void loadCacheAsync(Context context, SharedPreferences prefs, SyncCallback callback) {
        Context appCtx = context.getApplicationContext();
        new Thread(() -> {
            File cache = new File(appCtx.getFilesDir(), CACHE_FILE);
            if (cache.exists()) {
                Set<String> loaded = readCache(cache);
                if (!loaded.isEmpty()) {
                    dynamicDomains = loaded;
                }
            }
            long lastSync = prefs.getLong(PREF_LAST_SYNC, 0L);
            long age = System.currentTimeMillis() - lastSync;
            if (age >= SYNC_INTERVAL_MS || dynamicDomains.isEmpty()) {
                syncListsInternal(appCtx, prefs, callback);
            } else if (callback != null) {
                callback.onComplete(getRuleCount(), false);
            }
        }, "AdShield-Init").start();
    }

    void forceSyncAsync(Context context, SharedPreferences prefs, SyncCallback callback) {
        Context appCtx = context.getApplicationContext();
        new Thread(() -> syncListsInternal(appCtx, prefs, callback), "AdShield-Sync").start();
    }

    private void syncListsInternal(Context appCtx, SharedPreferences prefs, SyncCallback callback) {
        if (!syncing.compareAndSet(false, true)) {
            return;
        }
        try {
            Set<String> merged = new HashSet<>(Math.min(MAX_DYNAMIC_RULES, 65_536));
            int listsFetched = 0;

            for (String listUrl : FILTER_LIST_URLS) {
                if (merged.size() >= MAX_DYNAMIC_RULES) {
                    break;
                }
                if (fetchListInto(listUrl, merged)) {
                    listsFetched++;
                }
            }

            if (listsFetched > 0 && !merged.isEmpty()) {
                for (String safe : NEVER_BLOCK_DOMAINS) {
                    merged.remove(safe);
                }
                File cache = new File(appCtx.getFilesDir(), CACHE_FILE);
                writeCache(cache, merged);
                dynamicDomains = Collections.unmodifiableSet(merged);
                prefs.edit().putLong(PREF_LAST_SYNC, System.currentTimeMillis()).apply();
                if (callback != null) {
                    callback.onComplete(getRuleCount(), true);
                }
            } else if (callback != null) {
                callback.onComplete(getRuleCount(), false);
            }
        } finally {
            syncing.set(false);
        }
    }

    private boolean fetchListInto(String urlStr, Set<String> target) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return false;
            }
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("User-Agent", "FreeMovies-AdShield/1.0");
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return false;
            }
            long bytesRead = 0L;
            final long maxBytes = 6L * 1024L * 1024L;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null && target.size() < MAX_DYNAMIC_RULES) {
                    bytesRead += line.length() + 1L;
                    if (bytesRead > maxBytes) {
                        break;
                    }
                    String host = parseHostLine(line);
                    if (host != null && !isNeverBlockedHost(host)) {
                        target.add(host);
                    }
                }
            }
            return true;
        } catch (Exception ignored) {
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String parseHostLine(String raw) {
        if (raw == null || raw.length() > 512) {
            return null;
        }
        String line = raw.trim();
        if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) {
            return null;
        }
        int hash = line.indexOf('#');
        if (hash >= 0) {
            line = line.substring(0, hash).trim();
        }
        if (line.isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\s+");
        String candidate;
        if (parts.length >= 2 && ("0.0.0.0".equals(parts[0]) || "127.0.0.1".equals(parts[0]))) {
            candidate = parts[1];
        } else if (parts.length == 1) {
            candidate = parts[0];
        } else {
            return null;
        }
        candidate = candidate.toLowerCase(Locale.ROOT);
        if ("localhost".equals(candidate) || "0.0.0.0".equals(candidate) || !isValidHostname(candidate)) {
            return null;
        }
        return candidate;
    }

    private static boolean isValidHostname(String host) {
        if (host.length() < 3 || host.length() > 253 || host.indexOf('.') < 0) {
            return false;
        }
        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '-';
            if (!ok) {
                return false;
            }
        }
        return !host.startsWith(".") && !host.endsWith(".") && !host.contains("..");
    }

    private static boolean isNeverBlockedHost(String host) {
        for (String safe : NEVER_BLOCK_DOMAINS) {
            if (safe.equals(host) || host.endsWith("." + safe)) {
                return true;
            }
        }
        return false;
    }

    private Set<String> readCache(File cache) {
        Set<String> set = new HashSet<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(cache))) {
            String line;
            while ((line = reader.readLine()) != null && set.size() < MAX_DYNAMIC_RULES) {
                String d = line.trim();
                if (!d.isEmpty() && isValidHostname(d) && !isNeverBlockedHost(d)) {
                    set.add(d);
                }
            }
        } catch (Exception ignored) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(set);
    }

    private void writeCache(File cache, Set<String> domains) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(cache))) {
            for (String d : domains) {
                writer.write(d);
                writer.newLine();
            }
        } catch (Exception ignored) {
            // Non-fatal: rules remain active in memory for this session.
        }
    }

    /** Always block explicit upstream brand logo image assets regardless of Ad Shield toggle. */
    boolean isBlockedBrandAsset(Uri uri) {
        if (uri == null) {
            return false;
        }
        String path = uri.getEncodedPath();
        if (path == null || path.isEmpty()) {
            return false;
        }
        String lp = path.toLowerCase(Locale.ROOT);
        for (String pattern : BRAND_ASSET_PATTERNS) {
            if (lp.contains(pattern)) {
                return true;
            }
        }
        return false;
    }

    boolean shouldBlock(Uri uri) {
        if (uri == null) {
            return false;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return false;
        }
        String lowerScheme = scheme.toLowerCase(Locale.ROOT);
        if (!"https".equals(lowerScheme) && !"http".equals(lowerScheme)) {
            return false;
        }
        if (isBlockedBrandAsset(uri)) {
            return true;
        }
        if (!enabled) {
            return false;
        }
        if (isAdDomain(uri.getHost())) {
            blockedCount.incrementAndGet();
            return true;
        }
        String path = uri.getEncodedPath();
        String query = uri.getEncodedQuery();
        String pathAndQuery = ((path != null ? path : "") + (query != null ? "?" + query : ""))
                .toLowerCase(Locale.ROOT);
        for (String pattern : AD_PATH_PATTERNS) {
            if (pathAndQuery.contains(pattern)) {
                blockedCount.incrementAndGet();
                return true;
            }
        }
        return false;
    }

    boolean isAdDomain(String host) {
        if (host == null || host.isEmpty()) {
            return false;
        }
        String candidate = host.toLowerCase(Locale.ROOT);
        if (candidate.endsWith(".")) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        if (isNeverBlockedHost(candidate)) {
            return false;
        }
        Set<String> live = dynamicDomains;
        while (true) {
            if (BUILTIN_DOMAINS.contains(candidate) || live.contains(candidate)) {
                return true;
            }
            int dot = candidate.indexOf('.');
            if (dot < 0 || dot >= candidate.length() - 1) {
                break;
            }
            candidate = candidate.substring(dot + 1);
        }
        return false;
    }

    WebResourceResponse emptyResponseFor(Uri uri) {
        String path = uri != null && uri.getPath() != null
                ? uri.getPath().toLowerCase(Locale.ROOT)
                : "";
        String mimeType = path.endsWith(".js") ? "application/javascript"
                : path.endsWith(".css") ? "text/css"
                : path.endsWith(".svg") ? "image/svg+xml"
                : path.endsWith(".png") ? "image/png"
                : "text/plain";
        return new WebResourceResponse(mimeType, "utf-8", new ByteArrayInputStream(EMPTY_BYTES));
    }
}
