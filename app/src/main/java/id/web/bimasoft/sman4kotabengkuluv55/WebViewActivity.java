package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.os.Bundle;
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

    private static final String ACTION_COPY_TEXT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_COPY_TEXT";
    private static final String ACTION_SET_WEBVIEW_SCALE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_SET_WEBVIEW_SCALE";
    private static final String ACTION_GET_WEBVIEW_TEXT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_TEXT";
    private static final String ACTION_WEBVIEW_TEXT_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_TEXT_RESULT";
    private static final String ACTION_GET_WEBVIEW_IMAGE = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_IMAGE";
    private static final String ACTION_WEBVIEW_IMAGE_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_IMAGE_RESULT";
    static final String ACTION_RUN_AUTO_LOGIN = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_RUN_AUTO_LOGIN";
    static final String ACTION_AUTO_LOGIN_RESULT = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_AUTO_LOGIN_RESULT";
    static final String EXTRA_AUTO_LOGIN_STATUS = "auto_login_status";
    private static final String EXTRA_WEBVIEW_IMAGE_STATUS = "webview_image_status";
    private static final String EXTRA_WEBVIEW_TEXT = "webview_text";

    private TextView loadingTextView;
    private WebView myWebView;
    private WebViewSessionRecorder sessionRecorder;
    private int currentWebViewScale = 100;
    private float currentNativeZoom = 1.0f;
    private boolean autoLoginTriggeredOnEntry = false;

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
                case ACTION_RUN_AUTO_LOGIN:
                    runAutoLogin();
                    break;
                case FloatingBubbleService.ACTION_START_AUTO_SCRAPE:
                    runAutoScrape();
                    break;
                case FloatingBubbleService.ACTION_APPLY_AUTO_ANSWERS:
                    String json = intent.getStringExtra(FloatingBubbleService.EXTRA_AUTO_JSON);
                    runApplyAutoAnswers(json);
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
        if (AppSettings.isDebugMode(this) && !isOfflineFile) {
            sessionRecorder = WebViewSessionRecorder.start(this, targetUrl);
        }
        WebView.setWebContentsDebuggingEnabled(true);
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
        filter.addAction(ACTION_RUN_AUTO_LOGIN);
        filter.addAction(FloatingBubbleService.ACTION_START_AUTO_SCRAPE);
        filter.addAction(FloatingBubbleService.ACTION_APPLY_AUTO_ANSWERS);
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
                if (consoleMessage.message().startsWith("RECORDER_EVENT::")) {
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

    private void runAutoScrape() {
        if (myWebView == null) return;
        String script = "(function() {\n" +
                "  var soals = Array.from(document.querySelectorAll('[id^=\"soal-\"]')).sort(function(a, b){ return Number(a.id.replace('soal-', '')) - Number(b.id.replace('soal-', '')); });\n" +
                "  if (soals.length === 0) return \"NOT_TEST_PAGE\";\n" +
                "  var result = [];\n" +
                "  for (var i = 0; i < soals.length; i++) {\n" +
                "    var s = soals[i];\n" +
                "    var qDiv = s.querySelector('.q');\n" +
                "    var qText = \"\";\n" +
                "    if (qDiv) {\n" +
                "        var tempDiv = qDiv.cloneNode(true);\n" +
                "        var imgs = tempDiv.querySelectorAll('img');\n" +
                "        imgs.forEach(function(img) { \n" +
                "            var url = img.src;\n" +
                "            var span = document.createElement('span');\n" +
                "            span.innerText = \" \" + url + \" \";\n" +
                "            img.parentNode.replaceChild(span, img);\n" +
                "        });\n" +
                "        qText = tempDiv.innerText.trim();\n" +
                "    }\n" +
                "    var pilihan = {};\n" +
                "    var optionsList = s.querySelectorAll('.options');\n" +
                "    for (var j = 0; j < optionsList.length; j++) {\n" +
                "        var opt = optionsList[j];\n" +
                "        var innerOpt = opt.querySelector('.inneroption');\n" +
                "        var letter = innerOpt ? innerOpt.innerText.trim() : null;\n" +
                "        var textDiv = opt.querySelector('div');\n" +
                "        var pText = \"\";\n" +
                "        if (textDiv) {\n" +
                "            var tDiv = textDiv.cloneNode(true);\n" +
                "            var tImgs = tDiv.querySelectorAll('img');\n" +
                "            tImgs.forEach(function(img) { \n" +
                "                var url = img.src;\n" +
                "                var span = document.createElement('span');\n" +
                "                span.innerText = \" \" + url + \" \";\n" +
                "                img.parentNode.replaceChild(span, img);\n" +
                "            });\n" +
                "            pText = tDiv.innerText.trim();\n" +
                "        }\n" +
                "        if (letter) {\n" +
                "            pilihan[letter] = pText;\n" +
                "        }\n" +
                "    }\n" +
                "    result.push({\n" +
                "      \"no\": (i + 1),\n" +
                "      \"soal\": qText,\n" +
                "      \"pilihan\": pilihan\n" +
                "    });\n" +
                "  }\n" +
                "  return JSON.stringify(result);\n" +
                "})();";
        
        myWebView.evaluateJavascript(script, value -> {
            String json = decodeEvaluatedText(value);
            Intent resultIntent = new Intent(FloatingBubbleService.ACTION_AUTO_SCRAPE_RESULT);
            resultIntent.setPackage(getPackageName());
            resultIntent.putExtra(FloatingBubbleService.EXTRA_AUTO_JSON, json);
            sendBroadcast(resultIntent);
        });
    }

    private void runApplyAutoAnswers(String jsonAnswers) {
        if (myWebView == null || jsonAnswers == null) return;
        // Escape JSON for JS injection
        String escapedJson = jsonAnswers.replace("\\", "\\\\").replace("\"", "\\\"").replace("'", "\\'").replace("\n", "\\n").replace("\r", "\\r");
        String script = "(function() {\n" +
                "  try {\n" +
                "    var answers = JSON.parse('" + escapedJson + "');\n" +
                "    var soals = Array.from(document.querySelectorAll('[id^=\"soal-\"]')).sort(function(a, b){ return Number(a.id.replace('soal-', '')) - Number(b.id.replace('soal-', '')); });\n" +
                "    for (var i = 0; i < soals.length; i++) {\n" +
                "      var ans = null;\n" +
                "      if (Array.isArray(answers)) {\n" +
                "         var item = answers[i] || answers.find(function(x) { return x.no == (i+1); });\n" +
                "         if (item) ans = item.jawaban || item.answer || item.jawaban_benar || item.Jawaban;\n" +
                "      } else {\n" +
                "         ans = answers[i+1] || answers[(i+1).toString()];\n" +
                "      }\n" +
                "      if (ans) {\n" +
                "        ans = ans.toUpperCase().trim();\n" +
                "        var optSpan = soals[i].querySelector('.option[data-option=\"' + ans + '\"]');\n" +
                "        if (optSpan) {\n" +
                "           var optParent = optSpan.closest('.options');\n" +
                "           if (optParent) optParent.click();\n" +
                "        }\n" +
                "      }\n" +
                "    }\n" +
                "    return \"OK\";\n" +
                "  } catch(e) { return \"ERROR: \" + e.message; }\n" +
                "})();";
        
        myWebView.evaluateJavascript(script, null);
    }

    private void runApplySingleAnswer(int targetIndex, String answer) {
        if (myWebView == null || targetIndex < 0 || answer == null) return;
        String escapedAnswer = answer.replace("\\", "\\\\").replace("\"", "\\\"").replace("'", "\\'");
        String script = "(function() {\n" +
                "  try {\n" +
                "    var soals = Array.from(document.querySelectorAll('[id^=\"soal-\"]')).sort(function(a, b){ return Number(a.id.replace('soal-', '')) - Number(b.id.replace('soal-', '')); });\n" +
                "    if (targetIndex >= soals.length) return 'OUT_OF_RANGE';\n" +
                "    var s = soals[targetIndex];\n" +
                "    var optSpan = s.querySelector('.option[data-option=\"" + escapedAnswer + "\"]');\n" +
                "    if (optSpan) {\n" +
                "       var optParent = optSpan.closest('.options');\n" +
                "       if (optParent) {\n" +
                "           optParent.click();\n" +
                "           return 'OK';\n" +
                "       }\n" +
                "    }\n" +
                "    // Fallback: cari berdasarkan inneroption\n" +
                "    var allOpts = s.querySelectorAll('.inneroption');\n" +
                "    for (var i = 0; i < allOpts.length; i++) {\n" +
                "       if (allOpts[i].innerText.trim() === '" + escapedAnswer + "') {\n" +
                "           var parent = allOpts[i].closest('.options');\n" +
                "           if (parent) {\n" +
                "               parent.click();\n" +
                "               return 'OK';\n" +
                "           }\n" +
                "       }\n" +
                "    }\n" +
                "    return 'NOT_FOUND';\n" +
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

    private void runAutoLogin() {
        String username = AppSettings.getAutoUsername(this);
        String password = AppSettings.getAutoPassword(this);
        if (username.isEmpty() || password.isEmpty()) {
            sendAutoLoginResult("missing_credentials");
            return;
        }

        myWebView.evaluateJavascript(buildAutoLoginScript(username, password), value -> {
            String status = decodeEvaluatedText(value);
            if (status.trim().isEmpty()) {
                status = "not_found";
            }
            sendAutoLoginResult(status);
        });
    }

    private void sendAutoLoginResult(String status) {
        Intent resultIntent = new Intent(ACTION_AUTO_LOGIN_RESULT);
        resultIntent.setPackage(getPackageName());
        resultIntent.putExtra(EXTRA_AUTO_LOGIN_STATUS, status == null ? "unknown" : status);
        sendBroadcast(resultIntent);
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
}
