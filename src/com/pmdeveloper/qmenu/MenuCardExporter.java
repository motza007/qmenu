package com.pmdeveloper.qmenu;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Set;

/**
 * Generates crisp 1080x1350 visual Menu Breakdown PNG cards ready to share.
 */
public final class MenuCardExporter {
    private MenuCardExporter() {}

    public static File exportBreakdownPng(Context ctx, MenuModels.MenuScan scan, Set<String> avoids) throws Exception {
        int W = 1080, H = 1350;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setShader(new LinearGradient(0, 0, W, H,
                Color.parseColor("#C2410C"), Color.parseColor("#F59E0B"), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, bgPaint);

        Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
        card.setColor(Color.parseColor("#FAFFFFFF"));
        c.drawRoundRect(new RectF(56, 72, W - 56, H - 72), 42, 42, card);

        TextPaint h1 = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        h1.setColor(Color.parseColor("#1C1917"));
        h1.setTypeface(Typeface.DEFAULT_BOLD);
        h1.setTextSize(46f);
        String ttl = scan.title != null && !scan.title.isEmpty() ? scan.title : "QMenu Analysis";
        if (ttl.length() > 32) ttl = ttl.substring(0, 31) + "…";
        c.drawText(ttl, 104, 166, h1);

        TextPaint sub = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        sub.setColor(Color.parseColor("#EA580C"));
        sub.setTypeface(Typeface.DEFAULT_BOLD);
        sub.setTextSize(26f);
        c.drawText("QMenu · Offline Translator & Allergen Check", 104, 214, sub);

        Paint rowBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        TextPaint dishP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        dishP.setColor(Color.parseColor("#1C1917"));
        dishP.setTypeface(Typeface.DEFAULT_BOLD);
        dishP.setTextSize(30f);

        TextPaint metaP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        metaP.setTextSize(24f);

        float y = 266f;
        int count = Math.min(6, scan.dishes.size());
        for (int i = 0; i < count; i++) {
            MenuModels.DishItem d = scan.dishes.get(i);
            int hits = MenuAnalyzer.countMatches(d, avoids);
            rowBg.setColor(hits > 0 ? Color.parseColor("#FFF1F2") : Color.parseColor("#F0FDF4"));
            c.drawRoundRect(new RectF(96, y, W - 96, y + 146), 24, 24, rowBg);

            String label = AppLang.isThai(ctx)
                    ? (d.translatedTh + " (" + d.translatedEn + ")")
                    : (d.translatedEn + " (" + d.translatedTh + ")");
            if (label.length() > 42) label = label.substring(0, 41) + "…";
            c.drawText(label, 128, y + 52, dishP);

            metaP.setColor(hits > 0 ? Color.parseColor("#E11D48") : Color.parseColor("#15803D"));
            String st = hits > 0 ? AppLang.t(ctx, "Avoid") : AppLang.t(ctx, "Safe");
            String line2 = st + " · " + AppLang.tf(ctx, "%d kcal · P %dg / C %dg / F %dg", d.calories, d.proteinG, d.carbsG, d.fatG);
            if (line2.length() > 54) line2 = line2.substring(0, 53) + "…";
            c.drawText(line2, 128, y + 100, metaP);
            y += 164f;
        }

        File out = new File(MenuShareProvider.getSharedDir(ctx), "QMenu_Breakdown_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
            fos.flush();
        }
        bmp.recycle();
        return out;
    }
}
