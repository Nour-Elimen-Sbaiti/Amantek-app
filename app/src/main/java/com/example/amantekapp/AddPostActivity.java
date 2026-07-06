package com.example.amantekapp;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.UUID;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AddPostActivity extends AppCompatActivity {

    TextInputEditText etTitle, etCategory, etLocation, etDescription;
    Button btnTypeLost, btnTypeFound, btnSubmit, btnPickImage;
    ImageView ivPreview;
    TextView tvBack;
    String selectedType = "lost";
    Uri selectedImageUri = null;
    Uri cameraImageUri = null;

    ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraImageUri != null) {
                    selectedImageUri = cameraImageUri;
                    ivPreview.setImageURI(selectedImageUri);
                    ivPreview.setVisibility(View.VISIBLE);
                    btnPickImage.setText(R.string.change_image);
                }
            });

    ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    ivPreview.setImageURI(uri);
                    ivPreview.setVisibility(View.VISIBLE);
                    btnPickImage.setText(R.string.change_image);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_post);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));
        etTitle       = findViewById(R.id.etTitle);
        etCategory    = findViewById(R.id.etCategory);
        etLocation    = findViewById(R.id.etLocation);
        etDescription = findViewById(R.id.etDescription);
        btnTypeLost   = findViewById(R.id.btnTypeLost);
        btnTypeFound  = findViewById(R.id.btnTypeFound);
        btnSubmit     = findViewById(R.id.btnSubmit);
        btnPickImage  = findViewById(R.id.btnPickImage);
        ivPreview     = findViewById(R.id.ivPreview);
        tvBack        = findViewById(R.id.tvBack);

        tvBack.setOnClickListener(v -> finish());
        btnTypeLost.setOnClickListener(v -> selectType("lost"));
        btnTypeFound.setOnClickListener(v -> selectType("found"));

        btnPickImage.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Add Photo")
                .setItems(new String[]{"📷 Take Photo", "🖼️ Choose from Gallery"},
                        (dialog, which) -> {
                            if (which == 0) {
                                try {
                                    File imageFile = File.createTempFile(
                                            "post_img_", ".jpg", getCacheDir());
                                    cameraImageUri = FileProvider.getUriForFile(
                                            this,
                                            getPackageName() + ".fileprovider",
                                            imageFile);
                                    cameraLauncher.launch(cameraImageUri);
                                } catch (Exception e) {
                                    Toast.makeText(this,
                                            "Camera error: " + e.getMessage(),
                                            Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                galleryLauncher.launch("image/*");
                            }
                        })
                .show());

        btnSubmit.setOnClickListener(v -> submitPost());
    }

    private void selectType(String type) {
        selectedType = type;
        if ("lost".equals(type)) {
            btnTypeLost.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#E53935")));
            btnTypeLost.setTextColor(Color.WHITE);
            btnTypeFound.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#DDDDDD")));
            btnTypeFound.setTextColor(Color.parseColor("#555555"));
        } else {
            btnTypeFound.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#43A047")));
            btnTypeFound.setTextColor(Color.WHITE);
            btnTypeLost.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor("#DDDDDD")));
            btnTypeLost.setTextColor(Color.parseColor("#555555"));
        }
    }

    private void submitPost() {
        String title       = Objects.requireNonNull(etTitle.getText()).toString().trim();
        String category    = Objects.requireNonNull(etCategory.getText()).toString().trim();
        String location    = Objects.requireNonNull(etLocation.getText()).toString().trim();
        String description = Objects.requireNonNull(etDescription.getText()).toString().trim();
        String userId      = SessionManager.getUserId(this);
        String token       = SessionManager.getToken(this);

        if (title.isEmpty() || category.isEmpty() ||
                location.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText(R.string.submitting);

        if (selectedImageUri != null) {
            uploadImageThenPost(title, category, location,
                    description, userId, token);
        } else {
            savePost(title, category, location,
                    description, userId, token, null);
        }
    }

    private void uploadImageThenPost(String title, String category,
                                     String location, String description,
                                     String userId, String token) {
        try (InputStream is = getContentResolver().openInputStream(selectedImageUri)) {
            if (is == null) throw new IOException("Could not open input stream");
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = is.read(buffer)) != -1) baos.write(buffer, 0, n);
            byte[] imageBytes = baos.toByteArray();

            String fileName  = UUID.randomUUID().toString() + ".jpg";
            String uploadUrl = SupabaseClient.SUPABASE_URL
                    + "/storage/v1/object/post-images/" + fileName;

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    imageBytes, MediaType.parse("image/jpeg"));

            Request request = new Request.Builder()
                    .url(uploadUrl)
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(@NonNull Call call,
                                       @NonNull Response response) throws IOException {
                    try (Response r = response) {
                        String respBody = Objects.requireNonNull(r.body()).string();
                        if (r.isSuccessful()) {
                            String imageUrl = SupabaseClient.SUPABASE_URL
                                    + "/storage/v1/object/public/post-images/"
                                    + fileName;
                            runOnUiThread(() -> savePost(title, category, location,
                                    description, userId, token, imageUrl));
                        } else {
                            Log.e("AddPost", "Image upload failed: " + respBody);
                            runOnUiThread(() -> {
                                Toast.makeText(AddPostActivity.this,
                                        "Image upload failed, posting without image",
                                        Toast.LENGTH_SHORT).show();
                                savePost(title, category, location,
                                        description, userId, token, null);
                            });
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    runOnUiThread(() -> {
                        Toast.makeText(AddPostActivity.this,
                                "Image upload failed, posting without image",
                                Toast.LENGTH_SHORT).show();
                        savePost(title, category, location,
                                description, userId, token, null);
                    });
                }
            });

        } catch (Exception e) {
            Toast.makeText(this, "Error reading image: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            savePost(title, category, location, description, userId, token, null);
        }
    }

    private void savePost(String title, String category, String location,
                          String description, String userId,
                          String token, String imageUrl) {
        try {
            JSONObject json = new JSONObject();
            json.put("user_id",     userId);
            json.put("type",        selectedType);
            json.put("title",       title);
            json.put("category",    category);
            json.put("location",    location);
            json.put("description", description);
            json.put("status",      "pending"); // ✅ new line added here
            json.put("is_resolved", false);
            if (imageUrl != null) json.put("image_url", imageUrl);

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    json.toString(), MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL + "/rest/v1/posts")
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(@NonNull Call call,
                                       @NonNull Response response) throws IOException {
                    try (Response r = response) {
                        String responseBody =
                                Objects.requireNonNull(r.body()).string();
                        runOnUiThread(() -> {
                            btnSubmit.setEnabled(true);
                            btnSubmit.setText(R.string.submit_report);
                            if (r.isSuccessful()) {
                                Toast.makeText(AddPostActivity.this,
                                        "Post submitted! Waiting for approval ⏳",
                                        Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Log.e("AddPost", "Error: " + responseBody);
                                Toast.makeText(AddPostActivity.this,
                                        "Error: " + responseBody,
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }

                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    runOnUiThread(() -> {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText(R.string.submit_report);
                        Toast.makeText(AddPostActivity.this,
                                "Network error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
                }
            });

        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }
}