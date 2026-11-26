package com.example.task1_todolist;

import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskActionListener {
        void onStatusChanged(Task task, boolean isChecked);
        void onEditTask(Task task);
        void onDeleteTask(Task task);
    }

    private List<Task> tasks = new ArrayList<>();
    private final OnTaskActionListener actionListener;

    public TaskAdapter(OnTaskActionListener actionListener) {
        this.actionListener = actionListener;
    }

    public void setTasks(List<Task> newTasks) {
        this.tasks = (newTasks != null) ? newTasks : new ArrayList<>();
        notifyDataSetChanged();
    }

    public Task getTaskAt(int position) {
        if (position >= 0 && position < tasks.size()) {
            return tasks.get(position);
        }
        return null;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {

        private final View viewPriorityIndicator;
        private final CheckBox cbTask;
        private final TextView tvTaskName;
        private final TextView tvCategory;
        private final TextView tvDueDate;
        private final ImageView btnEditTask;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            viewPriorityIndicator = itemView.findViewById(R.id.viewPriorityIndicator);
            cbTask = itemView.findViewById(R.id.cbTask);
            tvTaskName = itemView.findViewById(R.id.tvTaskName);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvDueDate = itemView.findViewById(R.id.tvDueDate);
            btnEditTask = itemView.findViewById(R.id.btnEditTask);
        }

        public void bind(Task task) {
            tvTaskName.setText(task.getTask());
            tvCategory.setText(task.getCategory());

            if (task.getDueDate() != null && !task.getDueDate().isEmpty()) {
                tvDueDate.setText("📅 " + task.getDueDate());
                tvDueDate.setVisibility(View.VISIBLE);
            } else {
                tvDueDate.setVisibility(View.GONE);
            }

            // Priority Indicator Color
            int priorityColor;
            String priority = task.getPriority();
            if ("High".equalsIgnoreCase(priority)) {
                priorityColor = Color.parseColor("#FF5252");
            } else if ("Low".equalsIgnoreCase(priority)) {
                priorityColor = Color.parseColor("#4CAF50");
            } else {
                priorityColor = Color.parseColor("#FFB300"); // Medium
            }
            viewPriorityIndicator.setBackgroundColor(priorityColor);

            // Completed styling
            cbTask.setOnCheckedChangeListener(null);
            cbTask.setChecked(task.getStatus() == 1);

            if (task.getStatus() == 1) {
                tvTaskName.setPaintFlags(tvTaskName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tvTaskName.setTextColor(0xFF858397);
            } else {
                tvTaskName.setPaintFlags(tvTaskName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                tvTaskName.setTextColor(0xFF242238);
            }

            cbTask.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (actionListener != null) {
                    actionListener.onStatusChanged(task, isChecked);
                }
            });

            itemView.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onEditTask(task);
                }
            });

            btnEditTask.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onEditTask(task);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onDeleteTask(task);
                }
                return true;
            });
        }
    }
}
