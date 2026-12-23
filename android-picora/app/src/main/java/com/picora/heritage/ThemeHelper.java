package com.picora.heritage;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.util.TypedValue;

/**
 * PICORA Blue & White Professional Theme Palette
 * Light: Primary #1565C0 | Dark Navy #0D2B45 | Secondary #42A5F5
 *        Light Blue #EAF3FF | Bg #F7FAFF | Card #FFFFFF
 *        Text #172B4D | Secondary Text #64748B | Border #DCE7F5
 */
public class ThemeHelper {
    public final boolean dark;
    public final int bg;
    public final int card;
    public final int cardBorder;
    public final int primary;
    public final int darkNavy;
    public final int primarySoft;
    public final int onPrimary;
    public final int secondary;
    public final int secondarySoft;
    public final int text;
    public final int textMuted;
    public final int warnBg;
    public final int warnText;
    public final int success;
    public final int successBg;
    public final int error;
    public final int errorBg;
    public final int navBg;

    public ThemeHelper(Context ctx) {
        int mode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        dark = mode == Configuration.UI_MODE_NIGHT_YES;
        if (dark) {
            bg = Color.parseColor("#0A1624");
            card = Color.parseColor("#112238");
            cardBorder = Color.parseColor("#213A59");
            primary = Color.parseColor("#42A5F5");
            darkNavy = Color.parseColor("#0D2B45");
            primarySoft = Color.parseColor("#16355C");
            onPrimary = Color.parseColor("#07192C");
            secondary = Color.parseColor("#64B5F6");
            secondarySoft = Color.parseColor("#132F50");
            text = Color.parseColor("#F0F5FC");
            textMuted = Color.parseColor("#9CB3CC");
            warnBg = Color.parseColor("#332611");
            warnText = Color.parseColor("#FFCC80");
            success = Color.parseColor("#66BB6A");
            successBg = Color.parseColor("#123020");
            error = Color.parseColor("#EF9A9A");
            errorBg = Color.parseColor("#3B191B");
            navBg = Color.parseColor("#0F1E32");
        } else {
            bg = Color.parseColor("#F7FAFF");
            card = Color.parseColor("#FFFFFF");
            cardBorder = Color.parseColor("#DCE7F5");
            primary = Color.parseColor("#1565C0");
            darkNavy = Color.parseColor("#0D2B45");
            primarySoft = Color.parseColor("#EAF3FF");
            onPrimary = Color.WHITE;
            secondary = Color.parseColor("#42A5F5");
            secondarySoft = Color.parseColor("#EAF3FF");
            text = Color.parseColor("#172B4D");
            textMuted = Color.parseColor("#64748B");
            warnBg = Color.parseColor("#FFF7E6");
            warnText = Color.parseColor("#8A4B00");
            success = Color.parseColor("#0F7B4F");
            successBg = Color.parseColor("#E6F6EE");
            error = Color.parseColor("#C62828");
            errorBg = Color.parseColor("#FCEAEA");
            navBg = Color.parseColor("#FFFFFF");
        }
    }

    public static int dp(Context ctx, float value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics());
    }

    public static GradientDrawable rounded(int fill, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable bordered(int fill, int stroke, float radiusPx, int strokeWidthPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(strokeWidthPx, stroke);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable gradientHeader(int startColor, int endColor, float radiusPx) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{startColor, endColor}
        );
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable rippleOrRounded(int fill, float radiusPx) {
        return rounded(fill, radiusPx);
    }

    public static android.graphics.drawable.Drawable ripple(int fill, int stroke, float radiusPx, int strokePx, int rippleColor) {
        GradientDrawable base = bordered(fill, stroke, radiusPx, strokePx);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            return new RippleDrawable(ColorStateList.valueOf(rippleColor), base, base);
        }
        return base;
    }
}
