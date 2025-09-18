package com.health;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

// Removed: import com.example.stepcounterapp.databinding.ActivityMainBinding; // No longer needed for findViewById

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    // Removed: private ActivityMainBinding binding; // No longer needed for View Binding

    private TextView stepCountTextView;
    private Button resetButton;
    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private boolean isSensorPresent;

    private int currentSteps = 0; // Steps displayed to the user, starts from 0
    private int previousTotalSteps = 0; // Total steps from sensor when app started or reset
    private boolean isFirstSensorReading = true; // Flag to handle the initial sensor reading

    private static final int PERMISSION_REQUEST_ACTIVITY_RECOGNITION = 1;
    private static final String TAG = "StepCounterApp";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set the content view using the layout XML
        setContentView(R.layout.activity_main); // Changed to use R.layout.activity_main directly

        // Get references to UI elements using findViewById()
        stepCountTextView = findViewById(R.id.stepCountTextView);
        resetButton = findViewById(R.id.resetButton);

        // Initialize SensorManager
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        // Check if the step counter sensor is available on the device
        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if (stepCounterSensor == null) {
                // Sensor not available
                isSensorPresent = false;
                Toast.makeText(this, "Step Counter Sensor Not Available!", Toast.LENGTH_LONG).show();
                Log.e(TAG, "Step Counter Sensor Not Available!");
                stepCountTextView.setText("N/A"); // Indicate sensor not available
            } else {
                // Sensor is available
                isSensorPresent = true;
                Log.d(TAG, "Step Counter Sensor Available.");
            }
        } else {
            // SensorManager not available (unlikely)
            isSensorPresent = false;
            Toast.makeText(this, "Sensor Service Not Available!", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Sensor Service Not Available!");
            stepCountTextView.setText("N/A");
        }

        // Set up reset button click listener
        resetButton.setOnClickListener(v -> resetSteps());

        // Initial display of 0 steps
        updateStepCountDisplay();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called.");

        if (isSensorPresent) {
            // Request ACTIVITY_RECOGNITION permission for Android 10 (API 29) and above
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // Android 10 and above
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                        != PackageManager.PERMISSION_GRANTED) {
                    // Permission not granted, request it
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.ACTIVITY_RECOGNITION},
                            PERMISSION_REQUEST_ACTIVITY_RECOGNITION);
                    Log.d(TAG, "Requesting ACTIVITY_RECOGNITION permission.");
                } else {
                    // Permission already granted, register sensor listener
                    registerStepCounterSensor();
                }
            } else {
                // For Android versions below 10, ACTIVITY_RECOGNITION is not needed,
                // or step counter works without explicit runtime permission.
                registerStepCounterSensor();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause called.");
        // Unregister the sensor listener to stop counting when the app is not in foreground
        if (sensorManager != null && isSensorPresent) {
            sensorManager.unregisterListener(this);
            Log.d(TAG, "Sensor listener unregistered.");
        }
    }

    // Handles the result of the permission request
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_ACTIVITY_RECOGNITION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, register sensor listener
                Toast.makeText(this, "Activity Recognition permission granted!", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "ACTIVITY_RECOGNITION permission granted.");
                registerStepCounterSensor();
            } else {
                // Permission denied
                Toast.makeText(this, "Permission denied. Step counter may not work.", Toast.LENGTH_LONG).show();
                Log.w(TAG, "ACTIVITY_RECOGNITION permission denied.");
                stepCountTextView.setText("Perm. Denied"); // Indicate permission denied
            }
        }
    }

    // Registers the step counter sensor listener
    private void registerStepCounterSensor() {
        if (isSensorPresent && sensorManager != null) {
            // Register the listener with the sensor and a normal delay
            sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL);
            isFirstSensorReading = true; // Reset flag for new session
            Log.d(TAG, "Sensor listener registered.");
        }
    }

    // Callback when sensor values change
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            // The step counter sensor returns the total number of steps since the last reboot.
            // To get steps from 0 for this session, we need to subtract the initial total.
            float totalStepsFromSensor = event.values[0];

            if (isFirstSensorReading) {
                // On the very first reading, store the total steps as our baseline
                previousTotalSteps = (int) totalStepsFromSensor;
                isFirstSensorReading = false;
                Log.d(TAG, "First sensor reading. Previous total steps set to: " + previousTotalSteps);
            }

            // Calculate current steps relative to our starting point (0 or last reset)
            currentSteps = (int) (totalStepsFromSensor - previousTotalSteps);
            updateStepCountDisplay();
            Log.d(TAG, "Sensor update: Total steps from sensor: " + totalStepsFromSensor + ", Current steps: " + currentSteps);
        }
    }

    // Callback when sensor accuracy changes (not typically used for step counter)
    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used for this application, but required by SensorEventListener interface
        Log.d(TAG, "Sensor accuracy changed for " + sensor.getName() + ": " + accuracy);
    }

    // Resets the step count to 0
    private void resetSteps() {
        // When resetting, we need to capture the current total steps from the sensor
        // so that our 'currentSteps' calculation starts from 0 again.
        // We temporarily unregister and re-register to get a fresh 'first reading'.
        if (sensorManager != null && isSensorPresent) {
            sensorManager.unregisterListener(this); // Unregister
            isFirstSensorReading = true; // Set flag to capture new baseline
            sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL); // Re-register
            Log.d(TAG, "Steps reset. Re-registering sensor to get new baseline.");
        }

        currentSteps = 0; // Reset the displayed count
        updateStepCountDisplay();
        Toast.makeText(this, "Step count reset!", Toast.LENGTH_SHORT).show();
    }

    // Updates the TextView with the current step count
    private void updateStepCountDisplay() {
        stepCountTextView.setText(String.valueOf(currentSteps));
    }
}
