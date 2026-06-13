package id.web.bimasoft.sman4kotabengkuluv55;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.OvershootInterpolator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class FloatingBubbleService extends Service {

    static final String ACTION_RESET_BUBBLE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_RESET_BUBBLE";
    public static final String ACTION_SHOW_GEMINI_KEY_GUIDE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_SHOW_GEMINI_KEY_GUIDE";

    private static final String ACTION_GET_WEBVIEW_TEXT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_TEXT";
    private static final String ACTION_WEBVIEW_TEXT_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_TEXT_RESULT";
    private static final String ACTION_GET_WEBVIEW_IMAGE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_IMAGE";
    private static final String ACTION_WEBVIEW_IMAGE_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_IMAGE_RESULT";
    private static final String EXTRA_WEBVIEW_TEXT = "webview_text";
    private static final String EXTRA_WEBVIEW_IMAGE_STATUS = "webview_image_status";
    private static final int SCALE_STEP_DEFAULT = 0;
    private static final int SCALE_STEP_MAX = 75;
    private static final String TUTORIAL_PREF = "floating_tutorial";
    private static final String KEY_FLOAT_TUTORIAL_SHOWN = "float_menu_v2_shown";
    private static final String KEY_GEMINI_TUTORIAL_SHOWN = "gemini_menu_v2_shown";
    private static final String KEY_SCALE_TUTORIAL_SHOWN = "scale_menu_v1_shown";
    private static final int WEBVIEW_TEXT_MODE_CONTEXT = 0;
    private static final int WEBVIEW_TEXT_MODE_PROMPT = 1;
    private static final long GEMINI_DOUBLE_TAP_WINDOW_MS = 260L;

    private WindowManager windowManager;
    private int overlayLayoutFlag;
    private View bubbleView;
    private View bubbleCard;
    private View bubbleDimSpot;
    private View bubblePresenceRing;
    private ValueAnimator bubblePresenceAnimator;
    private boolean keepPresenceUntilTouch = false;
    private View discardZoneView;
    private WindowManager.LayoutParams discardZoneParams;
    private boolean isDiscardZoneActive = false;

    private WindowManager.LayoutParams bubbleParams;

    private int screenWidth;
    private int screenHeight;
    private int bubbleSize;

    private View menuContainerView;
    private androidx.cardview.widget.CardView menuCard;
    private View morphMenuContent;
    private View morphBubbleIcon;
    private WindowManager.LayoutParams menuParams;
    private boolean isMenuAnimating = false;
    private boolean stopAfterMenuClose = false;
    private ValueAnimator menuAnimator;
    private boolean suppressMenuAnimatorEnd = false;
    private ViewTreeObserver.OnGlobalLayoutListener keyboardLayoutListener;
    private float menuBaseTranslationY = 0f;
    private int currentGeminiKeyboardLift = 0;
    private View tutorialOverlayView;
    private View geminiKeyGuideContent;
    private EditText geminiKeyGuideInput;
    private TextView geminiKeyGuideStatus;
    private boolean isGeminiKeyGuideVisible = false;
    private boolean preferGeminiKeyGuideOnBubble = false;

    private View geminiChatContent;
    private LinearLayout geminiMessagesContainer;
    private ScrollView geminiScrollView;
    private EditText geminiInput;
    private View btnGeminiSend;
    private TextView geminiStatusText;
    private View geminiCommandMenu;
    private TextView btnGeminiCommandFoto;
    private LoopingVideoView pendingGeminiIndicator;

    private View scaleContent;
    private VerticalScaleSlider scaleSlider;
    private TextView scaleValueText;
    private boolean isScaleVisible = false;

    private boolean isAutoRunning = false;
    private boolean isSelfJsonWaiting = false;
    private ImageView autoIcon;
    private java.util.concurrent.ExecutorService autoExecutor;
    private final java.util.Map<String, WebViewSnapshotStore.Snapshot> autoImageCache = new java.util.HashMap<>();
    private int currentAutoRunId = 0;

    private static final String SELF_JSON_SYSTEM_PROMPT =
            "Kamu adalah asisten ujian CBT. Jawablah soal-soal pilihan ganda berikut. "
                    + "WAJIB merespons HANYA dalam format JSON array: [{\"no\": 1, \"jawaban\": \"A\"}, ...]. "
                    + "Setiap item hanya boleh berisi field no dan jawaban. "
                    + "Field jawaban wajib satu huruf A, B, C, D, atau E. "
                    + "Jangan balas data soal, penjelasan, markdown, atau field tambahan";

    public static final String ACTION_START_AUTO_SCRAPE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_START_AUTO_SCRAPE";
    public static final String ACTION_AUTO_SCRAPE_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_AUTO_SCRAPE_RESULT";
    public static final String ACTION_APPLY_SINGLE_ANSWER = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_APPLY_SINGLE_ANSWER";
    public static final String EXTRA_AUTO_JSON = "auto_json";
    public static final String EXTRA_AUTO_RUN_ID = "auto_run_id";
    private int geminiSendClickCount = 0;
    private long geminiSendLastClickTime = 0;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<GeminiClient.ChatMessage> chatHistory = new ArrayList<>();
    private GeminiConfigProvider.Config geminiConfig;
    private boolean isGeminiChatVisible = false;
    private boolean isGeminiConfigLoading = false;
    private boolean isGeminiSending = false;
    private String queuedPromptForConfig;
    private boolean queuedPromptNeedsPhoto = false;
    private boolean queuedWebViewPromptRequest = false;
    private String pendingWebViewPrompt;
    private int pendingWebViewTextMode = WEBVIEW_TEXT_MODE_CONTEXT;
    private String pendingToolWebViewText;
    private Runnable pendingWebViewTimeout;
    private Runnable pendingWebViewImageTimeout;
    private Runnable pendingGeminiSingleTapSend;
    private int geminiToolUseCount = 0;
    private final BroadcastReceiver webViewTextReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            if (ACTION_AUTO_SCRAPE_RESULT.equals(intent.getAction())) {
                String json = intent.getStringExtra(EXTRA_AUTO_JSON);
                int runId = intent.getIntExtra(EXTRA_AUTO_RUN_ID, -1);
                if (isCurrentAutoRun(runId)) {
                    processAutoScrapeResult(json, runId);
                }
                return;
            }
            if (ACTION_WEBVIEW_IMAGE_RESULT.equals(intent.getAction())) {
                handleWebViewImageResult(intent.getStringExtra(EXTRA_WEBVIEW_IMAGE_STATUS));
                return;
            }
            if (!ACTION_WEBVIEW_TEXT_RESULT.equals(intent.getAction())) return;
            if (pendingWebViewPrompt == null) return;

            if (pendingWebViewTimeout != null) {
                mainHandler.removeCallbacks(pendingWebViewTimeout);
                pendingWebViewTimeout = null;
            }

            int textMode = pendingWebViewTextMode;
            pendingWebViewPrompt = null;
            pendingWebViewTextMode = WEBVIEW_TEXT_MODE_CONTEXT;
            String webViewText = intent.getStringExtra(EXTRA_WEBVIEW_TEXT);
            if (webViewText == null) {
                webViewText = "";
            }
            boolean contextMissing = webViewText.trim().isEmpty();
            if (textMode == WEBVIEW_TEXT_MODE_PROMPT) {
                if (contextMissing) {
                    removePendingGeminiIndicator();
                    addChatBubble("Teks WebView kosong, prompt tidak dikirim", false, true);
                    setGeminiStatus("Gagal");
                    finishGeminiSending();
                    return;
                }
                String prompt = webViewText.trim();
                addChatBubble("Teks WebView saat ini dikirim", true, false);
                chatHistory.add(new GeminiClient.ChatMessage("user", prompt));
                requestGeminiAnswer("", false);
                return;
            }
            if (contextMissing) {
                addChatBubble("Konteks halaman kosong, jawaban dibuat dari chat saja.", false, true);
            }
            requestGeminiAnswer(webViewText, contextMissing);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_RESET_BUBBLE.equals(intent.getAction())) {
            resetBubbleToInitialPosition();
        }
        if (intent != null && ACTION_SHOW_GEMINI_KEY_GUIDE.equals(intent.getAction())) {
            mainHandler.postDelayed(this::showGeminiKeyGuide, 180);
        }
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        ToolsNotificationHelper.cancelAll(this);
        stopSelf();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onCreate() {
        super.onCreate();

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        DisplayMetrics metrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(metrics);
        screenWidth = metrics.widthPixels;
        screenHeight = metrics.heightPixels;

        LayoutInflater inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);

        // Konversi dp ke pixel
        bubbleSize = (int) (60 * metrics.density);
        
        overlayLayoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        discardZoneView = new View(this);
        discardZoneView.setBackgroundResource(R.drawable.bg_discard_zone_gradient);
        discardZoneView.setAlpha(0f);
        discardZoneView.setVisibility(View.GONE);
        discardZoneParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayLayoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        discardZoneParams.gravity = Gravity.BOTTOM | Gravity.START;

        // 2. Setup Floating Bubble
        bubbleView = inflater.inflate(R.layout.layout_floating_bubble, null);
        bubbleCard = bubbleView.findViewById(R.id.bubbleCard);
        bubbleDimSpot = bubbleView.findViewById(R.id.bubbleDimSpot);
        bubblePresenceRing = bubbleView.findViewById(R.id.bubblePresenceRing);
        bubbleParams = new WindowManager.LayoutParams(
                bubbleSize,
                bubbleSize,
                overlayLayoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 0;
        bubbleParams.y = screenHeight / 3;

        windowManager.addView(bubbleView, bubbleParams);
        windowManager.addView(discardZoneView, discardZoneParams);
        vibrateBubbleShown();
        showBubblePresencePulse(true);

        // 3. Setup Floating Menu (Expanded State)
        menuContainerView = inflater.inflate(R.layout.layout_floating_menu, null);
        menuCard = menuContainerView.findViewById(R.id.menuCard);
        morphMenuContent = menuContainerView.findViewById(R.id.morphMenuContent);
        morphBubbleIcon = menuContainerView.findViewById(R.id.morphBubbleIcon);
        geminiChatContent = menuContainerView.findViewById(R.id.geminiChatContent);
        geminiMessagesContainer = menuContainerView.findViewById(R.id.geminiMessagesContainer);
        geminiScrollView = menuContainerView.findViewById(R.id.geminiScrollView);
        geminiInput = menuContainerView.findViewById(R.id.geminiInput);
        btnGeminiSend = menuContainerView.findViewById(R.id.btnGeminiSend);
        geminiStatusText = menuContainerView.findViewById(R.id.geminiStatusText);
        geminiCommandMenu = menuContainerView.findViewById(R.id.geminiCommandMenu);
        btnGeminiCommandFoto = menuContainerView.findViewById(R.id.btnGeminiCommandFoto);
        geminiKeyGuideContent = menuContainerView.findViewById(R.id.geminiKeyGuideContent);
        geminiKeyGuideInput = menuContainerView.findViewById(R.id.geminiKeyGuideInput);
        geminiKeyGuideStatus = menuContainerView.findViewById(R.id.geminiKeyGuideStatus);
        scaleContent = menuContainerView.findViewById(R.id.scaleContent);
        scaleSlider = menuContainerView.findViewById(R.id.scaleSlider);
        scaleValueText = menuContainerView.findViewById(R.id.scaleValueText);

        menuParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayLayoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        menuParams.gravity = Gravity.TOP | Gravity.START;
        menuParams.x = 0;
        menuParams.y = 0;
        menuParams.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE;

        menuContainerView.setVisibility(View.GONE);
        windowManager.addView(menuContainerView, menuParams);
        setupGeminiKeyboardAvoidance();

        setupLoopingVideo(menuContainerView.findViewById(R.id.videoToolCopy), R.raw.copy, true);
        setupLoopingVideo(menuContainerView.findViewById(R.id.videoToolScale), R.raw.scale, true);
        setupLoopingVideo(menuContainerView.findViewById(R.id.videoToolGemini), R.raw.gemini, true);
        setupLoopingVideo(menuContainerView.findViewById(R.id.videoGeminiKeyGuide), R.raw.tutorial_gemini, true);
        IntentFilter webTextFilter = new IntentFilter();
        webTextFilter.addAction(ACTION_WEBVIEW_TEXT_RESULT);
        webTextFilter.addAction(ACTION_WEBVIEW_IMAGE_RESULT);
        webTextFilter.addAction(ACTION_AUTO_SCRAPE_RESULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(webViewTextReceiver, webTextFilter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(webViewTextReceiver, webTextFilter);
        }

        // Klik di area transparan: sub-panel kembali ke menu utama, menu utama menutup.
        menuContainerView.setOnClickListener(v -> {
            if (isMenuAnimating) return;
            if (isGeminiKeyGuideVisible) {
                closeMenu();
            } else if (isGeminiChatVisible) {
                closeMenu();
            } else if (isScaleVisible) {
                showToolMenuFromScale();
            } else {
                closeMenu();
            }
        });

        // Mencegah klik di dalam kotak tembus ke bawah (yang bisa memicu closeMenu)
        menuCard.setOnClickListener(v -> {});

        // Setup aksi tombol dalam menu
        View btnToolCopy = menuContainerView.findViewById(R.id.btnToolCopy);
        View btnToolAuto = menuContainerView.findViewById(R.id.btnToolAuto);
        View btnToolAI = menuContainerView.findViewById(R.id.btnToolAI);
        View btnToolScale = menuContainerView.findViewById(R.id.btnToolScale);
        View btnMenuCloseDot = menuContainerView.findViewById(R.id.btnMenuCloseDot);
        autoIcon = menuContainerView.findViewById(R.id.iconToolAuto);

        applyPressScale(btnToolCopy);
        applyPressScale(btnToolScale);
        applyPressScale(btnToolAuto);
        applyPressScale(btnToolAI);
        applyPressScale(btnMenuCloseDot);
        applyGeminiSendTouch();
        startAutoIdleFloat();

        btnToolCopy.setOnClickListener(v -> {
            // Mengirim sinyal ke WebViewActivity untuk melakukan copy
            Intent copyIntent = new Intent("id.web.bimasoft.sman4kotabengkuluv55.ACTION_COPY_TEXT");
            copyIntent.setPackage(getPackageName());
            sendBroadcast(copyIntent);
            closeMenu();
        });

        btnToolAuto.setOnClickListener(v -> {
            boolean startingGeminiAuto = !isSelfJsonWaiting
                    && !isAutoRunning
                    && !AppSettings.isSelfJsonMode(this);
            if (startingGeminiAuto && !ensureGeminiApiKeyOrOpenGuide()) {
                return;
            }
            toggleAutoMode();
        });

        btnToolAI.setOnClickListener(v -> {
            if (!ensureGeminiApiKeyOrOpenGuide()) {
                return;
            }
            openGeminiChat();
        });

        btnToolScale.setOnClickListener(v -> {
            isScaleVisible = true;
            isGeminiChatVisible = false;
            setMenuFocusable(false);
            fadeContent(morphMenuContent, scaleContent);
            scaleContent.postDelayed(() -> showScaleTutorialIfNeeded(), 320);
        });

        btnMenuCloseDot.setOnClickListener(v -> {
            stopAfterMenuClose = true;
            closeMenu();
        });

        scaleSlider.setProgress(SCALE_STEP_DEFAULT);
        updateScaleValueText(scaleSlider.getProgress());
        scaleSlider.setOnScaleChangeListener(step -> {
            updateScaleValueText(step);
            sendWebViewScale(scaleStepToWebViewScale(step));
        });

        View btnGeminiBack = menuContainerView.findViewById(R.id.btnGeminiBack);
        btnGeminiBack.setOnClickListener(v -> showToolMenuFromGemini());
        View btnGeminiKeyGuideClose = menuContainerView.findViewById(R.id.btnGeminiKeyGuideClose);
        if (btnGeminiKeyGuideClose != null) {
            btnGeminiKeyGuideClose.setOnClickListener(v -> {
                stopAfterMenuClose = true;
                closeMenu();
            });
        }
        btnGeminiSend.setOnClickListener(v -> handleGeminiSendClick());
        if (btnGeminiCommandFoto != null) {
            btnGeminiCommandFoto.setOnClickListener(v -> insertGeminiPhotoCommand());
        }
        geminiInput.setOnEditorActionListener((v, actionId, event) -> {
            boolean isSendAction = actionId == EditorInfo.IME_ACTION_SEND;
            boolean isEnterUp = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_UP;
            if (isSendAction || isEnterUp) {
                cancelPendingGeminiSingleTap();
                hideGeminiCommandMenu();
                submitGeminiPrompt();
                return true;
            }
            return false;
        });
        geminiInput.setSingleLine(true);
        geminiInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        geminiInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        geminiInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                updateGeminiCommandMenu(geminiInput.getText().toString());
            }
        });
        geminiInput.setOnFocusChangeListener((view, hasFocus) -> {
            if (hasFocus) {
                hideGeminiCommandMenu();
                mainHandler.postDelayed(this::updateGeminiKeyboardAvoidance, 80);
                mainHandler.postDelayed(this::scrollGeminiToBottom, 180);
                mainHandler.postDelayed(this::updateGeminiKeyboardAvoidance, 260);
                mainHandler.postDelayed(this::scrollGeminiToBottom, 420);
            } else {
                hideGeminiCommandMenu();
                mainHandler.postDelayed(this::updateGeminiKeyboardAvoidance, 120);
            }
        });
        setupGeminiKeyGuideInput();

        // 4. Touch Listener for Drag and Drop
        bubbleView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;
            private boolean isMoved = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        cancelBubblePresencePulse();
                        setBubbleVisibleVisual();
                        initialX = bubbleParams.x;
                        initialY = bubbleParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        isMoved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - initialTouchX;
                        float dy = event.getRawY() - initialTouchY;

                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                            isMoved = true;
                        }

                        int newX = initialX + (int) dx;
                        int newY = initialY + (int) dy;

                        bubbleParams.x = newX;
                        bubbleParams.y = newY;
                        updateDiscardZone(newY + (bubbleSize / 2));

                        windowManager.updateViewLayout(bubbleView, bubbleParams);
                        return true;

                    case MotionEvent.ACTION_UP:
                        bubbleView.animate().alpha(1f).setDuration(150).start();
                        setBubbleIdleVisual();
                        if (isDiscardZoneActive) {
                            stopSelf();
                        } else if (!isMoved) {
                            if (preferGeminiKeyGuideOnBubble) {
                                isGeminiKeyGuideVisible = true;
                                isGeminiChatVisible = false;
                                isScaleVisible = false;
                            }
                            openMenu();
                        } else {
                            snapToEdge();
                        }
                        hideDiscardZone();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        hideDiscardZone();
                        bubbleView.animate().alpha(1f).setDuration(150).start();
                        setBubbleIdleVisual();
                        return true;
                }
                return false;
            }
        });
    }

    private void openGeminiChat() {
        isGeminiChatVisible = true;
        isScaleVisible = false;
        isGeminiKeyGuideVisible = false;
        setMenuFocusable(true);
        dismissTutorialOverlay(false);

        fadeContent(morphMenuContent, geminiChatContent);
        loadGeminiConfigIfNeeded();
        mainHandler.postDelayed(this::updateGeminiKeyboardAvoidance, 180);
        mainHandler.postDelayed(this::showGeminiTutorialIfNeeded, 360);
    }

    private boolean ensureGeminiApiKeyOrOpenGuide() {
        if (!AppSettings.getLocalGeminiApiKey(this).isEmpty()) {
            return true;
        }
        android.widget.Toast.makeText(this, "Harap Ambil Key Gemini Terlebih Dahulu", android.widget.Toast.LENGTH_SHORT).show();
        openGeminiKeyGuideUrl();
        return false;
    }

    private void openGeminiKeyGuideUrl() {
        showGeminiKeyGuide();
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.settings_gemini_key_url)));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private void showToolMenuFromGemini() {
        hideKeyboard();
        hideGeminiCommandMenu();
        cancelPendingGeminiSingleTap();
        setMenuFocusable(false);
        isGeminiChatVisible = false;
        isGeminiKeyGuideVisible = false;
        dismissTutorialOverlay(false);
        resetGeminiKeyboardAvoidance(true);
        fadeContent(geminiChatContent, morphMenuContent);
    }

    private void showToolMenuFromScale() {
        isScaleVisible = false;
        isGeminiKeyGuideVisible = false;
        fadeContent(scaleContent, morphMenuContent);
    }

    private void setupGeminiKeyGuideInput() {
        if (geminiKeyGuideInput == null) return;
        geminiKeyGuideInput.setText(AppSettings.getLocalGeminiApiKey(this));
        geminiKeyGuideInput.setSingleLine(true);
        geminiKeyGuideInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        geminiKeyGuideInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        geminiKeyGuideInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                String value = s == null ? "" : s.toString().trim();
                AppSettings.setLocalGeminiApiKey(FloatingBubbleService.this, value);
                GeminiConfigProvider.clearCache();
                sendBroadcast(new Intent(SettingsActivity.ACTION_REFRESH_SETTINGS).setPackage(getPackageName()));
                if (geminiKeyGuideStatus != null) {
                    geminiKeyGuideStatus.setText(value.isEmpty()
                            ? getString(R.string.settings_gemini_key_guide_note)
                            : getString(R.string.settings_gemini_key_guide_saved));
                }
                if (!value.isEmpty()) {
                    preferGeminiKeyGuideOnBubble = false;
                } else if (isGeminiKeyGuideVisible) {
                    preferGeminiKeyGuideOnBubble = true;
                }
            }
        });
    }

    private void showGeminiKeyGuide() {
        String apiKey = AppSettings.getLocalGeminiApiKey(this);
        preferGeminiKeyGuideOnBubble = apiKey.isEmpty();
        isGeminiKeyGuideVisible = true;
        isGeminiChatVisible = false;
        isScaleVisible = false;
        hideGeminiCommandMenu();
        cancelPendingGeminiSingleTap();
        dismissTutorialOverlay(false);
        resetGeminiKeyboardAvoidance(false);
        setMenuFocusable(true);
        if (geminiKeyGuideInput != null) {
            if (!apiKey.equals(geminiKeyGuideInput.getText().toString())) {
                geminiKeyGuideInput.setText(apiKey);
            }
            if (geminiKeyGuideStatus != null) {
                geminiKeyGuideStatus.setText(apiKey.isEmpty()
                        ? getString(R.string.settings_gemini_key_guide_note)
                        : getString(R.string.settings_gemini_key_guide_saved));
            }
        }
        if (menuContainerView != null && menuContainerView.getVisibility() == View.VISIBLE) {
            if (geminiChatContent.getVisibility() == View.VISIBLE) {
                fadeContent(geminiChatContent, geminiKeyGuideContent);
            } else if (scaleContent != null && scaleContent.getVisibility() == View.VISIBLE) {
                fadeContent(scaleContent, geminiKeyGuideContent);
            } else {
                fadeContent(morphMenuContent, geminiKeyGuideContent);
            }
            resizeMenuToActiveTarget();
            return;
        }
        openMenu();
    }

    private int nextAutoRunId() {
        currentAutoRunId++;
        if (currentAutoRunId <= 0) {
            currentAutoRunId = 1;
        }
        return currentAutoRunId;
    }

    private boolean isCurrentAutoRun(int runId) {
        return isAutoRunning && runId > 0 && runId == currentAutoRunId;
    }

    private void stopAutoModeIfCurrent(int runId) {
        if (runId == currentAutoRunId) {
            stopAutoMode();
        }
    }

    private void startAutoScrape(int runId) {
        Intent intent = new Intent(ACTION_START_AUTO_SCRAPE);
        intent.setPackage(getPackageName());
        intent.putExtra(EXTRA_AUTO_RUN_ID, runId);
        sendBroadcast(intent);
    }

    private void applyAnswersOneByOne(String json, int runId) {
        if (!isCurrentAutoRun(runId)) return;
        try {
            org.json.JSONArray answers = new org.json.JSONArray(json);
            if (answers.length() == 0) {
                throw new org.json.JSONException("empty answers");
            }
            applyNextAnswer(answers, 0, runId);
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Format jawaban tidak valid", android.widget.Toast.LENGTH_SHORT).show();
            stopAutoModeIfCurrent(runId);
        }
    }

    private static final long AUTO_ANSWER_DELAY_MS = 800L;

    private String normalizeAutoAnswer(String value) {
        if (value == null) return null;
        String text = value.toUpperCase().trim();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 'A' && c <= 'E') {
                return String.valueOf(c);
            }
        }
        return null;
    }

    private void applyNextAnswer(org.json.JSONArray answers, int index, int runId) {
        if (!isCurrentAutoRun(runId)) return;
        if (index >= answers.length()) {
            stopAutoModeIfCurrent(runId);
            return;
        }

        try {
            org.json.JSONObject answer = answers.getJSONObject(index);
            int targetIndex = answer.getInt("no") - 1;
            String ans = answer.getString("jawaban");

            String normalizedAnswer = normalizeAutoAnswer(ans);
            if (normalizedAnswer == null) {
                throw new org.json.JSONException("invalid answer");
            }
            final int finalTargetIndex = targetIndex;
            final String finalAns = normalizedAnswer;

            Intent intent = new Intent(ACTION_APPLY_SINGLE_ANSWER);
            intent.setPackage(getPackageName());
            intent.putExtra("target_index", finalTargetIndex);
            intent.putExtra("answer", finalAns);
            intent.putExtra(EXTRA_AUTO_RUN_ID, runId);
            sendBroadcast(intent);

            final int nextIndex = index + 1;
            mainHandler.postDelayed(() -> applyNextAnswer(answers, nextIndex, runId), AUTO_ANSWER_DELAY_MS);

        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Format jawaban tidak valid", android.widget.Toast.LENGTH_SHORT).show();
            stopAutoModeIfCurrent(runId);
        }
    }

    private void toggleAutoMode() {
        if (isSelfJsonWaiting) {
            // Dalam mode menunggu, tekan lagi untuk menerapkan jawaban dari clipboard
            applyFromClipboard();
            return;
        }

        if (isAutoRunning) {
            stopAutoMode();
            android.widget.Toast.makeText(this, "Proses dihentikan", android.widget.Toast.LENGTH_SHORT).show();
        } else {
            isAutoRunning = true;
            int runId = nextAutoRunId();
            boolean selfJsonMode = AppSettings.isSelfJsonMode(this);
            if (selfJsonMode) {
                if (autoIcon != null) autoIcon.setImageResource(R.drawable.ic_auto_paste);
            } else {
                if (autoIcon != null) autoIcon.setImageResource(R.drawable.ic_auto_pause);
            }
            playAutoToggleScale();
            startAutoFlow(runId);
        }
    }

    private void applyFromClipboard() {
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard.hasPrimaryClip() && clipboard.getPrimaryClip().getItemCount() > 0) {
            String pastedText = clipboard.getPrimaryClip().getItemAt(0).getText().toString();
            String cleanJson;
            try {
                cleanJson = extractStrictAnswerJson(pastedText);
            } catch (Exception e) {
                android.widget.Toast.makeText(this, "Format jawaban tidak valid", android.widget.Toast.LENGTH_SHORT).show();
                isSelfJsonWaiting = true;
                isAutoRunning = false;
                if (autoIcon != null) {
                    autoIcon.setImageResource(R.drawable.ic_auto_paste);
                    autoIcon.setTranslationX(0f);
                    autoIcon.setRotation(0f);
                    autoIcon.setScaleX(1f);
                    autoIcon.setScaleY(1f);
                    autoIcon.setTranslationY(0f);
                }
                return;
            }
            isSelfJsonWaiting = false;
            isAutoRunning = true;
            int runId = nextAutoRunId();
            if (autoIcon != null) {
                autoIcon.setImageResource(R.drawable.ic_auto_pause);
                autoIcon.setTranslationX(0f);
                autoIcon.setRotation(0f);
                autoIcon.setScaleX(1f);
                autoIcon.setScaleY(1f);
                autoIcon.setTranslationY(0f);
            }
            playAutoToggleScale();
            applyAnswersOneByOne(cleanJson, runId);
        } else {
            android.widget.Toast.makeText(this, "Clipboard kosong", android.widget.Toast.LENGTH_SHORT).show();
            // Reset state dan kembalikan ke idle
            isSelfJsonWaiting = false;
            currentAutoRunId++;
            if (autoIcon != null) {
                autoIcon.setImageResource(R.drawable.ic_tool_auto);
                startAutoIdleFloat();
            }
        }
    }

    private String extractStrictAnswerJson(String text) throws org.json.JSONException {
        if (text == null || text.isEmpty()) {
            throw new org.json.JSONException("empty response");
        }
        if (!text.contains("[") || !text.contains("]")) {
            throw new org.json.JSONException("missing array");
        }
        int start = text.indexOf("[");
        int end = text.lastIndexOf("]") + 1;
        org.json.JSONArray rawAnswers = new org.json.JSONArray(text.substring(start, end));
        if (rawAnswers.length() == 0) {
            throw new org.json.JSONException("empty array");
        }

        org.json.JSONArray normalizedAnswers = new org.json.JSONArray();
        for (int i = 0; i < rawAnswers.length(); i++) {
            org.json.JSONObject rawAnswer = rawAnswers.getJSONObject(i);
            if (rawAnswer.length() != 2 || !rawAnswer.has("no") || !rawAnswer.has("jawaban")) {
                throw new org.json.JSONException("invalid answer object");
            }

            int no = rawAnswer.getInt("no");
            if (no <= 0) {
                throw new org.json.JSONException("invalid number");
            }

            String answer = normalizeAutoAnswer(rawAnswer.getString("jawaban"));
            if (answer == null || rawAnswer.getString("jawaban").trim().length() != 1) {
                throw new org.json.JSONException("invalid answer");
            }

            org.json.JSONObject normalizedAnswer = new org.json.JSONObject();
            normalizedAnswer.put("no", no);
            normalizedAnswer.put("jawaban", answer);
            normalizedAnswers.put(normalizedAnswer);
        }
        return normalizedAnswers.toString();
    }

    private void startAutoFlow(int runId) {
        if (!isCurrentAutoRun(runId)) return;
        startAutoScrape(runId);
    }

    private void processAutoScrapeResult(String json, int runId) {
        if (!isCurrentAutoRun(runId)) return;

        boolean selfJsonMode = AppSettings.isSelfJsonMode(this);

        if ("NOT_TEST_PAGE".equals(json)) {
            android.widget.Toast.makeText(this, "Tidak ada soal terdeteksi", android.widget.Toast.LENGTH_SHORT).show();
            if (selfJsonMode) {
                // Reset state selfJsonMode
                isSelfJsonWaiting = false;
                if (autoIcon != null) {
                    autoIcon.setImageResource(R.drawable.ic_tool_auto);
                    startAutoIdleFloat();
                }
            }
            stopAutoModeIfCurrent(runId);
            return;
        }

        if (selfJsonMode) {
            // Mode JSON Sendiri: langsung salin ke clipboard dengan system prompt
            processSelfJsonMode(json, runId);
            return;
        }

        if (autoExecutor == null || autoExecutor.isShutdown()) {
            autoExecutor = java.util.concurrent.Executors.newSingleThreadExecutor();
        }

        autoExecutor.execute(() -> {
            try {
                org.json.JSONArray array = new org.json.JSONArray(json);
                java.util.List<String> urls = new java.util.ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    org.json.JSONObject obj = array.getJSONObject(i);
                    extractUrls(obj.optString("soal"), urls);
                    org.json.JSONObject pilihan = obj.optJSONObject("pilihan");
                    if (pilihan != null) {
                        java.util.Iterator<String> keys = pilihan.keys();
                        while (keys.hasNext()) {
                            extractUrls(pilihan.optString(keys.next()), urls);
                        }
                    }
                }

                autoImageCache.clear();
                for (String url : urls) {
                    if (!isCurrentAutoRun(runId)) return;
                    downloadAndCacheImage(url);
                }

                if (!isCurrentAutoRun(runId)) return;
                mainHandler.post(() -> {
                    if (isCurrentAutoRun(runId)) {
                        sendToGeminiForAuto(json, runId);
                    }
                });

            } catch (Exception e) {
                mainHandler.post(() -> {
                    android.widget.Toast.makeText(this, "Gagal memproses soal", android.widget.Toast.LENGTH_SHORT).show();
                    stopAutoModeIfCurrent(runId);
                });
            }
        });
    }

    private void processSelfJsonMode(String jsonSoal, int runId) {
        if (!isCurrentAutoRun(runId)) return;

        // Buat JSON dengan system prompt yang menjelaskan format yang diharapkan
        String fullContent = SELF_JSON_SYSTEM_PROMPT + "\n\n" +
                "Berikut adalah data soal dalam format JSON:\n" + jsonSoal;

        // Salin ke clipboard
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText("Soal Ujian JSON", fullContent);
        clipboard.setPrimaryClip(clip);

        // Set state menunggu - jangan stopAutoMode, biarkan ikon tetap tempel
        isSelfJsonWaiting = true;
        isAutoRunning = false;
        mainHandler.post(() -> {
            // Ikon tempel tetap tampil, autoIdleFloat tidak dijalankan
            if (autoIcon != null) {
                autoIcon.setImageResource(R.drawable.ic_auto_paste);
                autoIcon.setTranslationX(0f);
                autoIcon.setRotation(0f);
                autoIcon.setScaleX(1f);
                autoIcon.setScaleY(1f);
                autoIcon.setTranslationY(0f);
                // Tidak menjalankan startAutoIdleFloat() agar ikon tetap tempel
            }
        });
    }

    private void extractUrls(String text, java.util.List<String> urls) {
        if (text == null) return;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("https?://\\S+").matcher(text);
        while (m.find()) {
            String url = m.group();
            if (url.contains("wp-content/uploads") || url.contains(".png") || url.contains(".jpg") || url.contains(".jpeg")) {
                if (!urls.contains(url)) urls.add(url);
            }
        }
    }

    private void downloadAndCacheImage(String urlStr) {
        try {
            java.net.URL url = new java.net.URL(urlStr);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            java.io.InputStream in = conn.getInputStream();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            byte[] data = out.toByteArray();
            String base64 = android.util.Base64.encodeToString(data, android.util.Base64.NO_WRAP);
            String mime = conn.getContentType();
            if (mime == null) mime = "image/jpeg";
            autoImageCache.put(urlStr, new WebViewSnapshotStore.Snapshot(base64, mime));
        } catch (Exception ignored) {}
    }

    private void fallbackToManualAuto(String jsonSoal, int runId) {
        if (!isCurrentAutoRun(runId)) return;
        android.widget.Toast.makeText(
                FloatingBubbleService.this,
                "Gagal mendapatkan jawaban\nHarap berikan salinan soal kepada ChatGPT, Gemini, atau Claude. Lalu tempelkan kembali di menu Auto",
                android.widget.Toast.LENGTH_LONG
        ).show();
        processSelfJsonMode(jsonSoal, runId);
    }

    private void sendToGeminiForAuto(String jsonSoal, int runId) {
        if (!isCurrentAutoRun(runId)) return;

        if (geminiConfig == null) {
            GeminiConfigProvider.fetch(this, new GeminiConfigProvider.Callback() {
                @Override
                public void onSuccess(GeminiConfigProvider.Config config) {
                    geminiConfig = config;
                    sendToGeminiForAuto(jsonSoal, runId);
                }
                @Override
                public void onFailure(String error) {
                    fallbackToManualAuto(jsonSoal, runId);
                }
            });
            return;
        }

        java.util.List<GeminiClient.ChatMessage> history = new java.util.ArrayList<>();
        String systemPrompt = "Kamu adalah asisten ujian CBT. Jawablah soal-soal pilihan ganda berikut berdasarkan teks dan gambar yang diberikan. " +
                "Konteks gambar disisipkan sebagai URL di dalam teks soal. " +
                "WAJIB merespons HANYA dalam format JSON array: [{\"no\": 1, \"jawaban\": \"A\"}, ...]. " +
                "Setiap item hanya boleh berisi field no dan jawaban, dan jawaban wajib satu huruf A, B, C, D, atau E";
        
        history.add(new GeminiClient.ChatMessage("user", "Berikut adalah data soal dalam format JSON:\n" + jsonSoal + "\n\nJawablah sekarang."));

        java.util.List<WebViewSnapshotStore.Snapshot> images = new java.util.ArrayList<>(autoImageCache.values());

        GeminiClient.generate(geminiConfig, history, null, systemPrompt, images, 0, new GeminiClient.Callback() {
            @Override
            public void onSuccess(String text) {
                if (!isCurrentAutoRun(runId)) return;
                try {
                    String cleanJson = extractStrictAnswerJson(text);
                    applyAnswersOneByOne(cleanJson, runId);
                } catch (Exception e) {
                    fallbackToManualAuto(jsonSoal, runId);
                }
            }

            @Override
            public void onFailure(String error) {
                if (!isCurrentAutoRun(runId)) return;
                fallbackToManualAuto(jsonSoal, runId);
            }
        });
    }

    private void stopAutoMode() {
        currentAutoRunId++;
        isAutoRunning = false;
        isSelfJsonWaiting = false;
        if (autoExecutor != null) {
            autoExecutor.shutdownNow();
            autoExecutor = null;
        }
        autoImageCache.clear();
        if (autoIcon != null) {
            autoIcon.setImageResource(R.drawable.ic_tool_auto);
            autoIcon.setTranslationX(0f);
            autoIcon.setRotation(0f);
            autoIcon.setScaleX(1f);
            autoIcon.setScaleY(1f);
            autoIcon.setTranslationY(0f);
            startAutoIdleFloat();
        }
    }

    private void startAutoIdleFloat() {
        if (autoIcon == null) return;
        autoIcon.animate().cancel();
        autoIcon.animate()
                .translationY(-dp(3))
                .setDuration(900)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> autoIcon.animate()
                        .translationY(dp(3))
                        .setDuration(900)
                        .setInterpolator(new AccelerateDecelerateInterpolator())
                        .withEndAction(this::startAutoIdleFloat)
                        .start())
                .start();
    }

    private void playAutoToggleScale() {
        if (autoIcon == null) return;
        autoIcon.animate().cancel();
        ValueAnimator scale = ValueAnimator.ofFloat(0f, 1f);
        scale.setDuration(220);
        scale.setInterpolator(new AccelerateDecelerateInterpolator());
        scale.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            float iconScale = 1f + (0.18f * (float) Math.sin(fraction * Math.PI));
            autoIcon.setScaleX(iconScale);
            autoIcon.setScaleY(iconScale);
        });
        scale.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                autoIcon.setTranslationX(0f);
                autoIcon.setRotation(0f);
                autoIcon.setScaleX(1f);
                autoIcon.setScaleY(1f);
                autoIcon.setTranslationY(0f);
                startAutoIdleFloat();
            }
        });
        scale.start();
    }

    private void sendWebViewScale(int webViewScale) {
        Intent scaleIntent = new Intent("id.web.bimasoft.sman4kotabengkuluv55.ACTION_SET_WEBVIEW_SCALE");
        scaleIntent.setPackage(getPackageName());
        scaleIntent.putExtra("scale_value", webViewScale);
        sendBroadcast(scaleIntent);
    }

    private void updateScaleValueText(int progress) {
        if (scaleValueText == null) return;
        if (progress <= SCALE_STEP_DEFAULT) {
            scaleValueText.setText("Default");
        } else {
            scaleValueText.setText("Scale " + progress + " / " + SCALE_STEP_MAX);
        }
    }

    private int scaleStepToWebViewScale(int step) {
        return 100 - Math.max(SCALE_STEP_DEFAULT, Math.min(SCALE_STEP_MAX, step));
    }

    private void applyPressScale(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    break;
            }
            return false;
        });
    }

    private void updateDiscardZone(int bubbleCenterY) {
        int zoneStartY = screenHeight - dp(330);
        boolean shouldShow = bubbleCenterY >= zoneStartY;
        if (shouldShow) {
            float depth = (bubbleCenterY - zoneStartY) / (float) dp(260);
            float targetAlpha = Math.max(0.45f, Math.min(1f, depth));
            if (!isDiscardZoneActive) {
                isDiscardZoneActive = true;
                discardZoneView.setVisibility(View.VISIBLE);
                discardZoneView.setAlpha(0f);
                discardZoneView.animate().alpha(targetAlpha).setDuration(120).start();
            } else {
                discardZoneView.setAlpha(targetAlpha);
            }
        } else if (isDiscardZoneActive) {
            hideDiscardZone();
        }
    }

    private void hideDiscardZone() {
        isDiscardZoneActive = false;
        if (discardZoneView == null) return;
        discardZoneView.animate()
                .alpha(0f)
                .setDuration(120)
                .withEndAction(() -> {
                    if (!isDiscardZoneActive && discardZoneView != null) {
                        discardZoneView.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    private void resetBubbleToInitialPosition() {
        if (windowManager == null || bubbleView == null || bubbleParams == null) return;
        mainHandler.post(() -> {
            isMenuAnimating = false;
            if (menuAnimator != null) {
                suppressMenuAnimatorEnd = true;
                menuAnimator.cancel();
                suppressMenuAnimatorEnd = false;
                menuAnimator = null;
            }
            stopAfterMenuClose = false;
            hideKeyboard();
            hideDiscardZone();
            if (menuContainerView != null) {
                menuContainerView.setVisibility(View.GONE);
            }
            if (bubbleView != null) {
                bubbleView.animate().cancel();
                bubbleView.setVisibility(View.VISIBLE);
                bubbleView.setAlpha(1f);
            }
            vibrateBubbleShown();
            bubbleParams.gravity = Gravity.TOP | Gravity.START;
            bubbleParams.x = 0;
            bubbleParams.y = screenHeight / 3;
            try {
                if (bubbleView.getWindowToken() != null) {
                    windowManager.updateViewLayout(bubbleView, bubbleParams);
                }
            } catch (Exception ignored) {
            }
            setBubbleVisibleVisual();
            showBubblePresencePulse(true);
        });
    }

    private void showBubblePresencePulse(boolean keepUntilTouch) {
        if (bubblePresenceRing == null || bubbleCard == null) return;

        cancelBubblePresencePulse();
        keepPresenceUntilTouch = keepUntilTouch;
        bubbleCard.setAlpha(0f);
        if (bubbleDimSpot != null) {
            bubbleDimSpot.setAlpha(1f);
        }
        bubblePresenceRing.setVisibility(View.VISIBLE);
        bubblePresenceRing.setAlpha(1f);
        bubblePresenceRing.setRotation(0f);
        bubblePresenceRing.setScaleX(1f);
        bubblePresenceRing.setScaleY(1f);

        bubblePresenceAnimator = ValueAnimator.ofFloat(0f, 1f);
        bubblePresenceAnimator.setDuration(keepUntilTouch ? 1000 : 500);
        if (keepUntilTouch) {
            bubblePresenceAnimator.setRepeatCount(ValueAnimator.INFINITE);
            bubblePresenceAnimator.setRepeatMode(ValueAnimator.RESTART);
        }
        bubblePresenceAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        bubblePresenceAnimator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            float pulse = (float) Math.sin(fraction * Math.PI * 4f);
            float scale = 1f + (0.12f * Math.max(0f, pulse));
            bubblePresenceRing.setRotation(360f * fraction);
            bubblePresenceRing.setScaleX(scale);
            bubblePresenceRing.setScaleY(scale);
            bubblePresenceRing.setAlpha(keepPresenceUntilTouch ? 1f : 1f - (0.75f * fraction));
        });
        bubblePresenceAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                bubblePresenceAnimator = null;
                if (keepUntilTouch) {
                    return;
                }
                if (keepPresenceUntilTouch) {
                    bubblePresenceRing.setAlpha(1f);
                    bubblePresenceRing.setScaleX(1f);
                    bubblePresenceRing.setScaleY(1f);
                } else {
                    bubblePresenceRing.setVisibility(View.GONE);
                    bubblePresenceRing.setAlpha(0f);
                    bubblePresenceRing.setScaleX(1f);
                    bubblePresenceRing.setScaleY(1f);
                    bubblePresenceRing.setRotation(0f);
                }
                setBubbleIdleVisual();
            }
        });
        bubblePresenceAnimator.start();
    }

    private void cancelBubblePresencePulse() {
        if (bubblePresenceAnimator != null) {
            bubblePresenceAnimator.cancel();
            bubblePresenceAnimator = null;
        }
        keepPresenceUntilTouch = false;
        if (bubblePresenceRing != null) {
            bubblePresenceRing.setVisibility(View.GONE);
            bubblePresenceRing.setAlpha(0f);
            bubblePresenceRing.setScaleX(1f);
            bubblePresenceRing.setScaleY(1f);
            bubblePresenceRing.setRotation(0f);
        }
    }

    private void setBubbleIdleVisual() {
        if (bubbleCard != null) {
            bubbleCard.animate().alpha(0f).setDuration(180).start();
        }
        if (bubbleDimSpot != null) {
            bubbleDimSpot.animate().alpha(1f).setDuration(180).start();
        }
    }

    private void setBubbleVisibleVisual() {
        if (bubbleDimSpot != null) {
            bubbleDimSpot.animate().alpha(1f).setDuration(100).start();
        }
        if (bubbleCard != null) {
            bubbleCard.animate().alpha(0f).setDuration(80).start();
        }
    }

    private void vibrateBubbleShown() {
        try {
            if (bubbleView != null) {
                bubbleView.performHapticFeedback(
                        HapticFeedbackConstants.VIRTUAL_KEY,
                        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                );
            }

            Vibrator vibrator;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager manager = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE);
                vibrator = manager == null ? null : manager.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            }
            if (vibrator == null || !vibrator.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[]{0, 45, 35, 65},
                        new int[]{0, 180, 0, 230},
                        -1
                ));
            } else {
                vibrator.vibrate(new long[]{0, 45, 35, 65}, -1);
            }
        } catch (Exception ignored) {
        }
    }

    private void applyGeminiSendTouch() {
        if (!(btnGeminiSend instanceof ImageButton)) {
            applyPressScale(btnGeminiSend);
            return;
        }

        ImageButton sendButton = (ImageButton) btnGeminiSend;
        sendButton.setImageResource(R.drawable.ic_send_outline);
        updateGeminiSendTint();
        sendButton.setOnTouchListener((v, event) -> {
            if (!v.isEnabled()) {
                return false;
            }
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(1.08f).scaleY(1.08f).alpha(0.62f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start();
                    break;
            }
            return false;
        });
    }

    private void setGeminiSendEnabled(boolean enabled) {
        if (btnGeminiSend == null) return;
        btnGeminiSend.setEnabled(enabled);
        btnGeminiSend.animate().cancel();
        btnGeminiSend.setAlpha(1f);
        btnGeminiSend.setScaleX(1f);
        btnGeminiSend.setScaleY(1f);
        updateGeminiSendTint();
    }

    private void updateGeminiSendTint() {
        if (btnGeminiSend instanceof ImageButton) {
            int color = btnGeminiSend.isEnabled() ? Color.parseColor("#FF111111") : Color.parseColor("#FF9E9E9E");
            ((ImageButton) btnGeminiSend).setColorFilter(color);
        }
    }

    private void fadeGeminiSendIcon(ImageButton sendButton, int iconResId) {
        sendButton.animate().cancel();
        sendButton.animate()
                .alpha(0f)
                .setDuration(70)
                .withEndAction(() -> {
                    sendButton.setImageResource(iconResId);
                    sendButton.animate().alpha(1f).setDuration(120).start();
                })
                .start();
    }

    private void handleGeminiSendClick() {
        if (isGeminiSending) return;

        long now = System.currentTimeMillis();
        if (pendingGeminiSingleTapSend != null
                && now - geminiSendLastClickTime <= GEMINI_DOUBLE_TAP_WINDOW_MS) {
            cancelPendingGeminiSingleTap();
            geminiSendClickCount = 0;
            hideGeminiCommandMenu();
            submitWebViewTextAsGeminiPrompt();
            return;
        }

        geminiSendLastClickTime = now;
        geminiSendClickCount = 1;
        cancelPendingGeminiSingleTap();
        pendingGeminiSingleTapSend = () -> {
            pendingGeminiSingleTapSend = null;
            geminiSendClickCount = 0;
            geminiSendLastClickTime = 0;
            hideGeminiCommandMenu();
            submitGeminiPrompt();
        };
        mainHandler.postDelayed(pendingGeminiSingleTapSend, GEMINI_DOUBLE_TAP_WINDOW_MS);
    }

    private void cancelPendingGeminiSingleTap() {
        if (pendingGeminiSingleTapSend != null) {
            mainHandler.removeCallbacks(pendingGeminiSingleTapSend);
            pendingGeminiSingleTapSend = null;
        }
    }

    private void updateGeminiCommandMenu(String text) {
        if (!isGeminiChatVisible || geminiCommandMenu == null) return;
        String value = text == null ? "" : text;
        boolean shouldShow = geminiInput != null
                && geminiInput.hasFocus()
                && !isGeminiSending
                && shouldShowGeminiSlashCommands(value);
        geminiCommandMenu.setVisibility(shouldShow ? View.VISIBLE : View.GONE);
    }

    private boolean shouldShowGeminiSlashCommands(String text) {
        String value = text == null ? "" : text;
        if (value.isEmpty()) return false;
        int cursor = geminiInput == null ? value.length() : Math.max(0, geminiInput.getSelectionStart());
        cursor = Math.min(cursor, value.length());
        int tokenStart = value.lastIndexOf(' ', Math.max(0, cursor - 1)) + 1;
        String token = value.substring(tokenStart, cursor).trim();
        return "/".equals(token);
    }

    private void hideGeminiCommandMenu() {
        if (geminiCommandMenu != null) {
            geminiCommandMenu.setVisibility(View.GONE);
        }
    }

    private void insertGeminiPhotoCommand() {
        if (geminiInput == null) return;
        geminiInput.setText("/foto ");
        geminiInput.setSelection(geminiInput.getText().length());
        hideGeminiCommandMenu();
        geminiInput.requestFocus();
        mainHandler.postDelayed(this::updateGeminiKeyboardAvoidance, 80);
    }

    private void submitGeminiPrompt() {
        if (isGeminiSending) return;

        String rawPrompt = geminiInput.getText().toString().trim();
        if (rawPrompt.isEmpty()) return;

        boolean sendPhoto = isGeminiPhotoCommand(rawPrompt);
        String prompt = sendPhoto ? normalizeGeminiPhotoPrompt(rawPrompt) : rawPrompt;
        if (prompt.isEmpty()) {
            prompt = "Analisis gambar WebView ini";
        }

        geminiInput.setText("");
        hideGeminiCommandMenu();
        addChatBubble(sendPhoto ? "/foto " + prompt : prompt, true, false);
        chatHistory.add(new GeminiClient.ChatMessage("user", prompt));

        isGeminiSending = true;
        geminiToolUseCount = 0;
        pendingToolWebViewText = null;
        setGeminiSendEnabled(false);

        if (geminiConfig == null) {
            queuedPromptForConfig = prompt;
            queuedPromptNeedsPhoto = sendPhoto;
            loadGeminiConfigIfNeeded();
            return;
        }

        if (sendPhoto) {
            pendingToolWebViewText = "";
            requestWebViewImage("Foto");
        } else {
            requestWebViewText(prompt);
        }
    }

    private boolean isGeminiPhotoCommand(String prompt) {
        String value = prompt == null ? "" : prompt.trim().toLowerCase();
        return value.equals("/foto") || value.startsWith("/foto ");
    }

    private String normalizeGeminiPhotoPrompt(String prompt) {
        if (prompt == null) return "";
        String value = prompt.trim();
        if (value.length() <= 5) return "";
        return value.substring(5).trim();
    }

    private void submitWebViewTextAsGeminiPrompt() {
        if (isGeminiSending) return;

        if (geminiInput != null) {
            geminiInput.setText("");
        }
        hideGeminiCommandMenu();
        isGeminiSending = true;
        geminiToolUseCount = 0;
        pendingToolWebViewText = null;
        setGeminiSendEnabled(false);

        if (geminiConfig == null) {
            queuedWebViewPromptRequest = true;
            loadGeminiConfigIfNeeded();
            return;
        }

        requestWebViewTextAsPrompt();
    }

    private void loadGeminiConfigIfNeeded() {
        if (geminiConfig != null) {
            setGeminiStatus("Siap");
            return;
        }
        if (isGeminiConfigLoading) {
            setGeminiStatus("Config...");
            return;
        }

        isGeminiConfigLoading = true;
        setGeminiStatus("Config...");
        GeminiConfigProvider.fetch(this, new GeminiConfigProvider.Callback() {
            @Override
            public void onSuccess(GeminiConfigProvider.Config config) {
                geminiConfig = config;
                isGeminiConfigLoading = false;
                setGeminiStatus("Siap");

                if (queuedWebViewPromptRequest) {
                    queuedWebViewPromptRequest = false;
                    requestWebViewTextAsPrompt();
                } else if (queuedPromptForConfig != null) {
                    String prompt = queuedPromptForConfig;
                    boolean needsPhoto = queuedPromptNeedsPhoto;
                    queuedPromptForConfig = null;
                    queuedPromptNeedsPhoto = false;
                    if (needsPhoto) {
                        pendingToolWebViewText = "";
                        requestWebViewImage("Foto");
                    } else {
                        requestWebViewText(prompt);
                    }
                }
            }

            @Override
            public void onFailure(String errorType) {
                isGeminiConfigLoading = false;
                setGeminiStatus("Gagal");

                if (queuedWebViewPromptRequest) {
                    queuedWebViewPromptRequest = false;
                    finishGeminiSending();
                    addChatBubble("Config Gemini gagal dimuat: " + readableGeminiError(errorType), false, true);
                } else if (queuedPromptForConfig != null) {
                    queuedPromptForConfig = null;
                    queuedPromptNeedsPhoto = false;
                    removeLastUserHistory();
                    finishGeminiSending();
                    addChatBubble("Config Gemini gagal dimuat: " + readableGeminiError(errorType), false, true);
                }
            }
        });
    }

    private void requestWebViewText(String prompt) {
        pendingWebViewPrompt = prompt;
        pendingWebViewTextMode = WEBVIEW_TEXT_MODE_CONTEXT;
        setGeminiStatus("Konteks...");

        Intent intent = new Intent(ACTION_GET_WEBVIEW_TEXT);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);

        pendingWebViewTimeout = () -> {
            if (pendingWebViewPrompt == null) return;

            pendingWebViewPrompt = null;
            pendingWebViewTimeout = null;
            addChatBubble("Konteks halaman tidak tersedia, jawaban dibuat dari chat saja.", false, true);
            requestGeminiAnswer("", true);
        };
        mainHandler.postDelayed(pendingWebViewTimeout, 1500);
    }

    private void requestWebViewTextAsPrompt() {
        pendingWebViewPrompt = "webview_text_prompt";
        pendingWebViewTextMode = WEBVIEW_TEXT_MODE_PROMPT;
        setGeminiStatus("Salin teks");

        Intent intent = new Intent(ACTION_GET_WEBVIEW_TEXT);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);

        pendingWebViewTimeout = () -> {
            if (pendingWebViewPrompt == null) return;

            pendingWebViewPrompt = null;
            pendingWebViewTextMode = WEBVIEW_TEXT_MODE_CONTEXT;
            pendingWebViewTimeout = null;
            addChatBubble("Teks WebView tidak tersedia", false, true);
            setGeminiStatus("Gagal");
            finishGeminiSending();
        };
        mainHandler.postDelayed(pendingWebViewTimeout, 1500);
    }

    private void requestGeminiAnswer(String webViewText, boolean contextMissing) {
        requestGeminiAnswer(webViewText, contextMissing, null);
    }

    private void requestGeminiAnswer(
            String webViewText,
            boolean contextMissing,
            WebViewSnapshotStore.Snapshot imageSnapshot
    ) {
        if (geminiConfig == null) {
            removeLastUserHistory();
            finishGeminiSending();
            addChatBubble("Config Gemini belum tersedia.", false, true);
            return;
        }

        pendingToolWebViewText = webViewText == null ? "" : webViewText;
        setGeminiStatus(imageSnapshot == null ? (contextMissing ? "Tanpa konteks" : "Menjawab...") : "Lihat foto...");
        if (pendingGeminiIndicator == null) {
            showPendingGeminiIndicator();
        }
        java.util.List<WebViewSnapshotStore.Snapshot> imageList = null;
        if (imageSnapshot != null) {
            imageList = new java.util.ArrayList<>();
            imageList.add(imageSnapshot);
        }
        GeminiClient.generate(
                geminiConfig,
                new ArrayList<>(chatHistory),
                pendingToolWebViewText,
                AppSettings.getAiPrompt(this),
                imageList,
                geminiToolUseCount,
                new GeminiClient.Callback() {
            @Override
            public void onSuccess(String text) {
                removePendingGeminiIndicator();
                chatHistory.add(new GeminiClient.ChatMessage("model", text));
                addGeminiAnswerBubble(text);
                setGeminiStatus("Siap");
                finishGeminiSending();
            }

            @Override
            public void onFailure(String errorType) {
                removePendingGeminiIndicator();
                removeLastUserHistory();
                addChatBubble("Gemini gagal membalas: " + readableGeminiError(errorType), false, true);
                setGeminiStatus("Gagal");
                finishGeminiSending();
            }
        });
    }

    private void requestWebViewImage(String status) {
        setGeminiStatus(status);
        Intent intent = new Intent(ACTION_GET_WEBVIEW_IMAGE);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);

        if (pendingWebViewImageTimeout != null) {
            mainHandler.removeCallbacks(pendingWebViewImageTimeout);
        }
        pendingWebViewImageTimeout = () -> {
            pendingWebViewImageTimeout = null;
            removePendingGeminiIndicator();
            addChatBubble("Gambar WebView tidak tersedia", false, true);
            setGeminiStatus("Gagal");
            finishGeminiSending();
        };
        mainHandler.postDelayed(pendingWebViewImageTimeout, 1800);
    }

    private void handleWebViewImageResult(String status) {
        if (pendingWebViewImageTimeout == null || !isGeminiSending) return;
        mainHandler.removeCallbacks(pendingWebViewImageTimeout);
        pendingWebViewImageTimeout = null;

        if (!"ok".equals(status)) {
            removePendingGeminiIndicator();
            addChatBubble("Gagal mengambil gambar WebView", false, true);
            setGeminiStatus("Gagal");
            finishGeminiSending();
            return;
        }

        WebViewSnapshotStore.Snapshot snapshot = WebViewSnapshotStore.getLatest();
        if (snapshot == null) {
            removePendingGeminiIndicator();
            addChatBubble("Gambar WebView kosong", false, true);
            setGeminiStatus("Gagal");
            finishGeminiSending();
            return;
        }

        requestGeminiAnswer(pendingToolWebViewText == null ? "" : pendingToolWebViewText, false, snapshot);
    }

    private void finishGeminiSending() {
        cancelPendingGeminiSingleTap();
        if (pendingWebViewImageTimeout != null) {
            mainHandler.removeCallbacks(pendingWebViewImageTimeout);
            pendingWebViewImageTimeout = null;
        }
        if (pendingWebViewTimeout != null) {
            mainHandler.removeCallbacks(pendingWebViewTimeout);
            pendingWebViewTimeout = null;
        }
        pendingWebViewPrompt = null;
        pendingToolWebViewText = null;
        pendingWebViewTextMode = WEBVIEW_TEXT_MODE_CONTEXT;
        queuedWebViewPromptRequest = false;
        geminiToolUseCount = 0;
        isGeminiSending = false;
        setGeminiSendEnabled(true);
    }

    private void removeLastUserHistory() {
        int lastIndex = chatHistory.size() - 1;
        if (lastIndex >= 0 && "user".equals(chatHistory.get(lastIndex).role)) {
            chatHistory.remove(lastIndex);
        }
    }

    private void addChatBubble(String text, boolean fromUser, boolean isError) {
        TextView bubble = createChatTextView(text, fromUser, isError);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, dp(4), 0, dp(4));
        lp.gravity = fromUser ? Gravity.END : Gravity.START;
        geminiMessagesContainer.addView(bubble, lp);
        scrollGeminiToBottom();
    }

    private void scrollGeminiToBottom() {
        if (geminiScrollView == null) return;
        geminiScrollView.post(() -> geminiScrollView.fullScroll(View.FOCUS_DOWN));
    }

    private void setupGeminiKeyboardAvoidance() {
        if (menuContainerView == null || keyboardLayoutListener != null) return;
        keyboardLayoutListener = this::updateGeminiKeyboardAvoidance;
        menuContainerView.getViewTreeObserver().addOnGlobalLayoutListener(keyboardLayoutListener);
    }

    private void updateGeminiKeyboardAvoidance() {
        if (menuContainerView == null || menuCard == null || geminiInput == null) return;
        if (!isGeminiChatVisible || menuContainerView.getVisibility() != View.VISIBLE || isMenuAnimating) {
            resetGeminiKeyboardAvoidance(true);
            return;
        }

        Rect visibleFrame = new Rect();
        menuContainerView.getWindowVisibleDisplayFrame(visibleFrame);
        int rootHeight = menuContainerView.getRootView().getHeight();
        if (rootHeight <= 0) {
            rootHeight = screenHeight;
        }

        int[] rootLocation = new int[2];
        int[] inputLocation = new int[2];
        int[] cardLocation = new int[2];
        menuContainerView.getLocationOnScreen(rootLocation);
        geminiInput.getLocationOnScreen(inputLocation);
        menuCard.getLocationOnScreen(cardLocation);

        int keyboardHeight = Math.max(0, rootLocation[1] + rootHeight - visibleFrame.bottom);
        boolean keyboardVisible = keyboardHeight > dp(120);
        int desiredLift = 0;

        if (keyboardVisible) {
            int inputBottomInsideCard = inputLocation[1] - cardLocation[1] + geminiInput.getHeight();
            int projectedInputBottom = rootLocation[1] + Math.round(menuBaseTranslationY) + inputBottomInsideCard;
            int overlap = projectedInputBottom + dp(18) - visibleFrame.bottom;
            desiredLift = Math.max(0, overlap + dp(18));
        } else if (geminiInput.hasFocus()) {
            desiredLift = dp(170);
        }

        int maxLift = Math.max(0, Math.round(menuBaseTranslationY) - dp(18));
        desiredLift = Math.min(desiredLift, maxLift);
        applyGeminiKeyboardLift(desiredLift, true);
        if (desiredLift > 0) {
            scrollGeminiToBottom();
        }
    }

    private void resetGeminiKeyboardAvoidance(boolean animated) {
        applyGeminiKeyboardLift(0, animated);
    }

    private void applyGeminiKeyboardLift(int lift, boolean animated) {
        if (menuCard == null) return;
        int safeLift = Math.max(0, lift);
        float targetY = menuBaseTranslationY - safeLift;
        if (currentGeminiKeyboardLift == safeLift && Math.abs(menuCard.getTranslationY() - targetY) < 1f) {
            return;
        }
        currentGeminiKeyboardLift = safeLift;
        menuCard.animate().cancel();
        if (!animated) {
            menuCard.setTranslationY(targetY);
            return;
        }
        menuCard.animate()
                .translationY(targetY)
                .setDuration(180)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private TextView createChatTextView(String text, boolean fromUser, boolean isError) {
        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(11);
        bubble.setTextColor(Color.parseColor(isError ? "#8A1F11" : "#333333"));
        bubble.setPadding(dp(9), dp(7), dp(9), dp(7));
        bubble.setMaxWidth(dp(126));

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(10));
        if (isError) {
            background.setColor(Color.parseColor("#FFEBEE"));
        } else {
            background.setColor(Color.parseColor(fromUser ? "#E3F2FD" : "#F3F4F6"));
        }
        bubble.setBackground(background);
        return bubble;
    }

    private void fadeContent(View viewToHide, View viewToShow) {
        viewToShow.setVisibility(View.VISIBLE);
        viewToShow.setAlpha(0f);
        viewToHide.animate()
                .alpha(0f)
                .setDuration(120)
                .withEndAction(() -> {
                    viewToHide.setVisibility(View.GONE);
                    viewToShow.animate().alpha(1f).setDuration(160).start();
                })
                .start();
    }

    private void setGeminiStatus(String text) {
        geminiStatusText.setText(text);
    }

    private void showPendingGeminiIndicator() {
        removePendingGeminiIndicator();
        LinearLayout row = createGeminiIndicatorRow(null);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(4), 0, dp(4));
        pendingGeminiIndicator = (LoopingVideoView) row.getChildAt(0);
        geminiMessagesContainer.addView(row, rowLp);
        pendingGeminiIndicator.playLoop();
        geminiScrollView.post(() -> geminiScrollView.fullScroll(View.FOCUS_DOWN));
    }

    private void removePendingGeminiIndicator() {
        if (pendingGeminiIndicator == null) return;
        pendingGeminiIndicator.pauseAtStart();
        View parent = (View) pendingGeminiIndicator.getParent();
        if (parent != null && parent.getParent() == geminiMessagesContainer) {
            geminiMessagesContainer.removeView(parent);
        }
        pendingGeminiIndicator = null;
    }

    private void addGeminiAnswerBubble(String text) {
        TextView bubble = createChatTextView(text, false, false);
        LinearLayout row = createGeminiIndicatorRow(bubble);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(4), 0, dp(4));
        geminiMessagesContainer.addView(row, rowLp);
        LoopingVideoView indicator = (LoopingVideoView) row.getChildAt(0);
        indicator.pauseAtStart();
        geminiScrollView.post(() -> geminiScrollView.fullScroll(View.FOCUS_DOWN));
    }

    private LinearLayout createGeminiIndicatorRow(View answerBubble) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);

        LoopingVideoView indicator = new LoopingVideoView(this);
        indicator.setVideoResource(R.raw.gemini_answer, false);
        LinearLayout.LayoutParams indicatorLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        indicatorLp.setMargins(0, dp(4), dp(6), dp(4));
        row.addView(indicator, indicatorLp);

        if (answerBubble != null) {
            row.addView(answerBubble);
        }
        return row;
    }

    private void setupLoopingVideo(LoopingVideoView videoView, int rawResId, boolean autoStart) {
        if (videoView == null) return;
        videoView.setVideoResource(rawResId, autoStart);
    }

    private String readableGeminiError(String errorType) {
        if ("invalid_license".equals(errorType)) return "lisensi tidak valid";
        if ("missing_api_key".equals(errorType)) return "API key belum tersedia";
        if ("gemini_error".equals(errorType)) return "respons server tidak valid";
        if ("empty_response".equals(errorType)) return "jawaban kosong";
        if ("network_error".equals(errorType)) return "koneksi bermasalah";
        return errorType == null ? "error tidak dikenal" : errorType;
    }

    private void setMenuFocusable(boolean focusable) {
        if (menuParams == null) return;
        int nextFlags = focusable ? 0 : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        if (menuParams.flags == nextFlags) return;

        menuParams.flags = nextFlags;
        if (menuContainerView != null && menuContainerView.getWindowToken() != null) {
            windowManager.updateViewLayout(menuContainerView, menuParams);
        }
    }

    private void hideKeyboard() {
        try {
            geminiInput.clearFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(geminiInput.getWindowToken(), 0);
            }
        } catch (Exception ignored) {
        }
    }

    private void showFloatTutorialIfNeeded() {
        if (isGeminiChatVisible || isScaleVisible || hasTutorialBeenShown(KEY_FLOAT_TUTORIAL_SHOWN)) {
            return;
        }
        menuContainerView.post(() -> {
            if (isGeminiChatVisible || isScaleVisible || hasTutorialBeenShown(KEY_FLOAT_TUTORIAL_SHOWN)) {
                return;
            }
            View closeDot = menuContainerView.findViewById(R.id.btnMenuCloseDot);
            View btnCopy = menuContainerView.findViewById(R.id.btnToolCopy);
            View btnAuto = menuContainerView.findViewById(R.id.btnToolAuto);
            View btnScale = menuContainerView.findViewById(R.id.btnToolScale);
            View btnAI = menuContainerView.findViewById(R.id.btnToolAI);

            TutorialHighlightView.Step copyStep = buildTutorialStep(
                    btnCopy, true,
                    "Salin",
                    "Salin untuk menyalin teks yang terlihat di halaman ujian",
                    "Ketuk popup untuk lanjut"
            );
            TutorialHighlightView.Step autoStep = buildTutorialStep(
                    btnAuto, true,
                    "Auto",
                    "Auto untuk otomatis mengerjakan ujian",
                    "Ketuk popup untuk lanjut"
            );
            TutorialHighlightView.Step scaleStep = buildTutorialStep(
                    btnScale, true,
                    "Scale",
                    "Scale untuk mengatur ukuran dari halaman ujian",
                    "Ketuk popup untuk lanjut"
            );
            TutorialHighlightView.Step geminiStep = buildTutorialStep(
                    btnAI, true,
                    "Gemini",
                    "Gemini untuk membuka obrolan yang terhubung langsung dengan AI",
                    "Ketuk popup untuk lanjut"
            );
            TutorialHighlightView.Step closeStep = buildTutorialStep(
                    closeDot == null ? morphMenuContent : closeDot,
                    false,
                    "Tutup Bubble",
                    "Titik merah menutup float bubble dari layar saat alat tidak dibutuhkan",
                    "Ketuk popup untuk selesai"
            );
            showHighlightTutorial(KEY_FLOAT_TUTORIAL_SHOWN, copyStep, autoStep, scaleStep, geminiStep, closeStep);
        });
    }

    private void showGeminiTutorialIfNeeded() {
        if (!isGeminiChatVisible || hasTutorialBeenShown(KEY_GEMINI_TUTORIAL_SHOWN)) {
            return;
        }
        menuContainerView.post(() -> {
            if (!isGeminiChatVisible || hasTutorialBeenShown(KEY_GEMINI_TUTORIAL_SHOWN)) {
                return;
            }
            TutorialHighlightView.Step inputStep = buildTutorialStep(
                    geminiInput,
                    true,
                    "Input Gemini",
                    "Tulis pertanyaan lalu tekan tombol kirim",
                    "Ketuk popup untuk lanjut"
            );
            TutorialHighlightView.Step sendStep = buildTutorialStep(
                    btnGeminiSend,
                    false,
                    "Kirim Langsung",
                    "Ketuk tombol kirim secara cepat untuk otomatis menanyakan pertanyaan halaman ujian",
                    "Ketuk popup untuk selesai"
            );
            showHighlightTutorial(KEY_GEMINI_TUTORIAL_SHOWN, inputStep, sendStep);
        });
    }

    private void showScaleTutorialIfNeeded() {
        if (!isScaleVisible || hasTutorialBeenShown(KEY_SCALE_TUTORIAL_SHOWN)) {
            return;
        }
        menuContainerView.post(() -> {
            if (!isScaleVisible || hasTutorialBeenShown(KEY_SCALE_TUTORIAL_SHOWN)) {
                return;
            }
            View slider = menuContainerView.findViewById(R.id.scaleSlider);
            if (slider == null) return;
            TutorialHighlightView.Step sliderStep = buildTutorialStep(
                    slider,
                    true,
                    "Atur Scale",
                    "Tarik slider ini ke atas untuk mengatur ukuran halaman ujian",
                    "Ketuk popup untuk selesai"
            );
            showHighlightTutorial(KEY_SCALE_TUTORIAL_SHOWN, sliderStep);
        });
    }

    private boolean hasTutorialBeenShown(String key) {
        SharedPreferences prefs = getSharedPreferences(TUTORIAL_PREF, MODE_PRIVATE);
        return prefs.getBoolean(key, false);
    }

    private void markTutorialShown(String key) {
        getSharedPreferences(TUTORIAL_PREF, MODE_PRIVATE)
                .edit()
                .putBoolean(key, true)
                .apply();
    }

    private TutorialHighlightView.Step buildTutorialStep(
            View target,
            boolean bar,
            String title,
            String body,
            String hint
    ) {
        int[] rootLocation = new int[2];
        int[] targetLocation = new int[2];
        menuContainerView.getLocationOnScreen(rootLocation);
        target.getLocationOnScreen(targetLocation);

        float centerX = targetLocation[0] - rootLocation[0] + (target.getWidth() / 2f);
        float centerY = targetLocation[1] - rootLocation[1] + (target.getHeight() / 2f);
        if (bar) {
            return new TutorialHighlightView.Step(
                    centerX,
                    centerY,
                    Math.max(dp(34), target.getWidth() + dp(18)),
                    Math.max(dp(34), target.getHeight() + dp(18)),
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

    private void showHighlightTutorial(
            String prefKey,
            TutorialHighlightView.Step... steps
    ) {
        if (menuContainerView == null || menuContainerView.getVisibility() != View.VISIBLE) return;
        if (!(menuContainerView instanceof FrameLayout)) return;
        dismissTutorialOverlay(false);

        FrameLayout root = (FrameLayout) menuContainerView;
        TutorialHighlightView overlay = new TutorialHighlightView(this, () -> {
            markTutorialShown(prefKey);
            dismissTutorialOverlay(false);
        }, true, steps);
        tutorialOverlayView = overlay;
        root.addView(overlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        overlay.start();
    }

    private void dismissTutorialOverlay(boolean animated) {
        if (tutorialOverlayView == null || menuContainerView == null) return;
        View overlay = tutorialOverlayView;
        tutorialOverlayView = null;
        Runnable remove = () -> {
            try {
                ViewGroup parent = (ViewGroup) overlay.getParent();
                if (parent != null) parent.removeView(overlay);
            } catch (Exception ignored) {
            }
        };
        if (!animated) {
            remove.run();
            return;
        }
        overlay.animate().alpha(0f).setDuration(120).withEndAction(remove).start();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void snapToEdge() {
        int currentX = bubbleParams.x;
        int middleX = screenWidth / 2;
        int targetX = (currentX < middleX) ? 0 : screenWidth - bubbleView.getWidth();

        ValueAnimator animator = ValueAnimator.ofInt(currentX, targetX);
        animator.setDuration(300);
        animator.setInterpolator(new OvershootInterpolator(1.0f));
        animator.addUpdateListener(animation -> {
            bubbleParams.x = (int) animation.getAnimatedValue();
            if (bubbleView.getWindowToken() != null) {
                windowManager.updateViewLayout(bubbleView, bubbleParams);
            }
        });
        animator.start();
    }

    private int getActiveMenuWidth() {
        if (isGeminiKeyGuideVisible) {
            return Math.min(screenWidth - dp(32), dp(420));
        }
        return dp(180);
    }

    private int getActiveMenuHeight() {
        if (isGeminiKeyGuideVisible) {
            return dp(272);
        }
        return dp(300);
    }

    private void resizeMenuToActiveTarget() {
        if (menuCard == null) return;
        ViewGroup.LayoutParams params = menuCard.getLayoutParams();
        int targetWidth = getActiveMenuWidth();
        int targetHeight = getActiveMenuHeight();
        float density = getResources().getDisplayMetrics().density;
        float edgeMargin = 16 * density;
        float verticalEdgeMargin = 72 * density;
        float targetX = menuCard.getTranslationX();
        float targetY = menuCard.getTranslationY();
        if (targetX + targetWidth > screenWidth - edgeMargin) {
            targetX = screenWidth - targetWidth - edgeMargin;
        }
        if (targetX < edgeMargin) {
            targetX = edgeMargin;
        }
        if (targetY + targetHeight > screenHeight - verticalEdgeMargin) {
            targetY = screenHeight - targetHeight - verticalEdgeMargin;
        }
        if (targetY < verticalEdgeMargin) {
            targetY = verticalEdgeMargin;
        }
        params.width = targetWidth;
        params.height = targetHeight;
        menuCard.setLayoutParams(params);
        menuCard.animate()
                .translationX(targetX)
                .translationY(targetY)
                .setDuration(180)
                .start();
        menuBaseTranslationY = targetY;
    }

    private void openMenu() {
        if (isMenuAnimating || menuContainerView.getVisibility() == View.VISIBLE) return;
        isMenuAnimating = true;
        cancelBubblePresencePulse();
        setBubbleVisibleVisual();
        bubbleView.animate().cancel();
        bubbleView.setAlpha(1f);
        bubbleView.setVisibility(View.VISIBLE);
        menuContainerView.setVisibility(View.VISIBLE);
        setMenuFocusable(isGeminiChatVisible || isGeminiKeyGuideVisible);

        if (isGeminiKeyGuideVisible) {
            morphMenuContent.setVisibility(View.GONE);
            geminiChatContent.setVisibility(View.GONE);
            if (scaleContent != null) scaleContent.setVisibility(View.GONE);
            geminiKeyGuideContent.setVisibility(View.VISIBLE);
            geminiKeyGuideContent.setAlpha(0f);
        } else if (isGeminiChatVisible) {
            morphMenuContent.setVisibility(View.GONE);
            if (scaleContent != null) scaleContent.setVisibility(View.GONE);
            if (geminiKeyGuideContent != null) geminiKeyGuideContent.setVisibility(View.GONE);
            geminiChatContent.setVisibility(View.VISIBLE);
            geminiChatContent.setAlpha(0f);
        } else if (isScaleVisible) {
            morphMenuContent.setVisibility(View.GONE);
            geminiChatContent.setVisibility(View.GONE);
            if (geminiKeyGuideContent != null) geminiKeyGuideContent.setVisibility(View.GONE);
            scaleContent.setVisibility(View.VISIBLE);
            scaleContent.setAlpha(0f);
        } else {
            if (scaleContent != null) scaleContent.setVisibility(View.GONE);
            geminiChatContent.setVisibility(View.GONE);
            if (geminiKeyGuideContent != null) geminiKeyGuideContent.setVisibility(View.GONE);
            morphMenuContent.setVisibility(View.VISIBLE);
            morphMenuContent.setAlpha(0f);
        }

        float density = getResources().getDisplayMetrics().density;
        
        int menuWidth = getActiveMenuWidth();
        int menuHeight = getActiveMenuHeight();
        
        // Kompensasi layout_margin="2dp" pada bubbleView agar tidak blink
        int marginPx = (int) (2 * density);
        int initialSize = bubbleSize - (2 * marginPx);

        float startX = bubbleParams.x + marginPx;
        float startY = bubbleParams.y + marginPx;

        // Target dengan margin agar kotak tidak menempel ke tepi layar.
        int edgeMargin = (int) (16 * density);
        int verticalEdgeMargin = (int) (72 * density);
        float targetX;
        if (bubbleParams.x > screenWidth / 2) {
            targetX = screenWidth - menuWidth - edgeMargin;
        } else {
            targetX = edgeMargin;
        }

        float targetY = bubbleParams.y;
        if (targetY < verticalEdgeMargin) targetY = verticalEdgeMargin;
        if (targetY + menuHeight > screenHeight - verticalEdgeMargin) {
            targetY = screenHeight - menuHeight - verticalEdgeMargin;
        }

        // Reset state awal (berupa bulat seukuran bubble)
        menuCard.setTranslationX(startX);
        menuCard.setTranslationY(startY);
        menuBaseTranslationY = startY;
        currentGeminiKeyboardLift = 0;
        menuCard.setRadius(initialSize / 2f);
        menuCard.setCardElevation(4 * density); // samakan dengan bubble awal
        
        android.view.ViewGroup.LayoutParams params = menuCard.getLayoutParams();
        params.width = initialSize;
        params.height = initialSize;
        menuCard.setLayoutParams(params);

        morphBubbleIcon.setAlpha(0f);
        morphMenuContent.setAlpha(0f);

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        menuAnimator = animator;
        animator.setDuration(250); // Dipercepat sedikit
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator());

        final float finalTargetX = targetX;
        final float finalTargetY = targetY;
        final float cornerTarget = 24 * density; // Sudut melengkung yang lebih elegan
        final float cornerStart = initialSize / 2f;

        animator.addUpdateListener(anim -> {
            float fraction = anim.getAnimatedFraction();
            
            params.width = (int) (initialSize + (menuWidth - initialSize) * fraction);
            params.height = (int) (initialSize + (menuHeight - initialSize) * fraction);
            menuCard.setLayoutParams(params);
            
            menuCard.setTranslationX(startX + (finalTargetX - startX) * fraction);
            menuCard.setTranslationY(startY + (finalTargetY - startY) * fraction);
            
            menuCard.setRadius(cornerStart - ((cornerStart - cornerTarget) * fraction));
            menuCard.setCardElevation((4 * density) + ((4 * density) * fraction)); // 4dp ke 8dp
            
            // Ikon bubble asli tetap diam dan hanya fade out; kartu menu yang morph di belakangnya.
            if (fraction < 0.5f) {
                bubbleView.setAlpha(1f - (fraction * 2f));
            } else {
                bubbleView.setAlpha(0f);
                morphBubbleIcon.setAlpha(0f);
                if (isGeminiKeyGuideVisible) geminiKeyGuideContent.setAlpha((fraction - 0.5f) * 2f);
                else if (isGeminiChatVisible) geminiChatContent.setAlpha((fraction - 0.5f) * 2f);
                else if (isScaleVisible) scaleContent.setAlpha((fraction - 0.5f) * 2f);
                else morphMenuContent.setAlpha((fraction - 0.5f) * 2f);
            }
        });

        // Pastikan final state diset tegas untuk mencegah blink di akhir
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (suppressMenuAnimatorEnd) return;
                params.width = menuWidth;
                params.height = menuHeight;
                menuCard.setLayoutParams(params);
                menuCard.setTranslationX(finalTargetX);
                menuCard.setTranslationY(finalTargetY);
                menuBaseTranslationY = finalTargetY;
                currentGeminiKeyboardLift = 0;
                menuCard.setRadius(cornerTarget);
                morphBubbleIcon.setAlpha(0f);
                bubbleView.setAlpha(1f);
                bubbleView.setVisibility(View.GONE);
                if (isGeminiKeyGuideVisible) geminiKeyGuideContent.setAlpha(1f);
                else if (isGeminiChatVisible) geminiChatContent.setAlpha(1f);
                else if (isScaleVisible) scaleContent.setAlpha(1f);
                else morphMenuContent.setAlpha(1f);
                isMenuAnimating = false;
                if (menuAnimator == animation) {
                    menuAnimator = null;
                }
                if (isGeminiKeyGuideVisible) {
                    setMenuFocusable(true);
                } else if (isGeminiChatVisible) {
                    updateGeminiKeyboardAvoidance();
                    showGeminiTutorialIfNeeded();
                } else if (!isScaleVisible) {
                    showFloatTutorialIfNeeded();
                }
            }
        });

        animator.start();
    }

    private void closeMenu() {
        if (isMenuAnimating || menuContainerView.getVisibility() != View.VISIBLE) return;
        if (isGeminiKeyGuideVisible && geminiKeyGuideContent != null && geminiKeyGuideContent.getAlpha() > 0.05f) {
            isMenuAnimating = true;
            dismissTutorialOverlay(false);
            hideKeyboard();
            setMenuFocusable(false);
            resetGeminiKeyboardAvoidance(false);
            geminiKeyGuideContent.animate().cancel();
            geminiKeyGuideContent.animate()
                    .alpha(0f)
                    .setDuration(110)
                    .withEndAction(() -> {
                        isMenuAnimating = false;
                        closeMenu();
                    })
                    .start();
            return;
        }
        isMenuAnimating = true;
        dismissTutorialOverlay(false);
        if (isGeminiKeyGuideVisible) {
            hideKeyboard();
            setMenuFocusable(false);
        } else if (isGeminiChatVisible) {
            hideGeminiCommandMenu();
            cancelPendingGeminiSingleTap();
            hideKeyboard();
            setMenuFocusable(false);
        }
        resetGeminiKeyboardAvoidance(false);

        float density = getResources().getDisplayMetrics().density;
        int marginPx = (int) (2 * density);
        int finalSize = bubbleSize - (2 * marginPx);

        float startX = menuCard.getTranslationX();
        float targetX = bubbleParams.x + marginPx;

        float startY = menuCard.getTranslationY();
        float targetY = bubbleParams.y + marginPx;
        
        android.view.ViewGroup.LayoutParams params = menuCard.getLayoutParams();
        int menuWidth = Math.max(params.width, finalSize);
        int menuHeight = Math.max(params.height, finalSize);
        bubbleView.animate().cancel();
        bubbleView.setAlpha(0f);
        bubbleView.setVisibility(View.VISIBLE);
        morphBubbleIcon.setAlpha(0f);

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        menuAnimator = animator;
        animator.setDuration(250); // Dipercepat
        animator.setInterpolator(new android.view.animation.AccelerateInterpolator());

        final float cornerStart = 24 * density;
        final float cornerTarget = finalSize / 2f;

        animator.addUpdateListener(anim -> {
            float fraction = anim.getAnimatedFraction();
            
            params.width = (int) (menuWidth - (menuWidth - finalSize) * fraction);
            params.height = (int) (menuHeight - (menuHeight - finalSize) * fraction);
            menuCard.setLayoutParams(params);
            
            menuCard.setTranslationX(startX + (targetX - startX) * fraction);
            menuCard.setTranslationY(startY + (targetY - startY) * fraction);
            
            menuCard.setRadius(cornerStart + ((cornerTarget - cornerStart) * fraction));
            menuCard.setCardElevation((8 * density) - ((4 * density) * fraction)); // 8dp ke 4dp
            
            // Fast cross-fade reversed
            if (fraction < 0.5f) {
                if (isGeminiKeyGuideVisible) geminiKeyGuideContent.setAlpha(1f - (fraction * 2f));
                else if (isGeminiChatVisible) geminiChatContent.setAlpha(1f - (fraction * 2f));
                else if (isScaleVisible) scaleContent.setAlpha(1f - (fraction * 2f));
                else morphMenuContent.setAlpha(1f - (fraction * 2f));
                morphBubbleIcon.setAlpha(0f);
            } else {
                if (isGeminiKeyGuideVisible) geminiKeyGuideContent.setAlpha(0f);
                else if (isGeminiChatVisible) geminiChatContent.setAlpha(0f);
                else if (isScaleVisible) scaleContent.setAlpha(0f);
                else morphMenuContent.setAlpha(0f);
                bubbleView.setAlpha((fraction - 0.5f) * 2f);
                morphBubbleIcon.setAlpha(0f);
            }
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (suppressMenuAnimatorEnd) return;
                // Sembunyikan menu persis saat bubble asli muncul agar tidak blink
                menuContainerView.setVisibility(View.GONE);
                bubbleView.setVisibility(View.VISIBLE);
                bubbleView.setAlpha(1f);
                currentGeminiKeyboardLift = 0;
                if (isGeminiKeyGuideVisible && !preferGeminiKeyGuideOnBubble) {
                    isGeminiKeyGuideVisible = false;
                }
                if (stopAfterMenuClose) {
                    stopAfterMenuClose = false;
                    stopSelf();
                    return;
                }
                showBubblePresencePulse(false);
                isMenuAnimating = false;
                if (menuAnimator == animation) {
                    menuAnimator = null;
                }
            }
        });

        animator.start();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(webViewTextReceiver);
        } catch (Exception ignored) {
        }
        if (pendingWebViewTimeout != null) {
            mainHandler.removeCallbacks(pendingWebViewTimeout);
            pendingWebViewTimeout = null;
        }
        cancelPendingGeminiSingleTap();
        if (menuAnimator != null) {
            menuAnimator.cancel();
            menuAnimator = null;
        }
        cancelBubblePresencePulse();
        hideDiscardZone();
        if (keyboardLayoutListener != null && menuContainerView != null) {
            try {
                ViewTreeObserver observer = menuContainerView.getViewTreeObserver();
                if (observer.isAlive()) {
                    observer.removeOnGlobalLayoutListener(keyboardLayoutListener);
                }
            } catch (Exception ignored) {
            }
            keyboardLayoutListener = null;
        }
        if (bubbleView != null && bubbleView.getWindowToken() != null) {
            windowManager.removeView(bubbleView);
        }
        if (discardZoneView != null && discardZoneView.getWindowToken() != null) {
            windowManager.removeView(discardZoneView);
        }
        if (menuContainerView != null && menuContainerView.getWindowToken() != null) {
            windowManager.removeView(menuContainerView);
        }
    }
}
