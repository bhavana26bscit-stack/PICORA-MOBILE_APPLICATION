package com.picora.heritage;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    private Prefs prefs;
    private ThemeHelper th;
    private EditText emailInput;
    private EditText passwordInput;
    private TextView errorBox;
    private Button loginBtn;
    private ProgressBar spinner;
    private boolean showPassword = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new Prefs(this);
        Prefs.applyTheme(prefs.getThemeMode());
        super.onCreate(savedInstanceState);
        th = new ThemeHelper(this);

        if (new SecureSessionStore(this).hasSession()) {
            goHome();
            return;
        }
        render();
    }

    private void render() {
        String lang = prefs.getLanguage();
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(th.bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 36),
                ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 28));

        // Navy-to-blue brand header card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#0D2B45"), Color.parseColor("#1565C0")}
        ));
        ((GradientDrawable) hero.getBackground()).setCornerRadius(ThemeHelper.dp(this, 24));
        hero.setElevation(ThemeHelper.dp(this, 3));
        hero.setPadding(ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 26),
                ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 24));

        ImageView logo = new ImageView(this);
        int lSize = ThemeHelper.dp(this, 72);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(lSize, lSize);
        logo.setLayoutParams(lLp);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setBackground(ThemeHelper.bordered(
                Color.parseColor("#1565C0"), Color.parseColor("#42A5F5"), ThemeHelper.dp(this, 20), 3));
        logo.setClipToOutline(true);
        logo.setImageResource(R.drawable.picora_logo);
        logo.setContentDescription("PICORA");
        hero.addView(logo);

        TextView brand = new TextView(this);
        brand.setText("PICORA");
        brand.setTextSize(26);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(0.14f);
        brand.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = ThemeHelper.dp(this, 12);
        brand.setLayoutParams(bLp);
        hero.addView(brand);

        TextView sub = new TextView(this);
        sub.setText(Strings.get(lang, "auth_welcome_sub"));
        sub.setTextSize(13.5f);
        sub.setGravity(Gravity.CENTER);
        sub.setTextColor(Color.parseColor("#DCEEFF"));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = ThemeHelper.dp(this, 4);
        sub.setLayoutParams(sLp);
        hero.addView(sub);
        body.addView(hero, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // White login card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 22), 2));
        card.setElevation(ThemeHelper.dp(this, 2));
        int p = ThemeHelper.dp(this, 20);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = ThemeHelper.dp(this, 18);
        card.setLayoutParams(cLp);

        TextView title = new TextView(this);
        title.setText(Strings.get(lang, "login_title"));
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(th.dark ? th.text : th.darkNavy);
        card.addView(title);

        TextView desc = new TextView(this);
        desc.setText(Strings.get(lang, "login_subtitle"));
        desc.setTextSize(13);
        desc.setTextColor(th.textMuted);
        card.addView(desc);

        // Firebase config status warning if API key is not configured yet
        if (!FirebaseAuthService.isConfigured()) {
            TextView warn = new TextView(this);
            warn.setText("ℹ  " + Strings.get(lang, "err_firebase_missing"));
            warn.setTextSize(12);
            warn.setTextColor(th.warnText);
            warn.setBackground(ThemeHelper.rounded(th.warnBg, ThemeHelper.dp(this, 12)));
            warn.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10),
                    ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10));
            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            wLp.topMargin = ThemeHelper.dp(this, 12);
            warn.setLayoutParams(wLp);
            card.addView(warn);
        }

        // Error banner
        errorBox = new TextView(this);
        errorBox.setVisibility(View.GONE);
        errorBox.setTextSize(12.5f);
        errorBox.setTextColor(th.error);
        errorBox.setBackground(ThemeHelper.bordered(th.errorBg, th.error, ThemeHelper.dp(this, 12), 1));
        errorBox.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10));
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = ThemeHelper.dp(this, 12);
        errorBox.setLayoutParams(eLp);
        card.addView(errorBox);

        // Email field
        card.addView(fieldLabel(Strings.get(lang, "label_email"), 14));
        emailInput = makeInput(Strings.get(lang, "hint_email"),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(emailInput);

        // Password field with Show/Hide toggle
        card.addView(fieldLabel(Strings.get(lang, "label_password"), 12));
        LinearLayout pwRow = new LinearLayout(this);
        pwRow.setOrientation(LinearLayout.HORIZONTAL);
        pwRow.setGravity(Gravity.CENTER_VERTICAL);
        pwRow.setBackground(ThemeHelper.bordered(th.bg, th.cardBorder, ThemeHelper.dp(this, 14), 2));
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        prLp.topMargin = ThemeHelper.dp(this, 6);
        pwRow.setLayoutParams(prLp);

        passwordInput = new EditText(this);
        passwordInput.setHint(Strings.get(lang, "hint_password"));
        passwordInput.setHintTextColor(th.textMuted);
        passwordInput.setTextColor(th.text);
        passwordInput.setTextSize(14.5f);
        passwordInput.setSingleLine(true);
        passwordInput.setBackground(null);
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setPadding(ThemeHelper.dp(this, 14), 0, ThemeHelper.dp(this, 8), 0);
        pwRow.addView(passwordInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        TextView toggle = new TextView(this);
        toggle.setText(Strings.get(lang, "show"));
        toggle.setTextSize(12.5f);
        toggle.setTypeface(Typeface.DEFAULT_BOLD);
        toggle.setTextColor(th.primary);
        toggle.setPadding(ThemeHelper.dp(this, 10), 0, ThemeHelper.dp(this, 14), 0);
        toggle.setOnClickListener(v -> {
            showPassword = !showPassword;
            int sel = passwordInput.getSelectionEnd();
            passwordInput.setInputType(InputType.TYPE_CLASS_TEXT |
                    (showPassword ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                            : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            passwordInput.setSelection(Math.max(0, sel));
            toggle.setText(Strings.get(lang, showPassword ? "hide" : "show"));
        });
        pwRow.addView(toggle);
        card.addView(pwRow);

        // Forgot Password link
        TextView forgotLink = new TextView(this);
        forgotLink.setText(Strings.get(lang, "forgot_password_link"));
        forgotLink.setTextSize(13);
        forgotLink.setTypeface(Typeface.DEFAULT_BOLD);
        forgotLink.setTextColor(th.primary);
        forgotLink.setGravity(Gravity.END);
        forgotLink.setPadding(ThemeHelper.dp(this, 4), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 4), ThemeHelper.dp(this, 6));
        forgotLink.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
        card.addView(forgotLink);

        // Sign In button
        loginBtn = new Button(this);
        loginBtn.setText(Strings.get(lang, "btn_login"));
        loginBtn.setAllCaps(false);
        loginBtn.setTypeface(Typeface.DEFAULT_BOLD);
        loginBtn.setTextSize(15);
        loginBtn.setTextColor(Color.WHITE);
        loginBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
        LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        lbLp.topMargin = ThemeHelper.dp(this, 10);
        loginBtn.setLayoutParams(lbLp);
        loginBtn.setOnClickListener(v -> submitLogin(lang));
        card.addView(loginBtn);

        spinner = new ProgressBar(this);
        spinner.setVisibility(View.GONE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                ThemeHelper.dp(this, 30), ThemeHelper.dp(this, 30));
        spLp.gravity = Gravity.CENTER_HORIZONTAL;
        spLp.topMargin = ThemeHelper.dp(this, 10);
        spinner.setLayoutParams(spLp);
        card.addView(spinner);

        // Sign Up link row
        LinearLayout suRow = new LinearLayout(this);
        suRow.setOrientation(LinearLayout.HORIZONTAL);
        suRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = ThemeHelper.dp(this, 18);
        suRow.setLayoutParams(srLp);

        TextView prompt = new TextView(this);
        prompt.setText(Strings.get(lang, "no_account_prompt") + "  ");
        prompt.setTextSize(13.5f);
        prompt.setTextColor(th.textMuted);
        suRow.addView(prompt);

        TextView signUpLink = new TextView(this);
        signUpLink.setText(Strings.get(lang, "btn_signup"));
        signUpLink.setTextSize(13.5f);
        signUpLink.setTypeface(Typeface.DEFAULT_BOLD);
        signUpLink.setTextColor(th.primary);
        signUpLink.setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class)));
        suRow.addView(signUpLink);
        card.addView(suRow);

        body.addView(card);

        // Footer security note
        TextView secNote = new TextView(this);
        secNote.setText("🔒  " + Strings.get(lang, "auth_security_note"));
        secNote.setTextSize(11.5f);
        secNote.setTextColor(th.textMuted);
        secNote.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams snLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        snLp.topMargin = ThemeHelper.dp(this, 16);
        secNote.setLayoutParams(snLp);
        body.addView(secNote);

        scroll.addView(body);
        outer.addView(scroll);
        setContentView(outer);

        card.setAlpha(0f);
        card.setTranslationY(ThemeHelper.dp(this, 14));
        card.animate().alpha(1f).translationY(0f).setDuration(280).start();
    }

    private void submitLogin(String lang) {
        String email = emailInput.getText().toString();
        String pass = passwordInput.getText().toString();

        String emailErr = FirebaseAuthService.validateEmail(email, lang);
        if (emailErr != null) {
            showError(emailErr);
            return;
        }
        if (pass.isEmpty()) {
            showError(Strings.get(lang, "err_password_empty"));
            return;
        }

        setLoading(true);
        errorBox.setVisibility(View.GONE);
        FirebaseAuthService.signIn(this, email, pass, lang, new FirebaseAuthService.AuthCallback() {
            @Override
            public void onSuccess(SecureSessionStore.Session session) {
                setLoading(false);
                goHome();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void showError(String msg) {
        errorBox.setText("⚠  " + msg);
        errorBox.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        loginBtn.setEnabled(!loading);
        loginBtn.setAlpha(loading ? 0.65f : 1f);
        spinner.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void goHome() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private TextView fieldLabel(String text, int topMarginDp) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(th.dark ? th.text : th.darkNavy);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = ThemeHelper.dp(this, topMarginDp);
        tv.setLayoutParams(lp);
        return tv;
    }

    private EditText makeInput(String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(th.textMuted);
        et.setTextColor(th.text);
        et.setTextSize(14.5f);
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setBackground(ThemeHelper.bordered(th.bg, th.cardBorder, ThemeHelper.dp(this, 14), 2));
        et.setPadding(ThemeHelper.dp(this, 14), 0, ThemeHelper.dp(this, 14), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        lp.topMargin = ThemeHelper.dp(this, 6);
        et.setLayoutParams(lp);
        return et;
    }
}
