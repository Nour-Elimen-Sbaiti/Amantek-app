package com.example.amantekapp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.io.IOException;

public class PostDetailActivity extends AppCompatActivity {

    private String postId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        TextView tvBack = findViewById(R.id.tvBack);
        TextView tvBadge = findViewById(R.id.tvBadge);
        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvCategory = findViewById(R.id.tvCategory);
        TextView tvLocation = findViewById(R.id.tvLocation);
        TextView tvDate = findViewById(R.id.tvDate);
        TextView tvDescription = findViewById(R.id.tvDescription);
        Button btnContact = findViewById(R.id.btnContact);
        Button btnMarkResolved = findViewById(R.id.btnMarkResolved);
        Button btnViewClaims = findViewById(R.id.btnViewClaims);

        Intent intent = getIntent();
        postId          = intent.getStringExtra("id");
        String postType        = intent.getStringExtra("type");
        String postTitle       = intent.getStringExtra("title");
        String postCategory    = intent.getStringExtra("category");
        String postLocation    = intent.getStringExtra("location");
        String postDate        = intent.getStringExtra("date");
        String postDescription = intent.getStringExtra("description");
        String postUserId      = intent.getStringExtra("user_id");

        // Fill UI
        tvTitle.setText(postTitle);
        tvCategory.setText(postCategory);
        tvLocation.setText(postLocation);
        tvDescription.setText(postDescription);
        tvDate.setText(postDate != null && postDate.length() >= 10
                ? postDate.substring(0, 10) : postDate);

        if ("lost".equals(postType)) {
            tvBadge.setText(R.string.badge_lost);
            tvBadge.getBackground().setTint(Color.parseColor("#E53935"));
            btnContact.setText(R.string.btn_found_this);
        } else {
            tvBadge.setText(R.string.badge_found);
            tvBadge.getBackground().setTint(Color.parseColor("#43A047"));
            btnContact.setText(R.string.btn_mine);
        }

        String currentUserId = SessionManager.getUserId(this);
        boolean isOwner = currentUserId != null && currentUserId.equals(postUserId);

        // View Claims — only post owner on FOUND posts
        if (isOwner && "found".equals(postType)) {
            btnViewClaims.setVisibility(android.view.View.VISIBLE);
            btnViewClaims.setOnClickListener(v -> {
                Intent claimsIntent = new Intent(this, ClaimsReviewActivity.class);
                claimsIntent.putExtra("post_id",    postId);
                claimsIntent.putExtra("post_title", postTitle);
                startActivity(claimsIntent);
            });
        } else {
            btnViewClaims.setVisibility(android.view.View.GONE);
        }

        // Mark as Resolved — only post owner
        if (isOwner) {
            btnMarkResolved.setVisibility(android.view.View.VISIBLE);
            btnMarkResolved.setOnClickListener(v -> markResolved(btnMarkResolved));
        } else {
            btnMarkResolved.setVisibility(android.view.View.GONE);
        }

        tvBack.setOnClickListener(v -> finish());

        btnContact.setOnClickListener(v -> {
            if ("found".equals(postType)) {
                new AlertDialog.Builder(this)
                        .setTitle("What would you like to do?")
                        .setItems(new String[]{
                                "📋 Claim this item (it's mine!)",
                                "💬 Chat with the poster"
                        }, (dialog, which) -> {
                            if (which == 0) {
                                Intent claimIntent = new Intent(this, ClaimActivity.class);
                                claimIntent.putExtra("post_id",       postId);
                                claimIntent.putExtra("post_title",    postTitle);
                                claimIntent.putExtra("post_location", postLocation);
                                claimIntent.putExtra("post_user_id",  postUserId);
                                startActivity(claimIntent);
                            } else {
                                Intent chatIntent = new Intent(this, ChatActivity.class);
                                chatIntent.putExtra("post_id",     postId);
                                chatIntent.putExtra("receiver_id", postUserId);
                                chatIntent.putExtra("post_title",  postTitle);
                                startActivity(chatIntent);
                            }
                        })
                        .show();
            } else {
                Intent chatIntent = new Intent(this, ChatActivity.class);
                chatIntent.putExtra("post_id",     postId);
                chatIntent.putExtra("receiver_id", postUserId);
                chatIntent.putExtra("post_title",  postTitle);
                startActivity(chatIntent);
            }
        });
    }

    private void markResolved(Button btnMarkResolved) {
        String token = SessionManager.getToken(this);

        btnMarkResolved.setEnabled(false);
        btnMarkResolved.setText(R.string.updating);

        try {
            JSONObject json = new JSONObject();
            json.put("is_resolved", true);

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL + "/rest/v1/posts?id=eq." + postId)
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .patch(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                    try (Response r = response) {
                        runOnUiThread(() -> {
                            if (r.isSuccessful()) {
                                Toast.makeText(PostDetailActivity.this,
                                        R.string.marked_resolved_msg, Toast.LENGTH_SHORT).show();
                                btnMarkResolved.setText(R.string.resolved_success);
                                btnMarkResolved.setBackgroundTintList(
                                        android.content.res.ColorStateList.valueOf(
                                                Color.parseColor("#AAAAAA")));
                            } else {
                                btnMarkResolved.setEnabled(true);
                                btnMarkResolved.setText(R.string.mark_as_resolved);
                                Toast.makeText(PostDetailActivity.this,
                                        R.string.failed_update, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }

                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    runOnUiThread(() -> {
                        btnMarkResolved.setEnabled(true);
                        btnMarkResolved.setText(R.string.mark_as_resolved);
                        Toast.makeText(PostDetailActivity.this,
                                "Network error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
                }
            });

        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
