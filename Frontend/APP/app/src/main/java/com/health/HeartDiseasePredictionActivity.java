package com.health;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HeartDiseasePredictionActivity extends AppCompatActivity {

    private static final String TAG = "HeartPredActivity";
    private static final String FLASK_SERVER_URL = Session.url+"predict_heart_disease";

    // UI elements
    private NestedScrollView nestedScrollView;
    private EditText editTextAge;
    private RadioGroup radioGroupGender;
    private RadioButton radioFemale, radioMale;
    private SwitchMaterial switchHighBP, switchHighCholesterol, switchDiabetes, switchSmoking,
            switchObesity, switchSedentary, switchFamilyHistory, switchChronicStress;
    private Button buttonPredict;
    private ProgressBar progressBarLoading;
    private LinearLayout layoutResults;
    private TextView textViewPredictedClass, textViewRecommendations;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heart_disease_prediction);

        initializeViews();

        // Set up the click listener for the prediction button
        buttonPredict.setOnClickListener(v -> predictHeartDiseaseRisk());
    }

    private void initializeViews() {
        // Find the NestedScrollView
        nestedScrollView = findViewById(R.id.nestedScrollView);

        // User Data
        editTextAge = findViewById(R.id.editTextAge);
        radioGroupGender = findViewById(R.id.radioGroupGender);
        radioFemale = findViewById(R.id.radioFemale);
        radioMale = findViewById(R.id.radioMale);

        // Risk Factors
        switchHighBP = findViewById(R.id.switchHighBP);
        switchHighCholesterol = findViewById(R.id.switchHighCholesterol);
        switchDiabetes = findViewById(R.id.switchDiabetes);
        switchSmoking = findViewById(R.id.switchSmoking);
        switchObesity = findViewById(R.id.switchObesity);
        switchSedentary = findViewById(R.id.switchSedentary);
        switchFamilyHistory = findViewById(R.id.switchFamilyHistory);
        switchChronicStress = findViewById(R.id.switchChronicStress);

        // Action and Results
        buttonPredict = findViewById(R.id.buttonPredict);
        progressBarLoading = findViewById(R.id.progressBarLoading);
        layoutResults = findViewById(R.id.layoutResults);
        textViewPredictedClass = findViewById(R.id.textViewPredictedClass);
        textViewRecommendations = findViewById(R.id.textViewRecommendations);
    }

    private void predictHeartDiseaseRisk() {
        // Validate user input first
        if (editTextAge.getText().toString().isEmpty()) {
            Toast.makeText(this, "Please enter your age.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading indicator, hide results, and disable button
        progressBarLoading.setVisibility(View.VISIBLE);
        layoutResults.setVisibility(View.GONE);
        buttonPredict.setEnabled(false);

        // Execute network request on a separate thread
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                JSONObject requestBody = buildRequestBody();
                String responseJson = makePostRequest(requestBody.toString());

                runOnUiThread(() -> {
                    // Re-enable button and hide loading spinner
                    buttonPredict.setEnabled(true);
                    progressBarLoading.setVisibility(View.GONE);
                    parseAndDisplayResult(responseJson);

                    // Scroll to the bottom of the NestedScrollView to show the results
                    nestedScrollView.post(() -> nestedScrollView.fullScroll(View.FOCUS_DOWN));
                });

            } catch (Exception e) {
                Log.e(TAG, "Error predicting heart disease risk", e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error fetching prediction. Check server URL.", Toast.LENGTH_SHORT).show();
                    buttonPredict.setEnabled(true);
                    progressBarLoading.setVisibility(View.GONE);
                });
            }
        });
    }

    private JSONObject buildRequestBody() throws JSONException {
        JSONObject requestBody = new JSONObject();

        // User Data
        int age = Integer.parseInt(editTextAge.getText().toString());
        int gender = radioFemale.isChecked() ? 0 : 1; // 0 for Female, 1 for Male

        requestBody.put("Age", age);
        requestBody.put("Gender", gender);

        // Risk Factors (Switches)
        requestBody.put("High_BP", switchHighBP.isChecked() ? 1 : 0);
        requestBody.put("High_Cholesterol", switchHighCholesterol.isChecked() ? 1 : 0);
        requestBody.put("Diabetes", switchDiabetes.isChecked() ? 1 : 0);
        requestBody.put("Smoking", switchSmoking.isChecked() ? 1 : 0);
        requestBody.put("Obesity", switchObesity.isChecked() ? 1 : 0);
        requestBody.put("Sedentary_Lifestyle", switchSedentary.isChecked() ? 1 : 0);
        requestBody.put("Family_History", switchFamilyHistory.isChecked() ? 1 : 0);
        requestBody.put("Chronic_Stress", switchChronicStress.isChecked() ? 1 : 0);

        return requestBody;
    }

    private String makePostRequest(String jsonBody) throws Exception {
        URL url = new URL(FLASK_SERVER_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; utf-8");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        }
        conn.disconnect();
        return response.toString();
    }

    private void parseAndDisplayResult(String responseJson) {
        if (responseJson == null || responseJson.isEmpty()) {
            Toast.makeText(this, "No response from server.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject(responseJson);
            String predictedClass = jsonObject.getString("predicted_class");

            // Update UI with the results
            textViewPredictedClass.setText("Predicted Risk: " + predictedClass);

            // Set text color based on the predicted risk using standard system colors
            if ("High Risk".equals(predictedClass)) {
                textViewPredictedClass.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
            } else {
                textViewPredictedClass.setTextColor(ContextCompat.getColor(this, R.color.design_default_color_secondary));
            }

            // Display recommendations based on the predicted class
            displayRecommendations(predictedClass);

            // Show the results section
            layoutResults.setVisibility(View.VISIBLE);

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing JSON response", e);
            Toast.makeText(this, "Error parsing server response.", Toast.LENGTH_SHORT).show();
        }
    }

    private void displayRecommendations(String predictedClass) {
        String recommendations;
        if ("High Risk".equals(predictedClass)) {
            recommendations = "Your profile indicates a higher risk of heart disease. We strongly recommend consulting a healthcare professional for a complete assessment. Focus on a healthy diet, regular exercise, and stress management. Your healthcare provider can help you create a personalized plan.";
        } else {
            recommendations = "Your profile indicates a lower risk of heart disease. To maintain good heart health, continue with a balanced diet, stay physically active, and avoid smoking. Regular check-ups are still important for long-term health.";
        }
        textViewRecommendations.setText(recommendations);
    }
}
