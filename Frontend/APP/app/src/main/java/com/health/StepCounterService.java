package com.health;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.util.Calendar;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StepCounterService extends Service implements SensorEventListener {

    private static final String TAG = "StepCounterService";
    private static final String CHANNEL_ID = "StepCounterServiceChannel";
    private static final int NOTIFICATION_ID = 123;
    private static final int CONGRATS_NOTIFICATION_ID = 124;

    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private boolean isSensorPresent;

    private int totalStepsAtLastBoot = 0;
    private int stepsSinceLastSave = 0;
    private int lastSavedHour = -1;
    private String loggedInUsername;

    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;

    private static final int DAILY_TARGET_STEPS = 10000;
    private static final String PREF_LAST_CONGRATS_DATE = "last_congrats_date";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "StepCounterService onCreate");

        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        loggedInUsername = sharedPreferences.getString("loggedInUsername", null);

        // NOTE: Initializing sensor manager here is fine, but the checks to stop the service
        // must be done in onStartCommand after startForeground.
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            isSensorPresent = (stepCounterSensor != null);
        } else {
            isSensorPresent = false;
        }

        lastSavedHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "StepCounterService onStartCommand");

        // --- FIX: ALWAYS call startForeground() first ---
        createNotificationChannel();

        Intent notificationIntent = new Intent(this, DashboardActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this,
                0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Step Counter Running")
                .setContentText("Tracking your steps in the background.")
                .setSmallIcon(R.drawable.ic_steps)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();

        // This call is crucial and must happen quickly after the service starts.
        startForeground(NOTIFICATION_ID, notification);
        Log.d(TAG, "Service started in foreground.");

        // --- Now, perform the checks and stop the service if necessary ---
        if (loggedInUsername == null) {
            Log.e(TAG, "No loggedInUsername found. Service cannot track steps for a user. Stopping service.");
            stopSelf();
            return START_NOT_STICKY; // Not sticky because there's nothing to do
        }

        if (!isSensorPresent) {
            Log.e(TAG, "Step Counter Sensor Not Available. Stopping service.");
            stopSelf();
            return START_NOT_STICKY;
        }

        // If all checks pass, register the listener
        sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL);
        Log.d(TAG, "Sensor listener registered in service.");

        return START_STICKY;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int currentTotalStepsFromSensor = (int) event.values[0];

            if (totalStepsAtLastBoot == 0) {
                totalStepsAtLastBoot = currentTotalStepsFromSensor;
                Log.d(TAG, "First sensor reading in service session. Baseline set to: " + totalStepsAtLastBoot);
            }

            int stepsTaken = currentTotalStepsFromSensor - totalStepsAtLastBoot;
            totalStepsAtLastBoot = currentTotalStepsFromSensor;

            if (stepsTaken > 0) {
                stepsSinceLastSave += stepsTaken;
            }

            String currentDate = dbHelper.getCurrentDate();
            int currentHour = dbHelper.getCurrentHour();

            if (currentHour != lastSavedHour) {
                if (stepsSinceLastSave > 0) {
                    Calendar cal = Calendar.getInstance();
                    cal.set(Calendar.HOUR_OF_DAY, lastSavedHour);
                    cal.add(Calendar.HOUR_OF_DAY, -1);
                    String prevDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
                    int prevHour = cal.get(Calendar.HOUR_OF_DAY);

                    int existingStepsForPrevHour = dbHelper.getHourlySteps(loggedInUsername, prevDate, prevHour);
                    dbHelper.addOrUpdateHourlySteps(loggedInUsername, prevDate, prevHour, existingStepsForPrevHour + stepsSinceLastSave);
                    Log.d(TAG, "Saved " + stepsSinceLastSave + " steps for hour " + prevHour + " on " + prevDate + " (hour change).");
                }
                stepsSinceLastSave = 0;
                lastSavedHour = currentHour;
            }

            int existingStepsForCurrentHour = dbHelper.getHourlySteps(loggedInUsername, currentDate, currentHour);
            dbHelper.addOrUpdateHourlySteps(loggedInUsername, currentDate, currentHour, existingStepsForCurrentHour + stepsTaken);

            int totalStepsToday = dbHelper.getTotalStepsForDay(loggedInUsername, currentDate);
            String lastCongratsDate = sharedPreferences.getString(PREF_LAST_CONGRATS_DATE, "");

            if (totalStepsToday >= DAILY_TARGET_STEPS && !currentDate.equals(lastCongratsDate)) {
                sendCongratulatoryNotification(totalStepsToday);
                sharedPreferences.edit().putString(PREF_LAST_CONGRATS_DATE, currentDate).apply();
                Log.d(TAG, "Congratulatory notification sent for " + currentDate);
            }
        }
    }


    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        Log.d(TAG, "Sensor accuracy changed for " + sensor.getName() + ": " + accuracy);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "StepCounterService onDestroy");
        if (sensorManager != null && isSensorPresent) {
            sensorManager.unregisterListener(this);
            Log.d(TAG, "Sensor listener unregistered in service.");
        }
        stopForeground(true);
        Log.d(TAG, "Service stopped foreground.");

        if (loggedInUsername != null) {
            String currentDate = dbHelper.getCurrentDate();
            int currentHour = dbHelper.getCurrentHour();
            int existingSteps = dbHelper.getHourlySteps(loggedInUsername, currentDate, currentHour);
            dbHelper.addOrUpdateHourlySteps(loggedInUsername, currentDate, currentHour, existingSteps + stepsSinceLastSave);
            Log.d(TAG, "Saved remaining " + stepsSinceLastSave + " steps on service destroy for hour " + currentHour);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Step Counter Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    private void sendCongratulatoryNotification(int stepsAchieved) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.e(TAG, "NotificationManager is null. Cannot send congratulatory notification.");
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel congratsChannel = new NotificationChannel(
                    "CongratsChannel",
                    "Step Goal Achievements",
                    NotificationManager.IMPORTANCE_HIGH
            );
            congratsChannel.setDescription("Notifications for reaching step goals.");
            notificationManager.createNotificationChannel(congratsChannel);
        }

        Intent notificationIntent = new Intent(this, DashboardActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this,
                0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "CongratsChannel")
                .setSmallIcon(R.drawable.ic_steps)
                .setContentTitle("Congratulations, " + loggedInUsername + "!")
                .setContentText(String.format(Locale.getDefault(),
                        "You've reached your daily step goal of %d steps! Keep up the great work!", DAILY_TARGET_STEPS))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        notificationManager.notify(CONGRATS_NOTIFICATION_ID, builder.build());
        Log.d(TAG, "Congratulatory notification displayed.");
    }
}
