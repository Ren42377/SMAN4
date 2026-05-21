package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class UpdateChecker {
    private static final String TAG = "UPDATE";
    private static final String ENDPOINT =
            "/rest/v1/app_updates?select=version_name,version_code,apk_url,changelog&active=eq.true&order=updated_at.desc&limit=1";

    private UpdateChecker() {
    }

    public interface CheckCallback {
        void onUpdateAvailable(UpdateInfo updateInfo);

        void onNoUpdate();
    }

    public interface DownloadCallback {
        void onProgress(int progress);

        void onDownloaded(File apkFile);

        void onFailed();
    }

    public static final class UpdateInfo {
        private final String versionName;
        private final int versionCode;
        private final String apkUrl;
        private final String changelog;

        private UpdateInfo(String versionName, int versionCode, String apkUrl, String changelog) {
            this.versionName = versionName;
            this.versionCode = versionCode;
            this.apkUrl = apkUrl;
            this.changelog = changelog;
        }

        public String getVersionName() {
            return versionName;
        }

        public String getChangelog() {
            return changelog;
        }
    }

    public static void check(Context context, CheckCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Context appCtx = context.getApplicationContext();

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(LicenseChecker.getSupabaseBaseUrl() + ENDPOINT);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("apikey", LicenseChecker.getSupabaseAnonKey());
                conn.setRequestProperty("Authorization", "Bearer " + LicenseChecker.getSupabaseAnonKey());
                conn.setRequestProperty("Accept", "application/json");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                int code = conn.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
                if (stream == null) {
                    mainHandler.post(callback::onNoUpdate);
                    return;
                }

                String response = readAll(stream);
                if (code < 200 || code >= 300 || response.trim().isEmpty()) {
                    Log.w(TAG, "Update check failed: " + code + " " + response);
                    mainHandler.post(callback::onNoUpdate);
                    return;
                }

                JSONArray rows = new JSONArray(response);
                if (rows.length() == 0) {
                    mainHandler.post(callback::onNoUpdate);
                    return;
                }

                JSONObject row = rows.getJSONObject(0);
                String remoteVersionName = row.optString("version_name", "").trim();
                String apkUrl = row.optString("apk_url", "").trim();
                String changelog = row.optString("changelog", "").trim();
                int remoteVersionCode = row.optInt("version_code", 0);
                if (remoteVersionName.isEmpty() || apkUrl.isEmpty()) {
                    mainHandler.post(callback::onNoUpdate);
                    return;
                }

                String currentVersionName = getLocalUpdateVersion(appCtx);
                if (remoteVersionName.equals(currentVersionName)) {
                    mainHandler.post(callback::onNoUpdate);
                    return;
                }

                UpdateInfo updateInfo = new UpdateInfo(remoteVersionName, remoteVersionCode, apkUrl, changelog);
                mainHandler.post(() -> callback.onUpdateAvailable(updateInfo));
            } catch (Exception e) {
                Log.w(TAG, "Update check exception: " + e.getMessage());
                mainHandler.post(callback::onNoUpdate);
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    public static void download(Context context, UpdateInfo updateInfo, DownloadCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Context appCtx = context.getApplicationContext();

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(updateInfo.apkUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(30000);
                conn.connect();

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    mainHandler.post(callback::onFailed);
                    return;
                }

                int total = conn.getContentLength();
                File updateDir = new File(appCtx.getExternalFilesDir(null), "updates");
                if (!updateDir.exists() && !updateDir.mkdirs()) {
                    mainHandler.post(callback::onFailed);
                    return;
                }
                File outputFile = new File(updateDir, "update-" + updateInfo.versionName + ".apk");
                InputStream input = new BufferedInputStream(conn.getInputStream());
                FileOutputStream output = new FileOutputStream(outputFile);
                byte[] buffer = new byte[8192];
                long downloaded = 0;
                int lastProgress = -1;
                int read;

                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    downloaded += read;
                    if (total > 0) {
                        int progress = (int) Math.min(100, (downloaded * 100) / total);
                        if (progress != lastProgress) {
                            lastProgress = progress;
                            mainHandler.post(() -> callback.onProgress(progress));
                        }
                    }
                }

                output.flush();
                output.close();
                input.close();
                mainHandler.post(() -> callback.onDownloaded(outputFile));
            } catch (Exception e) {
                Log.w(TAG, "Download update failed: " + e.getMessage());
                mainHandler.post(callback::onFailed);
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    public static void install(Context context, File apkFile) {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context);
            return;
        }

        Intent intent = createInstallIntent(context, apkFile);
        context.startActivity(intent);
    }

    public static Intent createInstallIntent(Context context, File apkFile) {
        Uri apkUri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                apkFile
        );
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    public static boolean canInstallPackages(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || context.getPackageManager().canRequestPackageInstalls();
    }

    public static void openInstallPermissionSettings(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        Intent settingsIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + context.getPackageName()));
        settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(settingsIntent);
    }

    private static String getLocalUpdateVersion(Context context) {
        try {
            InputStream stream = context.getAssets().open("update-version.properties");
            java.util.Properties properties = new java.util.Properties();
            properties.load(stream);
            stream.close();
            return properties.getProperty("updateVersionName", "1.0").trim();
        } catch (Exception e) {
            Log.w(TAG, "Local update version fallback: " + e.getMessage());
            return "1.0";
        }
    }

    private static String readAll(InputStream stream) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        StringBuilder result = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            result.append(line);
        }
        reader.close();
        return result.toString();
    }
}
