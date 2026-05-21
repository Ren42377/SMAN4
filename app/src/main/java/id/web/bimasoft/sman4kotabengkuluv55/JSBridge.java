package id.web.bimasoft.sman4kotabengkuluv55;

import android.util.Log;
import android.webkit.JavascriptInterface;

public final class JSBridge {
    @JavascriptInterface
    public final void checkBimasoftExamClient(String message) {
        if (message == null) {
            throw new NullPointerException("message");
        }
        Log.i("ARIA", message);
    }
}
