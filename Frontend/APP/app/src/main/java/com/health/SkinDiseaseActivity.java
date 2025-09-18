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
import android.widget.FrameLayout;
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

public class SkinDiseaseActivity extends AppCompatActivity {

    private static final int REQ_CAMERA = 101;
    private static final int REQ_GALLERY = 102;
    private static final int PERM_REQ = 200;

    private static final int COLOR_SEVERE = 0xFFD32F2F; // Red for more severe conditions
    private static final int COLOR_MODERATE = 0xFFF57C00; // Orange for less severe but needing attention
    private static final int COLOR_BENIGN = 0xFF4CAF50; // Green for benign/healthy conditions

    private ImageView imagePreview, infoIcon;
    private FrameLayout imageOverlay;
    private Button btnSend;
    private ProgressBar progressBar;
    private CardView resultCard;
    private TextView tvPrediction, tvRecommendation;
    private View statusIndicator;

    private Uri imageUri;
    private String pendingAction = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_skin_disease);

        imagePreview = findViewById(R.id.imagePreview);
        imageOverlay = findViewById(R.id.imageOverlay);
        infoIcon = findViewById(R.id.infoIcon);
        btnSend = findViewById(R.id.btnSend);
        progressBar = findViewById(R.id.progressBar);
        resultCard = findViewById(R.id.resultCard);
        tvPrediction = findViewById(R.id.tvPrediction);
        tvRecommendation = findViewById(R.id.tvRecommendation);
        statusIndicator = findViewById(R.id.statusIndicator);

        imageOverlay.setVisibility(View.VISIBLE);
        resultCard.setVisibility(View.GONE);
        progressBar.setVisibility(View.GONE);

        imagePreview.setOnClickListener(v -> showImageOptions());
        imageOverlay.setOnClickListener(v -> showImageOptions());

        btnSend.setOnClickListener(v -> {
            if (imageUri != null) {
                sendImageToServer(imageUri);
            } else {
                Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show();
            }
        });

        infoIcon.setOnClickListener(v -> showInfoDialog());

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
    }

    private void showImageOptions() {
        String[] options = {"Camera", "Gallery", "Cancel"};
        new AlertDialog.Builder(this)
                .setTitle("Select Image")
                .setItems(options, (dialog, which) -> {
                    if (options[which].equals("Camera")) {
                        if (checkPermissions("camera")) openCamera();
                    } else if (options[which].equals("Gallery")) {
                        if (checkPermissions("gallery")) openGallery();
                    } else {
                        dialog.dismiss();
                    }
                }).show();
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
                imageOverlay.setVisibility(View.GONE);
            }
        }
    }

    private void sendImageToServer(Uri imageUri) {
        progressBar.setVisibility(View.VISIBLE);
        resultCard.setVisibility(View.GONE);
        imageOverlay.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                File file = new File(getCacheDir(), "upload.jpg");
                FileOutputStream fos = new FileOutputStream(file);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.close();

                String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
                URL url = new URL(Session.url+"predict_skin_disease");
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

                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        resultCard.setVisibility(View.VISIBLE);

                        int statusColor;
                        String recommendationText;
                        String predictionText;

                        switch (predictedClass.toLowerCase()) {
                            case "ak":
                                statusColor = COLOR_MODERATE;
                                predictionText = "Actinic Keratosis";
                                recommendationText = "This finding suggests Actinic Keratosis, a common pre-cancerous condition. It's recommended to consult a dermatologist for a professional diagnosis and treatment. Early intervention is key.";
                                break;
                            case "bcc":
                                statusColor = COLOR_SEVERE;
                                predictionText = "Basal Cell Carcinoma";
                                recommendationText = "This finding suggests Basal Cell Carcinoma, a common form of skin cancer. While typically slow-growing and treatable, it's essential to schedule an appointment with a dermatologist for a biopsy and proper treatment plan.";
                                break;
                            case "bkl":
                                statusColor = COLOR_BENIGN;
                                predictionText = "Benign Keratosis-like";
                                recommendationText = "This finding is consistent with a Benign Keratosis-like lesion, which is usually harmless. However, any new or changing spots should be monitored. Consult a dermatologist if it grows, changes color, or causes discomfort.";
                                break;
                            case "df":
                                statusColor = COLOR_BENIGN;
                                predictionText = "Dermatofibroma";
                                recommendationText = "This finding suggests a Dermatofibroma, a small, benign skin nodule. It's typically harmless, but if it causes irritation or you are concerned about its appearance, a dermatologist can provide a professional opinion and treatment options.";
                                break;
                            case "mel":
                                statusColor = COLOR_SEVERE;
                                predictionText = "Melanoma";
                                recommendationText = "This finding suggests Melanoma, a serious form of skin cancer. Immediate consultation with a dermatologist is critical. Do not delay in seeking professional medical advice for a definitive diagnosis and treatment.";
                                break;
                            case "nv":
                                statusColor = COLOR_BENIGN;
                                predictionText = "Melanocytic Nevus";
                                recommendationText = "This finding is consistent with a Melanocytic Nevus (mole), a common and generally harmless skin growth. Continue to monitor for any changes in size, shape, or color. If you notice any changes, consult a dermatologist.";
                                break;
                            case "scc":
                                statusColor = COLOR_SEVERE;
                                predictionText = "Squamous Cell Carcinoma";
                                recommendationText = "This finding suggests Squamous Cell Carcinoma, a common form of skin cancer. It is important to see a dermatologist promptly for a biopsy and to discuss treatment options. Early detection and treatment are highly effective.";
                                break;
                            case "vasc":
                                statusColor = COLOR_BENIGN;
                                predictionText = "Vascular Lesion";
                                recommendationText = "This finding suggests a Vascular Lesion, a benign growth such as a cherry angioma. These are generally harmless. If you are concerned about the appearance or if it bleeds, a dermatologist can provide an assessment.";
                                break;
                            case "hl":
                            default:
                                statusColor = COLOR_BENIGN;
                                predictionText = "Healthy Skin";
                                recommendationText = "The analysis suggests the image is of healthy skin. This is a great result! Remember to protect your skin from the sun and perform regular self-checks for any changes.";
                                break;
                        }

                        GradientDrawable indicatorDrawable = (GradientDrawable) statusIndicator.getBackground();
                        if (indicatorDrawable != null) {
                            indicatorDrawable.setColor(statusColor);
                        }
                        tvPrediction.setText(predictionText);
                        tvRecommendation.setText(recommendationText);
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
        View view = getLayoutInflater().inflate(R.layout.skin_disease_info, null);

        Button gotItButton = view.findViewById(R.id.btnGotIt);

        AlertDialog dialog = builder.setView(view).create();

        gotItButton.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}