package com.aazid.hyperdesk.ai;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.aazid.hyperdesk.AppManager;
import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.model.AiMessage;
import com.aazid.hyperdesk.model.AiSession;
import com.aazid.hyperdesk.utils.ClipboardHelper;
import com.aazid.hyperdesk.utils.ConfigManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Shared controller powering HyperDesk AI Assistant in both the Glassmorphism Desktop panel
 * and the WindowManager floating window.
 */
public class AiAssistantController {

    public interface HostBridge {
        AiCommandExecutor.CommandHost getCommandHost();
        void requestClosePanel();
        void requestPopoutToWindow(String draftText);
        void requestOpenAiSettings();
        void requestMicPermissionAndListen(Runnable onGranted);
        void launchFallbackSpeechIntent(Intent intent);
    }

    private static final String[] QUICK_COMMANDS = {
            "/help", "/device", "/apps", "/settings", "/theme", "/time", "/about", "/clear"
    };

    private final Context context;
    private final View rootView;
    private final ConfigManager config;
    private final AppManager appManager;
    private final HostBridge hostBridge;
    private final AiApiClient apiClient = new AiApiClient();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AiOrbView orbHeader;
    private AiOrbView orbStatus;
    private TextView tvTitle;
    private TextView tvConnectionStatus;
    private TextView tvStatusLabel;
    private View statusStrip;
    private View historyDrawer;
    private TextView tvHistoryHeading;
    private LinearLayout historyListContainer;
    private LinearLayout quickCommandBar;
    private LinearLayout inputBar;
    private View headerDivider;
    private RecyclerView rvMessages;
    private EditText etInput;
    private ImageButton btnVoiceToggle;
    private ImageButton btnNewChat;
    private ImageButton btnHistory;
    private ImageButton btnClearChat;
    private ImageButton btnPopout;
    private ImageButton btnSettings;
    private ImageButton btnClose;
    private ImageButton btnMic;
    private ImageButton btnSend;

    private AiChatAdapter adapter;
    private AiVoiceController voiceController;
    private List<AiSession> sessions = new ArrayList<>();
    private AiSession activeSession;
    private boolean busy = false;
    private Runnable typingRunnable;

    public AiAssistantController(Context context,
                                 View rootView,
                                 ConfigManager config,
                                 AppManager appManager,
                                 HostBridge hostBridge,
                                 boolean allowPopout,
                                 boolean allowCloseButton) {
        this.context = context;
        this.rootView = rootView;
        this.config = config;
        this.appManager = appManager;
        this.hostBridge = hostBridge;

        bindViews(allowPopout, allowCloseButton);
        initVoice();
        loadOrCreateSessions();
        bindEvents();
        buildQuickCommandChips();
        refreshThemeAndConfig();
    }

    private void bindViews(boolean allowPopout, boolean allowCloseButton) {
        orbHeader = rootView.findViewById(R.id.aiOrbHeader);
        orbStatus = rootView.findViewById(R.id.aiOrbStatus);
        tvTitle = rootView.findViewById(R.id.tvAiHeaderTitle);
        tvConnectionStatus = rootView.findViewById(R.id.tvAiConnectionStatus);
        tvStatusLabel = rootView.findViewById(R.id.tvAiStatusLabel);
        statusStrip = rootView.findViewById(R.id.aiStatusStrip);
        historyDrawer = rootView.findViewById(R.id.aiHistoryDrawer);
        tvHistoryHeading = rootView.findViewById(R.id.tvAiHistoryHeading);
        historyListContainer = rootView.findViewById(R.id.aiHistoryListContainer);
        quickCommandBar = rootView.findViewById(R.id.aiQuickCommandBar);
        inputBar = rootView.findViewById(R.id.aiInputBar);
        headerDivider = rootView.findViewById(R.id.aiHeaderDivider);
        rvMessages = rootView.findViewById(R.id.rvAiMessages);
        etInput = rootView.findViewById(R.id.etAiInput);
        btnVoiceToggle = rootView.findViewById(R.id.btnAiVoiceToggle);
        btnNewChat = rootView.findViewById(R.id.btnAiNewChat);
        btnHistory = rootView.findViewById(R.id.btnAiHistory);
        btnClearChat = rootView.findViewById(R.id.btnAiClearChat);
        btnPopout = rootView.findViewById(R.id.btnAiPopout);
        btnSettings = rootView.findViewById(R.id.btnAiSettings);
        btnClose = rootView.findViewById(R.id.btnAiClose);
        btnMic = rootView.findViewById(R.id.btnAiMic);
        btnSend = rootView.findViewById(R.id.btnAiSend);

        btnPopout.setVisibility(allowPopout ? View.VISIBLE : View.GONE);
        btnClose.setVisibility(allowCloseButton ? View.VISIBLE : View.GONE);

        LinearLayoutManager lm = new LinearLayoutManager(context);
        lm.setStackFromEnd(true);
        rvMessages.setLayoutManager(lm);

        adapter = new AiChatAdapter(new AiChatAdapter.Listener() {
            @Override
            public void onCopyMessage(AiMessage msg) {
                ClipboardHelper.getInstance().copyText(context, msg.text);
            }

            @Override
            public void onSpeakMessage(AiMessage msg) {
                if (!config.isAiVoiceEnabled()) {
                    Toast.makeText(context, R.string.ai_voice_muted_toast, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (voiceController != null) {
                    voiceController.updatePreferences(config.getAiLanguage(), config.getAiVoiceProfile());
                    voiceController.speak(msg.text);
                }
            }

            @Override
            public void onSaveToNotes(AiMessage msg) {
                saveAnswerToNotes(msg.text);
            }

            @Override
            public void onCustomAction(AiMessage msg) {
                if (AiMessage.ACTION_OPEN_AI_SETTINGS.equals(msg.actionType) && hostBridge != null) {
                    hostBridge.requestOpenAiSettings();
                }
            }
        });
        rvMessages.setAdapter(adapter);
    }

    private void initVoice() {
        voiceController = new AiVoiceController(context, new AiVoiceController.Listener() {
            @Override
            public void onListeningStarted() {
                mainHandler.post(() -> {
                    setOrbStates(AiOrbView.State.LISTENING);
                    statusStrip.setVisibility(View.VISIBLE);
                    tvStatusLabel.setText(isEnglish() ? R.string.ai_status_listening_en : R.string.ai_status_listening_id);
                    btnMic.setAlpha(1f);
                });
            }

            @Override
            public void onRmsChanged(float rmsDb) {
                mainHandler.post(() -> {
                    if (orbHeader != null) orbHeader.setVoiceLevel(rmsDb);
                    if (orbStatus != null) orbStatus.setVoiceLevel(rmsDb);
                });
            }

            @Override
            public void onPartialTranscript(String text) {
                mainHandler.post(() -> {
                    if (text != null && !text.trim().isEmpty()) {
                        etInput.setText(text);
                        etInput.setSelection(etInput.getText().length());
                    }
                });
            }

            @Override
            public void onFinalTranscript(String text) {
                mainHandler.post(() -> {
                    if (text != null && !text.trim().isEmpty()) {
                        etInput.setText(text);
                        etInput.setSelection(etInput.getText().length());
                        submitInput();
                    }
                });
            }

            @Override
            public void onVoiceError(String message) {
                mainHandler.post(() -> {
                    setOrbStates(busy ? AiOrbView.State.THINKING : AiOrbView.State.IDLE);
                    if (!busy) {
                        statusStrip.setVisibility(View.GONE);
                    }
                    if (message != null && !message.isEmpty()) {
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onListeningStopped() {
                mainHandler.post(() -> {
                    if (!busy) {
                        setOrbStates(AiOrbView.State.IDLE);
                        statusStrip.setVisibility(View.GONE);
                    }
                });
            }

            @Override
            public void onSpeakingStarted() {
                mainHandler.post(() -> setOrbStates(AiOrbView.State.SPEAKING));
            }

            @Override
            public void onSpeakingFinished() {
                mainHandler.post(() -> {
                    if (!busy && (voiceController == null || !voiceController.isListening())) {
                        setOrbStates(AiOrbView.State.IDLE);
                    }
                });
            }
        });
    }

    private void bindEvents() {
        btnSend.setOnClickListener(v -> submitInput());
        etInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitInput();
                return true;
            }
            return false;
        });

        btnMic.setOnClickListener(v -> toggleVoiceInput());

        btnVoiceToggle.setOnClickListener(v -> {
            boolean next = !config.isAiVoiceEnabled();
            config.setAiVoiceEnabled(next);
            if (!next && voiceController != null) {
                voiceController.stopSpeaking();
            }
            updateVoiceIcon();
            Toast.makeText(context,
                    next ? R.string.ai_voice_enabled_toast : R.string.ai_voice_muted_toast,
                    Toast.LENGTH_SHORT).show();
        });

        btnNewChat.setOnClickListener(v -> startNewSession());

        btnHistory.setOnClickListener(v -> {
            if (historyDrawer.getVisibility() == View.VISIBLE) {
                historyDrawer.setVisibility(View.GONE);
            } else {
                renderHistoryDrawer();
                historyDrawer.setVisibility(View.VISIBLE);
            }
        });

        rootView.findViewById(R.id.btnAiDeleteAllHistory).setOnClickListener(v -> {
            config.clearAllAiHistory();
            sessions.clear();
            startNewSession();
            historyDrawer.setVisibility(View.GONE);
            Toast.makeText(context, R.string.ai_history_cleared_toast, Toast.LENGTH_SHORT).show();
        });

        btnClearChat.setOnClickListener(v -> clearCurrentSession());

        btnPopout.setOnClickListener(v -> {
            if (hostBridge != null) {
                String draft = etInput.getText() != null ? etInput.getText().toString() : "";
                hostBridge.requestPopoutToWindow(draft);
            }
        });

        btnSettings.setOnClickListener(v -> {
            if (hostBridge != null) {
                hostBridge.requestOpenAiSettings();
            }
        });

        btnClose.setOnClickListener(v -> {
            if (hostBridge != null) {
                hostBridge.requestClosePanel();
            }
        });
    }

    private void buildQuickCommandChips() {
        quickCommandBar.removeAllViews();
        for (String cmd : QUICK_COMMANDS) {
            TextView chip = new TextView(context);
            chip.setText(cmd);
            chip.setTextSize(11.5f);
            chip.setPadding(dp(10), dp(5), dp(10), dp(5));
            chip.setBackgroundResource(R.drawable.bg_button_subtle);
            chip.setTextColor(ContextCompat.getColor(context, R.color.art_accent));
            chip.setClickable(true);
            chip.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dp(6));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                etInput.setText(cmd);
                submitInput();
            });
            quickCommandBar.addView(chip);
        }
    }

    private void loadOrCreateSessions() {
        sessions = config.loadAiSessions();
        String activeId = config.getActiveAiSessionId();
        activeSession = null;
        if (activeId != null && !activeId.isEmpty()) {
            for (AiSession s : sessions) {
                if (activeId.equals(s.id)) {
                    activeSession = s;
                    break;
                }
            }
        }
        if (activeSession == null) {
            if (!sessions.isEmpty()) {
                activeSession = sessions.get(0);
            } else {
                activeSession = createWelcomeSession();
                sessions.add(0, activeSession);
                persistSessions();
            }
        }
        renderMessages();
    }

    private AiSession createWelcomeSession() {
        AiSession session = AiSession.createNew(isEnglish() ? "New Chat" : "Obrolan Baru");
        String aiName = config.getAiName();
        String welcome = isEnglish()
                ? "Hello! I am " + aiName + " by AlfaDesk Team.\nAsk me questions, get coding help (HTML, CSS, JS, Java, Kotlin, C#), summarize text, or use quick commands like /help, /device, /apps, and /settings."
                : "Halo! Saya " + aiName + " dari AlfaDesk Team.\nTanyakan apa saja, minta bantuan coding (HTML, CSS, JS, Java, Kotlin, C#), ringkas teks, atau gunakan perintah cepat seperti /help, /device, /apps, dan /settings.";
        session.messages.add(new AiMessage(AiMessage.ROLE_ASSISTANT, welcome));
        return session;
    }

    public void startNewSession() {
        cancelTypingAnimation();
        busy = false;
        setOrbStates(AiOrbView.State.IDLE);
        statusStrip.setVisibility(View.GONE);
        activeSession = createWelcomeSession();
        sessions.add(0, activeSession);
        if (sessions.size() > 20) {
            sessions = new ArrayList<>(sessions.subList(0, 20));
        }
        persistSessions();
        renderMessages();
        historyDrawer.setVisibility(View.GONE);
    }

    public void clearCurrentSession() {
        cancelTypingAnimation();
        busy = false;
        setOrbStates(AiOrbView.State.IDLE);
        statusStrip.setVisibility(View.GONE);
        if (activeSession == null) {
            startNewSession();
            return;
        }
        activeSession.messages.clear();
        activeSession.title = isEnglish() ? "New Chat" : "Obrolan Baru";
        activeSession.updatedAt = System.currentTimeMillis();
        activeSession.messages.add(new AiMessage(AiMessage.ROLE_ASSISTANT,
                isEnglish() ? "Chat cleared. How can I help?" : "Chat dibersihkan. Ada yang bisa saya bantu?"));
        persistSessions();
        renderMessages();
    }

    public void submitExternalPrompt(String prompt, boolean autoSend) {
        if (prompt == null || prompt.trim().isEmpty()) return;
        etInput.setText(prompt.trim());
        etInput.setSelection(etInput.getText().length());
        if (autoSend) {
            submitInput();
        }
    }

    public void onVoiceTranscriptFromActivity(String transcript) {
        if (transcript == null || transcript.trim().isEmpty()) return;
        etInput.setText(transcript.trim());
        etInput.setSelection(etInput.getText().length());
        submitInput();
    }

    public void triggerVoiceInput() {
        toggleVoiceInput();
    }

    private void toggleVoiceInput() {
        if (voiceController == null) return;
        if (voiceController.isListening()) {
            voiceController.stopListening();
            return;
        }
        if (!voiceController.hasAudioPermission()) {
            if (hostBridge != null) {
                hostBridge.requestMicPermissionAndListen(this::beginListeningNow);
            } else {
                Toast.makeText(context, R.string.ai_mic_permission_needed, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        beginListeningNow();
    }

    private void beginListeningNow() {
        if (voiceController == null) return;
        boolean started = voiceController.startListening(config.getAiLanguage());
        if (!started && hostBridge != null) {
            Intent fallback = voiceController.buildFallbackRecognizerIntent(config.getAiLanguage());
            hostBridge.launchFallbackSpeechIntent(fallback);
        }
    }

    public void submitInput() {
        if (busy) return;
        String text = etInput.getText() != null ? etInput.getText().toString().trim() : "";
        if (text.isEmpty()) return;

        if (voiceController != null && voiceController.isListening()) {
            voiceController.stopListening();
        }
        etInput.setText("");
        historyDrawer.setVisibility(View.GONE);

        if (activeSession == null) {
            loadOrCreateSessions();
        }

        // First check quick slash commands or local HyperDesk system controls
        AiCommandExecutor.CommandHost cmdHost = hostBridge != null ? hostBridge.getCommandHost() : null;
        AiCommandExecutor.CommandOutcome outcome = AiCommandExecutor.tryExecute(
                context, config, appManager, cmdHost, text);

        if (outcome.clearTriggered) {
            clearCurrentSession();
            return;
        }

        appendUserMessage(text);

        if (outcome.handled) {
            deliverAssistantReply(outcome.responseText, outcome.shouldSpeak, false);
            return;
        }

        // Real configurable AI API request — never generate fake AI responses offline or without key
        String endpoint = config.getAiEndpoint();
        String apiKey = config.getAiApiKey();
        String model = config.getAiModel();
        String aiName = config.getAiName();
        String lang = config.getAiLanguage();

        busy = true;
        btnSend.setEnabled(false);
        setOrbStates(AiOrbView.State.THINKING);
        statusStrip.setVisibility(View.VISIBLE);
        tvStatusLabel.setText(isEnglish() ? R.string.ai_status_thinking_en : R.string.ai_status_thinking_id);

        List<AiMessage> snapshot = new ArrayList<>(activeSession.messages);
        apiClient.sendChat(context, endpoint, apiKey, model, aiName, lang, snapshot, text, result -> {
            busy = false;
            btnSend.setEnabled(true);
            statusStrip.setVisibility(View.GONE);
            setOrbStates(AiOrbView.State.IDLE);
            updateConnectionStatusLine();

            if (result.success) {
                deliverAssistantReply(result.text, config.isAiAutoSpeak(), true);
            } else {
                handleApiFailure(result);
            }
        });
    }

    private void handleApiFailure(AiApiClient.Result result) {
        boolean en = isEnglish();
        AiMessage errMsg;
        if (AiApiClient.ERR_NO_KEY.equals(result.errorType)) {
            String txt = en
                    ? "API Key is not configured yet. Enter your AI API Key in Settings > Applications > HyperDesk AI Configuration to connect."
                    : "API Key AI belum diatur. Masukkan API Key Anda melalui Settings > Aplikasi > Konfigurasi HyperDesk AI untuk mulai terhubung.";
            errMsg = new AiMessage(AiMessage.ROLE_ERROR, txt)
                    .withAction(AiMessage.ACTION_OPEN_AI_SETTINGS,
                            en ? "Open AI Settings" : "Buka Pengaturan AI");
        } else if (AiApiClient.ERR_NO_INTERNET.equals(result.errorType)) {
            String txt = en
                    ? "No internet connection detected. Quick commands (/help, /device, /apps, /settings, /theme, /time) and system controls remain available offline."
                    : "Koneksi internet tidak tersedia. Perintah cepat (/help, /device, /apps, /settings, /theme, /time) dan kontrol sistem lokal tetap dapat digunakan secara offline.";
            errMsg = new AiMessage(AiMessage.ROLE_ERROR, txt);
        } else if (AiApiClient.ERR_INVALID_URL.equals(result.errorType)) {
            String txt = en
                    ? "AI API Endpoint URL is invalid. Use https:// (or local LAN http://) in Settings."
                    : "URL Endpoint API AI tidak valid. Gunakan https:// (atau http:// jaringan lokal) di Settings.";
            errMsg = new AiMessage(AiMessage.ROLE_ERROR, txt)
                    .withAction(AiMessage.ACTION_OPEN_AI_SETTINGS,
                            en ? "Open AI Settings" : "Buka Pengaturan AI");
        } else {
            String txt = (en ? "AI request failed: " : "Permintaan AI gagal: ") + result.errorMessage;
            errMsg = new AiMessage(AiMessage.ROLE_ERROR, txt);
        }
        activeSession.messages.add(errMsg);
        activeSession.updatedAt = System.currentTimeMillis();
        persistSessions();
        renderMessages();
    }

    private void appendUserMessage(String text) {
        boolean defaultTitle = "New Chat".equals(activeSession.title) || "Obrolan Baru".equals(activeSession.title);
        if (defaultTitle) {
            activeSession.title = text.length() > 36 ? text.substring(0, 36) + "…" : text;
        }
        activeSession.messages.add(new AiMessage(AiMessage.ROLE_USER, text));
        activeSession.updatedAt = System.currentTimeMillis();
        persistSessions();
        renderMessages();
    }

    private void deliverAssistantReply(String fullText, boolean speakOut, boolean animateTyping) {
        if (activeSession == null) return;
        final AiMessage botMsg = new AiMessage(AiMessage.ROLE_ASSISTANT, "");
        activeSession.messages.add(botMsg);
        activeSession.updatedAt = System.currentTimeMillis();

        boolean lightAnim = animateTyping
                && !config.isReduceAnimations()
                && !config.isLowRamMode(context)
                && fullText != null
                && fullText.length() > 24;

        if (!lightAnim) {
            botMsg.text = fullText != null ? fullText : "";
            persistSessions();
            renderMessages();
            if (speakOut && config.isAiVoiceEnabled() && voiceController != null) {
                voiceController.updatePreferences(config.getAiLanguage(), config.getAiVoiceProfile());
                voiceController.speak(botMsg.text);
            }
            return;
        }

        cancelTypingAnimation();
        final String target = fullText;
        final int totalLen = target.length();
        final int step = Math.max(4, totalLen / 18);
        final int[] idx = {0};

        typingRunnable = new Runnable() {
            @Override
            public void run() {
                idx[0] = Math.min(totalLen, idx[0] + step);
                botMsg.text = target.substring(0, idx[0]);
                renderMessages();
                if (idx[0] < totalLen) {
                    mainHandler.postDelayed(this, 24L);
                } else {
                    persistSessions();
                    if (speakOut && config.isAiVoiceEnabled() && voiceController != null) {
                        voiceController.updatePreferences(config.getAiLanguage(), config.getAiVoiceProfile());
                        voiceController.speak(target);
                    }
                }
            }
        };
        mainHandler.post(typingRunnable);
    }

    private void cancelTypingAnimation() {
        if (typingRunnable != null) {
            mainHandler.removeCallbacks(typingRunnable);
            typingRunnable = null;
        }
    }

    private void renderMessages() {
        if (activeSession == null) return;
        adapter.setMessages(activeSession.messages);
        if (!activeSession.messages.isEmpty()) {
            rvMessages.scrollToPosition(activeSession.messages.size() - 1);
        }
    }

    private void renderHistoryDrawer() {
        historyListContainer.removeAllViews();
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
        for (int i = 0; i < sessions.size(); i++) {
            final AiSession s = sessions.get(i);
            boolean active = activeSession != null && s.id.equals(activeSession.id);

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(6), dp(8), dp(6));
            row.setBackgroundResource(active ? R.drawable.bg_win11_nav_active : R.drawable.bg_desktop_item_selector);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(4);
            row.setLayoutParams(lp);

            LinearLayout info = new LinearLayout(context);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitleRow = new TextView(context);
            tvTitleRow.setText(s.title);
            tvTitleRow.setTextSize(12.5f);
            tvTitleRow.setSingleLine(true);
            tvTitleRow.setTextColor(ContextCompat.getColor(context, R.color.art_text_primary));
            if (active) tvTitleRow.setTypeface(null, android.graphics.Typeface.BOLD);
            info.addView(tvTitleRow);

            TextView tvMeta = new TextView(context);
            tvMeta.setText(df.format(new Date(s.updatedAt)) + " • " + s.messages.size() + " msg");
            tvMeta.setTextSize(10.5f);
            tvMeta.setTextColor(ContextCompat.getColor(context, R.color.art_text_secondary));
            info.addView(tvMeta);

            row.addView(info);

            TextView btnDel = new TextView(context);
            btnDel.setText("✕");
            btnDel.setTextSize(12f);
            btnDel.setPadding(dp(8), dp(4), dp(4), dp(4));
            btnDel.setTextColor(ContextCompat.getColor(context, R.color.art_text_secondary));
            btnDel.setOnClickListener(v -> {
                sessions.remove(s);
                if (sessions.isEmpty()) {
                    startNewSession();
                } else {
                    if (active) {
                        activeSession = sessions.get(0);
                    }
                    persistSessions();
                    renderMessages();
                }
                renderHistoryDrawer();
            });
            row.addView(btnDel);

            row.setOnClickListener(v -> {
                cancelTypingAnimation();
                activeSession = s;
                config.setActiveAiSessionId(s.id);
                renderMessages();
                historyDrawer.setVisibility(View.GONE);
            });
            historyListContainer.addView(row);
        }
    }

    private void saveAnswerToNotes(String text) {
        if (text == null || text.trim().isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(config.getNotesJson());
            JSONObject note = new JSONObject();
            note.put("title", config.getAiName() + " Note");
            note.put("body", text.trim());
            note.put("updatedAt", System.currentTimeMillis());
            JSONArray next = new JSONArray();
            next.put(note);
            for (int i = 0; i < arr.length(); i++) {
                next.put(arr.get(i));
            }
            config.saveNotesJson(next.toString());
            Toast.makeText(context, R.string.ai_saved_to_notes_toast, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
            Toast.makeText(context, "Unable to save note.", Toast.LENGTH_SHORT).show();
        }
    }

    public void refreshThemeAndConfig() {
        String aiName = config.getAiName();
        tvTitle.setText(aiName);
        adapter.setAiName(aiName);
        adapter.setThemeOverride(config.getAiThemeMode());

        boolean reduceAnim = config.isReduceAnimations() || config.isLowRamMode(context);
        if (orbHeader != null) orbHeader.setReduceAnimations(reduceAnim);
        if (orbStatus != null) orbStatus.setReduceAnimations(reduceAnim);

        if (voiceController != null) {
            voiceController.updatePreferences(config.getAiLanguage(), config.getAiVoiceProfile());
        }
        updateVoiceIcon();
        updateConnectionStatusLine();
        applyAiThemeOverride();
        etInput.setHint(isEnglish() ? R.string.ai_input_hint_en : R.string.ai_input_hint);
    }

    private void applyAiThemeOverride() {
        int mode = config.getAiThemeMode();
        if (mode == 0) {
            rootView.setBackgroundResource(R.drawable.bg_ai_panel);
            tvTitle.setTextColor(ContextCompat.getColor(context, R.color.art_text_primary));
            tvConnectionStatus.setTextColor(ContextCompat.getColor(context, R.color.art_text_secondary));
            tvStatusLabel.setTextColor(ContextCompat.getColor(context, R.color.art_text_secondary));
            tvHistoryHeading.setTextColor(ContextCompat.getColor(context, R.color.art_text_primary));
            etInput.setTextColor(ContextCompat.getColor(context, R.color.art_text_primary));
            etInput.setHintTextColor(ContextCompat.getColor(context, R.color.art_text_secondary));
            inputBar.setBackgroundResource(R.drawable.bg_win11_input);
            headerDivider.setBackgroundColor(ContextCompat.getColor(context, R.color.art_divider));
            return;
        }
        boolean dark = (mode == 2);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setCornerRadius(dp(20));
        panelBg.setColor(dark ? Color.argb(240, 15, 23, 42) : Color.argb(242, 245, 249, 255));
        panelBg.setStroke(dp(1), dark ? Color.argb(140, 96, 205, 255) : Color.argb(100, 0, 120, 212));
        rootView.setBackground(panelBg);

        int primary = dark ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A");
        int secondary = dark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569");
        tvTitle.setTextColor(primary);
        tvConnectionStatus.setTextColor(secondary);
        tvStatusLabel.setTextColor(secondary);
        tvHistoryHeading.setTextColor(primary);
        etInput.setTextColor(primary);
        etInput.setHintTextColor(secondary);
        headerDivider.setBackgroundColor(dark ? Color.argb(50, 148, 163, 184) : Color.argb(35, 15, 23, 42));

        GradientDrawable inBg = new GradientDrawable();
        inBg.setCornerRadius(dp(10));
        inBg.setColor(dark ? Color.parseColor("#1E293B") : Color.WHITE);
        inBg.setStroke(dp(1), dark ? Color.argb(65, 148, 163, 184) : Color.argb(40, 15, 23, 42));
        inputBar.setBackground(inBg);
    }

    private void updateVoiceIcon() {
        boolean on = config.isAiVoiceEnabled();
        btnVoiceToggle.setImageResource(on ? R.drawable.ic_volume : R.drawable.ic_volume_off);
        btnVoiceToggle.setAlpha(on ? 1f : 0.65f);
    }

    public void updateConnectionStatusLine() {
        boolean en = isEnglish();
        String endpoint = config.getAiEndpoint();
        boolean local = false;
        try {
            Uri uri = Uri.parse(endpoint);
            local = AiApiClient.isLocalHost(uri.getHost());
        } catch (Exception ignored) {
        }

        if (!config.hasAiApiKey() && !local) {
            tvConnectionStatus.setText(en ? R.string.ai_status_no_key_en : R.string.ai_status_no_key_id);
        } else if (!local && !AiApiClient.isNetworkAvailable(context)) {
            tvConnectionStatus.setText(en ? R.string.ai_status_offline_en : R.string.ai_status_offline_id);
        } else {
            String readyPrefix = context.getString(en ? R.string.ai_status_ready_en : R.string.ai_status_ready_id);
            tvConnectionStatus.setText(readyPrefix + " • " + config.getAiModel());
        }
    }

    private void setOrbStates(AiOrbView.State state) {
        if (orbHeader != null) orbHeader.setState(state);
        if (orbStatus != null) orbStatus.setState(state);
    }

    private void persistSessions() {
        if (activeSession != null) {
            sessions.remove(activeSession);
            sessions.add(0, activeSession);
            config.setActiveAiSessionId(activeSession.id);
        }
        config.saveAiSessions(sessions);
    }

    private boolean isEnglish() {
        return "en".equalsIgnoreCase(config.getAiLanguage());
    }

    public void onDestroy() {
        cancelTypingAnimation();
        if (voiceController != null) {
            voiceController.release();
            voiceController = null;
        }
    }

    private int dp(int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
