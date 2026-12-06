package com.aazid.hyperdesk.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class AiMessage {
    public static final String ROLE_USER = "user";
    public static final String ROLE_ASSISTANT = "assistant";
    public static final String ROLE_SYSTEM = "system";
    public static final String ROLE_ERROR = "error";

    public static final String ACTION_NONE = "";
    public static final String ACTION_OPEN_AI_SETTINGS = "open_ai_settings";

    public String id;
    public String role;
    public String text;
    public long timestamp;
    public String actionType;
    public String actionLabel;

    public AiMessage(String role, String text) {
        this(UUID.randomUUID().toString(), role, text, System.currentTimeMillis(), ACTION_NONE, "");
    }

    public AiMessage(String id, String role, String text, long timestamp, String actionType, String actionLabel) {
        this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
        this.role = role != null ? role : ROLE_ASSISTANT;
        this.text = text != null ? text : "";
        this.timestamp = timestamp > 0 ? timestamp : System.currentTimeMillis();
        this.actionType = actionType != null ? actionType : ACTION_NONE;
        this.actionLabel = actionLabel != null ? actionLabel : "";
    }

    public AiMessage withAction(String actionType, String actionLabel) {
        this.actionType = actionType != null ? actionType : ACTION_NONE;
        this.actionLabel = actionLabel != null ? actionLabel : "";
        return this;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("role", role);
        obj.put("text", text);
        obj.put("timestamp", timestamp);
        if (actionType != null && !actionType.isEmpty()) {
            obj.put("actionType", actionType);
            obj.put("actionLabel", actionLabel != null ? actionLabel : "");
        }
        return obj;
    }

    public static AiMessage fromJson(JSONObject obj) {
        if (obj == null) return new AiMessage(ROLE_ASSISTANT, "");
        return new AiMessage(
                obj.optString("id", UUID.randomUUID().toString()),
                obj.optString("role", ROLE_ASSISTANT),
                obj.optString("text", ""),
                obj.optLong("timestamp", System.currentTimeMillis()),
                obj.optString("actionType", ACTION_NONE),
                obj.optString("actionLabel", "")
        );
    }
}
