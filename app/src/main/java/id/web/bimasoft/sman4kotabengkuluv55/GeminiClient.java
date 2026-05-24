package id.web.bimasoft.sman4kotabengkuluv55;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class GeminiClient {
    private static final String TAG = "GeminiClient";
    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

    interface Callback {
        void onSuccess(String text);
        void onFailure(String errorType);
    }

    static final class ChatMessage {
        final String role;
        final String text;

        ChatMessage(String role, String text) {
            this.role = role;
            this.text = text;
        }
    }

    private GeminiClient() {
    }

    static void generate(
            GeminiConfigProvider.Config config,
            List<ChatMessage> history,
            String pageContext,
            String mainPrompt,
            List<WebViewSnapshotStore.Snapshot> images,
            int toolUseCount,
            Callback callback
    ) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(String.format(ENDPOINT, normalizeModel(config.model)));
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("x-goog-api-key", config.apiKey);
                conn.setDoOutput(true);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(60000);

                JSONObject body = new JSONObject();
                body.put("contents", buildContents(history, pageContext, mainPrompt, images, toolUseCount));
                JSONObject generationConfig = new JSONObject();
                generationConfig.put("maxOutputTokens", 4096);
                body.put("generationConfig", generationConfig);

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

                if (code < 200 || code >= 300) {
                    Log.w(TAG, "Gemini HTTP " + code + ": " + response);
                    mainHandler.post(() -> callback.onFailure("gemini_error"));
                    return;
                }

                String text = extractText(new JSONObject(response.toString()));
                if (text.trim().isEmpty()) {
                    mainHandler.post(() -> callback.onFailure("empty_response"));
                    return;
                }

                mainHandler.post(() -> callback.onSuccess(text.trim()));
            } catch (Exception e) {
                Log.e(TAG, "Generate failed: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                mainHandler.post(() -> callback.onFailure("network_error"));
            } finally {
                if (conn != null) conn.disconnect();
                executor.shutdown();
            }
        });
    }

    static void generate(
            GeminiConfigProvider.Config config,
            List<ChatMessage> history,
            String pageContext,
            String mainPrompt,
            WebViewSnapshotStore.Snapshot imageSnapshot,
            Callback callback
    ) {
        java.util.ArrayList<WebViewSnapshotStore.Snapshot> imgs = null;
        if (imageSnapshot != null) {
            imgs = new java.util.ArrayList<>();
            imgs.add(imageSnapshot);
        }
        generate(config, history, pageContext, mainPrompt, imgs, 0, callback);
    }

    static void generate(
            GeminiConfigProvider.Config config,
            List<ChatMessage> history,
            String pageContext,
            String mainPrompt,
            Callback callback
    ) {
        generate(config, history, pageContext, mainPrompt, (List<WebViewSnapshotStore.Snapshot>) null, 0, callback);
    }

    private static JSONArray buildContents(
            List<ChatMessage> history,
            String pageContext,
            String mainPrompt,
            List<WebViewSnapshotStore.Snapshot> images,
            int toolUseCount
    ) throws Exception {
        JSONArray contents = new JSONArray();
        for (int i = 0; i < history.size(); i++) {
            ChatMessage message = history.get(i);
            String text = message.text;
            if (i == history.size() - 1 && "user".equals(message.role)) {
                text = buildUserPrompt(message.text, pageContext, mainPrompt, images != null && !images.isEmpty(), toolUseCount);
            }

            JSONArray parts = new JSONArray();
            JSONObject textPart = new JSONObject();
            textPart.put("text", text);
            parts.put(textPart);

            if (i == history.size() - 1 && "user".equals(message.role) && images != null) {
                for (WebViewSnapshotStore.Snapshot img : images) {
                    JSONObject inlineData = new JSONObject();
                    inlineData.put("mime_type", img.mimeType);
                    inlineData.put("data", img.base64Data);

                    JSONObject imagePart = new JSONObject();
                    imagePart.put("inline_data", inlineData);
                    parts.put(imagePart);
                }
            }

            JSONObject content = new JSONObject();
            content.put("role", message.role);
            content.put("parts", parts);
            contents.put(content);
        }
        return contents;
    }

    private static String buildUserPrompt(
            String userText,
            String pageContext,
            String mainPrompt,
            boolean hasToolImage,
            int toolUseCount
    ) {
        String context = pageContext == null ? "" : pageContext.trim();
        String promptRules = mainPrompt == null || mainPrompt.trim().isEmpty()
                ? AppSettings.DEFAULT_AI_PROMPT
                : mainPrompt.trim();
        promptRules = promptRules + buildToolInstructions(hasToolImage, toolUseCount);
        if (context.length() > 6000) {
            context = context.substring(0, 6000);
        }

        if (context.isEmpty()) {
            return promptRules
                    + "\n\nPertanyaan user:\n"
                    + userText;
        }

        return promptRules
                + "\n\nKonteks halaman CBT saat ini:\n"
                + context
                + "\n\nPertanyaan user:\n"
                + userText;
    }

    private static String buildToolInstructions(boolean hasToolImage, int toolUseCount) {
        if (!hasToolImage) {
            return "\n\nJika pertanyaan user membutuhkan konteks WebView dan konteks teks WebView tidak jelas atau tidak cukup, balas hanya /foto tanpa kata lain. "
                    + "Jangan gunakan /scale sebelum menerima gambar WebView";
        }
        if (toolUseCount <= 1) {
            return "\n\nGambar WebView terbaru sudah tersedia di pesan ini. Jawab pertanyaan user dari teks dan gambar tersebut. "
                    + "Jika gambar masih terlalu kecil atau belum jelas, boleh balas hanya /scale default, /scale max, atau /scale <0-75> tanpa kata lain. "
                    + "Tool /scale akan menjalankan rangkaian scale, ambil foto, lalu mengembalikan WebView ke default secara otomatis. "
                    + "Jangan meminta /foto lagi";
        }
        return "\n\nGambar WebView terbaru sudah tersedia di pesan ini dan tool sudah dipakai beberapa kali. "
                + "Sekarang wajib berikan jawaban final terbaik dari teks dan gambar. "
                + "Dilarang membalas /foto atau /scale lagi";
    }

    private static String extractText(JSONObject response) {
        StringBuilder out = new StringBuilder();
        JSONArray candidates = response.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) return "";

        JSONObject candidate = candidates.optJSONObject(0);
        if (candidate == null) return "";

        JSONObject content = candidate.optJSONObject("content");
        if (content == null) return "";

        JSONArray parts = content.optJSONArray("parts");
        if (parts == null) return "";

        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.optJSONObject(i);
            if (part != null) {
                out.append(part.optString("text", ""));
            }
        }
        return out.toString();
    }

    private static String normalizeModel(String model) {
        String value = model == null ? "" : model.trim();
        if (value.startsWith("models/")) {
            value = value.substring("models/".length());
        }
        if (value.isEmpty()) {
            value = "gemini-2.5-flash";
        }
        return value;
    }
}
