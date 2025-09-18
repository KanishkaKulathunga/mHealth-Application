package com.health;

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

public class DiabetesPredictionActivity extends AppCompatActivity {

    private static final String TAG = "DiabetesPredActivity";
    private static final String FLASK_SERVER_URL = Session.url+"predict_diabetes";

    // UI elements
    private NestedScrollView nestedScrollView;
    private EditText editTextAge;
    private RadioGroup radioGroupGender;
    private RadioButton radioFemale, radioMale;
    private SwitchMaterial switchFrequentUrination, switchExcessiveThirst, switchSuddenWeightLoss,
            switchWeakness, switchExcessiveHunger, switchGenitalThrush, switchBlurredVision,
            switchItching, switchIrritability, switchDelayedHealing, switchPartialParalysis,
            switchMuscleStiffness, switchHairLoss, switchObesity;
    private Button buttonPredict;
    private ProgressBar progressBarLoading;
    private LinearLayout layoutResults;
    private TextView textViewPredictedClass, textViewRecommendations;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diabetes_prediction);

        initializeViews();

        // Set up the click listener for the prediction button
        buttonPredict.setOnClickListener(v -> predictDiabetesRisk());
    }

    private void initializeViews() {
        // Find the NestedScrollView
        nestedScrollView = findViewById(R.id.nestedScrollView);

        // User Data
        editTextAge = findViewById(R.id.editTextAge);
        radioGroupGender = findViewById(R.id.radioGroupGender);
        radioFemale = findViewById(R.id.radioFemale);
        radioMale = findViewById(R.id.radioMale);

        // Risk Factors with simplified names
        switchFrequentUrination = findViewById(R.id.switchFrequentUrination);
        switchExcessiveThirst = findViewById(R.id.switchExcessiveThirst);
        switchSuddenWeightLoss = findViewById(R.id.switchSuddenWeightLoss);
        switchWeakness = findViewById(R.id.switchWeakness);
        switchExcessiveHunger = findViewById(R.id.switchExcessiveHunger);
        switchGenitalThrush = findViewById(R.id.switchGenitalThrush);
        switchBlurredVision = findViewById(R.id.switchBlurredVision);
        switchItching = findViewById(R.id.switchItching);
        switchIrritability = findViewById(R.id.switchIrritability);
        switchDelayedHealing = findViewById(R.id.switchDelayedHealing);
        switchPartialParalysis = findViewById(R.id.switchPartialParalysis);
        switchMuscleStiffness = findViewById(R.id.switchMuscleStiffness);
        switchHairLoss = findViewById(R.id.switchHairLoss);
        switchObesity = findViewById(R.id.switchObesity);

        // Action and Results
        buttonPredict = findViewById(R.id.buttonPredict);
        progressBarLoading = findViewById(R.id.progressBarLoading);
        layoutResults = findViewById(R.id.layoutResults);
        textViewPredictedClass = findViewById(R.id.textViewPredictedClass);
        textViewRecommendations = findViewById(R.id.textViewRecommendations);
    }

    private void predictDiabetesRisk() {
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
                Log.e(TAG, "Error predicting diabetes risk", e);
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
        requestBody.put("Polyuria", switchFrequentUrination.isChecked() ? 1 : 0);
        requestBody.put("Polydipsia", switchExcessiveThirst.isChecked() ? 1 : 0);
        requestBody.put("sudden weight loss", switchSuddenWeightLoss.isChecked() ? 1 : 0);
        requestBody.put("weakness", switchWeakness.isChecked() ? 1 : 0);
        requestBody.put("Polyphagia", switchExcessiveHunger.isChecked() ? 1 : 0);
        requestBody.put("Genital thrush", switchGenitalThrush.isChecked() ? 1 : 0);
        requestBody.put("visual blurring", switchBlurredVision.isChecked() ? 1 : 0);
        requestBody.put("Itching", switchItching.isChecked() ? 1 : 0);
        requestBody.put("Irritability", switchIrritability.isChecked() ? 1 : 0);
        requestBody.put("delayed healing", switchDelayedHealing.isChecked() ? 1 : 0);
        requestBody.put("partial paresis", switchPartialParalysis.isChecked() ? 1 : 0);
        requestBody.put("muscle stiffness", switchMuscleStiffness.isChecked() ? 1 : 0);
        requestBody.put("Alopecia", switchHairLoss.isChecked() ? 1 : 0);
        requestBody.put("Obesity", switchObesity.isChecked() ? 1 : 0);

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

            // Set text color based on the predicted risk
            if ("Positive".equals(predictedClass)) {
                textViewPredictedClass.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
            } else {
                textViewPredictedClass.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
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
        if ("Positive".equals(predictedClass)) {
            recommendations = "Your profile indicates a higher risk of diabetes. We strongly recommend consulting a healthcare professional for a complete assessment. Maintaining a healthy diet, exercising regularly, and managing weight are crucial. Your healthcare provider can help you create a personalized plan.";
        } else {
            recommendations = "Your profile indicates a lower risk of diabetes. To maintain good health, continue with a balanced diet and regular physical activity. Regular check-ups are still important for long-term wellness.";
        }
        textViewRecommendations.setText(recommendations);
    }
}
