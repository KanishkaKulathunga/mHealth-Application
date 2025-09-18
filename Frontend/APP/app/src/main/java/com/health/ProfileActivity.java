package com.health;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class ProfileActivity extends AppCompatActivity {

    private TextView textViewUsername;
    private EditText editTextHeight, editTextWeight;
    private MaterialButtonToggleGroup toggleGroupGender;
    private SwitchMaterial switchDiabetes, switchHypertension, switchCeliac, switchCkd, switchHeartDisease, switchIbs, switchHypercholesterolemia;
    private SwitchMaterial switchPeanut, switchTreeNut, switchMilk, switchShellfish, switchWheat, switchSoy;
    private MaterialButton buttonSaveProfile;

    private DatabaseHelper dbHelper;
    private String currentUsername; // Assuming you pass the username to this activity

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        dbHelper = new DatabaseHelper(this);

        // Assuming the username is passed via an Intent from the login or main activity
        currentUsername = getIntent().getStringExtra("USERNAME");
        if (currentUsername == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        loadUserProfile();

        buttonSaveProfile.setOnClickListener(v -> saveProfileChanges());
    }

    private void initializeViews() {
        textViewUsername = findViewById(R.id.textViewUsername);
        editTextHeight = findViewById(R.id.editTextHeight);
        editTextWeight = findViewById(R.id.editTextWeight);
        toggleGroupGender = findViewById(R.id.toggleGroupGender);
        switchDiabetes = findViewById(R.id.switchDiabetes);
        switchHypertension = findViewById(R.id.switchHypertension);
        switchCeliac = findViewById(R.id.switchCeliac);
        switchCkd = findViewById(R.id.switchCkd);
        switchHeartDisease = findViewById(R.id.switchHeartDisease);
        switchIbs = findViewById(R.id.switchIbs);
        switchHypercholesterolemia = findViewById(R.id.switchHypercholesterolemia);
        switchPeanut = findViewById(R.id.switchPeanut);
        switchTreeNut = findViewById(R.id.switchTreeNut);
        switchMilk = findViewById(R.id.switchMilk);
        switchShellfish = findViewById(R.id.switchShellfish);
        switchWheat = findViewById(R.id.switchWheat);
        switchSoy = findViewById(R.id.switchSoy);
        buttonSaveProfile = findViewById(R.id.buttonSaveProfile);
    }

    private void loadUserProfile() {
        UserProfile profile = dbHelper.getProfile(currentUsername);
        if (profile != null) {
            textViewUsername.setText("Username: " + profile.username);
            editTextHeight.setText(String.valueOf(profile.height));
            editTextWeight.setText(String.valueOf(profile.weight));

            if ("Male".equals(profile.gender)) {
                toggleGroupGender.check(R.id.buttonMale);
            } else if ("Female".equals(profile.gender)) {
                toggleGroupGender.check(R.id.buttonFemale);
            }

            switchDiabetes.setChecked(profile.diabetes);
            switchHypertension.setChecked(profile.hypertension);
            switchCeliac.setChecked(profile.celiac);
            switchCkd.setChecked(profile.ckd);
            switchHeartDisease.setChecked(profile.heartDisease);
            switchIbs.setChecked(profile.ibs);
            switchHypercholesterolemia.setChecked(profile.hypercholesterolemia);
            switchPeanut.setChecked(profile.peanutAllergy);
            switchTreeNut.setChecked(profile.treeNutAllergy);
            switchMilk.setChecked(profile.milkAllergy);
            switchShellfish.setChecked(profile.shellfishAllergy);
            switchWheat.setChecked(profile.wheatAllergy);
            switchSoy.setChecked(profile.soyAllergy);
        } else {
            Toast.makeText(this, "Could not load user profile.", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void saveProfileChanges() {
        UserProfile profile = new UserProfile();
        profile.username = currentUsername;

        try {
            profile.height = Double.parseDouble(editTextHeight.getText().toString());
            profile.weight = Double.parseDouble(editTextWeight.getText().toString());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numbers for height and weight.", Toast.LENGTH_SHORT).show();
            return;
        }

        int checkedId = toggleGroupGender.getCheckedButtonId();
        if (checkedId == R.id.buttonMale) {
            profile.gender = "Male";
        } else if (checkedId == R.id.buttonFemale) {
            profile.gender = "Female";
        }

        profile.diabetes = switchDiabetes.isChecked();
        profile.hypertension = switchHypertension.isChecked();
        profile.celiac = switchCeliac.isChecked();
        profile.ckd = switchCkd.isChecked();
        profile.heartDisease = switchHeartDisease.isChecked();
        profile.ibs = switchIbs.isChecked();
        profile.hypercholesterolemia = switchHypercholesterolemia.isChecked();
        profile.peanutAllergy = switchPeanut.isChecked();
        profile.treeNutAllergy = switchTreeNut.isChecked();
        profile.milkAllergy = switchMilk.isChecked();
        profile.shellfishAllergy = switchShellfish.isChecked();
        profile.wheatAllergy = switchWheat.isChecked();
        profile.soyAllergy = switchSoy.isChecked();

        // Password is not updated on this screen, so we need to fetch it from the database first
        // Or you could add a new field to update it. For now, let's assume it doesn't change.
        UserProfile existingProfile = dbHelper.getProfile(currentUsername);
        if(existingProfile != null) {
            profile.password = existingProfile.password;
        } else {
            Toast.makeText(this, "Error saving profile: user not found.", Toast.LENGTH_SHORT).show();
            return;
        }


        if (dbHelper.updateProfile(profile)) {
            Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Failed to update profile.", Toast.LENGTH_SHORT).show();
        }
    }
}