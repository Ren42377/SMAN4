package id.web.bimasoft.sman4kotabengkuluv55;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public final class ExamClientApp extends Application {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int createdActivityCount;

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                createdActivityCount++;
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                createdActivityCount = Math.max(0, createdActivityCount - 1);
                mainHandler.postDelayed(() -> {
                    if (createdActivityCount == 0) {
                        cleanupTools();
                    }
                }, 350);
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
            }

            @Override
            public void onActivityPaused(Activity activity) {
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }
        });
    }

    private void cleanupTools() {
        ToolsNotificationHelper.cancelAll(this);
        stopService(new Intent(this, FloatingBubbleService.class));
        stopService(new Intent(this, CleanupService.class));
    }
}
