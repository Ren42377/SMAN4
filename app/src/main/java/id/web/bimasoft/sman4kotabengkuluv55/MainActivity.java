package id.web.bimasoft.sman4kotabengkuluv55;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.StyleSpan;
import android.text.util.Linkify;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public final class MainActivity extends AppCompatActivity {
    private static final String DEFAULT_URL = "https://cbt-smanpa.sch.id/";
    private static final String PREF_NAME = "url";
    private static final String PREF_KEY_URL = "url";
    private static final String PREF_TUTORIAL_NAME = "main_tutorial";
    private static final String PREF_KEY_TOOLS_TUTORIAL_SHOWN = "tools_tutorial_v2_shown";
    private static final String WHATSAPP_NUMBER = "6285668269648";

    private View loadingContainer;
    private View licenseContainer;
    private View permissionContainer;     // screen izin overlay
    private View notificationContainer;  // screen izin notifikasi
    private View installerContainer;     // screen izin installer
    private View mainContainer;
    private ImageButton mainSettingsButton;
    private View mainSettingsPulseRing;
    private ValueAnimator mainSettingsPulseAnimator;
    private ValueAnimator mainSettingsReturnAnimator;
    private boolean settingsReturnHintPending;
    private boolean mainSettingsReturnHintRunning;
    private boolean updateCheckStarted;
    private boolean broadcastCheckStarted;
    private boolean toolsReceiverRegistered;
    private View offlineBadge;
    private AlertDialog updateDialog;
    private UpdateChecker.UpdateInfo pendingUpdateInfo;
    private boolean updateDownloadStarted;
    private ProgressBar updateProgressBar;
    private TextView updateStatusText;
    private Button updatePermissionButton;
    private View updatePulseView;
    private View updateArrowView;
    private ValueAnimator updatePulseAnimator;
    private java.io.File pendingUpdateApkFile;
    private boolean updateInstallerLaunched;
    private boolean updateInstallerRetryQueued;

    // License UI
    private EditText licenseEditText;
    private Button verifyLicenseBtn;
    private TextView licenseErrorText;

    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ActivityResultLauncher<Intent> overlayPermissionLauncher;
    private ActivityResultLauncher<Intent> installPermissionLauncher;
    private ActivityResultLauncher<Intent> installerPermissionLauncher;
    private ActivityResultLauncher<Intent> updateInstallerLauncher;

    private final BroadcastReceiver toolsReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            switch (intent.getAction()) {
                case ToolsNotificationHelper.ACTION_FLOAT_TOOLS:
                    Intent floatIntent = new Intent(context, FloatingBubbleService.class);
                    floatIntent.setAction(FloatingBubbleService.ACTION_RESET_BUBBLE);
                    context.startService(floatIntent);
                    break;
                case ToolsNotificationHelper.ACTION_CLOSE_TOOLS:
                    ToolsNotificationHelper.cancel(MainActivity.this);
                    break;
                case SettingsActivity.ACTION_REFRESH_SETTINGS:
                    ToolsNotificationHelper.show(MainActivity.this);
                    break;
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        loadingContainer      = findViewById(R.id.loadingContainer);
        licenseContainer      = findViewById(R.id.licenseContainer);
        permissionContainer   = findViewById(R.id.permissionContainer);
        notificationContainer = findViewById(R.id.notificationContainer);
        installerContainer    = findViewById(R.id.installerContainer);
        mainContainer         = findViewById(R.id.mainContainer);
        setupMainActionBar();
        startService(new Intent(this, CleanupService.class));

        Button masukButton       = findViewById(R.id.masukBtn);
        EditText urlEditText     = findViewById(R.id.urlEditText);
        TextView urlLabel        = findViewById(R.id.masukkanURLTextView);
        Button grantOverlayBtn   = findViewById(R.id.grantPermissionBtn);
        Button grantNotifBtn     = findViewById(R.id.grantNotifBtn);
        Button grantInstallerBtn = findViewById(R.id.grantInstallerBtn);
        offlineBadge             = findViewById(R.id.offlineBadge);

        // License UI
        licenseEditText  = findViewById(R.id.licenseEditText);
        verifyLicenseBtn = findViewById(R.id.verifyLicenseBtn);
        licenseErrorText = findViewById(R.id.licenseErrorText);
        applyLicenseInputTheme();
        applyStartupPermissionTheme();

        // Auto-format license input with hyphens
        licenseEditText.addTextChangedListener(new android.text.TextWatcher() {
            private boolean isFormatting;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (isFormatting) return;
                isFormatting = true;

                String oldText = s.toString();
                // Hanya ambil angka
                String digits = oldText.replaceAll("[^\\d]", "");

                // Format: XXXX-XXXX-XXXX-XXXX
                StringBuilder formatted = new StringBuilder();
                for (int i = 0; i < digits.length(); i++) {
                    if (i > 0 && i % 4 == 0) {
                        formatted.append("-");
                    }
                    formatted.append(digits.charAt(i));
                }

                String newText = formatted.toString();
                if (!oldText.equals(newText)) {
                    int selection = licenseEditText.getSelectionEnd();
                    int diff = newText.length() - oldText.length();
                    licenseEditText.setText(newText);
                    
                    int newSelection = selection + diff;
                    if (newSelection < 0) newSelection = 0;
                    if (newSelection > newText.length()) newSelection = newText.length();
                    licenseEditText.setSelection(newSelection);
                }

                isFormatting = false;
            }
        });

        String savedUrl = getSharedPreferences(PREF_NAME, MODE_PRIVATE).getString(PREF_KEY_URL, DEFAULT_URL);
        if (savedUrl == null || savedUrl.trim().isEmpty()) {
            savedUrl = DEFAULT_URL;
        }

        urlEditText.setVisibility(View.GONE);
        urlLabel.setVisibility(View.GONE);
        urlEditText.setText(savedUrl);

        masukButton.setOnClickListener(view -> openExam(urlEditText.getText().toString()));
        if (mainSettingsButton != null) {
            mainSettingsButton.setOnClickListener(view -> openMainSettings());
        }

        // Launcher POST_NOTIFICATIONS (Android 13+)
        // Dipanggil saat tombol di notificationContainer ditekan
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), isGranted -> {
                    Log.i("ARIA", "Notif permission result: " + isGranted);
                    proceedToPermissionFlow();
                });

        // Launcher SYSTEM_ALERT_WINDOW (overlay)
        // Setelah user kembali dari Settings, animasi ke layar notifikasi
        overlayPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Log.i("ARIA", "Overlay permission result, canDraw=" + Settings.canDrawOverlays(this));
                    if (Settings.canDrawOverlays(this)) {
                        proceedToPermissionFlow();
                    }
                    // Jika overlay masih belum diberikan, permissionContainer tetap tampil
                });

        installPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Log.i("ARIA", "Install permission result, canInstall=" + UpdateChecker.canInstallPackages(this));
                    continuePendingUpdateIfPermissionGranted();
                });

        updateInstallerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Log.i("ARIA", "Update installer closed, result=" + result.getResultCode());
                    if (pendingUpdateApkFile != null && updateDialog != null) {
                        retryUpdateInstallerIfNeeded();
                    }
                });

        // Tombol di layar overlay → minta izin overlay dulu
        grantOverlayBtn.setOnClickListener(v -> requestOverlayIfNeeded());

        // Tombol di layar notifikasi → minta izin notifikasi
        grantNotifBtn.setOnClickListener(v -> requestNotifIfNeeded());

        // Tombol di layar installer → minta izin installer
        grantInstallerBtn.setOnClickListener(v -> requestInstallerIfNeeded());

        // Launcher izin installer
        installerPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Log.i("ARIA", "Installer permission result, canInstall=" + UpdateChecker.canInstallPackages(this));
                    proceedToPermissionFlow();
                });

        // Tombol verifikasi lisensi
        verifyLicenseBtn.setOnClickListener(v -> doVerifyLicense());
        licenseEditText.setOnEditorActionListener((v, actionId, event) -> {
            boolean isDoneAction = actionId == EditorInfo.IME_ACTION_DONE
                    || actionId == EditorInfo.IME_ACTION_GO
                    || actionId == EditorInfo.IME_ACTION_SEND;
            boolean isEnterUp = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_UP;
            if (isDoneAction || isEnterUp) {
                hideKeyboard(licenseEditText);
                doVerifyLicense();
                return true;
            }
            return false;
        });

        // Mulai animasi motion graphics pada icon
        startMotionGraphics();
        registerToolsReceiver();

        // Cek langsung jika lisensi dan izin sudah lengkap (Bypass Loading Screen)
        String cachedKey = LicenseChecker.getCachedLicense(this);
        if (cachedKey != null && hasAllPermissions()) {
            loadingContainer.setVisibility(View.GONE);
            mainContainer.setVisibility(View.VISIBLE);
            mainContainer.setAlpha(1f);
            updateMainSettingsButtonVisibility();
            ToolsNotificationHelper.show(this);
            checkUpdateOnce();
            
            // Cek ulang lisensi secara diam-diam di background
            verifyLicenseInBackground(cachedKey);
        } else {
            // Mulai loading animasi awal jika ada izin/lisensi yang belum selesai
            new Handler(Looper.getMainLooper()).postDelayed(this::checkAndProceed, 1500);
        }
    }

    @Override
    protected void onDestroy() {
        stopUpdatePulse();
        super.onDestroy();
        if (toolsReceiverRegistered) {
            try {
                unregisterReceiver(toolsReceiver);
            } catch (Exception ignored) {
            }
            toolsReceiverRegistered = false;
        }
        if (isFinishing()) {
            ToolsNotificationHelper.cancelAll(this);
            stopService(new Intent(this, FloatingBubbleService.class));
            stopService(new Intent(this, CleanupService.class));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateMainSettingsButtonVisibility();
        updateOfflineBadge();
        if (settingsReturnHintPending
                && mainContainer != null
                && mainContainer.getVisibility() == View.VISIBLE
                && AppSettings.isMainSettingsEntryHidden(this)) {
            settingsReturnHintPending = false;
            playMainSettingsReturnHint();
        }
        if (mainContainer != null && mainContainer.getVisibility() == View.VISIBLE) {
            ToolsNotificationHelper.show(this);
        }
        continuePendingUpdateIfPermissionGranted();
        retryUpdateInstallerIfNeeded();
    }

    /** Cek ulang lisensi di background. Jika dicabut, tendang user keluar. */
    private void verifyLicenseInBackground(String key) {
        LicenseChecker.verify(this, key, new LicenseChecker.OnLicenseResult() {
            @Override
            public void onSuccess() {
                Log.d("ARIA", "Background license check: VALID");
            }

            @Override
            public void onFailure(String errorType) {
                // Jika jaringan error, biarkan karena bisa jadi user mode offline
                // Tapi jika invalid/mismatch, berarti ditarik admin
                if (!"network_error".equals(errorType)) {
                    Log.w("ARIA", "Background license check: REVOKED (" + errorType + ")");
                    LicenseChecker.clearLicense(MainActivity.this);
                    
                    // Tendang user keluar ke layar lisensi
                    mainContainer.setVisibility(View.GONE);
                    permissionContainer.setVisibility(View.GONE);
                    notificationContainer.setVisibility(View.GONE);
                    loadingContainer.setVisibility(View.GONE);
                    updateMainSettingsButtonVisibility();
                    
                    licenseContainer.setAlpha(1f);
                    licenseContainer.setVisibility(View.VISIBLE);
                    showLicenseError("Lisensi Anda telah dicabut oleh Administrator");
                }
            }
        });
    }

    // ================================================================
    // LICENSE FLOW
    // ================================================================

    /**
     * Dipanggil setelah loading selesai.
     * Pertama cek lisensi, baru cek permission.
     */
    private void checkAndProceed() {
        String cachedKey = LicenseChecker.getCachedLicense(this);
        if (cachedKey == null) {
            lookupLicenseByDevice();
            return;
        }
        verifyCachedLicenseBeforePermission(cachedKey);
    }

    private void verifyCachedLicenseBeforePermission(String key) {
        LicenseChecker.verify(this, key, new LicenseChecker.OnLicenseResult() {
            @Override
            public void onSuccess() {
                proceedToPermissionFlow();
            }

            @Override
            public void onFailure(String errorType) {
                if ("network_error".equals(errorType)) {
                    proceedToPermissionFlow();
                    return;
                }

                LicenseChecker.clearLicense(MainActivity.this);
                showLicenseScreen();
                showLicenseError("Lisensi Anda telah dicabut oleh Administrator");
            }
        });
    }

    private void lookupLicenseByDevice() {
        LicenseChecker.findLicenseByDevice(this, new LicenseChecker.OnLicenseLookupResult() {
            @Override
            public void onFound(String licenseKey) {
                Log.d("ARIA", "License lookup by device: FOUND");
                proceedToPermissionFlow();
            }

            @Override
            public void onNotFound() {
                Log.d("ARIA", "License lookup by device: NOT_FOUND");
                showLicenseScreen();
            }

            @Override
            public void onFailure(String errorType) {
                Log.w("ARIA", "License lookup by device failed: " + errorType);
                showLicenseScreen();
                showLicenseError(getString(R.string.license_error_network));
            }
        });
    }

    /** Tampilkan layar input license key (dari loading) */
    private void showLicenseScreen() {
        crossfadeContainers(loadingContainer, licenseContainer);
    }

    /** Verifikasi license key yang diinput user */
    private void doVerifyLicense() {
        hideKeyboard(licenseEditText);
        String key = licenseEditText.getText().toString().trim();
        if (key.isEmpty()) {
            showLicenseError(getString(R.string.license_error_invalid));
            return;
        }

        // Disable UI saat verifikasi
        verifyLicenseBtn.setEnabled(false);
        verifyLicenseBtn.setText(R.string.license_verifying);
        licenseErrorText.setVisibility(View.GONE);

        LicenseChecker.activate(this, key, new LicenseChecker.OnLicenseResult() {
            @Override
            public void onSuccess() {
                verifyLicenseBtn.setEnabled(true);
                verifyLicenseBtn.setText(R.string.license_verify);
                onLicenseVerified();
            }

            @Override
            public void onFailure(String errorType) {
                verifyLicenseBtn.setEnabled(true);
                verifyLicenseBtn.setText(R.string.license_verify);

                switch (errorType) {
                    case "invalid_key":
                        showLicenseError(getString(R.string.license_error_invalid));
                        break;
                    case "device_mismatch":
                        showLicenseError(getString(R.string.license_error_device));
                        break;
                    default:
                        showLicenseError(getString(R.string.license_error_network));
                        break;
                }
            }
        });
    }

    private void showLicenseError(String message) {
        licenseErrorText.setText(message);
        licenseErrorText.setVisibility(View.VISIBLE);
        // Animasi shake ringan pada error text
        ObjectAnimator shake = ObjectAnimator.ofFloat(licenseErrorText, "translationX",
                0f, -10f, 10f, -10f, 10f, -5f, 5f, 0f);
        shake.setDuration(400);
        shake.start();
    }

    /** Dipanggil setelah lisensi berhasil diverifikasi */
    private void onLicenseVerified() {
        proceedToPermissionFlow();
    }

    /** Lanjut dari license screen ke permission flow */
    private void proceedToPermissionFlow() {
        if (hasAllPermissions()) {
            showMainContent();
        } else if (!Settings.canDrawOverlays(this)) {
            showPermissionScreen();
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            showNotificationScreen();
        } else if (!UpdateChecker.canInstallPackages(this)) {
            showInstallerScreen();
        } else {
            showMainContent();
        }
    }

    // ================================================================
    // PERMISSION FLOW (tidak berubah dari sebelumnya)
    // ================================================================

    private boolean hasAllPermissions() {
        boolean hasOverlay = Settings.canDrawOverlays(this);
        boolean hasNotif = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotif = ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        boolean hasInstaller = UpdateChecker.canInstallPackages(this);
        return hasOverlay && hasNotif && hasInstaller;
    }

    /** Buka Settings izin overlay. Dipanggil dari tombol di permissionContainer. */
    private void requestOverlayIfNeeded() {
        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            overlayPermissionLauncher.launch(intent);
        } else {
            proceedToPermissionFlow();
        }
    }

    /** Munculkan dialog izin notifikasi (Android 13+). Dipanggil dari tombol di notificationContainer. */
    private void requestNotifIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            boolean notifGranted = ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            if (!notifGranted) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        proceedToPermissionFlow();
    }

    /** Buka Settings izin installer */
    private void requestInstallerIfNeeded() {
        if (UpdateChecker.canInstallPackages(this)) {
            proceedToPermissionFlow();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));
            installerPermissionLauncher.launch(intent);
        } else {
            proceedToPermissionFlow();
        }
    }

    // --- ANIMATIONS & MOTION GRAPHICS ---

    /** Memberikan efek motion graphics (bouncy, floating) pada icon di setiap screen */
    private void startMotionGraphics() {
        try {
            View overlayIcon = ((ViewGroup) permissionContainer).getChildAt(0);
            View notifIcon = ((ViewGroup) notificationContainer).getChildAt(0);
            View licenseIcon = ((ViewGroup) licenseContainer).getChildAt(0);
            View installerIcon = ((ViewGroup) installerContainer).getChildAt(0);

            // 1. License Animation: Pulse + subtle rotation (keamanan)
            ObjectAnimator licenseAnim = ObjectAnimator.ofPropertyValuesHolder(
                    licenseIcon,
                    PropertyValuesHolder.ofFloat("scaleX", 1.0f, 1.08f, 1.0f),
                    PropertyValuesHolder.ofFloat("scaleY", 1.0f, 1.08f, 1.0f),
                    PropertyValuesHolder.ofFloat("rotation", 0f, -5f, 5f, 0f)
            );
            licenseAnim.setDuration(2000);
            licenseAnim.setRepeatCount(ValueAnimator.INFINITE);
            licenseAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            licenseAnim.start();

            // 2. Overlay Animation: Smooth continuous floating
            ObjectAnimator floatAnim = ObjectAnimator.ofFloat(overlayIcon, "translationY", 0f, -25f, 0f);
            floatAnim.setDuration(1500);
            floatAnim.setRepeatCount(ValueAnimator.INFINITE);
            floatAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            floatAnim.start();

            // 3. Notification Animation: Bouncy ringing bell effect
            ObjectAnimator ringAnim = ObjectAnimator.ofPropertyValuesHolder(
                    notifIcon,
                    PropertyValuesHolder.ofFloat("rotation", 0f, -20f, 20f, -10f, 10f, 0f),
                    PropertyValuesHolder.ofFloat("scaleX", 1.0f, 1.1f, 1.0f),
                    PropertyValuesHolder.ofFloat("scaleY", 1.0f, 1.1f, 1.0f)
            );
            ringAnim.setDuration(1800);
            ringAnim.setRepeatCount(ValueAnimator.INFINITE);
            ringAnim.setInterpolator(new OvershootInterpolator());
            ringAnim.start();

            // 4. Installer Animation: Bounce down (download feel)
            ObjectAnimator installerAnim = ObjectAnimator.ofPropertyValuesHolder(
                    installerIcon,
                    PropertyValuesHolder.ofFloat("translationY", 0f, 15f, -5f, 0f),
                    PropertyValuesHolder.ofFloat("scaleX", 1.0f, 1.05f, 0.95f, 1.0f),
                    PropertyValuesHolder.ofFloat("scaleY", 1.0f, 0.95f, 1.05f, 1.0f)
            );
            installerAnim.setDuration(1600);
            installerAnim.setRepeatCount(ValueAnimator.INFINITE);
            installerAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            installerAnim.start();

        } catch (Exception e) {
            Log.e("ARIA", "Failed to start motion graphics: " + e.getMessage());
        }
    }

    /** Tampilkan layar izin overlay */
    private void showPermissionScreen() {
        View currentVisible = getVisibleContainer();
        if (currentVisible != null) {
            crossfadeContainers(currentVisible, permissionContainer);
        } else {
            permissionContainer.setVisibility(View.VISIBLE);
            permissionContainer.setAlpha(1f);
        }
    }

    /** Tampilkan layar izin notifikasi */
    private void showNotificationScreen() {
        View currentVisible = getVisibleContainer();
        if (currentVisible != null) {
            crossfadeContainers(currentVisible, notificationContainer);
        } else {
            notificationContainer.setVisibility(View.VISIBLE);
            notificationContainer.setAlpha(1f);
        }
    }

    /** Tampilkan layar izin installer */
    private void showInstallerScreen() {
        resetStartupIcon(installerContainer);
        View currentVisible = getVisibleContainer();
        if (currentVisible != null) {
            crossfadeContainers(currentVisible, installerContainer);
        } else {
            installerContainer.setVisibility(View.VISIBLE);
            installerContainer.setAlpha(1f);
        }
    }

    private void resetStartupIcon(View container) {
        if (!(container instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) container;
        if (group.getChildCount() == 0) return;
        View icon = group.getChildAt(0);
        icon.setAlpha(1f);
        icon.setScaleX(1f);
        icon.setScaleY(1f);
        icon.setRotation(0f);
        icon.setTranslationX(0f);
        icon.setTranslationY(0f);
    }

    private void showMainContent() {
        View currentVisible = getVisibleContainer();
        if (currentVisible != null) {
            crossfadeContainers(currentVisible, mainContainer);
        } else {
            mainContainer.setVisibility(View.VISIBLE);
            mainContainer.setAlpha(1f);
        }
        updateMainSettingsButtonVisibility();
        updateOfflineBadge();
        ToolsNotificationHelper.show(this);
        checkUpdateOnce();
    }

    private void registerToolsReceiver() {
        if (toolsReceiverRegistered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(ToolsNotificationHelper.ACTION_FLOAT_TOOLS);
        filter.addAction(ToolsNotificationHelper.ACTION_CLOSE_TOOLS);
        filter.addAction(SettingsActivity.ACTION_REFRESH_SETTINGS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(toolsReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(toolsReceiver, filter);
        }
        toolsReceiverRegistered = true;
    }

    private void showToolsTutorialIfNeeded() {
        SharedPreferences prefs = getSharedPreferences(PREF_TUTORIAL_NAME, MODE_PRIVATE);
        if (prefs.getBoolean(PREF_KEY_TOOLS_TUTORIAL_SHOWN, false)) return;

        prefs.edit().putBoolean(PREF_KEY_TOOLS_TUTORIAL_SHOWN, true).apply();
        if (mainSettingsButton == null) {
            return;
        }

        mainSettingsButton.post(() -> {
            ViewGroup decor = (ViewGroup) getWindow().getDecorView();
            int[] decorLocation = new int[2];
            int[] settingsLocation = new int[2];
            decor.getLocationOnScreen(decorLocation);
            mainSettingsButton.getLocationOnScreen(settingsLocation);

            float settingsCenterX = settingsLocation[0] - decorLocation[0] + (mainSettingsButton.getWidth() / 2f);
            float settingsCenterY = settingsLocation[1] - decorLocation[1] + (mainSettingsButton.getHeight() / 2f);
            float settingsRadius = Math.max(mainSettingsButton.getWidth(), mainSettingsButton.getHeight()) * 0.82f;

            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            TutorialHighlightView.Step settingsStep = new TutorialHighlightView.Step(
                    settingsCenterX,
                    settingsCenterY,
                    settingsRadius,
                    getString(R.string.tutorial_settings_title),
                    getString(R.string.tutorial_settings_desc),
                    getString(R.string.tutorial_next_hint)
            );
            int statusBarHeight = getStatusBarHighlightHeight();
            TutorialHighlightView.Step notificationStep = new TutorialHighlightView.Step(
                    screenWidth / 2f,
                    statusBarHeight / 2f,
                    screenWidth - dp(16),
                    statusBarHeight + dp(18),
                    getString(R.string.tutorial_notification_title),
                    getString(R.string.tutorial_notification_desc),
                    getString(R.string.tutorial_finish_hint)
            );

            TutorialHighlightView overlay = new TutorialHighlightView(this, () -> {
                if (decor.indexOfChild(overlayHolder[0]) >= 0) {
                    decor.removeView(overlayHolder[0]);
                }
            }, settingsStep, notificationStep);
            overlayHolder[0] = overlay;
            decor.addView(overlay, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
            overlay.start();
        });
    }

    private final TutorialHighlightView[] overlayHolder = new TutorialHighlightView[1];

    private int getStatusBarHighlightHeight() {
        int statusBarHeight = 0;
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            statusBarHeight = getResources().getDimensionPixelSize(resourceId);
        }
        return Math.max(dp(32), statusBarHeight);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void checkUpdateOnce() {
        if (updateCheckStarted) return;
        updateCheckStarted = true;
        UpdateChecker.check(this, new UpdateChecker.CheckCallback() {
            @Override
            public void onUpdateAvailable(UpdateChecker.UpdateInfo updateInfo) {
                showUpdateDownloadDialog(updateInfo);
            }

            @Override
            public void onNoUpdate() {
                checkBroadcastOnce();
            }
        });
    }

    private void showUpdateDownloadDialog(UpdateChecker.UpdateInfo updateInfo) {
        if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
            return;
        }

        pendingUpdateInfo = updateInfo;
        updateDownloadStarted = false;
        View dialogView = buildUpdateDialogView(updateInfo);

        updateDialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();
        updateDialog.setOnDismissListener(dialog -> {
            stopUpdatePulse();
            updateDialog = null;
            pendingUpdateInfo = null;
            pendingUpdateApkFile = null;
            updateInstallerLaunched = false;
            updateInstallerRetryQueued = false;
            updateProgressBar = null;
            updateStatusText = null;
            updatePermissionButton = null;
            updatePulseView = null;
            updateArrowView = null;
        });
        updateDialog.show();
        Window window = updateDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        startUpdatePulse();
        refreshUpdatePermissionUi();
        continuePendingUpdateIfPermissionGranted();
    }

    private View buildUpdateDialogView(UpdateChecker.UpdateInfo updateInfo) {
        View root = LayoutInflater.from(this).inflate(R.layout.dialog_update, null, false);
        updatePulseView = root.findViewById(R.id.updatePulseRing);
        updateArrowView = root.findViewById(R.id.updateIconImage);
        TextView versionText = root.findViewById(R.id.updateVersionText);
        View changelogContainer = root.findViewById(R.id.updateChangelogContainer);
        TextView titleText = root.findViewById(R.id.updateTitleText);
        TextView changelogTitle = root.findViewById(R.id.updateChangelogTitle);
        TextView changelogText = root.findViewById(R.id.updateChangelogText);
        updateStatusText = root.findViewById(R.id.updateStatusText);
        updateProgressBar = root.findViewById(R.id.updateProgressBar);
        updatePermissionButton = root.findViewById(R.id.updatePermissionButton);
        applyUpdateDialogTheme(root, titleText, versionText, updateStatusText, changelogContainer, changelogTitle, changelogText);
        versionText.setText(getString(R.string.update_version_label, updateInfo.getVersionName()));
        String changelog = updateInfo.getChangelog();
        if (changelog == null || changelog.trim().isEmpty()) {
            changelogContainer.setVisibility(View.GONE);
        } else {
            changelogContainer.setVisibility(View.VISIBLE);
            changelogText.setText(formatRichMessage(changelog));
            changelogText.setMovementMethod(LinkMovementMethod.getInstance());
            changelogText.setHighlightColor(android.graphics.Color.TRANSPARENT);
        }
        updatePermissionButton.setOnClickListener(view -> requestInstallPermissionFromUpdateDialog());
        return root;
    }

    private void continuePendingUpdateIfPermissionGranted() {
        if (pendingUpdateInfo == null || updateDialog == null) return;
        refreshUpdatePermissionUi();
        if (UpdateChecker.canInstallPackages(this) && !updateDownloadStarted) {
            startUpdateDownload(pendingUpdateInfo);
        }
    }

    private void refreshUpdatePermissionUi() {
        if (updateStatusText == null || updatePermissionButton == null || updateProgressBar == null || pendingUpdateInfo == null) {
            return;
        }
        if (UpdateChecker.canInstallPackages(this)) {
            updatePermissionButton.setVisibility(View.GONE);
            updateProgressBar.setVisibility(View.VISIBLE);
            if (!updateDownloadStarted) {
                updateStatusText.setText(getString(R.string.update_permission_ready, pendingUpdateInfo.getVersionName()));
            }
        } else {
            updatePermissionButton.setVisibility(View.VISIBLE);
            updateProgressBar.setVisibility(View.GONE);
            updateStatusText.setText(getString(R.string.update_permission_required, pendingUpdateInfo.getVersionName()));
        }
    }

    private void requestInstallPermissionFromUpdateDialog() {
        if (UpdateChecker.canInstallPackages(this)) {
            continuePendingUpdateIfPermissionGranted();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));
            installPermissionLauncher.launch(intent);
        }
    }

    private void startUpdateDownload(UpdateChecker.UpdateInfo updateInfo) {
        updateDownloadStarted = true;
        if (updateStatusText != null) {
            updateStatusText.setText(getString(R.string.update_downloading_desc, updateInfo.getVersionName()));
        }
        if (updateProgressBar != null) {
            updateProgressBar.setVisibility(View.VISIBLE);
            updateProgressBar.setIndeterminate(true);
            updateProgressBar.setProgress(0);
        }

        UpdateChecker.download(this, updateInfo, new UpdateChecker.DownloadCallback() {
            @Override
            public void onProgress(int progress) {
                if (updateProgressBar != null) {
                    updateProgressBar.setIndeterminate(false);
                    updateProgressBar.setProgress(progress);
                }
                if (updateStatusText != null) {
                    updateStatusText.setText(getString(R.string.update_downloading_progress, progress));
                }
            }

            @Override
            public void onDownloaded(java.io.File apkFile) {
                pendingUpdateApkFile = apkFile;
                if (updateStatusText != null) {
                    updateStatusText.setText(getString(R.string.update_installing_desc));
                }
                if (updateProgressBar != null) {
                    updateProgressBar.setIndeterminate(true);
                }
                launchUpdateInstaller(apkFile);
            }

            @Override
            public void onFailed() {
                stopUpdatePulse();
                if (updateDialog != null) {
                    updateDialog.dismiss();
                }
                checkBroadcastOnce();
            }
        });
    }

    private void launchUpdateInstaller(java.io.File apkFile) {
        if (apkFile == null || !apkFile.exists()) return;
        if (!UpdateChecker.canInstallPackages(this)) {
            refreshUpdatePermissionUi();
            return;
        }
        updateInstallerLaunched = true;
        updateInstallerRetryQueued = false;
        Intent installIntent = UpdateChecker.createInstallIntent(this, apkFile);
        installIntent.removeFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        updateInstallerLauncher.launch(installIntent);
    }

    private void retryUpdateInstallerIfNeeded() {
        if (pendingUpdateApkFile == null
                || updateInstallerRetryQueued
                || updateDialog == null
                || !UpdateChecker.canInstallPackages(this)
                || !pendingUpdateApkFile.exists()) {
            return;
        }
        updateInstallerRetryQueued = true;
        if (updateStatusText != null) {
            updateStatusText.setText(getString(R.string.update_installer_retry));
        }
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            updateInstallerRetryQueued = false;
            if (pendingUpdateApkFile != null && updateInstallerLaunched && updateDialog != null) {
                launchUpdateInstaller(pendingUpdateApkFile);
            }
        }, 650);
    }

    private void startUpdatePulse() {
        if (updatePulseView == null || updatePulseAnimator != null) return;
        updatePulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        updatePulseAnimator.setDuration(760);
        updatePulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        updatePulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        updatePulseAnimator.addUpdateListener(animation -> {
            float phase = (float) animation.getAnimatedValue();
            float wave = phase <= 0.5f ? phase * 2f : (1f - phase) * 2f;
            float scale = 0.76f + (phase * 0.42f);
            updatePulseView.setScaleX(scale);
            updatePulseView.setScaleY(scale);
            updatePulseView.setAlpha(0.78f * (1f - phase));
            if (updateArrowView != null) {
                updateArrowView.setTranslationY(dp(5) * wave);
                float iconScale = 0.94f + (0.12f * wave);
                updateArrowView.setScaleX(iconScale);
                updateArrowView.setScaleY(iconScale);
            }
        });
        updatePulseAnimator.start();
    }

    private void stopUpdatePulse() {
        if (updatePulseAnimator != null) {
            updatePulseAnimator.cancel();
            updatePulseAnimator = null;
        }
    }

    private void checkBroadcastOnce() {
        if (broadcastCheckStarted) return;
        broadcastCheckStarted = true;
        BroadcastChecker.check(this, new BroadcastChecker.Callback() {
            @Override
            public void onNewBroadcast(BroadcastChecker.BroadcastMessage message) {
                if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                showBroadcastDialog(message);
            }

            @Override
            public void onNoNewBroadcast() {
                showToolsTutorialIfNeeded();
            }
        });
    }

    private void showBroadcastDialog(BroadcastChecker.BroadcastMessage message) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_broadcast, null, false);
        TextView titleView = content.findViewById(R.id.broadcastTitleText);
        TextView messageView = content.findViewById(R.id.broadcastMessageText);
        ScrollView messageScroll = content.findViewById(R.id.broadcastMessageScroll);
        ImageButton whatsapp = content.findViewById(R.id.broadcastWhatsappButton);
        TextView okButton = content.findViewById(R.id.broadcastOkButton);
        TextView holdHintText = content.findViewById(R.id.broadcastHoldHintText);
        View bellIcon = content.findViewById(R.id.broadcastBellIcon);
        String title = message.getTitle();
        titleView.setText(title == null || title.trim().isEmpty() ? getString(R.string.broadcast_title) : title.trim());
        applyBroadcastDialogTheme(content, titleView, messageView, whatsapp, okButton, bellIcon);

        // Animate bell icon
        if (bellIcon != null) {
            ObjectAnimator bellAnim = ObjectAnimator.ofPropertyValuesHolder(
                    bellIcon,
                    PropertyValuesHolder.ofFloat("rotation", 0f, -20f, 20f, -10f, 10f, 0f),
                    PropertyValuesHolder.ofFloat("scaleX", 1.0f, 1.15f, 1.0f),
                    PropertyValuesHolder.ofFloat("scaleY", 1.0f, 1.15f, 1.0f)
            );
            bellAnim.setDuration(1800);
            bellAnim.setRepeatCount(ValueAnimator.INFINITE);
            bellAnim.setInterpolator(new OvershootInterpolator());
            bellAnim.start();
        }

        String rawMessage = message.getMessage();
        messageView.setText(formatRichMessage(rawMessage));
        messageView.setMovementMethod(LinkMovementMethod.getInstance());
        messageView.setHighlightColor(android.graphics.Color.TRANSPARENT);
        if (isLongDialogText(rawMessage)) {
            ViewGroup.LayoutParams params = messageScroll.getLayoutParams();
            params.height = dp(230);
            messageScroll.setLayoutParams(params);
        }
        whatsapp.setOnClickListener(v -> openWhatsapp());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(content)
                .setCancelable(false)
                .create();
        okButton.setOnClickListener(v -> showBroadcastHoldHint(okButton, holdHintText));
        okButton.setOnLongClickListener(v -> {
            BroadcastChecker.markShown(MainActivity.this, message);
            dialog.dismiss();
            showToolsTutorialIfNeeded();
            return true;
        });
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setDimAmount(0.28f);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams();
            params.copyFrom(window.getAttributes());
            params.width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(34), dp(390));
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            window.setAttributes(params);
        }
        content.setScaleX(0.96f);
        content.setScaleY(0.96f);
        content.setAlpha(0f);
        content.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220)
                .setInterpolator(new OvershootInterpolator(0.9f))
                .start();
    }

    private boolean isLongDialogText(String text) {
        if (text == null) return false;
        String normalized = text.replace("\\n", "\n");
        return normalized.length() > 420 || normalized.split("\n", -1).length > 7;
    }

    private CharSequence formatRichMessage(String rawMessage) {
        String message = rawMessage == null ? "" : rawMessage.replace("\\n", "\n");
        SpannableStringBuilder builder = new SpannableStringBuilder();
        int index = 0;
        while (index < message.length()) {
            int startMarker = message.indexOf("**", index);
            if (startMarker < 0) {
                builder.append(message.substring(index));
                break;
            }

            int endMarker = message.indexOf("**", startMarker + 2);
            if (endMarker < 0) {
                builder.append(message.substring(index));
                break;
            }

            builder.append(message.substring(index, startMarker));
            int boldStart = builder.length();
            builder.append(message.substring(startMarker + 2, endMarker));
            builder.setSpan(
                    new StyleSpan(Typeface.BOLD),
                    boldStart,
                    builder.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            index = endMarker + 2;
        }
        Linkify.addLinks(builder, Linkify.WEB_URLS);
        return builder;
    }

    private void applyLicenseInputTheme() {
        if (licenseEditText == null) return;
        boolean night = isNightMode();
        licenseEditText.setTextColor(night ? Color.WHITE : Color.parseColor("#DD000000"));
        licenseEditText.setHintTextColor(night ? Color.parseColor("#99FFFFFF") : Color.parseColor("#66000000"));
        if (licenseErrorText != null) {
            licenseErrorText.setTextColor(night ? Color.parseColor("#FFFFB4AB") : Color.parseColor("#FFD32F2F"));
        }
    }

    private void showBroadcastHoldHint(View source, TextView hintText) {
        if (source != null) {
            source.performHapticFeedback(
                    android.view.HapticFeedbackConstants.VIRTUAL_KEY,
                    android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            );
        }
        if (hintText == null) return;
        hintText.animate().cancel();
        hintText.setVisibility(View.VISIBLE);
        hintText.setAlpha(0f);
        hintText.setTranslationY(-dp(4));
        hintText.setTranslationX(0f);
        hintText.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(140)
                .withEndAction(() -> {
                    ObjectAnimator shake = ObjectAnimator.ofFloat(hintText, "translationX",
                            0f, -dp(3), dp(3), -dp(2), dp(2), 0f);
                    shake.setDuration(220);
                    shake.start();
                })
                .start();
    }

    private void applyStartupPermissionTheme() {
        boolean night = isNightMode();
        int bg = night ? Color.parseColor("#FF121212") : Color.WHITE;
        int primary = night ? Color.parseColor("#FFE5E2E1") : Color.parseColor("#DD000000");
        int secondary = night ? Color.parseColor("#B3E5E2E1") : Color.parseColor("#99000000");
        int accent = night ? Color.parseColor("#FFC9BFFF") : Color.parseColor("#FF6200EE");
        View content = findViewById(android.R.id.content);
        if (content != null) content.setBackgroundColor(bg);
        applyContainerColors(licenseContainer, primary, secondary, accent);
        applyContainerColors(permissionContainer, primary, secondary, accent);
        applyContainerColors(notificationContainer, primary, secondary, accent);
        applyContainerColors(installerContainer, primary, secondary, accent);
    }

    private void applyContainerColors(View view, int primary, int secondary, int accent) {
        if (view == null) return;
        if (view instanceof ImageView) {
            ((ImageView) view).setColorFilter(accent);
        }
        if (view instanceof TextView && !(view instanceof Button)) {
            TextView textView = (TextView) view;
            textView.setTextColor(textView.getTextSize() >= dp(20) ? primary : secondary);
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyContainerColors(group.getChildAt(i), primary, secondary, accent);
            }
        }
    }

    private void applyUpdateDialogTheme(
            View root,
            TextView titleText,
            TextView versionText,
            TextView statusText,
            View changelogContainer,
            TextView changelogTitle,
            TextView changelogText
    ) {
        boolean night = isNightMode();
        int bg = night ? Color.parseColor("#FF1E1D1F") : Color.WHITE;
        int stroke = night ? Color.parseColor("#FF484551") : Color.parseColor("#FFD0D0D0");
        int card = night ? Color.parseColor("#FF1C1B1B") : Color.parseColor("#FFF7F7F7");
        int primary = night ? Color.parseColor("#FFE8E4EE") : Color.parseColor("#DD000000");
        int secondary = night ? Color.parseColor("#CCDAD6E2") : Color.parseColor("#99000000");
        int hint = night ? Color.parseColor("#9AC8C3CE") : Color.parseColor("#66000000");
        int link = night ? Color.parseColor("#FF7CB7FF") : Color.parseColor("#FF1A73E8");
        int accent = night ? Color.parseColor("#FF34D27A") : Color.parseColor("#FF2E7D32");
        int accentSoft = night ? Color.parseColor("#2234D27A") : Color.parseColor("#222E7D32");
        int iconBg = night ? Color.parseColor("#FF242925") : Color.parseColor("#FFEAF6EE");
        int iconStroke = night ? Color.parseColor("#FF34473B") : Color.parseColor("#6634D27A");

        root.setBackground(makeRoundRect(bg, stroke, dp(28), dp(1)));
        titleText.setTextColor(primary);
        versionText.setTextColor(hint);
        statusText.setTextColor(secondary);
        changelogContainer.setBackground(makeRoundRect(card, stroke, dp(18), dp(1)));
        changelogTitle.setTextColor(primary);
        changelogText.setTextColor(secondary);
        changelogText.setLinkTextColor(link);
        updatePermissionButton.setTextColor(night ? Color.parseColor("#FF101713") : Color.WHITE);
        updatePermissionButton.setBackground(makeRoundRect(accent, accent, dp(16), 0));
        if (updateProgressBar != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            updateProgressBar.setProgressTintList(ColorStateList.valueOf(accent));
            updateProgressBar.setIndeterminateTintList(ColorStateList.valueOf(accent));
            updateProgressBar.setProgressBackgroundTintList(ColorStateList.valueOf(accentSoft));
        }
        if (updatePulseView != null) {
            updatePulseView.setBackground(makeOval(accentSoft, Color.argb(102, Color.red(accent), Color.green(accent), Color.blue(accent)), dp(2)));
        }
        if (updateArrowView != null) {
            if (updateArrowView instanceof ImageView) {
                ((ImageView) updateArrowView).setColorFilter(accent);
            }
            if (updateArrowView.getParent() instanceof View) {
                ((View) updateArrowView.getParent()).setBackground(makeRoundRect(iconBg, iconStroke, dp(28), dp(1)));
            }
        }
    }

    private void applyBroadcastDialogTheme(
            View content,
            TextView titleView,
            TextView messageView,
            ImageButton whatsapp,
            TextView okButton,
            View bellIcon
    ) {
        boolean night = isNightMode();
        int bg = night ? Color.parseColor("#FF1C1B1B") : Color.WHITE;
        int stroke = night ? Color.parseColor("#FF484551") : Color.parseColor("#FFD0D0D0");
        int primary = night ? Color.parseColor("#FFE5E2E1") : Color.parseColor("#DD000000");
        int link = night ? Color.parseColor("#FF7CB7FF") : Color.parseColor("#FF1A73E8");
        int iconBg = night ? Color.parseColor("#FF2B2634") : Color.parseColor("#1A6200EE");
        int iconStroke = night ? Color.parseColor("#FF6B607A") : Color.parseColor("#446200EE");
        int okBg = night ? Color.parseColor("#FFC9BFFF") : Color.parseColor("#FF6200EE");
        int okText = night ? Color.parseColor("#FF19171D") : Color.WHITE;
        int waBg = night ? Color.parseColor("#FF1E3A2B") : Color.parseColor("#1A25D366");
        int waStroke = night ? Color.parseColor("#FF2E6B47") : Color.parseColor("#4425D366");

        content.setBackground(makeRoundRect(bg, stroke, dp(26), dp(1)));
        titleView.setTextColor(primary);
        messageView.setTextColor(primary);
        messageView.setLinkTextColor(link);
        okButton.setTextColor(okText);
        okButton.setBackground(makeRoundRect(okBg, okBg, dp(16), 0));
        whatsapp.setBackground(makeRoundRect(waBg, waStroke, dp(16), dp(1)));
        if (bellIcon != null && bellIcon.getParent() instanceof View) {
            ((View) bellIcon.getParent()).setBackground(makeRoundRect(iconBg, iconStroke, dp(23), dp(1)));
        }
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

    private GradientDrawable makeOval(int fill, int stroke, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(fill);
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, stroke);
        }
        return drawable;
    }

    private void hideKeyboard(View view) {
        if (view == null) return;
        view.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void openWhatsapp() {
        if (WHATSAPP_NUMBER.trim().isEmpty()) {
            Toast.makeText(this, R.string.whatsapp_number_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse("https://wa.me/" + WHATSAPP_NUMBER.trim()));
        startActivity(intent);
    }

    private void updateMainSettingsButtonVisibility() {
        if (mainSettingsButton == null) return;
        boolean isMainVisible = mainContainer != null
                && mainContainer.getVisibility() == View.VISIBLE;
        boolean isHiddenEntry = AppSettings.isMainSettingsEntryHidden(this);
        mainSettingsButton.setVisibility(isMainVisible ? View.VISIBLE : View.GONE);
        mainSettingsButton.setEnabled(isMainVisible);
        mainSettingsButton.setClickable(isMainVisible);
        if (isMainVisible && !isHiddenEntry) {
            startMainSettingsPulse();
        } else {
            stopMainSettingsPulse();
        }
        if (!mainSettingsReturnHintRunning) {
            mainSettingsButton.setAlpha(isHiddenEntry ? 0f : 1f);
        }
    }

    private void setupMainActionBar() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar == null) {
            mainSettingsButton = findViewById(R.id.mainSettingsButton);
            return;
        }
        actionBar.setDisplayShowTitleEnabled(false);
        actionBar.setDisplayShowCustomEnabled(true);
        actionBar.setCustomView(R.layout.layout_main_actionbar);
        View customView = actionBar.getCustomView();
        if (customView != null) {
            mainSettingsButton = customView.findViewById(R.id.mainSettingsButton);
            mainSettingsPulseRing = customView.findViewById(R.id.mainSettingsPulseRing);
        }
    }

    private void openMainSettings() {
        settingsReturnHintPending = true;
        AppSettings.hideMainSettingsEntry(this);
        updateMainSettingsButtonVisibility();
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void startMainSettingsPulse() {
        if (mainSettingsButton == null || mainSettingsPulseAnimator != null) return;
        mainSettingsPulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        mainSettingsPulseAnimator.setDuration(1100);
        mainSettingsPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        mainSettingsPulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        mainSettingsPulseAnimator.addUpdateListener(animation -> {
            float phase = (float) animation.getAnimatedValue();
            float iconScale = 0.88f + (float) Math.sin(phase * Math.PI) * 0.3f;
            mainSettingsButton.setScaleX(iconScale);
            mainSettingsButton.setScaleY(iconScale);

            if (mainSettingsPulseRing != null) {
                float ringScale = 0.65f + (phase * 1.1f);
                mainSettingsPulseRing.setScaleX(ringScale);
                mainSettingsPulseRing.setScaleY(ringScale);
                mainSettingsPulseRing.setAlpha((1f - phase) * 0.46f);
            }
        });
        mainSettingsPulseAnimator.start();
    }

    private void playMainSettingsReturnHint() {
        if (mainSettingsButton == null) return;
        if (mainSettingsReturnAnimator != null) {
            mainSettingsReturnAnimator.cancel();
        }
        mainSettingsReturnHintRunning = true;
        mainSettingsButton.setVisibility(View.VISIBLE);
        mainSettingsButton.setEnabled(true);
        mainSettingsButton.setClickable(true);
        mainSettingsReturnAnimator = ValueAnimator.ofFloat(0f, 1f);
        mainSettingsReturnAnimator.setDuration(900);
        mainSettingsReturnAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        mainSettingsReturnAnimator.addUpdateListener(animation -> {
            float phase = (float) animation.getAnimatedValue();
            mainSettingsButton.setAlpha(1f - phase);
            float iconScale = 1.16f - (phase * 0.16f);
            mainSettingsButton.setScaleX(iconScale);
            mainSettingsButton.setScaleY(iconScale);

            if (mainSettingsPulseRing != null) {
                float ringScale = 0.8f + (phase * 0.95f);
                mainSettingsPulseRing.setScaleX(ringScale);
                mainSettingsPulseRing.setScaleY(ringScale);
                mainSettingsPulseRing.setAlpha((1f - phase) * 0.34f);
            }
        });
        mainSettingsReturnAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mainSettingsReturnHintRunning = false;
                mainSettingsReturnAnimator = null;
                mainSettingsButton.setAlpha(0f);
                mainSettingsButton.setScaleX(1f);
                mainSettingsButton.setScaleY(1f);
                if (mainSettingsPulseRing != null) {
                    mainSettingsPulseRing.setAlpha(0f);
                    mainSettingsPulseRing.setScaleX(1f);
                    mainSettingsPulseRing.setScaleY(1f);
                }
            }
        });
        mainSettingsReturnAnimator.start();
    }

    private void stopMainSettingsPulse() {
        if (mainSettingsPulseAnimator != null) {
            mainSettingsPulseAnimator.cancel();
            mainSettingsPulseAnimator = null;
        }
        if (mainSettingsReturnAnimator != null) {
            mainSettingsReturnAnimator.cancel();
            mainSettingsReturnAnimator = null;
            mainSettingsReturnHintRunning = false;
        }
        if (mainSettingsButton != null) {
            mainSettingsButton.setScaleX(1f);
            mainSettingsButton.setScaleY(1f);
            mainSettingsButton.setAlpha(1f);
        }
        if (mainSettingsPulseRing != null) {
            mainSettingsPulseRing.setScaleX(1f);
            mainSettingsPulseRing.setScaleY(1f);
            mainSettingsPulseRing.setAlpha(0f);
        }
    }

    /** Cari container yang sedang visible */
    private View getVisibleContainer() {
        if (loadingContainer.getVisibility() == View.VISIBLE) return loadingContainer;
        if (licenseContainer.getVisibility() == View.VISIBLE) return licenseContainer;
        if (permissionContainer.getVisibility() == View.VISIBLE) return permissionContainer;
        if (notificationContainer.getVisibility() == View.VISIBLE) return notificationContainer;
        if (installerContainer.getVisibility() == View.VISIBLE) return installerContainer;
        return null;
    }

    private void crossfadeContainers(View viewToHide, View viewToShow) {
        if (viewToHide == viewToShow) return;
            if (viewToShow != mainContainer) {
            if (mainSettingsButton != null) {
                mainSettingsButton.setVisibility(View.GONE);
                mainSettingsButton.setEnabled(false);
                mainSettingsButton.setClickable(false);
                stopMainSettingsPulse();
            }
        }

        viewToShow.setAlpha(0f);
        viewToShow.setVisibility(View.VISIBLE);
        // Set awal posisi agak ke bawah untuk efek slide up
        viewToShow.setTranslationY(100f);

        viewToShow.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .setListener(null);

        viewToHide.animate()
                .alpha(0f)
                .translationY(-50f)
                .setDuration(400)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        viewToHide.setVisibility(View.GONE);
                        updateMainSettingsButtonVisibility();
                    }
                });
    }

    private void openExam(String url) {
        boolean offline = AppSettings.isOfflineMode(this);
        String targetUrl;
        if (offline) {
            targetUrl = "file:///android_asset/offline/simulasi.html";
        } else {
            targetUrl = url == null || url.trim().isEmpty() ? DEFAULT_URL : url.trim();
            SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
            editor.putString(PREF_KEY_URL, targetUrl);
            editor.apply();
        }
        Log.i("ARIA", "openExam: " + targetUrl + " (offline=" + offline + ")");

        Intent intent = new Intent(this, WebViewActivity.class);
        intent.putExtra(PREF_KEY_URL, targetUrl);
        startActivity(intent);
    }

    private void updateOfflineBadge() {
        if (offlineBadge == null) return;
        boolean isOffline = AppSettings.isOfflineMode(this);
        offlineBadge.setVisibility(isOffline ? View.VISIBLE : View.GONE);
    }
}
