package com.example.amantekapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class FeedActivity extends AppCompatActivity {

    RecyclerView recyclerPosts;
    PostsAdapter adapter;
    List<Post> allPosts = new ArrayList<>();
    Button btnAll, btnLost, btnFound;
    FloatingActionButton fabAddPost;
    TextInputEditText etSearch;
    String currentFilter = "all";
    String currentSearch = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feed);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        recyclerPosts  = findViewById(R.id.recyclerPosts);
        btnAll         = findViewById(R.id.btnAll);
        btnLost        = findViewById(R.id.btnLost);
        btnFound       = findViewById(R.id.btnFound);
        fabAddPost     = findViewById(R.id.fabAddPost);
        etSearch       = findViewById(R.id.etSearch);
        TextView tvProfile = findViewById(R.id.tvProfile);
        TextView tvLogout  = findViewById(R.id.tvLogout);
        TextView tvInbox   = findViewById(R.id.tvInbox);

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

        recyclerPosts.setLayoutManager(new LinearLayoutManager(this));
        recyclerPosts.setAdapter(adapter);

        // Filter buttons
        btnAll.setOnClickListener(v   -> applyFilterAndSearch("all",   currentSearch));
        btnLost.setOnClickListener(v  -> applyFilterAndSearch("lost",  currentSearch));
        btnFound.setOnClickListener(v -> applyFilterAndSearch("found", currentSearch));

        // Search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearch = s.toString().toLowerCase().trim();
                applyFilterAndSearch(currentFilter, currentSearch);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Profile
        tvProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class))
        );

        // Inbox
        tvInbox.setOnClickListener(v ->
                startActivity(new Intent(this, InboxActivity.class))
        );

        // Logout
        tvLogout.setOnClickListener(v -> {
            SessionManager.clearSession(this);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        // Add post
        fabAddPost.setOnClickListener(v ->
                startActivity(new Intent(this, AddPostActivity.class))
        );

        loadPosts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPosts();
    }

    private void loadPosts() {
        String token = SessionManager.getToken(this);

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                // ✅ Only load approved posts
                .url(SupabaseClient.SUPABASE_URL + "/rest/v1/posts?status=eq.approved&order=created_at.desc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + (token != null ? token : SupabaseClient.SUPABASE_ANON_KEY))
                .addHeader("Content-Type", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String body = response.body().string();
                Log.d("Amanetek", "Posts response: " + body);

                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        try {
                            Type listType = new TypeToken<List<Post>>(){}.getType();
                            allPosts = new Gson().fromJson(body, listType);
                            applyFilterAndSearch(currentFilter, currentSearch);
                        } catch (Exception e) {
                            Log.e("Amanetek", "Parse error: " + body, e);
                            Toast.makeText(FeedActivity.this,
                                    "Data error", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        Log.e("Amanetek", "Server error: " + body);
                        Toast.makeText(FeedActivity.this,
                                "Server error: " + response.code(),
                                Toast.LENGTH_SHORT).show();
                        if (response.code() == 401) {
                            SessionManager.clearSession(FeedActivity.this);
                            startActivity(new Intent(FeedActivity.this, MainActivity.class));
                            finish();
                        }
                    }
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(FeedActivity.this,
                                "Network error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
            }
        });
    }

    private void applyFilterAndSearch(String filter, String search) {
        currentFilter = filter;
        currentSearch = search;

        // Update button colors — light mode
        btnAll.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("all".equals(filter) ? "#F59E0B" : "#F1F5F9")));
        btnAll.setTextColor(android.graphics.Color.parseColor(
                "all".equals(filter) ? "#FFFFFF" : "#94A3B8"));

        btnLost.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("lost".equals(filter) ? "#F59E0B" : "#F1F5F9")));
        btnLost.setTextColor(android.graphics.Color.parseColor(
                "lost".equals(filter) ? "#FFFFFF" : "#94A3B8"));

        btnFound.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("found".equals(filter) ? "#F59E0B" : "#F1F5F9")));
        btnFound.setTextColor(android.graphics.Color.parseColor(
                "found".equals(filter) ? "#FFFFFF" : "#94A3B8"));

        if (allPosts == null) return;
        List<Post> filtered = new ArrayList<>();
        for (Post p : allPosts) {
            boolean matchesFilter = "all".equals(filter) || filter.equals(p.type);
            boolean matchesSearch = search.isEmpty()
                    || (p.title    != null && p.title.toLowerCase().contains(search))
                    || (p.category != null && p.category.toLowerCase().contains(search))
                    || (p.location != null && p.location.toLowerCase().contains(search));

            if (matchesFilter && matchesSearch) {
                filtered.add(p);
            }
        }
        adapter.updatePosts(filtered);
    }
}