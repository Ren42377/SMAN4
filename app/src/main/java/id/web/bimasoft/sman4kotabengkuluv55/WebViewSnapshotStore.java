package id.web.bimasoft.sman4kotabengkuluv55;

import android.util.Base64;

final class WebViewSnapshotStore {
    private static byte[] latestImageBytes;
    private static String latestMimeType;

    private WebViewSnapshotStore() {
    }

    static synchronized void save(byte[] imageBytes, String mimeType) {
        latestImageBytes = imageBytes;
        latestMimeType = mimeType;
    }

    static synchronized Snapshot getLatest() {
        if (latestImageBytes == null || latestMimeType == null) {
            return null;
        }
        return new Snapshot(latestMimeType, Base64.encodeToString(latestImageBytes, Base64.NO_WRAP));
    }

    static final class Snapshot {
        final String mimeType;
        final String base64Data;

        Snapshot(String mimeType, String base64Data) {
            this.mimeType = mimeType;
            this.base64Data = base64Data;
        }
    }
}
