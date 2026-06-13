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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class OfflineTemplateImporter {
    private static final String TAG = "OfflineImport";

    interface Callback {
        void onSuccess(ImportResult result);
        void onFailure(String errorType);
    }

    static final class ImportResult {
        final OfflineTemplateProvider.Template template;
        final OfflineSimulationConfig config;

        ImportResult(OfflineTemplateProvider.Template template, OfflineSimulationConfig config) {
            this.template = template;
            this.config = config;
        }
    }

    private OfflineTemplateImporter() {
    }

    static void importTemplate(
            OfflineTemplateProvider.Template template,
            OfflineSimulationConfig currentConfig,
            Callback callback
    ) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(template.apiUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "text/plain, application/json");
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(20000);

                int code = conn.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
                String response = stream == null ? "" : readAll(stream);
                if (code < 200 || code >= 300 || response.trim().isEmpty()) {
                    Log.w(TAG, "Import failed: " + code + " " + response);
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                OfflineSimulationConfig imported = parseConfig(template, currentConfig, response);
                mainHandler.post(() -> callback.onSuccess(new ImportResult(template, imported)));
            } catch (Exception e) {
                Log.w(TAG, "Import exception: " + e.getMessage());
                mainHandler.post(() -> callback.onFailure("parse_error"));
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    private static OfflineSimulationConfig parseConfig(
            OfflineTemplateProvider.Template template,
            OfflineSimulationConfig currentConfig,
            String response
    ) throws Exception {
        JSONObject root = new JSONObject(response);
        if (!root.optBoolean("success", false)) {
            throw new IllegalArgumentException("success_false");
        }

        JSONObject data = root.optJSONObject("data");
        if (data == null) {
            throw new IllegalArgumentException("missing_data");
        }

        String questionsText = data.optString("soal", "").trim();
        if (questionsText.isEmpty()) {
            throw new IllegalArgumentException("missing_soal");
        }

        JSONArray questionRows = new JSONArray(questionsText);
        OfflineSimulationConfig next = copyIdentity(currentConfig);
        next.subjectCode = data.optString("kode", "").trim();
        next.examTitle = template.subjectName;
        next.subtest = template.subjectName;
        next.questions.clear();

        int limit = Math.min(questionRows.length(), OfflineSimulationConfig.MAX_QUESTIONS);
        for (int i = 0; i < limit; i++) {
            JSONObject row = questionRows.optJSONObject(i);
            if (row == null) continue;
            String questionText = normalizeHtmlContent(row.optString("soal", ""));
            ArrayList<String> options = parseOptions(row.optJSONArray("options"));
            next.questions.add(new OfflineSimulationConfig.Question(questionText, options));
        }

        if (next.questions.isEmpty()) {
            throw new IllegalArgumentException("empty_questions");
        }

        next.normalizeForEditor();
        return next;
    }

    private static OfflineSimulationConfig copyIdentity(OfflineSimulationConfig currentConfig) {
        OfflineSimulationConfig source = currentConfig == null
                ? OfflineSimulationConfig.createDefault()
                : currentConfig;
        source.normalizeForEditor();
        OfflineSimulationConfig next = OfflineSimulationConfig.createDefault();
        next.username = source.username;
        next.fullName = source.fullName;
        next.subject = source.subject;
        next.subjectCode = source.subjectCode;
        next.examTitle = source.examTitle;
        next.subtest = source.subtest;
        next.testDate = source.testDate;
        next.testTime = source.testTime;
        next.status = source.status;
        next.durationMinutes = source.durationMinutes;
        next.questions.clear();
        return next;
    }

    private static ArrayList<String> parseOptions(JSONArray rows) {
        ArrayList<String> options = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            options.add("");
        }
        if (rows == null) return options;

        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            String label = row.optString("optionasli", "").trim().toUpperCase();
            if (label.length() != 1) continue;
            char c = label.charAt(0);
            if (c < 'A' || c > 'E') continue;
            options.set(c - 'A', normalizeHtmlContent(row.optString("answer", "")));
        }
        return options;
    }

    private static String normalizeHtmlContent(String html) {
        if (html == null || html.trim().isEmpty()) return "";
        return html
                .replace('\u00A0', ' ')
                .replace('\uFFFC', ' ')
                .replaceAll("(?i)<script\\b[^>]*>[\\s\\S]*?</script>", "")
                .replaceAll("(?i)<style\\b[^>]*>[\\s\\S]*?</style>", "")
                .replaceAll("\\s+on[a-zA-Z]+\\s*=\\s*(['\"]).*?\\1", "")
                .replaceAll("(?i)javascript\\s*:", "")
                .trim();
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
