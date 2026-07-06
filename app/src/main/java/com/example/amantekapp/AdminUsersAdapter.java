package com.example.amantekapp;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class AdminUsersAdapter extends RecyclerView.Adapter<AdminUsersAdapter.VH> {

    public interface OnBanListener {
        void onToggleBan(UserProfile user);
    }

    private List<UserProfile> users;
    private final OnBanListener listener;

    public AdminUsersAdapter(List<UserProfile> users, OnBanListener listener) {
        this.users    = users;
        this.listener = listener;
    }

    public void updateUsers(List<UserProfile> newUsers) {
        this.users = newUsers;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_user, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        UserProfile u = users.get(position);
        boolean banned = Boolean.TRUE.equals(u.isBanned);

        h.tvName.setText(u.fullName != null ? u.fullName : "Unknown");
        h.tvEmail.setText(u.email != null ? u.email : "");
        h.tvStatus.setText(banned ? "🚫 Banned" : "✅ Active");
        h.tvStatus.setTextColor(Color.parseColor(banned ? "#EF4444" : "#22C55E"));

        h.btnBan.setText(banned ? "Unban" : "Ban");
        h.btnBan.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor(banned ? "#22C55E" : "#EF4444")));
        h.btnBan.setOnClickListener(v -> listener.onToggleBan(u));
    }

    @Override
    public int getItemCount() { return users.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvStatus;
        Button btnBan;
        VH(View v) {
            super(v);
            tvName   = v.findViewById(R.id.tvName);
            tvEmail  = v.findViewById(R.id.tvEmail);
            tvStatus = v.findViewById(R.id.tvStatus);
            btnBan   = v.findViewById(R.id.btnBan);
        }
    }
}