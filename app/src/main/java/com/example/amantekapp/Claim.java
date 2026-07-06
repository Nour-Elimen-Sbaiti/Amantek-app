package com.example.amantekapp;

import com.google.gson.annotations.SerializedName;

public class Claim {

    @SerializedName("id")
    public long id;

    @SerializedName("post_id")
    public long postId;

    @SerializedName("claimant_id")
    public String claimantId;

    @SerializedName("proof_text")
    public String proofText;

    @SerializedName("status")
    public String status;

    @SerializedName("created_at")
    public String createdAt;
}