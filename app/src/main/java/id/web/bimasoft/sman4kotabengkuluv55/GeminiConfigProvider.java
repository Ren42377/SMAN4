package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class GeminiConfigProvider {
    private static final String TAG = "GeminiConfig";
    private static final String RPC_PATH = "/rest/v1/rpc/get_gemini_config";
    private static final String DEFAULT_MODEL = "gemini-2.5-flash";
    private static Config cachedConfig;

    interface Callback {
        void onSuccess(Config config);
        void onFailure(String errorType);
    }

    static final class Config {
        final String apiKey;
        final String model;

        Config(String apiKey, String model) {
            this.apiKey = apiKey;
            this.model = model;
        }
    }

    private GeminiConfigProvider() {
    }

    static void fetch(Context context, Callback callback) {
        String localApiKey = AppSettings.getLocalGeminiApiKey(context);
        if (!localApiKey.isEmpty()) {
            Config config = new Config(localApiKey, cachedConfig == null ? DEFAULT_MODEL : cachedConfig.model);
            cachedConfig = config;
            new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(config));
            return;
        }

        if (cachedConfig != null) {
            new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(cachedConfig));
            return;
        }

        final Context appContext = context.getApplicationContext();
        final Handler mainHandler = new Handler(Looper.getMainLooper());
        final String licenseKey = LicenseChecker.getCachedLicense(appContext);

        if (licenseKey == null || licenseKey.trim().isEmpty()) {
            mainHandler.post(() -> callback.onFailure("invalid_license"));
            return;
        }

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(LicenseChecker.getSupabaseBaseUrl() + RPC_PATH);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("apikey", LicenseChecker.getSupabaseAnonKey());
                conn.setRequestProperty("Authorization", "Bearer " + LicenseChecker.getSupabaseAnonKey());
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                JSONObject body = new JSONObject();
                body.put("p_license_key", licenseKey.trim());
                body.put("p_device_id", LicenseChecker.getDeviceId(appContext));

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                os.flush();
                os.close();

                int code = conn.getResponseCode();
                java.io.InputStream stream = (code >= 200 && code < 300)
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                if (stream == null) {
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject result = new JSONObject(response.toString().trim());
                if (!result.optBoolean("success", false)) {
                    String error = result.optString("error", "config_error");
                    mainHandler.post(() -> callback.onFailure(error));
                    return;
                }

                String apiKey = result.optString("api_key", "").trim();
                String model = result.optString("model", DEFAULT_MODEL).trim();
                if (apiKey.isEmpty()) {
                    mainHandler.post(() -> callback.onFailure("missing_api_key"));
                    return;
                }
                if (model.isEmpty()) {
                    model = DEFAULT_MODEL;
                }

                Config config = new Config(apiKey, model);
                cachedConfig = config;
                mainHandler.post(() -> callback.onSuccess(config));
            } catch (Exception e) {
                Log.e(TAG, "Fetch config failed: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                mainHandler.post(() -> callback.onFailure("network_error"));
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    static void prefetch(Context context) {
        fetch(context, new Callback() {
            @Override
            public void onSuccess(Config config) {
                Log.d(TAG, "Gemini config prefetched");
            }

            @Override
            public void onFailure(String errorType) {
                Log.w(TAG, "Gemini config prefetch failed: " + errorType);
            }
        });
    }

    static void clearCache() {
        cachedConfig = null;
    }
}
