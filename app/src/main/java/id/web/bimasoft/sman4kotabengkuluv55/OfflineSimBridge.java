package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.webkit.JavascriptInterface;

final class OfflineSimBridge {
    private final Context appContext;

    OfflineSimBridge(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @JavascriptInterface
    public String getConfigJson() {
        return AppSettings.getOfflineSimulationConfig(appContext);
    }
}
