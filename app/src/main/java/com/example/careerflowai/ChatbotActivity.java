package com.example.careerflowai;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

public class ChatbotActivity extends AppCompatActivity {
    private EditText chatInput;
    private Button sendButton;
    private ImageView menuIcon;
    private TextView errorMessage;
    private DrawerLayout drawerLayout;
    private RecyclerView chatHistoryRecyclerView;
    private Button newChatButton;

    private RecyclerView recyclerViewMessages;
    private ChatAdapter chatAdapter;
    private List<Message> messages = new ArrayList<>();

    private final String CHAT_HISTORY_KEY = "chat_history";
    private List<String> chatHistoryList = new ArrayList<>();
    private SharedPreferences prefs;
    private ChatHistoryAdapter historyAdapter;

    private boolean botThinking = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);

        drawerLayout = findViewById(R.id.drawerLayout);
        menuIcon = findViewById(R.id.menuIcon);
        chatInput = findViewById(R.id.chatInput);
        sendButton = findViewById(R.id.sendButton);
        errorMessage = findViewById(R.id.errorMessage);
        chatHistoryRecyclerView = findViewById(R.id.chatHistoryRecyclerView);
        newChatButton = findViewById(R.id.newChatButton);
        recyclerViewMessages = findViewById(R.id.recyclerViewMessages);

        chatAdapter = new ChatAdapter(messages);
        recyclerViewMessages.setAdapter(chatAdapter);
        recyclerViewMessages.setLayoutManager(new LinearLayoutManager(this));

        messages.add(new Message("Welcome to CareerFlow AI! Share your skills and interests, and let's find your dream job together.", Message.Sender.BOT));
        chatAdapter.notifyItemInserted(messages.size() - 1);
        recyclerViewMessages.scrollToPosition(messages.size() - 1);

        prefs = getSharedPreferences("chatbot_prefs", MODE_PRIVATE);
        chatHistoryList = new ArrayList<>(prefs.getStringSet(CHAT_HISTORY_KEY, new HashSet<>()));
        if (chatHistoryList.size() > 15) {
            chatHistoryList = chatHistoryList.subList(0, 15);
        }

        historyAdapter = new ChatHistoryAdapter(chatHistoryList, chatTitle -> {
            Toast.makeText(this, "Clicked: " + chatTitle, Toast.LENGTH_SHORT).show();
            drawerLayout.closeDrawer(Gravity.START);
        });
        chatHistoryRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatHistoryRecyclerView.setAdapter(historyAdapter);

        menuIcon.setOnClickListener(v -> drawerLayout.openDrawer(Gravity.START));

        newChatButton.setOnClickListener(v -> {
            chatInput.setText("");
            messages.clear();
            messages.add(new Message("Welcome to CareerFlow AI! Share your skills and interests, and let's find your dream job together.", Message.Sender.BOT));
            chatAdapter.notifyDataSetChanged();
            recyclerViewMessages.scrollToPosition(messages.size() - 1);
            Toast.makeText(this, "Started new chat", Toast.LENGTH_SHORT).show();
            drawerLayout.closeDrawer(Gravity.START);
        });

        sendButton.setOnClickListener(v -> {
            String message = chatInput.getText().toString().trim();
            if (!message.isEmpty()) {
                Message userMsg = new Message(message, Message.Sender.USER);
                messages.add(userMsg);
                chatAdapter.notifyItemInserted(messages.size() - 1);
                recyclerViewMessages.scrollToPosition(messages.size() - 1);
                chatInput.setText("");
                errorMessage.setVisibility(TextView.GONE);

                addToChatHistory(message);

                showBotThinking(true);

                String sessionId = "default-session";
                CounselorService.sendBotRequest(message, sessionId, new CounselorService.BotCallback() {
                    Handler mainHandler = new Handler(Looper.getMainLooper());
                    StringBuilder botReply = new StringBuilder();

                    @Override
                    public void onResponseChunk(String chunk) {
                        mainHandler.post(() -> {
                            showBotThinking(false);
                            if (!messages.isEmpty() && messages.get(messages.size()-1).getSender() == Message.Sender.BOT) {
                                Message lastBot = messages.get(messages.size()-1);
                                lastBot.setText(botReply.append(chunk).toString());
                                chatAdapter.notifyItemChanged(messages.size()-1);
                            } else {
                                botReply.append(chunk);
                                Message botMsg = new Message(botReply.toString(), Message.Sender.BOT);
                                messages.add(botMsg);
                                chatAdapter.notifyItemInserted(messages.size() - 1);
                            }
                            recyclerViewMessages.scrollToPosition(messages.size() - 1);
                        });
                    }

                    @Override
                    public void onError(Exception e) {
                        mainHandler.post(() -> {
                            showBotThinking(false);
                            Toast.makeText(ChatbotActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onComplete() {
                        mainHandler.post(() -> showBotThinking(false));
                    }
                });
            } else {
                errorMessage.setVisibility(TextView.VISIBLE);
            }
        });
    }

    private void showBotThinking(boolean show) {
        botThinking = show;
        chatAdapter.setShowThinking(show);
        recyclerViewMessages.scrollToPosition(chatAdapter.getItemCount() - 1);
    }

    private void addToChatHistory(String message) {
        String summary = message.split("\n")[0].trim();
        if (summary.length() > 40) summary = summary.substring(0, 37) + "...";

        LinkedList<String> temp = new LinkedList<>(chatHistoryList);
        temp.remove(summary);
        temp.addFirst(summary);
        while (temp.size() > 15) temp.removeLast();
        chatHistoryList = new ArrayList<>(temp);

        Set<String> set = new HashSet<>(chatHistoryList);
        prefs.edit().putStringSet(CHAT_HISTORY_KEY, set).apply();

        historyAdapter = new ChatHistoryAdapter(chatHistoryList, chatTitle -> {
            Toast.makeText(this, "Clicked: " + chatTitle, Toast.LENGTH_SHORT).show();
            drawerLayout.closeDrawer(Gravity.START);
        });
        chatHistoryRecyclerView.setAdapter(historyAdapter);
    }
}