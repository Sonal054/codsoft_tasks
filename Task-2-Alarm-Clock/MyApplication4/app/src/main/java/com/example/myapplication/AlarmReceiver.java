package com.example.myapplication;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "alarm_channel";

    @Override
    public void onReceive(Context context, Intent intent) {

        long alarmId = intent.getLongExtra("alarm_id", -1);
        String alarmTime = intent.getStringExtra("alarm_time");
        String alarmLabel = intent.getStringExtra("alarm_label");
        boolean isMath = intent.getBooleanExtra("is_math", false);

        if (alarmTime == null) alarmTime = "Alarm";
        if (alarmLabel == null || alarmLabel.isEmpty()) alarmLabel = "Alarm Ringing";

        int requestCode = AlarmStorage.getRequestCode(alarmId);

        if (alarmId != -1) {
            AlarmModel alarm = null;
            for (AlarmModel a : AlarmStorage.getAlarms(context)) {
                if (a.getId() == alarmId) {
                    alarm = a;
                    break;
                }
            }
            if (alarm != null) {
                if (alarm.isRecurring()) {
                    // Re-arm the daily alarm for tomorrow!
                    AlarmStorage.scheduleAlarm(context, alarm);
                } else {
                    alarm.setEnabled(false);
                    AlarmStorage.updateAlarm(context, alarm);
                }
            }
        }

        // Notify MainActivity to update UI
        Intent updateIntent = new Intent("com.example.myapplication.ALARM_FIRED");
        updateIntent.setPackage(context.getPackageName());
        context.sendBroadcast(updateIntent);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alarm Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            manager.createNotificationChannel(channel);
        }

        // Prepare the ringing screen intent
        Intent ringingIntent = new Intent(context, RingingActivity.class);
        ringingIntent.putExtra("alarm_id", alarmId);
        ringingIntent.putExtra("alarm_time", alarmTime);
        ringingIntent.putExtra("alarm_label", alarmLabel);
        ringingIntent.putExtra("is_math", isMath);
        ringingIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                ringingIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Directly launch RingingActivity
        context.startActivity(ringingIntent);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context).setPriority(Notification.PRIORITY_MAX);
        }

        Notification notification = builder
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("⏰ " + alarmLabel)
                .setContentText("Alarm set for " + alarmTime + " is ringing!")
                .setCategory(Notification.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setContentIntent(fullScreenPendingIntent)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();

        manager.notify(requestCode, notification);
    }
}
