package com.health; // Make sure this matches your package name

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log; // Import Log for debugging
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private TextView welcomeTextView;
    private TextView textStepsProgress;
    private TextView textWaterProgress;
    private TextView textCaloriesProgress;

    private CircularProgressBarView circularProgressBarSteps; // Reference to custom view
    private CircularProgressBarView circularProgressBarWater;
    private CircularProgressBarView circularProgressBarCalories;

    private CardView cardSteps, cardWater, cardCalories;

    private LinearLayout skinScan, breastScan, diabetesPrediction, therapy, itemHeart, itemProfile, itemDiet, itemLogout;


    private int currentStepsToday = 0; // Steps taken in the current session/day
    private int totalStepsAtStartOfDay = 0; // Total steps from sensor at the start of day/app launch
    private boolean isFirstSensorReading = true; // Flag for the first sensor read after app launch/reset
    private String loggedInUsername;
    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;

    private static final int PERMISSION_REQUEST_ACTIVITY_RECOGNITION = 1;
    private static final int REQUEST_CODE_NOTIFICATION_PERMISSION = 2;
    private static final String TAG = "DashboardActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        loggedInUsername = sharedPreferences.getString("loggedInUsername", null);

        Log.d(TAG, "onCreate: loggedInUsername = " + loggedInUsername);

        if (loggedInUsername == null) {
            Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        // Initialize UI elements and log their presence
        welcomeTextView = findViewById(R.id.welcomeTextView);
        Log.d(TAG, "onCreate: welcomeTextView = " + (welcomeTextView != null ? "found" : "null"));
        textStepsProgress = findViewById(R.id.textStepsProgress);
        Log.d(TAG, "onCreate: textStepsProgress = " + (textStepsProgress != null ? "found" : "null"));
        textWaterProgress = findViewById(R.id.textWaterProgress);
        Log.d(TAG, "onCreate: textWaterProgress = " + (textWaterProgress != null ? "found" : "null"));
        textCaloriesProgress = findViewById(R.id.textCaloriesProgress);
        Log.d(TAG, "onCreate: textCaloriesProgress = " + (textCaloriesProgress != null ? "found" : "null"));

        circularProgressBarSteps = findViewById(R.id.circularProgressBarSteps);
        Log.d(TAG, "onCreate: circularProgressBarSteps = " + (circularProgressBarSteps != null ? "found" : "null"));
        circularProgressBarWater = findViewById(R.id.circularProgressBarWater);
        Log.d(TAG, "onCreate: circularProgressBarWater = " + (circularProgressBarWater != null ? "found" : "null"));
        circularProgressBarCalories = findViewById(R.id.circularProgressBarCalories);
        Log.d(TAG, "onCreate: circularProgressBarCalories = " + (circularProgressBarCalories != null ? "found" : "null"));

        cardSteps = findViewById(R.id.cardSteps);
        Log.d(TAG, "onCreate: cardSteps = " + (cardSteps != null ? "found" : "null"));
        cardWater = findViewById(R.id.cardWater);
        Log.d(TAG, "onCreate: cardWater = " + (cardWater != null ? "found" : "null"));
        cardCalories = findViewById(R.id.cardCalories);
        Log.d(TAG, "onCreate: cardCalories = " + (cardCalories != null ? "found" : "null"));


        welcomeTextView.setText("Hello, " + loggedInUsername + "!");

        // Set OnClickListeners for cards (will lead to new activities later)
        if (cardSteps != null) cardSteps.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, StepsActivity.class);
            intent.putExtra("todaySteps", currentStepsToday); // currentStepsToday holds the actual steps
            startActivity(intent);
        });
        if (cardWater != null) cardWater.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, WaterTrackerActivity.class);
            startActivity(intent);
        });
        if (cardCalories != null) cardCalories.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, CaloriesTrackerActivity.class);
            startActivity(intent);
        });

        checkAndRequestPermissions();
        // Update all dashboard cards on creation
        updateDashboardCards();

        skinScan = findViewById(R.id.itemSkinScan);
        skinScan.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, SkinDiseaseActivity.class);
            startActivity(intent);
        });

        breastScan = findViewById(R.id.itemBreastScan);
        breastScan.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, BreastCancerActivity.class);
            startActivity(intent);
        });

        diabetesPrediction = findViewById(R.id.itemDiabetesPrediction);
        diabetesPrediction.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, DiabetesPredictionActivity.class);
            startActivity(intent);
        });

        therapy = findViewById(R.id.itemChat);
        therapy.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, ChatActivity.class);
            startActivity(intent);
        });

        itemDiet = findViewById(R.id.itemFood);
        itemDiet.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, FoodRecommendationsActivity.class);
            intent.putExtra("USERNAME", loggedInUsername);
            startActivity(intent);
        });

        itemHeart = findViewById(R.id.itemHeart);
        itemHeart.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, HeartDiseasePredictionActivity.class);
            startActivity(intent);
        });

        itemProfile = findViewById(R.id.itemProfile);
        itemProfile.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, ProfileActivity.class);
            intent.putExtra("USERNAME", loggedInUsername);
            startActivity(intent);
        });

        itemLogout = findViewById(R.id.itemLogout);
        itemLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(DashboardActivity.this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        // Clear session
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.clear();
                        editor.apply();

                        // Go back to LoginActivity
                        Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("No", (dialog, which) -> {
                        dialog.dismiss();
                    })
                    .show();
        });

    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called.");
        // Always update dashboard data on resume to reflect potential external changes or new day
        updateDashboardCards();
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause called.");
        // No need to unregister sensor listener here as it's handled by the service
    }

    private void checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // Android 10 and above for ACTIVITY_RECOGNITION
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACTIVITY_RECOGNITION},
                        PERMISSION_REQUEST_ACTIVITY_RECOGNITION);
                Log.d(TAG, "Requesting ACTIVITY_RECOGNITION permission.");
                return; // Stop here, wait for result
            }
        }

        // If ACTIVITY_RECOGNITION is granted or not needed (API < Q), proceed to notification permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13 (API 33) and above for POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_CODE_NOTIFICATION_PERMISSION);
                Log.d(TAG, "Requesting POST_NOTIFICATIONS permission.");
                return; // Stop here, wait for result
            }
        }

        // If all necessary permissions are granted, start the service
        startStepCounterService();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_ACTIVITY_RECOGNITION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Activity Recognition permission granted!", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "ACTIVITY_RECOGNITION permission granted. Checking next permission.");

                checkAndRequestPermissions(); // Call again to check next permission or start service
            } else {
                Toast.makeText(this, "Permission denied. Step counter may not work.", Toast.LENGTH_LONG).show();
                Log.w(TAG, "ACTIVITY_RECOGNITION permission denied.");
                if (textStepsProgress != null) textStepsProgress.setText("Perm. Denied");

                checkAndRequestPermissions();
            }
        } else if (requestCode == REQUEST_CODE_NOTIFICATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notification permission granted!", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "POST_NOTIFICATIONS permission granted. Starting service.");
                startStepCounterService();
            } else {
                Toast.makeText(this, "Notification permission denied. You may not receive step goal notifications.", Toast.LENGTH_LONG).show();
                Log.w(TAG, "POST_NOTIFICATIONS permission denied.");
                startStepCounterService(); // Start service even if notification permission is denied
            }
        }
    }

    /**
     * Starts the StepCounterService as a foreground service.
     */
    private void startStepCounterService() {
        Intent serviceIntent = new Intent(this, StepCounterService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, serviceIntent);
        } else {
            startService(serviceIntent);
        }
        Log.d(TAG, "StepCounterService started.");
    }

    // This method will be called to refresh all card data
    private void updateDashboardCards() {
        Log.d(TAG, "updateDashboardCards: called.");
        if (loggedInUsername == null) {
            Log.w(TAG, "updateDashboardCards: loggedInUsername is null, returning early.");
            return;
        }

        // Get current daily data
        int steps = dbHelper.getStepsForToday(loggedInUsername);
        int water = dbHelper.getWaterForToday(loggedInUsername);
        double calories = dbHelper.getCaloriesForToday(loggedInUsername);


        int targetSteps = 10000;
        int targetWater = 2000;
        double targetCalories = 2000;

        Log.d(TAG, String.format(Locale.getDefault(), "updateDashboardCards: Fetched targets - Steps: %d, Water: %d, Calories: %.1f", targetSteps, targetWater, targetCalories));


        // Update UI Text
        if (textStepsProgress != null) {
            textStepsProgress.setText(String.format(Locale.getDefault(), "%d / %d steps", steps, targetSteps));
            Log.d(TAG, "Updated textStepsProgress to: " + textStepsProgress.getText());
        } else {
            Log.e(TAG, "textStepsProgress is null, cannot set text.");
        }
        if (textWaterProgress != null) {
            textWaterProgress.setText(String.format(Locale.getDefault(), "%d / %d ml", water, targetWater));
            Log.d(TAG, "Updated textWaterProgress to: " + textWaterProgress.getText());
        } else {
            Log.e(TAG, "textWaterProgress is null, cannot set text.");
        }
        if (textCaloriesProgress != null) {
            textCaloriesProgress.setText(String.format(Locale.getDefault(), "%.1f / %.1f kcal", calories, targetCalories));
            Log.d(TAG, "Updated textCaloriesProgress to: " + textCaloriesProgress.getText());
        } else {
            Log.e(TAG, "textCaloriesProgress is null, cannot set text.");
        }


        // Update Circular Progress Bars
        if (circularProgressBarSteps != null) {
            circularProgressBarSteps.setMax(targetSteps);
            circularProgressBarSteps.setProgress(steps);
            Log.d(TAG, "Updated circularProgressBarSteps: progress=" + steps + ", max=" + targetSteps);
        } else {
            Log.e(TAG, "circularProgressBarSteps is null, cannot update progress.");
        }
        if (circularProgressBarWater != null) {
            circularProgressBarWater.setMax(targetWater);
            circularProgressBarWater.setProgress(water);
            Log.d(TAG, "Updated circularProgressBarWater: progress=" + water + ", max=" + targetWater);
        } else {
            Log.e(TAG, "circularProgressBarWater is null, cannot update progress.");
        }
        if (circularProgressBarCalories != null) {
            circularProgressBarCalories.setMax((int) targetCalories); // Cast targetCalories to int for max
            circularProgressBarCalories.setProgress((int) calories); // Cast calories to int for progress
            Log.d(TAG, "Updated circularProgressBarCalories: progress=" + (int)calories + ", max=" + (int)targetCalories);
        } else {
            Log.e(TAG, "circularProgressBarCalories is null, cannot update progress.");
        }
    }
}
