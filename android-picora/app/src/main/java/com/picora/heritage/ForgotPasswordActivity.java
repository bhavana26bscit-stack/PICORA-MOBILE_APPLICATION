package com.picora.heritage;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class ForgotPasswordActivity extends AppCompatActivity {
    private Prefs prefs;
    private ThemeHelper th;
    private EditText emailInput;
    private TextView statusBox;
    private Button sendBtn;
    private ProgressBar spinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new Prefs(this);
        Prefs.applyTheme(prefs.getThemeMode());
        super.onCreate(savedInstanceState);
        th = new ThemeHelper(this);
        render();
    }

    private void render() {
        String lang = prefs.getLanguage();
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(th.bg);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(th.card);
        topBar.setElevation(ThemeHelper.dp(this, 2));
        topBar.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 10));

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextSize(22);
        back.setTextColor(th.primary);
        back.setGravity(Gravity.CENTER);
        back.setMinWidth(ThemeHelper.dp(this, 44));
        back.setMinHeight(ThemeHelper.dp(this, 44));
        back.setBackground(ThemeHelper.bordered(th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 12), 2));
        back.setContentDescription(Strings.get(lang, "back"));
        back.setOnClickListener(v -> finish());
        topBar.addView(back);

        TextView heading = new TextView(this);
        heading.setText(Strings.get(lang, "forgot_title"));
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
        body.setPadding(ThemeHelper.dp(this, 18), ThemeHelper.dp(this, 24),
                ThemeHelper.dp(this, 18), ThemeHelper.dp(this, 28));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 22), 2));
        card.setElevation(ThemeHelper.dp(this, 2));
        int p = ThemeHelper.dp(this, 20);
        card.setPadding(p, p, p, p);

        TextView icon = new TextView(this);
        icon.setText("🔑");
        icon.setTextSize(34);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(ThemeHelper.rounded(th.primarySoft, ThemeHelper.dp(this, 18)));
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
                ThemeHelper.dp(this, 68), ThemeHelper.dp(this, 68));
        icLp.gravity = Gravity.CENTER_HORIZONTAL;
        icon.setLayoutParams(icLp);
        card.addView(icon);

        TextView title = new TextView(this);
        title.setText(Strings.get(lang, "forgot_heading"));
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(th.dark ? th.text : th.darkNavy);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = ThemeHelper.dp(this, 14);
        title.setLayoutParams(tLp);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText(Strings.get(lang, "forgot_subtitle"));
        sub.setTextSize(13.5f);
        sub.setTextColor(th.textMuted);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(4, 1.15f);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = ThemeHelper.dp(this, 6);
        sub.setLayoutParams(sLp);
        card.addView(sub);

        statusBox = new TextView(this);
        statusBox.setVisibility(View.GONE);
        statusBox.setTextSize(12.5f);
        statusBox.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10));
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = ThemeHelper.dp(this, 14);
        statusBox.setLayoutParams(stLp);
        card.addView(statusBox);

        TextView label = new TextView(this);
        label.setText(Strings.get(lang, "label_email"));
        label.setTextSize(13);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextColor(th.dark ? th.text : th.darkNavy);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        llp.topMargin = ThemeHelper.dp(this, 16);
        label.setLayoutParams(llp);
        card.addView(label);

        emailInput = new EditText(this);
        emailInput.setHint(Strings.get(lang, "hint_email"));
        emailInput.setHintTextColor(th.textMuted);
        emailInput.setTextColor(th.text);
        emailInput.setTextSize(14.5f);
        emailInput.setSingleLine(true);
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setBackground(ThemeHelper.bordered(th.bg, th.cardBorder, ThemeHelper.dp(this, 14), 2));
        emailInput.setPadding(ThemeHelper.dp(this, 14), 0, ThemeHelper.dp(this, 14), 0);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        eLp.topMargin = ThemeHelper.dp(this, 6);
        emailInput.setLayoutParams(eLp);
        card.addView(emailInput);

        sendBtn = new Button(this);
        sendBtn.setText(Strings.get(lang, "btn_send_reset"));
        sendBtn.setAllCaps(false);
        sendBtn.setTypeface(Typeface.DEFAULT_BOLD);
        sendBtn.setTextSize(15);
        sendBtn.setTextColor(Color.WHITE);
        sendBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        sbLp.topMargin = ThemeHelper.dp(this, 16);
        sendBtn.setLayoutParams(sbLp);
        sendBtn.setOnClickListener(v -> submitReset(lang));
        card.addView(sendBtn);

        spinner = new ProgressBar(this);
        spinner.setVisibility(View.GONE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                ThemeHelper.dp(this, 30), ThemeHelper.dp(this, 30));
        spLp.gravity = Gravity.CENTER_HORIZONTAL;
        spLp.topMargin = ThemeHelper.dp(this, 10);
        spinner.setLayoutParams(spLp);
        card.addView(spinner);

        TextView backLogin = new TextView(this);
        backLogin.setText(Strings.get(lang, "back_to_login"));
        backLogin.setTextSize(13.5f);
        backLogin.setTypeface(Typeface.DEFAULT_BOLD);
        backLogin.setTextColor(th.primary);
        backLogin.setGravity(Gravity.CENTER);
        backLogin.setPadding(0, ThemeHelper.dp(this, 16), 0, ThemeHelper.dp(this, 4));
        backLogin.setOnClickListener(v -> finish());
        card.addView(backLogin);

        body.addView(card);
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(outer);
    }

    private void submitReset(String lang) {
        String email = emailInput.getText().toString();
        String err = FirebaseAuthService.validateEmail(email, lang);
        if (err != null) {
            showStatus(false, err);
            return;
        }
        sendBtn.setEnabled(false);
        sendBtn.setAlpha(0.65f);
        spinner.setVisibility(View.VISIBLE);
        statusBox.setVisibility(View.GONE);

        FirebaseAuthService.sendPasswordReset(this, email, lang, new FirebaseAuthService.SimpleCallback() {
            @Override
            public void onSuccess(String message) {
                sendBtn.setEnabled(true);
                sendBtn.setAlpha(1f);
                spinner.setVisibility(View.GONE);
                showStatus(true, message);
            }

            @Override
            public void onError(String message) {
                sendBtn.setEnabled(true);
                sendBtn.setAlpha(1f);
                spinner.setVisibility(View.GONE);
                showStatus(false, message);
            }
        });
    }

    private void showStatus(boolean ok, String msg) {
        statusBox.setText((ok ? "✓  " : "⚠  ") + msg);
        statusBox.setTextColor(ok ? th.success : th.error);
        statusBox.setBackground(ThemeHelper.bordered(
                ok ? th.successBg : th.errorBg, ok ? th.success : th.error,
                ThemeHelper.dp(this, 12), 1));
        statusBox.setVisibility(View.VISIBLE);
    }
}
