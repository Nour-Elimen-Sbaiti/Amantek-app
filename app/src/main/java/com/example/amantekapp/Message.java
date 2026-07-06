package com.example.amantekapp;

import com.google.gson.annotations.SerializedName;

public class Message {
    @SerializedName("id")
    public String id;

    @SerializedName("post_id")
    public long postId;

    @SerializedName("sender_id")
    public String senderId;

    @SerializedName("receiver_id")
    public String receiverId;

    @SerializedName("content")
    public String content;

    @SerializedName("created_at")
    public String createdAt;
}