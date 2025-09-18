package com.health;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout; // Need to import FrameLayout
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;

import org.json.JSONObject;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class BreastCancerActivity extends AppCompatActivity {

    private static final int REQ_CAMERA = 101;
    private static final int REQ_GALLERY = 102;
    private static final int PERM_REQ = 200;

    private static final int COLOR_MALIGNANT = 0xFFD32F2F; // Red
    private static final int COLOR_BENIGN = 0xFFF57C00;    // Orange
    private static final int COLOR_NORMAL = 0xFF388E3C;    // Green

    private ImageView imagePreview, infoIcon;
    private FrameLayout imageOverlay; // Make sure to have this variable
    private Button btnSend;
    private ProgressBar progressBar;
    private CardView resultCard;
    private TextView tvPrediction, tvConfidence, tvRecommendation;
    private View statusIndicator;

    private Uri imageUri;
    private String pendingAction = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_breast_cancer);

        imagePreview = findViewById(R.id.imagePreview);
        imageOverlay = findViewById(R.id.imageOverlay);
        infoIcon = findViewById(R.id.infoIcon);
        btnSend = findViewById(R.id.btnSend);
        progressBar = findViewById(R.id.progressBar);
        resultCard = findViewById(R.id.resultCard);
        tvPrediction = findViewById(R.id.tvPrediction);
        tvConfidence = findViewById(R.id.tvConfidence);
        tvRecommendation = findViewById(R.id.tvRecommendation);
        statusIndicator = findViewById(R.id.statusIndicator);

        // Make sure the overlay is visible on start
        imageOverlay.setVisibility(View.VISIBLE);
        resultCard.setVisibility(View.GONE);
        progressBar.setVisibility(View.GONE);

        imagePreview.setOnClickListener(v -> showImageOptions());
        // Also allow clicking the overlay itself to select an image
        imageOverlay.setOnClickListener(v -> showImageOptions());
        btnSend.setOnClickListener(v -> {
            if (imageUri != null) {
                sendImageToServer(imageUri);
            } else {
                Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show();
            }
        });

        infoIcon.setOnClickListener(v -> showInfoDialog());
    }

    private void showImageOptions() {
        String[] options = {"Camera", "Gallery", "Cancel"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Image")
                .setItems(options, (dialog, which) -> {
                    if (options[which].equals("Camera")) {
                        if (checkPermissions("camera")) openCamera();
                    } else if (options[which].equals("Gallery")) {
                        if (checkPermissions("gallery")) openGallery();
                    } else {
                        dialog.dismiss();
                    }
                });
        builder.show();
    }


    private boolean checkPermissions(String action) {
        pendingAction = action;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this,
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ?
                                    Manifest.permission.READ_MEDIA_IMAGES :
                                    Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.CAMERA,
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ?
                                Manifest.permission.READ_MEDIA_IMAGES :
                                Manifest.permission.READ_EXTERNAL_STORAGE
                }, PERM_REQ);
                return false;
            }
        }
        return true;
    }


    private void openCamera() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, "New Picture");
        values.put(MediaStore.Images.Media.DESCRIPTION, "From Camera");
        imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        startActivityForResult(intent, REQ_CAMERA);
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQ_GALLERY);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERM_REQ) {
            boolean allGranted = true;
            for (int res : grantResults) {
                if (res != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                if ("camera".equals(pendingAction)) {
                    openCamera();
                } else if ("gallery".equals(pendingAction)) {
                    openGallery();
                }
            } else {
                Toast.makeText(this, "Permissions are required to proceed", Toast.LENGTH_SHORT).show();
            }
            pendingAction = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == REQ_CAMERA || requestCode == REQ_GALLERY) {
                if (requestCode == REQ_GALLERY && data != null) {
                    imageUri = data.getData();
                }
                Glide.with(this).load(imageUri).centerCrop().into(imagePreview);
                // The fix: Hide the overlay after the image is loaded
                imageOverlay.setVisibility(View.GONE);
            }
        }
    }

    private void sendImageToServer(Uri imageUri) {
        progressBar.setVisibility(View.VISIBLE);
        resultCard.setVisibility(View.GONE);
        // It's good practice to hide the overlay here as well
        imageOverlay.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                // Convert image to file
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                File file = new File(getCacheDir(), "upload.jpg");
                FileOutputStream fos = new FileOutputStream(file);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.close();

                // Prepare HTTP request
                String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
                URL url = new URL(Session.url+"predict_ultrasound");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setDoOutput(true);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                DataOutputStream dos = new DataOutputStream(conn.getOutputStream());
                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"\r\n");
                dos.writeBytes("Content-Type: image/jpeg\r\n\r\n");

                InputStream is = getContentResolver().openInputStream(Uri.fromFile(file));
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    dos.write(buffer, 0, bytesRead);
                }
                is.close();
                dos.writeBytes("\r\n--" + boundary + "--\r\n");
                dos.flush();
                dos.close();

                int responseCode = conn.getResponseCode();
                if (responseCode == 200) {
                    InputStream respStream = conn.getInputStream();
                    StringBuilder sb = new StringBuilder();
                    int ch;
                    while ((ch = respStream.read()) != -1) sb.append((char) ch);
                    respStream.close();

                    JSONObject json = new JSONObject(sb.toString());
                    String predictedClass = json.getString("predicted_class");
                    JSONObject confidence = json.getJSONObject("confidence");
                    double confidenceValue = confidence.getDouble(predictedClass);

                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        resultCard.setVisibility(View.VISIBLE);

                        int statusColor;
                        String rec = "";
                        if (predictedClass.equalsIgnoreCase("malignant")) {
                            statusColor = COLOR_MALIGNANT;
                            rec = "The analysis indicates a high probability of a **malignant** finding, which suggests the presence of cancerous cells. It is crucial to seek immediate medical attention for further evaluation.\n\n" +
                                    "• Consult an oncologist immediately.\n" +
                                    "• Schedule a biopsy for confirmation.\n" +
                                    "• Avoid delay in follow-up tests.\n" +
                                    "• Maintain a support network.";
                        } else if (predictedClass.equalsIgnoreCase("benign")) {
                            statusColor = COLOR_BENIGN;
                            rec = "The analysis suggests a **benign** finding, which indicates a non-cancerous growth. While this is a positive result, regular monitoring is still recommended.\n\n" +
                                    "• Regular checkups every 6–12 months.\n" +
                                    "• Maintain a healthy diet.\n" +
                                    "• Report any new changes immediately.";
                        } else {
                            statusColor = COLOR_NORMAL;
                            rec = "The analysis did not detect any abnormalities, suggesting a **normal** finding. This is a reassuring result, but maintaining a healthy lifestyle and regular checkups is key.\n\n" +
                                    "• Continue monthly self-examinations.\n" +
                                    "• Maintain regular annual screenings.\n" +
                                    "• Stay physically active.";
                        }

                        GradientDrawable indicatorDrawable = (GradientDrawable) statusIndicator.getBackground();
                        if (indicatorDrawable != null) {
                            indicatorDrawable.setColor(statusColor);
                        }
                        tvPrediction.setText("" + predictedClass.toUpperCase());
                        tvRecommendation.setText(rec);
                        tvConfidence.setText(String.format("%.2f%% Confidence", confidenceValue * 100));
                    });

                } else {
                    runOnUiThread(() -> Toast.makeText(this, "Server error: " + responseCode, Toast.LENGTH_SHORT).show());
                }

            } catch (Exception e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
                Log.e("UPLOAD_ERROR", e.getMessage(), e);
            }
        }).start();
    }

    private void showInfoDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.breast_cancer_info, null);
        Button gotItButton = view.findViewById(R.id.btnGotIt);
        AlertDialog dialog = builder.setView(view).create();
        gotItButton.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}