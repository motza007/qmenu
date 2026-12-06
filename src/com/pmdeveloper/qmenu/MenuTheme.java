package com.pmdeveloper.qmenu;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

/**
 * Dimensional 3D Liquid Glass (Peach Blossom & Matcha Cream Aurora) Design Tokens for QMenu.
 */
public final class MenuTheme {
    public static final int LIGHT_BG = Color.parseColor("#FAF6F2");
    public static final int DARK_BG = Color.parseColor("#130E0C");

    public static final int LIGHT_TEXT = Color.parseColor("#1C1917");
    public static final int DARK_TEXT = Color.parseColor("#FAFAF9");
    public static final int LIGHT_MUTED = Color.parseColor("#57534E");
    public static final int DARK_MUTED = Color.parseColor("#D6D3D1");

    public static final int ACCENT_CORAL = Color.parseColor("#EA580C");
    public static final int SAFE_MATCHA = Color.parseColor("#16A34A");
    public static final int WARN_AMBER = Color.parseColor("#D97706");
    public static final int AVOID_ROSE = Color.parseColor("#E11D48");

    private MenuTheme() {}

    public static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static int bg(boolean light) { return light ? LIGHT_BG : DARK_BG; }
    public static int textPrimary(boolean light) { return light ? LIGHT_TEXT : DARK_TEXT; }
    public static int textMuted(boolean light) { return light ? LIGHT_MUTED : DARK_MUTED; }
    public static int primary(boolean light) { return light ? ACCENT_CORAL : Color.parseColor("#FB923C"); }
    public static int amberTxt(boolean light) { return light ? Color.parseColor("#B45309") : Color.parseColor("#FDE68A"); }

    public static int safetyColor(int hitCount) {
        if (hitCount > 0) return AVOID_ROSE;
        return SAFE_MATCHA;
    }

    public static Drawable glassSurface(Context ctx, int radiusDp, boolean light) {
        float r = dp(ctx, radiusDp);
        int[] baseCols = light
                ? new int[]{ Color.parseColor("#DBFFFFFF"), Color.parseColor("#A8FFF9F4") }
                : new int[]{ Color.parseColor("#3836231D"), Color.parseColor("#201D1310") };
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, baseCols);
        base.setCornerRadius(r);
        base.setStroke(Math.max(2, dp(ctx, 1)), light ? Color.parseColor("#F5FFFFFF") : Color.parseColor("#54FFFFFF"));

        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                light
                        ? new int[]{ Color.parseColor("#66FFFFFF"), Color.parseColor("#00FFFFFF"), Color.parseColor("#00FFFFFF") }
                        : new int[]{ Color.parseColor("#24FFFFFF"), Color.parseColor("#00FFFFFF"), Color.parseColor("#00FFFFFF") });
        sheen.setCornerRadius(r);

        return new LayerDrawable(new Drawable[]{ base, sheen });
    }

    public static void applyGlassDepth(View v, int radiusDp, boolean light, int elevationDp) {
        v.setBackground(glassSurface(v.getContext(), radiusDp, light));
        v.setElevation(dp(v.getContext(), elevationDp));
        if (Build.VERSION.SDK_INT >= 28) {
            int shadowCol = light ? Color.parseColor("#3BEA580C") : Color.parseColor("#66000000");
            v.setOutlineAmbientShadowColor(shadowCol);
            v.setOutlineSpotShadowColor(shadowCol);
        }
    }

    public static void attachPressScale(View v) {
        v.setOnTouchListener((view, ev) -> {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return false;
        });
    }

    public static GradientDrawable modalSurface(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#FAFFFFFF"), Color.parseColor("#F6FFF5EE") }
                : new int[]{ Color.parseColor("#F61F1410"), Color.parseColor("#F4291A15") };
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, fills);
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setStroke(Math.max(2, dp(ctx, 1)), light ? Color.parseColor("#FFF0DFD3") : Color.parseColor("#55FFFFFF"));
        return gd;
    }

    public static GradientDrawable modalInput(Context ctx, int radiusDp, boolean light) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setColor(light ? Color.parseColor("#F5EFEA") : Color.parseColor("#EB2F201B"));
        gd.setStroke(Math.max(1, dp(ctx, 1)), light ? Color.parseColor("#E2D5CB") : Color.parseColor("#44FFFFFF"));
        return gd;
    }

    public static GradientDrawable luminousPill(Context ctx, int radiusDp) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{ Color.parseColor("#C2410C"), Color.parseColor("#EA580C"), Color.parseColor("#F59E0B") });
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setStroke(Math.max(2, dp(ctx, 1)), Color.parseColor("#88FFFFFF"));
        return gd;
    }

    public static GradientDrawable solidPill(Context ctx, int radiusDp, int fillColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setColor(fillColor);
        gd.setStroke(Math.max(1, dp(ctx, 1)), Color.parseColor("#55FFFFFF"));
        return gd;
    }

    public static GradientDrawable mutedPill(Context ctx, int radiusDp, boolean light) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setColor(light ? Color.parseColor("#A0FFFFFF") : Color.parseColor("#28FFFFFF"));
        gd.setStroke(Math.max(1, dp(ctx, 1)), light ? Color.parseColor("#DCFFFFFF") : Color.parseColor("#38FFFFFF"));
        return gd;
    }

    public static GradientDrawable amberBento(Context ctx, int radiusDp, boolean light) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                light
                        ? new int[]{ Color.parseColor("#D8FEF3C7"), Color.parseColor("#BAFDE68A") }
                        : new int[]{ Color.parseColor("#55F59E0B"), Color.parseColor("#35D97706") });
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setStroke(Math.max(2, dp(ctx, 1)), light ? Color.parseColor("#EEFFFFFF") : Color.parseColor("#66FBBF24"));
        return gd;
    }

    public static Drawable floatingDockBg(Context ctx, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#E6FFFFFF"), Color.parseColor("#C8FFF2E8") }
                : new int[]{ Color.parseColor("#582E1E19"), Color.parseColor("#42170F0C") };
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fills);
        gd.setCornerRadius(dp(ctx, 28));
        gd.setStroke(Math.max(2, dp(ctx, 1)), light ? Color.parseColor("#FAFFFFFF") : Color.parseColor("#5CFFFFFF"));
        return gd;
    }

    public static ImageView vectorIcon(Context ctx, int resId, int sizeDp, int tintColor) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(resId);
        iv.setColorFilter(tintColor, PorterDuff.Mode.SRC_IN);
        int px = dp(ctx, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return iv;
    }
}
