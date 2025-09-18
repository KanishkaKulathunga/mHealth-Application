package com.health;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "HealthApp.db";
    private static final int DATABASE_VERSION = 3; // <-- Incremented version

    // Users Table
    private static final String TABLE_USERS = "users";
    private static final String COL_USERNAME = "username";
    private static final String COL_PASSWORD = "password";
    private static final String COL_HEIGHT = "height"; // in cm
    private static final String COL_WEIGHT = "weight"; // in kg
    private static final String COL_GENDER = "gender";
    private static final String COL_DIABETES = "diabetes";
    private static final String COL_HYPERTENSION = "hypertension";
    private static final String COL_CELIAC = "celiac_disease";
    private static final String COL_CKD = "ckd";
    private static final String COL_HEART_DISEASE = "heart_disease";
    private static final String COL_IBS = "ibs";
    private static final String COL_HYPERCHOLESTEROLEMIA = "hypercholesterolemia";
    private static final String COL_PEANUT_ALLERGY = "peanut_allergy";
    private static final String COL_TREE_NUT_ALLERGY = "tree_nut_allergy";
    private static final String COL_MILK_ALLERGY = "milk_allergy";
    private static final String COL_SHELLFISH_ALLERGY = "shellfish_allergy";
    private static final String COL_WHEAT_ALLERGY = "wheat_allergy";
    private static final String COL_SOY_ALLERGY = "soy_allergy";

    // Shared date/hour column names for hourly tables
    private static final String COL_DATE = "date"; // YYYY-MM-DD
    private static final String COL_HOUR = "hour"; // HH (0-23)

    // Hourly Steps Table
    private static final String TABLE_HOURLY_STEPS = "hourly_steps";
    private static final String COL_STEPS = "steps";

    // Hourly Water Table
    private static final String TABLE_HOURLY_WATER = "hourly_water";
    private static final String COL_WATER_AMOUNT = "amount"; // ml

    // Constants for Calories Table
    private static final String TABLE_HOURLY_CALORIES = "hourly_calories";
    private static final String COL_CALORIES_AMOUNT = "amount"; // kcal

    // Default Targets (kept for reference/other screens)
    private static final int DEFAULT_TARGET_STEPS = 10000;
    private static final int DEFAULT_TARGET_WATER = 2000; // 2 Liters
    private static final int DEFAULT_TARGET_CALORIES = 2000; // 2000 kcal

    // Formatters
    private final SimpleDateFormat SDF_DATE = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private final SimpleDateFormat SDF_HOUR = new SimpleDateFormat("HH", Locale.getDefault());

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // --------------------------------------------------------------------------------------------
    // Schema
    // --------------------------------------------------------------------------------------------
    @Override
    public void onCreate(SQLiteDatabase db) {
        // Users
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " (" +
                        COL_USERNAME + " TEXT PRIMARY KEY," +
                        COL_PASSWORD + " TEXT," +
                        COL_HEIGHT + " REAL," +
                        COL_WEIGHT + " REAL," +
                        COL_GENDER + " TEXT," +
                        COL_DIABETES + " INTEGER DEFAULT 0," +
                        COL_HYPERTENSION + " INTEGER DEFAULT 0," +
                        COL_CELIAC + " INTEGER DEFAULT 0," +
                        COL_CKD + " INTEGER DEFAULT 0," +
                        COL_HEART_DISEASE + " INTEGER DEFAULT 0," +
                        COL_IBS + " INTEGER DEFAULT 0," +
                        COL_HYPERCHOLESTEROLEMIA + " INTEGER DEFAULT 0," +
                        COL_PEANUT_ALLERGY + " INTEGER DEFAULT 0," +
                        COL_TREE_NUT_ALLERGY + " INTEGER DEFAULT 0," +
                        COL_MILK_ALLERGY + " INTEGER DEFAULT 0," +
                        COL_SHELLFISH_ALLERGY + " INTEGER DEFAULT 0," +
                        COL_WHEAT_ALLERGY + " INTEGER DEFAULT 0," +
                        COL_SOY_ALLERGY + " INTEGER DEFAULT 0" +
                        ")"
        );

        // Hourly Steps
        db.execSQL(
                "CREATE TABLE " + TABLE_HOURLY_STEPS + " (" +
                        COL_USERNAME + " TEXT," +
                        COL_DATE + " TEXT," +
                        COL_HOUR + " INTEGER," +
                        COL_STEPS + " INTEGER DEFAULT 0," +
                        "PRIMARY KEY (" + COL_USERNAME + ", " + COL_DATE + ", " + COL_HOUR + ")," +
                        "FOREIGN KEY(" + COL_USERNAME + ") REFERENCES " + TABLE_USERS + "(" + COL_USERNAME + ")" +
                        ")"
        );

        // Hourly Water
        db.execSQL(
                "CREATE TABLE " + TABLE_HOURLY_WATER + " (" +
                        COL_USERNAME + " TEXT," +
                        COL_DATE + " TEXT," +
                        COL_HOUR + " INTEGER," +
                        COL_WATER_AMOUNT + " INTEGER DEFAULT 0," +
                        "PRIMARY KEY (" + COL_USERNAME + ", " + COL_DATE + ", " + COL_HOUR + ")," +
                        "FOREIGN KEY(" + COL_USERNAME + ") REFERENCES " + TABLE_USERS + "(" + COL_USERNAME + ")" +
                        ")"
        );

        // Hourly Calories
        db.execSQL(
                "CREATE TABLE " + TABLE_HOURLY_CALORIES + " (" +
                        COL_USERNAME + " TEXT," +
                        COL_DATE + " TEXT," +
                        COL_HOUR + " INTEGER," +
                        COL_CALORIES_AMOUNT + " INTEGER DEFAULT 0," +
                        "PRIMARY KEY (" + COL_USERNAME + ", " + COL_DATE + ", " + COL_HOUR + ")," +
                        "FOREIGN KEY(" + COL_USERNAME + ") REFERENCES " + TABLE_USERS + "(" + COL_USERNAME + ")" +
                        ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Incremental: only create the new table(s) when upgrading from older versions
        if (oldVersion < 2) {
            db.execSQL(
                    "CREATE TABLE IF NOT EXISTS " + TABLE_HOURLY_WATER + " (" +
                            COL_USERNAME + " TEXT," +
                            COL_DATE + " TEXT," +
                            COL_HOUR + " INTEGER," +
                            COL_WATER_AMOUNT + " INTEGER DEFAULT 0," +
                            "PRIMARY KEY (" + COL_USERNAME + ", " + COL_DATE + ", " + COL_HOUR + ")," +
                            "FOREIGN KEY(" + COL_USERNAME + ") REFERENCES " + TABLE_USERS + "(" + COL_USERNAME + ")" +
                            ")"
            );
        }

        // Add new columns to the users table
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_GENDER + " TEXT");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_DIABETES + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_HYPERTENSION + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_CELIAC + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_CKD + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_HEART_DISEASE + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_IBS + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_HYPERCHOLESTEROLEMIA + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_PEANUT_ALLERGY + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_TREE_NUT_ALLERGY + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_MILK_ALLERGY + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_SHELLFISH_ALLERGY + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_WHEAT_ALLERGY + " INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_SOY_ALLERGY + " INTEGER DEFAULT 0");
        }
    }

    // --------------------------------------------------------------------------------------------
    // Users
    // --------------------------------------------------------------------------------------------
    public boolean addUser(String username, String password, double height, double weight, String gender) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_USERNAME, username);
        v.put(COL_PASSWORD, password);
        v.put(COL_HEIGHT, height);
        v.put(COL_WEIGHT, weight);
        v.put(COL_GENDER, gender); // <-- This is the new line
        long res = db.insert(TABLE_USERS, null, v);
        db.close();
        return res != -1;
    }

    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_USERNAME},
                COL_USERNAME + "=? AND " + COL_PASSWORD + "=?",
                new String[]{username, password}, null, null, null
        );
        int count = c.getCount();
        c.close();
        db.close();
        return count > 0;
    }

    public boolean checkUsernameExists(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_USERNAME},
                COL_USERNAME + "=?",
                new String[]{username}, null, null, null
        );
        int count = c.getCount();
        c.close();
        db.close();
        return count > 0;
    }

    /** Retrieves the full user profile data from the database. */
    public UserProfile getProfile(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        UserProfile profile = null;
        Cursor c = db.query(
                TABLE_USERS, null, // Select all columns
                COL_USERNAME + "=?",
                new String[]{username}, null, null, null
        );
        if (c.moveToFirst()) {
            profile = new UserProfile();
            profile.username = c.getString(c.getColumnIndexOrThrow(COL_USERNAME));
            profile.password = c.getString(c.getColumnIndexOrThrow(COL_PASSWORD));
            profile.height = c.getDouble(c.getColumnIndexOrThrow(COL_HEIGHT));
            profile.weight = c.getDouble(c.getColumnIndexOrThrow(COL_WEIGHT));
            profile.gender = c.getString(c.getColumnIndexOrThrow(COL_GENDER));
            profile.diabetes = c.getInt(c.getColumnIndexOrThrow(COL_DIABETES)) > 0;
            profile.hypertension = c.getInt(c.getColumnIndexOrThrow(COL_HYPERTENSION)) > 0;
            profile.celiac = c.getInt(c.getColumnIndexOrThrow(COL_CELIAC)) > 0;
            profile.ckd = c.getInt(c.getColumnIndexOrThrow(COL_CKD)) > 0;
            profile.heartDisease = c.getInt(c.getColumnIndexOrThrow(COL_HEART_DISEASE)) > 0;
            profile.ibs = c.getInt(c.getColumnIndexOrThrow(COL_IBS)) > 0;
            profile.hypercholesterolemia = c.getInt(c.getColumnIndexOrThrow(COL_HYPERCHOLESTEROLEMIA)) > 0;
            profile.peanutAllergy = c.getInt(c.getColumnIndexOrThrow(COL_PEANUT_ALLERGY)) > 0;
            profile.treeNutAllergy = c.getInt(c.getColumnIndexOrThrow(COL_TREE_NUT_ALLERGY)) > 0;
            profile.milkAllergy = c.getInt(c.getColumnIndexOrThrow(COL_MILK_ALLERGY)) > 0;
            profile.shellfishAllergy = c.getInt(c.getColumnIndexOrThrow(COL_SHELLFISH_ALLERGY)) > 0;
            profile.wheatAllergy = c.getInt(c.getColumnIndexOrThrow(COL_WHEAT_ALLERGY)) > 0;
            profile.soyAllergy = c.getInt(c.getColumnIndexOrThrow(COL_SOY_ALLERGY)) > 0;
        }
        c.close();
        db.close();
        return profile;
    }

    /** Updates an existing user's profile with new data. */
    public boolean updateProfile(UserProfile profile) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_HEIGHT, profile.height);
        v.put(COL_WEIGHT, profile.weight);
        v.put(COL_GENDER, profile.gender);
        v.put(COL_DIABETES, profile.diabetes);
        v.put(COL_HYPERTENSION, profile.hypertension);
        v.put(COL_CELIAC, profile.celiac);
        v.put(COL_CKD, profile.ckd);
        v.put(COL_HEART_DISEASE, profile.heartDisease);
        v.put(COL_IBS, profile.ibs);
        v.put(COL_HYPERCHOLESTEROLEMIA, profile.hypercholesterolemia);
        v.put(COL_PEANUT_ALLERGY, profile.peanutAllergy);
        v.put(COL_TREE_NUT_ALLERGY, profile.treeNutAllergy);
        v.put(COL_MILK_ALLERGY, profile.milkAllergy);
        v.put(COL_SHELLFISH_ALLERGY, profile.shellfishAllergy);
        v.put(COL_WHEAT_ALLERGY, profile.wheatAllergy);
        v.put(COL_SOY_ALLERGY, profile.soyAllergy);
        int rowsAffected = db.update(
                TABLE_USERS, v,
                COL_USERNAME + "=?",
                new String[]{profile.username}
        );
        db.close();
        return rowsAffected > 0;
    }


    // --------------------------------------------------------------------------------------------
    // Steps
    // --------------------------------------------------------------------------------------------
    public int getStepsForToday(String username) {
        return getTotalStepsForDay(username, getCurrentDate());
    }

    public int getHourlySteps(String username, String date, int hour) {
        SQLiteDatabase db = this.getReadableDatabase();
        int steps = 0;
        Cursor c = db.rawQuery(
                "SELECT " + COL_STEPS + " FROM " + TABLE_HOURLY_STEPS +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=? AND " + COL_HOUR + "=?",
                new String[]{username, date, String.valueOf(hour)}
        );
        if (c.moveToFirst()) steps = c.getInt(c.getColumnIndexOrThrow(COL_STEPS));
        c.close();
        db.close();
        return steps;
    }

    public void addOrUpdateHourlySteps(String username, String date, int hour, int steps) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_USERNAME, username);
        v.put(COL_DATE, date);
        v.put(COL_HOUR, hour);
        v.put(COL_STEPS, steps);
        int rows = db.update(
                TABLE_HOURLY_STEPS, v,
                COL_USERNAME + "=? AND " + COL_DATE + "=? AND " + COL_HOUR + "=?",
                new String[]{username, date, String.valueOf(hour)}
        );
        if (rows == 0) db.insert(TABLE_HOURLY_STEPS, null, v);
        db.close();
    }

    public int getTotalStepsForDay(String username, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        int total = 0;
        Cursor c = db.rawQuery(
                "SELECT SUM(" + COL_STEPS + ") FROM " + TABLE_HOURLY_STEPS +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=?",
                new String[]{username, date}
        );
        if (c.moveToFirst()) total = c.getInt(0);
        c.close();
        db.close();
        return total;
    }

    public List<Integer> getTodayReport(String username) {
        List<Integer> list = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) list.add(0);

        SQLiteDatabase db = this.getReadableDatabase();
        String today = getCurrentDate();
        Cursor c = db.rawQuery(
                "SELECT " + COL_HOUR + ", " + COL_STEPS +
                        " FROM " + TABLE_HOURLY_STEPS +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=?",
                new String[]{username, today}
        );
        if (c.moveToFirst()) {
            do {
                int h = c.getInt(c.getColumnIndexOrThrow(COL_HOUR));
                int v = c.getInt(c.getColumnIndexOrThrow(COL_STEPS));
                if (h >= 0 && h < 24) list.set(h, v);
            } while (c.moveToNext());
        }
        c.close();
        db.close();
        return list;
    }

    public List<ReportEntry> getWeekReport(String username) {
        List<ReportEntry> out = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            String date = df.format(cal.getTime());
            out.add(new ReportEntry(dayFmt.format(cal.getTime()), getTotalStepsForDay(username, date)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    public List<ReportEntry> getMonthReport(String username) {
        List<ReportEntry> out = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat mdFmt = new SimpleDateFormat("MMM dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -29);
        for (int i = 0; i < 30; i++) {
            String date = df.format(cal.getTime());
            out.add(new ReportEntry(mdFmt.format(cal.getTime()), getTotalStepsForDay(username, date)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    // --------------------------------------------------------------------------------------------
    // Water (matches WaterTrackerActivity)
    // --------------------------------------------------------------------------------------------

    /** Add a water intake event (in ml) at a specific Date; accumulates within the hour. */
    public void insertWaterIntake(String username, int amountMl, Date when) {
        String date = SDF_DATE.format(when);
        int hour = Integer.parseInt(SDF_HOUR.format(when));
        int current = getHourlyWater(username, date, hour);
        addOrUpdateHourlyWater(username, date, hour, current + amountMl);
    }

    /** Returns today's total water (ml). */
    public int getWaterForToday(String username) {
        return getTotalWaterForDay(username, getCurrentDate());
    }

    /** Returns a 24-sized list (ml per hour) for today. */
    public List<Integer> getTodayWaterReport(String username) {
        List<Integer> list = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) list.add(0);

        SQLiteDatabase db = this.getReadableDatabase();
        String today = getCurrentDate();
        Cursor c = db.rawQuery(
                "SELECT " + COL_HOUR + ", " + COL_WATER_AMOUNT +
                        " FROM " + TABLE_HOURLY_WATER +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=?",
                new String[]{username, today}
        );
        if (c.moveToFirst()) {
            do {
                int h = c.getInt(c.getColumnIndexOrThrow(COL_HOUR));
                int v = c.getInt(c.getColumnIndexOrThrow(COL_WATER_AMOUNT));
                if (h >= 0 && h < 24) list.set(h, v);
            } while (c.moveToNext());
        }
        c.close();
        db.close();
        return list;
    }

    /** 7 entries (label = Mon/Tue/..., value = ml that day). */
    public List<ReportEntry> getWeekWaterReport(String username) {
        List<ReportEntry> out = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            String date = df.format(cal.getTime());
            out.add(new ReportEntry(dayFmt.format(cal.getTime()), getTotalWaterForDay(username, date)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    /** 30 entries (label = "MMM dd", value = ml that day). */
    public List<ReportEntry> getMonthWaterReport(String username) {
        List<ReportEntry> out = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat mdFmt = new SimpleDateFormat("MMM dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -29);
        for (int i = 0; i < 30; i++) {
            String date = df.format(cal.getTime());
            out.add(new ReportEntry(mdFmt.format(cal.getTime()), getTotalWaterForDay(username, date)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    // --- Internal helpers for water table ---
    private int getHourlyWater(String username, String date, int hour) {
        SQLiteDatabase db = this.getReadableDatabase();
        int amount = 0;
        Cursor c = db.rawQuery(
                "SELECT " + COL_WATER_AMOUNT + " FROM " + TABLE_HOURLY_WATER +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=? AND " + COL_HOUR + "=?",
                new String[]{username, date, String.valueOf(hour)}
        );
        if (c.moveToFirst()) amount = c.getInt(c.getColumnIndexOrThrow(COL_WATER_AMOUNT));
        c.close();
        db.close();
        return amount;
    }

    private void addOrUpdateHourlyWater(String username, String date, int hour, int amount) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_USERNAME, username);
        v.put(COL_DATE, date);
        v.put(COL_HOUR, hour);
        v.put(COL_WATER_AMOUNT, amount);
        int rows = db.update(
                TABLE_HOURLY_WATER, v,
                COL_USERNAME + "=? AND " + COL_DATE + "=? AND " + COL_HOUR + "=?",
                new String[]{username, date, String.valueOf(hour)}
        );
        if (rows == 0) db.insert(TABLE_HOURLY_WATER, null, v);
        db.close();
    }

    private int getTotalWaterForDay(String username, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        int total = 0;
        Cursor c = db.rawQuery(
                "SELECT SUM(" + COL_WATER_AMOUNT + ") FROM " + TABLE_HOURLY_WATER +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=?",
                new String[]{username, date}
        );
        if (c.moveToFirst()) total = c.getInt(0);
        c.close();
        db.close();
        return total;
    }

    // --------------------------------------------------------------------------------------------
    // Calories Tracking

    /** Add a calorie intake (in kcal) at a specific Date; accumulates within the hour. */
    public void insertCalories(String username, int amountKcal, Date when) {
        String date = SDF_DATE.format(when);
        int hour = Integer.parseInt(SDF_HOUR.format(when));
        int current = getHourlyCalories(username, date, hour);
        addOrUpdateHourlyCalories(username, date, hour, current + amountKcal);
    }

    /** Returns today's total calories (kcal). */
    public int getCaloriesForToday(String username) {
        return getTotalCaloriesForDay(username, getCurrentDate());
    }

    /** Returns a 24-sized list (kcal per hour) for today. */
    public List<Integer> getTodayCaloriesReport(String username) {
        List<Integer> list = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) list.add(0);

        SQLiteDatabase db = this.getReadableDatabase();
        String today = getCurrentDate();
        Cursor c = db.rawQuery(
                "SELECT " + COL_HOUR + ", " + COL_CALORIES_AMOUNT +
                        " FROM " + TABLE_HOURLY_CALORIES +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=?",
                new String[]{username, today}
        );
        if (c.moveToFirst()) {
            do {
                int h = c.getInt(c.getColumnIndexOrThrow(COL_HOUR));
                int v = c.getInt(c.getColumnIndexOrThrow(COL_CALORIES_AMOUNT));
                if (h >= 0 && h < 24) list.set(h, v);
            } while (c.moveToNext());
        }
        c.close();
        db.close();
        return list;
    }

    /** 7 entries (label = Mon/Tue/..., value = kcal that day). */
    public List<ReportEntry> getWeekCaloriesReport(String username) {
        List<ReportEntry> out = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            String date = df.format(cal.getTime());
            out.add(new ReportEntry(dayFmt.format(cal.getTime()), getTotalCaloriesForDay(username, date)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    /** 30 entries (label = "MMM dd", value = kcal that day). */
    public List<ReportEntry> getMonthCaloriesReport(String username) {
        List<ReportEntry> out = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat mdFmt = new SimpleDateFormat("MMM dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -29);
        for (int i = 0; i < 30; i++) {
            String date = df.format(cal.getTime());
            out.add(new ReportEntry(mdFmt.format(cal.getTime()), getTotalCaloriesForDay(username, date)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    // --- Internal helpers for calories table ---
    private int getHourlyCalories(String username, String date, int hour) {
        SQLiteDatabase db = this.getReadableDatabase();
        int amount = 0;
        Cursor c = db.rawQuery(
                "SELECT " + COL_CALORIES_AMOUNT + " FROM " + TABLE_HOURLY_CALORIES +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=? AND " + COL_HOUR + "=?",
                new String[]{username, date, String.valueOf(hour)}
        );
        if (c.moveToFirst()) amount = c.getInt(c.getColumnIndexOrThrow(COL_CALORIES_AMOUNT));
        c.close();
        db.close();
        return amount;
    }

    private void addOrUpdateHourlyCalories(String username, String date, int hour, int amount) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_USERNAME, username);
        v.put(COL_DATE, date);
        v.put(COL_HOUR, hour);
        v.put(COL_CALORIES_AMOUNT, amount);
        int rows = db.update(
                TABLE_HOURLY_CALORIES, v,
                COL_USERNAME + "=? AND " + COL_DATE + "=? AND " + COL_HOUR + "=?",
                new String[]{username, date, String.valueOf(hour)}
        );
        if (rows == 0) db.insert(TABLE_HOURLY_CALORIES, null, v);
        db.close();
    }

    private int getTotalCaloriesForDay(String username, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        int total = 0;
        Cursor c = db.rawQuery(
                "SELECT SUM(" + COL_CALORIES_AMOUNT + ") FROM " + TABLE_HOURLY_CALORIES +
                        " WHERE " + COL_USERNAME + "=? AND " + COL_DATE + "=?",
                new String[]{username, date}
        );
        if (c.moveToFirst()) total = c.getInt(0);
        c.close();
        db.close();
        return total;
    }

    public double getHeight(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        double height = -1.0;
        Cursor c = db.query(
                TABLE_USERS,
                new String[]{COL_HEIGHT},
                COL_USERNAME + "=?",
                new String[]{username},
                null,
                null,
                null
        );
        if (c.moveToFirst()) {
            height = c.getDouble(c.getColumnIndexOrThrow(COL_HEIGHT));
        }
        c.close();
        db.close();
        return height;
    }


    // --------------------------------------------------------------------------------------------
    // Misc helpers
    // --------------------------------------------------------------------------------------------
    public int getCurrentHour() {
        return Integer.parseInt(SDF_HOUR.format(new Date()));
    }

    public String getCurrentDate() {
        return SDF_DATE.format(new Date());
    }
}