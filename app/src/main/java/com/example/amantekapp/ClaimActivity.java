package com.example.amantekapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ClaimActivity extends AppCompatActivity {

    TextView tvBack, tvPostTitle, tvPostLocation;
    TextInputEditText etProof;
    Button btnSubmitClaim;

    String postId, postTitle, postLocation, postUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_claim);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        tvBack        = findViewById(R.id.tvBack);
        tvPostTitle   = findViewById(R.id.tvPostTitle);
        tvPostLocation = findViewById(R.id.tvPostLocation);
        etProof       = findViewById(R.id.etProof);
        btnSubmitClaim = findViewById(R.id.btnSubmitClaim);

        // Get data from intent
        postId       = getIntent().getStringExtra("post_id");
        postTitle    = getIntent().getStringExtra("post_title");
        postLocation = getIntent().getStringExtra("post_location");
        postUserId   = getIntent().getStringExtra("post_user_id");

        // Fill UI
        tvPostTitle.setText(postTitle != null ? postTitle : "Unknown Item");
        tvPostLocation.setText("📍 " + (postLocation != null ? postLocation : ""));

        tvBack.setOnClickListener(v -> finish());
        btnSubmitClaim.setOnClickListener(v -> submitClaim());
    }

    private void submitClaim() {
        String proof      = etProof.getText().toString().trim();
        String claimantId = SessionManager.getUserId(this);
        String token      = SessionManager.getToken(this);

        if (proof.isEmpty()) {
            Toast.makeText(this,
                    "Please describe your proof of ownership",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (proof.length() < 20) {
            Toast.makeText(this,
                    "Please provide more detail (at least 20 characters)",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmitClaim.setEnabled(false);
        btnSubmitClaim.setText("Submitting...");

        try {
            JSONObject json = new JSONObject();
            json.put("post_id",     Long.parseLong(postId));
            json.put("claimant_id", claimantId);
            json.put("proof_text",  proof);
            json.put("status",      "pending");

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL + "/rest/v1/claims")
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(Call call, Response response)
                        throws IOException {
                    String responseBody = response.body().string();
                    runOnUiThread(() -> {
                        btnSubmitClaim.setEnabled(true);
                        btnSubmitClaim.setText("Submit Claim");
                        if (response.isSuccessful()) {
                            Toast.makeText(ClaimActivity.this,
                                    "Claim submitted! ✅ The poster will review it.",
                                    Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            Toast.makeText(ClaimActivity.this,
                                    "Error: " + responseBody,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }

                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        btnSubmitClaim.setEnabled(true);
                        btnSubmitClaim.setText("Submit Claim");
                        Toast.makeText(ClaimActivity.this,
                                "Network error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
                }
            });

        } catch (Exception e) {
            Toast.makeText(this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }
}