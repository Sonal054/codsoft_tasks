package com.example.task1_todolist;

public class Task {
    private int id;
    private String task;
    private int status;
    private String priority;
    private String category;
    private String dueDate;

    public Task(int id, String task, int status, String priority, String category, String dueDate) {
        this.id = id;
        this.task = task;
        this.status = status;
        this.priority = (priority != null && !priority.isEmpty()) ? priority : "Medium";
        this.category = (category != null && !category.isEmpty()) ? category : "General";
        this.dueDate = (dueDate != null) ? dueDate : "";
    }

    public Task(int id, String task, int status) {
        this(id, task, status, "Medium", "General", "");
    }

    public int getId() {
        return id;
    }

    public String getTask() {
        return task;
    }

    public int getStatus() {
        return status;
    }

    public String getPriority() {
        return priority;
    }

    public String getCategory() {
        return category;
    }

    public String getDueDate() {
        return dueDate;
    }
}
