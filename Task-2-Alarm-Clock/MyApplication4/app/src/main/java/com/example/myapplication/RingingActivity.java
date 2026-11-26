package com.example.myapplication;

import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;

import java.util.Calendar;
import java.util.Random;

public class RingingActivity extends AppCompatActivity {

    private Button snoozeButton, dismissButton;
    private TextView ringingTime, ringingLabel, greetingText, mathQuestionText;
    private MaterialCardView mathCard;
    private EditText mathAnswerInput;

    private MediaPlayer mediaPlayer;
    private Vibrator vibrator;
    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;

    private boolean isMathChallenge = false;
    private int mathAnswer = 0;
    private long alarmId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setupLockscreenFlags();

        setContentView(R.layout.activity_ringing);

        snoozeButton = findViewById(R.id.snoozeButton);
        dismissButton = findViewById(R.id.dismissButton);
        ringingTime = findViewById(R.id.ringingTime);
        ringingLabel = findViewById(R.id.ringingLabel);
        greetingText = findViewById(R.id.greetingText);
        mathCard = findViewById(R.id.mathCard);
        mathQuestionText = findViewById(R.id.mathQuestionText);
        mathAnswerInput = findViewById(R.id.mathAnswerInput);

        extractIntentDetails(getIntent());

        updateGreeting();
        setupMathChallenge();
        startAlarmSoundAndVibration();

        snoozeButton.setOnClickListener(v -> snoozeAlarm());
        dismissButton.setOnClickListener(v -> attemptDismiss());
    }

    private void updateGreeting() {
        Calendar now = Calendar.getInstance();
        int hourOfDay = now.get(Calendar.HOUR_OF_DAY);

        String greeting;
        if (hourOfDay >= 5 && hourOfDay < 12) {
            greeting = "Good Morning! ☀️";
        } else if (hourOfDay >= 12 && hourOfDay < 17) {
            greeting = "Good Afternoon! ☀️";
        } else {
            greeting = "Good Evening! 🌙";
        }

        if (greetingText != null) {
            greetingText.setText(greeting);
        }
    }

    private void setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);

            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        }

        // Apply window flags for universal OEM device compatibility (Samsung, Xiaomi, Oppo, etc.)
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        );
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        setupLockscreenFlags();
        extractIntentDetails(intent);
        updateGreeting();
        setupMathChallenge();

        if (mediaPlayer == null || !mediaPlayer.isPlaying()) {
            startAlarmSoundAndVibration();
        }
    }

    private void extractIntentDetails(Intent intent) {
        if (intent != null) {
            alarmId = intent.getLongExtra("alarm_id", -1);
            String time = intent.getStringExtra("alarm_time");
            String label = intent.getStringExtra("alarm_label");
            isMathChallenge = intent.getBooleanExtra("is_math", false);

            if (time != null) ringingTime.setText(time);
            if (label != null && !label.isEmpty()) ringingLabel.setText(label.toUpperCase());
        }
    }

    private void setupMathChallenge() {
        if (isMathChallenge) {
            mathCard.setVisibility(View.VISIBLE);
            Random random = new Random();
            int a = random.nextInt(40) + 10;
            int b = random.nextInt(40) + 10;
            mathAnswer = a + b;
            mathQuestionText.setText(a + " + " + b + " = ?");
            if (mathAnswerInput != null) mathAnswerInput.setText("");
        } else {
            mathCard.setVisibility(View.GONE);
        }
    }

    private void startAlarmSoundAndVibration() {
        // Audio Focus & Volume Safeguard
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            // Guarantee non-zero stream volume for alarms
            int currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
            if (currentVol == 0) {
                int maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, Math.max(1, maxVol / 2), 0);
            }

            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AudioManager.OnAudioFocusChangeListener focusChangeListener = focusChange -> {};
                audioFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(audioAttributes)
                        .setOnAudioFocusChangeListener(focusChangeListener)
                        .build();
                audioManager.requestAudioFocus(audioFocusRequest);
            } else {
                audioManager.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
            }
        }

        // Sound Playback Fallbacks
        try {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            }
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            if (alarmUri == null) {
                alarmUri = Settings.System.DEFAULT_ALARM_ALERT_URI;
            }

            if (mediaPlayer != null) {
                stopAlarmEffects();
            }

            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(this, alarmUri);

            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();

            mediaPlayer.setAudioAttributes(audioAttributes);
            mediaPlayer.setLooping(true);
            mediaPlayer.prepare();
            mediaPlayer.start();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Vibration Pattern
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vibratorManager = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vibratorManager != null) {
                    vibrator = vibratorManager.getDefaultVibrator();
                }
            } else {
                vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }

            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = {0, 800, 800};
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void attemptDismiss() {
        if (isMathChallenge) {
            String input = mathAnswerInput.getText().toString().trim();
            if (input.isEmpty()) {
                Toast.makeText(this, "Please enter the answer to dismiss!", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int userAnswer = Integer.parseInt(input);
                if (userAnswer != mathAnswer) {
                    Toast.makeText(this, "Incorrect answer! Try again.", Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid number format", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        stopAlarmEffects();
        cancelAlarmNotification();
        Toast.makeText(this, "Alarm Dismissed!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void snoozeAlarm() {
        stopAlarmEffects();
        cancelAlarmNotification();

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);
        long snoozeId = (alarmId != -1) ? alarmId : System.currentTimeMillis();

        intent.putExtra("alarm_id", snoozeId);
        intent.putExtra("alarm_time", "Snoozed 5m");
        intent.putExtra("alarm_label", "Snoozed Alarm");
        intent.putExtra("is_math", isMathChallenge);

        int snoozeRequestCode = AlarmStorage.getSnoozeRequestCode(snoozeId);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                snoozeRequestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.MINUTE, 5);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        }

        Toast.makeText(this, "Snoozed for 5 minutes 💤", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void stopAlarmEffects() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                e.printStackTrace();
            }
            mediaPlayer = null;
        }

        if (vibrator != null) {
            try {
                vibrator.cancel();
            } catch (Exception e) {
                e.printStackTrace();
            }
            vibrator = null;
        }

        if (audioManager != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
                    audioManager.abandonAudioFocusRequest(audioFocusRequest);
                } else {
                    audioManager.abandonAudioFocus(null);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void cancelAlarmNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(AlarmStorage.getRequestCode(alarmId));
            manager.cancel(AlarmStorage.getSnoozeRequestCode(alarmId));
            manager.cancel(1001);
            manager.cancel(5001);
        }
    }

    @Override
    protected void onDestroy() {
        stopAlarmEffects();
        super.onDestroy();
    }
}
