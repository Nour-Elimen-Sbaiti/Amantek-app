package com.example.amantekapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONObject;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.io.IOException;

public class RegisterActivity extends AppCompatActivity {

    TextInputEditText etName, etStudentId, etEmail, etPassword;
    Button btnRegister;
    TextView tvGoToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        etName      = findViewById(R.id.etName);
        etStudentId = findViewById(R.id.etStudentId);
        etEmail     = findViewById(R.id.etEmail);
        etPassword  = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);

        btnRegister.setOnClickListener(v -> registerUser());

        tvGoToLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private void registerUser() {
        String name      = etName.getText().toString().trim();
        String studentId = etStudentId.getText().toString().trim();
        String email     = etEmail.getText().toString().trim();
        String password  = etPassword.getText().toString().trim();

        if (name.isEmpty() || studentId.isEmpty() ||
                email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegister.setEnabled(false);
        btnRegister.setText("Creating account...");

        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("password", password);

            JSONObject metadata = new JSONObject();
            metadata.put("full_name", name);
            metadata.put("student_id", studentId);
            json.put("data", metadata);

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL + "/auth/v1/signup")
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String responseBody = response.body().string();
                    runOnUiThread(() -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");

                        if (response.isSuccessful()) {
                            try {
                                JSONObject jsonResponse = new JSONObject(responseBody);

                                JSONObject userObject = jsonResponse.optJSONObject("user");
                                if (userObject == null) {
                                    userObject = jsonResponse;
                                }
                                String userId = userObject.getString("id");
                                String token  = jsonResponse.optString("access_token");

                                SessionManager.saveToken(RegisterActivity.this, token);
                                SessionManager.saveUserId(RegisterActivity.this, userId);

                                saveProfile(userId, email, name, studentId, token);

                            } catch (Exception e) {
                                Toast.makeText(RegisterActivity.this,
                                        "Parse error: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            }
                        } else {
                            try {
                                JSONObject errJson = new JSONObject(responseBody);
                                String errorCode = errJson.optString("error_code", "");
                                if (errorCode.equals("user_already_exists")) {
                                    Toast.makeText(RegisterActivity.this,
                                            "This email is already registered. Please login instead.",
                                            Toast.LENGTH_LONG).show();
                                } else {
                                    Toast.makeText(RegisterActivity.this,
                                            "Error: " + responseBody,
                                            Toast.LENGTH_LONG).show();
                                }
                            } catch (Exception e) {
                                Toast.makeText(RegisterActivity.this,
                                        "Error: " + responseBody,
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }

                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");
                        Toast.makeText(RegisterActivity.this,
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

    private void saveProfile(String userId, String email,
                             String name, String studentId, String token) {
        try {
            JSONObject json = new JSONObject();
            json.put("id",           userId);
            json.put("email",        email);
            json.put("display_name", name);
            json.put("phone",        studentId); // ✅ fixed from student_id to phone

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL + "/rest/v1/profiles")
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String responseBody = response.body().string();
                    runOnUiThread(() -> {
                        if (response.isSuccessful()) {
                            Toast.makeText(RegisterActivity.this,
                                    "Account created! ✅",
                                    Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(RegisterActivity.this,
                                    FeedActivity.class));
                            finish();
                        } else {
                            Toast.makeText(RegisterActivity.this,
                                    "Profile error: " + responseBody,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }

                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() ->
                            Toast.makeText(RegisterActivity.this,
                                    "Network error: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show()
                    );
                }
            });

        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }
}