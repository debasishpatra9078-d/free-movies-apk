package com.freemovies.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.media.AudioManager;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

public class MainActivity extends Activity {

    private static final String HOME_URL = "https://hdplay4u.net/";
    private static final String PREFS_NAME = "freemovies_prefs";
    private static final String KEY_ADBLOCK_ENABLED = "adblock_enabled";
    private static final String KEY_DESKTOP_MODE = "desktop_mode";
    private static final String WEBVIEW_STATE_KEY = "webview_state";

    private static final int DESKTOP_BAR_MIN_WIDTH_DP = 720;
    private static final String DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final long SPLASH_MIN_MS = 1150L;
    private static final long SPLASH_MAX_MS = 2600L;

    private final AdBlocker adBlocker = new AdBlocker();
    private final AppUpdater appUpdater = new AppUpdater();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;

    private LinearLayout mainContent;
    private LinearLayout desktopToolbar;
    private View desktopHeaderLogo;
    private ImageButton btnDesktopBack;
    private ImageButton btnDesktopForward;
    private ImageButton btnDesktopReload;
    private ImageButton btnDesktopHome;
    private ImageButton btnDesktopMode;
    private ImageButton btnDesktopFullscreen;
    private ImageButton btnDesktopAdBlock;
    private ImageButton btnDesktopMenu;

    private View headerLogo;
    private WebView webView;
    private ImageButton btnAdBlock;
    private FrameLayout errorOverlay;
    private TextView errorSubtitle;
    private FrameLayout fullscreenContainer;
    private FrameLayout splashOverlay;

    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private int originalOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    private boolean forcedLandscapeForVideo = false;
    private boolean exitingFullscreenVideo = false;
    private boolean mainFrameFailed = false;
    private long lastBackPressMs = 0L;
    private long splashStartMs = 0L;
    private boolean splashDismissed = false;
    private boolean chromeVisible = true;
    private boolean desktopBarActive = false;
    private boolean desktopModeEnabled = false;
    private boolean windowFullscreen = false;
    private String defaultUserAgent;
    private volatile String currentMainUrl = HOME_URL;
    private OnBackInvokedCallback backInvokedCallback;
    private OnBackInvokedCallback fullscreenBackCallback;

    private final Runnable dismissSplashRunnable = this::dismissSplash;
    private final Runnable autoCheckUpdateRunnable = () -> appUpdater.checkForUpdate(this, true, null);

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mainContent = findViewById(R.id.main_content);
        desktopToolbar = findViewById(R.id.desktop_toolbar);
        desktopHeaderLogo = findViewById(R.id.desktop_header_logo);
        btnDesktopBack = findViewById(R.id.btn_desktop_back);
        btnDesktopForward = findViewById(R.id.btn_desktop_forward);
        btnDesktopReload = findViewById(R.id.btn_desktop_reload);
        btnDesktopHome = findViewById(R.id.btn_desktop_home);
        btnDesktopMode = findViewById(R.id.btn_desktop_mode);
        btnDesktopFullscreen = findViewById(R.id.btn_desktop_fullscreen);
        btnDesktopAdBlock = findViewById(R.id.btn_desktop_adblock);
        btnDesktopMenu = findViewById(R.id.btn_desktop_menu);

        headerLogo = findViewById(R.id.header_logo);
        webView = findViewById(R.id.webview);
        btnAdBlock = findViewById(R.id.btn_adblock);
        errorOverlay = findViewById(R.id.error_overlay);
        errorSubtitle = findViewById(R.id.error_subtitle);
        fullscreenContainer = findViewById(R.id.fullscreen_container);
        splashOverlay = findViewById(R.id.splash_overlay);
        Button btnRetry = findViewById(R.id.btn_retry);
        Button btnHomeError = findViewById(R.id.btn_home_error);

        // Always sync hardware volume keys and display brightness with the phone system.
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        syncSystemBrightness();

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        adBlocker.setEnabled(prefs.getBoolean(KEY_ADBLOCK_ENABLED, true));
        boolean defaultDesktop = isLargeScreen(getResources().getConfiguration());
        desktopModeEnabled = prefs.getBoolean(KEY_DESKTOP_MODE, defaultDesktop);

        adBlocker.loadCacheAsync(this, prefs, (totalRules, updated) -> {
            if (updated) {
                mainHandler.post(() -> Toast.makeText(
                        this,
                        "Ad Shield updated • " + totalRules + " rules",
                        Toast.LENGTH_SHORT
                ).show());
            }
        });

        applySystemBarInsets();
        configureWebView();
        registerBackHandler();
        bindControls();
        updateResponsiveChrome(getResources().getConfiguration());
        updateAdBlockButton();
        updateDesktopModeButton();
        updateNavButtons();

        // Check GitHub Releases automatically and pop up Update dialog if a newer APK is live.
        mainHandler.postDelayed(autoCheckUpdateRunnable, 2200L);

        btnRetry.setOnClickListener(v -> {
            hideError();
            String currentUrl = webView.getUrl();
            if (currentUrl == null || currentUrl.isEmpty() || "about:blank".equals(currentUrl)) {
                webView.loadUrl(HOME_URL);
            } else {
                webView.reload();
            }
        });

        btnHomeError.setOnClickListener(v -> {
            hideError();
            webView.loadUrl(HOME_URL);
        });

        splashOverlay.setOnClickListener(v -> dismissSplash());

        if (savedInstanceState != null) {
            Bundle webState = savedInstanceState.getBundle(WEBVIEW_STATE_KEY);
            if (webState != null) {
                splashDismissed = true;
                splashOverlay.setVisibility(View.GONE);
                webView.restoreState(webState);
                updateChromeForUrl(webView.getUrl());
                updateNavButtons();
                return;
            }
        }
        splashStartMs = System.currentTimeMillis();
        mainHandler.postDelayed(dismissSplashRunnable, SPLASH_MAX_MS);
        webView.loadUrl(HOME_URL);
    }

    private void bindControls() {
        View.OnClickListener goHome = v -> {
            hideError();
            webView.loadUrl(HOME_URL);
        };

        if (headerLogo != null) {
            headerLogo.setOnClickListener(goHome);
        }
        if (desktopHeaderLogo != null) {
            desktopHeaderLogo.setOnClickListener(goHome);
        }
        btnAdBlock.setOnClickListener(v -> toggleAdShield());
        btnAdBlock.setOnLongClickListener(v -> {
            showQuickMenu();
            return true;
        });

        if (btnDesktopBack != null) {
            btnDesktopBack.setOnClickListener(v -> {
                if (webView.canGoBack()) {
                    hideError();
                    webView.goBack();
                }
            });
        }
        if (btnDesktopForward != null) {
            btnDesktopForward.setOnClickListener(v -> {
                if (webView.canGoForward()) {
                    hideError();
                    webView.goForward();
                }
            });
        }
        if (btnDesktopReload != null) {
            btnDesktopReload.setOnClickListener(v -> {
                hideError();
                webView.reload();
            });
        }
        if (btnDesktopHome != null) {
            btnDesktopHome.setOnClickListener(goHome);
        }
        if (btnDesktopMode != null) {
            btnDesktopMode.setOnClickListener(v -> toggleDesktopMode());
        }
        if (btnDesktopFullscreen != null) {
            btnDesktopFullscreen.setOnClickListener(v -> toggleWindowFullscreen());
        }
        if (btnDesktopAdBlock != null) {
            btnDesktopAdBlock.setOnClickListener(v -> toggleAdShield());
            btnDesktopAdBlock.setOnLongClickListener(v -> {
                showQuickMenu();
                return true;
            });
        }
        if (btnDesktopMenu != null) {
            btnDesktopMenu.setOnClickListener(v -> showQuickMenu());
        }
    }

    private boolean isLargeScreen(Configuration cfg) {
        return cfg != null && cfg.smallestScreenWidthDp >= 600;
    }

    private boolean shouldShowDesktopBar(Configuration cfg) {
        return isLargeScreen(cfg) && cfg.screenWidthDp >= DESKTOP_BAR_MIN_WIDTH_DP;
    }

    private void updateResponsiveChrome(Configuration cfg) {
        desktopBarActive = shouldShowDesktopBar(cfg);
        if (desktopToolbar != null) {
            desktopToolbar.setVisibility(desktopBarActive && !windowFullscreen ? View.VISIBLE : View.GONE);
        }
        if (desktopBarActive) {
            if (headerLogo != null) {
                headerLogo.setVisibility(View.GONE);
            }
            if (btnAdBlock != null) {
                btnAdBlock.setVisibility(View.GONE);
            }
        } else {
            int vis = chromeVisible ? View.VISIBLE : View.GONE;
            if (headerLogo != null) {
                headerLogo.setVisibility(vis);
            }
            if (btnAdBlock != null) {
                btnAdBlock.setVisibility(vis);
            }
        }
        if (webView != null) {
            webView.evaluateJavascript("window.__fmDesktopBar=" + desktopBarActive + ";", null);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateResponsiveChrome(newConfig);
        updateNavButtons();
    }

    private void toggleDesktopMode() {
        desktopModeEnabled = !desktopModeEnabled;
        prefs.edit().putBoolean(KEY_DESKTOP_MODE, desktopModeEnabled).apply();
        applyUserAgent();
        updateDesktopModeButton();
        hideError();
        webView.reload();
        Toast.makeText(
                this,
                desktopModeEnabled ? "Desktop mode ON" : "Mobile mode ON",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void applyUserAgent() {
        if (webView == null) {
            return;
        }
        WebSettings settings = webView.getSettings();
        if (defaultUserAgent == null) {
            defaultUserAgent = settings.getUserAgentString();
        }
        settings.setUserAgentString(desktopModeEnabled ? DESKTOP_USER_AGENT : defaultUserAgent);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
    }

    private void updateDesktopModeButton() {
        if (btnDesktopMode == null) {
            return;
        }
        btnDesktopMode.setImageResource(desktopModeEnabled ? R.drawable.ic_desktop : R.drawable.ic_phone);
        btnDesktopMode.setImageTintList(ColorStateList.valueOf(
                getColor(desktopModeEnabled ? R.color.ice_cyan : R.color.text_secondary)
        ));
    }

    private void toggleWindowFullscreen() {
        windowFullscreen = !windowFullscreen;
        setImmersiveMode(windowFullscreen);
        if (desktopToolbar != null && desktopBarActive) {
            desktopToolbar.setVisibility(windowFullscreen ? View.GONE : View.VISIBLE);
        }
        updateFullscreenBackCallback();
        if (mainContent != null) {
            mainContent.requestApplyInsets();
        }
    }

    private void updateNavButtons() {
        if (webView == null) {
            return;
        }
        if (btnDesktopBack != null) {
            boolean can = webView.canGoBack();
            btnDesktopBack.setEnabled(can);
            btnDesktopBack.setAlpha(can ? 1f : 0.4f);
        }
        if (btnDesktopForward != null) {
            boolean can = webView.canGoForward();
            btnDesktopForward.setEnabled(can);
            btnDesktopForward.setAlpha(can ? 1f : 0.4f);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            boolean ctrl = event.isCtrlPressed();
            boolean alt = event.isAltPressed();
            boolean shift = event.isShiftPressed();

            if (code == KeyEvent.KEYCODE_BACK) {
                if (customView != null) {
                    exitFullscreenVideo();
                    return true;
                }
                if (windowFullscreen) {
                    toggleWindowFullscreen();
                    return true;
                }
            }
            if (code == KeyEvent.KEYCODE_F11) {
                toggleWindowFullscreen();
                return true;
            }
            if (code == KeyEvent.KEYCODE_F5 || (ctrl && code == KeyEvent.KEYCODE_R)) {
                hideError();
                webView.reload();
                return true;
            }
            if (ctrl && code == KeyEvent.KEYCODE_H) {
                hideError();
                webView.loadUrl(HOME_URL);
                return true;
            }
            if (ctrl && shift && code == KeyEvent.KEYCODE_D) {
                toggleDesktopMode();
                return true;
            }
            if (ctrl && shift && code == KeyEvent.KEYCODE_S) {
                toggleAdShield();
                return true;
            }
            if (alt && code == KeyEvent.KEYCODE_DPAD_LEFT && webView.canGoBack()) {
                hideError();
                webView.goBack();
                return true;
            }
            if (alt && code == KeyEvent.KEYCODE_DPAD_RIGHT && webView.canGoForward()) {
                hideError();
                webView.goForward();
                return true;
            }
            if (code == KeyEvent.KEYCODE_ESCAPE) {
                if (customView != null) {
                    exitFullscreenVideo();
                    return true;
                }
                if (windowFullscreen) {
                    toggleWindowFullscreen();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void toggleAdShield() {
        boolean next = !adBlocker.isEnabled();
        adBlocker.setEnabled(next);
        prefs.edit().putBoolean(KEY_ADBLOCK_ENABLED, next).apply();
        updateAdBlockButton();
        if (next) {
            webView.evaluateJavascript("window.__fmAdBlockOn=true;" + AdBlocker.AD_SHIELD_SCRIPT, null);
        } else {
            webView.evaluateJavascript("window.__fmAdBlockOn=false;var el=document.getElementById('fm-shield-css');if(el&&el.parentNode)el.parentNode.removeChild(el);", null);
        }
        String msg = next
                ? "Ad Shield ON • " + adBlocker.getBlockedCount() + " blocked (" + adBlocker.getRuleCount() + " rules)"
                : "Ad Shield OFF";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void runUpdateAll() {
        Toast.makeText(this, "Checking for updates & refreshing filters…", Toast.LENGTH_SHORT).show();
        adBlocker.forceSyncAsync(this, prefs, (totalRules, updated) -> {
            // Silent refresh in parallel with APK update check.
        });
        appUpdater.checkForUpdate(this, false, () ->
                Toast.makeText(
                        this,
                        "Up to date (v" + appUpdater.getCurrentVersionName(this) + ") • " + adBlocker.getRuleCount() + " ad rules",
                        Toast.LENGTH_SHORT
                ).show()
        );
    }

    private void showQuickMenu() {
        String shieldLabel = adBlocker.isEnabled()
                ? "Disable Ad Shield (" + adBlocker.getBlockedCount() + " blocked)"
                : "Enable Ad Shield";
        String viewModeLabel = desktopModeEnabled
                ? "Switch to Mobile Mode"
                : "Switch to Desktop Mode";

        String[] options = new String[]{
                "Update App & Ad Filters (v" + appUpdater.getCurrentVersionName(this) + ")",
                "Home",
                "Reload Page",
                viewModeLabel,
                shieldLabel,
                "Open in Browser"
        };

        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Free Movies • " + adBlocker.getRuleCount() + " ad rules")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            runUpdateAll();
                            break;
                        case 1:
                            hideError();
                            webView.loadUrl(HOME_URL);
                            break;
                        case 2:
                            hideError();
                            webView.reload();
                            break;
                        case 3:
                            toggleDesktopMode();
                            break;
                        case 4:
                            toggleAdShield();
                            break;
                        case 5:
                            openCurrentInBrowser();
                            break;
                        default:
                            break;
                    }
                })
                .show();
    }

    private void scheduleSplashDismiss() {
        if (splashDismissed) {
            return;
        }
        long elapsed = System.currentTimeMillis() - splashStartMs;
        long delay = Math.max(0L, SPLASH_MIN_MS - elapsed);
        mainHandler.removeCallbacks(dismissSplashRunnable);
        mainHandler.postDelayed(dismissSplashRunnable, delay);
    }

    private void dismissSplash() {
        if (splashDismissed) {
            return;
        }
        splashDismissed = true;
        mainHandler.removeCallbacks(dismissSplashRunnable);
        splashOverlay.animate()
                .alpha(0f)
                .setDuration(380L)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        splashOverlay.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    private boolean isSeriesUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        String lower = url.toLowerCase();
        Uri uri = Uri.parse(url);
        String path = uri.getPath();
        if (path != null) {
            String lp = path.toLowerCase().replaceAll("/+$", "");
            if (lp.matches("^/(web[-_]?series|series|tv[-_]?shows?|tv|shows?)(/.*)?$")) {
                return true;
            }
            if (lp.matches(".*/(seasons?|episodes?)(/.*)?$")) {
                return true;
            }
        }
        String type = uri.getQueryParameter("type");
        if (type != null) {
            String lt = type.toLowerCase();
            if ("series".equals(lt) || "tv".equals(lt) || "show".equals(lt)
                    || "web-series".equals(lt) || "webseries".equals(lt)) {
                return true;
            }
        }
        if (uri.getQueryParameter("episode") != null || uri.getQueryParameter("season") != null) {
            return true;
        }
        return lower.contains("#series") || lower.contains("#tv");
    }

    private boolean isFirstPartyUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        Uri uri = Uri.parse(url);
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            return false;
        }
        String host = uri.getHost();
        if (host == null) {
            return false;
        }
        String lh = host.toLowerCase(java.util.Locale.ROOT);
        return "hdplay4u.net".equals(lh) || lh.endsWith(".hdplay4u.net")
                || "hdplay4u.tv".equals(lh) || lh.endsWith(".hdplay4u.tv");
    }

    private void updateChromeForUrl(String url) {
        if (url != null && !url.isEmpty()) {
            currentMainUrl = url;
        }
        if (desktopBarActive) {
            return;
        }
        if (isSeriesUrl(url)) {
            setChromeVisible(false);
            return;
        }
        if (url != null && isFirstPartyUrl(url)) {
            Uri uri = Uri.parse(url);
            String path = uri.getPath();
            String lp = path != null ? path.toLowerCase().replaceAll("/+$", "") : "";
            if (lp.isEmpty() || "/".equals(lp)
                    || lp.matches("^/(movies?|films?|bollywood|hollywood|south|hindi|dual-audio)(/.*)?$")) {
                setChromeVisible(true);
            }
        }
    }

    private void setChromeVisible(boolean visible) {
        if (desktopBarActive || chromeVisible == visible) {
            return;
        }
        chromeVisible = visible;
        int vis = visible ? View.VISIBLE : View.GONE;
        if (headerLogo != null) {
            headerLogo.setVisibility(vis);
        }
        if (btnAdBlock != null) {
            btnAdBlock.setVisibility(vis);
        }
    }

    private void syncSystemBrightness() {
        Window window = getWindow();
        if (window == null) {
            return;
        }
        WindowManager.LayoutParams lp = window.getAttributes();
        if (lp.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
            window.setAttributes(lp);
        }
    }

    private final class FreeMoviesAppBridge {
        @JavascriptInterface
        public void setChromeVisible(boolean visible) {
            if (!isFirstPartyUrl(currentMainUrl) || desktopBarActive) {
                return;
            }
            mainHandler.post(() -> MainActivity.this.setChromeVisible(visible));
        }

        @JavascriptInterface
        public void syncMenuPosition(float topCssPx, float rightCssPx, float heightCssPx) {
            if (!isFirstPartyUrl(currentMainUrl) || desktopBarActive) {
                return;
            }
            mainHandler.post(() -> {
                if (headerLogo == null || btnAdBlock == null || desktopBarActive) {
                    return;
                }
                float density = getResources().getDisplayMetrics().density;
                float targetTopPx = topCssPx * density;
                float baseTopPx = 10f * density;
                float dy = Math.max(-40f * density, Math.min(80f * density, targetTopPx - baseTopPx));

                float targetLogoStartPx = (rightCssPx + 2f) * density;
                float baseLogoStartPx = 58f * density;
                float dx = Math.max(-24f * density, Math.min(48f * density, targetLogoStartPx - baseLogoStartPx));

                headerLogo.setTranslationY(dy);
                headerLogo.setTranslationX(dx);
                btnAdBlock.setTranslationY(dy);
            });
        }
    }

    private void applySystemBarInsets() {
        Window window = getWindow();
        if (window != null) {
            window.setStatusBarColor(getColor(R.color.bg_obsidian));
            window.setNavigationBarColor(getColor(R.color.bg_obsidian));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    controller.setSystemBarsAppearance(
                            0,
                            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    );
                }
            }
        }

        mainContent.setOnApplyWindowInsetsListener((view, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars()
                                | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.ime()
                );
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(left, top, right, bottom);
            return insets;
        });

        splashOverlay.setOnApplyWindowInsetsListener((view, insets) -> insets);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        webView.setBackgroundColor(getColor(R.color.bg_obsidian));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false);
        settings.setDatabaseEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        defaultUserAgent = settings.getUserAgentString();
        applyUserAgent();

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, false);

        webView.addJavascriptInterface(new FreeMoviesAppBridge(), "FreeMoviesApp");
        webView.setWebViewClient(new AppWebViewClient());
        webView.setWebChromeClient(new AppWebChromeClient());
    }

    private void registerBackHandler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backInvokedCallback = this::handleBackAction;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    backInvokedCallback
            );
        }
    }

    private void updateFullscreenBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        boolean active = (customView != null || windowFullscreen);
        if (active && fullscreenBackCallback == null) {
            fullscreenBackCallback = this::handleBackAction;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                    fullscreenBackCallback
            );
        } else if (!active && fullscreenBackCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(fullscreenBackCallback);
            fullscreenBackCallback = null;
        }
    }

    private void handleBackAction() {
        if (!splashDismissed) {
            dismissSplash();
            return;
        }
        if (customView != null) {
            exitFullscreenVideo();
            return;
        }
        if (windowFullscreen) {
            toggleWindowFullscreen();
            return;
        }
        if (webView.canGoBack()) {
            hideError();
            webView.goBack();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000L) {
            finish();
        } else {
            lastBackPressMs = now;
            Toast.makeText(this, "Press back again to exit", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        handleBackAction();
    }

    private void openCurrentInBrowser() {
        String url = webView.getUrl();
        if (url == null || url.isEmpty() || "about:blank".equals(url)) {
            url = HOME_URL;
        }
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateAdBlockButton() {
        boolean on = adBlocker.isEnabled();
        int icon = on ? R.drawable.ic_shield : R.drawable.ic_shield_off;
        ColorStateList tint = ColorStateList.valueOf(getColor(on ? R.color.shield_on : R.color.shield_off));
        btnAdBlock.setImageResource(icon);
        btnAdBlock.setImageTintList(tint);
        if (btnDesktopAdBlock != null) {
            btnDesktopAdBlock.setImageResource(icon);
            btnDesktopAdBlock.setImageTintList(tint);
        }
    }

    private void injectCleanup(WebView view, String url) {
        if (isFirstPartyUrl(url != null ? url : view.getUrl())) {
            view.evaluateJavascript(
                    "window.__fmDesktopBar=" + desktopBarActive + ";" + AdBlocker.UI_THEME_SCRIPT,
                    null
            );
        }
        if (adBlocker.isEnabled()) {
            view.evaluateJavascript(AdBlocker.AD_SHIELD_SCRIPT, null);
        }
    }

    private void showError(String detail) {
        errorSubtitle.setText(R.string.offline_subtitle);
        errorOverlay.setVisibility(View.VISIBLE);
        scheduleSplashDismiss();
    }

    private void hideError() {
        mainFrameFailed = false;
        errorOverlay.setVisibility(View.GONE);
    }

    private void enterFullscreenVideo(View view, WebChromeClient.CustomViewCallback callback) {
        if (customView != null) {
            if (callback != null) {
                callback.onCustomViewHidden();
            }
            return;
        }
        dismissSplash();
        customView = view;
        customViewCallback = callback;
        originalOrientation = getRequestedOrientation();
        forcedLandscapeForVideo = false;

        fullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        fullscreenContainer.setVisibility(View.VISIBLE);
        mainContent.setVisibility(View.GONE);
        if (!isLargeScreen(getResources().getConfiguration())) {
            forcedLandscapeForVideo = true;
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }
        syncSystemBrightness();
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        if (getWindow() != null) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        setImmersiveMode(true);
        updateFullscreenBackCallback();
    }

    private void exitFullscreenVideo() {
        exitFullscreenVideo(false);
    }

    private void exitFullscreenVideo(boolean destroying) {
        if (exitingFullscreenVideo || customView == null) {
            return;
        }
        exitingFullscreenVideo = true;
        try {
            View viewToRemove = customView;
            WebChromeClient.CustomViewCallback cb = customViewCallback;
            customView = null;
            customViewCallback = null;

            fullscreenContainer.removeView(viewToRemove);
            fullscreenContainer.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);

            if (getWindow() != null) {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            syncSystemBrightness();

            if (cb != null) {
                cb.onCustomViewHidden();
            }
            if (!destroying && webView != null) {
                webView.evaluateJavascript(
                        "(function(){try{if(document.fullscreenElement)document.exitFullscreen();if(document.webkitFullscreenElement)document.webkitExitFullscreen();}catch(e){}})();",
                        null
                );
            }
            if (forcedLandscapeForVideo) {
                forcedLandscapeForVideo = false;
                setRequestedOrientation(originalOrientation);
            }
            setImmersiveMode(windowFullscreen);
            updateFullscreenBackCallback();
            if (mainContent != null) {
                mainContent.requestApplyInsets();
                mainContent.requestLayout();
            }
            if (!destroying) {
                updateResponsiveChrome(getResources().getConfiguration());
            }
        } finally {
            exitingFullscreenVideo = false;
        }
    }

    private void setImmersiveMode(boolean enable) {
        Window window = getWindow();
        if (window == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                if (enable) {
                    controller.hide(WindowInsets.Type.systemBars());
                    controller.setSystemBarsBehavior(
                            WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    );
                } else {
                    controller.show(WindowInsets.Type.systemBars());
                    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_DEFAULT);
                }
            }
        } else {
            View decor = window.getDecorView();
            if (enable) {
                decor.setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                );
            } else {
                decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
        }
    }

    private class AppWebViewClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            if (request != null && !request.isForMainFrame()) {
                Uri uri = request.getUrl();
                if (adBlocker.shouldBlock(uri)) {
                    return adBlocker.emptyResponseFor(uri);
                }
            }
            return super.shouldInterceptRequest(view, request);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (uri == null || uri.getScheme() == null) {
                return true;
            }
            String scheme = uri.getScheme().toLowerCase();
            if ("https".equals(scheme)) {
                if (adBlocker.shouldBlock(uri)) {
                    return true;
                }
                if (request.isForMainFrame()) {
                    updateChromeForUrl(uri.toString());
                }
                return false;
            }
            if ("http".equals(scheme)) {
                if (adBlocker.shouldBlock(uri)) {
                    return true;
                }
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                    intent.addCategory(Intent.CATEGORY_BROWSABLE);
                    startActivity(intent);
                } catch (ActivityNotFoundException ignored) {
                    // Ignore when no handler exists
                }
                return true;
            }
            if ("mailto".equals(scheme) || "tel".equals(scheme)) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException ignored) {
                    // Ignore when no handler exists
                }
                return true;
            }
            return true;
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            mainFrameFailed = false;
            updateChromeForUrl(url);
            updateNavButtons();
        }

        @Override
        public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
            super.doUpdateVisitedHistory(view, url, isReload);
            updateChromeForUrl(url);
            updateNavButtons();
        }

        @Override
        public void onPageCommitVisible(WebView view, String url) {
            super.onPageCommitVisible(view, url);
            injectCleanup(view, url);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            updateChromeForUrl(url);
            updateNavButtons();
            injectCleanup(view, url);
            if (!mainFrameFailed) {
                errorOverlay.setVisibility(View.GONE);
            }
            scheduleSplashDismiss();
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (request.isForMainFrame()) {
                mainFrameFailed = true;
                showError(null);
            }
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.cancel();
            mainFrameFailed = true;
            showError(null);
        }
    }

    private class AppWebChromeClient extends WebChromeClient {
        @Override
        public void onShowCustomView(View view, CustomViewCallback callback) {
            enterFullscreenVideo(view, callback);
        }

        @Override
        public void onHideCustomView() {
            exitFullscreenVideo();
        }

        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            return false;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        Bundle webState = new Bundle();
        webView.saveState(webState);
        outState.putBundle(WEBVIEW_STATE_KEY, webState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        webView.onPause();
        webView.pauseTimers();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onResume() {
        super.onResume();
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        syncSystemBrightness();
        appUpdater.resumePendingUpdate(this);
        webView.resumeTimers();
        webView.onResume();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacks(dismissSplashRunnable);
        mainHandler.removeCallbacks(autoCheckUpdateRunnable);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (fullscreenBackCallback != null) {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(fullscreenBackCallback);
                fullscreenBackCallback = null;
            }
            if (backInvokedCallback != null) {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backInvokedCallback);
            }
        }
        if (customView != null) {
            exitFullscreenVideo(true);
        }
        webView.removeJavascriptInterface("FreeMoviesApp");
        webView.stopLoading();
        webView.destroy();
        super.onDestroy();
    }
}
