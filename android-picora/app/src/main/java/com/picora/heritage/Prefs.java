package com.picora.heritage;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class Prefs {
    private static final String NAME = "picora_prefs";
    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public String getLanguage() {
        return sp.getString("lang", "en");
    }

    public void setLanguage(String lang) {
        sp.edit().putString("lang", lang).apply();
    }

    public String getThemeMode() {
        return sp.getString("theme_mode", "system");
    }

    public void setThemeMode(String mode) {
        sp.edit().putString("theme_mode", mode).apply();
        applyTheme(mode);
    }

    public static void applyTheme(String mode) {
        if ("light".equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if ("dark".equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public boolean isNotificationsEnabled() {
        return sp.getBoolean("notif_enabled", false);
    }

    public void setNotificationsEnabled(boolean enabled) {
        sp.edit().putBoolean("notif_enabled", enabled).apply();
    }

    public boolean isDailyEnabled() {
        return sp.getBoolean("notif_daily", true);
    }

    public void setDailyEnabled(boolean v) {
        sp.edit().putBoolean("notif_daily", v).apply();
    }

    public boolean isNewContentEnabled() {
        return sp.getBoolean("notif_new", true);
    }

    public void setNewContentEnabled(boolean v) {
        sp.edit().putBoolean("notif_new", v).apply();
    }

    public boolean isLearningEnabled() {
        return sp.getBoolean("notif_learning", true);
    }

    public void setLearningEnabled(boolean v) {
        sp.edit().putBoolean("notif_learning", v).apply();
    }

    public int getReminderHour() {
        return sp.getInt("reminder_hour", 9);
    }

    public int getReminderMinute() {
        return sp.getInt("reminder_minute", 0);
    }

    public void setReminderTime(int hour, int minute) {
        sp.edit().putInt("reminder_hour", hour).putInt("reminder_minute", minute).apply();
    }
}
