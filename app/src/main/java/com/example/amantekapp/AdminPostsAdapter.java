package com.example.amantekapp;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class AdminPostsAdapter extends RecyclerView.Adapter<AdminPostsAdapter.VH> {

    public interface OnActionListener {
        void onAction(Post post);
    }

    private List<Post> posts;
    private final OnActionListener onApprove;
    private final OnActionListener onReject;

    public AdminPostsAdapter(List<Post> posts,
                             OnActionListener onApprove,
                             OnActionListener onReject) {
        this.posts     = posts;
        this.onApprove = onApprove;
        this.onReject  = onReject;
    }

    public void updatePosts(List<Post> newPosts) {
        this.posts = newPosts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_post, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Post p = posts.get(position);

        h.tvTitle.setText(p.title != null ? p.title : "No title");
        h.tvMeta.setText(
                (p.type != null ? p.type.toUpperCase() : "") +
                        " • " + (p.category != null ? p.category : "") +
                        " • " + (p.location != null ? p.location : ""));
        h.tvDescription.setText(p.description != null ? p.description : "");

        // Load sender name
        h.tvSender.setText("Loading...");
        if (p.userId != null) {
            loadSenderName(h.itemView.getContext(), p.userId, h.tvSender);
        } else {
            h.tvSender.setText("Unknown");
        }

        h.btnApprove.setOnClickListener(v -> onApprove.onAction(p));
        h.btnReject.setOnClickListener(v  -> onReject.onAction(p));
    }

    private void loadSenderName(Context context, String userId, TextView tvSender) {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/profiles?id=eq." + userId
                        + "&select=display_name,email")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Content-Type", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NonNull Call call,
                                   @NonNull Response response) throws IOException {
                String body = response.body().string();
                try {
                    JSONArray array = new JSONArray(body);
                    if (array.length() > 0) {
                        JSONObject profile = array.getJSONObject(0);
                        String name  = profile.optString("display_name", "");
                        String email = profile.optString("email", "Unknown");
                        String display = (!name.isEmpty()) ? name : email;

                        // Post to UI thread
                        if (tvSender.getHandler() != null) {
                            tvSender.getHandler().post(() ->
                                    tvSender.setText(display));
                        }
                    } else {
                        tvSender.getHandler().post(() ->
                                tvSender.setText("Unknown"));
                    }
                } catch (Exception e) {
                    Log.e("AdminAdapter", "Error parsing sender", e);
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e("AdminAdapter", "Failed to load sender", e);
            }
        });
    }

    @Override
    public int getItemCount() { return posts.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvMeta, tvDescription, tvSender;
        Button btnApprove, btnReject;

        VH(View v) {
            super(v);
            tvTitle       = v.findViewById(R.id.tvTitle);
            tvMeta        = v.findViewById(R.id.tvMeta);
            tvDescription = v.findViewById(R.id.tvDescription);
            tvSender      = v.findViewById(R.id.tvSender);
            btnApprove    = v.findViewById(R.id.btnApprove);
            btnReject     = v.findViewById(R.id.btnReject);
        }
    }
}