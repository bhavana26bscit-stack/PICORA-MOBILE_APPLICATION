package com.picora.heritage;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import java.io.InputStream;

public class ImageLoader {
    private static LruCache<String, Bitmap> cache;

    private static synchronized LruCache<String, Bitmap> getCache() {
        if (cache == null) {
            int maxMem = (int) (Runtime.getRuntime().maxMemory() / 1024);
            int cacheSize = Math.max(4096, maxMem / 8);
            cache = new LruCache<String, Bitmap>(cacheSize) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount() / 1024;
                }
            };
        }
        return cache;
    }

    public static Bitmap loadAsset(Context ctx, String assetPath, int reqWidth, int reqHeight) {
        String key = assetPath + "@" + reqWidth + "x" + reqHeight;
        Bitmap cached = getCache().get(key);
        if (cached != null && !cached.isRecycled()) {
            return cached;
        }
        try {
            String cleanPath = assetPath.startsWith("assets/") ? assetPath.substring(7) : assetPath;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = ctx.getAssets().open(cleanPath)) {
                BitmapFactory.decodeStream(is, null, bounds);
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = calculateInSampleSize(bounds, reqWidth, reqHeight);
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap bmp;
            try (InputStream is = ctx.getAssets().open(cleanPath)) {
                bmp = BitmapFactory.decodeStream(is, null, opts);
            }
            if (bmp != null) {
                getCache().put(key, bmp);
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;
        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
