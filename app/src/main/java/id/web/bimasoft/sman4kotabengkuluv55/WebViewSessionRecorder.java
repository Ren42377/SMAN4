package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class WebViewSessionRecorder {
    private static final long MAX_SESSION_BYTES = 150L * 1024L * 1024L;
    private static final long MAX_RESOURCE_BYTES = 5L * 1024L * 1024L;
    private static final int MAX_RESOURCE_COUNT = 1000;

    private final File sessionDir;
    private final File snapshotsDir;
    private final File resourcesDir;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicInteger snapshotCounter = new AtomicInteger();
    private final AtomicInteger resourceCounter = new AtomicInteger();
    private final AtomicLong storedBytes = new AtomicLong();
    private final Runnable debouncedSnapshotRunnable;

    private volatile boolean closed = false;
    private volatile SnapshotRequester snapshotRequester;
    private volatile String lastUrl = "";
    private volatile String lastTitle = "";

    public interface SnapshotRequester {
        void requestSnapshot(String reason);
    }

    private WebViewSessionRecorder(File sessionDir) {
        this.sessionDir = sessionDir;
        this.snapshotsDir = new File(sessionDir, "snapshots");
        this.resourcesDir = new File(sessionDir, "resources");
        this.debouncedSnapshotRunnable = () -> requestSnapshot("debounced_event");
    }

    public static WebViewSessionRecorder start(Context context, String initialUrl) {
        File externalRoot = context.getExternalFilesDir(null);
        File root = new File(externalRoot == null ? context.getFilesDir() : externalRoot, "webview_sessions");
        File session = new File(root, timestampForFile());
        WebViewSessionRecorder recorder = new WebViewSessionRecorder(session);
        recorder.lastUrl = initialUrl == null ? "" : initialUrl;
        recorder.prepare();
        return recorder;
    }

    public void setSnapshotRequester(SnapshotRequester requester) {
        this.snapshotRequester = requester;
    }


    public void onPageStarted(String url) {
        lastUrl = safe(url);
        writeJsonLine("events.jsonl", eventJson("page_started", null));
    }

    public void onPageFinished(String url, String title) {
        lastUrl = safe(url);
        lastTitle = safe(title);
        writeJsonLine("events.jsonl", eventJson("page_finished", null));
        requestSnapshot("page_finished");
    }

    public void requestSnapshot(String reason) {
        SnapshotRequester requester = snapshotRequester;
        if (!closed && requester != null) {
            requester.requestSnapshot(reason);
        }
    }

    public void requestSnapshotDebounced() {
        if (closed) return;
        mainHandler.removeCallbacks(debouncedSnapshotRunnable);
        mainHandler.postDelayed(debouncedSnapshotRunnable, 700);
    }

    public void saveSnapshot(String snapshotJson, String reason) {
        if (closed || TextUtils.isEmpty(snapshotJson) || executor.isShutdown()) return;
        final String payload = snapshotJson;
        final String snapshotReason = safe(reason);
        try {
            executor.execute(() -> {
                if (closed) return;
                int number = snapshotCounter.incrementAndGet();
                String name = String.format(Locale.US, "%04d", number);
                File htmlFile = new File(snapshotsDir, name + ".html");
                File jsonFile = new File(snapshotsDir, name + ".json");
                try {
                    JSONObject snapshot = new JSONObject(payload);
                    snapshot.put("snapshot_number", number);
                    snapshot.put("reason", snapshotReason);
                    snapshot.put("captured_at", timestampIso());
                    lastUrl = snapshot.optString("url", lastUrl);
                    lastTitle = snapshot.optString("title", lastTitle);

                    String html = snapshot.optString("html", "");
                    writeText(htmlFile, html);
                    writeText(new File(sessionDir, "latest.html"), html);
                    writeText(new File(sessionDir, "latest_text.txt"), snapshot.optString("text", ""));
                    snapshot.remove("html");
                    snapshot.put("html_file", relative(htmlFile));
                    writeText(jsonFile, snapshot.toString());
                    writeSessionManifest();
                } catch (Exception e) {
                    writeJsonLine("events.jsonl", eventJson("snapshot_failed", e.getClass().getSimpleName()));
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    public WebResourceResponse intercept(WebResourceRequest request) {
        if (request == null || request.getUrl() == null || closed) return null;
        Uri uri = request.getUrl();
        String url = uri.toString();
        String method = request.getMethod() == null ? "GET" : request.getMethod();
        recordRequest(url, method, "seen", null, 0, null);

        if (!"GET".equalsIgnoreCase(method) || !isHttp(uri) || !isStaticResource(url)) {
            return null;
        }
        if (resourceCounter.get() >= MAX_RESOURCE_COUNT || storedBytes.get() >= MAX_SESSION_BYTES) {
            recordRequest(url, method, "skipped_limit", null, 0, null);
            return null;
        }

        Map<String, String> requestHeaders = request.getRequestHeaders() == null
                ? new HashMap<>()
                : new HashMap<>(request.getRequestHeaders());

        return proxyResource(url, method, requestHeaders);
    }

    private WebResourceResponse proxyResource(String url, String method, Map<String, String> headers) {
        if (closed || resourceCounter.get() >= MAX_RESOURCE_COUNT || storedBytes.get() >= MAX_SESSION_BYTES) {
            return null;
        }
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(12000);

            String cookie = android.webkit.CookieManager.getInstance().getCookie(url);
            if (cookie != null) {
                headers.put("Cookie", cookie);
            }
            if (!headers.containsKey("X-Requested-With")) {
                headers.put("X-Requested-With", "id.web.bimasoft.sman4kotabengkuluv55");
            }
            if (!headers.containsKey("Referer") && lastUrl != null && !lastUrl.isEmpty()) {
                headers.put("Referer", lastUrl);
            }

            if (headers != null) {
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null && !"Accept-Encoding".equalsIgnoreCase(entry.getKey())) {
                        connection.setRequestProperty(entry.getKey(), entry.getValue());
                    }
                }
            }
            connection.setRequestProperty("Accept-Encoding", "identity");

            int status = connection.getResponseCode();
            String contentType = connection.getContentType();
            String mime = cleanMime(contentType);
            long length = connection.getContentLengthLong();
            if (length > MAX_RESOURCE_BYTES || storedBytes.get() + Math.max(length, 0) > MAX_SESSION_BYTES) {
                recordRequest(url, method, "skipped_large", mime, status, null);
                return null;
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            BufferedInputStream input = new BufferedInputStream(connection.getInputStream());
            byte[] buffer = new byte[8192];
            int read;
            long total = 0;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > MAX_RESOURCE_BYTES || storedBytes.get() + total > MAX_SESSION_BYTES) {
                    input.close();
                    recordRequest(url, method, "skipped_large", mime, status, null);
                    return null;
                }
                output.write(buffer, 0, read);
            }
            input.close();

            byte[] bytes = output.toByteArray();
            String fileName = sha256(url) + extensionFor(url, mime);
            File outFile = new File(resourcesDir, fileName);
            writeBytesAsync(outFile, bytes);
            storedBytes.addAndGet(bytes.length);
            resourceCounter.incrementAndGet();
            recordRequest(url, method, "proxied", mime, status, relative(outFile));

            String encoding = connection.getContentEncoding();
            if (encoding == null) encoding = "UTF-8";
            return new WebResourceResponse(mime, encoding, new java.io.ByteArrayInputStream(bytes));
        } catch (Exception e) {
            recordRequest(url, method, "failed", null, 0, e.getClass().getSimpleName());
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }



    @SuppressWarnings("deprecation")
    public void recordLegacyRequest(String url) {
        recordRequest(safe(url), "GET", "seen_legacy", null, 0, null);
    }

    public String buildInjectionScript() {
        return "(function(){"
                + "if(window.__cbt_init)return;"
                + "window.__cbt_init=true;"
                + "function css(el){if(!el)return'';var p=[];while(el&&el.nodeType===1&&p.length<6){var s=el.tagName.toLowerCase();if(el.id){s+='#'+el.id;p.unshift(s);break;}var c=(el.className||'').toString().trim().split(/\\s+/).filter(Boolean).slice(0,3).join('.');if(c)s+='.'+c;var n=1,x=el;while((x=x.previousElementSibling))if(x.tagName===el.tagName)n++;s+=':nth-of-type('+n+')';p.unshift(s);el=el.parentElement;}return p.join('>');}"
                + "function dataset(el){var d={};try{if(el&&el.dataset)Object.keys(el.dataset).forEach(function(k){d[k]=el.dataset[k];});}catch(e){}return d;}"
                + "function bounds(el){try{var r=el.getBoundingClientRect();return{x:Math.round(r.left),y:Math.round(r.top),w:Math.round(r.width),h:Math.round(r.height)};}catch(e){return{};}}"
                + "function near(el,sel){try{return el&&el.closest?el.closest(sel):null;}catch(e){return null;}}"
                + "function meta(el){if(!el)return{};var option=near(el,'.option,[data-option]');var row=near(el,'.options');var inner=near(el,'.inneroption');var r={tag:(el.tagName||'').toLowerCase(),type:el.type||'',name:el.name||'',id:el.id||'',className:(el.className||'').toString(),text:(el.innerText||el.value||'').toString().slice(0,300),href:el.href||'',selector:css(el),bounds:bounds(el),dataset:dataset(el),option:option?{selector:css(option),className:(option.className||'').toString(),text:(option.innerText||'').toString().slice(0,80),bounds:bounds(option),dataset:dataset(option)}:{},options:row?{selector:css(row),className:(row.className||'').toString(),text:(row.innerText||'').toString().slice(0,160),bounds:bounds(row),dataset:dataset(row)}:{},inneroption:inner?{selector:css(inner),className:(inner.className||'').toString(),text:(inner.innerText||'').toString().slice(0,80),bounds:bounds(inner),dataset:dataset(inner)}:{}};if('value'in el)r.value=el.value;return r;}"
                + "function choiceState(el){var row=near(el,'.options')||el;var marker=row&&row.querySelector?row.querySelector('.option,[data-option]'):near(el,'.option,[data-option]');var input=row&&row.querySelector?row.querySelector('input[type=\"radio\"],input[type=\"checkbox\"]'):null;return{row:meta(row),marker:meta(marker),selected:!!(marker&&marker.classList&&(marker.classList.contains('option-CHECK')||marker.classList.contains('bg-primary')||marker.classList.contains('text-light')||marker.classList.contains('active')||marker.classList.contains('selected')))||!!(row&&row.classList&&(row.classList.contains('active')||row.classList.contains('selected')||row.classList.contains('checked')))||!!(input&&input.checked)};}"
                + "function touchInfo(e){var t=(e.changedTouches&&e.changedTouches[0])||(e.touches&&e.touches[0])||e;return{isTrusted:!!e.isTrusted,clientX:Math.round(t.clientX||0),clientY:Math.round(t.clientY||0),pageX:Math.round(t.pageX||0),pageY:Math.round(t.pageY||0),screenX:Math.round(t.screenX||0),screenY:Math.round(t.screenY||0),pointerType:e.pointerType||'',pointerId:e.pointerId||0,touchCount:e.touches?e.touches.length:0,changedTouchCount:e.changedTouches?e.changedTouches.length:0};}"
                + "function send(type,el,extra){try{console.debug('RECORDER_EVENT::'+JSON.stringify({type:type,time:Date.now(),url:location.href,title:document.title,scrollX:scrollX,scrollY:scrollY,target:meta(el),extra:extra||{}}));}catch(e){}}"
                + "function sendInteraction(type,e){var before=choiceState(e.target);send(type,e.target,{event:touchInfo(e),before:before});if(type==='touchend'||type==='click'||type==='pointerup'){setTimeout(function(){send(type+'_after',e.target,{event:touchInfo(e),before:before,after:choiceState(e.target)});},120);}}"
                + "document.addEventListener('pointerdown',function(e){sendInteraction('pointerdown',e);},true);"
                + "document.addEventListener('pointerup',function(e){sendInteraction('pointerup',e);},true);"
                + "document.addEventListener('pointercancel',function(e){sendInteraction('pointercancel',e);},true);"
                + "document.addEventListener('touchstart',function(e){sendInteraction('touchstart',e);},true);"
                + "document.addEventListener('touchend',function(e){sendInteraction('touchend',e);},true);"
                + "document.addEventListener('touchcancel',function(e){sendInteraction('touchcancel',e);},true);"
                + "document.addEventListener('click',function(e){sendInteraction('click',e);},true);"
                + "document.addEventListener('input',function(e){send('input',e.target,{});},true);"
                + "document.addEventListener('change',function(e){send('change',e.target,{});},true);"
                + "document.addEventListener('submit',function(e){send('submit',e.target,{});},true);"
                + "document.addEventListener('focus',function(e){send('focus',e.target,{});},true);"
                + "document.addEventListener('keydown',function(e){send('keydown',e.target,{key:e.key,code:e.code});},true);"
                + "var st=0;window.addEventListener('scroll',function(){var n=Date.now();if(n-st>500){st=n;send('scroll',document.scrollingElement||document.body,{});}},true);"
                + "if(window.MutationObserver){var mt=0;new MutationObserver(function(){var n=Date.now();if(n-mt>750){mt=n;send('dom_mutation',document.body,{})}}).observe(document.documentElement||document.body,{childList:true,subtree:true,attributes:true,characterData:true});}"
                + "send('recorder_ready',document.body,{});"
                + "})();";
    }

    public String buildSnapshotScript() {
        return "(function(){"
                + "function css(el){if(!el)return'';var p=[];while(el&&el.nodeType===1&&p.length<6){var s=el.tagName.toLowerCase();if(el.id){s+='#'+el.id;p.unshift(s);break;}var c=(el.className||'').toString().trim().split(/\\s+/).filter(Boolean).slice(0,3).join('.');if(c)s+='.'+c;var n=1,x=el;while((x=x.previousElementSibling))if(x.tagName===el.tagName)n++;s+=':nth-of-type('+n+')';p.unshift(s);el=el.parentElement;}return p.join('>');}"
                + "function item(el){var r=el.getBoundingClientRect();var o={tag:(el.tagName||'').toLowerCase(),type:el.type||'',name:el.name||'',id:el.id||'',className:(el.className||'').toString(),text:(el.innerText||el.value||el.alt||'').toString().slice(0,500),href:el.href||'',src:el.src||'',selector:css(el),x:Math.round(r.left),y:Math.round(r.top),w:Math.round(r.width),h:Math.round(r.height)};if('value'in el)o.value=el.value;return o;}"
                + "var els=[].slice.call(document.querySelectorAll('input,textarea,select,button,a,form,iframe,img,video,source,link,script')).slice(0,1200).map(item);"
                + "return JSON.stringify({url:location.href,title:document.title,text:document.body?document.body.innerText:'',html:document.documentElement?document.documentElement.outerHTML:'',elements:els,scrollX:scrollX,scrollY:scrollY,viewport:{w:innerWidth,h:innerHeight},capturedBy:'innerhold_webview_recorder'});"
                + "})();";
    }

    public void close() {
        if (closed) return;
        closed = true;
        mainHandler.removeCallbacks(debouncedSnapshotRunnable);
        writeJsonLine("events.jsonl", eventJson("session_closed", null));
        try {
            executor.execute(() -> {
                writeSessionManifest();
                executor.shutdown();
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    private void prepare() {
        snapshotsDir.mkdirs();
        resourcesDir.mkdirs();
        writeSessionManifest();
        writeJsonLine("events.jsonl", eventJson("session_started", null));
    }

    public void recordEventRaw(String json) {
        if (closed) return;
        writeJsonLine("events.jsonl", json);
        requestSnapshotDebounced();
    }

    private void recordRequest(String url, String method, String status, String mime, int httpStatus, String fileOrError) {
        JSONObject json = new JSONObject();
        try {
            json.put("time", timestampIso());
            json.put("url", safe(url));
            json.put("method", safe(method));
            json.put("status", safe(status));
            json.put("mime", safe(mime));
            json.put("http_status", httpStatus);
            if (fileOrError != null) {
                if (status.startsWith("failed")) {
                    json.put("error", fileOrError);
                } else {
                    json.put("file", fileOrError);
                }
            }
        } catch (JSONException ignored) {
        }
        writeJsonLine("requests.jsonl", json.toString());
    }

    private JSONObject eventJson(String type, String detail) {
        JSONObject json = new JSONObject();
        try {
            json.put("type", type);
            json.put("time", timestampIso());
            json.put("url", lastUrl);
            json.put("title", lastTitle);
            if (detail != null) {
                json.put("detail", detail);
            }
        } catch (JSONException ignored) {
        }
        return json;
    }

    private void writeSessionManifest() {
        JSONObject json = new JSONObject();
        try {
            json.put("created_at", timestampIso());
            json.put("last_url", lastUrl);
            json.put("last_title", lastTitle);
            json.put("snapshot_count", snapshotCounter.get());
            json.put("resource_count", resourceCounter.get());
            json.put("stored_bytes", storedBytes.get());
            json.put("max_session_bytes", MAX_SESSION_BYTES);
            json.put("storage", sessionDir.getAbsolutePath());
            JSONArray files = new JSONArray();
            files.put("latest.html");
            files.put("latest_text.txt");
            files.put("events.jsonl");
            files.put("requests.jsonl");
            json.put("main_files", files);
            writeText(new File(sessionDir, "session.json"), json.toString());
        } catch (JSONException ignored) {
        }
    }

    private void writeJsonLine(String fileName, JSONObject json) {
        writeJsonLine(fileName, json.toString());
    }

    private void writeJsonLine(String fileName, String line) {
        if ((closed && !"events.jsonl".equals(fileName)) || executor.isShutdown()) return;
        try {
            executor.execute(() -> {
                File outFile = new File(sessionDir, fileName);
                try {
                    BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(outFile, true));
                    output.write(safe(line).getBytes("UTF-8"));
                    output.write('\n');
                    output.close();
                } catch (IOException ignored) {
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    private void writeText(File file, String value) {
        try {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();
            BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(file, false));
            output.write(safe(value).getBytes("UTF-8"));
            output.close();
        } catch (IOException ignored) {
        }
    }

    private void writeBytesAsync(File file, byte[] bytes) {
        if (executor.isShutdown()) return;
        try {
            executor.execute(() -> {
                try {
                    File parent = file.getParentFile();
                    if (parent != null) parent.mkdirs();
                    BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(file, false));
                    output.write(bytes);
                    output.close();
                } catch (IOException ignored) {
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    private static boolean isHttp(Uri uri) {
        String scheme = uri.getScheme();
        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    }

    private static boolean isStaticResource(String url) {
        String lower = url.toLowerCase(Locale.US);
        return lower.matches(".*\\.(css|js|mjs|png|jpg|jpeg|gif|webp|svg|ico|woff|woff2|ttf|otf)(\\?.*)?$");
    }

    private static String cleanMime(String contentType) {
        if (TextUtils.isEmpty(contentType)) return "application/octet-stream";
        int semicolon = contentType.indexOf(';');
        return semicolon >= 0 ? contentType.substring(0, semicolon).trim() : contentType.trim();
    }

    private static String extensionFor(String url, String mime) {
        String path = Uri.parse(url).getPath();
        if (path != null) {
            int dot = path.lastIndexOf('.');
            if (dot >= 0 && dot < path.length() - 1 && path.length() - dot <= 8) {
                return path.substring(dot).replaceAll("[^A-Za-z0-9.]", "");
            }
        }
        if ("text/css".equals(mime)) return ".css";
        if ("application/javascript".equals(mime) || "text/javascript".equals(mime)) return ".js";
        if (mime != null && mime.startsWith("image/")) return "." + mime.substring(6);
        return ".bin";
    }

    private String relative(File file) {
        String base = sessionDir.getAbsolutePath();
        String path = file.getAbsolutePath();
        return path.startsWith(base) ? path.substring(base.length() + 1) : path;
    }

    private static String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(safe(value).getBytes("UTF-8"));
        StringBuilder builder = new StringBuilder();
        for (byte b : bytes) {
            builder.append(String.format(Locale.US, "%02x", b));
        }
        return builder.toString();
    }

    private static String timestampForFile() {
        return new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date());
    }

    private static String timestampIso() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    // Bridge class removed as it is no longer needed with console.debug interception
}
