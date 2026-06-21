package com.example.memo;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/**
 * 闹钟广播接收器
 * 功能：接收系统闹钟广播，在通知栏弹出提醒通知
 * 该类在 AndroidManifest.xml 中注册，由系统 AlarmManager 触发
 */
public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "memo_reminder_channel";

    /**
     * 广播接收方法：当系统闹钟触发时调用
     * @param context 上下文
     * @param intent  包含备忘录 ID、标题、内容的 Intent
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        long memoId = intent.getLongExtra("memo_id", -1);
        String title = intent.getStringExtra("title");
        String content = intent.getStringExtra("content");

        createNotificationChannel(context);
        showNotification(context, memoId, title, content);
    }

    /**
     * 创建通知通道（Android 8.0+ 必须）
     * 通知通道用于对通知进行分类管理，用户可在设置中单独控制每个通道的开关
     */
    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "备忘录提醒";
            String description = "备忘录到期提醒通知";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    /**
     * 构建并发送通知
     * @param context 上下文
     * @param memoId  备忘录 ID（作为通知 ID）
     * @param title   通知标题
     * @param content 通知内容
     */
    private void showNotification(Context context, long memoId, String title, String content) {
        // 点击通知后跳转到主界面
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        // 构建通知
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("备忘录提醒: " + title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL);

        // 发送通知
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify((int) memoId, builder.build());
    }
}