package com.example.myapplication;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AlarmStorage {

    private static final String PREF_NAME = "AlarmClockPrefs";
    private static final String KEY_ALARMS = "alarms_list_json";
    private static final String TAG = "AlarmStorage";

    public static int getRequestCode(long alarmId) {
        if (alarmId == -1) return 1001;
        return (int) (Math.abs(alarmId) % 100000 + 1000);
    }

    public static int getSnoozeRequestCode(long alarmId) {
        if (alarmId == -1) return 5001;
        return (int) (Math.abs(alarmId) % 100000 + 50000);
    }

    public static List<AlarmModel> getAlarms(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String jsonString = prefs.getString(KEY_ALARMS, "[]");
        List<AlarmModel> alarms = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(jsonString);
            for (int i = 0; i < array.length(); i++) {
                alarms.add(AlarmModel.fromJsonObject(array.getJSONObject(i)));
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing alarms JSON", e);
        }
        return alarms;
    }

    public static void saveAlarms(Context context, List<AlarmModel> alarms) {
        JSONArray array = new JSONArray();
        for (AlarmModel alarm : alarms) {
            try {
                array.put(alarm.toJsonObject());
            } catch (JSONException e) {
                Log.e(TAG, "Error serializing alarm", e);
            }
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ALARMS, array.toString())
                .apply();
    }

    public static void addAlarm(Context context, AlarmModel alarm) {
        List<AlarmModel> alarms = getAlarms(context);
        alarms.add(alarm);
        saveAlarms(context, alarms);
        if (alarm.isEnabled()) {
            scheduleAlarm(context, alarm);
        }
    }

    public static void updateAlarm(Context context, AlarmModel alarm) {
        List<AlarmModel> alarms = getAlarms(context);
        for (int i = 0; i < alarms.size(); i++) {
            if (alarms.get(i).getId() == alarm.getId()) {
                alarms.set(i, alarm);
                break;
            }
        }
        saveAlarms(context, alarms);
        if (alarm.isEnabled()) {
            scheduleAlarm(context, alarm);
        } else {
            cancelAlarm(context, alarm);
        }
    }

    public static void deleteAlarm(Context context, long alarmId) {
        List<AlarmModel> alarms = getAlarms(context);
        AlarmModel toRemove = null;
        for (AlarmModel alarm : alarms) {
            if (alarm.getId() == alarmId) {
                toRemove = alarm;
                break;
            }
        }
        if (toRemove != null) {
            cancelAlarm(context, toRemove);
            alarms.remove(toRemove);
            saveAlarms(context, alarms);
        }
    }

    public static void scheduleAlarm(Context context, AlarmModel alarm) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Calendar now = Calendar.getInstance();
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, alarm.getHour());
        calendar.set(Calendar.MINUTE, alarm.getMinute());
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        boolean[] days = alarm.getDaysOfWeek();
        if (alarm.hasRecurringDays()) {
            for (int i = 0; i < 7; i++) {
                int dayIndex = calendar.get(Calendar.DAY_OF_WEEK) - 1;
                if (days[dayIndex] && calendar.after(now)) {
                    break;
                }
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }
        } else {
            if (!calendar.after(now)) {
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }
        }

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("alarm_id", alarm.getId());
        intent.putExtra("alarm_time", alarm.getFormattedTime());
        intent.putExtra("alarm_label", alarm.getLabel());
        intent.putExtra("is_math", alarm.isMathChallenge());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(alarm.getId()),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );
        }
    }

    public static void cancelAlarm(Context context, AlarmModel alarm) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(alarm.getId()),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }

    public static void rescheduleAllAlarms(Context context) {
        List<AlarmModel> alarms = getAlarms(context);
        for (AlarmModel alarm : alarms) {
            if (alarm.isEnabled()) {
                scheduleAlarm(context, alarm);
            }
        }
    }

    public static AlarmModel getNextAlarm(Context context) {
        List<AlarmModel> alarms = getAlarms(context);
        AlarmModel next = null;
        long minTime = Long.MAX_VALUE;
        long now = System.currentTimeMillis();
        Calendar nowCal = Calendar.getInstance();

        for (AlarmModel alarm : alarms) {
            if (!alarm.isEnabled()) continue;
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, alarm.getHour());
            calendar.set(Calendar.MINUTE, alarm.getMinute());
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            boolean[] days = alarm.getDaysOfWeek();
            if (alarm.hasRecurringDays()) {
                for (int i = 0; i < 7; i++) {
                    int dayIndex = calendar.get(Calendar.DAY_OF_WEEK) - 1;
                    if (days[dayIndex] && calendar.after(nowCal)) {
                        break;
                    }
                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                }
            } else {
                if (!calendar.after(nowCal)) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                }
            }

            long diff = calendar.getTimeInMillis() - now;
            if (diff < minTime) {
                minTime = diff;
                next = alarm;
            }
        }

        return next;
    }
}
