package com.example.amantekapp;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SupabaseClient {

    // 🔴 Replace these with your actual Supabase values
    public static final String SUPABASE_URL = "https://fjpurybbdwisxkllddkw.supabase.co";
    public static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZqcHVyeWJiZHdpc3hrbGxkZGt3Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3Nzc5ODgzMjUsImV4cCI6MjA5MzU2NDMyNX0.6E2NHhoL2TpDixDOBpD4lb1ESjwpv0TgnBdEg3dyU-o";

    private static Retrofit retrofit = null;

    public static Retrofit getClient() {
        if (retrofit == null) {

            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(logging)
                    .addInterceptor(chain -> {
                        okhttp3.Request request = chain.request().newBuilder()
                                .addHeader("apikey", SUPABASE_ANON_KEY)
                                .addHeader("Authorization", "Bearer " + SUPABASE_ANON_KEY)
                                .addHeader("Content-Type", "application/json")
                                .addHeader("Prefer", "return=representation")
                                .build();
                        return chain.proceed(request);
                    })
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(SUPABASE_URL + "/")
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}
