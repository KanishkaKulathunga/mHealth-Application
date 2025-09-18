package com.health;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "ChatActivity";
    private static final String FLASK_SERVER_URL = Session.url+"chat";

    // Unique session ID for this user's conversation.
    private String sessionId;

    // UI Components
    private RecyclerView recyclerView;
    private EditText messageInput;
    private Button sendButton;

    // Chat history and adapter for the RecyclerView
    private ChatAdapter chatAdapter;
    private List<ChatMessage> chatMessages = new ArrayList<>();

    // ExecutorService for background network tasks
    private ExecutorService executor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        // Generate a new unique session ID for this conversation.
        sessionId = UUID.randomUUID().toString();

        // Initialize UI components
        recyclerView = findViewById(R.id.chat_recycler_view);
        messageInput = findViewById(R.id.message_input);
        sendButton = findViewById(R.id.send_button);

        // Set up RecyclerView
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);
        chatAdapter = new ChatAdapter(chatMessages);
        recyclerView.setAdapter(chatAdapter);

        // Initialize ExecutorService for background tasks
        executor = Executors.newSingleThreadExecutor();

        // Set up the button click listener
        sendButton.setOnClickListener(v -> {
            String userMessage = messageInput.getText().toString().trim();
            if (!userMessage.isEmpty()) {
                // Add the user's message to the chat and send to the server
                addMessage(new ChatMessage(userMessage, ChatMessage.SENDER_USER));
                sendMessageToServer(userMessage);
                messageInput.setText("");
            }
        });
    }

    private void addMessage(ChatMessage message) {
        runOnUiThread(() -> {
            chatMessages.add(message);
            chatAdapter.notifyItemInserted(chatMessages.size() - 1);
            recyclerView.scrollToPosition(chatMessages.size() - 1);
        });
    }

    private void sendMessageToServer(String message) {
        executor.execute(() -> {
            try {
                // Build the JSON request body
                JSONObject jsonPayload = new JSONObject();
                jsonPayload.put("message", message);
                jsonPayload.put("session_id", sessionId);

                // Make the network request
                String responseJson = makePostRequest(jsonPayload.toString());

                // Parse the response and update the UI
                parseAndDisplayResult(responseJson);

            } catch (Exception e) {
                Log.e(TAG, "Error sending message", e);
                runOnUiThread(() -> addMessage(new ChatMessage("Error: Could not connect to the server.", ChatMessage.SENDER_BOT)));
            }
        });
    }

    private String makePostRequest(String jsonBody) throws IOException {
        URL url = new URL(FLASK_SERVER_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; utf-8");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        } finally {
            conn.disconnect();
        }

        return response.toString();
    }

    private void parseAndDisplayResult(String responseJson) {
        if (responseJson == null || responseJson.isEmpty()) {
            runOnUiThread(() -> addMessage(new ChatMessage("Error: No response from server.", ChatMessage.SENDER_BOT)));
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject(responseJson);
            String botResponseText = jsonObject.getString("response");
            runOnUiThread(() -> addMessage(new ChatMessage(botResponseText, ChatMessage.SENDER_BOT)));

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing JSON response", e);
            runOnUiThread(() -> addMessage(new ChatMessage("Error: Invalid response from server.", ChatMessage.SENDER_BOT)));
        }
    }

    // A simple data class to hold chat message info
    public static class ChatMessage {
        public static final int SENDER_USER = 1;
        public static final int SENDER_BOT = 2;

        public String message;
        public int sender;

        public ChatMessage(String message, int sender) {
            this.message = message;
            this.sender = sender;
        }
    }

    // RecyclerView Adapter
    public static class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {

        private List<ChatMessage> messages;

        public ChatAdapter(List<ChatMessage> messages) {
            this.messages = messages;
        }

        @Override
        public int getItemViewType(int position) {
            return messages.get(position).sender;
        }

        @Override
        public MessageViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            int layoutId = (viewType == ChatMessage.SENDER_USER) ? R.layout.item_user_message : R.layout.item_bot_message;
            View view = LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false);
            return new MessageViewHolder(view);
        }

        @Override
        public void onBindViewHolder(MessageViewHolder holder, int position) {
            ChatMessage message = messages.get(position);
            holder.messageTextView.setText(message.message);
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        public static class MessageViewHolder extends RecyclerView.ViewHolder {
            public TextView messageTextView;

            public MessageViewHolder(View itemView) {
                super(itemView);
                messageTextView = itemView.findViewById(R.id.message_text_view);
            }
        }
    }
}
