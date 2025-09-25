package com.example.careerflowai;

import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;
import java.util.regex.Matcher; // <-- NEW IMPORT
import java.util.regex.Pattern; // <-- NEW IMPORT

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private List<Message> messages;
    private boolean showThinking;

    public ChatAdapter(List<Message> messages) {
        this.messages = messages;
    }

    public void setShowThinking(boolean show) {
        showThinking = show;
        notifyDataSetChanged();
    }

    private static final int VIEW_TYPE_USER = 0;
    private static final int VIEW_TYPE_BOT = 1;
    private static final int VIEW_TYPE_THINKING = 2;

    @Override
    public int getItemViewType(int position) {
        if (position == messages.size() && showThinking) return VIEW_TYPE_THINKING;
        return messages.get(position).getSender() == Message.Sender.USER ? VIEW_TYPE_USER : VIEW_TYPE_BOT;
    }

    @Override
    public int getItemCount() {
        return messages.size() + (showThinking ? 1 : 0);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_USER) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_user, parent, false);
            return new UserMessageViewHolder(v);
        } else if (viewType == VIEW_TYPE_BOT) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_bot, parent, false);
            return new BotMessageViewHolder(v);
        } else {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_thinking, parent, false);
            return new ThinkingViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (position < messages.size()) {
            Message message = messages.get(position);
            if (holder instanceof UserMessageViewHolder) {
                UserMessageViewHolder userHolder = (UserMessageViewHolder) holder;
                userHolder.messageText.setText(message.getText());

                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                String name = user != null && user.getDisplayName() != null ? user.getDisplayName() : "U";
                String photoUrl = user != null && user.getPhotoUrl() != null ? user.getPhotoUrl().toString() : null;

                if (photoUrl != null) {
                    userHolder.avatarInitial.setVisibility(View.GONE);
                    userHolder.avatar.setVisibility(View.VISIBLE);
                    Glide.with(holder.itemView.getContext())
                            .load(photoUrl)
                            .circleCrop()
                            .into(userHolder.avatar);
                } else {
                    userHolder.avatar.setImageResource(0);
                    userHolder.avatar.setVisibility(View.GONE);
                    userHolder.avatarInitial.setText(name.substring(0, 1).toUpperCase());
                    userHolder.avatarInitial.setVisibility(View.VISIBLE);
                }

            } else if (holder instanceof BotMessageViewHolder) {
                BotMessageViewHolder botHolder = (BotMessageViewHolder) holder;

                // ------------------- NEW FIX V4 (HTML with Colored Bold) -------------------

                String rawText = message.getText();

                // Define the color you want for bolded text (matching your website's purple/blue)
                // This is a common purple color; you might need to adjust the hex code
                // to match your exact website color.
                String highlightColorHex = "#673AB7"; // Or a similar color like #7B1FA2, #512DA8

                // 1. Convert custom formatting to HTML with colored bold tags
                String processedHtml = rawText;

                // Add newlines before bullet points (e.g., ".* ", "?* ", ")* ")
                // Using a regex to catch any punctuation or space before an asterisk
                processedHtml = Pattern.compile("([\\.\\?\\)\\s])\\*\\*", Pattern.CASE_INSENSITIVE).matcher(processedHtml)
                        .replaceAll("$1<br><br>• <b><font color=\"" + highlightColorHex + "\">");

                // Add newlines before specific questions/topics that seem to be headers
                processedHtml = processedHtml
                        .replaceAll("Why is Data Science Important\\?", "<br><br><b><font color=\"" + highlightColorHex + "\">Why is Data Science Important?</font></b><br>")
                        .replaceAll("To help me tailor the information to your specific needs, could you tell me what aspect of data science interests you the most\\? For instance:", "<br><br>To help me tailor the information to your specific needs, could you tell me what aspect of data science interests you the most? For instance:<br>");


                // Close remaining bold tags if not already closed by the next formatting
                processedHtml = processedHtml.replaceAll("\\*\\*", "</font></b>");

                // Add newlines for specific list items/sections that might not be caught by the bullet point regex
                processedHtml = processedHtml
                        .replaceAll("enabling:", "enabling:<br><br>• "); // For "enabling:* **Better Decision-Making**"

                // 2. Set line spacing for better readability
                botHolder.messageText.setLineSpacing(10f, 1.15f);

                // 3. Use Android's built-in HTML renderer
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    botHolder.messageText.setText(Html.fromHtml(processedHtml, Html.FROM_HTML_MODE_COMPACT));
                } else {
                    botHolder.messageText.setText(Html.fromHtml(processedHtml));
                }

                // 4. Make links clickable
                botHolder.messageText.setMovementMethod(LinkMovementMethod.getInstance());

                // ---------------- END OF FIX -------------------
            }
        } else if (holder instanceof ThinkingViewHolder) {
            ((ThinkingViewHolder) holder).start();
        }
    }

    static class UserMessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        ImageView avatar;
        TextView avatarInitial;
        UserMessageViewHolder(View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.text_message_user);
            avatar = itemView.findViewById(R.id.avatar_user);
            avatarInitial = itemView.findViewById(R.id.avatar_initial);
        }
    }

    static class BotMessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        ImageView avatar;
        BotMessageViewHolder(View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.text_message_bot);
            avatar = itemView.findViewById(R.id.avatar_bot);
        }
    }

    static class ThinkingViewHolder extends RecyclerView.ViewHolder {
        View dot1, dot2, dot3;
        Handler handler = new Handler(Looper.getMainLooper());
        int frame = 0;
        boolean running = false;

        ThinkingViewHolder(View itemView) {
            super(itemView);
            dot1 = itemView.findViewById(R.id.dot1);
            dot2 = itemView.findViewById(R.id.dot2);
            dot3 = itemView.findViewById(R.id.dot3);
        }

        void start() {
            running = true;
            animate();
        }

        void animate() {
            if (!running) return;
            dot1.setAlpha(frame == 0 ? 1f : 0.3f);
            dot2.setAlpha(frame == 1 ? 1f : 0.3f);
            dot3.setAlpha(frame == 2 ? 1f : 0.3f);
            frame = (frame + 1) % 3;
            handler.postDelayed(this::animate, 350);
        }
    }
}