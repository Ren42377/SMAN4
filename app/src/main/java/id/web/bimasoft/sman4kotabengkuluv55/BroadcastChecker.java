package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class BroadcastChecker {
    private static final String TAG = "BROADCAST";
    private static final String PREF_FILE = "broadcast_cfg";
    private static final String PREF_LAST_FINGERPRINT = "last_fingerprint";
    private static final String ENDPOINT =
            "/rest/v1/broadcasts?select=id,title,message,updated_at&active=eq.true&order=updated_at.desc&limit=1";

    private BroadcastChecker() {
    }

    public interface Callback {
        void onNewBroadcast(BroadcastMessage message);

        void onNoNewBroadcast();
    }

    public static final class BroadcastMessage {
        private final String title;
        private final String message;
        private final String fingerprint;

        private BroadcastMessage(String title, String message, String fingerprint) {
            this.title = title;
            this.message = message;
            this.fingerprint = fingerprint;
        }

        public String getTitle() {
            return title;
        }

        public String getMessage() {
            return message;
        }
    }

    public static void check(Context context, Callback callback) {
        Context appCtx = context.getApplicationContext();
        Handler mainHandler = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();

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
                    mainHandler.post(callback::onNoNewBroadcast);
                    return;
                }

                String response = readAll(stream);
                if (code < 200 || code >= 300 || response.trim().isEmpty()) {
                    Log.w(TAG, "Broadcast request failed: " + code + " " + response);
                    mainHandler.post(callback::onNoNewBroadcast);
                    return;
                }

                JSONArray rows = new JSONArray(response);
                if (rows.length() == 0) {
                    mainHandler.post(callback::onNoNewBroadcast);
                    return;
                }

                JSONObject row = rows.getJSONObject(0);
                String title = row.optString("title", "Broadcast").trim();
                String message = row.optString("message", "").trim();
                if (message.isEmpty()) {
                    mainHandler.post(callback::onNoNewBroadcast);
                    return;
                }

                String rawFingerprint = row.optString("id", "")
                        + "|"
                        + row.optString("updated_at", "")
                        + "|"
                        + title
                        + "|"
                        + message;
                String fingerprint = sha256(rawFingerprint);
                if (fingerprint.equals(getLastFingerprint(appCtx))) {
                    mainHandler.post(callback::onNoNewBroadcast);
                    return;
                }

                BroadcastMessage broadcast = new BroadcastMessage(title, message, fingerprint);
                mainHandler.post(() -> callback.onNewBroadcast(broadcast));
            } catch (Exception e) {
                Log.w(TAG, "Broadcast check failed: " + e.getMessage());
                mainHandler.post(callback::onNoNewBroadcast);
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    public static void markShown(Context context, BroadcastMessage message) {
        if (message == null) return;
        context.getApplicationContext()
                .getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_LAST_FINGERPRINT, message.fingerprint)
                .apply();
    }

    private static String getLastFingerprint(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        return prefs.getString(PREF_LAST_FINGERPRINT, "");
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

    private static String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
}
