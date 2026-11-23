package com.example.task1_todolist;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private EditText etTask;
    private RecyclerView recyclerViewTasks;
    private TaskAdapter taskAdapter;
    private TextView tvTaskCount;
    private TextView tvEmptyState;
    private View ivEmptyState;
    private DatabaseHelper dbHelper;

    private final String[] priorityOptions = new String[]{"Medium", "High", "Low"};
    private final String[] categoryOptions = new String[]{"General", "Work", "Personal", "Shopping", "Study"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etTask = findViewById(R.id.etTask);
        Button btnAddTask = findViewById(R.id.btnAddTask);
        recyclerViewTasks = findViewById(R.id.recyclerViewTasks);
        tvTaskCount = findViewById(R.id.tvTaskCount);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        ivEmptyState = findViewById(R.id.ivEmptyState);

        dbHelper = new DatabaseHelper(this);

        setupRecyclerView();
        refreshTaskList();

        btnAddTask.setOnClickListener(v -> {
            String inputTask = etTask.getText().toString().trim();
            showAddEditTaskDialog(null, inputTask);
        });
    }

    private void setupRecyclerView() {
        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(new TaskAdapter.OnTaskActionListener() {
            @Override
            public void onStatusChanged(Task task, boolean isChecked) {
                dbHelper.updateTaskStatus(task.getId(), isChecked ? 1 : 0);
                refreshTaskList();
            }

            @Override
            public void onEditTask(Task task) {
                showAddEditTaskDialog(task, "");
            }

            @Override
            public void onDeleteTask(Task task) {
                showDeleteConfirmationDialog(task);
            }
        });
        recyclerViewTasks.setAdapter(taskAdapter);
    }

    private void showAddEditTaskDialog(Task taskToEdit, String initialTitle) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_task, null);
        builder.setView(dialogView);

        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
        EditText etDialogTaskTitle = dialogView.findViewById(R.id.etDialogTaskTitle);
        Spinner spinnerPriority = dialogView.findViewById(R.id.spinnerPriority);
        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        Button btnPickDate = dialogView.findViewById(R.id.btnPickDate);
        TextView tvSelectedDate = dialogView.findViewById(R.id.tvSelectedDate);
        Button btnCancelDialog = dialogView.findViewById(R.id.btnCancelDialog);
        Button btnSaveTask = dialogView.findViewById(R.id.btnSaveTask);

        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, priorityOptions
        );
        spinnerPriority.setAdapter(priorityAdapter);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, categoryOptions
        );
        spinnerCategory.setAdapter(categoryAdapter);

        final String[] selectedDate = new String[]{""};

        if (taskToEdit != null) {
            tvDialogTitle.setText("Edit Task");
            etDialogTaskTitle.setText(taskToEdit.getTask());

            for (int i = 0; i < priorityOptions.length; i++) {
                if (priorityOptions[i].equalsIgnoreCase(taskToEdit.getPriority())) {
                    spinnerPriority.setSelection(i);
                    break;
                }
            }

            for (int i = 0; i < categoryOptions.length; i++) {
                if (categoryOptions[i].equalsIgnoreCase(taskToEdit.getCategory())) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }

            if (taskToEdit.getDueDate() != null && !taskToEdit.getDueDate().isEmpty()) {
                selectedDate[0] = taskToEdit.getDueDate();
                tvSelectedDate.setText(selectedDate[0]);
            }
        } else {
            tvDialogTitle.setText("Add Task");
            if (initialTitle != null && !initialTitle.isEmpty()) {
                etDialogTaskTitle.setText(initialTitle);
            }
        }

        btnPickDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, y, m, d) -> {
                String dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d);
                selectedDate[0] = dateStr;
                tvSelectedDate.setText(dateStr);
            }, year, month, day);
            datePickerDialog.show();
        });

        AlertDialog dialog = builder.create();

        btnCancelDialog.setOnClickListener(v -> dialog.dismiss());

        btnSaveTask.setOnClickListener(v -> {
            String title = etDialogTaskTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(MainActivity.this, "Please enter a task title", Toast.LENGTH_SHORT).show();
                return;
            }

            String priority = spinnerPriority.getSelectedItem() != null
                    ? spinnerPriority.getSelectedItem().toString() : "Medium";
            String category = spinnerCategory.getSelectedItem() != null
                    ? spinnerCategory.getSelectedItem().toString() : "General";
            String dueDate = selectedDate[0];

            if (taskToEdit != null) {
                dbHelper.updateTask(taskToEdit.getId(), title, priority, category, dueDate);
                Toast.makeText(MainActivity.this, "Task updated", Toast.LENGTH_SHORT).show();
            } else {
                dbHelper.addTask(title, priority, category, dueDate);
                etTask.setText("");
                Toast.makeText(MainActivity.this, "Task added", Toast.LENGTH_SHORT).show();
            }

            dialog.dismiss();
            refreshTaskList();
        });

        dialog.show();
    }

    private void showDeleteConfirmationDialog(Task task) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Task")
                .setMessage("Are you sure you want to delete this task?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteTask(task.getId());
                    refreshTaskList();
                    Toast.makeText(MainActivity.this, "Task deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshTaskList() {
        List<Task> tasks = dbHelper.getAllTasks();
        taskAdapter.setTasks(tasks);

        int pendingCount = 0;
        for (Task task : tasks) {
            if (task.getStatus() == 0) {
                pendingCount++;
            }
        }

        if (tasks.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            ivEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            ivEmptyState.setVisibility(View.GONE);
        }

        String taskText = pendingCount == 1
                ? "1 task pending"
                : pendingCount + " tasks pending";

        tvTaskCount.setText(taskText);
        tvTaskCount.setVisibility(tasks.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
