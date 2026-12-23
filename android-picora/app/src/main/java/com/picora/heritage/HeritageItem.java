package com.picora.heritage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HeritageItem {
    public static class LocalizedContent {
        public final String title;
        public final String subtitle;
        public final String explanation;
        public final String culturalConnection;
        public final String historicalImportance;
        public final String illustrativeExample;
        public final List<String> facts;
        public final String photoCredit;

        public LocalizedContent(
                String title,
                String subtitle,
                String explanation,
                String culturalConnection,
                String historicalImportance,
                String illustrativeExample,
                List<String> facts,
                String photoCredit
        ) {
            this.title = title;
            this.subtitle = subtitle;
            this.explanation = explanation;
            this.culturalConnection = culturalConnection;
            this.historicalImportance = historicalImportance;
            this.illustrativeExample = illustrativeExample;
            this.facts = facts;
            this.photoCredit = photoCredit;
        }
    }

    public final String id;
    public final String category;
    public final String era;
    public final String region;
    public final String state;
    public final double latitude;
    public final double longitude;
    public final String yearLabel;
    public final String assetImage;
    private final Map<String, LocalizedContent> localized;

    public HeritageItem(
            String id,
            String category,
            String era,
            String region,
            String state,
            double latitude,
            double longitude,
            String yearLabel,
            String assetImage,
            Map<String, LocalizedContent> localized
    ) {
        this.id = id;
        this.category = category;
        this.era = era;
        this.region = region;
        this.state = state;
        this.latitude = latitude;
        this.longitude = longitude;
        this.yearLabel = yearLabel;
        this.assetImage = assetImage;
        this.localized = localized;
    }

    public LocalizedContent content(String lang) {
        LocalizedContent c = localized.get(lang);
        if (c != null) return c;
        c = localized.get("en");
        if (c != null) return c;
        return localized.values().iterator().next();
    }

    public static HeritageItem fromJson(JSONObject obj) {
        Map<String, LocalizedContent> map = new HashMap<>();
        JSONObject locObj = obj.optJSONObject("localized");
        if (locObj != null) {
            String[] langs = {"en", "ta", "hi"};
            for (String lang : langs) {
                JSONObject l = locObj.optJSONObject(lang);
                if (l == null) continue;
                List<String> facts = new ArrayList<>();
                JSONArray fa = l.optJSONArray("facts");
                if (fa != null) {
                    for (int i = 0; i < fa.length(); i++) {
                        facts.add(fa.optString(i));
                    }
                }
                map.put(lang, new LocalizedContent(
                        l.optString("title"),
                        l.optString("subtitle"),
                        l.optString("explanation"),
                        l.optString("culturalConnection"),
                        l.optString("historicalImportance"),
                        l.optString("illustrativeExample"),
                        facts,
                        l.optString("photoCredit")
                ));
            }
        }
        return new HeritageItem(
                obj.optString("id"),
                obj.optString("category"),
                obj.optString("era"),
                obj.optString("region"),
                obj.optString("state"),
                obj.optDouble("latitude"),
                obj.optDouble("longitude"),
                obj.optString("yearLabel"),
                obj.optString("assetImage"),
                map
        );
    }
}
