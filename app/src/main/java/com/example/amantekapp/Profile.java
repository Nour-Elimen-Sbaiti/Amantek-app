package com.example.amantekapp;

import com.google.gson.annotations.SerializedName;

public class Profile {

    @SerializedName("id")
    public String id;

    @SerializedName("email")
    public String email;

    @SerializedName("display_name")
    public String displayName;

    @SerializedName("phone")
    public String phone;

    @SerializedName("created_at")
    public String createdAt;
}