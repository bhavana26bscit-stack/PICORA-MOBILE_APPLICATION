package com.picora.heritage;

import android.content.Intent;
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

public class SignUpActivity extends AppCompatActivity {
    private Prefs prefs;
    private ThemeHelper th;
    private EditText nameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText confirmInput;
    private TextView errorBox;
    private Button signUpBtn;
    private ProgressBar spinner;
    private boolean showPw = false;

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

        // Clean Blue & White Top Bar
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
        heading.setText(Strings.get(lang, "signup_title"));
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
        body.setPadding(ThemeHelper.dp(this, 18), ThemeHelper.dp(this, 18),
                ThemeHelper.dp(this, 18), ThemeHelper.dp(this, 28));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 22), 2));
        card.setElevation(ThemeHelper.dp(this, 2));
        int p = ThemeHelper.dp(this, 20);
        card.setPadding(p, p, p, p);

        TextView title = new TextView(this);
        title.setText(Strings.get(lang, "signup_heading"));
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(th.dark ? th.text : th.darkNavy);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText(Strings.get(lang, "signup_subtitle"));
        sub.setTextSize(13);
        sub.setTextColor(th.textMuted);
        card.addView(sub);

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

        card.addView(fieldLabel(Strings.get(lang, "label_name"), 14));
        nameInput = makeInput(Strings.get(lang, "hint_name"),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        card.addView(nameInput);

        card.addView(fieldLabel(Strings.get(lang, "label_email"), 12));
        emailInput = makeInput(Strings.get(lang, "hint_email"),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(emailInput);

        card.addView(fieldLabel(Strings.get(lang, "label_password"), 12));
        LinearLayout pwRow = makePasswordRow(Strings.get(lang, "hint_password"), true);
        card.addView(pwRow);

        TextView rule = new TextView(this);
        rule.setText(Strings.get(lang, "password_rule"));
        rule.setTextSize(11.5f);
        rule.setTextColor(th.textMuted);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = ThemeHelper.dp(this, 4);
        rule.setLayoutParams(rLp);
        card.addView(rule);

        card.addView(fieldLabel(Strings.get(lang, "label_confirm_password"), 12));
        confirmInput = makeInput(Strings.get(lang, "hint_confirm_password"),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(confirmInput);

        signUpBtn = new Button(this);
        signUpBtn.setText(Strings.get(lang, "btn_create_account"));
        signUpBtn.setAllCaps(false);
        signUpBtn.setTypeface(Typeface.DEFAULT_BOLD);
        signUpBtn.setTextSize(15);
        signUpBtn.setTextColor(Color.WHITE);
        signUpBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        sbLp.topMargin = ThemeHelper.dp(this, 18);
        signUpBtn.setLayoutParams(sbLp);
        signUpBtn.setOnClickListener(v -> submitSignUp(lang));
        card.addView(signUpBtn);

        spinner = new ProgressBar(this);
        spinner.setVisibility(View.GONE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                ThemeHelper.dp(this, 30), ThemeHelper.dp(this, 30));
        spLp.gravity = Gravity.CENTER_HORIZONTAL;
        spLp.topMargin = ThemeHelper.dp(this, 10);
        spinner.setLayoutParams(spLp);
        card.addView(spinner);

        LinearLayout loginRow = new LinearLayout(this);
        loginRow.setOrientation(LinearLayout.HORIZONTAL);
        loginRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lrLp.topMargin = ThemeHelper.dp(this, 16);
        loginRow.setLayoutParams(lrLp);

        TextView haveAcc = new TextView(this);
        haveAcc.setText(Strings.get(lang, "have_account_prompt") + "  ");
        haveAcc.setTextSize(13.5f);
        haveAcc.setTextColor(th.textMuted);
        loginRow.addView(haveAcc);

        TextView loginLink = new TextView(this);
        loginLink.setText(Strings.get(lang, "btn_login"));
        loginLink.setTextSize(13.5f);
        loginLink.setTypeface(Typeface.DEFAULT_BOLD);
        loginLink.setTextColor(th.primary);
        loginLink.setOnClickListener(v -> finish());
        loginRow.addView(loginLink);
        card.addView(loginRow);

        body.addView(card);
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(outer);
    }

    private LinearLayout makePasswordRow(String hint, boolean withToggle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ThemeHelper.bordered(th.bg, th.cardBorder, ThemeHelper.dp(this, 14), 2));
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 50));
        prLp.topMargin = ThemeHelper.dp(this, 6);
        row.setLayoutParams(prLp);

        passwordInput = new EditText(this);
        passwordInput.setHint(hint);
        passwordInput.setHintTextColor(th.textMuted);
        passwordInput.setTextColor(th.text);
        passwordInput.setTextSize(14.5f);
        passwordInput.setSingleLine(true);
        passwordInput.setBackground(null);
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setPadding(ThemeHelper.dp(this, 14), 0, ThemeHelper.dp(this, 8), 0);
        row.addView(passwordInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        if (withToggle) {
            String lang = prefs.getLanguage();
            TextView toggle = new TextView(this);
            toggle.setText(Strings.get(lang, "show"));
            toggle.setTextSize(12.5f);
            toggle.setTypeface(Typeface.DEFAULT_BOLD);
            toggle.setTextColor(th.primary);
            toggle.setPadding(ThemeHelper.dp(this, 10), 0, ThemeHelper.dp(this, 14), 0);
            toggle.setOnClickListener(v -> {
                showPw = !showPw;
                int type = InputType.TYPE_CLASS_TEXT |
                        (showPw ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                                : InputType.TYPE_TEXT_VARIATION_PASSWORD);
                int sel1 = passwordInput.getSelectionEnd();
                int sel2 = confirmInput.getSelectionEnd();
                passwordInput.setInputType(type);
                confirmInput.setInputType(type);
                passwordInput.setSelection(Math.max(0, sel1));
                confirmInput.setSelection(Math.max(0, sel2));
                toggle.setText(Strings.get(lang, showPw ? "hide" : "show"));
            });
            row.addView(toggle);
        }
        return row;
    }

    private void submitSignUp(String lang) {
        String name = nameInput.getText().toString();
        String email = emailInput.getText().toString();
        String pass = passwordInput.getText().toString();
        String confirm = confirmInput.getText().toString();

        String err = FirebaseAuthService.validateName(name, lang);
        if (err == null) err = FirebaseAuthService.validateEmail(email, lang);
        if (err == null) err = FirebaseAuthService.validatePassword(pass, lang);
        if (err == null) err = FirebaseAuthService.validateConfirmPassword(confirm, pass, lang);
        if (err != null) {
            showError(err);
            return;
        }

        setLoading(true);
        errorBox.setVisibility(View.GONE);
        FirebaseAuthService.signUp(this, name, email, pass, lang, new FirebaseAuthService.AuthCallback() {
            @Override
            public void onSuccess(SecureSessionStore.Session session) {
                setLoading(false);
                Intent i = new Intent(SignUpActivity.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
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
        signUpBtn.setEnabled(!loading);
        signUpBtn.setAlpha(loading ? 0.65f : 1f);
        spinner.setVisibility(loading ? View.VISIBLE : View.GONE);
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
