package com.example.myapplication;

import android.Manifest;
import android.app.AlarmManager;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements AlarmAdapter.OnAlarmChangeListener {

    private TextView currentTime, emptyAlarmText, nextAlarmTitle, nextAlarmCountdown;
    private RecyclerView alarmsRecyclerView;

    private AlarmAdapter alarmAdapter;
    private List<AlarmModel> alarmList;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault());
            currentTime.setText(sdf.format(new Date()));
            updateNextAlarmCountdown();
            handler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver alarmFiredReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadAlarms();
        }
    };

    private boolean receiverRegistered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        currentTime = findViewById(R.id.currentTime);
        emptyAlarmText = findViewById(R.id.emptyAlarmText);
        nextAlarmTitle = findViewById(R.id.nextAlarmTitle);
        nextAlarmCountdown = findViewById(R.id.nextAlarmCountdown);
        alarmsRecyclerView = findViewById(R.id.alarmsRecyclerView);
        ExtendedFloatingActionButton addAlarmButton = findViewById(R.id.addAlarmButton);

        alarmsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        handler.post(clockRunnable);

        checkPermissions();

        loadAlarms();

        addAlarmButton.setOnClickListener(v -> showAddAlarmDialog());
    }

    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void loadAlarms() {
        alarmList = AlarmStorage.getAlarms(this);
        alarmAdapter = new AlarmAdapter(this, alarmList, this);
        alarmsRecyclerView.setAdapter(alarmAdapter);

        updateUIState();
    }

    private void updateUIState() {
        if (alarmList == null || alarmList.isEmpty()) {
            emptyAlarmText.setVisibility(View.VISIBLE);
            alarmsRecyclerView.setVisibility(View.GONE);
        } else {
            emptyAlarmText.setVisibility(View.GONE);
            alarmsRecyclerView.setVisibility(View.VISIBLE);
        }
        updateNextAlarmCountdown();
    }

    @Override
    public void onAlarmChanged() {
        updateUIState();
    }

    @Override
    public void onAlarmEdit(AlarmModel alarm) {
        showEditAlarmDialog(alarm);
    }

    private void showEditAlarmDialog(AlarmModel alarm) {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> showLabelDialog(alarm, hourOfDay, minute),
                alarm.getHour(),
                alarm.getMinute(),
                false
        );

        timePickerDialog.show();
    }

    private void updateNextAlarmCountdown() {
        AlarmModel nextAlarm = AlarmStorage.getNextAlarm(this);
        if (nextAlarm == null) {
            nextAlarmTitle.setText("No Alarms Active");
            nextAlarmCountdown.setText("Tap + Add Alarm to set one");
            return;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, nextAlarm.getHour());
        calendar.set(Calendar.MINUTE, nextAlarm.getMinute());
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        long now = System.currentTimeMillis();
        Calendar nowCal = Calendar.getInstance();

        boolean[] days = nextAlarm.getDaysOfWeek();
        if (nextAlarm.hasRecurringDays()) {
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

        long diffMs = calendar.getTimeInMillis() - now;
        long diffMinutes = (diffMs / (1000 * 60)) % 60;
        long diffHours = (diffMs / (1000 * 60 * 60));

        String countdownStr;
        if (diffHours > 0) {
            countdownStr = String.format(Locale.getDefault(), "Rings in %dh %dm (%s)", diffHours, diffMinutes, nextAlarm.getFormattedTime());
        } else if (diffMinutes > 0) {
            countdownStr = String.format(Locale.getDefault(), "Rings in %dm (%s)", diffMinutes, nextAlarm.getFormattedTime());
        } else {
            countdownStr = String.format(Locale.getDefault(), "Rings in less than a minute (%s)", nextAlarm.getFormattedTime());
        }

        String labelInfo = nextAlarm.getLabel();
        if (labelInfo == null || labelInfo.trim().isEmpty()) {
            labelInfo = "Next Alarm";
        }

        nextAlarmTitle.setText(labelInfo);
        nextAlarmCountdown.setText(countdownStr);
    }

    private void showAddAlarmDialog() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Please grant permission to schedule exact alarms", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            return;
        }

        Calendar now = Calendar.getInstance();

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> showLabelDialog(null, hourOfDay, minute),
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                false
        );

        timePickerDialog.show();
    }

    private void showLabelDialog(AlarmModel existingAlarm, int hour, int minute) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingAlarm != null ? "Edit Alarm" : "Alarm Details");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(50, 20, 50, 10);

        final EditText labelInput = new EditText(this);
        labelInput.setHint("Alarm Label (e.g. Work, Workout)");
        if (existingAlarm != null) {
            labelInput.setText(existingAlarm.getLabel());
        }
        container.addView(labelInput);

        View spacer1 = new View(this);
        spacer1.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 20));
        container.addView(spacer1);

        TextView repeatTitle = new TextView(this);
        repeatTitle.setText("Repeat Days");
        repeatTitle.setTextSize(15);
        repeatTitle.setTypeface(null, Typeface.BOLD);
        repeatTitle.setTextColor(0xFF392080);
        container.addView(repeatTitle);

        LinearLayout presetsLayout = new LinearLayout(this);
        presetsLayout.setOrientation(LinearLayout.HORIZONTAL);
        presetsLayout.setPadding(0, 10, 0, 10);

        Button btnEveryDay = new Button(this, null, android.R.attr.buttonStyleSmall);
        btnEveryDay.setText("Every Day");
        btnEveryDay.setTextSize(11);

        Button btnWeekdays = new Button(this, null, android.R.attr.buttonStyleSmall);
        btnWeekdays.setText("Weekdays");
        btnWeekdays.setTextSize(11);

        Button btnWeekends = new Button(this, null, android.R.attr.buttonStyleSmall);
        btnWeekends.setText("Weekends");
        btnWeekends.setTextSize(11);

        presetsLayout.addView(btnEveryDay);
        presetsLayout.addView(btnWeekdays);
        presetsLayout.addView(btnWeekends);
        container.addView(presetsLayout);

        final CheckBox[] dayBoxes = new CheckBox[7];
        String[] dayNames = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        boolean[] initialDays = existingAlarm != null ? existingAlarm.getDaysOfWeek() : new boolean[]{true, true, true, true, true, true, true};

        LinearLayout daysRow1 = new LinearLayout(this);
        daysRow1.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout daysRow2 = new LinearLayout(this);
        daysRow2.setOrientation(LinearLayout.HORIZONTAL);

        for (int i = 0; i < 7; i++) {
            dayBoxes[i] = new CheckBox(this);
            dayBoxes[i].setText(dayNames[i]);
            dayBoxes[i].setChecked(initialDays[i]);
            dayBoxes[i].setTextSize(12);
            if (i < 4) {
                daysRow1.addView(dayBoxes[i]);
            } else {
                daysRow2.addView(dayBoxes[i]);
            }
        }

        container.addView(daysRow1);
        container.addView(daysRow2);

        btnEveryDay.setOnClickListener(v -> {
            for (int i = 0; i < 7; i++) dayBoxes[i].setChecked(true);
        });

        btnWeekdays.setOnClickListener(v -> {
            for (int i = 0; i < 7; i++) {
                dayBoxes[i].setChecked(i >= 1 && i <= 5);
            }
        });

        btnWeekends.setOnClickListener(v -> {
            for (int i = 0; i < 7; i++) {
                dayBoxes[i].setChecked(i == 0 || i == 6);
            }
        });

        View spacer2 = new View(this);
        spacer2.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 20));
        container.addView(spacer2);

        final CheckBox mathCheckBox = new CheckBox(this);
        mathCheckBox.setText("Require Math Challenge to Dismiss 🧩");
        if (existingAlarm != null) {
            mathCheckBox.setChecked(existingAlarm.isMathChallenge());
        }
        container.addView(mathCheckBox);

        builder.setView(container);

        builder.setPositiveButton("Save Alarm", (dialog, which) -> {
            String label = labelInput.getText().toString().trim();
            if (label.isEmpty()) {
                label = "Alarm";
            }
            boolean isMath = mathCheckBox.isChecked();

            boolean[] selectedDays = new boolean[7];
            for (int i = 0; i < 7; i++) {
                selectedDays[i] = dayBoxes[i].isChecked();
            }

            if (existingAlarm != null) {
                existingAlarm.setHour(hour);
                existingAlarm.setMinute(minute);
                existingAlarm.setLabel(label);
                existingAlarm.setMathChallenge(isMath);
                existingAlarm.setDaysOfWeek(selectedDays);
                existingAlarm.setEnabled(true);
                AlarmStorage.updateAlarm(this, existingAlarm);
                Toast.makeText(this, "Alarm updated for " + existingAlarm.getFormattedTime(), Toast.LENGTH_SHORT).show();
            } else {
                AlarmModel newAlarm = new AlarmModel(
                        System.currentTimeMillis(),
                        hour,
                        minute,
                        label,
                        true,
                        isMath,
                        true,
                        selectedDays
                );
                AlarmStorage.addAlarm(this, newAlarm);
                Toast.makeText(this, "Alarm set for " + newAlarm.getFormattedTime() + " (" + newAlarm.getRepeatSummary() + ")", Toast.LENGTH_SHORT).show();
            }

            loadAlarms();
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter("com.example.myapplication.ALARM_FIRED");
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(alarmFiredReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(alarmFiredReceiver, filter);
            }
            receiverRegistered = true;
        }
        loadAlarms();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (receiverRegistered) {
            unregisterReceiver(alarmFiredReceiver);
            receiverRegistered = false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(clockRunnable);
    }
}
