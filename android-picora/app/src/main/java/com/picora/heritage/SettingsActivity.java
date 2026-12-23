package com.picora.heritage;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {
    private static final int REQ_NOTIF = 501;

    private Prefs prefs;
    private DatabaseHelper db;
    private ThemeHelper th;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new Prefs(this);
        Prefs.applyTheme(prefs.getThemeMode());
        super.onCreate(savedInstanceState);
        th = new ThemeHelper(this);
        db = DatabaseHelper.get(this);
        render();
    }

    private void render() {
        String lang = prefs.getLanguage();
        th = new ThemeHelper(this);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(th.bg);

        // Blue & White Top Header
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 10));
        topBar.setBackgroundColor(th.card);
        topBar.setElevation(ThemeHelper.dp(this, 2));

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextSize(22);
        back.setTextColor(th.primary);
        back.setGravity(Gravity.CENTER);
        back.setMinWidth(ThemeHelper.dp(this, 44));
        back.setMinHeight(ThemeHelper.dp(this, 44));
        back.setContentDescription(Strings.get(lang, "back"));
        back.setBackground(ThemeHelper.bordered(th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 12), 2));
        back.setOnClickListener(v -> finish());
        topBar.addView(back);

        TextView heading = new TextView(this);
        heading.setText(Strings.get(lang, "settings_title"));
        heading.setTextSize(20);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextColor(th.dark ? th.text : th.darkNavy);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hLp.leftMargin = ThemeHelper.dp(this, 14);
        heading.setLayoutParams(hLp);
        topBar.addView(heading);
        outer.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 28));

        // 0. Account & Session Card (Firebase Auth)
        SecureSessionStore.Session session = new SecureSessionStore(this).load();
        if (session != null) {
            LinearLayout accCard = makeCard();
            accCard.addView(sectionTitle("👤  " + Strings.get(lang, "account_section")));
            String display = session.displayName.isEmpty() ? session.email : session.displayName;
            TextView nameView = new TextView(this);
            nameView.setText(display);
            nameView.setTextSize(15);
            nameView.setTypeface(Typeface.DEFAULT_BOLD);
            nameView.setTextColor(th.dark ? th.text : th.darkNavy);
            LinearLayout.LayoutParams nvLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nvLp.topMargin = ThemeHelper.dp(this, 8);
            nameView.setLayoutParams(nvLp);
            accCard.addView(nameView);

            TextView emailView = new TextView(this);
            emailView.setText(session.email + "  •  " + Strings.get(lang, "signed_in_as"));
            emailView.setTextSize(12.5f);
            emailView.setTextColor(th.textMuted);
            accCard.addView(emailView);

            Button logoutBtn = new Button(this);
            logoutBtn.setText(Strings.get(lang, "sign_out"));
            logoutBtn.setAllCaps(false);
            logoutBtn.setTypeface(Typeface.DEFAULT_BOLD);
            logoutBtn.setTextColor(th.error);
            logoutBtn.setBackground(ThemeHelper.bordered(th.errorBg, th.error, ThemeHelper.dp(this, 12), 2));
            LinearLayout.LayoutParams loLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 44));
            loLp.topMargin = ThemeHelper.dp(this, 12);
            logoutBtn.setLayoutParams(loLp);
            logoutBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage(Strings.get(lang, "confirm_sign_out"))
                    .setPositiveButton(Strings.get(lang, "sign_out"), (d, w) -> {
                        FirebaseAuthService.signOut(this);
                        Intent i = new Intent(this, LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    })
                    .setNegativeButton(Strings.get(lang, "cancel"), null)
                    .show());
            accCard.addView(logoutBtn);
            body.addView(accCard);
        }

        // 1. Language Card
        LinearLayout langCard = makeCard();
        langCard.addView(sectionTitle("🌐  " + Strings.get(lang, "lang_section")));
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lrLp.topMargin = ThemeHelper.dp(this, 12);
        langRow.setLayoutParams(lrLp);
        String[][] langs = {{"en", "English"}, {"ta", "தமிழ்"}, {"hi", "हिन्दी"}};
        for (int i = 0; i < langs.length; i++) {
            String code = langs[i][0];
            String label = langs[i][1];
            boolean sel = code.equals(lang);
            TextView chip = new TextView(this);
            chip.setText(label);
            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(14);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setTextColor(sel ? Color.WHITE : th.text);
            chip.setBackground(ThemeHelper.bordered(
                    sel ? th.primary : th.primarySoft, sel ? th.primary : th.cardBorder, ThemeHelper.dp(this, 12), 2));
            chip.setPadding(ThemeHelper.dp(this, 8), ThemeHelper.dp(this, 12),
                    ThemeHelper.dp(this, 8), ThemeHelper.dp(this, 12));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) clp.leftMargin = ThemeHelper.dp(this, 8);
            chip.setLayoutParams(clp);
            chip.setOnClickListener(v -> {
                prefs.setLanguage(code);
                render();
            });
            langRow.addView(chip);
        }
        langCard.addView(langRow);
        body.addView(langCard);

        // 2. Theme Card
        LinearLayout themeCard = makeCard();
        themeCard.addView(sectionTitle("🎨  " + Strings.get(lang, "theme_section")));
        String currentTheme = prefs.getThemeMode();
        String[][] modes = {
                {"system", Strings.get(lang, "theme_system")},
                {"light", Strings.get(lang, "theme_light")},
                {"dark", Strings.get(lang, "theme_dark")}
        };
        for (String[] m : modes) {
            boolean sel = m[0].equals(currentTheme);
            TextView row = new TextView(this);
            row.setText((sel ? "●  " : "○  ") + m[1]);
            row.setTextSize(14.5f);
            row.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            row.setTextColor(sel ? th.primary : th.text);
            row.setBackground(ThemeHelper.bordered(
                    sel ? th.primarySoft : th.bg, sel ? th.primary : th.cardBorder, ThemeHelper.dp(this, 12), sel ? 2 : 1));
            row.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12),
                    ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = ThemeHelper.dp(this, 8);
            row.setLayoutParams(rlp);
            row.setOnClickListener(v -> {
                prefs.setThemeMode(m[0]);
                recreate();
            });
            themeCard.addView(row);
        }
        body.addView(themeCard);

        // 3. Notifications & Reminders Card
        LinearLayout notifCard = makeCard();
        notifCard.addView(sectionTitle("🔔  " + Strings.get(lang, "notif_section")));

        Switch masterSw = makeSwitch(Strings.get(lang, "notif_enable"), prefs.isNotificationsEnabled());
        masterSw.setOnCheckedChangeListener((b, checked) -> {
            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && !NotificationHelper.hasPermission(this)) {
                ActivityCompat.requestPermissions(this,
                        new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIF);
                b.setChecked(false);
                return;
            }
            prefs.setNotificationsEnabled(checked);
            if (checked) NotificationHelper.scheduleDailyReminder(this);
            else NotificationHelper.cancelReminder(this);
            render();
        });
        notifCard.addView(masterSw);

        boolean enabled = prefs.isNotificationsEnabled();
        Switch dailySw = makeSwitch(Strings.get(lang, "notif_daily"), prefs.isDailyEnabled());
        dailySw.setEnabled(enabled);
        dailySw.setOnCheckedChangeListener((b, c) -> prefs.setDailyEnabled(c));
        notifCard.addView(dailySw);

        Switch newSw = makeSwitch(Strings.get(lang, "notif_new"), prefs.isNewContentEnabled());
        newSw.setEnabled(enabled);
        newSw.setOnCheckedChangeListener((b, c) -> prefs.setNewContentEnabled(c));
        notifCard.addView(newSw);

        Switch learnSw = makeSwitch(Strings.get(lang, "notif_learning"), prefs.isLearningEnabled());
        learnSw.setEnabled(enabled);
        learnSw.setOnCheckedChangeListener((b, c) -> prefs.setLearningEnabled(c));
        notifCard.addView(learnSw);

        TextView timeRow = new TextView(this);
        String timeStr = String.format(Locale.US, "%02d:%02d", prefs.getReminderHour(), prefs.getReminderMinute());
        timeRow.setText("⏰  " + Strings.get(lang, "notif_time") + ":  " + timeStr);
        timeRow.setTextSize(14);
        timeRow.setTypeface(Typeface.DEFAULT_BOLD);
        timeRow.setTextColor(th.primary);
        timeRow.setBackground(ThemeHelper.bordered(th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 12), 2));
        timeRow.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = ThemeHelper.dp(this, 8);
        timeRow.setLayoutParams(tlp);
        timeRow.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            prefs.setReminderTime(h, m);
            if (prefs.isNotificationsEnabled()) NotificationHelper.scheduleDailyReminder(this);
            render();
        }, prefs.getReminderHour(), prefs.getReminderMinute(), true).show());
        notifCard.addView(timeRow);

        Button testBtn = new Button(this);
        testBtn.setText(Strings.get(lang, "notif_test"));
        testBtn.setAllCaps(false);
        testBtn.setTypeface(Typeface.DEFAULT_BOLD);
        testBtn.setTextColor(Color.WHITE);
        testBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 12)));
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 46));
        tbLp.topMargin = ThemeHelper.dp(this, 12);
        testBtn.setLayoutParams(tbLp);
        testBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(this)) {
                ActivityCompat.requestPermissions(this,
                        new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIF);
                return;
            }
            HeritageItem daily = HeritageRepository.getDailyDiscovery(this);
            String msg = daily != null ? daily.content(lang).title + " — " + daily.content(lang).subtitle
                    : Strings.get(lang, "daily_sub");
            NotificationHelper.showReminder(this, Strings.get(lang, "daily_badge"), msg);
            Toast.makeText(this, Strings.get(lang, "notif_sent"), Toast.LENGTH_SHORT).show();
        });
        notifCard.addView(testBtn);
        body.addView(notifCard);

        // 4. Offline Access & Storage Card
        LinearLayout offlineCard = makeCard();
        offlineCard.addView(sectionTitle("📦  " + Strings.get(lang, "offline_section")));
        boolean online = HeritageRepository.isOnline(this);
        TextView offStatus = new TextView(this);
        offStatus.setText((online ? "●  " : "○  ")
                + (online ? Strings.get(lang, "online_status") : Strings.get(lang, "offline_banner")));
        offStatus.setTextSize(13.5f);
        offStatus.setTypeface(Typeface.DEFAULT_BOLD);
        offStatus.setTextColor(online ? th.success : th.warnText);
        LinearLayout.LayoutParams osLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        osLp.topMargin = ThemeHelper.dp(this, 8);
        offStatus.setLayoutParams(osLp);
        offlineCard.addView(offStatus);

        TextView offDesc = new TextView(this);
        offDesc.setText(Strings.get(lang, "offline_detail") + "\n\n"
                + "•  " + HeritageRepository.getItems(this).size() + " Authentic Heritage Photographs\n"
                + "•  " + HeritageRepository.getQuestions(this).size() + " Cultural Heritage Quiz Questions\n"
                + "•  " + db.getSavedCount() + " Saved Discoveries\n"
                + "•  " + db.getQuizAttemptCount() + " Saved Quiz Attempts");
        offDesc.setTextSize(13.5f);
        offDesc.setTextColor(th.textMuted);
        offDesc.setLineSpacing(4, 1.15f);
        LinearLayout.LayoutParams odLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        odLp.topMargin = ThemeHelper.dp(this, 8);
        offDesc.setLayoutParams(odLp);
        offlineCard.addView(offDesc);

        Button clearBtn = new Button(this);
        clearBtn.setText(Strings.get(lang, "clear_history"));
        clearBtn.setAllCaps(false);
        clearBtn.setTextColor(th.error);
        clearBtn.setBackground(ThemeHelper.bordered(th.errorBg, th.error, ThemeHelper.dp(this, 12), 2));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 46));
        cbLp.topMargin = ThemeHelper.dp(this, 12);
        clearBtn.setLayoutParams(cbLp);
        clearBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(Strings.get(lang, "confirm_clear"))
                .setPositiveButton(Strings.get(lang, "clear"), (d, w) -> {
                    db.clearQuizAttempts();
                    Toast.makeText(this, Strings.get(lang, "history_cleared"), Toast.LENGTH_SHORT).show();
                    render();
                })
                .setNegativeButton(Strings.get(lang, "cancel"), null)
                .show());
        offlineCard.addView(clearBtn);
        body.addView(offlineCard);

        // 5. Privacy & Credits Card
        LinearLayout privCard = makeCard();
        privCard.addView(sectionTitle("🔒  " + Strings.get(lang, "privacy_section")));
        TextView privText = new TextView(this);
        privText.setText(Strings.get(lang, "privacy_detail")
                + "\n\nPICORA v1.0.0  •  com.picora.heritage\n"
                + "Blue & White Edition • 18 Wikimedia Commons real photographs (CC BY / CC BY-SA).");
        privText.setTextSize(13);
        privText.setTextColor(th.textMuted);
        privText.setLineSpacing(4, 1.15f);
        LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ptLp.topMargin = ThemeHelper.dp(this, 8);
        privText.setLayoutParams(ptLp);
        privCard.addView(privText);
        body.addView(privCard);

        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(outer);
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 18), 2));
        card.setElevation(ThemeHelper.dp(this, 1));
        int p = ThemeHelper.dp(this, 16);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = ThemeHelper.dp(this, 12);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(th.dark ? th.text : th.darkNavy);
        return tv;
    }

    private Switch makeSwitch(String label, boolean checked) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setChecked(checked);
        sw.setTextSize(14.5f);
        sw.setTextColor(th.text);
        sw.setMinHeight(ThemeHelper.dp(this, 48));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = ThemeHelper.dp(this, 4);
        sw.setLayoutParams(lp);
        return sw;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                prefs.setNotificationsEnabled(true);
                NotificationHelper.scheduleDailyReminder(this);
            } else {
                Toast.makeText(this, Strings.get(prefs.getLanguage(), "notif_denied"), Toast.LENGTH_LONG).show();
            }
            render();
        }
    }
}
