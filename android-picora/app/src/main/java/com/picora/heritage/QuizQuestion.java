package com.picora.heritage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuizQuestion {
    public static class LocalizedQuestion {
        public final String question;
        public final List<String> options;
        public final String explanation;

        public LocalizedQuestion(String question, List<String> options, String explanation) {
            this.question = question;
            this.options = options;
            this.explanation = explanation;
        }
    }

    public final String id;
    public final String topic;
    public final String relatedHeritageId;
    public final int correctIndex;
    private final Map<String, LocalizedQuestion> localized;

    public QuizQuestion(
            String id,
            String topic,
            String relatedHeritageId,
            int correctIndex,
            Map<String, LocalizedQuestion> localized
    ) {
        this.id = id;
        this.topic = topic;
        this.relatedHeritageId = relatedHeritageId;
        this.correctIndex = correctIndex;
        this.localized = localized;
    }

    public LocalizedQuestion content(String lang) {
        LocalizedQuestion q = localized.get(lang);
        if (q != null) return q;
        return localized.get("en");
    }

    public static QuizQuestion fromJson(JSONObject obj) {
        Map<String, LocalizedQuestion> map = new HashMap<>();
        JSONObject locObj = obj.optJSONObject("localized");
        if (locObj != null) {
            String[] langs = {"en", "ta", "hi"};
            for (String lang : langs) {
                JSONObject l = locObj.optJSONObject(lang);
                if (l == null) continue;
                List<String> opts = new ArrayList<>();
                JSONArray arr = l.optJSONArray("options");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        opts.add(arr.optString(i));
                    }
                }
                map.put(lang, new LocalizedQuestion(
                        l.optString("question"),
                        opts,
                        l.optString("explanation")
                ));
            }
        }
        return new QuizQuestion(
                obj.optString("id"),
                obj.optString("topic"),
                obj.optString("relatedHeritageId"),
                obj.optInt("correctIndex"),
                map
        );
    }
}
