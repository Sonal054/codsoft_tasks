package com.example.universityattendance;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private Button btnAddSubject;
    private LinearLayout subjectContainer;
    private TextView tvEmpty;
    private TextView tvOverallAttendance;
    private TextView tvTotalSubjects;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        databaseHelper = new DatabaseHelper(this);

        btnAddSubject = findViewById(R.id.btnAddSubject);
        subjectContainer = findViewById(R.id.subjectContainer);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvOverallAttendance = findViewById(R.id.tvOverallAttendance);
        tvTotalSubjects = findViewById(R.id.tvTotalSubjects);

        btnAddSubject.setOnClickListener(v -> showAddSubjectDialog());

        loadData();
    }

    private void loadData() {
        subjectContainer.removeAllViews();
        List<Subject> subjects = databaseHelper.getAllSubjects();

        if (subjects.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvOverallAttendance.setText(R.string.initial_percentage);
            tvTotalSubjects.setText(String.format(Locale.getDefault(), getString(R.string.total_subjects_format), 0));
            return;
        }

        tvEmpty.setVisibility(View.GONE);
        tvTotalSubjects.setText(String.format(Locale.getDefault(), getString(R.string.total_subjects_format), subjects.size()));

        int totalClassesAll = 0;
        int totalAttendedAll = 0;

        for (Subject subject : subjects) {
            totalClassesAll += subject.getTotalClasses();
            totalAttendedAll += subject.getAttendedClasses();
            addSubjectCard(subject);
        }

        if (totalClassesAll > 0) {
            double overallPct = (double) totalAttendedAll / totalClassesAll * 100.0;
            tvOverallAttendance.setText(String.format(Locale.getDefault(), "%.1f%%", overallPct));
        } else {
            tvOverallAttendance.setText(R.string.initial_percentage);
        }
    }

    private void addSubjectCard(Subject subject) {
        View cardView = getLayoutInflater().inflate(R.layout.item_subject, subjectContainer, false);

        TextView tvSubjectName = cardView.findViewById(R.id.tvSubjectName);
        TextView tvSubjectStats = cardView.findViewById(R.id.tvSubjectStats);
        TextView tvWarning = cardView.findViewById(R.id.tvWarning);
        TextView btnEdit = cardView.findViewById(R.id.btnEdit);
        TextView btnDelete = cardView.findViewById(R.id.btnDelete);
        Button btnMarkPresent = cardView.findViewById(R.id.btnMarkPresent);
        Button btnMarkAbsent = cardView.findViewById(R.id.btnMarkAbsent);
        TextView btnViewHistory = cardView.findViewById(R.id.btnViewHistory);

        tvSubjectName.setText(subject.getName());
        double pct = subject.getPercentage();
        tvSubjectStats.setText(String.format(Locale.getDefault(), "Attendance: %.1f%% (%d/%d classes)", pct, subject.getAttendedClasses(), subject.getTotalClasses()));

        if (subject.getTotalClasses() > 0 && pct < 75.0) {
            int needed = subject.getClassesNeededFor75();
            tvWarning.setText(String.format(Locale.getDefault(), "⚠ Warning: Attendance is below 75%%!\nAttend %d more classes consecutively to reach 75%%.", needed));
            tvWarning.setVisibility(View.VISIBLE);
        } else {
            tvWarning.setVisibility(View.GONE);
        }

        btnEdit.setOnClickListener(v -> showEditSubjectDialog(subject));
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog(subject));

        btnMarkPresent.setOnClickListener(v -> showDatePickerAndMarkAttendance(subject.getId(), "PRESENT"));
        btnMarkAbsent.setOnClickListener(v -> showDatePickerAndMarkAttendance(subject.getId(), "ABSENT"));

        btnViewHistory.setOnClickListener(v -> showAttendanceHistoryDialog(subject));

        subjectContainer.addView(cardView);
    }

    private void showAddSubjectDialog() {
        EditText input = new EditText(this);
        input.setHint("Enter subject name");

        new AlertDialog.Builder(this)
                .setTitle("Add New Subject")
                .setView(input)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Please enter a subject name", Toast.LENGTH_SHORT).show();
                    } else {
                        boolean success = databaseHelper.addSubject(name);
                        if (success) {
                            Toast.makeText(this, "Subject added successfully", Toast.LENGTH_SHORT).show();
                            loadData();
                        } else {
                            Toast.makeText(this, "Subject already exists or error", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditSubjectDialog(Subject subject) {
        EditText input = new EditText(this);
        input.setText(subject.getName());

        new AlertDialog.Builder(this)
                .setTitle("Edit Subject")
                .setView(input)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty()) {
                        Toast.makeText(this, "Subject name cannot be empty", Toast.LENGTH_SHORT).show();
                    } else {
                        boolean success = databaseHelper.updateSubject(subject.getId(), newName);
                        if (success) {
                            Toast.makeText(this, "Subject updated", Toast.LENGTH_SHORT).show();
                            loadData();
                        } else {
                            Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteConfirmationDialog(Subject subject) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Subject")
                .setMessage("Are you sure you want to delete '" + subject.getName() + "' and all its attendance records?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    databaseHelper.deleteSubject(subject.getId());
                    Toast.makeText(this, "Subject deleted", Toast.LENGTH_SHORT).show();
                    loadData();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDatePickerAndMarkAttendance(int subjectId, String status) {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
            String dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay);

            if (databaseHelper.isAttendanceMarked(subjectId, dateStr)) {
                Toast.makeText(this, "Attendance already marked for " + dateStr + "!", Toast.LENGTH_LONG).show();
            } else {
                boolean marked = databaseHelper.markAttendance(subjectId, dateStr, status);
                if (marked) {
                    Toast.makeText(this, "Marked " + status + " for " + dateStr, Toast.LENGTH_SHORT).show();
                    loadData();
                } else {
                    Toast.makeText(this, "Error marking attendance", Toast.LENGTH_SHORT).show();
                }
            }
        }, year, month, day);

        datePickerDialog.show();
    }

    private void showAttendanceHistoryDialog(Subject subject) {
        List<String> history = databaseHelper.getAttendanceHistory(subject.getId());

        CharSequence[] historyArray = history.toArray(new CharSequence[0]);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("History: " + subject.getName());

        if (historyArray.length == 0) {
            builder.setMessage("No attendance records found yet.");
        } else {
            builder.setItems(historyArray, null);
        }

        builder.setPositiveButton("Close", null);
        builder.show();
    }
}
