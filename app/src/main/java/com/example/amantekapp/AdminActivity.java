package com.example.amantekapp;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AdminActivity extends AppCompatActivity {

    RecyclerView recyclerPending;
    RecyclerView recyclerUsers;
    AdminPostsAdapter adapter;
    AdminUsersAdapter usersAdapter;
    List<Post> pendingPosts = new ArrayList<>();
    List<UserProfile> allUsers = new ArrayList<>();
    Button tvTab1, tvTab2;
    String currentTab = "posts";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));
        TextView tvBack = findViewById(R.id.tvBack);
        tvTab1          = findViewById(R.id.tvTab1);
        tvTab2          = findViewById(R.id.tvTab2);
        recyclerPending = findViewById(R.id.recyclerPending);
        recyclerUsers   = findViewById(R.id.recyclerUsers);

        tvBack.setOnClickListener(v -> finish());

        tvTab1.setOnClickListener(v -> switchTab("posts"));
        tvTab2.setOnClickListener(v -> switchTab("users"));

        adapter = new AdminPostsAdapter(
                new ArrayList<>(),
                post -> updatePostStatus(post.id, "approved"),
                post -> updatePostStatus(post.id, "rejected")
        );
        recyclerPending.setLayoutManager(new LinearLayoutManager(this));
        recyclerPending.setAdapter(adapter);

        usersAdapter = new AdminUsersAdapter(
                new ArrayList<>(),
                user -> toggleBan(user)
        );
        recyclerUsers.setLayoutManager(new LinearLayoutManager(this));
        recyclerUsers.setAdapter(usersAdapter);

        switchTab("posts");
    }

    private void switchTab(String tab) {
        currentTab = tab;

        tvTab1.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor(
                                "posts".equals(tab) ? "#F59E0B" : "#F1F5F9")));
        tvTab1.setTextColor(android.graphics.Color.parseColor(
                "posts".equals(tab) ? "#FFFFFF" : "#94A3B8"));

        tvTab2.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor(
                                "users".equals(tab) ? "#F59E0B" : "#F1F5F9")));
        tvTab2.setTextColor(android.graphics.Color.parseColor(
                "users".equals(tab) ? "#FFFFFF" : "#94A3B8"));

        if ("posts".equals(tab)) {
            recyclerPending.setVisibility(View.VISIBLE);
            recyclerUsers.setVisibility(View.GONE);
            loadPendingPosts();
        } else {
            recyclerPending.setVisibility(View.GONE);
            recyclerUsers.setVisibility(View.VISIBLE);
            loadUsers();
        }
    }

    private void loadPendingPosts() {
        String token = SessionManager.getToken(this);
        OkHttpClient client = new OkHttpClient();

        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/posts?status=eq.pending&order=created_at.desc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String body = response.body().string();
                Log.d("Admin", "Pending posts: " + body);
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        try {
                            Type listType = new TypeToken<List<Post>>(){}.getType();
                            pendingPosts = new Gson().fromJson(body, listType);
                            adapter.updatePosts(pendingPosts);
                        } catch (Exception e) {
                            Log.e("Admin", "Parse error", e);
                            Toast.makeText(AdminActivity.this,
                                    "Parse error", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e("Admin", "Error: " + body);
                        Toast.makeText(AdminActivity.this,
                                "Error loading posts: " + response.code(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(AdminActivity.this,
                        "Network error: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadUsers() {
        String token = SessionManager.getToken(this);
        OkHttpClient client = new OkHttpClient();

        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/profiles?order=created_at.desc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String body = response.body().string();
                Log.d("Admin", "Users: " + body);
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        try {
                            Type listType = new TypeToken<List<UserProfile>>(){}.getType();
                            allUsers = new Gson().fromJson(body, listType);
                            usersAdapter.updateUsers(allUsers);
                        } catch (Exception e) {
                            Log.e("Admin", "Parse error", e);
                            Toast.makeText(AdminActivity.this,
                                    "Parse error", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e("Admin", "Error: " + body);
                        Toast.makeText(AdminActivity.this,
                                "Error loading users: " + response.code(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(AdminActivity.this,
                        "Network error: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updatePostStatus(String postId, String status) {
        String token = SessionManager.getToken(this);
        OkHttpClient client = new OkHttpClient();

        String json = "{\"status\":\"" + status + "\"}";
        RequestBody body = RequestBody.create(
                json, MediaType.parse("application/json"));

        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/posts?id=eq." + postId)
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        String msg = "approved".equals(status)
                                ? "✅ Post approved" : "❌ Post rejected";
                        Toast.makeText(AdminActivity.this,
                                msg, Toast.LENGTH_SHORT).show();
                        loadPendingPosts();
                    } else {
                        Toast.makeText(AdminActivity.this,
                                "Failed to update post",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(AdminActivity.this,
                        "Network error: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void toggleBan(UserProfile user) {
        String token = SessionManager.getToken(this);
        boolean newBanState = !Boolean.TRUE.equals(user.isBanned);
        OkHttpClient client = new OkHttpClient();

        String json = "{\"is_banned\":" + newBanState + "}";
        RequestBody body = RequestBody.create(
                json, MediaType.parse("application/json"));

        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/profiles?id=eq." + user.id)
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        String msg = newBanState
                                ? "🚫 User banned" : "✅ User unbanned";
                        Toast.makeText(AdminActivity.this,
                                msg, Toast.LENGTH_SHORT).show();
                        loadUsers();
                    } else {
                        Toast.makeText(AdminActivity.this,
                                "Failed to update user",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(AdminActivity.this,
                        "Network error: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }  // ← closes toggleBan()

}  // ← closes AdminActivity class