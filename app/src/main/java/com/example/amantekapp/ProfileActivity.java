package com.example.amantekapp;

import android.content.Intent;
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
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ProfileActivity extends AppCompatActivity {

    TextView tvAvatar, tvDisplayName, tvEmail, tvLostCount, tvFoundCount;
    TextView tvAdminPanel; // ✅ admin button
    RecyclerView recyclerMyPosts;
    Button btnSignOut;
    PostsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        tvAvatar        = findViewById(R.id.tvAvatar);
        tvDisplayName   = findViewById(R.id.tvDisplayName);
        tvEmail         = findViewById(R.id.tvEmail);
        tvLostCount     = findViewById(R.id.tvLostCount);
        tvFoundCount    = findViewById(R.id.tvFoundCount);
        tvAdminPanel    = findViewById(R.id.tvAdminPanel); // ✅
        recyclerMyPosts = findViewById(R.id.recyclerMyPosts);
        btnSignOut      = findViewById(R.id.btnSignOut);

        // Hide admin button by default
        tvAdminPanel.setVisibility(View.GONE); // ✅

        adapter = new PostsAdapter(new ArrayList<>(), post -> {
            Intent intent = new Intent(this, PostDetailActivity.class);
            intent.putExtra("id",          post.id);
            intent.putExtra("type",        post.type);
            intent.putExtra("title",       post.title);
            intent.putExtra("category",    post.category);
            intent.putExtra("location",    post.location);
            intent.putExtra("date",        post.createdAt);
            intent.putExtra("description", post.description);
            intent.putExtra("user_id",     post.userId);
            startActivity(intent);
        });

        recyclerMyPosts.setLayoutManager(new LinearLayoutManager(this));
        recyclerMyPosts.setAdapter(adapter);

        loadUserInfo();
        loadMyPosts();

        btnSignOut.setOnClickListener(v -> {
            SessionManager.clearSession(this);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private void loadUserInfo() {
        String token  = SessionManager.getToken(this);
        String userId = SessionManager.getUserId(this);

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/profiles?id=eq." + userId + "&select=*")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                try {
                    JSONArray array = new JSONArray(body);
                    if (array.length() > 0) {
                        JSONObject profile = array.getJSONObject(0);
                        String name    = profile.optString("display_name", "User");
                        String email   = profile.optString("email", "");
                        String initial = name.isEmpty()
                                ? "?" : name.substring(0, 1).toUpperCase();

                        // ✅ Check is_admin from profile
                        boolean isAdmin = profile.optBoolean("is_admin", false);

                        runOnUiThread(() -> {
                            tvEmail.setText(email);
                            tvDisplayName.setText(name);
                            tvAvatar.setText(initial);

                            // ✅ Show admin panel button only if admin
                            if (isAdmin) {
                                tvAdminPanel.setVisibility(View.VISIBLE);
                                tvAdminPanel.setOnClickListener(v ->
                                        startActivity(new Intent(
                                                ProfileActivity.this,
                                                AdminActivity.class))
                                );
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e("Profile", "Error parsing profile: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("Profile", "Failed to load profile: " + e.getMessage());
            }
        });
    }

    private void loadMyPosts() {
        String token  = SessionManager.getToken(this);
        String userId = SessionManager.getUserId(this);

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/posts?user_id=eq." + userId
                        + "&order=created_at.desc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                Type listType = new TypeToken<List<Post>>(){}.getType();
                List<Post> allPosts = new Gson().fromJson(body, listType);

                if (allPosts == null) return;

                int lostCount  = 0;
                int foundCount = 0;
                for (Post p : allPosts) {
                    if ("lost".equals(p.type))  lostCount++;
                    if ("found".equals(p.type)) foundCount++;
                }

                int finalLost  = lostCount;
                int finalFound = foundCount;

                runOnUiThread(() -> {
                    tvLostCount.setText(String.valueOf(finalLost));
                    tvFoundCount.setText(String.valueOf(finalFound));
                    adapter.updatePosts(allPosts);
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("Profile", "Failed to load posts: " + e.getMessage());
            }
        });
    }
}