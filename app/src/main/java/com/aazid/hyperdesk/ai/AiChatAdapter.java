package com.aazid.hyperdesk.ai;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.model.AiMessage;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AiChatAdapter extends RecyclerView.Adapter<AiChatAdapter.Holder> {

    public interface Listener {
        void onCopyMessage(AiMessage msg);
        void onSpeakMessage(AiMessage msg);
        void onSaveToNotes(AiMessage msg);
        void onCustomAction(AiMessage msg);
    }

    private final List<AiMessage> messages = new ArrayList<>();
    private final Listener listener;
    private String aiName = "HyperDesk AI";
    private int themeOverride = 0; // 0 = follow app, 1 = light, 2 = dark
    private final DateFormat timeFormat = DateFormat.getTimeInstance(DateFormat.SHORT);

    public AiChatAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setMessages(List<AiMessage> items) {
        messages.clear();
        if (items != null) {
            messages.addAll(items);
        }
        notifyDataSetChanged();
    }

    public void setAiName(String aiName) {
        this.aiName = (aiName == null || aiName.trim().isEmpty()) ? "HyperDesk AI" : aiName.trim();
        notifyDataSetChanged();
    }

    public void setThemeOverride(int themeOverride) {
        this.themeOverride = themeOverride;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ai_message, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AiMessage msg = messages.get(position);
        Context ctx = h.itemView.getContext();
        boolean isUser = AiMessage.ROLE_USER.equals(msg.role);
        boolean isError = AiMessage.ROLE_ERROR.equals(msg.role);

        int maxBubbleWidth = Math.max(dp(ctx, 200), (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.72f));
        h.tvBody.setMaxWidth(maxBubbleWidth);

        h.root.setGravity(isUser ? Gravity.END : Gravity.START);
        LinearLayout.LayoutParams bLp = (LinearLayout.LayoutParams) h.bubble.getLayoutParams();
        bLp.gravity = isUser ? Gravity.END : Gravity.START;
        h.bubble.setLayoutParams(bLp);

        if (isUser) {
            h.bubble.setBackgroundResource(R.drawable.bg_ai_bubble_user);
            h.tvSender.setVisibility(View.GONE);
            h.tvBody.setTextColor(Color.WHITE);
            h.tvTime.setTextColor(Color.argb(200, 255, 255, 255));
            h.btnCopy.setVisibility(View.GONE);
            h.btnSpeak.setVisibility(View.GONE);
            h.btnSaveNote.setVisibility(View.GONE);
            h.btnCustomAction.setVisibility(View.GONE);
        } else {
            applyBotBubbleStyle(ctx, h, isError);
            h.tvSender.setVisibility(View.VISIBLE);
            h.tvSender.setText(isError ? (aiName + " • Status") : aiName);
            h.btnCopy.setVisibility(View.VISIBLE);
            h.btnSpeak.setVisibility(isError ? View.GONE : View.VISIBLE);
            h.btnSaveNote.setVisibility(isError ? View.GONE : View.VISIBLE);

            if (msg.actionType != null && !msg.actionType.isEmpty() && msg.actionLabel != null && !msg.actionLabel.isEmpty()) {
                h.btnCustomAction.setVisibility(View.VISIBLE);
                h.btnCustomAction.setText(msg.actionLabel);
            } else {
                h.btnCustomAction.setVisibility(View.GONE);
            }
        }

        h.tvBody.setText(msg.text);
        h.tvTime.setText(timeFormat.format(new Date(msg.timestamp)));

        h.btnCopy.setOnClickListener(v -> {
            if (listener != null) listener.onCopyMessage(msg);
        });
        h.btnSpeak.setOnClickListener(v -> {
            if (listener != null) listener.onSpeakMessage(msg);
        });
        h.btnSaveNote.setOnClickListener(v -> {
            if (listener != null) listener.onSaveToNotes(msg);
        });
        h.btnCustomAction.setOnClickListener(v -> {
            if (listener != null) listener.onCustomAction(msg);
        });
    }

    private void applyBotBubbleStyle(Context ctx, Holder h, boolean isError) {
        if (themeOverride == 0 && !isError) {
            h.bubble.setBackgroundResource(R.drawable.bg_ai_bubble_bot);
            h.tvSender.setTextColor(ContextCompat.getColor(ctx, R.color.art_accent));
            h.tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.art_text_primary));
            h.tvTime.setTextColor(ContextCompat.getColor(ctx, R.color.art_text_secondary));
            return;
        }
        boolean dark = (themeOverride == 2) || (themeOverride == 0
                && (ctx.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadii(new float[]{
                dp(ctx, 16), dp(ctx, 16),
                dp(ctx, 16), dp(ctx, 16),
                dp(ctx, 16), dp(ctx, 16),
                dp(ctx, 4), dp(ctx, 4)
        });
        if (isError) {
            bg.setColor(dark ? Color.argb(235, 58, 22, 28) : Color.argb(245, 254, 242, 242));
            bg.setStroke(dp(ctx, 1), ContextCompat.getColor(ctx, R.color.art_danger));
            h.tvSender.setTextColor(ContextCompat.getColor(ctx, R.color.art_danger));
        } else if (dark) {
            bg.setColor(Color.argb(235, 30, 41, 59));
            bg.setStroke(dp(ctx, 1), Color.argb(60, 148, 163, 184));
            h.tvSender.setTextColor(Color.parseColor("#60CDFF"));
        } else {
            bg.setColor(Color.argb(245, 255, 255, 255));
            bg.setStroke(dp(ctx, 1), Color.argb(38, 15, 23, 42));
            h.tvSender.setTextColor(Color.parseColor("#0078D4"));
        }
        h.bubble.setBackground(bg);
        h.tvBody.setTextColor(dark ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A"));
        h.tvTime.setTextColor(dark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569"));
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final LinearLayout root;
        final LinearLayout bubble;
        final TextView tvSender;
        final TextView tvBody;
        final TextView tvTime;
        final TextView btnCopy;
        final TextView btnSpeak;
        final TextView btnSaveNote;
        final TextView btnCustomAction;

        Holder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.aiMsgRoot);
            bubble = itemView.findViewById(R.id.aiMsgBubble);
            tvSender = itemView.findViewById(R.id.tvAiMsgSender);
            tvBody = itemView.findViewById(R.id.tvAiMsgBody);
            tvTime = itemView.findViewById(R.id.tvAiMsgTime);
            btnCopy = itemView.findViewById(R.id.btnAiMsgCopy);
            btnSpeak = itemView.findViewById(R.id.btnAiMsgSpeak);
            btnSaveNote = itemView.findViewById(R.id.btnAiMsgSaveNote);
            btnCustomAction = itemView.findViewById(R.id.btnAiMsgCustomAction);
        }
    }
}
