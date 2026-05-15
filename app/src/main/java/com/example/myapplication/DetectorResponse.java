package com.example.myapplication;

import com.google.gson.annotations.SerializedName;

public class DetectorResponse {
    @SerializedName("fakePercentage")
    public Double fakePercentage;

    @SerializedName("percentage")
    public Double percentage;

    @SerializedName("ai_score")
    public Double aiScore;

    @SerializedName("ai_percentage")
    public Double aiPercentage;

    @SerializedName("human_score")
    public Double humanScore;

    @SerializedName("aiWords")
    public int aiWords;

    @SerializedName("textWords")
    public int textWords;

    public double getScore() {
        if (fakePercentage != null) return fakePercentage;
        if (percentage != null) return percentage;
        if (aiScore != null) return aiScore;
        if (aiPercentage != null) return aiPercentage;
        if (humanScore != null) return 100.0 - humanScore;
        return 0.0;
    }

    public String getDisplayResult() {
        double score = getScore();
        return (score >= 50.0 ? "SYNTHETIC" : "HUMAN") + " [" + (int)score + "%]";
    }

    public String getWordStats() {
        return aiWords + " AI WORDS OUT OF " + textWords + " TOTAL";
    }
}
