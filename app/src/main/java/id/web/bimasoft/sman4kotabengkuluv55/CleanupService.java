package id.web.bimasoft.sman4kotabengkuluv55;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public class CleanupService extends Service {
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        cleanupNotificationsAndTools();
        stopSelf();
    }

    @Override
    public void onDestroy() {
        cleanupNotificationsAndTools();
        super.onDestroy();
    }

    private void cleanupNotificationsAndTools() {
        ToolsNotificationHelper.cancelAll(this);
        stopService(new Intent(this, FloatingBubbleService.class));
    }
}
