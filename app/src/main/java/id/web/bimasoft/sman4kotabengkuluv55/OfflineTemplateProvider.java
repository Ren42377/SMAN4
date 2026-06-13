package id.web.bimasoft.sman4kotabengkuluv55;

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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class OfflineTemplateProvider {
    private static final String TAG = "OfflineTemplate";
    private static final String ENDPOINT =
            "/rest/v1/offline_simulation_templates?select=id,subject_name,api_url&order=subject_name.asc";

    interface Callback {
        void onSuccess(List<Template> templates);
        void onFailure(String errorType);
    }

    static final class Template {
        final long id;
        final String subjectName;
        final String apiUrl;

        Template(long id, String subjectName, String apiUrl) {
            this.id = id;
            this.subjectName = subjectName;
            this.apiUrl = apiUrl;
        }
    }

    private OfflineTemplateProvider() {
    }

    static void fetchTemplates(Callback callback) {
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
                String response = stream == null ? "" : readAll(stream);
                if (code < 200 || code >= 300 || response.trim().isEmpty()) {
                    Log.w(TAG, "Template fetch failed: " + code + " " + response);
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                JSONArray rows = new JSONArray(response);
                ArrayList<Template> templates = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject row = rows.optJSONObject(i);
                    if (row == null) continue;
                    String subjectName = row.optString("subject_name", "").trim();
                    String apiUrl = row.optString("api_url", "").trim();
                    if (subjectName.isEmpty() || apiUrl.isEmpty()) continue;
                    templates.add(new Template(row.optLong("id", 0), subjectName, apiUrl));
                }
                mainHandler.post(() -> callback.onSuccess(templates));
            } catch (Exception e) {
                Log.w(TAG, "Template fetch exception: " + e.getMessage());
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
}
