package com.example.amantekapp;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DiffUtil;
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
import java.util.Objects;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class ClaimsReviewActivity extends AppCompatActivity {

    private RecyclerView recyclerClaims;
    private LinearLayout layoutEmpty;
    private String postId, token;
    private ClaimsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_claims_review);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F59E0B"));
        TextView tvBack = findViewById(R.id.tvBack);
        TextView tvPostTitle = findViewById(R.id.tvPostTitle);
        recyclerClaims = findViewById(R.id.recyclerClaims);
        layoutEmpty    = findViewById(R.id.layoutEmpty);

        postId    = getIntent().getStringExtra("post_id");
        String postTitle = getIntent().getStringExtra("post_title");
        token     = SessionManager.getToken(this);

        tvPostTitle.setText(postTitle != null ? postTitle : "");
        tvBack.setOnClickListener(v -> finish());

        adapter = new ClaimsAdapter(
                token,
                new ArrayList<>(),
                claim -> updateClaimStatus(claim, "accepted"),
                claim -> updateClaimStatus(claim, "declined")
        );
        recyclerClaims.setLayoutManager(new LinearLayoutManager(this));
        recyclerClaims.setAdapter(adapter);

        loadClaims();
    }

    private void loadClaims() {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/claims?post_id=eq." + postId
                        + "&order=created_at.desc")
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (Response r = response) {
                    ResponseBody responseBody = r.body();
                    String body = responseBody != null ? responseBody.string() : "[]";
                    Type listType = new TypeToken<List<Claim>>(){}.getType();
                    List<Claim> loadedClaims = new Gson().fromJson(body, listType);
                    
                    final List<Claim> finalClaims = loadedClaims != null ? loadedClaims : new ArrayList<>();
                    runOnUiThread(() -> {
                        if (finalClaims.isEmpty()) {
                            layoutEmpty.setVisibility(View.VISIBLE);
                            recyclerClaims.setVisibility(View.GONE);
                        } else {
                            layoutEmpty.setVisibility(View.GONE);
                            recyclerClaims.setVisibility(View.VISIBLE);
                            adapter.updateClaims(finalClaims);
                        }
                    });
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> Toast.makeText(
                        ClaimsReviewActivity.this,
                        "Network error: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updateClaimStatus(Claim claim, String status) {
        OkHttpClient client = new OkHttpClient();
        String json = "{\"status\":\"" + status + "\"}";
        RequestBody body = RequestBody.create(
                json, MediaType.parse("application/json"));

        Request request = new Request.Builder()
                .url(SupabaseClient.SUPABASE_URL
                        + "/rest/v1/claims?id=eq." + claim.id)
                .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (Response r = response) {
                    final boolean success = r.isSuccessful();
                    runOnUiThread(() -> {
                        if (success) {
                            int msgRes = "accepted".equals(status)
                                    ? R.string.claim_accepted_msg : R.string.claim_declined_msg;
                            Toast.makeText(ClaimsReviewActivity.this,
                                    msgRes, Toast.LENGTH_SHORT).show();
                            loadClaims();
                        } else {
                            Toast.makeText(ClaimsReviewActivity.this,
                                    R.string.failed_update_claim,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> Toast.makeText(
                        ClaimsReviewActivity.this,
                        "Network error: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }

    private static class ClaimsAdapter
            extends RecyclerView.Adapter<ClaimsAdapter.VH> {

        interface OnClaimAction {
            void onAction(Claim claim);
        }

        private List<Claim> mClaims;
        private final String mToken;
        private final OnClaimAction onAccept;
        private final OnClaimAction onDecline;

        ClaimsAdapter(String token,
                      List<Claim> claims,
                      OnClaimAction onAccept,
                      OnClaimAction onDecline) {
            this.mToken     = token;
            this.mClaims    = claims;
            this.onAccept   = onAccept;
            this.onDecline  = onDecline;
        }

        void updateClaims(List<Claim> newClaims) {
            DiffUtil.DiffResult result = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override
                public int getOldListSize() { return mClaims.size(); }
                @Override
                public int getNewListSize() { return newClaims.size(); }
                @Override
                public boolean areItemsTheSame(int oldPos, int newPos) {
                    return mClaims.get(oldPos).id == newClaims.get(newPos).id;
                }
                @Override
                public boolean areContentsTheSame(int oldPos, int newPos) {
                    Claim oldC = mClaims.get(oldPos);
                    Claim newC = newClaims.get(newPos);
                    return Objects.equals(oldC.status, newC.status) &&
                           Objects.equals(oldC.proofText, newC.proofText);
                }
            });
            this.mClaims = new ArrayList<>(newClaims);
            result.dispatchUpdatesTo(this);
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_claim, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Claim claim = mClaims.get(position);

            if (claim.createdAt != null && claim.createdAt.length() >= 10) {
                h.tvClaimDate.setText(claim.createdAt.substring(0, 10));
            }

            h.tvProof.setText(claim.proofText != null ? claim.proofText : "");

            switch (claim.status != null ? claim.status : "pending") {
                case "accepted":
                    h.tvStatus.setText(R.string.status_accepted);
                    h.tvStatus.setTextColor(
                            android.graphics.Color.parseColor("#22C55E"));
                    h.tvStatus.setBackgroundColor(
                            android.graphics.Color.parseColor("#F0FDF4"));
                    h.layoutButtons.setVisibility(View.GONE);
                    break;
                case "declined":
                    h.tvStatus.setText(R.string.status_declined);
                    h.tvStatus.setTextColor(
                            android.graphics.Color.parseColor("#EF4444"));
                    h.tvStatus.setBackgroundColor(
                            android.graphics.Color.parseColor("#FEF2F2"));
                    h.layoutButtons.setVisibility(View.GONE);
                    break;
                default:
                    h.tvStatus.setText(R.string.status_pending);
                    h.tvStatus.setTextColor(
                            android.graphics.Color.parseColor("#D97706"));
                    h.tvStatus.setBackgroundColor(
                            android.graphics.Color.parseColor("#FEF3C7"));
                    h.layoutButtons.setVisibility(View.VISIBLE);
                    break;
            }

            h.tvClaimantName.setText(R.string.loading);
            h.tvAvatar.setText("?");
            loadClaimantName(claim.claimantId, h.tvClaimantName, h.tvAvatar);

            h.btnAccept.setOnClickListener(v -> onAccept.onAction(claim));
            h.btnDecline.setOnClickListener(v -> onDecline.onAction(claim));
        }

        private void loadClaimantName(String userId,
                                      TextView tvName, TextView tvAvatar) {
            if (userId == null) {
                tvName.setText(R.string.unknown_user);
                tvAvatar.setText("?");
                return;
            }
            OkHttpClient client = new OkHttpClient();
            Request request = new Request.Builder()
                    .url(SupabaseClient.SUPABASE_URL
                            + "/rest/v1/profiles?id=eq." + userId
                            + "&select=display_name,email")
                    .addHeader("apikey", SupabaseClient.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer " + mToken)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onResponse(@NonNull Call call,
                                       @NonNull Response response)
                        throws IOException {
                    try (Response r = response) {
                        ResponseBody responseBody = r.body();
                        if (responseBody != null) {
                            String body = responseBody.string();
                            try {
                                JSONArray array = new JSONArray(body);
                                if (array.length() > 0) {
                                    JSONObject profile = array.getJSONObject(0);
                                    String name    = profile.optString("display_name", "");
                                    String email   = profile.optString("email", "User");
                                    String display = name.isEmpty() ? email : name;
                                    String initial = display.substring(0, 1).toUpperCase();
                                    tvName.post(() -> {
                                        tvName.setText(display);
                                        tvAvatar.setText(initial);
                                    });
                                }
                            } catch (Exception e) {
                                Log.e("ClaimsAdapter", "Parse error", e);
                            }
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull Call call,
                                      @NonNull IOException e) {
                    Log.e("ClaimsAdapter", "Failed", e);
                }
            });
        }

        @Override
        public int getItemCount() {
            return mClaims.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvAvatar, tvClaimantName, tvClaimDate,
                    tvStatus, tvProof;
            Button btnAccept, btnDecline;
            LinearLayout layoutButtons;

            VH(View v) {
                super(v);
                tvAvatar       = v.findViewById(R.id.tvAvatar);
                tvClaimantName = v.findViewById(R.id.tvClaimantName);
                tvClaimDate    = v.findViewById(R.id.tvClaimDate);
                tvStatus       = v.findViewById(R.id.tvStatus);
                tvProof        = v.findViewById(R.id.tvProof);
                btnAccept      = v.findViewById(R.id.btnAccept);
                btnDecline     = v.findViewById(R.id.btnDecline);
                layoutButtons  = v.findViewById(R.id.layoutButtons);
            }
        }
    }
}
