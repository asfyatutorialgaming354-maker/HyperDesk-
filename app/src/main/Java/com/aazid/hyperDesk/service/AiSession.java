package com.aazid.hyperdesk.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AiSession {
    public String id;
    public String title;
    public long updatedAt;
    public List<AiMessage> messages;

    public AiSession(String id, String title, long updatedAt, List<AiMessage> messages) {
        this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
        this.title = (title == null || title.trim().isEmpty()) ? "New Chat" : title.trim();
        this.updatedAt = updatedAt > 0 ? updatedAt : System.currentTimeMillis();
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    public static AiSession createNew(String title) {
        return new AiSession(UUID.randomUUID().toString(), title, System.currentTimeMillis(), new ArrayList<>());
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("title", title);
        obj.put("updatedAt", updatedAt);
        JSONArray arr = new JSONArray();
        if (messages != null) {
            int start = Math.max(0, messages.size() - 60);
            for (int i = start; i < messages.size(); i++) {
                arr.put(messages.get(i).toJson());
            }
        }
        obj.put("messages", arr);
        return obj;
    }

    public static AiSession fromJson(JSONObject obj) {
        if (obj == null) return createNew("New Chat");
        List<AiMessage> msgs = new ArrayList<>();
        JSONArray arr = obj.optJSONArray("messages");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m != null) {
                    msgs.add(AiMessage.fromJson(m));
                }
            }
        }
        return new AiSession(
                obj.optString("id", UUID.randomUUID().toString()),
                obj.optString("title", "New Chat"),
                obj.optLong("updatedAt", System.currentTimeMillis()),
                msgs
        );
    }
}
