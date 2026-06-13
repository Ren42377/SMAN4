package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.res.Configuration;
import android.content.pm.PackageInfo;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public final class OfflineSimulationActivity extends AppCompatActivity {
    private static final String PREF_TUTORIAL = "offline_tutorial";
    private static final String KEY_OFFLINE_TUTORIAL_SHOWN = "offline_tutorial_v1_shown";

    private EditText usernameEditText;
    private EditText fullNameEditText;
    private EditText subjectCodeEditText;
    private EditText examTitleEditText;
    private EditText subtestEditText;
    private EditText testDateEditText;
    private EditText testTimeEditText;
    private View useTokenSwitchTrack;
    private View useTokenSwitchThumb;
    private EditText sessionTokenEditText;
    private EditText durationEditText;
    private EditText questionCountEditText;
    private TextView questionCountErrorTextView;
    private TextView questionPositionTextView;
    private Button prevQuestionButton;
    private Button nextQuestionButton;
    private Button templateButton;
    private LinearLayout questionsContainer;
    private OfflineSimulationConfig config;
    private final ArrayList<QuestionForm> questionForms = new ArrayList<>();
    private boolean syncingQuestionCount;
    private boolean bindingConfig;
    private boolean useTokenEnabled;
    private boolean templateLoading;
    private int currentQuestionIndex;
    private int inputBg;
    private int stroke;
    private int primary;
    private int hint;
    private int card;
    private int tokenSwitchAccent;
    private int tokenSwitchStroke;
    private int tokenSwitchOffTrack;
    private int tokenSwitchOffThumb;
    private final TutorialHighlightView[] tutorialOverlayHolder = new TutorialHighlightView[1];

    private static final class QuestionForm {
        TextView titleTextView;
        EditText questionEditText;
        final ArrayList<EditText> optionEditTexts = new ArrayList<>();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offline_simulation);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }

        usernameEditText = findViewById(R.id.offlineUsernameEditText);
        fullNameEditText = findViewById(R.id.offlineFullNameEditText);
        subjectCodeEditText = findViewById(R.id.offlineSubjectCodeEditText);
        examTitleEditText = findViewById(R.id.offlineExamTitleEditText);
        subtestEditText = findViewById(R.id.offlineSubtestEditText);
        testDateEditText = findViewById(R.id.offlineTestDateEditText);
        testTimeEditText = findViewById(R.id.offlineTestTimeEditText);
        useTokenSwitchTrack = findViewById(R.id.offlineUseTokenSwitchTrack);
        useTokenSwitchThumb = findViewById(R.id.offlineUseTokenSwitchThumb);
        sessionTokenEditText = findViewById(R.id.offlineSessionTokenEditText);
        durationEditText = findViewById(R.id.offlineDurationEditText);
        questionCountEditText = findViewById(R.id.offlineQuestionCountEditText);
        questionCountErrorTextView = findViewById(R.id.offlineQuestionCountErrorTextView);
        questionPositionTextView = findViewById(R.id.offlineQuestionPositionTextView);
        prevQuestionButton = findViewById(R.id.offlinePrevQuestionButton);
        nextQuestionButton = findViewById(R.id.offlineNextQuestionButton);
        templateButton = findViewById(R.id.offlineTemplateButton);
        questionsContainer = findViewById(R.id.offlineQuestionsContainer);

        findViewById(R.id.offlineSettingsBackBtn).setOnClickListener(v -> finish());
        findViewById(R.id.offlineTutorialBtn).setOnClickListener(v -> showOfflineTutorial());
        templateButton.setOnClickListener(v -> loadTemplateList());
        prevQuestionButton.setOnClickListener(v -> switchQuestion(currentQuestionIndex - 1));
        nextQuestionButton.setOnClickListener(v -> switchQuestion(currentQuestionIndex + 1));
        useTokenSwitchTrack.setOnClickListener(v -> toggleUseTokenSwitch());

        setupRootFocusClear();
        applyAdaptiveTheme();
        config = AppSettings.getOfflineSimulationConfigObject(this);
        bindConfigToFields();
        setupQuestionCountWatcher();
        findViewById(R.id.offlineSettingsRoot).postDelayed(this::showOfflineTutorialIfNeeded, 420);
    }

    private void setupRootFocusClear() {
        View root = findViewById(R.id.offlineSettingsRoot);
        root.setOnClickListener(v -> clearCurrentFocus());
        ScrollView scrollView = findViewById(R.id.offlineSettingsScrollView);
        scrollView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                clearCurrentFocus();
            }
            return false;
        });
    }

    private void applyAdaptiveTheme() {
        boolean night = isNightMode();
        int bg = night ? Color.parseColor("#FF131313") : Color.parseColor("#FFF5F5F5");
        card = night ? Color.parseColor("#FF1C1B1B") : Color.WHITE;
        inputBg = night ? Color.parseColor("#FF1C1B1B") : Color.WHITE;
        stroke = night ? Color.parseColor("#FF484551") : Color.parseColor("#FFD0D0D0");
        primary = night ? Color.parseColor("#FFE5E2E1") : Color.parseColor("#DD000000");
        hint = night ? Color.parseColor("#99C9C4D3") : Color.parseColor("#66000000");
        int accent = night ? Color.parseColor("#FFC9BFFF") : Color.parseColor("#FF6200EE");

        View content = findViewById(android.R.id.content);
        View root = findViewById(R.id.offlineSettingsRoot);
        if (content != null) content.setBackgroundColor(bg);
        if (root != null) root.setBackgroundColor(bg);

        styleEditText(usernameEditText, 80);
        styleEditText(fullNameEditText, 80);
        styleEditText(subjectCodeEditText, 120);
        styleEditText(examTitleEditText, 80);
        styleEditText(subtestEditText, 120);
        styleEditText(testDateEditText, 20);
        styleEditText(testTimeEditText, 20);
        styleEditText(sessionTokenEditText, 160);
        styleEditText(durationEditText, 3);
        styleEditText(questionCountEditText, 3);

        View back = findViewById(R.id.offlineSettingsBackBtn);
        if (back instanceof ImageButton) {
            ((ImageButton) back).setColorFilter(accent);
        }
        View tutorial = findViewById(R.id.offlineTutorialBtn);
        if (tutorial instanceof ImageButton) {
            ((ImageButton) tutorial).setColorFilter(accent);
        }
        applyTextColors(root);
        if (questionCountErrorTextView != null) {
            questionCountErrorTextView.setTextColor(night ? Color.parseColor("#FFFF8A80") : Color.parseColor("#FFD32F2F"));
        }
        prevQuestionButton.setTextColor(primary);
        nextQuestionButton.setTextColor(primary);
        templateButton.setTextColor(primary);
        templateButton.setBackground(makeRoundRect(card, stroke, dp(12), dp(1)));
        styleUseTokenSwitch(accent, stroke, night);
        View tokenRow = findViewById(R.id.offlineTokenRow);
        if (tokenRow != null) {
            tokenRow.setBackground(makeRoundRect(inputBg, stroke, dp(12), dp(1)));
        }
        updateTokenInputState();
    }

    private void showOfflineTutorialIfNeeded() {
        SharedPreferences prefs = getSharedPreferences(PREF_TUTORIAL, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_OFFLINE_TUTORIAL_SHOWN, false)) {
            return;
        }
        if (!isFreshInstall()) {
            prefs.edit().putBoolean(KEY_OFFLINE_TUTORIAL_SHOWN, true).apply();
            return;
        }
        prefs.edit().putBoolean(KEY_OFFLINE_TUTORIAL_SHOWN, true).apply();
        showOfflineTutorial();
    }

    private void showOfflineTutorial() {
        View root = findViewById(R.id.offlineSettingsRoot);
        if (root == null) return;
        root.post(() -> showHighlightTutorial(
                buildTutorialStep(templateButton, true, "Template", "Pilih mapel dari server lalu soal akan masuk otomatis", "Ketuk popup untuk lanjut"),
                buildTutorialStep(findViewById(R.id.offlineTokenRow), true, "Token Sesi", "Aktifkan agar halaman konfirmasi meminta token sebelum mulai ujian", "Ketuk popup untuk lanjut"),
                buildTutorialStep(durationEditText, true, "Durasi", "Isi durasi menit agar timer di halaman ujian lokal berjalan", "Ketuk popup untuk lanjut"),
                buildTutorialStep(questionCountEditText, true, "Jumlah Soal", "Atur banyak soal yang ingin diedit dalam simulasi offline", "Ketuk popup untuk selesai")
        ));
    }

    private void applyTextColors(View view) {
        if (view instanceof EditText) {
            return;
        }
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(primary);
        }
        if (view instanceof LinearLayout) {
            LinearLayout group = (LinearLayout) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyTextColors(group.getChildAt(i));
            }
        }
    }

    private void bindConfigToFields() {
        bindingConfig = true;
        config.normalizeForEditor();
        usernameEditText.setText(config.username);
        fullNameEditText.setText(config.fullName);
        subjectCodeEditText.setText(config.subjectCode);
        examTitleEditText.setText(config.examTitle);
        subtestEditText.setText(config.subtest);
        testDateEditText.setText(config.testDate);
        testTimeEditText.setText(config.testTime);
        useTokenEnabled = config.useToken;
        updateUseTokenSwitch(false);
        sessionTokenEditText.setText(config.sessionToken);
        updateTokenInputState();
        durationEditText.setText(String.valueOf(config.durationMinutes));
        setQuestionCountText(config.questions.size());
        bindingConfig = false;
        currentQuestionIndex = 0;
        renderCurrentQuestion();
    }

    private void renderCurrentQuestion() {
        config.normalizeForEditor();
        if (currentQuestionIndex >= config.questions.size()) {
            currentQuestionIndex = config.questions.size() - 1;
        }
        if (currentQuestionIndex < 0) {
            currentQuestionIndex = 0;
        }
        questionsContainer.removeAllViews();
        questionForms.clear();
        addQuestionForm(currentQuestionIndex, config.questions.get(currentQuestionIndex));
        setQuestionCountText(config.questions.size());
        updateQuestionNavigator();
    }

    private void switchQuestion(int targetIndex) {
        if (targetIndex < 0 || targetIndex >= config.questions.size()) return;
        if (!collectFieldsIntoConfig(false)) return;
        currentQuestionIndex = targetIndex;
        renderCurrentQuestion();
        AppSettings.saveOfflineSimulationConfig(this, config);
    }

    private void updateQuestionNavigator() {
        int total = config.questions.size();
        questionPositionTextView.setText("Soal " + (currentQuestionIndex + 1) + " / " + total);
        prevQuestionButton.setEnabled(currentQuestionIndex > 0);
        nextQuestionButton.setEnabled(currentQuestionIndex < total - 1);
    }

    private void addQuestionForm(int index, OfflineSimulationConfig.Question question) {
        LinearLayout cardView = new LinearLayout(this);
        cardView.setOrientation(LinearLayout.VERTICAL);
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));
        cardView.setBackground(makeRoundRect(card, stroke, dp(12), dp(1)));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, dp(14));
        questionsContainer.addView(cardView, cardParams);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        cardView.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(this);
        title.setText(getString(R.string.offline_question_label, index + 1));
        title.setTextColor(primary);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(16);
        header.addView(title, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1
        ));

        ImageButton deleteButton = new ImageButton(this);
        deleteButton.setImageResource(R.drawable.ic_delete);
        deleteButton.setColorFilter(Color.parseColor("#FFD32F2F"));
        deleteButton.setBackground(makeRoundRect(inputBg, stroke, dp(10), dp(1)));
        deleteButton.setContentDescription(getString(R.string.offline_delete_question));
        deleteButton.setPadding(dp(9), dp(9), dp(9), dp(9));
        deleteButton.setOnClickListener(v -> deleteQuestion(index));
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        deleteParams.setMargins(dp(10), 0, 0, 0);
        header.addView(deleteButton, deleteParams);

        QuestionForm form = new QuestionForm();
        form.titleTextView = title;
        EditText questionEditText = createEditText(getString(R.string.offline_question_hint), 20000, 3);
        questionEditText.setText(question.text);
        LinearLayout.LayoutParams questionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        questionParams.setMargins(0, dp(10), 0, 0);
        cardView.addView(questionEditText, questionParams);
        form.questionEditText = questionEditText;

        for (int i = 0; i < 5; i++) {
            String label = String.valueOf((char) ('A' + i));
            EditText optionEditText = createEditText(getString(R.string.offline_option_hint, label), 5000, 1);
            optionEditText.setText(question.options.get(i));
            LinearLayout.LayoutParams optionParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(50)
            );
            optionParams.setMargins(0, dp(8), 0, 0);
            cardView.addView(optionEditText, optionParams);
            form.optionEditTexts.add(optionEditText);
        }
        questionForms.add(form);
    }

    private EditText createEditText(String hintText, int maxLength, int minLines) {
        EditText editText = new EditText(this);
        editText.setHint(hintText);
        editText.setTextSize(15);
        editText.setSingleLine(false);
        editText.setMinLines(minLines);
        editText.setPadding(dp(14), 0, dp(14), 0);
        editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        styleEditText(editText, maxLength);
        return editText;
    }

    private void styleEditText(EditText editText, int maxLength) {
        editText.setTextColor(primary);
        editText.setHintTextColor(hint);
        editText.setBackground(makeRoundRect(inputBg, stroke, dp(12), dp(1)));
        editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
    }

    private void setupQuestionCountWatcher() {
        questionCountEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!syncingQuestionCount) {
                    handleQuestionCountInput(s.toString());
                }
            }
        });
    }

    private void handleQuestionCountInput(String value) {
        String raw = value == null ? "" : value.trim();
        if (raw.isEmpty()) {
            setQuestionCountError("");
            return;
        }

        int target = parseInt(raw, -1);
        if (target < OfflineSimulationConfig.MIN_QUESTIONS) {
            setQuestionCountError(getString(R.string.offline_count_min_error));
            return;
        }
        if (target > OfflineSimulationConfig.MAX_QUESTIONS) {
            setQuestionCountError(getString(R.string.offline_count_max_error));
            return;
        }

        setQuestionCountError("");
        collectFieldsIntoConfig(false);
        if (target != config.questions.size()) {
            resizeQuestions(target);
        }
        AppSettings.saveOfflineSimulationConfig(this, config);
    }

    private void setQuestionCountText(int count) {
        String nextValue = String.valueOf(count);
        if (nextValue.equals(questionCountEditText.getText().toString())) {
            return;
        }
        syncingQuestionCount = true;
        questionCountEditText.setText(nextValue);
        questionCountEditText.setSelection(questionCountEditText.getText().length());
        syncingQuestionCount = false;
    }

    private void setQuestionCountError(String message) {
        if (questionCountErrorTextView == null) return;
        questionCountErrorTextView.setText(message);
        questionCountErrorTextView.setVisibility(message == null || message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void deleteQuestion(int index) {
        if (!collectFieldsIntoConfig()) return;
        if (config.questions.size() <= OfflineSimulationConfig.MIN_QUESTIONS) {
            Toast.makeText(this, R.string.offline_count_range, Toast.LENGTH_SHORT).show();
            return;
        }
        if (index >= 0 && index < config.questions.size()) {
            config.questions.remove(index);
            if (currentQuestionIndex >= config.questions.size()) {
                currentQuestionIndex = config.questions.size() - 1;
            }
            renderCurrentQuestion();
            saveSettings();
        }
    }

    private void resizeQuestions(int target) {
        collectFieldsIntoConfig(false);
        while (config.questions.size() > target) {
            config.questions.remove(config.questions.size() - 1);
        }
        while (config.questions.size() < target) {
            config.questions.add(OfflineSimulationConfig.defaultQuestion(config.questions.size() + 1));
        }
        if (currentQuestionIndex >= config.questions.size()) {
            currentQuestionIndex = config.questions.size() - 1;
        }
        setQuestionCountText(config.questions.size());
        renderCurrentQuestion();
    }

    private void loadTemplateList() {
        if (templateLoading) return;
        clearCurrentFocus();
        collectFieldsIntoConfig(false);
        setTemplateLoading(true, getString(R.string.offline_template_loading));
        OfflineTemplateProvider.fetchTemplates(new OfflineTemplateProvider.Callback() {
            @Override
            public void onSuccess(List<OfflineTemplateProvider.Template> templates) {
                setTemplateLoading(false, null);
                if (templates.isEmpty()) {
                    Toast.makeText(OfflineSimulationActivity.this, R.string.offline_template_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                showTemplateDialog(templates);
            }

            @Override
            public void onFailure(String errorType) {
                setTemplateLoading(false, null);
                Toast.makeText(OfflineSimulationActivity.this, R.string.offline_template_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showTemplateDialog(List<OfflineTemplateProvider.Template> templates) {
        String[] names = new String[templates.size()];
        for (int i = 0; i < templates.size(); i++) {
            names[i] = templates.get(i).subjectName;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.offline_template)
                .setItems(names, (dialog, which) -> importTemplate(templates.get(which)))
                .setNegativeButton(R.string.offline_cancel, null)
                .show();
    }

    private void importTemplate(OfflineTemplateProvider.Template template) {
        if (templateLoading) return;
        collectFieldsIntoConfig(false);
        setTemplateLoading(true, getString(R.string.offline_template_importing));
        OfflineTemplateImporter.importTemplate(template, config, new OfflineTemplateImporter.Callback() {
            @Override
            public void onSuccess(OfflineTemplateImporter.ImportResult result) {
                config = result.config;
                currentQuestionIndex = 0;
                bindConfigToFields();
                AppSettings.saveOfflineSimulationConfig(OfflineSimulationActivity.this, config);
                setTemplateLoading(false, null);
                Toast.makeText(OfflineSimulationActivity.this, R.string.offline_template_import_success, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String errorType) {
                setTemplateLoading(false, null);
                Toast.makeText(OfflineSimulationActivity.this, R.string.offline_template_import_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setTemplateLoading(boolean loading, String text) {
        templateLoading = loading;
        if (templateButton == null) return;
        templateButton.setEnabled(!loading);
        templateButton.setText(loading && text != null ? text : getString(R.string.offline_template));
    }

    private boolean collectFieldsIntoConfig() {
        return collectFieldsIntoConfig(true);
    }

    private boolean collectFieldsIntoConfig(boolean showErrors) {
        if (config == null) {
            config = OfflineSimulationConfig.createDefault();
        }
        config.username = usernameEditText.getText().toString();
        config.fullName = fullNameEditText.getText().toString();
        config.subject = "";
        config.subjectCode = subjectCodeEditText.getText().toString();
        config.examTitle = examTitleEditText.getText().toString();
        config.subtest = subtestEditText.getText().toString();
        config.testDate = testDateEditText.getText().toString();
        config.testTime = testTimeEditText.getText().toString();
        config.status = "AKTIF";
        config.useToken = useTokenEnabled;
        config.sessionToken = sessionTokenEditText.getText().toString();
        config.durationMinutes = parseInt(durationEditText.getText().toString(), 0);

        if (!questionForms.isEmpty() && currentQuestionIndex >= 0 && currentQuestionIndex < config.questions.size()) {
            QuestionForm form = questionForms.get(0);
            String questionText = form.questionEditText.getText().toString().trim();
            ArrayList<String> options = new ArrayList<>();
            for (EditText optionEditText : form.optionEditTexts) {
                options.add(optionEditText.getText().toString().trim());
            }
            config.questions.set(currentQuestionIndex, new OfflineSimulationConfig.Question(questionText, options));
        }
        config.normalizeForEditor();
        return true;
    }

    private boolean saveSettings() {
        if (!collectFieldsIntoConfig()) {
            return false;
        }
        AppSettings.saveOfflineSimulationConfig(this, config);
        return true;
    }

    @Override
    protected void onPause() {
        saveSettings();
        super.onPause();
    }

    @Override
    public void finish() {
        if (saveSettings()) {
            super.finish();
        }
    }

    private void clearCurrentFocus() {
        View focused = getCurrentFocus();
        if (focused == null) return;
        focused.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
    }

    private void updateTokenInputState() {
        if (sessionTokenEditText == null) return;
        boolean enabled = useTokenEnabled;
        sessionTokenEditText.setEnabled(enabled);
        sessionTokenEditText.setAlpha(enabled ? 1f : 0.55f);
    }

    private void toggleUseTokenSwitch() {
        useTokenEnabled = !useTokenEnabled;
        updateUseTokenSwitch(true);
        if (!bindingConfig) {
            saveSettings();
        }
    }

    private void styleUseTokenSwitch(int accent, int strokeColor, boolean night) {
        tokenSwitchAccent = accent;
        tokenSwitchStroke = strokeColor;
        tokenSwitchOffTrack = night ? Color.parseColor("#FF3A3842") : Color.parseColor("#FFE3E0E8");
        tokenSwitchOffThumb = night ? Color.parseColor("#FFE5E2E1") : Color.WHITE;
        updateUseTokenSwitch(false);
    }

    private void updateUseTokenSwitch(boolean animate) {
        if (useTokenSwitchTrack == null || useTokenSwitchThumb == null) return;
        int trackFill = useTokenEnabled ? tokenSwitchAccent : tokenSwitchOffTrack;
        int thumbFill = useTokenEnabled ? Color.WHITE : tokenSwitchOffThumb;
        useTokenSwitchTrack.setBackground(makeRoundRect(trackFill, tokenSwitchStroke, dp(17), dp(1)));
        useTokenSwitchThumb.setBackground(makeRoundRect(thumbFill, Color.TRANSPARENT, dp(14), 0));

        float target = useTokenEnabled ? dp(24) : 0;
        if (animate) {
            useTokenSwitchThumb.animate().translationX(target).setDuration(160).start();
        } else {
            useTokenSwitchThumb.setTranslationX(target);
        }
        updateTokenInputState();
    }

    private TutorialHighlightView.Step buildTutorialStep(View target, boolean bar, String title, String body, String hint) {
        ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        if (target == null || target.getWidth() == 0 || target.getHeight() == 0) {
            target = findViewById(R.id.offlineSettingsTitleText);
        }
        int[] decorLocation = new int[2];
        int[] targetLocation = new int[2];
        decor.getLocationOnScreen(decorLocation);
        target.getLocationOnScreen(targetLocation);
        float centerX = targetLocation[0] - decorLocation[0] + (target.getWidth() / 2f);
        float centerY = targetLocation[1] - decorLocation[1] + (target.getHeight() / 2f);
        if (bar) {
            return new TutorialHighlightView.Step(
                    centerX,
                    centerY,
                    Math.max(dp(42), target.getWidth() + dp(18)),
                    Math.max(dp(38), target.getHeight() + dp(18)),
                    title,
                    body,
                    hint
            );
        }
        return new TutorialHighlightView.Step(
                centerX,
                centerY,
                Math.max(target.getWidth(), target.getHeight()) * 0.82f,
                title,
                body,
                hint
        );
    }

    private void showHighlightTutorial(TutorialHighlightView.Step... steps) {
        ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        if (tutorialOverlayHolder[0] != null && tutorialOverlayHolder[0].getParent() instanceof ViewGroup) {
            ((ViewGroup) tutorialOverlayHolder[0].getParent()).removeView(tutorialOverlayHolder[0]);
        }
        TutorialHighlightView overlay = new TutorialHighlightView(this, () -> {
            if (tutorialOverlayHolder[0] != null && tutorialOverlayHolder[0].getParent() instanceof ViewGroup) {
                ((ViewGroup) tutorialOverlayHolder[0].getParent()).removeView(tutorialOverlayHolder[0]);
            }
            tutorialOverlayHolder[0] = null;
        }, steps);
        tutorialOverlayHolder[0] = overlay;
        decor.addView(overlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        overlay.start();
    }

    private boolean isFreshInstall() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return Math.abs(info.lastUpdateTime - info.firstInstallTime) < 2000L;
        } catch (Exception e) {
            return true;
        }
    }

    private int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private boolean isNightMode() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private GradientDrawable makeRoundRect(int fill, int strokeColor, int radius, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, strokeColor);
        }
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
