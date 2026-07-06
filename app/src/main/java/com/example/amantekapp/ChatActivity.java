package com.example.amantekapp;

import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.textfield.TextInputEditText;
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
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatActivity extends AppCompatActivity {

    RecyclerView recyclerMessages;
    MessagesAdapter adapter;
    TextInputEditText etMessage;
    Button btnSend;
    TextView tvBack, tvChatTitle;

    String postId, receiverId, currentUserId, token;
    Handler pollingHandler = new Handler();
    Runnable pollingRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        recyclerMessages = findViewById(R.id.recyclerMessages);
        etMessage        = findViewById(R.id.etMessage);
        btnSend          = findViewById(R.id.btnSend);
        tvBack           = findViewById(R.id.tvBack);
        tvChatTitle      = findViewById(R.id.tvChatTitle);

        postId     = getIntent().getStringExtra("post_id");
        receiverId = getIntent().getStringExtra("receiver_id");

        token         = SessionManager.getToken(this);
        currentUserId = SessionManager.getUserId(this);

        // Load receiver's real name
        tvChatTitle.setText("Loading...");
        loadReceiverName();

        adapter = new MessagesAdapter(new ArrayList<>(), currentUserId);
        recyclerMessages.setLayoutManager(new LinearLayoutManager(this));
        recyclerMessages.setAdapter(adapter);

        tvBack.setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendMessage());

        pollingRunnable = () -> {
            loadMessages();
            pollingHandler.postDelayed(pollingRunnable, 3000);
        };
        pollingHandler.post(pollingRunnable);
    }

    private void loadReceiverName() {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/profiles?id=eq." + receiverId
                        + "&select=display_name,email")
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
                        String name    = profile.optString("display_name", "");
                        String email   = profile.optString("email", "User");
                        String display = name.isEmpty() ? email : name;
                        runOnUiThread(() -> tvChatTitle.setText(display));
                    } else {
                        runOnUiThread(() -> tvChatTitle.setText("Chat"));
                    }
                } catch (Exception e) {
                    runOnUiThread(() -> tvChatTitle.setText("Chat"));
                }
            }

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> tvChatTitle.setText("Chat"));
            }
        });
    }

    private void loadMessages() {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/messages?post_id=eq." + postId
                        + "&order=created_at.asc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                Type listType = new TypeToken<List<Message>>(){}.getType();
                List<Message> messages = new Gson().fromJson(body, listType);

                runOnUiThread(() -> {
                    if (messages != null && !messages.isEmpty()) {
                        adapter.updateMessages(messages);
                        recyclerMessages.scrollToPosition(messages.size() - 1);
                    }
                });
            }

            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("Chat", "Failed to load: " + e.getMessage());
            }
        });
    }

    private void sendMessage() {
        String content = etMessage.getText().toString().trim();
        if (content.isEmpty()) return;

        btnSend.setEnabled(false);

        try {
            JSONObject json = new JSONObject();
            json.put("post_id",     Long.parseLong(postId));
            json.put("sender_id",   currentUserId);
            json.put("receiver_id", receiverId);
            json.put("content",     content);

            OkHttpClient client = new OkHttpClient();
            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL + "/rest/v1/messages")
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    runOnUiThread(() -> {
                        btnSend.setEnabled(true);
                        if (response.isSuccessful()) {
                            etMessage.setText("");
                            loadMessages();
                        } else {
                            Toast.makeText(ChatActivity.this,
                                    "Failed to send", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        btnSend.setEnabled(true);
                        Toast.makeText(ChatActivity.this,
                                "Network error", Toast.LENGTH_SHORT).show();
                    });
                }
            });

        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pollingHandler.removeCallbacks(pollingRunnable);
    }
}