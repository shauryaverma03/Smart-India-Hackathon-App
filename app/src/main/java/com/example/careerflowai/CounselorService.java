package com.example.careerflowai;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class CounselorService {

    public interface BotCallback {
        void onResponseChunk(String chunk); // For streaming updates
        void onError(Exception e);
        void onComplete();
    }

    // Replace with your actual endpoint if needed
    private static final String API_URL = "https://sachin21112004-dreamflow-ai.hf.space/counsel";

    public static void sendBotRequest(String userInput, String sessionId, BotCallback callback) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            Handler mainHandler = new Handler(Looper.getMainLooper());
            try {
                URL url = new URL(API_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                JSONObject body = new JSONObject();
                body.put("query", userInput);
                body.put("session_id", sessionId);

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes());
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                if (responseCode != 200) {
                    Exception ex = new Exception("HTTP error: " + responseCode);
                    mainHandler.post(() -> {
                        callback.onError(ex);
                        callback.onComplete();
                    });
                    return;
                }

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String inputLine;
                // For streaming, call onResponseChunk for each line
                while ((inputLine = in.readLine()) != null) {
                    String chunk = inputLine;
                    mainHandler.post(() -> callback.onResponseChunk(chunk));
                }
                in.close();

                // Notify completion on main thread
                mainHandler.post(callback::onComplete);

            } catch (Exception e) {
                mainHandler.post(() -> {
                    callback.onError(e);
                    callback.onComplete();
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }
}