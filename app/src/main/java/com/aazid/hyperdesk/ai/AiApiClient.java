package com.aazid.hyperdesk.ai;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.aazid.hyperdesk.model.AiMessage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiApiClient {

    public static final String PROVIDER_OPENAI = "openai";
    public static final String PROVIDER_GEMINI = "gemini";
    public static final String PROVIDER_GROQ = "groq";
    public static final String PROVIDER_OPENROUTER = "openrouter";
    public static final String PROVIDER_CUSTOM = "custom";

    public static final String ENDPOINT_OPENAI = "https://api.openai.com/v1/chat/completions";
    public static final String ENDPOINT_GEMINI = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
    public static final String ENDPOINT_GROQ = "https://api.groq.com/openai/v1/chat/completions";
    public static final String ENDPOINT_OPENROUTER = "https://openrouter.ai/api/v1/chat/completions";

    public static final String ERR_NONE = "";
    public static final String ERR_NO_KEY = "NO_KEY";
    public static final String ERR_NO_INTERNET = "NO_INTERNET";
    public static final String ERR_INVALID_URL = "INVALID_URL";
    public static final String ERR_HTTP = "HTTP_ERROR";
    public static final String ERR_NETWORK = "NETWORK_ERROR";
    public static final String ERR_EMPTY = "EMPTY_RESPONSE";

    public static class Result {
        public final boolean success;
        public final String text;
        public final String errorType;
        public final int httpCode;
        public final String errorMessage;

        public Result(boolean success, String text, String errorType, int httpCode, String errorMessage) {
            this.success = success;
            this.text = text != null ? text : "";
            this.errorType = errorType != null ? errorType : ERR_NONE;
            this.httpCode = httpCode;
            this.errorMessage = errorMessage != null ? errorMessage : "";
        }

        public static Result ok(String text) {
            return new Result(true, text, ERR_NONE, 200, "");
        }

        public static Result fail(String errorType, int httpCode, String errorMessage) {
            return new Result(false, "", errorType, httpCode, errorMessage);
        }
    }

    public interface Callback {
        void onComplete(Result result);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public static String getDefaultEndpointForProvider(String provider) {
        if (PROVIDER_GEMINI.equals(provider)) return ENDPOINT_GEMINI;
        if (PROVIDER_GROQ.equals(provider)) return ENDPOINT_GROQ;
        if (PROVIDER_OPENROUTER.equals(provider)) return ENDPOINT_OPENROUTER;
        return ENDPOINT_OPENAI;
    }

    public static String getDefaultModelForProvider(String provider) {
        if (PROVIDER_GEMINI.equals(provider)) return "gemini-2.5-flash";
        if (PROVIDER_GROQ.equals(provider)) return "llama-3.3-70b-versatile";
        if (PROVIDER_OPENROUTER.equals(provider)) return "openai/gpt-4o-mini";
        return "gpt-4o-mini";
    }

    public static boolean isGeminiEndpoint(String endpoint) {
        if (endpoint == null) return false;
        String lower = endpoint.trim().toLowerCase(Locale.US);
        return lower.contains("generativelanguage.googleapis.com")
                || lower.contains(":generatecontent")
                || lower.contains(":streamgeneratecontent");
    }

    public static boolean isValidEndpointUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return false;
        String trimmed = rawUrl.trim();
        String lower = trimmed.toLowerCase(Locale.US);
        if (lower.startsWith("https://")) {
            return trimmed.length() > "https://".length();
        }
        if (lower.startsWith("http://")) {
            Uri uri = Uri.parse(trimmed);
            String host = uri.getHost();
            return isLocalHost(host);
        }
        return false;
    }

    public static boolean isLocalHost(String host) {
        if (host == null || host.trim().isEmpty()) return false;
        String h = host.trim().toLowerCase(Locale.US);
        if ("localhost".equals(h) || "127.0.0.1".equals(h) || "10.0.2.2".equals(h) || "::1".equals(h)) {
            return true;
        }
        if (h.startsWith("192.168.") || h.startsWith("10.")) {
            return true;
        }
        if (h.startsWith("172.")) {
            String[] parts = h.split("\\.");
            if (parts.length >= 2) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    return second >= 16 && second <= 31;
                } catch (NumberFormatException ignored) {
                    return false;
                }
            }
        }
        return false;
    }

    public static String buildGeminiRequestUrl(String endpoint, String model) {
        String cleanEndpoint = endpoint != null ? endpoint.trim() : ENDPOINT_GEMINI;
        String cleanModel = (model == null || model.trim().isEmpty()) ? "gemini-2.5-flash" : model.trim();
        if (cleanModel.startsWith("models/")) {
            cleanModel = cleanModel.substring("models/".length());
        }
        if (cleanEndpoint.contains("{model}")) {
            return cleanEndpoint.replace("{model}", Uri.encode(cleanModel));
        }
        int modelsIdx = cleanEndpoint.indexOf("/models/");
        if (modelsIdx >= 0) {
            String prefix = cleanEndpoint.substring(0, modelsIdx + "/models/".length());
            return prefix + Uri.encode(cleanModel) + ":generateContent";
        }
        if (!cleanEndpoint.endsWith("/")) cleanEndpoint += "/";
        return cleanEndpoint + "models/" + Uri.encode(cleanModel) + ":generateContent";
    }

    public static boolean isNetworkAvailable(Context context) {
        if (context == null) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network network = cm.getActiveNetwork();
                if (network == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(network);
                if (caps == null) return false;
                return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            } else {
                NetworkInfo info = cm.getActiveNetworkInfo();
                return info != null && info.isConnected();
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    public static String buildSystemPrompt(String aiName, String langCode) {
        String name = (aiName == null || aiName.trim().isEmpty()) ? "HyperDesk AI" : aiName.trim();
        boolean english = "en".equalsIgnoreCase(langCode);
        if (english) {
            return "You are " + name + ", the built-in futuristic AI Assistant developed by AlfaDesk Team for the HyperDesk Android desktop launcher. "
                    + "Respond clearly, concisely, and helpfully in English (unless the user writes in Indonesian, in which case reply naturally in Indonesian). "
                    + "You help with general Q&A, explanations, school/work tasks, writing documents, brainstorming, coding (HTML, CSS, JavaScript, Java, Kotlin, C#), "
                    + "fixing code errors, crafting AI prompts, summarizing text, translating languages, and Android tutorials. "
                    + "Never invent or claim you executed an Android system action yourself if it was not triggered by the local command handler; if a user asks to control HyperDesk, mention the exact command or feature honestly.";
        }
        return "Kamu adalah " + name + ", asisten AI futuristik bawaan yang dikembangkan oleh AlfaDesk Team untuk launcher desktop Android HyperDesk. "
                + "Jawablah dalam bahasa Indonesia yang jelas, ramah, akurat, dan terstruktur (atau bahasa Inggris jika pengguna menulis dalam bahasa Inggris). "
                + "Kamu membantu menjawab pertanyaan, menjelaskan topik, mengerjakan tugas, membuat teks/dokumen, ide & konsep, pemrograman (HTML, CSS, JavaScript, Java, Kotlin, C#), "
                + "memperbaiki error kode, membuat prompt AI, meringkas teks, menerjemahkan bahasa, dan tutorial Android. "
                + "Jangan pernah mengklaim berhasil menjalankan kontrol sistem Android jika tidak dijalankan oleh sistem lokal; berikan penjelasan jujur bila diperlukan.";
    }

    public void sendChat(Context context,
                         String endpoint,
                         String apiKey,
                         String model,
                         String aiName,
                         String langCode,
                         List<AiMessage> history,
                         String userPrompt,
                         Callback callback) {
        final Context appCtx = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            Result res = executeChatSync(appCtx, endpoint, apiKey, model, aiName, langCode, history, userPrompt);
            MAIN_HANDLER.post(() -> callback.onComplete(res));
        });
    }

    public void testConnection(Context context,
                               String endpoint,
                               String apiKey,
                               String model,
                               String aiName,
                               String langCode,
                               Callback callback) {
        sendChat(context, endpoint, apiKey, model, aiName, langCode, null,
                "Reply with OK if this HyperDesk AI endpoint connection is working.", callback);
    }

    public Result executeChatSync(Context context,
                                  String endpoint,
                                  String apiKey,
                                  String model,
                                  String aiName,
                                  String langCode,
                                  List<AiMessage> history,
                                  String userPrompt) {
        String cleanEndpoint = endpoint != null ? endpoint.trim() : "";
        String cleanKey = apiKey != null ? apiKey.trim() : "";
        String cleanModel = (model == null || model.trim().isEmpty())
                ? (isGeminiEndpoint(cleanEndpoint) ? "gemini-2.5-flash" : "gpt-4o-mini")
                : model.trim();

        if (!isValidEndpointUrl(cleanEndpoint)) {
            return Result.fail(ERR_INVALID_URL, 0, "Invalid AI API endpoint URL. Use https:// (or local LAN http://).");
        }

        Uri parsed = Uri.parse(cleanEndpoint);
        boolean localEndpoint = isLocalHost(parsed.getHost());
        if (cleanKey.isEmpty() && !localEndpoint) {
            return Result.fail(ERR_NO_KEY, 0, "API key is not configured.");
        }

        if (!localEndpoint && !isNetworkAvailable(context)) {
            return Result.fail(ERR_NO_INTERNET, 0, "No active internet connection.");
        }

        HttpURLConnection conn = null;
        try {
            boolean gemini = isGeminiEndpoint(cleanEndpoint);
            String targetUrl = gemini ? buildGeminiRequestUrl(cleanEndpoint, cleanModel) : cleanEndpoint;
            URL url = new URL(targetUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(45000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");

            JSONObject payload;
            if (gemini) {
                if (!cleanKey.isEmpty()) {
                    conn.setRequestProperty("x-goog-api-key", cleanKey);
                }
                payload = buildGeminiPayload(aiName, langCode, history, userPrompt);
            } else {
                if (!cleanKey.isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + cleanKey);
                }
                payload = buildOpenAiPayload(cleanModel, aiName, langCode, history, userPrompt);
            }

            byte[] bodyBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
                os.flush();
            }

            int status = conn.getResponseCode();
            InputStream stream = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
            String rawBody = readAll(stream);

            if (status < 200 || status >= 300) {
                String extractedErr = extractApiError(rawBody);
                String msg = "HTTP " + status + (extractedErr.isEmpty() ? "" : (": " + extractedErr));
                return Result.fail(ERR_HTTP, status, msg);
            }

            String reply = gemini ? parseGeminiResponse(rawBody) : parseOpenAiResponse(rawBody);
            if (reply.isEmpty()) {
                return Result.fail(ERR_EMPTY, status, "AI API returned an empty response.");
            }
            return Result.ok(reply);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return Result.fail(ERR_NETWORK, 0, msg);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private JSONObject buildOpenAiPayload(String model,
                                          String aiName,
                                          String langCode,
                                          List<AiMessage> history,
                                          String userPrompt) throws Exception {
        JSONObject root = new JSONObject();
        root.put("model", model);
        root.put("temperature", 0.7);
        JSONArray messages = new JSONArray();

        JSONObject sys = new JSONObject();
        sys.put("role", "system");
        sys.put("content", buildSystemPrompt(aiName, langCode));
        messages.put(sys);

        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - 12);
            for (int i = start; i < history.size(); i++) {
                AiMessage msg = history.get(i);
                if (msg == null || msg.text == null || msg.text.trim().isEmpty()) continue;
                if (!AiMessage.ROLE_USER.equals(msg.role) && !AiMessage.ROLE_ASSISTANT.equals(msg.role)) continue;
                JSONObject item = new JSONObject();
                item.put("role", msg.role);
                item.put("content", msg.text);
                messages.put(item);
            }
        }

        if (userPrompt != null && !userPrompt.trim().isEmpty()) {
            boolean alreadyLast = false;
            if (history != null && !history.isEmpty()) {
                AiMessage last = history.get(history.size() - 1);
                if (last != null && AiMessage.ROLE_USER.equals(last.role) && userPrompt.equals(last.text)) {
                    alreadyLast = true;
                }
            }
            if (!alreadyLast) {
                JSONObject userObj = new JSONObject();
                userObj.put("role", "user");
                userObj.put("content", userPrompt);
                messages.put(userObj);
            }
        }

        root.put("messages", messages);
        return root;
    }

    private JSONObject buildGeminiPayload(String aiName,
                                          String langCode,
                                          List<AiMessage> history,
                                          String userPrompt) throws Exception {
        JSONObject root = new JSONObject();

        JSONObject sysPart = new JSONObject();
        sysPart.put("text", buildSystemPrompt(aiName, langCode));
        JSONArray sysParts = new JSONArray();
        sysParts.put(sysPart);
        JSONObject sysInstruction = new JSONObject();
        sysInstruction.put("parts", sysParts);
        root.put("system_instruction", sysInstruction);

        JSONArray contents = new JSONArray();
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - 12);
            for (int i = start; i < history.size(); i++) {
                AiMessage msg = history.get(i);
                if (msg == null || msg.text == null || msg.text.trim().isEmpty()) continue;
                if (!AiMessage.ROLE_USER.equals(msg.role) && !AiMessage.ROLE_ASSISTANT.equals(msg.role)) continue;
                JSONObject part = new JSONObject();
                part.put("text", msg.text);
                JSONArray parts = new JSONArray();
                parts.put(part);
                JSONObject turn = new JSONObject();
                turn.put("role", AiMessage.ROLE_USER.equals(msg.role) ? "user" : "model");
                turn.put("parts", parts);
                contents.put(turn);
            }
        }

        if (userPrompt != null && !userPrompt.trim().isEmpty()) {
            boolean alreadyLast = false;
            if (history != null && !history.isEmpty()) {
                AiMessage last = history.get(history.size() - 1);
                if (last != null && AiMessage.ROLE_USER.equals(last.role) && userPrompt.equals(last.text)) {
                    alreadyLast = true;
                }
            }
            if (!alreadyLast) {
                JSONObject part = new JSONObject();
                part.put("text", userPrompt);
                JSONArray parts = new JSONArray();
                parts.put(part);
                JSONObject turn = new JSONObject();
                turn.put("role", "user");
                turn.put("parts", parts);
                contents.put(turn);
            }
        }

        root.put("contents", contents);
        return root;
    }

    public static String parseOpenAiResponse(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) return "";
        try {
            JSONObject obj = new JSONObject(rawJson);
            JSONArray choices = obj.optJSONArray("choices");
            if (choices != null && choices.length() > 0) {
                JSONObject first = choices.optJSONObject(0);
                if (first != null) {
                    JSONObject message = first.optJSONObject("message");
                    if (message != null) {
                        return message.optString("content", "").trim();
                    }
                    String text = first.optString("text", "");
                    if (!text.isEmpty()) return text.trim();
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    public static String parseGeminiResponse(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) return "";
        try {
            JSONObject obj = new JSONObject(rawJson);
            JSONArray candidates = obj.optJSONArray("candidates");
            if (candidates != null && candidates.length() > 0) {
                JSONObject first = candidates.optJSONObject(0);
                if (first != null) {
                    JSONObject content = first.optJSONObject("content");
                    if (content != null) {
                        JSONArray parts = content.optJSONArray("parts");
                        if (parts != null && parts.length() > 0) {
                            StringBuilder sb = new StringBuilder();
                            for (int i = 0; i < parts.length(); i++) {
                                JSONObject p = parts.optJSONObject(i);
                                if (p != null) {
                                    String t = p.optString("text", "");
                                    if (!t.isEmpty()) {
                                        if (sb.length() > 0) sb.append("\n");
                                        sb.append(t);
                                    }
                                }
                            }
                            return sb.toString().trim();
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static String extractApiError(String rawBody) {
        if (rawBody == null || rawBody.trim().isEmpty()) return "";
        try {
            JSONObject obj = new JSONObject(rawBody);
            JSONObject err = obj.optJSONObject("error");
            if (err != null) {
                String msg = err.optString("message", "");
                if (!msg.isEmpty()) return msg;
            }
            String msg = obj.optString("message", "");
            if (!msg.isEmpty()) return msg;
        } catch (Exception ignored) {
        }
        return rawBody.length() > 160 ? rawBody.substring(0, 160) : rawBody;
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }
}
