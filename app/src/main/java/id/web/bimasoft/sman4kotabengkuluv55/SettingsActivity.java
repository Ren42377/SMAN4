package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

public final class SettingsActivity extends AppCompatActivity {
    static final String ACTION_REFRESH_SETTINGS = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_REFRESH_SETTINGS";

    private EditText geminiKeyEditText;
    private EditText autoUsernameEditText;
    private EditText autoPasswordEditText;
    private EditText promptEditText;
    private Switch debugModeSwitch;
    private View offlineModeSwitchTrack;
    private View offlineModeSwitchThumb;
    private boolean offlineModeEnabled;
    private int offlineSwitchAccent;
    private int offlineSwitchStroke;
    private int offlineSwitchSurface;
    private int offlineSwitchOffTrack;
    private int offlineSwitchOffThumb;

    private View selfJsonModeSwitchTrack;
    private View selfJsonModeSwitchThumb;
    private boolean selfJsonModeEnabled;
    private int selfJsonSwitchAccent;
    private int selfJsonSwitchStroke;
    private int selfJsonSwitchSurface;
    private int selfJsonSwitchOffTrack;
    private int selfJsonSwitchOffThumb;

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
        debugModeSwitch = findViewById(R.id.settingsDebugModeSwitch);
        offlineModeSwitchTrack = findViewById(R.id.settingsOfflineModeSwitchTrack);
        offlineModeSwitchThumb = findViewById(R.id.settingsOfflineModeSwitchThumb);
        selfJsonModeSwitchTrack = findViewById(R.id.settingsSelfJsonModeSwitchTrack);
        selfJsonModeSwitchThumb = findViewById(R.id.settingsSelfJsonModeSwitchThumb);
        findViewById(R.id.settingsBackBtn).setOnClickListener(v -> finish());
        findViewById(R.id.settingsOfflineSimulationOpenButton).setOnClickListener(v ->
                startActivity(new Intent(this, OfflineSimulationActivity.class))
        );
        offlineModeSwitchTrack.setOnClickListener(v -> toggleOfflineMode());
        selfJsonModeSwitchTrack.setOnClickListener(v -> toggleSelfJsonMode());
        applyAdaptiveTheme();

        geminiKeyEditText.setText(AppSettings.getLocalGeminiApiKey(this));
        autoUsernameEditText.setText(AppSettings.getAutoUsername(this));
        autoPasswordEditText.setText(AppSettings.getAutoPassword(this));
        promptEditText.setText(AppSettings.getAiPrompt(this));
        debugModeSwitch.setChecked(AppSettings.isDebugMode(this));
        offlineModeEnabled = AppSettings.isOfflineMode(this);
        selfJsonModeEnabled = AppSettings.isSelfJsonMode(this);
        updateOfflineSwitch(false);
        updateSelfJsonSwitch(false);

        View settingsRoot = findViewById(R.id.settingsRoot);
        settingsRoot.setOnClickListener(v -> clearCurrentFocusAndSave());
        findViewById(R.id.settingsScrollView).setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN && shouldClearFocus(event)) {
                clearCurrentFocusAndSave();
            }
            return false;
        });
        setupAutoSaveOnFocusLoss(geminiKeyEditText);
        setupAutoSaveOnFocusLoss(autoUsernameEditText);
        setupAutoSaveOnFocusLoss(autoPasswordEditText);
        setupAutoSaveOnFocusLoss(promptEditText);
    }

    private void applyAdaptiveTheme() {
        boolean night = isNightMode();
        int bg = night ? Color.parseColor("#FF131313") : Color.parseColor("#FFF5F5F5");
        int card = night ? Color.parseColor("#FF1C1B1B") : Color.WHITE;
        int inputBg = night ? Color.parseColor("#FF1C1B1B") : Color.WHITE;
        int stroke = night ? Color.parseColor("#FF484551") : Color.parseColor("#FFD0D0D0");
        int primary = night ? Color.parseColor("#FFE5E2E1") : Color.parseColor("#DD000000");
        int secondary = night ? Color.parseColor("#FFC9C4D3") : Color.parseColor("#99000000");
        int hint = night ? Color.parseColor("#99C9C4D3") : Color.parseColor("#66000000");
        int accent = night ? Color.parseColor("#FFC9BFFF") : Color.parseColor("#FF6200EE");
        int iconBg = night ? Color.parseColor("#FF2B2634") : Color.parseColor("#1A6200EE");

        View content = findViewById(android.R.id.content);
        View root = findViewById(R.id.settingsRoot);
        if (content != null) content.setBackgroundColor(bg);
        if (root != null) {
            root.setBackgroundColor(bg);
            applyTextAndIconColors(root, primary, secondary, accent);
        }

        styleEditText(geminiKeyEditText, inputBg, stroke, primary, hint);
        styleEditText(autoUsernameEditText, inputBg, stroke, primary, hint);
        styleEditText(autoPasswordEditText, inputBg, stroke, primary, hint);
        promptEditText.setTextColor(primary);
        promptEditText.setHintTextColor(hint);
        if (debugModeSwitch != null) {
            debugModeSwitch.setTextColor(primary);
        }
        styleOfflineSwitch(accent, stroke, card, night);
        styleSelfJsonSwitch(accent, stroke, card, night);
        TextView offlineTitle = findViewById(R.id.settingsOfflineSimulationTitle);
        if (offlineTitle != null) {
            offlineTitle.setTextColor(primary);
        }
        View offlineRow = findViewById(R.id.settingsOfflineSimulationRow);
        if (offlineRow != null) {
            offlineRow.setBackground(makeRoundRect(card, stroke, dp(18), dp(1)));
        }

        View selfJsonRow = findViewById(R.id.settingsSelfJsonModeRow);
        if (selfJsonRow != null) {
            selfJsonRow.setBackground(makeRoundRect(card, stroke, dp(18), dp(1)));
        }

        View promptCard = (View) promptEditText.getParent();
        if (promptCard != null) {
            promptCard.setBackground(makeRoundRect(card, stroke, dp(18), dp(1)));
            if (promptCard instanceof ViewGroup) {
                tintPromptIcon((ViewGroup) promptCard, accent, iconBg, stroke);
            }
        }

        View back = findViewById(R.id.settingsBackBtn);
        if (back instanceof ImageButton) {
            ((ImageButton) back).setColorFilter(accent);
        }
    }

    private void applyTextAndIconColors(View view, int primary, int secondary, int accent) {
        if (view instanceof EditText) {
            return;
        }
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(secondary);
        }
        if (view instanceof ImageView) {
            ((ImageView) view).setColorFilter(accent);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyTextAndIconColors(group.getChildAt(i), primary, secondary, accent);
            }
        }
    }

    private void tintPromptIcon(ViewGroup group, int accent, int iconBg, int stroke) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ImageView) {
                ((ImageView) child).setColorFilter(accent);
            }
            if (child instanceof ViewGroup) {
                ViewGroup childGroup = (ViewGroup) child;
                if (containsImageView(childGroup)) {
                    childGroup.setBackground(makeRoundRect(iconBg, stroke, dp(20), dp(1)));
                }
                tintPromptIcon(childGroup, accent, iconBg, stroke);
            }
        }
    }

    private void styleOfflineSwitch(int accent, int stroke, int surface, boolean night) {
        offlineSwitchAccent = accent;
        offlineSwitchStroke = stroke;
        offlineSwitchSurface = surface;
        offlineSwitchOffTrack = night ? Color.parseColor("#FF3A3842") : Color.parseColor("#FFE3E0E8");
        offlineSwitchOffThumb = night ? Color.parseColor("#FFE5E2E1") : Color.WHITE;
        updateOfflineSwitch(false);
    }

    private void toggleOfflineMode() {
        offlineModeEnabled = !offlineModeEnabled;
        updateOfflineSwitch(true);
        saveSettings();
    }

    private void toggleSelfJsonMode() {
        selfJsonModeEnabled = !selfJsonModeEnabled;
        updateSelfJsonSwitch(true);
        AppSettings.setSelfJsonMode(this, selfJsonModeEnabled);
        saveSettings();
    }

    private void updateSelfJsonSwitch(boolean animate) {
        if (selfJsonModeSwitchTrack == null || selfJsonModeSwitchThumb == null) {
            return;
        }
        int trackFill = selfJsonModeEnabled ? selfJsonSwitchAccent : selfJsonSwitchOffTrack;
        int thumbFill = selfJsonModeEnabled ? Color.WHITE : selfJsonSwitchOffThumb;
        selfJsonModeSwitchTrack.setBackground(makeRoundRect(trackFill, selfJsonSwitchStroke, dp(17), dp(1)));
        selfJsonModeSwitchThumb.setBackground(makeRoundRect(thumbFill, Color.TRANSPARENT, dp(14), 0));

        float target = selfJsonModeEnabled ? dp(24) : 0;
        if (animate) {
            selfJsonModeSwitchThumb.animate().translationX(target).setDuration(160).start();
        } else {
            selfJsonModeSwitchThumb.setTranslationX(target);
        }
    }

    private void styleSelfJsonSwitch(int accent, int stroke, int surface, boolean night) {
        selfJsonSwitchAccent = accent;
        selfJsonSwitchStroke = stroke;
        selfJsonSwitchSurface = surface;
        selfJsonSwitchOffTrack = night ? Color.parseColor("#FF3A3842") : Color.parseColor("#FFE3E0E8");
        selfJsonSwitchOffThumb = night ? Color.parseColor("#FFE5E2E1") : Color.WHITE;
        updateSelfJsonSwitch(false);
    }

    private void updateOfflineSwitch(boolean animate) {
        if (offlineModeSwitchTrack == null || offlineModeSwitchThumb == null) {
            return;
        }
        int trackFill = offlineModeEnabled ? offlineSwitchAccent : offlineSwitchOffTrack;
        int thumbFill = offlineModeEnabled ? Color.WHITE : offlineSwitchOffThumb;
        offlineModeSwitchTrack.setBackground(makeRoundRect(trackFill, offlineSwitchStroke, dp(17), dp(1)));
        offlineModeSwitchThumb.setBackground(makeRoundRect(thumbFill, Color.TRANSPARENT, dp(14), 0));

        float target = offlineModeEnabled ? dp(24) : 0;
        if (animate) {
            offlineModeSwitchThumb.animate().translationX(target).setDuration(160).start();
        } else {
            offlineModeSwitchThumb.setTranslationX(target);
        }
    }

    private boolean containsImageView(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            if (group.getChildAt(i) instanceof ImageView) {
                return true;
            }
        }
        return false;
    }

    private void styleEditText(EditText editText, int fill, int stroke, int text, int hint) {
        editText.setTextColor(text);
        editText.setHintTextColor(hint);
        editText.setBackground(makeRoundRect(fill, stroke, dp(14), dp(1)));
    }

    private boolean isNightMode() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private GradientDrawable makeRoundRect(int fill, int stroke, int radius, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, stroke);
        }
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onPause() {
        saveSettingsIfNeeded();
        super.onPause();
    }

    @Override
    public void finish() {
        saveSettings();
        super.finish();
    }

    private void setupAutoSaveOnFocusLoss(EditText editText) {
        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                saveSettings();
            }
        });
    }

    private void clearCurrentFocusAndSave() {
        View focused = getCurrentFocus();
        if (focused != null) {
            focused.clearFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
            }
        }
        saveSettings();
    }

    private boolean shouldClearFocus(MotionEvent event) {
        View focused = getCurrentFocus();
        if (!(focused instanceof EditText)) {
            return false;
        }

        Rect bounds = new Rect();
        focused.getGlobalVisibleRect(bounds);
        int[] location = new int[2];
        findViewById(R.id.settingsScrollView).getLocationOnScreen(location);
        int rawX = location[0] + (int) event.getX();
        int rawY = location[1] + (int) event.getY();
        return !bounds.contains(rawX, rawY);
    }

    private void saveSettingsIfNeeded() {
        saveSettings();
    }

    private void saveSettings() {
        AppSettings.save(
                this,
                geminiKeyEditText.getText().toString(),
                promptEditText.getText().toString(),
                autoUsernameEditText.getText().toString(),
                autoPasswordEditText.getText().toString(),
                debugModeSwitch.isChecked(),
                offlineModeEnabled
        );
        GeminiConfigProvider.clearCache();

        Intent refreshIntent = new Intent(ACTION_REFRESH_SETTINGS);
        refreshIntent.setPackage(getPackageName());
        sendBroadcast(refreshIntent);
    }
}
