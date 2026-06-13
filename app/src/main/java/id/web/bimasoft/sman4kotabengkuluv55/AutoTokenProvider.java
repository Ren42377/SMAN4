package id.web.bimasoft.sman4kotabengkuluv55;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class AutoTokenProvider {
    private static final String TAG = "AutoToken";
    private static final String RPC_BASE = "/rest/v1/rpc/";

    interface FetchCallback {
        void onSuccess(String token);
        void onFailure(String errorType);
    }

    interface SaveCallback {
        void onSuccess();
        void onFailure(String errorType);
    }

    private AutoTokenProvider() {
    }

    static void fetchToken(FetchCallback callback) {
        request("get_auto_token", new JSONObject(), new ResultCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                callback.onSuccess(result.optString("token", "").trim());
            }

            @Override
            public void onFailure(String errorType) {
                callback.onFailure(errorType);
            }
        });
    }

    static void saveToken(String token, SaveCallback callback) {
        String value = token == null ? "" : token.trim();
        if (value.isEmpty()) {
            callback.onFailure("empty_token");
            return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("p_token", value);
        } catch (Exception e) {
            callback.onFailure("json_error");
            return;
        }
        request("set_auto_token", body, new ResultCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                callback.onSuccess();
            }

            @Override
            public void onFailure(String errorType) {
                callback.onFailure(errorType);
            }
        });
    }

    private static void request(String rpcName, JSONObject body, ResultCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(LicenseChecker.getSupabaseBaseUrl() + RPC_BASE + rpcName);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("apikey", LicenseChecker.getSupabaseAnonKey());
                conn.setRequestProperty("Authorization", "Bearer " + LicenseChecker.getSupabaseAnonKey());
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                os.flush();
                os.close();

                int code = conn.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
                String response = stream == null ? "" : readAll(stream);
                if (code < 200 || code >= 300 || response.trim().isEmpty()) {
                    Log.w(TAG, rpcName + " failed: " + code + " " + response);
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                JSONObject result = new JSONObject(response);
                if (result.optBoolean("success", false)) {
                    mainHandler.post(() -> callback.onSuccess(result));
                } else {
                    mainHandler.post(() -> callback.onFailure(result.optString("error", "unknown")));
                }
            } catch (Exception e) {
                Log.w(TAG, rpcName + " exception: " + e.getMessage());
                mainHandler.post(() -> callback.onFailure("network_error"));
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    private static String readAll(InputStream stream) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
        StringBuilder out = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            out.append(line);
        }
        reader.close();
        return out.toString();
    }

    private interface ResultCallback {
        void onSuccess(JSONObject result);
        void onFailure(String errorType);
    }
}
