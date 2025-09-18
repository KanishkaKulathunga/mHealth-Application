package com.health;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButtonToggleGroup;

public class SignupActivity extends AppCompatActivity {

    private EditText editTextUsername, editTextPassword, editTextHeight, editTextWeight;
    private Button buttonSignUp;
    private MaterialButtonToggleGroup toggleGroupGender;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        dbHelper = new DatabaseHelper(this);

        editTextUsername = findViewById(R.id.editTextUsernameSignup);
        editTextPassword = findViewById(R.id.editTextPasswordSignup);
        editTextHeight = findViewById(R.id.editTextHeight);
        editTextWeight = findViewById(R.id.editTextWeight);
        buttonSignUp = findViewById(R.id.buttonSignUp);
        toggleGroupGender = findViewById(R.id.toggleGroupGender);

        buttonSignUp.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {
        String username = editTextUsername.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();
        String heightStr = editTextHeight.getText().toString().trim();
        String weightStr = editTextWeight.getText().toString().trim();

        // Get the selected gender
        String gender = "";
        int checkedId = toggleGroupGender.getCheckedButtonId();
        if (checkedId == R.id.buttonMale) {
            gender = "Male";
        } else if (checkedId == R.id.buttonFemale) {
            gender = "Female";
        }

        if (username.isEmpty() || password.isEmpty() || heightStr.isEmpty() || weightStr.isEmpty() || gender.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Basic validation for password length
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show();
            return;
        }

        double height, weight;
        try {
            height = Double.parseDouble(heightStr);
            weight = Double.parseDouble(weightStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Height and Weight must be valid numbers", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dbHelper.checkUsernameExists(username)) {
            Toast.makeText(this, "Username already exists. Please choose another.", Toast.LENGTH_LONG).show();
            return;
        }

        // Pass the new gender to the addUser method
        if (dbHelper.addUser(username, password, height, weight, gender)) {
            Toast.makeText(this, "Account created successfully!", Toast.LENGTH_LONG).show();
            finish(); // Go back to Login screen
        } else {
            Toast.makeText(this, "Error creating account. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }
}