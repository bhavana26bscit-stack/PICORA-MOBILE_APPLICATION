package com.picora.heritage;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_OPEN_MAP_ID = "open_map_id";

    private Prefs prefs;
    private DatabaseHelper db;
    private ThemeHelper th;
    private String lastLang = "en";
    private String lastTheme = "system";

    private int activeTab = 0; // 0=Home, 1=Explore, 2=Map, 3=Quiz, 4=Saved
    private String exploreCategory = "all";
    private String exploreQuery = "";
    private String mapRegion = "all";
    private boolean mapGlobalMode = false;
    private String selectedMapId = "taj_mahal";

    // Quiz state
    private int quizIndex = 0;
    private int quizScore = 0;
    private int quizSelectedOption = -1;
    private boolean quizAnswered = false;
    private boolean quizFinished = false;

    private FrameLayout contentContainer;
    private LinearLayout bottomNav;
    private LinearLayout topBarContainer;
    private LinearLayout offlineBanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new Prefs(this);
        lastLang = prefs.getLanguage();
        lastTheme = prefs.getThemeMode();
        Prefs.applyTheme(lastTheme);
        super.onCreate(savedInstanceState);

        db = DatabaseHelper.get(this);
        th = new ThemeHelper(this);
        NotificationHelper.ensureChannel(this);

        handleIncomingIntent(getIntent());
        buildShell();
        renderTab(false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
        renderTab(true);
        updateNavHighlights();
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent != null && intent.hasExtra(EXTRA_OPEN_MAP_ID)) {
            String target = intent.getStringExtra(EXTRA_OPEN_MAP_ID);
            if (target != null && !target.isEmpty()) {
                selectedMapId = target;
                HeritageItem found = HeritageRepository.findById(this, target);
                if (found != null && "Global".equals(found.region)) {
                    mapGlobalMode = true;
                    mapRegion = "Global";
                } else {
                    mapGlobalMode = false;
                    mapRegion = "all";
                }
                activeTab = 2;
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!new SecureSessionStore(this).hasSession()) {
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
            return;
        }
        String newLang = prefs.getLanguage();
        String newTheme = prefs.getThemeMode();
        if (!newTheme.equals(lastTheme)) {
            lastTheme = newTheme;
            recreate();
            return;
        }
        if (!newLang.equals(lastLang)) {
            lastLang = newLang;
            buildShell();
        } else {
            updateOfflineBanner();
        }
        renderTab(false);
        updateNavHighlights();
    }

    private void buildShell() {
        th = new ThemeHelper(this);
        String lang = prefs.getLanguage();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.bg);

        // Clean Blue & White Top App Bar
        topBarContainer = new LinearLayout(this);
        topBarContainer.setOrientation(LinearLayout.HORIZONTAL);
        topBarContainer.setGravity(Gravity.CENTER_VERTICAL);
        topBarContainer.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12));
        topBarContainer.setBackgroundColor(th.card);
        topBarContainer.setElevation(ThemeHelper.dp(this, 2));

        ImageView logo = new ImageView(this);
        int lSize = ThemeHelper.dp(this, 38);
        logo.setLayoutParams(new LinearLayout.LayoutParams(lSize, lSize));
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 11)));
        logo.setClipToOutline(true);
        logo.setImageResource(R.drawable.picora_logo);
        logo.setContentDescription("PICORA");
        topBarContainer.addView(logo);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.leftMargin = ThemeHelper.dp(this, 12);
        titleCol.setLayoutParams(tcLp);

        TextView brand = new TextView(this);
        brand.setText("PICORA");
        brand.setTextSize(19);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(0.10f);
        brand.setTextColor(th.dark ? th.secondary : th.darkNavy);
        titleCol.addView(brand);

        TextView tag = new TextView(this);
        tag.setText(Strings.get(lang, "tagline"));
        tag.setTextSize(11.5f);
        tag.setTextColor(th.textMuted);
        tag.setMaxLines(1);
        titleCol.addView(tag);
        topBarContainer.addView(titleCol);

        TextView settingsBtn = new TextView(this);
        settingsBtn.setText("⚙");
        settingsBtn.setTextSize(21);
        settingsBtn.setTextColor(th.primary);
        settingsBtn.setGravity(Gravity.CENTER);
        settingsBtn.setMinWidth(ThemeHelper.dp(this, 44));
        settingsBtn.setMinHeight(ThemeHelper.dp(this, 44));
        settingsBtn.setBackground(ThemeHelper.bordered(th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 12), 2));
        settingsBtn.setContentDescription(Strings.get(lang, "settings"));
        settingsBtn.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        topBarContainer.addView(settingsBtn);

        root.addView(topBarContainer);

        // Offline Banner (visible only when offline)
        offlineBanner = new LinearLayout(this);
        offlineBanner.setOrientation(LinearLayout.HORIZONTAL);
        offlineBanner.setGravity(Gravity.CENTER_VERTICAL);
        offlineBanner.setBackgroundColor(th.warnBg);
        offlineBanner.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 8),
                ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 8));
        TextView offText = new TextView(this);
        offText.setText("⚠  " + Strings.get(lang, "offline_banner"));
        offText.setTextSize(12);
        offText.setTypeface(Typeface.DEFAULT_BOLD);
        offText.setTextColor(th.warnText);
        offlineBanner.addView(offText);
        root.addView(offlineBanner);
        updateOfflineBanner();

        // Active tab body container
        contentContainer = new FrameLayout(this);
        root.addView(contentContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Subtle Blue Border Divider above bottom nav
        View div = new View(this);
        div.setBackgroundColor(th.cardBorder);
        root.addView(div, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 1)));

        // Blue & White Bottom Navigation Bar (5 tabs)
        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setBackgroundColor(th.navBg);
        bottomNav.setElevation(ThemeHelper.dp(this, 6));
        bottomNav.setPadding(ThemeHelper.dp(this, 6), ThemeHelper.dp(this, 7),
                ThemeHelper.dp(this, 6), ThemeHelper.dp(this, 9));

        String[] icons = {"⌂", "❖", "◎", "?", "♥"};
        String[] keys = {"nav_home", "nav_explore", "nav_map", "nav_quiz", "nav_saved"};
        for (int i = 0; i < 5; i++) {
            final int tabIdx = i;
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(ThemeHelper.dp(this, 56));
            tab.setContentDescription(Strings.get(lang, keys[i]));
            tab.setPadding(ThemeHelper.dp(this, 4), ThemeHelper.dp(this, 6),
                    ThemeHelper.dp(this, 4), ThemeHelper.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tab.setLayoutParams(lp);

            TextView icon = new TextView(this);
            icon.setText(icons[i]);
            icon.setTextSize(18);
            icon.setGravity(Gravity.CENTER);
            icon.setTypeface(Typeface.DEFAULT_BOLD);
            tab.addView(icon);

            TextView label = new TextView(this);
            label.setText(Strings.get(lang, keys[i]));
            label.setTextSize(11);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(1);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            llp.topMargin = ThemeHelper.dp(this, 2);
            label.setLayoutParams(llp);
            tab.addView(label);

            tab.setOnClickListener(v -> {
                if (activeTab != tabIdx) {
                    activeTab = tabIdx;
                    renderTab(true);
                    updateNavHighlights();
                }
            });
            bottomNav.addView(tab);
        }

        root.addView(bottomNav);
        setContentView(root);
        updateNavHighlights();
    }

    private void updateOfflineBanner() {
        if (offlineBanner == null) return;
        offlineBanner.setVisibility(HeritageRepository.isOnline(this) ? View.GONE : View.VISIBLE);
    }

    private void updateNavHighlights() {
        if (bottomNav == null) return;
        for (int i = 0; i < bottomNav.getChildCount(); i++) {
            LinearLayout tab = (LinearLayout) bottomNav.getChildAt(i);
            boolean sel = i == activeTab;
            tab.setBackground(sel ? ThemeHelper.rounded(th.primarySoft, ThemeHelper.dp(this, 14)) : null);
            TextView icon = (TextView) tab.getChildAt(0);
            TextView label = (TextView) tab.getChildAt(1);
            icon.setTextColor(sel ? th.primary : th.textMuted);
            label.setTextColor(sel ? th.primary : th.textMuted);
            label.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    private void renderTab(boolean animate) {
        contentContainer.removeAllViews();
        View view;
        switch (activeTab) {
            case 0:
                view = buildHomeTab();
                break;
            case 1:
                view = buildExploreTab();
                break;
            case 2:
                view = buildMapTab();
                break;
            case 3:
                view = buildQuizTab();
                break;
            case 4:
                view = buildSavedTab();
                break;
            default:
                view = buildHomeTab();
        }
        contentContainer.addView(view);
        if (animate) {
            view.setAlpha(0f);
            view.setTranslationY(ThemeHelper.dp(this, 10));
            view.animate().alpha(1f).translationY(0f).setDuration(220).start();
        }
    }

    // ===================== TAB 0: HOME & DAILY DISCOVERY =====================
    private View buildHomeTab() {
        String lang = prefs.getLanguage();
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 24));

        // Sleek Navy-to-Blue Welcome Banner
        LinearLayout welcome = new LinearLayout(this);
        welcome.setOrientation(LinearLayout.VERTICAL);
        welcome.setBackground(ThemeHelper.gradientHeader(
                Color.parseColor("#0D2B45"), Color.parseColor("#1565C0"), ThemeHelper.dp(this, 22)));
        welcome.setElevation(ThemeHelper.dp(this, 3));
        welcome.setPadding(ThemeHelper.dp(this, 18), ThemeHelper.dp(this, 16),
                ThemeHelper.dp(this, 18), ThemeHelper.dp(this, 16));

        TextView wEyebrow = new TextView(this);
        wEyebrow.setText("✦  INDIAN & WORLD HERITAGE ARCHIVE");
        wEyebrow.setTextSize(10.5f);
        wEyebrow.setTypeface(Typeface.DEFAULT_BOLD);
        wEyebrow.setLetterSpacing(0.08f);
        wEyebrow.setTextColor(Color.parseColor("#90CAF9"));
        welcome.addView(wEyebrow);

        TextView wTitle = new TextView(this);
        wTitle.setText("Discover real stories behind iconic heritage photos");
        if ("ta".equals(lang)) wTitle.setText("உண்மையான பாரம்பரியப் புகைப்படக் கதைகளை அறியுங்கள்");
        if ("hi".equals(lang)) wTitle.setText("वास्तविक धरोहर तस्वीरों की कहानियाँ खोजें");
        wTitle.setTextSize(19);
        wTitle.setTypeface(Typeface.DEFAULT_BOLD);
        wTitle.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams wtLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wtLp.topMargin = ThemeHelper.dp(this, 4);
        wTitle.setLayoutParams(wtLp);
        welcome.addView(wTitle);

        // Compact metrics inside banner
        LinearLayout wStats = new LinearLayout(this);
        wStats.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wsLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wsLp.topMargin = ThemeHelper.dp(this, 12);
        wStats.setLayoutParams(wsLp);

        int best = db.getBestScorePercent();
        wStats.addView(bannerStat(String.valueOf(HeritageRepository.getItems(this).size()),
                Strings.get(lang, "offline_ready"), 0));
        wStats.addView(bannerStat(String.valueOf(db.getSavedCount()),
                Strings.get(lang, "saved_count"), 8));
        wStats.addView(bannerStat(best < 0 ? "—" : best + "%",
                Strings.get(lang, "best_score"), 8));
        welcome.addView(wStats);
        body.addView(welcome);

        // Daily Heritage Discovery Hero Card
        HeritageItem daily = HeritageRepository.getDailyDiscovery(this);
        if (daily != null) {
            db.markDailyViewed(HeritageRepository.todayKey(), daily.id);
            HeritageItem.LocalizedContent dc = daily.content(lang);

            LinearLayout hero = new LinearLayout(this);
            hero.setOrientation(LinearLayout.VERTICAL);
            hero.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 22), 2));
            hero.setElevation(ThemeHelper.dp(this, 2));
            hero.setClipToOutline(true);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            hlp.topMargin = ThemeHelper.dp(this, 14);
            hero.setLayoutParams(hlp);

            FrameLayout imgFrame = new FrameLayout(this);
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 210)));
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Bitmap bmp = ImageLoader.loadAsset(this, daily.assetImage, 960, 560);
            if (bmp != null) iv.setImageBitmap(bmp);
            iv.setContentDescription(dc.title);
            iv.setOnClickListener(v -> openDetail(daily.id));
            imgFrame.addView(iv);

            TextView badgeOverlay = new TextView(this);
            badgeOverlay.setText("✦  " + Strings.get(lang, "daily_badge"));
            badgeOverlay.setTextSize(10.5f);
            badgeOverlay.setTypeface(Typeface.DEFAULT_BOLD);
            badgeOverlay.setLetterSpacing(0.06f);
            badgeOverlay.setTextColor(Color.WHITE);
            badgeOverlay.setBackground(ThemeHelper.rounded(Color.parseColor("#CC1565C0"), ThemeHelper.dp(this, 14)));
            badgeOverlay.setPadding(ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 5),
                    ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 5));
            FrameLayout.LayoutParams boLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.START);
            boLp.leftMargin = ThemeHelper.dp(this, 12);
            boLp.topMargin = ThemeHelper.dp(this, 12);
            imgFrame.addView(badgeOverlay, boLp);
            hero.addView(imgFrame);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 14),
                    ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 16));

            TextView title = new TextView(this);
            title.setText(dc.title);
            title.setTextSize(21);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(th.dark ? th.text : th.darkNavy);
            info.addView(title);

            TextView sub = new TextView(this);
            sub.setText(dc.subtitle);
            sub.setTextSize(13);
            sub.setTextColor(th.primary);
            sub.setTypeface(Typeface.DEFAULT_BOLD);
            info.addView(sub);

            TextView desc = new TextView(this);
            desc.setText(dc.explanation);
            desc.setTextSize(13.5f);
            desc.setTextColor(th.textMuted);
            desc.setLineSpacing(4, 1.15f);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dLp.topMargin = ThemeHelper.dp(this, 8);
            desc.setLayoutParams(dLp);
            info.addView(desc);

            if (!dc.facts.isEmpty()) {
                TextView factBox = new TextView(this);
                factBox.setText("💡  " + dc.facts.get(0));
                factBox.setTextSize(12.5f);
                factBox.setTextColor(th.dark ? th.text : th.darkNavy);
                factBox.setBackground(ThemeHelper.bordered(
                        th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 12), 1));
                factBox.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 9),
                        ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 9));
                LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                fLp.topMargin = ThemeHelper.dp(this, 10);
                factBox.setLayoutParams(fLp);
                info.addView(factBox);
            }

            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            brLp.topMargin = ThemeHelper.dp(this, 12);
            btnRow.setLayoutParams(brLp);

            Button readBtn = new Button(this);
            readBtn.setText(Strings.get(lang, "explore_story"));
            readBtn.setAllCaps(false);
            readBtn.setTypeface(Typeface.DEFAULT_BOLD);
            readBtn.setTextColor(Color.WHITE);
            readBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 12)));
            readBtn.setOnClickListener(v -> openDetail(daily.id));
            btnRow.addView(readBtn, new LinearLayout.LayoutParams(0, ThemeHelper.dp(this, 46), 1f));

            boolean isSaved = db.isSaved(daily.id);
            TextView saveChip = new TextView(this);
            saveChip.setText(isSaved ? "♥ " + Strings.get(lang, "saved") : "♡ " + Strings.get(lang, "save"));
            saveChip.setGravity(Gravity.CENTER);
            saveChip.setTextSize(13.5f);
            saveChip.setTypeface(Typeface.DEFAULT_BOLD);
            saveChip.setTextColor(isSaved ? Color.WHITE : th.primary);
            saveChip.setBackground(ThemeHelper.bordered(
                    isSaved ? th.primary : th.primarySoft, th.primary, ThemeHelper.dp(this, 12), 2));
            saveChip.setPadding(ThemeHelper.dp(this, 14), 0, ThemeHelper.dp(this, 14), 0);
            LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, ThemeHelper.dp(this, 46));
            scLp.leftMargin = ThemeHelper.dp(this, 10);
            saveChip.setLayoutParams(scLp);
            saveChip.setOnClickListener(v -> {
                boolean s = db.toggleSaved(daily.id);
                Toast.makeText(this, Strings.get(lang, s ? "saved_toast" : "removed_toast"), Toast.LENGTH_SHORT).show();
                renderTab(false);
            });
            btnRow.addView(saveChip);
            info.addView(btnRow);
            hero.addView(info);
            body.addView(hero);
        }

        // Heritage Category Cards Grid (2x2)
        body.addView(sectionHeading(Strings.get(lang, "quick_actions"), 18));
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(categoryCard("monument", "🏛", Strings.get(lang, "cat_monument"), countCat("monument"), 0));
        row1.addView(categoryCard("temple", "🛕", Strings.get(lang, "cat_temple"), countCat("temple"), 10));
        body.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r2Lp.topMargin = ThemeHelper.dp(this, 10);
        row2.setLayoutParams(r2Lp);
        row2.addView(categoryCard("architecture", "🏰", Strings.get(lang, "cat_architecture"), countCat("architecture"), 0));
        row2.addView(categoryCard("living_heritage", "🛶", Strings.get(lang, "cat_living_heritage"), countCat("living_heritage"), 10));
        body.addView(row2);

        // Featured Collection Preview (show iconic global + Indian picks!)
        body.addView(sectionHeading(Strings.get(lang, "featured_collection"), 18));
        String[] showcase = {"taj_mahal", "petra", "angkor_wat", "colosseum", "great_wall", "banarasi_heritage"};
        for (String id : showcase) {
            HeritageItem it = HeritageRepository.findById(this, id);
            if (it != null) body.addView(heritageListCard(it, lang));
        }

        scroll.addView(body);
        return scroll;
    }

    private LinearLayout bannerStat(String val, String label, int leftDp) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(ThemeHelper.rounded(Color.parseColor("#26FFFFFF"), ThemeHelper.dp(this, 12)));
        box.setPadding(ThemeHelper.dp(this, 8), ThemeHelper.dp(this, 8),
                ThemeHelper.dp(this, 8), ThemeHelper.dp(this, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (leftDp > 0) lp.leftMargin = ThemeHelper.dp(this, leftDp);
        box.setLayoutParams(lp);

        TextView v = new TextView(this);
        v.setText(val);
        v.setTextSize(18);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Color.WHITE);
        box.addView(v);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(10.5f);
        l.setTextColor(Color.parseColor("#EAF3FF"));
        box.addView(l);
        return box;
    }

    private int countCat(String cat) {
        int n = 0;
        for (HeritageItem it : HeritageRepository.getItems(this)) {
            if (cat.equals(it.category)) n++;
        }
        return n;
    }

    private LinearLayout categoryCard(String catKey, String emoji, String title, int count, int leftDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 16), 2));
        card.setElevation(ThemeHelper.dp(this, 1));
        card.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (leftDp > 0) lp.leftMargin = ThemeHelper.dp(this, leftDp);
        card.setLayoutParams(lp);
        card.setOnClickListener(v -> {
            exploreCategory = catKey;
            exploreQuery = "";
            switchTab(1);
        });

        TextView iconBg = new TextView(this);
        iconBg.setText(emoji);
        iconBg.setTextSize(19);
        iconBg.setGravity(Gravity.CENTER);
        iconBg.setBackground(ThemeHelper.rounded(th.primarySoft, ThemeHelper.dp(this, 12)));
        iconBg.setLayoutParams(new LinearLayout.LayoutParams(
                ThemeHelper.dp(this, 42), ThemeHelper.dp(this, 42)));
        card.addView(iconBg);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = ThemeHelper.dp(this, 10);
        col.setLayoutParams(clp);

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(13.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(th.dark ? th.text : th.darkNavy);
        tv.setMaxLines(1);
        col.addView(tv);

        TextView ct = new TextView(this);
        ct.setText(count + " items");
        ct.setTextSize(11.5f);
        ct.setTextColor(th.primary);
        col.addView(ct);

        card.addView(col);
        return card;
    }

    // ===================== TAB 1: EXPLORE GALLERY =====================
    private View buildExploreTab() {
        String lang = prefs.getLanguage();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Search input
        LinearLayout searchWrap = new LinearLayout(this);
        searchWrap.setOrientation(LinearLayout.HORIZONTAL);
        searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 6));

        EditText search = new EditText(this);
        search.setText(exploreQuery);
        search.setHint(Strings.get(lang, "search_hint"));
        search.setHintTextColor(th.textMuted);
        search.setTextColor(th.text);
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 14), 2));
        search.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 11),
                ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 11));
        searchWrap.addView(search, new LinearLayout.LayoutParams(0, ThemeHelper.dp(this, 48), 1f));
        root.addView(searchWrap);

        // Category chips
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 4),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 8));
        String[] cats = {"all", "monument", "temple", "architecture", "living_heritage"};
        for (String cat : cats) {
            boolean sel = cat.equals(exploreCategory);
            TextView cView = new TextView(this);
            cView.setText(Strings.get(lang, "cat_" + cat));
            cView.setTextSize(13);
            cView.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            cView.setTextColor(sel ? Color.WHITE : th.text);
            cView.setBackground(ThemeHelper.bordered(
                    sel ? th.primary : th.card, sel ? th.primary : th.cardBorder, ThemeHelper.dp(this, 18), 2));
            cView.setPadding(ThemeHelper.dp(this, 15), ThemeHelper.dp(this, 8),
                    ThemeHelper.dp(this, 15), ThemeHelper.dp(this, 8));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = ThemeHelper.dp(this, 8);
            cView.setLayoutParams(clp);
            cView.setOnClickListener(v -> {
                exploreCategory = cat;
                renderTab(false);
            });
            chips.addView(cView);
        }
        hsv.addView(chips);
        root.addView(hsv);

        ScrollView scroll = new ScrollView(this);
        LinearLayout listWrap = new LinearLayout(this);
        listWrap.setOrientation(LinearLayout.VERTICAL);
        listWrap.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 4),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 24));
        populateExploreList(listWrap, lang);
        scroll.addView(listWrap);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                exploreQuery = HeritageRepository.sanitizeSearch(s.toString());
                listWrap.removeAllViews();
                populateExploreList(listWrap, lang);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        return root;
    }

    private void populateExploreList(LinearLayout target, String lang) {
        String q = exploreQuery.toLowerCase(Locale.ROOT);
        int shown = 0;
        for (HeritageItem item : HeritageRepository.getItems(this)) {
            if (!"all".equals(exploreCategory) && !exploreCategory.equals(item.category)) continue;
            HeritageItem.LocalizedContent c = item.content(lang);
            if (!q.isEmpty()) {
                String hay = (c.title + " " + c.subtitle + " " + item.state + " " + item.region + " " + item.era)
                        .toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            target.addView(heritageListCard(item, lang));
            shown++;
        }
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText(Strings.get(lang, "no_results"));
            empty.setTextSize(15);
            empty.setTextColor(th.textMuted);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(ThemeHelper.dp(this, 24), ThemeHelper.dp(this, 48),
                    ThemeHelper.dp(this, 24), ThemeHelper.dp(this, 48));
            target.addView(empty);
        }
    }

    // ===================== TAB 2: INTERACTIVE BLUE & WHITE MAP =====================
    private View buildMapTab() {
        String lang = prefs.getLanguage();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 12));

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout hCol = new LinearLayout(this);
        hCol.setOrientation(LinearLayout.VERTICAL);
        hCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView head = new TextView(this);
        head.setText(Strings.get(lang, "map_title"));
        head.setTextSize(18);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(th.dark ? th.text : th.darkNavy);
        hCol.addView(head);
        TextView hint = new TextView(this);
        hint.setText(Strings.get(lang, "map_hint"));
        hint.setTextSize(12);
        hint.setTextColor(th.textMuted);
        hCol.addView(hint);
        headerRow.addView(hCol);

        // India / World toggle pill
        TextView modeBtn = new TextView(this);
        modeBtn.setText(mapGlobalMode ? Strings.get(lang, "map_india") : Strings.get(lang, "map_world"));
        modeBtn.setTextSize(12);
        modeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        modeBtn.setTextColor(Color.WHITE);
        modeBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
        modeBtn.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 8),
                ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 8));
        modeBtn.setOnClickListener(v -> {
            mapGlobalMode = !mapGlobalMode;
            mapRegion = mapGlobalMode ? "all" : "all";
            renderTab(false);
        });
        headerRow.addView(modeBtn);
        root.addView(headerRow);

        // Region chips
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, ThemeHelper.dp(this, 8), 0, ThemeHelper.dp(this, 8));
        String[] regions = {"all", "North", "South", "East", "West", "Central", "Northeast", "Global"};
        for (String r : regions) {
            boolean sel = r.equals(mapRegion);
            TextView cView = new TextView(this);
            cView.setText(Strings.get(lang, "reg_" + r));
            cView.setTextSize(12.5f);
            cView.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            cView.setTextColor(sel ? Color.WHITE : th.text);
            cView.setBackground(ThemeHelper.bordered(
                    sel ? (th.dark ? th.primary : th.darkNavy) : th.card,
                    sel ? (th.dark ? th.primary : th.darkNavy) : th.cardBorder,
                    ThemeHelper.dp(this, 16), 2));
            cView.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 7),
                    ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 7));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = ThemeHelper.dp(this, 6);
            cView.setLayoutParams(clp);
            cView.setOnClickListener(v -> {
                mapRegion = r;
                if ("Global".equals(r)) mapGlobalMode = true;
                else if (!"all".equals(r)) mapGlobalMode = false;
                renderTab(false);
            });
            chips.addView(cView);
        }
        hsv.addView(chips);
        root.addView(hsv);

        List<HeritageItem> filtered = new ArrayList<>();
        HeritageItem selectedItem = null;
        for (HeritageItem item : HeritageRepository.getItems(this)) {
            boolean matchesReg = "all".equals(mapRegion) || mapRegion.equals(item.region);
            boolean visibleInMode = mapGlobalMode || !"Global".equals(item.region);
            if (matchesReg && visibleInMode) {
                filtered.add(item);
                if (item.id.equals(selectedMapId)) selectedItem = item;
            }
        }
        if (selectedItem == null && !filtered.isEmpty()) {
            selectedItem = filtered.get(0);
            selectedMapId = selectedItem.id;
        }

        // Map frame with zoom controls overlay
        FrameLayout mapFrame = new FrameLayout(this);
        mapFrame.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 20), 2));
        mapFrame.setElevation(ThemeHelper.dp(this, 2));
        IndiaMapView mapView = new IndiaMapView(this, th);
        mapView.setData(filtered, selectedMapId, lang, mapGlobalMode);
        mapFrame.addView(mapView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout zoomCol = new LinearLayout(this);
        zoomCol.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams zLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        zLp.topMargin = ThemeHelper.dp(this, 10);
        zLp.rightMargin = ThemeHelper.dp(this, 10);
        zoomCol.addView(zoomButton("+", Strings.get(lang, "zoom_in"), () -> mapView.zoomBy(1.35f)));
        zoomCol.addView(zoomButton("−", Strings.get(lang, "zoom_out"), () -> mapView.zoomBy(0.75f)));
        zoomCol.addView(zoomButton("↺", Strings.get(lang, "zoom_reset"), mapView::resetView));
        mapFrame.addView(zoomCol, zLp);

        root.addView(mapFrame, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout sheetSlot = new FrameLayout(this);
        LinearLayout.LayoutParams ssLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ssLp.topMargin = ThemeHelper.dp(this, 10);
        sheetSlot.setLayoutParams(ssLp);
        if (selectedItem != null) {
            sheetSlot.addView(buildMapSheet(selectedItem, lang));
        }
        root.addView(sheetSlot);

        mapView.setOnPinSelectedListener(item -> {
            selectedMapId = item.id;
            sheetSlot.removeAllViews();
            sheetSlot.addView(buildMapSheet(item, lang));
        });

        return root;
    }

    private TextView zoomButton(String symbol, String desc, Runnable onTap) {
        TextView btn = new TextView(this);
        btn.setText(symbol);
        btn.setTextSize(17);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(th.primary);
        btn.setGravity(Gravity.CENTER);
        btn.setContentDescription(desc);
        btn.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 10), 2));
        btn.setElevation(ThemeHelper.dp(this, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ThemeHelper.dp(this, 38), ThemeHelper.dp(this, 38));
        lp.bottomMargin = ThemeHelper.dp(this, 6);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onTap.run());
        return btn;
    }

    private View buildMapSheet(HeritageItem item, String lang) {
        HeritageItem.LocalizedContent c = item.content(lang);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ThemeHelper.bordered(th.card, th.primary, ThemeHelper.dp(this, 18), 2));
        card.setElevation(ThemeHelper.dp(this, 2));
        card.setPadding(ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10));
        card.setOnClickListener(v -> openDetail(item.id));

        ImageView iv = new ImageView(this);
        int sz = ThemeHelper.dp(this, 88);
        iv.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(ThemeHelper.rounded(th.primarySoft, ThemeHelper.dp(this, 12)));
        iv.setClipToOutline(true);
        Bitmap bmp = ImageLoader.loadAsset(this, item.assetImage, 320, 320);
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setContentDescription(c.title);
        card.addView(iv);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = ThemeHelper.dp(this, 12);
        info.setLayoutParams(ilp);

        TextView title = new TextView(this);
        title.setText(c.title);
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(th.dark ? th.text : th.darkNavy);
        info.addView(title);

        TextView meta = new TextView(this);
        meta.setText(item.state + " • " + item.yearLabel);
        meta.setTextSize(12);
        meta.setTypeface(Typeface.DEFAULT_BOLD);
        meta.setTextColor(th.primary);
        info.addView(meta);

        TextView imp = new TextView(this);
        imp.setText(c.historicalImportance);
        imp.setTextSize(12);
        imp.setTextColor(th.textMuted);
        imp.setMaxLines(2);
        LinearLayout.LayoutParams implp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        implp.topMargin = ThemeHelper.dp(this, 3);
        imp.setLayoutParams(implp);
        info.addView(imp);

        TextView cta = new TextView(this);
        cta.setText(Strings.get(lang, "explore_story") + " →");
        cta.setTextSize(12.5f);
        cta.setTypeface(Typeface.DEFAULT_BOLD);
        cta.setTextColor(th.primary);
        LinearLayout.LayoutParams ctlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ctlp.topMargin = ThemeHelper.dp(this, 4);
        cta.setLayoutParams(ctlp);
        info.addView(cta);

        card.addView(info);
        return card;
    }

    // ===================== TAB 3: QUIZ & KNOWLEDGE TESTING =====================
    private View buildQuizTab() {
        String lang = prefs.getLanguage();
        List<QuizQuestion> questions = HeritageRepository.getQuestions(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 24));

        TextView title = new TextView(this);
        title.setText(Strings.get(lang, "quiz_title"));
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(th.dark ? th.text : th.darkNavy);
        body.addView(title);

        TextView sub = new TextView(this);
        sub.setText(Strings.get(lang, "quiz_sub"));
        sub.setTextSize(13);
        sub.setTextColor(th.textMuted);
        body.addView(sub);

        if (questions.isEmpty()) {
            scroll.addView(body);
            return scroll;
        }

        if (quizFinished) {
            int pct = Math.round(quizScore * 100f / questions.size());
            LinearLayout res = new LinearLayout(this);
            res.setOrientation(LinearLayout.VERTICAL);
            res.setGravity(Gravity.CENTER);
            res.setBackground(ThemeHelper.gradientHeader(
                    Color.parseColor("#0D2B45"), Color.parseColor("#1565C0"), ThemeHelper.dp(this, 22)));
            res.setElevation(ThemeHelper.dp(this, 3));
            int p = ThemeHelper.dp(this, 24);
            res.setPadding(p, p, p, p);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = ThemeHelper.dp(this, 16);
            res.setLayoutParams(rlp);

            TextView rt = new TextView(this);
            rt.setText(Strings.get(lang, "results_title"));
            rt.setTextSize(22);
            rt.setTypeface(Typeface.DEFAULT_BOLD);
            rt.setTextColor(Color.WHITE);
            res.addView(rt);

            TextView scoreBig = new TextView(this);
            scoreBig.setText(quizScore + " / " + questions.size() + "  (" + pct + "%)");
            scoreBig.setTextSize(34);
            scoreBig.setTypeface(Typeface.DEFAULT_BOLD);
            scoreBig.setTextColor(Color.parseColor("#EAF3FF"));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = ThemeHelper.dp(this, 12);
            scoreBig.setLayoutParams(slp);
            res.addView(scoreBig);

            TextView msg = new TextView(this);
            msg.setText(Strings.get(lang, pct >= 80 ? "results_great" : (pct >= 50 ? "results_good" : "results_try")));
            msg.setTextSize(15);
            msg.setTextColor(Color.parseColor("#DCEEFF"));
            msg.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.topMargin = ThemeHelper.dp(this, 8);
            msg.setLayoutParams(mlp);
            res.addView(msg);

            Button retry = new Button(this);
            retry.setText(Strings.get(lang, "retry_quiz"));
            retry.setAllCaps(false);
            retry.setTypeface(Typeface.DEFAULT_BOLD);
            retry.setTextColor(Color.parseColor("#0D2B45"));
            retry.setBackground(ThemeHelper.rounded(Color.WHITE, ThemeHelper.dp(this, 14)));
            LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 48));
            btLp.topMargin = ThemeHelper.dp(this, 18);
            retry.setLayoutParams(btLp);
            retry.setOnClickListener(v -> {
                quizIndex = 0;
                quizScore = 0;
                quizSelectedOption = -1;
                quizAnswered = false;
                quizFinished = false;
                renderTab(true);
            });
            res.addView(retry);
            body.addView(res);
        } else {
            QuizQuestion q = questions.get(quizIndex);
            QuizQuestion.LocalizedQuestion lq = q.content(lang);

            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(questions.size());
            pb.setProgress(quizIndex + 1);
            pb.getProgressDrawable().setColorFilter(th.primary, android.graphics.PorterDuff.Mode.SRC_IN);
            LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 10));
            pblp.topMargin = ThemeHelper.dp(this, 14);
            pb.setLayoutParams(pblp);
            body.addView(pb);

            TextView counter = new TextView(this);
            counter.setText(Strings.get(lang, "question_of") + " " + (quizIndex + 1) + " / " + questions.size()
                    + "   •   Score: " + quizScore);
            counter.setTextSize(12.5f);
            counter.setTypeface(Typeface.DEFAULT_BOLD);
            counter.setTextColor(th.primary);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = ThemeHelper.dp(this, 8);
            counter.setLayoutParams(clp);
            body.addView(counter);

            LinearLayout qCard = new LinearLayout(this);
            qCard.setOrientation(LinearLayout.VERTICAL);
            qCard.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 20), 2));
            qCard.setElevation(ThemeHelper.dp(this, 2));
            int qp = ThemeHelper.dp(this, 18);
            qCard.setPadding(qp, qp, qp, qp);
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            qlp.topMargin = ThemeHelper.dp(this, 10);
            qCard.setLayoutParams(qlp);

            TextView qText = new TextView(this);
            qText.setText(lq.question);
            qText.setTextSize(17.5f);
            qText.setTypeface(Typeface.DEFAULT_BOLD);
            qText.setTextColor(th.dark ? th.text : th.darkNavy);
            qText.setLineSpacing(5, 1.15f);
            qCard.addView(qText);

            String[] letters = {"A", "B", "C", "D"};
            for (int i = 0; i < lq.options.size(); i++) {
                final int idx = i;
                int bg = th.bg;
                int stroke = th.cardBorder;
                int txtCol = th.text;
                if (quizAnswered) {
                    if (idx == q.correctIndex) {
                        bg = th.successBg;
                        stroke = th.success;
                        txtCol = th.success;
                    } else if (idx == quizSelectedOption) {
                        bg = th.errorBg;
                        stroke = th.error;
                        txtCol = th.error;
                    }
                }
                TextView opt = new TextView(this);
                opt.setText(letters[idx] + ".  " + lq.options.get(i));
                opt.setTextSize(14.5f);
                opt.setTextColor(txtCol);
                opt.setTypeface(quizAnswered && (idx == q.correctIndex || idx == quizSelectedOption)
                        ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                opt.setBackground(ThemeHelper.bordered(bg, stroke, ThemeHelper.dp(this, 14), 2));
                opt.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 13),
                        ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 13));
                opt.setMinHeight(ThemeHelper.dp(this, 50));
                opt.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                olp.topMargin = ThemeHelper.dp(this, 10);
                opt.setLayoutParams(olp);
                if (!quizAnswered) {
                    opt.setOnClickListener(v -> {
                        quizSelectedOption = idx;
                        quizAnswered = true;
                        if (idx == q.correctIndex) quizScore++;
                        renderTab(false);
                    });
                }
                qCard.addView(opt);
            }

            if (quizAnswered) {
                boolean isRight = quizSelectedOption == q.correctIndex;
                LinearLayout expBox = new LinearLayout(this);
                expBox.setOrientation(LinearLayout.VERTICAL);
                expBox.setBackground(ThemeHelper.bordered(
                        isRight ? th.successBg : th.primarySoft,
                        isRight ? th.success : th.primary,
                        ThemeHelper.dp(this, 14), 1));
                expBox.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12),
                        ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12));
                LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                elp.topMargin = ThemeHelper.dp(this, 14);
                expBox.setLayoutParams(elp);

                TextView status = new TextView(this);
                status.setText((isRight ? "✓  " : "ℹ  ")
                        + Strings.get(lang, isRight ? "correct_label" : "wrong_label"));
                status.setTextSize(13.5f);
                status.setTypeface(Typeface.DEFAULT_BOLD);
                status.setTextColor(isRight ? th.success : th.primary);
                expBox.addView(status);

                TextView exp = new TextView(this);
                exp.setText(lq.explanation);
                exp.setTextSize(13.5f);
                exp.setTextColor(th.text);
                exp.setLineSpacing(4, 1.15f);
                LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                xlp.topMargin = ThemeHelper.dp(this, 4);
                exp.setLayoutParams(xlp);
                expBox.addView(exp);
                qCard.addView(expBox);

                Button next = new Button(this);
                boolean isLast = quizIndex >= questions.size() - 1;
                next.setText(Strings.get(lang, isLast ? "see_results" : "next_question"));
                next.setAllCaps(false);
                next.setTypeface(Typeface.DEFAULT_BOLD);
                next.setTextColor(Color.WHITE);
                next.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 48));
                nlp.topMargin = ThemeHelper.dp(this, 14);
                next.setLayoutParams(nlp);
                next.setOnClickListener(v -> {
                    if (isLast) {
                        db.addQuizAttempt(quizScore, questions.size());
                        quizFinished = true;
                    } else {
                        quizIndex++;
                        quizSelectedOption = -1;
                        quizAnswered = false;
                    }
                    renderTab(true);
                });
                qCard.addView(next);
            }
            body.addView(qCard);
        }

        // Saved Quiz History
        body.addView(sectionHeading(Strings.get(lang, "recent_attempts"), 20));
        List<DatabaseHelper.QuizAttempt> attempts = db.getRecentAttempts(5);
        if (attempts.isEmpty()) {
            TextView none = new TextView(this);
            none.setText(Strings.get(lang, "no_attempts"));
            none.setTextSize(13);
            none.setTextColor(th.textMuted);
            body.addView(none);
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
            for (DatabaseHelper.QuizAttempt a : attempts) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 14), 2));
                row.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12),
                        ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 12));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = ThemeHelper.dp(this, 8);
                row.setLayoutParams(rlp);

                TextView dt = new TextView(this);
                dt.setText(sdf.format(new Date(a.completedAt)));
                dt.setTextSize(13);
                dt.setTextColor(th.textMuted);
                row.addView(dt, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                int pct = a.total > 0 ? Math.round(a.score * 100f / a.total) : 0;
                TextView sc = new TextView(this);
                sc.setText(a.score + "/" + a.total + " (" + pct + "%)");
                sc.setTextSize(14);
                sc.setTypeface(Typeface.DEFAULT_BOLD);
                sc.setTextColor(pct >= 70 ? th.success : th.primary);
                row.addView(sc);
                body.addView(row);
            }
        }

        scroll.addView(body);
        return scroll;
    }

    // ===================== TAB 4: SAVED COLLECTION (OFFLINE) =====================
    private View buildSavedTab() {
        String lang = prefs.getLanguage();
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 24));

        List<DatabaseHelper.SavedRecord> saved = db.getAllSaved();
        TextView head = new TextView(this);
        head.setText(Strings.get(lang, "saved_title") + " (" + saved.size() + ")");
        head.setTextSize(21);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(th.dark ? th.text : th.darkNavy);
        body.addView(head);

        if (saved.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 20), 2));
            empty.setElevation(ThemeHelper.dp(this, 1));
            empty.setPadding(ThemeHelper.dp(this, 24), ThemeHelper.dp(this, 36),
                    ThemeHelper.dp(this, 24), ThemeHelper.dp(this, 36));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            elp.topMargin = ThemeHelper.dp(this, 18);
            empty.setLayoutParams(elp);

            TextView heart = new TextView(this);
            heart.setText("♡");
            heart.setTextSize(42);
            heart.setTextColor(th.primary);
            empty.addView(heart);

            TextView et = new TextView(this);
            et.setText(Strings.get(lang, "saved_empty_title"));
            et.setTextSize(17);
            et.setTypeface(Typeface.DEFAULT_BOLD);
            et.setTextColor(th.dark ? th.text : th.darkNavy);
            LinearLayout.LayoutParams etlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            etlp.topMargin = ThemeHelper.dp(this, 10);
            et.setLayoutParams(etlp);
            empty.addView(et);

            TextView es = new TextView(this);
            es.setText(Strings.get(lang, "saved_empty_sub"));
            es.setTextSize(13.5f);
            es.setTextColor(th.textMuted);
            es.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams eslp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            eslp.topMargin = ThemeHelper.dp(this, 6);
            es.setLayoutParams(eslp);
            empty.addView(es);

            Button go = new Button(this);
            go.setText(Strings.get(lang, "start_exploring"));
            go.setAllCaps(false);
            go.setTypeface(Typeface.DEFAULT_BOLD);
            go.setTextColor(Color.WHITE);
            go.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, ThemeHelper.dp(this, 46));
            glp.topMargin = ThemeHelper.dp(this, 16);
            go.setPadding(ThemeHelper.dp(this, 24), 0, ThemeHelper.dp(this, 24), 0);
            go.setLayoutParams(glp);
            go.setOnClickListener(v -> switchTab(1));
            empty.addView(go);
            body.addView(empty);
        } else {
            for (DatabaseHelper.SavedRecord rec : saved) {
                HeritageItem item = HeritageRepository.findById(this, rec.heritageId);
                if (item == null) continue;
                LinearLayout card = heritageListCard(item, lang);
                if (!rec.note.isEmpty()) {
                    TextView note = new TextView(this);
                    note.setText("✎  " + rec.note);
                    note.setTextSize(12.5f);
                    note.setTextColor(th.dark ? th.text : th.darkNavy);
                    note.setBackground(ThemeHelper.rounded(th.primarySoft, ThemeHelper.dp(this, 10)));
                    note.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 8),
                            ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 8));
                    LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    nlp.topMargin = ThemeHelper.dp(this, 8);
                    note.setLayoutParams(nlp);
                    card.addView(note);
                }
                body.addView(card);
            }
        }

        scroll.addView(body);
        return scroll;
    }

    // ===================== SHARED BLUE & WHITE PHOTO CARD =====================
    private LinearLayout heritageListCard(HeritageItem item, String lang) {
        HeritageItem.LocalizedContent c = item.content(lang);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 18), 2));
        wrapper.setElevation(ThemeHelper.dp(this, 1.5f));
        wrapper.setPadding(ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 10));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = ThemeHelper.dp(this, 10);
        wrapper.setLayoutParams(wlp);
        wrapper.setOnClickListener(v -> openDetail(item.id));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView iv = new ImageView(this);
        int sz = ThemeHelper.dp(this, 88);
        iv.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(ThemeHelper.rounded(th.primarySoft, ThemeHelper.dp(this, 14)));
        iv.setClipToOutline(true);
        Bitmap bmp = ImageLoader.loadAsset(this, item.assetImage, 320, 320);
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setContentDescription(c.title);
        row.addView(iv);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = ThemeHelper.dp(this, 12);
        info.setLayoutParams(ilp);

        TextView t = new TextView(this);
        t.setText(c.title);
        t.setTextSize(15.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(th.dark ? th.text : th.darkNavy);
        info.addView(t);

        TextView sub = new TextView(this);
        sub.setText(item.state + " • " + item.yearLabel);
        sub.setTextSize(12);
        sub.setTypeface(Typeface.DEFAULT_BOLD);
        sub.setTextColor(th.primary);
        info.addView(sub);

        TextView ex = new TextView(this);
        ex.setText(c.explanation);
        ex.setTextSize(12.5f);
        ex.setTextColor(th.textMuted);
        ex.setMaxLines(2);
        LinearLayout.LayoutParams exlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        exlp.topMargin = ThemeHelper.dp(this, 2);
        ex.setLayoutParams(exlp);
        info.addView(ex);

        row.addView(info);

        boolean saved = db.isSaved(item.id);
        TextView heart = new TextView(this);
        heart.setText(saved ? "♥" : "♡");
        heart.setTextSize(21);
        heart.setTextColor(saved ? th.primary : th.textMuted);
        heart.setGravity(Gravity.CENTER);
        heart.setMinWidth(ThemeHelper.dp(this, 44));
        heart.setMinHeight(ThemeHelper.dp(this, 44));
        heart.setContentDescription(Strings.get(lang, saved ? "saved" : "save"));
        heart.setOnClickListener(v -> {
            if (activeTab == 4 && saved) {
                new AlertDialog.Builder(this)
                        .setMessage(c.title)
                        .setPositiveButton(Strings.get(lang, "delete"), (d, w) -> {
                            db.removeSaved(item.id);
                            Toast.makeText(this, Strings.get(lang, "removed_toast"), Toast.LENGTH_SHORT).show();
                            renderTab(false);
                        })
                        .setNegativeButton(Strings.get(lang, "cancel"), null)
                        .show();
            } else {
                boolean s = db.toggleSaved(item.id);
                Toast.makeText(this, Strings.get(lang, s ? "saved_toast" : "removed_toast"),
                        Toast.LENGTH_SHORT).show();
                renderTab(false);
            }
        });
        row.addView(heart);
        wrapper.addView(row);
        return wrapper;
    }

    private TextView sectionHeading(String text, int topMarginDp) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(th.dark ? th.text : th.darkNavy);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = ThemeHelper.dp(this, topMarginDp);
        lp.bottomMargin = ThemeHelper.dp(this, 8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void switchTab(int idx) {
        activeTab = idx;
        renderTab(true);
        updateNavHighlights();
    }

    private void openDetail(String id) {
        Intent i = new Intent(this, DetailActivity.class);
        i.putExtra(DetailActivity.EXTRA_HERITAGE_ID, id);
        startActivity(i);
    }
}
