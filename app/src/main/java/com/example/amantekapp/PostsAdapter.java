package com.example.amantekapp;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class PostsAdapter extends RecyclerView.Adapter<PostsAdapter.PostViewHolder> {

    private List<Post> posts;
    private OnPostClickListener listener;

    public PostsAdapter(List<Post> posts, OnPostClickListener listener) {
        this.posts    = posts;
        this.listener = listener;
    }

    public void updatePosts(List<Post> newPosts) {
        this.posts = newPosts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);

        holder.tvTitle.setText(post.title);
        holder.tvCategory.setText("📦 " + post.category);
        holder.tvLocation.setText("📍 " + post.location);

        // Badge
        if ("lost".equals(post.type)) {
            holder.tvBadge.setText("LOST");
            holder.tvBadge.getBackground().setTint(Color.parseColor("#E53935"));
        } else {
            holder.tvBadge.setText("FOUND");
            holder.tvBadge.getBackground().setTint(Color.parseColor("#43A047"));
        }

        // Date
        if (post.createdAt != null && post.createdAt.length() >= 10) {
            holder.tvDate.setText(post.createdAt.substring(0, 10));
        }

        // ✅ Show image if available
        if (post.imageUrl != null && !post.imageUrl.isEmpty()) {
            holder.ivPostImage.setVisibility(View.VISIBLE);
            Glide.with(holder.itemView.getContext())
                    .load(post.imageUrl)
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(holder.ivPostImage);
        } else {
            holder.ivPostImage.setVisibility(View.GONE);
        }

        // ✅ Show resolved badge
        if (post.isResolved) {
            holder.tvResolved.setVisibility(View.VISIBLE);
        } else {
            holder.tvResolved.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onPostClick(post);
        });
    }

    @Override
    public int getItemCount() {
        return posts != null ? posts.size() : 0;
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView tvBadge, tvTitle, tvCategory, tvLocation, tvDate, tvResolved;
        ImageView ivPostImage;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBadge    = itemView.findViewById(R.id.tvBadge);
            tvTitle    = itemView.findViewById(R.id.tvTitle);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvDate     = itemView.findViewById(R.id.tvDate);
            tvResolved = itemView.findViewById(R.id.tvResolved);
            ivPostImage = itemView.findViewById(R.id.ivPostImage);
        }
    }

    public interface OnPostClickListener {
        void onPostClick(Post post);
    }
}