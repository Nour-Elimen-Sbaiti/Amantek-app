package com.example.amantekapp;

import com.google.gson.annotations.SerializedName;

public class Post {
    @SerializedName("id")
    public String id;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("type")
    public String type; // "lost" or "found"

    @SerializedName("title")
    public String title;

    @SerializedName("category")
    public String category;

    @SerializedName("location")
    public String location;

    @SerializedName("description")
    public String description;

    @SerializedName("image_url")
    public String imageUrl;

    @SerializedName("is_resolved")
    public boolean isResolved;

    @SerializedName("created_at")
    public String createdAt;

    @SerializedName("status") // ✅ added — "pending", "approved", "rejected"
    public String status;
}