package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public final class OfflineSimulationActivity extends AppCompatActivity {
    private EditText usernameEditText;
    private EditText fullNameEditText;
    private EditText subjectCodeEditText;
    private EditText examTitleEditText;
    private EditText subtestEditText;
    private EditText testDateEditText;
    private EditText testTimeEditText;
    private EditText durationEditText;
    private EditText questionCountEditText;
    private TextView questionCountErrorTextView;
    private TextView questionPositionTextView;
    private Button prevQuestionButton;
    private Button nextQuestionButton;
    private LinearLayout questionsContainer;
    private OfflineSimulationConfig config;
    private final ArrayList<QuestionForm> questionForms = new ArrayList<>();
    private boolean syncingQuestionCount;
    private int currentQuestionIndex;
    private int inputBg;
    private int stroke;
    private int primary;
    private int hint;
    private int card;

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
        durationEditText = findViewById(R.id.offlineDurationEditText);
        questionCountEditText = findViewById(R.id.offlineQuestionCountEditText);
        questionCountErrorTextView = findViewById(R.id.offlineQuestionCountErrorTextView);
        questionPositionTextView = findViewById(R.id.offlineQuestionPositionTextView);
        prevQuestionButton = findViewById(R.id.offlinePrevQuestionButton);
        nextQuestionButton = findViewById(R.id.offlineNextQuestionButton);
        questionsContainer = findViewById(R.id.offlineQuestionsContainer);

        findViewById(R.id.offlineSettingsBackBtn).setOnClickListener(v -> finish());
        prevQuestionButton.setOnClickListener(v -> switchQuestion(currentQuestionIndex - 1));
        nextQuestionButton.setOnClickListener(v -> switchQuestion(currentQuestionIndex + 1));

        setupRootFocusClear();
        applyAdaptiveTheme();
        config = AppSettings.getOfflineSimulationConfigObject(this);
        bindConfigToFields();
        setupQuestionCountWatcher();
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
        styleEditText(durationEditText, 3);
        styleEditText(questionCountEditText, 3);

        View back = findViewById(R.id.offlineSettingsBackBtn);
        if (back instanceof ImageButton) {
            ((ImageButton) back).setColorFilter(accent);
        }
        applyTextColors(root);
        if (questionCountErrorTextView != null) {
            questionCountErrorTextView.setTextColor(night ? Color.parseColor("#FFFF8A80") : Color.parseColor("#FFD32F2F"));
        }
        prevQuestionButton.setTextColor(primary);
        nextQuestionButton.setTextColor(primary);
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
        config.normalizeForEditor();
        usernameEditText.setText(config.username);
        fullNameEditText.setText(config.fullName);
        subjectCodeEditText.setText(config.subjectCode);
        examTitleEditText.setText(config.examTitle);
        subtestEditText.setText(config.subtest);
        testDateEditText.setText(config.testDate);
        testTimeEditText.setText(config.testTime);
        durationEditText.setText(String.valueOf(config.durationMinutes));
        setQuestionCountText(config.questions.size());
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
        EditText questionEditText = createEditText(getString(R.string.offline_question_hint), 500, 3);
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
            EditText optionEditText = createEditText(getString(R.string.offline_option_hint, label), 240, 1);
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
