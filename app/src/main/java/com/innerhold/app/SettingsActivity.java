package com.innerhold.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

public final class SettingsActivity extends AppCompatActivity {
    static final String ACTION_REFRESH_SETTINGS = "com.innerhold.app.ACTION_REFRESH_SETTINGS";

    private EditText geminiKeyEditText;
    private EditText autoUsernameEditText;
    private EditText autoPasswordEditText;
    private EditText promptEditText;
    private boolean settingsSaved;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }

        geminiKeyEditText = findViewById(R.id.settingsGeminiKeyEditText);
        autoUsernameEditText = findViewById(R.id.settingsAutoUsernameEditText);
        autoPasswordEditText = findViewById(R.id.settingsAutoPasswordEditText);
        promptEditText = findViewById(R.id.settingsPromptEditText);
        findViewById(R.id.settingsBackBtn).setOnClickListener(v -> finish());

        geminiKeyEditText.setText(AppSettings.getLocalGeminiApiKey(this));
        autoUsernameEditText.setText(AppSettings.getAutoUsername(this));
        autoPasswordEditText.setText(AppSettings.getAutoPassword(this));
        promptEditText.setText(AppSettings.getAiPrompt(this));
    }

    @Override
    protected void onPause() {
        saveSettingsIfNeeded();
        super.onPause();
    }

    @Override
    public void finish() {
        saveSettingsIfNeeded();
        super.finish();
    }

    private void saveSettingsIfNeeded() {
        if (settingsSaved) return;
        settingsSaved = true;

        AppSettings.save(
                this,
                geminiKeyEditText.getText().toString(),
                promptEditText.getText().toString(),
                autoUsernameEditText.getText().toString(),
                autoPasswordEditText.getText().toString()
        );
        GeminiConfigProvider.clearCache();

        Intent refreshIntent = new Intent(ACTION_REFRESH_SETTINGS);
        refreshIntent.setPackage(getPackageName());
        sendBroadcast(refreshIntent);
    }
}
