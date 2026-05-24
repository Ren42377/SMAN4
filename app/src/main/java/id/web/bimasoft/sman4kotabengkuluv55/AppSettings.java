package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

final class AppSettings {
    static final String DEFAULT_AI_PROMPT =
            "Aturan jawaban wajib. "
                    + "Jawab singkat dan langsung. "
                    + "Jangan gunakan LaTeX. "
                    + "Jangan gunakan markdown. "
                    + "Jangan gunakan format bold atau teks tebal. "
                    + "Jangan gunakan bullet, strip, atau daftar berpoin. "
                    + "Gunakan teks biasa saja.";

    private static final String PREF_FILE = "app_settings";
    private static final String KEY_GEMINI_API_KEY = "gemini_api_key";
    private static final String KEY_AI_PROMPT = "ai_prompt";
    private static final String KEY_AUTO_USERNAME = "auto_username";
    private static final String KEY_AUTO_PASSWORD = "auto_password";
    private static final String KEY_MAIN_SETTINGS_ENTRY_HIDDEN = "main_settings_entry_hidden";
    private static final String KEY_DEBUG_MODE = "debug_mode";
    private static final String KEY_OFFLINE_MODE = "offline_mode";
    private static final String KEY_OFFLINE_SIMULATION_CONFIG = "offline_simulation_config";
    private static final String KEY_SELF_JSON_MODE = "self_json_mode";

    private AppSettings() {
    }

    static String getLocalGeminiApiKey(Context context) {
        return getPrefs(context).getString(KEY_GEMINI_API_KEY, "").trim();
    }

    static String getAiPrompt(Context context) {
        String value = getPrefs(context).getString(KEY_AI_PROMPT, DEFAULT_AI_PROMPT);
        if (value == null || value.trim().isEmpty()) {
            return DEFAULT_AI_PROMPT;
        }
        return value.trim();
    }

    static String getAutoUsername(Context context) {
        return getPrefs(context).getString(KEY_AUTO_USERNAME, "").trim();
    }

    static String getAutoPassword(Context context) {
        return getPrefs(context).getString(KEY_AUTO_PASSWORD, "");
    }

    static boolean isDebugMode(Context context) {
        return getPrefs(context).getBoolean(KEY_DEBUG_MODE, false);
    }

    static boolean isOfflineMode(Context context) {
        return getPrefs(context).getBoolean(KEY_OFFLINE_MODE, false);
    }

    static String getOfflineSimulationConfig(Context context) {
        String json = getPrefs(context).getString(KEY_OFFLINE_SIMULATION_CONFIG, "");
        return OfflineSimulationConfig.fromJson(json).toJsonString();
    }

    static OfflineSimulationConfig getOfflineSimulationConfigObject(Context context) {
        String json = getPrefs(context).getString(KEY_OFFLINE_SIMULATION_CONFIG, "");
        return OfflineSimulationConfig.fromJsonForEditor(json);
    }

    static void saveOfflineSimulationConfig(Context context, OfflineSimulationConfig config) {
        getPrefs(context).edit()
                .putString(KEY_OFFLINE_SIMULATION_CONFIG, config == null ? OfflineSimulationConfig.createDefault().toJsonStringForEditor() : config.toJsonStringForEditor())
                .apply();
    }

    static void saveOfflineSimulationConfig(Context context, String json) {
        getPrefs(context).edit()
                .putString(KEY_OFFLINE_SIMULATION_CONFIG, OfflineSimulationConfig.fromJsonForEditor(json).toJsonStringForEditor())
                .apply();
    }

    static void resetOfflineSimulationConfig(Context context) {
        saveOfflineSimulationConfig(context, OfflineSimulationConfig.createDefault());
    }

    static boolean isMainSettingsEntryHidden(Context context) {
        return getPrefs(context).getBoolean(KEY_MAIN_SETTINGS_ENTRY_HIDDEN, false);
    }

    static boolean isSelfJsonMode(Context context) {
        return getPrefs(context).getBoolean(KEY_SELF_JSON_MODE, false);
    }

    static void setSelfJsonMode(Context context, boolean enabled) {
        getPrefs(context).edit()
                .putBoolean(KEY_SELF_JSON_MODE, enabled)
                .apply();
    }

    static void hideMainSettingsEntry(Context context) {
        getPrefs(context).edit()
                .putBoolean(KEY_MAIN_SETTINGS_ENTRY_HIDDEN, true)
                .apply();
    }

    static void save(Context context, String apiKey, String aiPrompt, String autoUsername, String autoPassword, boolean debugMode, boolean offlineMode) {
        getPrefs(context).edit()
                .putString(KEY_GEMINI_API_KEY, apiKey == null ? "" : apiKey.trim())
                .putString(KEY_AI_PROMPT, TextUtils.isEmpty(aiPrompt) ? DEFAULT_AI_PROMPT : aiPrompt.trim())
                .putString(KEY_AUTO_USERNAME, autoUsername == null ? "" : autoUsername.trim())
                .putString(KEY_AUTO_PASSWORD, autoPassword == null ? "" : autoPassword)
                .putBoolean(KEY_DEBUG_MODE, debugMode)
                .putBoolean(KEY_OFFLINE_MODE, offlineMode)
                .apply();
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }
}
