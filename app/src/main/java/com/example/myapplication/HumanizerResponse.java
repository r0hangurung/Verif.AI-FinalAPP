package com.example.myapplication;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

public class HumanizerResponse {
    @SerializedName("result")
    public JsonElement result;

    @SerializedName("status")
    public Object status;

    @SerializedName("output")
    public JsonElement output;

    @SerializedName("text")
    public JsonElement text;

    @SerializedName("humanized_text")
    public String humanizedText;

    public String getHumanizedText() {
        // Try result field first
        String resText = parseElement(result);
        if (!resText.isEmpty()) return resText;

        // Try output field
        resText = parseElement(output);
        if (!resText.isEmpty()) return resText;

        // Try text field
        resText = parseElement(text);
        if (!resText.isEmpty()) return resText;

        // Try direct string fields
        if (humanizedText != null) return humanizedText;

        return "";
    }

    private String parseElement(JsonElement element) {
        if (element == null || element.isJsonNull()) return "";
        if (element.isJsonPrimitive()) return element.getAsString();
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            if (array.size() > 0) {
                JsonElement first = array.get(0);
                if (first.isJsonPrimitive()) return first.getAsString();
                return first.toString();
            }
        }
        return "";
    }
}
