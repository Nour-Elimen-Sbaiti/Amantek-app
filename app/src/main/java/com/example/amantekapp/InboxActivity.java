package com.example.amantekapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class InboxActivity extends AppCompatActivity {

    RecyclerView recyclerConversations;
    TextView tvBack;
    String token, currentUserId;
    List<Message> allMessages = new ArrayList<>();
    Map<String, String> profileNames = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inbox);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));

        recyclerConversations = findViewById(R.id.recyclerConversations);
        tvBack                = findViewById(R.id.tvBack);

        token         = SessionManager.getToken(this);
        currentUserId = SessionManager.getUserId(this);

        recyclerConversations.setLayoutManager(new LinearLayoutManager(this));

        tvBack.setOnClickListener(v -> finish());

        loadMessages();
    }

    private void loadMessages() {
        if (token == null) return;

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/messages?order=created_at.desc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                if (!response.isSuccessful()) {
                    Log.e("Inbox", "Error loading messages: " + body);
                    return;
                }

                try {
                    Type listType = new TypeToken<List<Message>>(){}.getType();
                    allMessages = new Gson().fromJson(body, listType);
                    if (allMessages == null) allMessages = new ArrayList<>();

                    // Group by post_id — unique conversations
                    Map<Long, Message> conversations = new HashMap<>();
                    for (Message msg : allMessages) {
                        if (!conversations.containsKey(msg.postId)) {
                            conversations.put(msg.postId, msg);
                        }
                    }

                    List<Message> convList = new ArrayList<>(conversations.values());

                    // Collect other user IDs
                    List<String> otherUserIds = new ArrayList<>();
                    for (Message msg : convList) {
                        String otherId = msg.senderId.equals(currentUserId)
                                ? msg.receiverId : msg.senderId;
                        if (!otherUserIds.contains(otherId)) {
                            otherUserIds.add(otherId);
                        }
                    }

                    fetchProfiles(otherUserIds, convList);

                } catch (Exception e) {
                    Log.e("Inbox", "Json error: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("Inbox", "Failed: " + e.getMessage());
            }
        });
    }

    private void fetchProfiles(List<String> userIds, List<Message> convList) {
        if (userIds.isEmpty()) {
            showConversations(convList);
            return;
        }

        // ✅ Fetch all profiles at once — no URL encoding issues
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL + "/rest/v1/profiles?select=id,display_name")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                Log.d("Inbox", "Profiles: " + body);
                try {
                    JSONArray array = new JSONArray(body);
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject obj = array.getJSONObject(i);
                        String id   = obj.getString("id");
                        String name = obj.optString("display_name", "User");
                        if (name.isEmpty() || name.equals("null")) name = "User";
                        profileNames.put(id, name);
                    }
                } catch (Exception e) {
                    Log.e("Inbox", "Profile parse error: " + e.getMessage());
                }
                runOnUiThread(() -> showConversations(convList));
            }

            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("Inbox", "Profile fetch failed: " + e.getMessage());
                runOnUiThread(() -> showConversations(convList));
            }
        });
    }

    private void showConversations(List<Message> convList) {
        ConversationsAdapter adapter = new ConversationsAdapter(
                convList, currentUserId, profileNames,
                (postId, receiverId, receiverName) -> {
                    Intent intent = new Intent(InboxActivity.this, ChatActivity.class);
                    intent.putExtra("post_id",     String.valueOf(postId));
                    intent.putExtra("receiver_id", receiverId);
                    intent.putExtra("post_title",  receiverName);
                    startActivity(intent);
                });
        recyclerConversations.setAdapter(adapter);
    }

    // ── Conversations Adapter ──────────────────────────────────────────────
    static class ConversationsAdapter
            extends RecyclerView.Adapter<ConversationsAdapter.ViewHolder> {

        interface OnConversationClick {
            void onClick(long postId, String receiverId, String receiverName);
        }

        List<Message> conversations;
        String currentUserId;
        Map<String, String> profileNames;
        OnConversationClick listener;

        ConversationsAdapter(List<Message> conversations,
                             String currentUserId,
                             Map<String, String> profileNames,
                             OnConversationClick listener) {
            this.conversations = conversations;
            this.currentUserId = currentUserId;
            this.profileNames  = profileNames;
            this.listener      = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_conversation, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Message msg = conversations.get(position);

            String otherId   = msg.senderId.equals(currentUserId)
                    ? msg.receiverId : msg.senderId;
            String otherName = profileNames.containsKey(otherId)
                    ? profileNames.get(otherId) : "User";

            holder.tvPostTitle.setText(otherName);
            holder.tvLastMessage.setText(msg.content);

            // First letter of real name as avatar
            String initial = (otherName != null && !otherName.isEmpty())
                    ? otherName.substring(0, 1).toUpperCase() : "?";
            holder.tvAvatar.setText(initial);

            if (msg.createdAt != null && msg.createdAt.length() >= 16) {
                holder.tvTime.setText(msg.createdAt.substring(11, 16));
            }

            holder.itemView.setOnClickListener(v ->
                    listener.onClick(msg.postId, otherId, otherName));
        }

        @Override
        public int getItemCount() {
            return conversations != null ? conversations.size() : 0;
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvAvatar, tvPostTitle, tvLastMessage, tvTime;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvAvatar      = itemView.findViewById(R.id.tvAvatar);
                tvPostTitle   = itemView.findViewById(R.id.tvPostTitle);
                tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
                tvTime        = itemView.findViewById(R.id.tvTime);
            }
        }
    }
}