package com.pratham.final_prj.cloud;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;
import java.util.Map;
import java.util.HashMap;

/**
 * Simple POJO for a game result.
 */
public class GameResult {
    public String gameName;
    public int score;
    public int totalQuestions;
    public int correct;
    public int incorrect;
    public String message;
    @ServerTimestamp
    public Date timestamp;

    public GameResult() {} // required for Firestore

    public GameResult(String gameName, int score, int totalQuestions, int correct, int incorrect, String message) {
        this.gameName = gameName;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.correct = correct;
        this.incorrect = incorrect;
        this.message = message;
    }

    public Map<String, Object> toMap() {
        Map<String,Object> m = new HashMap<>();
        m.put("gameName", gameName);
        m.put("score", score);
        m.put("totalQuestions", totalQuestions);
        m.put("correct", correct);
        m.put("incorrect", incorrect);
        m.put("message", message);
        m.put("timestamp", com.google.firebase.firestore.FieldValue.serverTimestamp());
        return m;
    }
}
