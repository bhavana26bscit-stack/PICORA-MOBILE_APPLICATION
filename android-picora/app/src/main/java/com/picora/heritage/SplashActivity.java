package com.picora.heritage;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Prefs prefs = new Prefs(this);
        Prefs.applyTheme(prefs.getThemeMode());
        super.onCreate(savedInstanceState);

        String lang = prefs.getLanguage();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#0D2B45"), Color.parseColor("#1565C0")}
        ));
        int pad = ThemeHelper.dp(this, 32);
        root.setPadding(pad, pad, pad, pad);

        ImageView logo = new ImageView(this);
        int size = ThemeHelper.dp(this, 118);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.bottomMargin = ThemeHelper.dp(this, 24);
        logo.setLayoutParams(lp);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setBackground(ThemeHelper.bordered(
                Color.parseColor("#1565C0"), Color.parseColor("#42A5F5"), ThemeHelper.dp(this, 30), 4));
        logo.setClipToOutline(true);
        logo.setImageResource(R.drawable.picora_logo);
        logo.setContentDescription("PICORA logo");
        logo.setAlpha(0f);
        logo.setScaleX(0.86f);
        logo.setScaleY(0.86f);
        root.addView(logo);

        TextView title = new TextView(this);
        title.setText("PICORA");
        title.setTextSize(36);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.18f);
        title.setGravity(Gravity.CENTER);
        title.setAlpha(0f);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText(Strings.get(lang, "tagline"));
        sub.setTextSize(15);
        sub.setTextColor(Color.parseColor("#EAF3FF"));
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = ThemeHelper.dp(this, 10);
        sub.setLayoutParams(subLp);
        sub.setAlpha(0f);
        root.addView(sub);

        TextView badge = new TextView(this);
        badge.setText("v1.0.0  •  Real Heritage Photography");
        badge.setTextSize(12);
        badge.setTextColor(Color.parseColor("#EAF3FF"));
        badge.setBackground(ThemeHelper.bordered(
                Color.parseColor("#2AFFFFFF"), Color.parseColor("#6642A5F5"), ThemeHelper.dp(this, 16), 2));
        badge.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 7),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 7));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = ThemeHelper.dp(this, 28);
        badge.setLayoutParams(bLp);
        badge.setAlpha(0f);
        root.addView(badge);

        setContentView(root);

        // Smooth entrance animation
        DecelerateInterpolator ease = new DecelerateInterpolator();
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(ease).start();
        title.animate().alpha(1f).setStartDelay(120).setDuration(380).setInterpolator(ease).start();
        sub.animate().alpha(1f).setStartDelay(220).setDuration(380).setInterpolator(ease).start();
        badge.animate().alpha(1f).setStartDelay(320).setDuration(380).setInterpolator(ease).start();

        // Pre-warm JSON cache while showing splash screen
        HeritageRepository.getItems(this);
        HeritageRepository.getQuestions(this);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SecureSessionStore store = new SecureSessionStore(SplashActivity.this);
            if (store.hasSession()) {
                FirebaseAuthService.refreshSessionIfNeeded(SplashActivity.this,
                        new FirebaseAuthService.AuthCallback() {
                            @Override
                            public void onSuccess(SecureSessionStore.Session session) {
                                startActivity(new Intent(SplashActivity.this, MainActivity.class));
                                finish();
                            }

                            @Override
                            public void onError(String message) {
                                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                                finish();
                            }
                        });
            } else {
                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                finish();
            }
        }, 950);
    }
}
