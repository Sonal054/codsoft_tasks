package com.example.task1_todolist;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "TodoDatabase.db";
    private static final int DATABASE_VERSION = 2;

    public static final String TABLE_NAME = "tasks";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_TASK = "task";
    public static final String COLUMN_STATUS = "status";
    public static final String COLUMN_PRIORITY = "priority";
    public static final String COLUMN_CATEGORY = "category";
    public static final String COLUMN_DUE_DATE = "due_date";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String query = "CREATE TABLE " + TABLE_NAME + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TASK + " TEXT, " +
                COLUMN_STATUS + " INTEGER DEFAULT 0, " +
                COLUMN_PRIORITY + " TEXT DEFAULT 'Medium', " +
                COLUMN_CATEGORY + " TEXT DEFAULT 'General', " +
                COLUMN_DUE_DATE + " TEXT DEFAULT '')";
        db.execSQL(query);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_NAME + " ADD COLUMN " + COLUMN_PRIORITY + " TEXT DEFAULT 'Medium'");
            db.execSQL("ALTER TABLE " + TABLE_NAME + " ADD COLUMN " + COLUMN_CATEGORY + " TEXT DEFAULT 'General'");
            db.execSQL("ALTER TABLE " + TABLE_NAME + " ADD COLUMN " + COLUMN_DUE_DATE + " TEXT DEFAULT ''");
        }
    }

    public void addTask(String task, String priority, String category, String dueDate) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TASK, task);
        values.put(COLUMN_STATUS, 0);
        values.put(COLUMN_PRIORITY, priority != null ? priority : "Medium");
        values.put(COLUMN_CATEGORY, category != null ? category : "General");
        values.put(COLUMN_DUE_DATE, dueDate != null ? dueDate : "");
        db.insert(TABLE_NAME, null, values);
        db.close();
    }

    public void addTask(String task) {
        addTask(task, "Medium", "General", "");
    }

    public void updateTask(int id, String task, String priority, String category, String dueDate) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TASK, task);
        values.put(COLUMN_PRIORITY, priority != null ? priority : "Medium");
        values.put(COLUMN_CATEGORY, category != null ? category : "General");
        values.put(COLUMN_DUE_DATE, dueDate != null ? dueDate : "");
        db.update(TABLE_NAME, values, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
    }

    public List<Task> getAllTasks() {
        List<Task> taskList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_NAME, null, null, null, null, null, COLUMN_ID + " DESC");

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndex(COLUMN_ID);
                int taskIdx = cursor.getColumnIndex(COLUMN_TASK);
                int statusIdx = cursor.getColumnIndex(COLUMN_STATUS);
                int priorityIdx = cursor.getColumnIndex(COLUMN_PRIORITY);
                int categoryIdx = cursor.getColumnIndex(COLUMN_CATEGORY);
                int dueDateIdx = cursor.getColumnIndex(COLUMN_DUE_DATE);

                do {
                    int id = (idIdx != -1 && !cursor.isNull(idIdx)) ? cursor.getInt(idIdx) : 0;
                    String taskName = (taskIdx != -1 && !cursor.isNull(taskIdx)) ? cursor.getString(taskIdx) : "";
                    int status = (statusIdx != -1 && !cursor.isNull(statusIdx)) ? cursor.getInt(statusIdx) : 0;
                    String priority = (priorityIdx != -1 && !cursor.isNull(priorityIdx)) ? cursor.getString(priorityIdx) : "Medium";
                    String category = (categoryIdx != -1 && !cursor.isNull(categoryIdx)) ? cursor.getString(categoryIdx) : "General";
                    String dueDate = (dueDateIdx != -1 && !cursor.isNull(dueDateIdx)) ? cursor.getString(dueDateIdx) : "";

                    taskList.add(new Task(id, taskName, status, priority, category, dueDate));
                } while (cursor.moveToNext());
            }
            cursor.close();
        }
        db.close();
        return taskList;
    }

    public void deleteTask(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NAME, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
    }

    public void clearCompletedTasks() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NAME, COLUMN_STATUS + "=?", new String[]{"1"});
        db.close();
    }

    public void updateTaskStatus(int id, int status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, status);
        db.update(TABLE_NAME, values, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
    }
}
