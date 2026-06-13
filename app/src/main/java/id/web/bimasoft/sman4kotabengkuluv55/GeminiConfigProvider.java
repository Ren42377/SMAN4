package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

final class GeminiConfigProvider {
    private static final String TAG = "GeminiConfig";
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
        final Handler mainHandler = new Handler(Looper.getMainLooper());

        if (localApiKey.isEmpty()) {
            cachedConfig = null;
            mainHandler.post(() -> callback.onFailure("missing_api_key"));
            return;
        }

        Config config = new Config(localApiKey, AppSettings.getGeminiModel(context));
        cachedConfig = config;
        mainHandler.post(() -> callback.onSuccess(config));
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
