package com.example.myapplication;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public class AlarmModel {

    private final long id;
    private int hour;
    private int minute;
    private String label;
    private boolean isEnabled;
    private boolean isMathChallenge;
    private boolean isRecurring;
    private boolean[] daysOfWeek; // Index 0 = Sun, 1 = Mon, 2 = Tue, 3 = Wed, 4 = Thu, 5 = Fri, 6 = Sat

    public AlarmModel(long id, int hour, int minute, String label, boolean isEnabled, boolean isMathChallenge) {
        this(id, hour, minute, label, isEnabled, isMathChallenge, true, new boolean[]{true, true, true, true, true, true, true});
    }

    public AlarmModel(long id, int hour, int minute, String label, boolean isEnabled, boolean isMathChallenge, boolean isRecurring) {
        this(id, hour, minute, label, isEnabled, isMathChallenge, isRecurring, new boolean[]{true, true, true, true, true, true, true});
    }

    public AlarmModel(long id, int hour, int minute, String label, boolean isEnabled, boolean isMathChallenge, boolean isRecurring, boolean[] daysOfWeek) {
        this.id = id;
        this.hour = hour;
        this.minute = minute;
        this.label = label;
        this.isEnabled = isEnabled;
        this.isMathChallenge = isMathChallenge;
        this.isRecurring = isRecurring;
        if (daysOfWeek != null && daysOfWeek.length == 7) {
            this.daysOfWeek = daysOfWeek;
        } else {
            this.daysOfWeek = new boolean[]{true, true, true, true, true, true, true};
        }
    }

    public long getId() {
        return id;
    }

    public int getHour() {
        return hour;
    }

    public void setHour(int hour) {
        this.hour = hour;
    }

    public int getMinute() {
        return minute;
    }

    public void setMinute(int minute) {
        this.minute = minute;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }

    public boolean isMathChallenge() {
        return isMathChallenge;
    }

    public void setMathChallenge(boolean mathChallenge) {
        isMathChallenge = mathChallenge;
    }

    public boolean isRecurring() {
        return isRecurring;
    }

    public void setRecurring(boolean recurring) {
        isRecurring = recurring;
    }

    public boolean[] getDaysOfWeek() {
        return daysOfWeek;
    }

    public void setDaysOfWeek(boolean[] daysOfWeek) {
        if (daysOfWeek != null && daysOfWeek.length == 7) {
            this.daysOfWeek = daysOfWeek;
        }
    }

    public boolean hasRecurringDays() {
        if (daysOfWeek == null) return false;
        for (boolean b : daysOfWeek) {
            if (b) return true;
        }
        return false;
    }

    public String getRepeatSummary() {
        if (daysOfWeek == null) return "Every Day";

        boolean all = true;
        boolean weekdays = true;
        boolean weekends = true;
        boolean none = true;

        // Index 0: Sun, 1: Mon, 2: Tue, 3: Wed, 4: Thu, 5: Fri, 6: Sat
        for (int i = 0; i < 7; i++) {
            if (!daysOfWeek[i]) all = false;
            if (daysOfWeek[i]) none = false;

            if (i >= 1 && i <= 5) { // Mon-Fri
                if (!daysOfWeek[i]) weekdays = false;
                if (daysOfWeek[i]) weekends = false;
            } else { // Sun, Sat
                if (daysOfWeek[i]) weekdays = false;
                if (!daysOfWeek[i]) weekends = false;
            }
        }

        if (all) return "Every Day";
        if (weekdays) return "Weekdays";
        if (weekends) return "Weekends";
        if (none) return "Once";

        String[] shortNames = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if (daysOfWeek[i]) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(shortNames[i]);
            }
        }
        return sb.toString();
    }

    public String getFormattedTime() {
        int displayHour = hour % 12;
        if (displayHour == 0) displayHour = 12;
        String amPm = hour >= 12 ? "PM" : "AM";
        return String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, minute, amPm);
    }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("hour", hour);
        json.put("minute", minute);
        json.put("label", label);
        json.put("isEnabled", isEnabled);
        json.put("isMathChallenge", isMathChallenge);
        json.put("isRecurring", isRecurring);

        JSONArray daysArray = new JSONArray();
        if (daysOfWeek != null) {
            for (boolean b : daysOfWeek) {
                daysArray.put(b);
            }
        }
        json.put("daysOfWeek", daysArray);

        return json;
    }

    public static AlarmModel fromJsonObject(JSONObject json) throws JSONException {
        long id = json.getLong("id");
        int hour = json.getInt("hour");
        int minute = json.getInt("minute");
        String label = json.optString("label", "Alarm");
        boolean isEnabled = json.optBoolean("isEnabled", true);
        boolean isMathChallenge = json.optBoolean("isMathChallenge", false);
        boolean isRecurring = json.optBoolean("isRecurring", true);

        boolean[] days = new boolean[7];
        JSONArray daysArray = json.optJSONArray("daysOfWeek");
        if (daysArray != null && daysArray.length() == 7) {
            for (int i = 0; i < 7; i++) {
                days[i] = daysArray.optBoolean(i, true);
            }
        } else {
            for (int i = 0; i < 7; i++) days[i] = true;
        }

        return new AlarmModel(id, hour, minute, label, isEnabled, isMathChallenge, isRecurring, days);
    }
}
