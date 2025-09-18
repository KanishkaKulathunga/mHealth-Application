package com.health;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ProgressBar; // Added for loading spinner

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.squareup.picasso.Picasso;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FoodRecommendationsActivity extends AppCompatActivity {

    private static final String TAG = "FoodRecActivity";
    private static final String FLASK_SERVER_URL = Session.url+"food_recommend";

    private DatabaseHelper dbHelper;
    private String currentUsername;
    private Spinner spinnerMealType;
    private SwitchMaterial switchVegan, switchAlcoholic, switchDrink, switchQuickAndEasy, switchThreeIngredient;
    private Button buttonGetRecommendations;
    private RecyclerView recyclerViewFoods;
    private FoodAdapter foodAdapter;
    private LinearLayout layoutFoodItems;
    private TextView textViewNoFood;
    private ProgressBar progressBarLoading;

    // UI elements for the new collapsible section
    private LinearLayout layoutToggleOptions;
    private LinearLayout layoutOptionsContainer;
    private ImageView imageViewToggleArrow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_recommendations);

        dbHelper = new DatabaseHelper(this);
        currentUsername = getIntent().getStringExtra("USERNAME");
        if (currentUsername == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        setupSpinner();
        setupToggleListener();

        buttonGetRecommendations.setOnClickListener(v -> getFoodRecommendations());
    }

    private void initializeViews() {
        spinnerMealType = findViewById(R.id.spinnerMealType);
        switchVegan = findViewById(R.id.switchVegan);
        switchAlcoholic = findViewById(R.id.switchAlcoholic);
        switchDrink = findViewById(R.id.switchDrink);
        switchQuickAndEasy = findViewById(R.id.switchQuickAndEasy);
        switchThreeIngredient = findViewById(R.id.switchThreeIngredient);
        buttonGetRecommendations = findViewById(R.id.buttonGetRecommendations);
        recyclerViewFoods = findViewById(R.id.recyclerViewFoods);
        layoutFoodItems = findViewById(R.id.layoutFoodItems);
        textViewNoFood = findViewById(R.id.textViewNoFood);
        progressBarLoading = findViewById(R.id.progressBarLoading);

        // Initialize new UI elements
        layoutToggleOptions = findViewById(R.id.layoutToggleOptions);
        layoutOptionsContainer = findViewById(R.id.layoutOptionsContainer);
        imageViewToggleArrow = findViewById(R.id.imageViewToggleArrow);

        recyclerViewFoods.setLayoutManager(new LinearLayoutManager(this));
        foodAdapter = new FoodAdapter(new ArrayList<>(), this);
        recyclerViewFoods.setAdapter(foodAdapter);
    }

    private void setupSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.meal_types,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMealType.setAdapter(adapter);
    }

    private void setupToggleListener() {
        layoutToggleOptions.setOnClickListener(v -> {
            if (layoutOptionsContainer.getVisibility() == View.GONE) {
                // Expand the section
                layoutOptionsContainer.setVisibility(View.VISIBLE);
                imageViewToggleArrow.setRotation(180);
            } else {
                // Collapse the section
                layoutOptionsContainer.setVisibility(View.GONE);
                imageViewToggleArrow.setRotation(0);
            }
        });
    }

    private void getFoodRecommendations() {
        // Show loading indicator and disable button
        progressBarLoading.setVisibility(View.VISIBLE);
        buttonGetRecommendations.setEnabled(false);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                UserProfile profile = dbHelper.getProfile(currentUsername);
                if (profile == null) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, "User profile not found.", Toast.LENGTH_SHORT).show();
                        buttonGetRecommendations.setEnabled(true);
                        progressBarLoading.setVisibility(View.GONE);
                    });
                    return;
                }

                JSONObject requestBody = buildRequestBody(profile);
                String responseJson = makePostRequest(requestBody.toString());

                runOnUiThread(() -> {
                    buttonGetRecommendations.setEnabled(true);
                    progressBarLoading.setVisibility(View.GONE);
                    parseAndDisplayFoods(responseJson);
                    collapseOptions();
                });

            } catch (Exception e) {
                Log.e(TAG, "Error getting recommendations", e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error fetching recipes. Check server URL.", Toast.LENGTH_SHORT).show();
                    buttonGetRecommendations.setEnabled(true);
                    progressBarLoading.setVisibility(View.GONE);
                    collapseOptions();
                });
            }
        });
    }

    private JSONObject buildRequestBody(UserProfile profile) throws JSONException {
        JSONObject requestBody = new JSONObject();
        requestBody.put("gender", profile.gender);
        requestBody.put("height", profile.height);
        requestBody.put("weight", profile.weight);

        JSONObject conditions = new JSONObject();
        conditions.put("Diabetes", profile.diabetes);
        conditions.put("Hypertension", profile.hypertension);
        conditions.put("Celiac Disease", profile.celiac);
        conditions.put("Chronic Kidney Disease (CKD)", profile.ckd);
        conditions.put("Heart Disease", profile.heartDisease);
        conditions.put("Irritable Bowel Syndrome (IBS)", profile.ibs);
        conditions.put("hypercholesterolemia", profile.hypercholesterolemia);
        requestBody.put("conditions", conditions);

        JSONObject allergies = new JSONObject();
        allergies.put("Peanut Allergy", profile.peanutAllergy);
        allergies.put("Tree Nut Allergy", profile.treeNutAllergy);
        allergies.put("Milk Allergy", profile.milkAllergy);
        allergies.put("Shellfish Allergy", profile.shellfishAllergy);
        allergies.put("Wheat Allergy", profile.wheatAllergy);
        allergies.put("Soy Allergy", profile.soyAllergy);
        requestBody.put("allergies", allergies);

        requestBody.put("vegan", switchVegan.isChecked());
        requestBody.put("alcoholic", switchAlcoholic.isChecked());
        requestBody.put("drink", switchDrink.isChecked());
        requestBody.put("quick_and_easy", switchQuickAndEasy.isChecked());
        requestBody.put("3_ingredient_recipes", switchThreeIngredient.isChecked());
        requestBody.put("meal", spinnerMealType.getSelectedItem().toString());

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

    private void parseAndDisplayFoods(String responseJson) {
        if (responseJson == null || responseJson.isEmpty()) {
            layoutFoodItems.setVisibility(View.GONE);
            textViewNoFood.setVisibility(View.VISIBLE);
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject(responseJson);
            Gson gson = new Gson();
            Type listType = new TypeToken<ArrayList<FoodItem>>(){}.getType();
            List<FoodItem> foods = gson.fromJson(jsonObject.getJSONArray("food").toString(), listType);
            Log.d("FoodRecommendations", "Number of items received: " + foods.size());

            if (foods != null && !foods.isEmpty()) {
                foodAdapter.updateData(foods);
                layoutFoodItems.setVisibility(View.VISIBLE);
                textViewNoFood.setVisibility(View.GONE);
            } else {
                layoutFoodItems.setVisibility(View.GONE);
                textViewNoFood.setVisibility(View.VISIBLE);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing JSON response", e);
            layoutFoodItems.setVisibility(View.GONE);
            textViewNoFood.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Error parsing server response.", Toast.LENGTH_SHORT).show();
        }
    }

    private void collapseOptions() {
        layoutOptionsContainer.setVisibility(View.GONE);
        imageViewToggleArrow.setRotation(0);
    }
}
