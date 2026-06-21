package com.example.memo;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/**
 * 闹钟管理类
 * 功能：封装 AlarmManager API，提供设置和取消闹钟的方法
 * 当提醒时间到达时，系统会通过广播触发 AlarmReceiver
 */
public class AlarmManager {

    private Context context;
    private android.app.AlarmManager alarmManager;

    public AlarmManager(Context context) {
        this.context = context;
        this.alarmManager = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    /**
     * 设置一个精确闹钟
     * @param memoId      备忘录 ID，用于唯一标识此闹钟
     * @param triggerTime 触发时间（毫秒时间戳）
     * @param title       备忘录标题（用于通知内容）
     * @param content     备忘录内容（用于通知内容）
     */
    public void setAlarm(long memoId, long triggerTime, String title, String content) {
        // 构建广播 Intent，指定由 AlarmReceiver 处理
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("memo_id", memoId);
        intent.putExtra("title", title);
        intent.putExtra("content", content);

        // 创建 PendingIntent，用于系统在时间到达时发送广播
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) memoId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 设置精确闹钟
        // Android 6.0+ 使用 setExactAndAllowWhileIdle 确保设备空闲时仍能触发
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );
        } else {
            alarmManager.setExact(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );
        }
    }

    /**
     * 取消一个已设置的闹钟
     * @param memoId 备忘录 ID，用于匹配之前设置的闹钟
     */
    public void cancelAlarm(long memoId) {
        // 构建与 setAlarm 时相同的 Intent 和 PendingIntent
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) memoId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.cancel(pendingIntent);
    }
}