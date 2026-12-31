package com.freemovies.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.ProgressBar;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * In-app updater that checks GitHub Releases over HTTPS, downloads the latest
 * free-movies.apk with live progress, verifies its ZIP/APK header, and launches
 * Android's system package installer with one tap.
 */
final class AppUpdater {

    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/debasishpatrag1/free-movies-apk/releases/latest";
    private static final String FALLBACK_APK_URL =
            "https://github.com/debasishpatrag1/free-movies-apk/raw/main/releases/free-movies.apk";
    private static final String APK_ASSET_NAME = "free-movies.apk";
    private static final long MAX_APK_BYTES = 50L * 1024L * 1024L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile boolean checking = false;
    private volatile boolean downloading = false;
    private volatile UpdateInfo pendingUpdate = null;

    static final class UpdateInfo {
        final String versionName;
        final String downloadUrl;
        final String notes;

        UpdateInfo(String versionName, String downloadUrl, String notes) {
            this.versionName = versionName;
            this.downloadUrl = downloadUrl;
            this.notes = notes;
        }
    }

    void resumePendingUpdate(Activity activity) {
        UpdateInfo pending = pendingUpdate;
        if (pending == null || activity == null || activity.isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || activity.getPackageManager().canRequestPackageInstalls()) {
            pendingUpdate = null;
            startDownloadAndInstall(activity, pending);
        }
    }

    String getCurrentVersionName(Activity activity) {
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return info != null && info.versionName != null ? info.versionName : "1.0.0";
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    void checkForUpdate(Activity activity, boolean silentIfLatest, Runnable onAlreadyLatest) {
        if (checking || downloading || activity == null || activity.isFinishing()) {
            return;
        }
        checking = true;
        final String currentVer = getCurrentVersionName(activity);

        new Thread(() -> {
            UpdateInfo found = null;
            boolean networkOk = false;
            try {
                UpdateInfo remote = fetchLatestRelease();
                if (remote != null) {
                    networkOk = true;
                    if (compareVersions(remote.versionName, currentVer) > 0) {
                        found = remote;
                    }
                }
            } catch (Exception ignored) {
                networkOk = false;
            } finally {
                checking = false;
            }

            final UpdateInfo update = found;
            final boolean ok = networkOk;
            mainHandler.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                if (update != null) {
                    showUpdateDialog(activity, currentVer, update);
                } else if (!silentIfLatest) {
                    if (onAlreadyLatest != null) {
                        onAlreadyLatest.run();
                    } else {
                        Toast.makeText(
                                activity,
                                ok
                                        ? "Up to date (v" + currentVer + ")"
                                        : "Could not check for updates",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
            });
        }, "FreeMovies-Updater").start();
    }

    private UpdateInfo fetchLatestRelease() throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(LATEST_RELEASE_API);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return null;
            }
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "FreeMovies-Android");
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null && sb.length() < 262_144) {
                    sb.append(line).append('\n');
                }
            }
            JSONObject obj = new JSONObject(sb.toString());
            String tag = obj.optString("tag_name", "").trim();
            if (tag.isEmpty()) {
                return null;
            }
            String cleanVer = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
            String body = obj.optString("body", "").trim();

            String dlUrl = null;
            JSONArray assets = obj.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.optJSONObject(i);
                    if (a == null) continue;
                    String name = a.optString("name", "");
                    String candidate = a.optString("browser_download_url", "");
                    if (APK_ASSET_NAME.equalsIgnoreCase(name) && isTrustedDownloadUrl(candidate)) {
                        dlUrl = candidate;
                        break;
                    }
                }
            }
            if (dlUrl == null) {
                dlUrl = FALLBACK_APK_URL;
            }
            return new UpdateInfo(cleanVer, dlUrl, body);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void showUpdateDialog(Activity activity, String currentVer, UpdateInfo update) {
        String message = "New version v" + update.versionName + " is available (installed: v" + currentVer + ").\n\n"
                + "Tap Update Now to download and install directly.";
        new AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Update Available")
                .setMessage(message)
                .setPositiveButton("Update Now", (d, w) -> startDownloadAndInstall(activity, update))
                .setNegativeButton("Later", null)
                .show();
    }

    private void startDownloadAndInstall(Activity activity, UpdateInfo update) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            pendingUpdate = update;
            Toast.makeText(
                    activity,
                    "Allow 'Install unknown apps' once — update will start automatically",
                    Toast.LENGTH_LONG
            ).show();
            try {
                Intent settingsIntent = new Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName())
                );
                activity.startActivity(settingsIntent);
            } catch (Exception ignored) {
                // Ignore when settings screen cannot be launched.
            }
            return;
        }
        pendingUpdate = null;

        if (downloading) {
            return;
        }
        downloading = true;

        int pad = Math.round(20f * activity.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        TextView statusText = new TextView(activity);
        statusText.setText("Downloading Free Movies v" + update.versionName + "…");
        statusText.setTextColor(0xFFFFFFFF);
        statusText.setPadding(0, 0, 0, pad / 2);

        ProgressBar progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setMax(100);

        box.addView(statusText);
        box.addView(progressBar);

        AlertDialog dialog = new AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Updating App")
                .setView(box)
                .setCancelable(false)
                .create();
        dialog.show();

        new Thread(() -> {
            File target = ApkFileProvider.getUpdateFile(activity);
            boolean success = false;
            try {
                success = downloadWithRedirects(update.downloadUrl, target, (percent) ->
                        mainHandler.post(() -> {
                            if (percent >= 0) {
                                progressBar.setIndeterminate(false);
                                progressBar.setProgress(percent);
                                statusText.setText("Downloading v" + update.versionName + "… " + percent + "%");
                            }
                        })
                );
                if (success && !isValidApkZip(target)) {
                    success = false;
                    //noinspection ResultOfMethodCallIgnored
                    target.delete();
                }
            } catch (Exception ignored) {
                success = false;
            } finally {
                downloading = false;
            }

            final boolean ok = success;
            mainHandler.post(() -> {
                if (dialog.isShowing()) {
                    dialog.dismiss();
                }
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                if (!ok) {
                    Toast.makeText(activity, "Update download failed. Please try again.", Toast.LENGTH_LONG).show();
                    return;
                }
                launchInstaller(activity);
            });
        }, "FreeMovies-Download").start();
    }

    private interface ProgressListener {
        void onProgress(int percent);
    }

    private boolean downloadWithRedirects(String startUrl, File target, ProgressListener listener) throws Exception {
        String current = startUrl;
        for (int hops = 0; hops < 5; hops++) {
            if (!isTrustedDownloadUrl(current)) {
                return false;
            }
            HttpURLConnection conn = null;
            try {
                URL url = new URL(current);
                conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(25000);
                conn.setRequestProperty("User-Agent", "FreeMovies-Android");
                int code = conn.getResponseCode();
                if (code == HttpURLConnection.HTTP_MOVED_TEMP
                        || code == HttpURLConnection.HTTP_MOVED_PERM
                        || code == 307
                        || code == 308) {
                    String next = conn.getHeaderField("Location");
                    if (next == null || next.isEmpty()) {
                        return false;
                    }
                    current = next;
                    continue;
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    return false;
                }
                long total = conn.getContentLengthLong();
                long readTotal = 0L;
                byte[] buf = new byte[16 * 1024];
                try (BufferedInputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(target)) {
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        readTotal += n;
                        if (readTotal > MAX_APK_BYTES) {
                            return false;
                        }
                        out.write(buf, 0, n);
                        if (total > 0 && listener != null) {
                            listener.onProgress((int) ((readTotal * 100L) / total));
                        }
                    }
                }
                return readTotal > 10_000L;
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        return false;
    }

    private static boolean isTrustedDownloadUrl(String urlStr) {
        if (urlStr == null || urlStr.isEmpty()) {
            return false;
        }
        try {
            Uri uri = Uri.parse(urlStr);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            String lh = host.toLowerCase(java.util.Locale.ROOT);
            return "github.com".equals(lh)
                    || lh.endsWith(".github.com")
                    || "githubusercontent.com".equals(lh)
                    || lh.endsWith(".githubusercontent.com");
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isValidApkZip(File file) {
        if (file == null || !file.exists() || file.length() < 10_000L) {
            return false;
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] sig = new byte[4];
            if (fis.read(sig) != 4) {
                return false;
            }
            // ZIP/APK magic bytes: PK\x03\x04
            return sig[0] == 0x50 && sig[1] == 0x4B && sig[2] == 0x03 && sig[3] == 0x04;
        } catch (Exception e) {
            return false;
        }
    }

    private void launchInstaller(Activity activity) {
        try {
            Uri apkUri = ApkFileProvider.getUpdateUri();
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, "Could not launch installer", Toast.LENGTH_LONG).show();
        }
    }

    static int compareVersions(String remote, String local) {
        int[] r = parseVersion(remote);
        int[] l = parseVersion(local);
        int len = Math.max(r.length, l.length);
        for (int i = 0; i < len; i++) {
            int rv = i < r.length ? r[i] : 0;
            int lv = i < l.length ? l[i] : 0;
            if (rv != lv) {
                return Integer.compare(rv, lv);
            }
        }
        return 0;
    }

    private static int[] parseVersion(String v) {
        if (v == null || v.isEmpty()) {
            return new int[]{0};
        }
        String cleaned = v.replaceAll("[^0-9.]", "");
        String[] parts = cleaned.split("\\.");
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = parts[i].isEmpty() ? 0 : Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                nums[i] = 0;
            }
        }
        return nums;
    }
}
