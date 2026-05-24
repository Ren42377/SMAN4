package id.web.bimasoft.sman4kotabengkuluv55;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;

final class ToolsNotificationHelper {
    static final String ACTION_FLOAT_TOOLS = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_FLOAT_TOOLS";
    static final String ACTION_CLOSE_TOOLS = "id.web.bimasoft.sman4kotabengkuluv55.ACTION_CLOSE_TOOLS";
    static final String TOOLS_CHANNEL_ID = "tools_channel_normal";
    static final int TOOLS_NOTIF_ID = 1001;

    private ToolsNotificationHelper() {
    }

    static void show(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    TOOLS_CHANNEL_ID,
                    "Alat Bantu Ujian",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Notifikasi akses alat bantu aplikasi");
            channel.enableVibration(false);
            channel.setSound(null, null);
            nm.createNotificationChannel(channel);
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        Intent intentFloat = new Intent(ACTION_FLOAT_TOOLS);
        intentFloat.setPackage(context.getPackageName());
        PendingIntent piFloat = PendingIntent.getBroadcast(context, 1, intentFloat, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, TOOLS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shield)
                .setContentTitle(context.getString(R.string.notif_tools_title))
                .setContentText(context.getString(R.string.notif_tools_desc))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, context.getString(R.string.action_float), piFloat);

        nm.notify(TOOLS_NOTIF_ID, builder.build());
    }

    static void cancel(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(TOOLS_NOTIF_ID);
        }
    }

    static void cancelAll(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(TOOLS_NOTIF_ID);
            nm.cancelAll();
        }
    }
}
