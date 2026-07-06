package com.example.amantekapp;

import com.google.gson.annotations.SerializedName;

public class UserProfile {
    public String id;

    @SerializedName("display_name")  // ✅ fixed from "full_name"
    public String fullName;

    @SerializedName("student_id")
    public String studentId;

    public String email;

    @SerializedName("is_admin")
    public Boolean isAdmin;

    @SerializedName("is_banned")
    public Boolean isBanned;

    @SerializedName("created_at")
    public String createdAt;
}