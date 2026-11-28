
package com.example.universityattendance;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "attendance.db";
    private static final int DATABASE_VERSION = 2;

    public static final String TABLE_SUBJECTS = "subjects";
    public static final String COLUMN_SUBJECT_ID = "id";
    public static final String COLUMN_SUBJECT_NAME = "name";

    public static final String TABLE_ATTENDANCE = "attendance";
    public static final String COLUMN_ATTENDANCE_ID = "id";
    public static final String COLUMN_ATTENDANCE_SUBJECT_ID = "subject_id";
    public static final String COLUMN_ATTENDANCE_DATE = "date";
    public static final String COLUMN_ATTENDANCE_STATUS = "status";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String CREATE_SUBJECTS_TABLE =
                "CREATE TABLE " + TABLE_SUBJECTS + " (" +
                        COLUMN_SUBJECT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COLUMN_SUBJECT_NAME + " TEXT UNIQUE" +
                        ")";

        db.execSQL(CREATE_SUBJECTS_TABLE);

        String CREATE_ATTENDANCE_TABLE =
                "CREATE TABLE " + TABLE_ATTENDANCE + " (" +
                        COLUMN_ATTENDANCE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COLUMN_ATTENDANCE_SUBJECT_ID + " INTEGER, " +
                        COLUMN_ATTENDANCE_DATE + " TEXT, " +
                        COLUMN_ATTENDANCE_STATUS + " TEXT, " +
                        "FOREIGN KEY(" + COLUMN_ATTENDANCE_SUBJECT_ID + ") REFERENCES " +
                        TABLE_SUBJECTS + "(" + COLUMN_SUBJECT_ID + ") ON DELETE CASCADE, " +
                        "UNIQUE(" + COLUMN_ATTENDANCE_SUBJECT_ID + ", " +
                        COLUMN_ATTENDANCE_DATE + ")" +
                        ")";

        db.execSQL(CREATE_ATTENDANCE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 2) {

            // Remove any existing duplicate attendance records.
            // Keep the oldest record for each subject and date.
            db.execSQL(
                    "DELETE FROM " + TABLE_ATTENDANCE +
                            " WHERE " + COLUMN_ATTENDANCE_ID +
                            " NOT IN (SELECT MIN(" + COLUMN_ATTENDANCE_ID +
                            ") FROM " + TABLE_ATTENDANCE +
                            " GROUP BY " + COLUMN_ATTENDANCE_SUBJECT_ID +
                            ", " + COLUMN_ATTENDANCE_DATE + ")"
            );

            // Prevent future duplicate attendance records.
            db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                            "index_attendance_subject_date ON " +
                            TABLE_ATTENDANCE + "(" +
                            COLUMN_ATTENDANCE_SUBJECT_ID + ", " +
                            COLUMN_ATTENDANCE_DATE + ")"
            );
        }
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);

        if (!db.isReadOnly()) {
            db.execSQL("PRAGMA foreign_keys=ON;");
        }
    }

    // Add a new subject
    public boolean addSubject(String name) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT_NAME, name.trim());

        long result = db.insert(TABLE_SUBJECTS, null, values);

        return result != -1;
    }

    // Update an existing subject
    public boolean updateSubject(int id, String newName) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT_NAME, newName.trim());

        int rows = db.update(
                TABLE_SUBJECTS,
                values,
                COLUMN_SUBJECT_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        return rows > 0;
    }

    // Delete a subject and its attendance records
    public void deleteSubject(int id) {

        SQLiteDatabase db = this.getWritableDatabase();

        db.delete(
                TABLE_ATTENDANCE,
                COLUMN_ATTENDANCE_SUBJECT_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        db.delete(
                TABLE_SUBJECTS,
                COLUMN_SUBJECT_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    // Get all subjects with attendance statistics
    public List<Subject> getAllSubjects() {

        List<Subject> subjectList = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        String query =
                "SELECT s." + COLUMN_SUBJECT_ID +
                        ", s." + COLUMN_SUBJECT_NAME + ", " +

                        "(SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                        " a WHERE a." + COLUMN_ATTENDANCE_SUBJECT_ID +
                        " = s." + COLUMN_SUBJECT_ID + ") AS total, " +

                        "(SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                        " a WHERE a." + COLUMN_ATTENDANCE_SUBJECT_ID +
                        " = s." + COLUMN_SUBJECT_ID +
                        " AND a." + COLUMN_ATTENDANCE_STATUS +
                        " = 'PRESENT') AS attended " +

                        "FROM " + TABLE_SUBJECTS +
                        " s ORDER BY s." + COLUMN_SUBJECT_NAME + " ASC";

        try (Cursor cursor = db.rawQuery(query, null)) {

            if (cursor.moveToFirst()) {
                do {
                    int id = cursor.getInt(0);
                    String name = cursor.getString(1);
                    int total = cursor.getInt(2);
                    int attended = cursor.getInt(3);

                    subjectList.add(
                            new Subject(id, name, total, attended)
                    );

                } while (cursor.moveToNext());
            }
        }

        return subjectList;
    }

    // Check whether attendance is already marked
    public boolean isAttendanceMarked(int subjectId, String date) {

        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ATTENDANCE,
                new String[]{COLUMN_ATTENDANCE_ID},
                COLUMN_ATTENDANCE_SUBJECT_ID + " = ? AND " +
                        COLUMN_ATTENDANCE_DATE + " = ?",
                new String[]{
                        String.valueOf(subjectId),
                        date
                },
                null, null, null
        )) {

            return cursor.moveToFirst();
        }
    }

    // Mark attendance
    public boolean markAttendance(int subjectId, String date, String status) {

        if (!"PRESENT".equals(status) && !"ABSENT".equals(status)) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put(COLUMN_ATTENDANCE_SUBJECT_ID, subjectId);
        values.put(COLUMN_ATTENDANCE_DATE, date);
        values.put(COLUMN_ATTENDANCE_STATUS, status);

        long result = db.insertWithOnConflict(
                TABLE_ATTENDANCE,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );

        return result != -1;
    }

    // Get attendance history of a subject
    public List<String> getAttendanceHistory(int subjectId) {

        List<String> history = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ATTENDANCE,
                new String[]{
                        COLUMN_ATTENDANCE_DATE,
                        COLUMN_ATTENDANCE_STATUS
                },
                COLUMN_ATTENDANCE_SUBJECT_ID + " = ?",
                new String[]{String.valueOf(subjectId)},
                null,
                null,
                COLUMN_ATTENDANCE_DATE + " DESC"
        )) {

            if (cursor.moveToFirst()) {
                do {
                    String date = cursor.getString(0);
                    String status = cursor.getString(1);

                    history.add(date + " - " + status);

                } while (cursor.moveToNext());
            }
        }

        return history;
    }
}
