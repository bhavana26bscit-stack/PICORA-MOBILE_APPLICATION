package com.picora.heritage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        if (!prefs.isNotificationsEnabled()) return;
        String lang = prefs.getLanguage();
        HeritageItem daily = HeritageRepository.getDailyDiscovery(context);
        String title = Strings.get(lang, "daily_badge");
        String body = daily != null
                ? daily.content(lang).title + " — " + daily.content(lang).subtitle
                : Strings.get(lang, "daily_sub");
        NotificationHelper.showReminder(context, title, body);
    }
}
