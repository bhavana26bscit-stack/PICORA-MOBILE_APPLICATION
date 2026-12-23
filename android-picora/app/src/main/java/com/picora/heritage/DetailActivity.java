package com.picora.heritage;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DetailActivity extends AppCompatActivity {
    public static final String EXTRA_HERITAGE_ID = "heritage_id";

    private ThemeHelper th;
    private Prefs prefs;
    private DatabaseHelper db;
    private HeritageItem item;
    private TextView saveBtn;
    private TextView notePreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new Prefs(this);
        Prefs.applyTheme(prefs.getThemeMode());
        super.onCreate(savedInstanceState);
        th = new ThemeHelper(this);
        db = DatabaseHelper.get(this);

        String id = getIntent().getStringExtra(EXTRA_HERITAGE_ID);
        item = HeritageRepository.findById(this, id);
        if (item == null) {
            finish();
            return;
        }
        buildUi();
    }

    private void buildUi() {
        String lang = prefs.getLanguage();
        HeritageItem.LocalizedContent c = item.content(lang);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(th.bg);

        // Clean Blue & White Top Header
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 12),
                ThemeHelper.dp(this, 12), ThemeHelper.dp(this, 10));
        topBar.setBackgroundColor(th.card);
        topBar.setElevation(ThemeHelper.dp(this, 2));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(22);
        backBtn.setTextColor(th.primary);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setContentDescription(Strings.get(lang, "back"));
        backBtn.setMinWidth(ThemeHelper.dp(this, 44));
        backBtn.setMinHeight(ThemeHelper.dp(this, 44));
        backBtn.setBackground(ThemeHelper.bordered(th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 12), 2));
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView barTitle = new TextView(this);
        barTitle.setText(c.title);
        barTitle.setTextSize(17);
        barTitle.setTypeface(Typeface.DEFAULT_BOLD);
        barTitle.setTextColor(th.dark ? th.text : th.darkNavy);
        barTitle.setMaxLines(1);
        LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btLp.leftMargin = ThemeHelper.dp(this, 12);
        btLp.rightMargin = ThemeHelper.dp(this, 8);
        barTitle.setLayoutParams(btLp);
        topBar.addView(barTitle);

        saveBtn = new TextView(this);
        saveBtn.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 10));
        saveBtn.setTextSize(13);
        saveBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveBtn.setMinHeight(ThemeHelper.dp(this, 42));
        saveBtn.setGravity(Gravity.CENTER);
        updateSaveButton(lang);
        saveBtn.setOnClickListener(v -> {
            boolean nowSaved = db.toggleSaved(item.id);
            updateSaveButton(lang);
            Toast.makeText(this, Strings.get(lang, nowSaved ? "saved_toast" : "removed_toast"),
                    Toast.LENGTH_SHORT).show();
        });
        topBar.addView(saveBtn);
        outer.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 14),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 28));

        // Hero photo card with authentic badge overlay
        LinearLayout imgCard = new LinearLayout(this);
        imgCard.setOrientation(LinearLayout.VERTICAL);
        imgCard.setBackground(ThemeHelper.bordered(th.card, th.cardBorder, ThemeHelper.dp(this, 20), 2));
        imgCard.setElevation(ThemeHelper.dp(this, 2));
        imgCard.setClipToOutline(true);

        FrameLayout photoFrame = new FrameLayout(this);
        ImageView hero = new ImageView(this);
        hero.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 250)));
        hero.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap bmp = ImageLoader.loadAsset(this, item.assetImage, 960, 720);
        if (bmp != null) hero.setImageBitmap(bmp);
        hero.setContentDescription(c.title + " - " + Strings.get(lang, "tap_zoom"));
        hero.setOnClickListener(v -> showFullPhotoDialog(bmp, c.title, c.photoCredit));
        photoFrame.addView(hero);

        TextView authPill = new TextView(this);
        authPill.setText("✓ " + Strings.get(lang, "authentic_badge"));
        authPill.setTextSize(10.5f);
        authPill.setTypeface(Typeface.DEFAULT_BOLD);
        authPill.setTextColor(Color.WHITE);
        authPill.setBackground(ThemeHelper.rounded(Color.parseColor("#CC0D2B45"), ThemeHelper.dp(this, 14)));
        authPill.setPadding(ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 5),
                ThemeHelper.dp(this, 10), ThemeHelper.dp(this, 5));
        FrameLayout.LayoutParams apLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        apLp.leftMargin = ThemeHelper.dp(this, 12);
        apLp.topMargin = ThemeHelper.dp(this, 12);
        photoFrame.addView(authPill, apLp);
        imgCard.addView(photoFrame);

        TextView zoomTip = new TextView(this);
        zoomTip.setText("🔍 " + Strings.get(lang, "tap_zoom") + "  •  " + item.yearLabel + "  •  " + item.region);
        zoomTip.setTextSize(12);
        zoomTip.setTextColor(th.textMuted);
        zoomTip.setBackgroundColor(th.card);
        zoomTip.setPadding(ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 14), ThemeHelper.dp(this, 10));
        imgCard.addView(zoomTip);
        body.addView(imgCard);

        // Title & subtitle block
        TextView titleView = new TextView(this);
        titleView.setText(c.title);
        titleView.setTextSize(24);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(th.dark ? th.text : th.darkNavy);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = ThemeHelper.dp(this, 16);
        titleView.setLayoutParams(tLp);
        body.addView(titleView);

        TextView subView = new TextView(this);
        subView.setText(c.subtitle + " • " + item.era);
        subView.setTextSize(14);
        subView.setTextColor(th.primary);
        subView.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        svLp.topMargin = ThemeHelper.dp(this, 3);
        subView.setLayoutParams(svLp);
        body.addView(subView);

        // Locate on Map button
        TextView mapBtn = new TextView(this);
        mapBtn.setText("◎  " + Strings.get(lang, "locate_on_map"));
        mapBtn.setTextSize(14.5f);
        mapBtn.setTypeface(Typeface.DEFAULT_BOLD);
        mapBtn.setTextColor(Color.WHITE);
        mapBtn.setGravity(Gravity.CENTER);
        mapBtn.setBackground(ThemeHelper.rounded(th.primary, ThemeHelper.dp(this, 14)));
        mapBtn.setPadding(ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 13),
                ThemeHelper.dp(this, 16), ThemeHelper.dp(this, 13));
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = ThemeHelper.dp(this, 14);
        mapBtn.setLayoutParams(mLp);
        mapBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra(MainActivity.EXTRA_OPEN_MAP_ID, item.id);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        body.addView(mapBtn);

        // Editorial blue & white sections
        body.addView(infoSection(Strings.get(lang, "section_explanation"), c.explanation, th.primary));
        body.addView(infoSection(Strings.get(lang, "section_culture"), c.culturalConnection, th.dark ? th.secondary : th.darkNavy));
        body.addView(infoSection(Strings.get(lang, "section_history"), c.historicalImportance, th.primary));
        body.addView(infoSection(Strings.get(lang, "section_example"), c.illustrativeExample, th.dark ? th.secondary : th.darkNavy));

        // Interesting Facts card
        LinearLayout factsCard = makeCard();
        TextView fHead = new TextView(this);
        fHead.setText("✦  " + Strings.get(lang, "section_facts"));
        fHead.setTextSize(15.5f);
        fHead.setTypeface(Typeface.DEFAULT_BOLD);
        fHead.setTextColor(th.primary);
        factsCard.addView(fHead);
        for (String fact : c.facts) {
            TextView ft = new TextView(this);
            ft.setText("•  " + fact);
            ft.setTextSize(14);
            ft.setTextColor(th.text);
            ft.setLineSpacing(5, 1.16f);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            flp.topMargin = ThemeHelper.dp(this, 8);
            ft.setLayoutParams(flp);
            factsCard.addView(ft);
        }
        body.addView(factsCard);

        // Personal Study Note card
        LinearLayout noteCard = makeCard();
        TextView nHead = new TextView(this);
        nHead.setText("✎  " + Strings.get(lang, "section_note"));
        nHead.setTextSize(15.5f);
        nHead.setTypeface(Typeface.DEFAULT_BOLD);
        nHead.setTextColor(th.primary);
        noteCard.addView(nHead);

        notePreview = new TextView(this);
        String existing = db.getNote(item.id);
        notePreview.setText(existing.isEmpty() ? Strings.get(lang, "note_hint") : existing);
        notePreview.setTextSize(14);
        notePreview.setTextColor(existing.isEmpty() ? th.textMuted : th.text);
        LinearLayout.LayoutParams npLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        npLp.topMargin = ThemeHelper.dp(this, 8);
        notePreview.setLayoutParams(npLp);
        noteCard.addView(notePreview);

        Button editNoteBtn = new Button(this);
        editNoteBtn.setText(Strings.get(lang, "add_note"));
        editNoteBtn.setTextColor(th.primary);
        editNoteBtn.setBackground(ThemeHelper.bordered(th.primarySoft, th.primary, ThemeHelper.dp(this, 12), 2));
        editNoteBtn.setAllCaps(false);
        editNoteBtn.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams enLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ThemeHelper.dp(this, 46));
        enLp.topMargin = ThemeHelper.dp(this, 12);
        editNoteBtn.setLayoutParams(enLp);
        editNoteBtn.setOnClickListener(v -> showNoteDialog(lang));
        noteCard.addView(editNoteBtn);
        body.addView(noteCard);

        // Verified Photo Attribution card
        LinearLayout creditCard = new LinearLayout(this);
        creditCard.setOrientation(LinearLayout.VERTICAL);
        creditCard.setBackground(ThemeHelper.bordered(th.primarySoft, th.cardBorder, ThemeHelper.dp(this, 16), 2));
        int cp = ThemeHelper.dp(this, 14);
        creditCard.setPadding(cp, cp, cp, cp);
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ccLp.topMargin = ThemeHelper.dp(this, 14);
        creditCard.setLayoutParams(ccLp);

        TextView crTitle = new TextView(this);
        crTitle.setText("©  " + Strings.get(lang, "photo_credit"));
        crTitle.setTextSize(12.5f);
        crTitle.setTypeface(Typeface.DEFAULT_BOLD);
        crTitle.setTextColor(th.dark ? th.secondary : th.darkNavy);
        creditCard.addView(crTitle);

        TextView credit = new TextView(this);
        credit.setText(c.photoCredit);
        credit.setTextSize(12);
        credit.setTextColor(th.textMuted);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = ThemeHelper.dp(this, 4);
        credit.setLayoutParams(cLp);
        creditCard.addView(credit);
        body.addView(creditCard);

        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(outer);

        // Subtle screen entry animation
        body.setAlpha(0f);
        body.setTranslationY(ThemeHelper.dp(this, 12));
        body.animate().alpha(1f).translationY(0f).setDuration(260).start();
    }

    private void updateSaveButton(String lang) {
        boolean saved = db.isSaved(item.id);
        saveBtn.setText(saved ? "♥ " + Strings.get(lang, "saved") : "♡ " + Strings.get(lang, "save"));
        saveBtn.setTextColor(saved ? th.onPrimary : th.primary);
        saveBtn.setBackground(ThemeHelper.bordered(
                saved ? th.primary : th.primarySoft, th.primary, ThemeHelper.dp(this, 12), 2));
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

    private LinearLayout infoSection(String heading, String text, int accent) {
        LinearLayout card = makeCard();
        TextView h = new TextView(this);
        h.setText(heading);
        h.setTextSize(15);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setTextColor(accent);
        card.addView(h);

        TextView body = new TextView(this);
        body.setText(text);
        body.setTextSize(14.5f);
        body.setTextColor(th.text);
        body.setLineSpacing(5, 1.18f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = ThemeHelper.dp(this, 8);
        body.setLayoutParams(blp);
        card.addView(body);
        return card;
    }

    private void showNoteDialog(String lang) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = ThemeHelper.dp(this, 18);
        box.setPadding(p, ThemeHelper.dp(this, 8), p, 0);

        EditText et = new EditText(this);
        et.setText(db.getNote(item.id));
        et.setHint(Strings.get(lang, "note_hint"));
        et.setMinLines(3);
        et.setMaxLines(6);
        et.setGravity(Gravity.TOP | Gravity.START);
        box.addView(et);

        TextView counter = new TextView(this);
        counter.setTextSize(12);
        counter.setTextColor(th.textMuted);
        counter.setGravity(Gravity.END);
        counter.setText(et.getText().length() + " / 500");
        box.addView(counter);

        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                counter.setText(s.length() + " / 500");
                counter.setTextColor(s.length() > 500 ? th.error : th.textMuted);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(Strings.get(lang, "section_note"))
                .setView(box)
                .setPositiveButton(Strings.get(lang, "save_note"), null)
                .setNegativeButton(Strings.get(lang, "cancel"), null)
                .create();

        dlg.setOnShowListener(di -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String raw = et.getText().toString();
            if (raw.trim().length() > 500) {
                Toast.makeText(this, Strings.get(lang, "note_too_long"), Toast.LENGTH_SHORT).show();
                return;
            }
            db.saveNote(item.id, raw);
            String savedNote = db.getNote(item.id);
            notePreview.setText(savedNote.isEmpty() ? Strings.get(lang, "note_hint") : savedNote);
            notePreview.setTextColor(savedNote.isEmpty() ? th.textMuted : th.text);
            updateSaveButton(lang);
            Toast.makeText(this, Strings.get(lang, "note_saved"), Toast.LENGTH_SHORT).show();
            dlg.dismiss();
        }));
        dlg.show();
    }

    private void showFullPhotoDialog(Bitmap bmp, String title, String credit) {
        if (bmp == null) return;
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.parseColor("#081523"));
        layout.setGravity(Gravity.CENTER);

        TextView head = new TextView(this);
        head.setText(title);
        head.setTextColor(Color.WHITE);
        head.setTextSize(16);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setPadding(ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 18),
                ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 8));
        layout.addView(head);

        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setContentDescription(title);
        iv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        iv.setOnClickListener(v -> d.dismiss());
        layout.addView(iv);

        TextView cr = new TextView(this);
        cr.setText(credit);
        cr.setTextColor(Color.parseColor("#9CB3CC"));
        cr.setTextSize(11.5f);
        cr.setGravity(Gravity.CENTER);
        cr.setPadding(ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 8),
                ThemeHelper.dp(this, 20), ThemeHelper.dp(this, 4));
        layout.addView(cr);

        TextView close = new TextView(this);
        close.setText(Strings.get(prefs.getLanguage(), "close"));
        close.setTextColor(Color.WHITE);
        close.setTextSize(14.5f);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setBackground(ThemeHelper.rounded(Color.parseColor("#1565C0"), ThemeHelper.dp(this, 14)));
        close.setPadding(ThemeHelper.dp(this, 28), ThemeHelper.dp(this, 10),
                ThemeHelper.dp(this, 28), ThemeHelper.dp(this, 10));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = ThemeHelper.dp(this, 10);
        clp.bottomMargin = ThemeHelper.dp(this, 24);
        close.setLayoutParams(clp);
        close.setOnClickListener(v -> d.dismiss());
        layout.addView(close);

        d.setContentView(layout);
        d.show();
    }
}
