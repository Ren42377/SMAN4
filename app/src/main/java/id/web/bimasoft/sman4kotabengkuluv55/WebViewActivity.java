package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;

public final class WebViewActivity extends AppCompatActivity {
    private static final String DEFAULT_URL = "https://cbt-smanpa.sch.id/";
    private static final String EXTRA_URL = "url";
    private static final boolean RECORDER_ENABLED = false;

    private static final String ACTION_COPY_TEXT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_COPY_TEXT";
    private static final String ACTION_SET_WEBVIEW_SCALE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_SET_WEBVIEW_SCALE";
    private static final String ACTION_GET_WEBVIEW_TEXT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_TEXT";
    private static final String ACTION_WEBVIEW_TEXT_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_TEXT_RESULT";
    private static final String ACTION_GET_WEBVIEW_IMAGE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_IMAGE";
    private static final String ACTION_WEBVIEW_IMAGE_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_IMAGE_RESULT";
    private static final String EXTRA_WEBVIEW_IMAGE_STATUS = "webview_image_status";
    private static final String EXTRA_WEBVIEW_TEXT = "webview_text";

    private TextView loadingTextView;
    private WebView myWebView;
    private WebViewSessionRecorder sessionRecorder;
    private int currentWebViewScale = 100;
    private boolean autoLoginTriggeredOnEntry = false;
    private boolean autoTokenRequestInFlight = false;
    private String lastAutoTokenSaveValue = "";
    private long lastAutoTokenSaveTime = 0L;

    private final BroadcastReceiver toolsReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            switch (intent.getAction()) {
                case ACTION_COPY_TEXT:
                    copyWebViewTextToClipboard();
                    break;
                case ToolsNotificationHelper.ACTION_FLOAT_TOOLS:
                    Intent floatIntent = new Intent(context, FloatingBubbleService.class);
                    floatIntent.setAction(FloatingBubbleService.ACTION_RESET_BUBBLE);
                    context.startService(floatIntent);
                    break;
                case ToolsNotificationHelper.ACTION_CLOSE_TOOLS:
                    ToolsNotificationHelper.cancel(WebViewActivity.this);
                    break;
                case SettingsActivity.ACTION_REFRESH_SETTINGS:
                    ToolsNotificationHelper.show(WebViewActivity.this);
                    injectAutoTokenScript();
                    break;
                case ACTION_SET_WEBVIEW_SCALE:
                    int scale = intent.getIntExtra("scale_value", 100);
                    currentWebViewScale = normalizeWebViewScale(scale);
                    applyWebViewScale();
                    break;
                case ACTION_GET_WEBVIEW_TEXT:
                    sendWebViewTextResult();
                    break;
                case ACTION_GET_WEBVIEW_IMAGE:
                    captureWebViewImage();
                    break;
                case FloatingBubbleService.ACTION_START_AUTO_SCRAPE:
                    runAutoScrape(intent.getIntExtra(FloatingBubbleService.EXTRA_AUTO_RUN_ID, -1));
                    break;
                case FloatingBubbleService.ACTION_APPLY_SINGLE_ANSWER:
                    int targetIndex = intent.getIntExtra("target_index", -1);
                    String answer = intent.getStringExtra("answer");
                    if (targetIndex >= 0 && answer != null) {
                        runApplySingleAnswer(targetIndex, answer);
                    }
                    break;
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_view);

        ActionBar supportActionBar = getSupportActionBar();
        if (supportActionBar != null) {
            supportActionBar.hide();
        }

        myWebView = findViewById(R.id.myWebView);
        loadingTextView = findViewById(R.id.loadingTextView);

        String targetUrl = getTargetUrl();
        boolean isOfflineFile = targetUrl.startsWith("file://");
        if (RECORDER_ENABLED && !isOfflineFile) {
            sessionRecorder = WebViewSessionRecorder.start(this, targetUrl);
        }
        WebView.setWebContentsDebuggingEnabled(false);
        configureWebView(myWebView, isOfflineFile);
        myWebView.loadUrl(targetUrl);

        // Register BroadcastReceiver for notification actions
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_COPY_TEXT);
        filter.addAction(ToolsNotificationHelper.ACTION_FLOAT_TOOLS);
        filter.addAction(ToolsNotificationHelper.ACTION_CLOSE_TOOLS);
        filter.addAction(SettingsActivity.ACTION_REFRESH_SETTINGS);
        filter.addAction(ACTION_SET_WEBVIEW_SCALE);
        filter.addAction(ACTION_GET_WEBVIEW_TEXT);
        filter.addAction(ACTION_GET_WEBVIEW_IMAGE);
        filter.addAction(FloatingBubbleService.ACTION_START_AUTO_SCRAPE);
        filter.addAction(FloatingBubbleService.ACTION_APPLY_SINGLE_ANSWER);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(toolsReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(toolsReceiver, filter);
        }

        // Mulai CleanupService agar notifikasi dihapus jika aplikasi ditutup paksa
        startService(new Intent(this, CleanupService.class));

        GeminiConfigProvider.prefetch(this);
    }

    @Override
    protected void onDestroy() {
        if (sessionRecorder != null) {
            sessionRecorder.requestSnapshot("activity_destroy");
            sessionRecorder.close();
            sessionRecorder = null;
        }
        super.onDestroy();
        try {
            unregisterReceiver(toolsReceiver);
        } catch (Exception e) {
            // ignore
        }
    }

    private void configureWebView(WebView webView, boolean isOfflineFile) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (isOfflineFile) {
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowUniversalAccessFromFileURLs(true);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        webView.addJavascriptInterface(new JSBridge(), "JSBridge");
        webView.addJavascriptInterface(new StealthTouchBridge(), "StealthTouchBridge");
        webView.addJavascriptInterface(new AutoTokenBridge(), "AutoTokenBridge");
        if (isOfflineFile) {
            webView.addJavascriptInterface(new OfflineSimBridge(this), "OfflineSimBridge");
        }
        if (sessionRecorder != null) {
            sessionRecorder.setSnapshotRequester(reason -> {
                if (myWebView == null) return;
                myWebView.post(() -> requestRecorderSnapshot(reason));
            });
        }
        webView.setWebChromeClient(new android.webkit.WebChromeClient() {
            @Override
            public boolean onConsoleMessage(android.webkit.ConsoleMessage consoleMessage) {
                if (RECORDER_ENABLED && consoleMessage.message().startsWith("RECORDER_EVENT::")) {
                    if (sessionRecorder != null) {
                        sessionRecorder.recordEventRaw(consoleMessage.message().substring(16));
                    }
                    return true;
                }
                return super.onConsoleMessage(consoleMessage);
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return false;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (sessionRecorder != null) {
                    WebResourceResponse response = sessionRecorder.intercept(request);
                    if (response != null) {
                        return response;
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @SuppressWarnings("deprecation")
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                if (sessionRecorder != null) {
                    sessionRecorder.recordLegacyRequest(url);
                }
                return super.shouldInterceptRequest(view, url);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                view.evaluateJavascript(buildStealthScript(), null);
                if (sessionRecorder != null) {
                    sessionRecorder.onPageStarted(url);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                view.evaluateJavascript(buildStealthScript(), null);
                myWebView.setVisibility(View.VISIBLE);
                loadingTextView.setVisibility(View.GONE);
                applyWebViewScale();
                injectAutoTokenScript();
                if (sessionRecorder != null) {
                    injectRecorderScript();
                    sessionRecorder.onPageFinished(url, view.getTitle());
                }
                if (!autoLoginTriggeredOnEntry) {
                    autoLoginTriggeredOnEntry = true;
                    myWebView.postDelayed(() -> runAutoLogin(), 350);
                }
            }
        });
    }

    private void injectRecorderScript() {
        if (myWebView == null || sessionRecorder == null) return;
        myWebView.evaluateJavascript(sessionRecorder.buildInjectionScript(), null);
    }

    private void requestRecorderSnapshot(String reason) {
        if (myWebView == null || sessionRecorder == null) return;
        myWebView.evaluateJavascript(sessionRecorder.buildSnapshotScript(), value -> {
            if (sessionRecorder == null) return;
            sessionRecorder.saveSnapshot(decodeEvaluatedText(value), reason);
        });
    }

    private void applyWebViewScale() {
        if (myWebView == null) return;

        float targetScale = currentWebViewScale / 100f;
        
        // Ensure webview has a parent layout
        View parent = (View) myWebView.getParent();
        if (parent == null) return;
        
        int parentWidth = parent.getWidth();
        int parentHeight = parent.getHeight();
        
        // If parent hasn't been laid out yet, defer the scaling
        if (parentWidth == 0 || parentHeight == 0) {
            myWebView.post(this::applyWebViewScale);
            return;
        }

        // Adjust layout parameters to create a larger virtual viewport
        android.view.ViewGroup.LayoutParams params = myWebView.getLayoutParams();
        params.width = (int) (parentWidth / targetScale);
        params.height = (int) (parentHeight / targetScale);
        myWebView.setLayoutParams(params);

        // Scale the view visually down to fit the physical screen
        myWebView.setPivotX(0);
        myWebView.setPivotY(0);
        myWebView.setScaleX(targetScale);
        myWebView.setScaleY(targetScale);
    }

    private int normalizeWebViewScale(int scale) {
        return Math.max(25, Math.min(100, scale));
    }

    private void copyWebViewTextToClipboard() {
        if (myWebView == null) return;

        myWebView.evaluateJavascript(
                "(function() {"
                        + "var selection = window.getSelection ? String(window.getSelection()) : '';"
                        + "if (selection && selection.trim()) return selection;"
                        + "if (!document.body) return '';"
                        + "return document.body.innerText || document.body.textContent || '';"
                        + "})();",
                value -> copyToClipboard("WebView Text", decodeEvaluatedText(value))
        );
    }

    private void copyToClipboard(String label, String text) {
        if (text == null || text.trim().isEmpty()) return;

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;

        ClipData clip = ClipData.newPlainText(label, text);
        clipboard.setPrimaryClip(clip);
    }

    private void runAutoScrape(int runId) {
        if (myWebView == null) return;
        String script = "(function() {\n" +
                "  try {\n" +
                "    var soals = Array.from(document.querySelectorAll('[id^=\"soal-\"]')).sort(function(a, b){ return Number(a.id.replace('soal-', '')) - Number(b.id.replace('soal-', '')); });\n" +
                "    if (soals.length === 0) return \"NOT_TEST_PAGE\";\n" +
                "    var result = [];\n" +
                "    for (var i = 0; i < soals.length; i++) {\n" +
                "      try {\n" +
                "        var s = soals[i];\n" +
                "        var qDiv = s.querySelector('.q');\n" +
                "        var qText = \"\";\n" +
                "        if (qDiv) {\n" +
                "            var tempDiv = qDiv.cloneNode(true);\n" +
                "            var imgs = tempDiv.querySelectorAll('img');\n" +
                "            imgs.forEach(function(img) { \n" +
                "                try {\n" +
                "                    var url = img.src;\n" +
                "                    var span = document.createElement('span');\n" +
                "                    if (url && !url.startsWith('data:')) {\n" +
                "                        span.innerText = \" \" + url + \" \";\n" +
                "                    } else {\n" +
                "                        span.innerText = \" [Gambar] \";\n" +
                "                    }\n" +
                "                    if (img.parentNode) {\n" +
                "                        img.parentNode.replaceChild(span, img);\n" +
                "                    }\n" +
                "                } catch(e) {}\n" +
                "            });\n" +
                "            qText = tempDiv.innerText.trim().replace(/\\s+/g, ' ');\n" +
                "        }\n" +
                "        var pilihan = {};\n" +
                "        var optionsList = s.querySelectorAll('.options');\n" +
                "        for (var j = 0; j < optionsList.length; j++) {\n" +
                "            try {\n" +
                "                var opt = optionsList[j];\n" +
                "                var innerOpt = opt.querySelector('.inneroption');\n" +
                "                var letter = innerOpt ? innerOpt.innerText.trim() : null;\n" +
                "                var textDiv = opt.querySelector('div');\n" +
                "                var pText = \"\";\n" +
                "                if (textDiv) {\n" +
                "                    var tDiv = textDiv.cloneNode(true);\n" +
                "                    var tImgs = tDiv.querySelectorAll('img');\n" +
                "                    tImgs.forEach(function(img) { \n" +
                "                        try {\n" +
                "                            var url = img.src;\n" +
                "                            var span = document.createElement('span');\n" +
                "                            if (url && !url.startsWith('data:')) {\n" +
                "                                span.innerText = \" \" + url + \" \";\n" +
                "                            } else {\n" +
                "                                span.innerText = \" [Gambar] \";\n" +
                "                            }\n" +
                "                            if (img.parentNode) {\n" +
                "                                img.parentNode.replaceChild(span, img);\n" +
                "                            }\n" +
                "                        } catch(e) {}\n" +
                "                    });\n" +
                "                    pText = tDiv.innerText.trim().replace(/\\s+/g, ' ');\n" +
                "                }\n" +
                "                if (letter) {\n" +
                "                    pilihan[letter] = pText;\n" +
                "                }\n" +
                "            } catch(e) {}\n" +
                "        }\n" +
                "        result.push({\n" +
                "          \"no\": (i + 1),\n" +
                "          \"soal\": qText,\n" +
                "          \"pilihan\": pilihan\n" +
                "        });\n" +
                "      } catch(e) {\n" +
                "        result.push({\n" +
                "          \"no\": (i + 1),\n" +
                "          \"soal\": \"ERROR_SCRAPING: \" + e.message,\n" +
                "          \"pilihan\": {}\n" +
                "        });\n" +
                "      }\n" +
                "    }\n" +
                "    return JSON.stringify(result);\n" +
                "  } catch(err) {\n" +
                "    return \"ERROR: \" + err.message;\n" +
                "  }\n" +
                "})();";
        
        myWebView.evaluateJavascript(script, value -> {
            String json = decodeEvaluatedText(value);
            Intent resultIntent = new Intent(FloatingBubbleService.ACTION_AUTO_SCRAPE_RESULT);
            resultIntent.setPackage(getPackageName());
            resultIntent.putExtra(FloatingBubbleService.EXTRA_AUTO_JSON, json);
            resultIntent.putExtra(FloatingBubbleService.EXTRA_AUTO_RUN_ID, runId);
            sendBroadcast(resultIntent);
        });
    }

    private void runApplySingleAnswer(int targetIndex, String answer) {
        if (myWebView == null || targetIndex < 0 || answer == null) return;
        String escapedAnswer = answer.replace("\\", "\\\\").replace("\"", "\\\"").replace("'", "\\'");
        String script = "(function() {\n" +
                "  try {\n" +
                "    var useNativeTouch = true;\n" +
                "    var targetIndex = " + targetIndex + ";\n" +
                "    var answer = \"" + escapedAnswer + "\";\n" +
                "    var soals = Array.from(document.querySelectorAll('[id^=\"soal-\"]')).sort(function(a, b){ return Number(a.id.replace('soal-', '')) - Number(b.id.replace('soal-', '')); });\n" +
                "    if (targetIndex >= soals.length) return 'OUT_OF_RANGE';\n" +
                "    \n" +
                "    function closestOptions(el) {\n" +
                "      if (!el) return null;\n" +
                "      if (el.closest) return el.closest('.options') || el;\n" +
                "      var p = el;\n" +
                "      while (p) { if (p.classList && p.classList.contains('options')) return p; p = p.parentNode; }\n" +
                "      return el;\n" +
                "    }\n" +
                "    function optionMarker(el) {\n" +
                "      if (!el) return null;\n" +
                "      if (el.matches && el.matches('.option,[data-option]')) return el;\n" +
                "      if (el.closest) {\n" +
                "        var own = el.closest('.option,[data-option]');\n" +
                "        if (own) return own;\n" +
                "      }\n" +
                "      var row = closestOptions(el);\n" +
                "      return row && row.querySelector ? row.querySelector('.option[data-option=\"' + answer + '\"],.option,[data-option]') : el;\n" +
                "    }\n" +
                "    function selected(target) {\n" +
                "      var row = closestOptions(target);\n" +
                "      var marker = optionMarker(target) || (row && row.querySelector ? row.querySelector('.option') : target);\n" +
                "      if (!marker) return false;\n" +
                "      if (marker.classList && (marker.classList.contains('option-CHECK') || marker.classList.contains('bg-primary') || marker.classList.contains('border-primary') || marker.classList.contains('text-light') || marker.classList.contains('text-white') || marker.classList.contains('active') || marker.classList.contains('selected'))) return true;\n" +
                "      if (row && row.classList && (row.classList.contains('active') || row.classList.contains('selected') || row.classList.contains('checked'))) return true;\n" +
                "      var input = row && row.querySelector ? row.querySelector('input[type=\"radio\"],input[type=\"checkbox\"]') : null;\n" +
                "      return !!(input && input.checked);\n" +
                "    }\n" +
                "    function forceOfflineSelect(target) {\n" +
                "      if (location.protocol !== 'file:') return false;\n" +
                "      var row = closestOptions(target);\n" +
                "      var q = soals[targetIndex];\n" +
                "      var marker = row && row.querySelector ? row.querySelector('.option') : null;\n" +
                "      if (!q || !marker) return false;\n" +
                "      q.querySelectorAll('.option').forEach(function(item){ item.classList.remove('option-CHECK', 'bg-primary', 'text-light'); });\n" +
                "      marker.classList.add('option-CHECK', 'bg-primary', 'text-light');\n" +
                "      try { if (window.answers) window.answers[targetIndex] = marker.getAttribute('data-option') || answer; } catch(e) {}\n" +
                "      try { if (typeof window.updateQuestionButtons === 'function') window.updateQuestionButtons(); } catch(e2) {}\n" +
                "      return true;\n" +
                "    }\n" +
                "    function visibleQuestion(q) {\n" +
                "      if (!q) return false;\n" +
                "      var r = q.getBoundingClientRect();\n" +
                "      var st = getComputedStyle(q);\n" +
                "      return r.width > 0 && r.height > 0 && st.display !== 'none' && !q.classList.contains('d-none');\n" +
                "    }\n" +
                "    function setActiveQuestionSync(idx) {\n" +
                "      for (var k = 0; k < soals.length; k++) {\n" +
                "        var active = k === idx;\n" +
                "        soals[k].classList.toggle('d-none', !active);\n" +
                "        soals[k].classList.toggle('d-block', active);\n" +
                "        soals[k].style.display = active ? 'block' : 'none';\n" +
                "      }\n" +
                "      var nomor = document.querySelector('.btn-group .btn-danger');\n" +
                "      if (nomor) nomor.textContent = 'NO.' + (idx + 1);\n" +
                "      window.scrollTo(0, 0);\n" +
                "    }\n" +
                "    function findQuestionButton(idx) {\n" +
                "      var modal = document.getElementById('daftarSoalModal');\n" +
                "      if (!modal) return null;\n" +
                "      var wanted = String(idx + 1);\n" +
                "      var buttons = Array.from(modal.querySelectorAll('button'));\n" +
                "      return buttons.find(function(btn) { return btn.textContent.trim() === wanted; }) || null;\n" +
                "    }\n" +
                "    function activateQuestion(idx, cb) {\n" +
                "      if (typeof window.showQuestion === 'function') {\n" +
                "        window.showQuestion(idx);\n" +
                "        setTimeout(cb, 120);\n" +
                "        return;\n" +
                "      }\n" +
                "      if (visibleQuestion(soals[idx])) { cb(); return; }\n" +
                "      var openModalBtn = document.getElementById('modalBtn-daftarSoalModal') || Array.from(document.querySelectorAll('button')).find(function(btn) { return /DAFTAR\\s+SOAL/i.test(btn.textContent || ''); });\n" +
                "      if (openModalBtn) {\n" +
                "        try { openModalBtn.click(); } catch(e) {}\n" +
                "        setTimeout(function() {\n" +
                "          var numberButton = findQuestionButton(idx);\n" +
                "          if (numberButton) {\n" +
                "            try { numberButton.click(); } catch(e) {}\n" +
                "          }\n" +
                "          setTimeout(function() {\n" +
                "            if (!visibleQuestion(soals[idx])) setActiveQuestionSync(idx);\n" +
                "            cb();\n" +
                "          }, 180);\n" +
                "        }, 120);\n" +
                "        return;\n" +
                "      }\n" +
                "      setActiveQuestionSync(idx);\n" +
                "      setTimeout(cb, 80);\n" +
                "    }\n" +
                "    function applyDom(target) {\n" +
                "      try { target.click(); } catch(e) {}\n" +
                "      try { target.dispatchEvent(new Event('input', {bubbles:true,cancelable:true})); target.dispatchEvent(new Event('change', {bubbles:true,cancelable:true})); } catch(e) {}\n" +
                "      return true;\n" +
                "    }\n" +
                "    function triggerTouch(el) {\n" +
                "      if (!el) return false;\n" +
                "      var row = closestOptions(el);\n" +
                "      var target = optionMarker(el) || row || el;\n" +
                "      if (useNativeTouch && window.StealthTouchBridge) {\n" +
                "          try { target.scrollIntoView({block:'center', inline:'nearest'}); } catch(e) { try { target.scrollIntoView(); } catch(e2) {} }\n" +
                "          setTimeout(function() {\n" +
                "            var rect = target.getBoundingClientRect();\n" +
                "            var cx = Math.round(rect.left + rect.width / 2);\n" +
                "            var cy = Math.round(rect.top + rect.height / 2);\n" +
                "            window.StealthTouchBridge.triggerRealTouch(cx, cy);\n" +
                "            setTimeout(function() {\n" +
                "              if (selected(target)) return;\n" +
                "              applyDom(target);\n" +
                "              setTimeout(function() {\n" +
                "                if (!selected(target)) forceOfflineSelect(target);\n" +
                "              }, 80);\n" +
                "            }, 180);\n" +
                "          }, 80);\n" +
                "          return true;\n" +
                "      }\n" +
                "      applyDom(target);\n" +
                "      setTimeout(function() {\n" +
                "        if (!selected(target)) forceOfflineSelect(target);\n" +
                "      }, 80);\n" +
                "      return true;\n" +
                "    }\n" +
                "    \n" +
                "    function findAnswerElement() {\n" +
                "      var s = soals[targetIndex];\n" +
                "      var optSpan = s.querySelector('.option[data-option=\"' + answer + '\"]') || s.querySelector('[data-option=\"' + answer + '\"]');\n" +
                "      if (optSpan) return optSpan;\n" +
                "      optSpan = s.querySelector('.option-' + answer);\n" +
                "      if (optSpan) return optSpan;\n" +
                "      var allOpts = s.querySelectorAll('.inneroption');\n" +
                "      for (var i = 0; i < allOpts.length; i++) {\n" +
                "        if (allOpts[i].innerText.trim().toUpperCase() === answer) return allOpts[i];\n" +
                "      }\n" +
                "      var rows = s.querySelectorAll('.options');\n" +
                "      for (var j = 0; j < rows.length; j++) {\n" +
                "        var marker = rows[j].querySelector('[data-option]');\n" +
                "        if (marker && (marker.getAttribute('data-option') || '').toUpperCase() === answer) return marker;\n" +
                "      }\n" +
                "      return null;\n" +
                "    }\n" +
                "    activateQuestion(targetIndex, function() {\n" +
                "      var answerEl = findAnswerElement();\n" +
                "      if (answerEl) triggerTouch(answerEl);\n" +
                "    });\n" +
                "    return 'QUEUED';\n" +
                "  } catch(e) { return 'ERROR: ' + e.message; }\n" +
                "})();";
        myWebView.evaluateJavascript(script, null);
    }

    private void sendWebViewTextResult() {
        myWebView.evaluateJavascript(
                "(function() { return document.body ? document.body.innerText : ''; })();",
                value -> {
                    Intent resultIntent = new Intent(ACTION_WEBVIEW_TEXT_RESULT);
                    resultIntent.setPackage(getPackageName());
                    resultIntent.putExtra(EXTRA_WEBVIEW_TEXT, decodeEvaluatedText(value));
                    sendBroadcast(resultIntent);
                }
        );
    }

    private void captureWebViewImage() {
        if (myWebView == null || myWebView.getWidth() <= 0 || myWebView.getHeight() <= 0) {
            sendWebViewImageResult("unavailable");
            return;
        }

        try {
            int sourceWidth = myWebView.getWidth();
            int sourceHeight = myWebView.getHeight();
            int targetWidth = Math.min(sourceWidth, 1080);
            float scale = targetWidth / (float) sourceWidth;
            int targetHeight = Math.max(1, Math.round(sourceHeight * scale));

            Bitmap bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(scale, scale);
            myWebView.draw(canvas);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output);
            bitmap.recycle();

            WebViewSnapshotStore.save(output.toByteArray(), "image/jpeg");
            sendWebViewImageResult("ok");
        } catch (Exception e) {
            sendWebViewImageResult("failed");
        }
    }

    private void sendWebViewImageResult(String status) {
        Intent resultIntent = new Intent(ACTION_WEBVIEW_IMAGE_RESULT);
        resultIntent.setPackage(getPackageName());
        resultIntent.putExtra(EXTRA_WEBVIEW_IMAGE_STATUS, status);
        sendBroadcast(resultIntent);
    }

    private void injectAutoTokenScript() {
        if (myWebView == null) return;
        myWebView.evaluateJavascript(buildAutoTokenScript(), null);
    }

    private String buildAutoTokenScript() {
        return "(function(){"
                + "if(window.__SMAN4AutoTokenInstalled){try{window.__SMAN4AutoTokenTick&&window.__SMAN4AutoTokenTick();}catch(e){}return 'already';}"
                + "window.__SMAN4AutoTokenInstalled=true;"
                + "window.__SMAN4AutoTokenApplying=false;"
                + "window.__SMAN4AutoTokenLastRequest=0;"
                + "function enabled(){try{return !!(window.AutoTokenBridge&&AutoTokenBridge.isEnabled());}catch(e){return false;}}"
                + "function visible(el){if(!el||el.disabled||el.readOnly)return false;var r=el.getBoundingClientRect();var s=getComputedStyle(el);return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none';}"
                + "function meta(el){return ((el.id||'')+' '+(el.name||'')+' '+(el.placeholder||'')+' '+(el.getAttribute('aria-label')||'')).toLowerCase();}"
                + "function pageLooksLikeToken(){var t=(document.body&&(document.body.innerText||document.body.textContent)||'').toLowerCase();return location.href.indexOf('#/konfirmasi')>=0||t.indexOf('silakan masukkan token')>=0||t.indexOf('token yang di dapat')>=0;}"
                + "function nearText(el){var p=el;for(var i=0;i<4&&p;i++,p=p.parentElement){var txt=(p.innerText||p.textContent||'').toLowerCase();if(txt.indexOf('token')>=0)return true;}return false;}"
                + "function tokenInput(){var direct=document.querySelector('input#token');if(visible(direct))return direct;var inputs=[].slice.call(document.querySelectorAll('input,textarea')).filter(visible);var byMeta=inputs.find(function(el){return meta(el).indexOf('token')>=0;});if(byMeta)return byMeta;return inputs.find(nearText)||null;}"
                + "function emit(el,name){try{el.dispatchEvent(new Event(name,{bubbles:true,cancelable:true}));}catch(e){}}"
                + "function setToken(value){value=(value||'').trim();if(!value)return;var el=tokenInput();if(!el)return;if((el.value||'').trim()===value)return;window.__SMAN4AutoTokenApplying=true;try{el.focus();}catch(e){}el.value=value;emit(el,'input');emit(el,'change');emit(el,'keyup');setTimeout(function(){window.__SMAN4AutoTokenApplying=false;},250);}"
                + "window.__SMAN4AutoTokenApply=setToken;"
                + "function requestToken(){if(!enabled()||!pageLooksLikeToken())return;var el=tokenInput();if(!el)return;if((el.value||'').trim())return;var now=Date.now();if(now-window.__SMAN4AutoTokenLastRequest<3000)return;window.__SMAN4AutoTokenLastRequest=now;try{AutoTokenBridge.requestToken();}catch(e){}}"
                + "window.__SMAN4AutoTokenTick=requestToken;"
                + "document.addEventListener('click',function(e){try{if(!(window.AutoTokenBridge&&AutoTokenBridge.canSave()))return;var target=e.target;var btn=target&&target.closest?target.closest('button'):null;if(!btn||!/MULAI/i.test(btn.textContent||''))return;var el=tokenInput();var value=el&&el.value?el.value.trim():'';if(value)AutoTokenBridge.saveToken(value);}catch(err){}},true);"
                + "if(window.MutationObserver){var pending=false;new MutationObserver(function(){if(pending)return;pending=true;setTimeout(function(){pending=false;requestToken();},350);}).observe(document.documentElement||document.body,{childList:true,subtree:true,attributes:true});}"
                + "setTimeout(requestToken,350);"
                + "setTimeout(requestToken,1200);"
                + "return 'installed';"
                + "})();";
    }

    private void runAutoLogin() {
        String username = AppSettings.getAutoUsername(this);
        String password = AppSettings.getAutoPassword(this);
        if (username.isEmpty() || password.isEmpty()) {
            return;
        }

        myWebView.evaluateJavascript(buildAutoLoginScript(username, password), null);
    }

    private String buildAutoLoginScript(String username, String password) {
        return "(function(){"
                + "var username=" + jsString(username) + ";"
                + "var password=" + jsString(password) + ";"
                + "function visible(el){if(!el||el.disabled||el.readOnly)return false;var r=el.getBoundingClientRect();var s=getComputedStyle(el);return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none';}"
                + "function pick(selectors){for(var i=0;i<selectors.length;i++){var el=document.querySelector(selectors[i]);if(visible(el))return el;}return null;}"
                + "function textOf(el){return ((el.id||'')+' '+(el.name||'')+' '+(el.placeholder||'')+' '+(el.getAttribute('aria-label')||'')).toLowerCase();}"
                + "function isUser(el){var t=(el.type||'text').toLowerCase();if(['hidden','password','submit','button','checkbox','radio'].indexOf(t)>=0)return false;var x=textOf(el);return /user|login|nis|nama|id|peserta|email/.test(x);}"
                + "function isPass(el){return (el.type||'').toLowerCase()==='password'||/pass|sandi|password/.test(textOf(el));}"
                + "var userEl=pick(['#username','#user','#nis','input[name=username]','input[name=user]','input[name=nis]','input[name=login]','input[name=email]']);"
                + "var passEl=pick(['input[type=password]','input[name=password]','#password','#pass']);"
                + "var inputs=[].slice.call(document.querySelectorAll('input,textarea'));"
                + "if(!userEl){userEl=inputs.find(function(el){return visible(el)&&isUser(el);});}"
                + "if(!passEl){passEl=inputs.find(function(el){return visible(el)&&isPass(el);});}"
                + "if(!userEl||!passEl)return !userEl?'missing_username':'missing_password';"
                + "function typeChar(el, text, i, cb) {"
                + "  if(i===0){el.focus();el.value='';}"
                + "  if(i<text.length){el.value+=text[i];el.dispatchEvent(new Event('input',{bubbles:true}));setTimeout(function(){typeChar(el,text,i+1,cb);},30+Math.random()*50);}"
                + "  else{el.dispatchEvent(new Event('change',{bubbles:true}));el.dispatchEvent(new Event('keyup',{bubbles:true}));if(cb)cb();}"
                + "}"
                + "typeChar(userEl, username, 0, function() {"
                + "  setTimeout(function() {"
                + "    typeChar(passEl, password, 0, null);"
                + "  }, 100);"
                + "});"
                + "return 'typing';"
                + "})();";
    }

    private String buildStealthScript() {
        return "(function() {"
                + "Object.defineProperty(document, 'hidden', { get: function() { return false; } });"
                + "Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; } });"
                + "var stop = function(e) { e.stopImmediatePropagation(); };"
                + "window.addEventListener('blur', stop, true);"
                + "window.addEventListener('visibilitychange', stop, true);"
                + "document.addEventListener('visibilitychange', stop, true);"
                + "})();";
    }

    private String jsString(String value) {
        if (value == null) {
            return "''";
        }
        return "'" + value
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
                .replace("\r", "\\r") + "'";
    }

    private String decodeEvaluatedText(String value) {
        if (value == null || value.equals("null") || value.equals("\"\"")) {
            return "";
        }

        try {
            return new org.json.JSONArray("[" + value + "]").optString(0, "");
        } catch (Exception ignored) {
        }

        String text = value;
        if (text.startsWith("\"") && text.endsWith("\"")) {
            text = text.substring(1, text.length() - 1);
        }
        return text.replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    private String getTargetUrl() {
        String url = getIntent().getStringExtra(EXTRA_URL);
        return url == null || url.trim().isEmpty() ? DEFAULT_URL : url.trim();
    }

    private class StealthTouchBridge {
        @android.webkit.JavascriptInterface
        public void triggerRealTouch(final double x, final double y) {
            if (myWebView != null) {
                myWebView.post(new Runnable() {
                    @Override
                    public void run() {
                        long downTime = android.os.SystemClock.uptimeMillis();
                        long eventTime = android.os.SystemClock.uptimeMillis();

                        float localX = (float) x;
                        float localY = (float) y;
                        android.view.MotionEvent downEvent = android.view.MotionEvent.obtain(
                                downTime, eventTime, android.view.MotionEvent.ACTION_DOWN, localX, localY, 0);
                        downEvent.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                        myWebView.dispatchTouchEvent(downEvent);
                        downEvent.recycle();

                        myWebView.postDelayed(() -> {
                            android.view.MotionEvent upEvent = android.view.MotionEvent.obtain(
                                    downTime,
                                    android.os.SystemClock.uptimeMillis(),
                                    android.view.MotionEvent.ACTION_UP,
                                    localX,
                                    localY,
                                    0
                            );
                            upEvent.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                            myWebView.dispatchTouchEvent(upEvent);
                            upEvent.recycle();
                        }, 60);
                    }
                });
            }
        }
    }

    private boolean isAllowedAutoTokenPage() {
        if (myWebView == null) return false;
        try {
            String url = myWebView.getUrl();
            if (url == null) return false;
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            String fragment = uri.getFragment();
            return "cbt-smanpa.sch.id".equalsIgnoreCase(host)
                    && (url.contains("#/konfirmasi") || (fragment != null && fragment.startsWith("/konfirmasi")));
        } catch (Exception e) {
            return false;
        }
    }

    private class AutoTokenBridge {
        @android.webkit.JavascriptInterface
        public boolean isEnabled() {
            return AppSettings.isAutoTokenEnabled(WebViewActivity.this) && isAllowedAutoTokenPage();
        }

        @android.webkit.JavascriptInterface
        public boolean canSave() {
            return isAllowedAutoTokenPage();
        }

        @android.webkit.JavascriptInterface
        public void requestToken() {
            if (!AppSettings.isAutoTokenEnabled(WebViewActivity.this) || !isAllowedAutoTokenPage() || autoTokenRequestInFlight) {
                return;
            }
            autoTokenRequestInFlight = true;
            AutoTokenProvider.fetchToken(new AutoTokenProvider.FetchCallback() {
                @Override
                public void onSuccess(String token) {
                    autoTokenRequestInFlight = false;
                    if (token == null || token.trim().isEmpty() || myWebView == null || !isAllowedAutoTokenPage()) {
                        return;
                    }
                    myWebView.evaluateJavascript(
                            "try{window.__SMAN4AutoTokenApply&&window.__SMAN4AutoTokenApply(" + jsString(token.trim()) + ");}catch(e){}",
                            null
                    );
                }

                @Override
                public void onFailure(String errorType) {
                    autoTokenRequestInFlight = false;
                    Log.w("AutoToken", "Fetch failed: " + errorType);
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void saveToken(String token) {
            if (!isAllowedAutoTokenPage()) {
                return;
            }
            String value = token == null ? "" : token.trim();
            if (value.isEmpty()) {
                return;
            }
            long now = android.os.SystemClock.elapsedRealtime();
            if (value.equals(lastAutoTokenSaveValue) && now - lastAutoTokenSaveTime < 5000L) {
                return;
            }
            lastAutoTokenSaveValue = value;
            lastAutoTokenSaveTime = now;
            AutoTokenProvider.saveToken(value, new AutoTokenProvider.SaveCallback() {
                @Override
                public void onSuccess() {
                    Log.d("AutoToken", "Token updated");
                }

                @Override
                public void onFailure(String errorType) {
                    Log.w("AutoToken", "Save failed: " + errorType);
                }
            });
        }
    }
}
