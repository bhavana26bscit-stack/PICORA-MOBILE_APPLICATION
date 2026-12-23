package com.picora.heritage;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HeritageRepository {
    private static List<HeritageItem> cachedItems;
    private static List<QuizQuestion> cachedQuestions;

    public static synchronized List<HeritageItem> getItems(Context ctx) {
        if (cachedItems != null) return cachedItems;
        List<HeritageItem> list = new ArrayList<>();
        try {
            String json = readAsset(ctx, "data/heritage_items.json");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                list.add(HeritageItem.fromJson(arr.getJSONObject(i)));
            }
        } catch (Exception ignored) {
        }
        cachedItems = list;
        return cachedItems;
    }

    public static HeritageItem findById(Context ctx, String id) {
        for (HeritageItem item : getItems(ctx)) {
            if (item.id.equals(id)) return item;
        }
        return null;
    }

    public static HeritageItem getDailyDiscovery(Context ctx) {
        List<HeritageItem> items = getItems(ctx);
        if (items.isEmpty()) return null;
        Calendar cal = Calendar.getInstance();
        int seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR);
        return items.get(Math.abs(seed) % items.size());
    }

    public static String todayKey() {
        Calendar cal = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH));
    }

    public static synchronized List<QuizQuestion> getQuestions(Context ctx) {
        if (cachedQuestions != null) return cachedQuestions;
        List<QuizQuestion> list = new ArrayList<>();
        try {
            String json = readAsset(ctx, "data/quiz_questions.json");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                list.add(QuizQuestion.fromJson(arr.getJSONObject(i)));
            }
        } catch (Exception ignored) {
        }
        cachedQuestions = list;
        return cachedQuestions;
    }

    public static String sanitizeSearch(String raw) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[\\x00-\\x1F\\x7F]", "").trim();
        return clean.length() > 80 ? clean.substring(0, 80) : clean;
    }

    public static String sanitizeNote(String raw) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "").trim();
        return clean.length() > 500 ? clean.substring(0, 500) : clean;
    }

    public static boolean isOnline(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network nw = cm.getActiveNetwork();
                if (nw == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(nw);
                return caps != null && (
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                                || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                                || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                );
            } else {
                NetworkInfo ni = cm.getActiveNetworkInfo();
                return ni != null && ni.isConnected();
            }
        } catch (Exception e) {
            return false;
        }
    }

    private static String readAsset(Context ctx, String path) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = ctx.getAssets().open(path);
             BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
