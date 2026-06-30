package com.example.chemsburyapp.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

// Kept for compatibility; main logic is in UserDao
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME    = "chemsbury.db";
    private static final int    DB_VERSION = 5;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "email TEXT UNIQUE, password TEXT, role TEXT, status TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS reports (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "email TEXT, turbidity REAL, ph REAL, hardness REAL, tds REAL, " +
                "iron REAL, chloride REAL DEFAULT -1, nitrate REAL DEFAULT -1," +
                "date DATETIME DEFAULT CURRENT_TIMESTAMP)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS users");
        db.execSQL("DROP TABLE IF EXISTS reports");
        onCreate(db);
    }
}