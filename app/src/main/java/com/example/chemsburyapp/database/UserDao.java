package com.example.chemsburyapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class UserDao extends SQLiteOpenHelper {

    private static final String DB_NAME    = "chemsbury.db";
    private static final int    DB_VERSION = 5; // bumped for new columns

    public UserDao(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT UNIQUE, " +
                "password TEXT, " +
                "role TEXT, " +
                "status TEXT)");

        db.execSQL("CREATE TABLE reports (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT, " +
                "turbidity REAL, " +
                "ph REAL, " +
                "hardness REAL, " +
                "tds REAL, " +
                "iron REAL, " +
                "chloride REAL DEFAULT -1, " +
                "nitrate REAL DEFAULT -1, " +
                "date DATETIME DEFAULT CURRENT_TIMESTAMP)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS users");
        db.execSQL("DROP TABLE IF EXISTS reports");
        onCreate(db);
    }

    // ── Create admin if not present ──
    public void createAdminIfNotExists() {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM users WHERE role='ADMIN'", null);
        if (!c.moveToFirst()) {
            ContentValues v = new ContentValues();
            v.put("email",    "admin@chemsbury.in");
            v.put("password", "admin123");
            v.put("role",     "ADMIN");
            v.put("status",   "APPROVED");
            db.insert("users", null, v);
        }
        c.close();
    }

    // ── Register ──
    public boolean registerUser(String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        String role   = email.equalsIgnoreCase("admin@chemsbury.in") ? "ADMIN" : "ENGINEER";
        String status = role.equals("ADMIN") ? "APPROVED" : "PENDING";
        ContentValues v = new ContentValues();
        v.put("email",    email);
        v.put("password", password);
        v.put("role",     role);
        v.put("status",   status);
        return db.insert("users", null, v) != -1;
    }

    // ── Login (returns role or error string) ──
    public String loginUser(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT role, status FROM users WHERE email=? AND password=?",
                new String[]{email, password});
        if (c.moveToFirst()) {
            String role   = c.getString(0);
            String status = c.getString(1);
            c.close();
            if (!status.equals("APPROVED")) return "NOT_APPROVED";
            return role;
        }
        c.close();
        return "INVALID";
    }

    // ── Pending users ──
    public Cursor getPendingUsers() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE status='PENDING' AND role='ENGINEER'", null);
    }

    // ── Approve / Reject ──
    public void approveUser(int id) {
        ContentValues v = new ContentValues();
        v.put("status", "APPROVED");
        getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void rejectUser(int id) {
        getWritableDatabase().delete("users", "id=?", new String[]{String.valueOf(id)});
    }

    // ── Save report (7 parameters) ──
    public void saveReport(String email,
                           double turbidity, double ph,
                           double hardness, double tds,
                           double iron, double chloride, double nitrate) {
        ContentValues v = new ContentValues();
        v.put("email",     email);
        v.put("turbidity", turbidity);
        v.put("ph",        ph);
        v.put("hardness",  hardness);
        v.put("tds",       tds);
        v.put("iron",      iron);
        v.put("chloride",  chloride);
        v.put("nitrate",   nitrate);
        getWritableDatabase().insert("reports", null, v);
    }

    // ── Get all reports ──
    public Cursor getAllReports() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM reports ORDER BY id DESC", null);
    }

    // ── Delete report ──
    public void deleteReport(int id) {
        getWritableDatabase().delete("reports", "id=?", new String[]{String.valueOf(id)});
    }
}