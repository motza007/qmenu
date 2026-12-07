package com.pmdeveloper.qmenu;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.qtensor.ocr.QTensorOcrNative;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * QMenu MainActivity — Peach Blossom & Matcha Cream Dimensional 3D Liquid Glass UI,
 * Allergen Shield Strip, Dish Breakdown Cards + MacroBarView, Show-in-Thai Order Card & PNG Export.
 */
public class MainActivity extends Activity implements ProEntitlementManager.Listener {
    private static final String PREFS = "qmenu_ui_prefs";
    private static final String KEY_LIGHT = "theme_light";
    private static final int REQ_PICK_IMAGE = 801;
    private static final int REQ_CAMERA = 802;
    private static final int REQ_CAMERA_PERM = 803;

    private static final int PAGE_MENUS = 0;
    private static final int PAGE_ALLERGENS = 1;

    private static final String[] ALLERGEN_KEYS = {
            MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_PEANUTS, MenuModels.ALLERGEN_SEAFOOD,
            MenuModels.ALLERGEN_DAIRY, MenuModels.ALLERGEN_GLUTEN, MenuModels.ALLERGEN_SPICY
    };
    private static final String[] ALLERGEN_TITLES = {
            "Avoid Pork", "No Peanuts", "No Seafood", "No Dairy", "No Gluten", "No Spicy"
    };

    private enum EngineState { LOADING, READY, ERROR }

    private boolean lightTheme = true;
    private int currentPage = PAGE_MENUS;
    private boolean scanning = false;
    private boolean nlpReady = false;
    private EngineState engineState = EngineState.LOADING;
    private String engineError = "";

    private long nativeHandle = 0L;
    private QMenuModelManager modelManager;
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adMobManager;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Uri pendingCameraUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        lightTheme = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_LIGHT, true);
        modelManager = new QMenuModelManager(this);
        proManager = new ProEntitlementManager(this, this);
        if (!ProEntitlementManager.isPro(this)) {
            adMobManager = new AdMobRewardedManager(this);
        }

        applySystemBars();
        rebuildUi();
        initEngineAsync();
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent != null && Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) processMenuUri(uri);
        }
    }

    private void initEngineAsync() {
        executor.execute(() -> {
            try {
                ensureEngineLoaded();
            } catch (Throwable t) {
                engineState = EngineState.ERROR;
                engineError = t.getMessage() != null ? t.getMessage() : "init error";
                runOnUiThread(this::rebuildUi);
            }
        });
    }

    private synchronized void ensureEngineLoaded() throws Exception {
        if (nativeHandle != 0L && engineState == EngineState.READY) return;
        File textModel = modelManager.ensureTextModel();
        File nlpModel = modelManager.ensureNlpModel();
        long handle = QTensorOcrNative.nativeCreate(4);
        if (handle == 0L) throw new IllegalStateException("Failed to initialize AI engine");
        int tRc = QTensorOcrNative.nativeLoadText(handle, textModel.getAbsolutePath());
        QTensorOcrNative.nativeSetQualityMode(handle, false);
        int nRc = QTensorOcrNative.nativeLoadNlp(handle, nlpModel.getAbsolutePath());
        Log.i("QMenuAI", "nativeLoadText rc=" + tRc + " nativeLoadNlp rc=" + nRc);
        if (tRc != 0) throw new IllegalStateException("OCR model rc=" + tRc);
        nativeHandle = handle;
        nlpReady = (nRc == 0);
        engineState = EngineState.READY;
        runOnUiThread(this::rebuildUi);
    }

    @Override
    protected void onDestroy() {
        if (proManager != null) proManager.destroy();
        if (nativeHandle != 0L) {
            try { QTensorOcrNative.nativeDestroy(nativeHandle); } catch (Throwable ignored) {}
            nativeHandle = 0L;
        }
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override public void onProStateChanged(boolean isPro) { runOnUiThread(this::rebuildUi); }
    @Override public void onBillingMessage(String msg) { runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show()); }

    private String t(String key) { return AppLang.t(this, key); }
    private String tf(String key, Object... args) { return AppLang.tf(this, key, args); }
    private int dp(int v) { return MenuTheme.dp(this, v); }

    private void applySystemBars() {
        Window w = getWindow();
        if (w == null) return;
        int col = MenuTheme.bg(lightTheme);
        w.setStatusBarColor(col);
        w.setNavigationBarColor(col);
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (lightTheme) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void rebuildUi() {
        applySystemBars();
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(MenuTheme.bg(lightTheme));
        root.setFitsSystemWindows(true);
        root.setClipChildren(false);
        root.addView(new MenuCanvasViews.AuroraBackdropView(this, lightTheme),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setClipChildren(false);
        shell.setClipToPadding(false);
        shell.setPadding(dp(16), dp(10), dp(16), dp(8));

        shell.addView(buildTopHeader());
        shell.addView(spaceV(10));

        if (scanning) {
            LinearLayout banner = new LinearLayout(this);
            banner.setOrientation(LinearLayout.HORIZONTAL);
            banner.setGravity(Gravity.CENTER_VERTICAL);
            banner.setBackground(MenuTheme.amberBento(this, 16, lightTheme));
            banner.setElevation(dp(8));
            banner.setPadding(dp(14), dp(10), dp(14), dp(10));
            banner.addView(MenuTheme.vectorIcon(this, R.drawable.ic_food, 18, MenuTheme.amberTxt(lightTheme)));
            banner.addView(spaceH(8));
            TextView st = new TextView(this);
            st.setText(t("Translating dishes & checking allergens..."));
            st.setTextSize(13f);
            st.setTypeface(Typeface.DEFAULT_BOLD);
            st.setTextColor(MenuTheme.amberTxt(lightTheme));
            banner.addView(st);
            shell.addView(banner);
            shell.addView(spaceV(10));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setClipChildren(false);
        body.setClipToPadding(false);
        body.setPadding(dp(2), dp(2), dp(2), dp(102));

        if (currentPage == PAGE_MENUS) buildMenusPage(body);
        else buildAllergensPage(body);

        scroll.addView(body);
        shell.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(shell, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View dock = buildFloatingDock();
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.gravity = Gravity.BOTTOM;
        dlp.setMargins(dp(16), 0, dp(16), dp(12));
        root.addView(dock, dlp);

        setContentView(root);
    }

    private View buildTopHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);

        FrameLayout logo = new FrameLayout(this);
        logo.setElevation(dp(8));
        ImageView logoImg = new ImageView(this);
        logoImg.setImageResource(R.drawable.ic_app_logo_3d);
        logoImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.addView(logoImg, new FrameLayout.LayoutParams(dp(44), dp(44)));
        row.addView(logo, new LinearLayout.LayoutParams(dp(44), dp(44)));
        row.addView(spaceH(10));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView appTitle = new TextView(this);
        appTitle.setText("QMenu");
        appTitle.setTextSize(20f);
        appTitle.setTypeface(Typeface.DEFAULT_BOLD);
        appTitle.setTextColor(MenuTheme.textPrimary(lightTheme));
        titles.addView(appTitle);

        boolean isPro = ProEntitlementManager.isPro(this);
        TextView quotaTv = new TextView(this);
        quotaTv.setText(isPro ? t("Pro Active") : tf("Free %d/5 today", DailyQuotaManager.getRemaining(this, false)));
        quotaTv.setTextSize(11.5f);
        quotaTv.setTextColor(isPro ? MenuTheme.primary(lightTheme) : MenuTheme.textMuted(lightTheme));
        titles.addView(quotaTv);
        row.addView(titles);

        FrameLayout menuBtn = new FrameLayout(this);
        MenuTheme.applyGlassDepth(menuBtn, 14, lightTheme, 8);
        MenuTheme.attachPressScale(menuBtn);
        menuBtn.addView(MenuTheme.vectorIcon(this, R.drawable.ic_menu, 20, MenuTheme.textPrimary(lightTheme)),
                new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        menuBtn.setClickable(true);
        menuBtn.setOnClickListener(v -> showMenuSheet());
        row.addView(menuBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        return row;
    }

    private View buildFloatingDock() {
        FrameLayout container = new FrameLayout(this);
        container.setClipChildren(false);
        container.setClipToPadding(false);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(MenuTheme.floatingDockBg(this, lightTheme));
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.setElevation(dp(12));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = lightTheme ? Color.parseColor("#3BEA580C") : Color.parseColor("#66000000");
            bar.setOutlineAmbientShadowColor(sc);
            bar.setOutlineSpotShadowColor(sc);
        }

        bar.addView(dockTab(R.drawable.ic_food, t("Menus"), currentPage == PAGE_MENUS, () -> {
            if (currentPage != PAGE_MENUS) { currentPage = PAGE_MENUS; rebuildUi(); }
        }));
        bar.addView(spaceH(134));
        bar.addView(dockTab(R.drawable.ic_shield, t("Allergens"), currentPage == PAGE_ALLERGENS, () -> {
            if (currentPage != PAGE_ALLERGENS) { currentPage = PAGE_ALLERGENS; rebuildUi(); }
        }));

        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(62));
        barLp.gravity = Gravity.BOTTOM;
        barLp.topMargin = dp(10);
        container.addView(bar, barLp);

        LinearLayout fab = new LinearLayout(this);
        fab.setOrientation(LinearLayout.HORIZONTAL);
        fab.setGravity(Gravity.CENTER);
        fab.setBackground(MenuTheme.luminousPill(this, 24));
        fab.setPadding(dp(18), 0, dp(18), 0);
        fab.setElevation(dp(14));
        if (Build.VERSION.SDK_INT >= 28) {
            fab.setOutlineAmbientShadowColor(Color.parseColor("#66EA580C"));
            fab.setOutlineSpotShadowColor(Color.parseColor("#66EA580C"));
        }
        fab.setClickable(true);
        MenuTheme.attachPressScale(fab);
        fab.addView(MenuTheme.vectorIcon(this, R.drawable.ic_plus, 18, Color.WHITE));
        fab.addView(spaceH(6));
        TextView ft = new TextView(this);
        ft.setText(t("Scan Menu"));
        ft.setTextSize(13f);
        ft.setTypeface(Typeface.DEFAULT_BOLD);
        ft.setTextColor(Color.WHITE);
        fab.addView(ft);
        fab.setOnClickListener(v -> showScanChooserSheet());

        FrameLayout.LayoutParams fabLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        fabLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        container.addView(fab, fabLp);
        return container;
    }

    private View dockTab(int iconRes, String label, boolean active, Runnable onTap) {
        LinearLayout tab = new LinearLayout(this);
        tab.setOrientation(LinearLayout.VERTICAL);
        tab.setGravity(Gravity.CENTER);
        tab.setClickable(true);
        tab.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        int col = active ? MenuTheme.primary(lightTheme) : MenuTheme.textMuted(lightTheme);

        ImageView iv = MenuTheme.vectorIcon(this, iconRes, 20, col);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(20), dp(20));
        ilp.gravity = Gravity.CENTER_HORIZONTAL;
        tab.addView(iv, ilp);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(11f);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tv.setTextColor(col);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.CENTER_HORIZONTAL;
        tlp.topMargin = dp(2);
        tab.addView(tv, tlp);
        tab.setOnClickListener(v -> onTap.run());
        return tab;
    }

    private void buildMenusPage(LinearLayout parent) {
        Set<String> avoids = MenuRepository.getAvoidSet(this);
        List<MenuModels.MenuScan> scans = MenuRepository.list(this);

        // 1. Dietary Allergen Shield Strip (1-tap quick filters)
        LinearLayout shieldCard = new LinearLayout(this);
        shieldCard.setOrientation(LinearLayout.VERTICAL);
        MenuTheme.applyGlassDepth(shieldCard, 20, lightTheme, 10);
        shieldCard.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView hdr = new TextView(this);
        hdr.setText(t("ALLERGEN SHIELD"));
        hdr.setTextSize(11f);
        hdr.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.setTextColor(MenuTheme.primary(lightTheme));
        shieldCard.addView(hdr);
        shieldCard.addView(spaceV(8));

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setClipChildren(false);
        LinearLayout pillRow = new LinearLayout(this);
        pillRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < ALLERGEN_KEYS.length; i++) {
            final String key = ALLERGEN_KEYS[i];
            boolean on = avoids.contains(key);
            TextView tv = new TextView(this);
            tv.setText(t(ALLERGEN_TITLES[i]));
            tv.setTextSize(12f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(on ? Color.WHITE : MenuTheme.textPrimary(lightTheme));
            tv.setBackground(on ? MenuTheme.luminousPill(this, 14) : MenuTheme.mutedPill(this, 14, lightTheme));
            tv.setElevation(on ? dp(5) : dp(2));
            tv.setPadding(dp(12), dp(6), dp(12), dp(6));
            tv.setClickable(true);
            MenuTheme.attachPressScale(tv);
            tv.setOnClickListener(v -> { MenuRepository.toggleAvoid(this, key); rebuildUi(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(6);
            pillRow.addView(tv, lp);
        }
        hsv.addView(pillRow);
        shieldCard.addView(hsv);
        parent.addView(shieldCard);
        parent.addView(spaceV(12));

        if (scans.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            MenuTheme.applyGlassDepth(empty, 20, lightTheme, 8);
            empty.setPadding(dp(20), dp(26), dp(20), dp(26));
            ImageView hero3d = new ImageView(this);
            hero3d.setImageResource(R.drawable.ic_app_logo_3d);
            hero3d.setScaleType(ImageView.ScaleType.FIT_CENTER);
            empty.addView(hero3d, new LinearLayout.LayoutParams(dp(74), dp(74)));
            empty.addView(spaceV(10));
            TextView et = new TextView(this);
            et.setText(t("No scanned menus yet — tap + Scan Menu below"));
            et.setTextSize(13.5f);
            et.setGravity(Gravity.CENTER);
            et.setTextColor(MenuTheme.textMuted(lightTheme));
            empty.addView(et);
            parent.addView(empty);
            return;
        }

        // 2. Dish Breakdown Cards from recent scans
        for (MenuModels.MenuScan scan : scans) {
            int flagged = 0;
            for (MenuModels.DishItem d : scan.dishes) {
                if (MenuAnalyzer.countMatches(d, avoids) > 0) flagged++;
            }

            LinearLayout scanHdr = new LinearLayout(this);
            scanHdr.setOrientation(LinearLayout.HORIZONTAL);
            scanHdr.setGravity(Gravity.CENTER_VERTICAL);
            TextView sTitle = new TextView(this);
            sTitle.setText(scan.title);
            sTitle.setTextSize(15f);
            sTitle.setTypeface(Typeface.DEFAULT_BOLD);
            sTitle.setTextColor(MenuTheme.textPrimary(lightTheme));
            sTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            scanHdr.addView(sTitle);

            TextView shareBtn = new TextView(this);
            shareBtn.setText("PNG");
            shareBtn.setTextSize(11.5f);
            shareBtn.setTypeface(Typeface.DEFAULT_BOLD);
            shareBtn.setTextColor(Color.WHITE);
            shareBtn.setBackground(MenuTheme.luminousPill(this, 12));
            shareBtn.setPadding(dp(10), dp(4), dp(10), dp(4));
            shareBtn.setOnClickListener(v -> shareMenuPng(scan, avoids));
            scanHdr.addView(shareBtn);
            parent.addView(scanHdr);

            TextView sMeta = new TextView(this);
            sMeta.setText(tf("%d dishes decoded · %d flagged", scan.dishes.size(), flagged));
            sMeta.setTextSize(12f);
            sMeta.setTextColor(flagged > 0 ? MenuTheme.AVOID_ROSE : MenuTheme.SAFE_MATCHA);
            parent.addView(sMeta);
            parent.addView(spaceV(8));

            for (MenuModels.DishItem d : scan.dishes) {
                parent.addView(buildDishCard(d, avoids, scan));
                parent.addView(spaceV(9));
            }
            parent.addView(spaceV(6));
        }
    }

    private View buildDishCard(MenuModels.DishItem d, Set<String> avoids, MenuModels.MenuScan scan) {
        int hits = MenuAnalyzer.countMatches(d, avoids);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        MenuTheme.applyGlassDepth(card, 18, lightTheme, 9);
        MenuTheme.attachPressScale(card);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setClickable(true);
        card.setOnClickListener(v -> showDishModal(d, avoids, scan));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout nameCol = new LinearLayout(this);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String mainTitle = AppLang.isThai(this) ? d.translatedTh : d.translatedEn;
        String subTitle = AppLang.isThai(this) ? d.translatedEn : d.translatedTh;

        TextView t1 = new TextView(this);
        t1.setText(mainTitle + (d.priceThb > 0 ? " · ฿" + d.priceThb : ""));
        t1.setTextSize(15f);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        t1.setTextColor(MenuTheme.textPrimary(lightTheme));
        nameCol.addView(t1);

        if (!subTitle.equals(mainTitle)) {
            TextView t2 = new TextView(this);
            t2.setText(subTitle);
            t2.setTextSize(12.5f);
            t2.setTextColor(MenuTheme.textMuted(lightTheme));
            nameCol.addView(t2);
        }
        top.addView(nameCol);

        TextView badge = new TextView(this);
        badge.setText(hits > 0 ? t("Avoid") : t("Safe"));
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(Color.WHITE);
        badge.setBackground(MenuTheme.solidPill(this, 12, MenuTheme.safetyColor(hits)));
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        top.addView(badge);
        card.addView(top);
        card.addView(spaceV(8));

        MenuCanvasViews.MacroBarView bar = new MenuCanvasViews.MacroBarView(this);
        bar.setMacros(d.proteinG, d.carbsG, d.fatG);
        card.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)));
        card.addView(spaceV(5));

        TextView macros = new TextView(this);
        macros.setText(tf("%d kcal · P %dg / C %dg / F %dg", d.calories, d.proteinG, d.carbsG, d.fatG));
        macros.setTextSize(11.5f);
        macros.setTextColor(MenuTheme.textMuted(lightTheme));
        card.addView(macros);
        return card;
    }

    private void buildAllergensPage(LinearLayout parent) {
        Set<String> avoids = MenuRepository.getAvoidSet(this);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        MenuTheme.applyGlassDepth(info, 20, lightTheme, 10);
        info.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView h = new TextView(this);
        h.setText(t("ALLERGEN SHIELD"));
        h.setTextSize(15f);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setTextColor(MenuTheme.primary(lightTheme));
        info.addView(h);
        info.addView(spaceV(4));
        TextView sub = new TextView(this);
        sub.setText(t("Tap any allergen below to highlight risky dishes automatically across every menu scan."));
        sub.setTextSize(13f);
        sub.setTextColor(MenuTheme.textMuted(lightTheme));
        info.addView(sub);
        parent.addView(info);
        parent.addView(spaceV(12));

        for (int i = 0; i < ALLERGEN_KEYS.length; i++) {
            final String key = ALLERGEN_KEYS[i];
            boolean on = avoids.contains(key);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            MenuTheme.applyGlassDepth(row, 18, lightTheme, 8);
            MenuTheme.attachPressScale(row);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.setClickable(true);
            row.setOnClickListener(v -> { MenuRepository.toggleAvoid(this, key); rebuildUi(); });

            TextView tv = new TextView(this);
            tv.setText(t(ALLERGEN_TITLES[i]));
            tv.setTextSize(15f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(MenuTheme.textPrimary(lightTheme));
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tv);

            TextView state = new TextView(this);
            state.setText(on ? t("Avoid") : t("Safe"));
            state.setTextSize(12f);
            state.setTypeface(Typeface.DEFAULT_BOLD);
            state.setTextColor(Color.WHITE);
            state.setBackground(MenuTheme.solidPill(this, 12, on ? MenuTheme.AVOID_ROSE : MenuTheme.SAFE_MATCHA));
            state.setPadding(dp(12), dp(5), dp(12), dp(5));
            row.addView(state);

            parent.addView(row);
            parent.addView(spaceV(9));
        }
    }

    private void showDishModal(MenuModels.DishItem d, Set<String> avoids, MenuModels.MenuScan scan) {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(MenuTheme.modalSurface(this, 24, lightTheme));
        outer.setElevation(dp(18));
        outer.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView title = new TextView(this);
        title.setText(d.translatedEn);
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(MenuTheme.textPrimary(lightTheme));
        outer.addView(title);

        TextView th = new TextView(this);
        th.setText(d.translatedTh);
        th.setTextSize(15f);
        th.setTypeface(Typeface.DEFAULT_BOLD);
        th.setTextColor(MenuTheme.primary(lightTheme));
        outer.addView(th);
        outer.addView(spaceV(10));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(MenuTheme.modalInput(this, 14, lightTheme));
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        TextView orderHdr = new TextView(this);
        orderHdr.setText(t("Show Thai Order Card"));
        orderHdr.setTextSize(11.5f);
        orderHdr.setTypeface(Typeface.DEFAULT_BOLD);
        orderHdr.setTextColor(MenuTheme.textMuted(lightTheme));
        box.addView(orderHdr);
        box.addView(spaceV(4));
        String orderStr = MenuAnalyzer.buildThaiOrderCardText(d, avoids);
        TextView orderTv = new TextView(this);
        orderTv.setText(orderStr);
        orderTv.setTextSize(15.5f);
        orderTv.setTypeface(Typeface.DEFAULT_BOLD);
        orderTv.setTextColor(MenuTheme.textPrimary(lightTheme));
        box.addView(orderTv);
        outer.addView(box);
        outer.addView(spaceV(12));

        outer.addView(actionButton(R.drawable.ic_save, t("Copy Order Text"), true, v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("ThaiOrder", orderStr));
            Toast.makeText(this, t("Order copied"), Toast.LENGTH_SHORT).show();
        }));
        outer.addView(spaceV(8));
        outer.addView(actionButton(R.drawable.ic_share, t("Share Breakdown PNG"), false, v -> {
            dlg.dismiss();
            shareMenuPng(scan, avoids);
        }));
        outer.addView(spaceV(8));
        outer.addView(actionButton(R.drawable.ic_close, t("Delete"), false, v -> {
            MenuRepository.delete(this, scan.id);
            dlg.dismiss();
            rebuildUi();
        }));

        dlg.setContentView(outer);
        styleModalWindow(dlg, 390);
        dlg.show();
    }

    private void showScanChooserSheet() {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(MenuTheme.modalSurface(this, 24, lightTheme));
        sheet.setElevation(dp(18));
        sheet.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView head = new TextView(this);
        head.setText(t("Scan Restaurant Menu"));
        head.setTextSize(16.5f);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(MenuTheme.textPrimary(lightTheme));
        sheet.addView(head);
        sheet.addView(spaceV(12));

        sheet.addView(actionButton(R.drawable.ic_camera, t("Take Menu Photo"), true, v -> { dlg.dismiss(); openCameraCapture(); }));
        sheet.addView(spaceV(8));
        sheet.addView(actionButton(R.drawable.ic_photo, t("Select Menu Photo"), false, v -> { dlg.dismiss(); openGalleryPicker(); }));
        sheet.addView(spaceV(8));
        sheet.addView(actionButton(R.drawable.ic_edit, t("Type Dish Name to Check"), false, v -> { dlg.dismiss(); showManualInputModal(); }));

        dlg.setContentView(sheet);
        styleModalWindow(dlg, 360);
        dlg.show();
    }

    private void showManualInputModal() {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(MenuTheme.modalSurface(this, 24, lightTheme));
        box.setElevation(dp(18));
        box.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView head = new TextView(this);
        head.setText(t("Type Dish Name to Check"));
        head.setTextSize(17f);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(MenuTheme.textPrimary(lightTheme));
        box.addView(head);
        box.addView(spaceV(10));

        EditText et = new EditText(this);
        et.setHint(t("Enter dish names (1 per line)"));
        et.setSingleLine(false);
        et.setMinLines(4);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setTextSize(14f);
        et.setTextColor(MenuTheme.textPrimary(lightTheme));
        et.setHintTextColor(MenuTheme.textMuted(lightTheme));
        et.setBackground(MenuTheme.modalInput(this, 14, lightTheme));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.addView(et);
        box.addView(spaceV(12));

        box.addView(actionButton(R.drawable.ic_save, t("Analyze Dishes"), true, v -> {
            String raw = et.getText().toString().trim();
            if (!raw.isEmpty()) {
                MenuModels.MenuScan scan = MenuAnalyzer.parse(raw);
                if (!scan.dishes.isEmpty()) {
                    MenuRepository.upsert(this, scan);
                    Toast.makeText(this, t("Menu saved"), Toast.LENGTH_SHORT).show();
                }
            }
            dlg.dismiss();
            rebuildUi();
        }));
        box.addView(spaceV(8));
        box.addView(actionButton(R.drawable.ic_close, t("Cancel"), false, v -> dlg.dismiss()));

        dlg.setContentView(box);
        styleModalWindow(dlg, 385);
        dlg.show();
    }

    private void showMenuSheet() {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(MenuTheme.modalSurface(this, 24, lightTheme));
        sheet.setElevation(dp(18));
        sheet.setPadding(dp(18), dp(16), dp(18), dp(18));

        TextView title = new TextView(this);
        title.setText(t("More & Settings"));
        title.setTextSize(16.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(MenuTheme.textPrimary(lightTheme));
        sheet.addView(title);
        sheet.addView(spaceV(12));

        sheet.addView(actionButton(R.drawable.ic_theme_moon,
                lightTheme ? t("Switch to Dark Roast") : t("Switch to Peach Cream Glass"), false, v -> {
                    lightTheme = !lightTheme;
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_LIGHT, lightTheme).apply();
                    dlg.dismiss();
                    rebuildUi();
                }));
        sheet.addView(spaceV(8));

        sheet.addView(actionButton(R.drawable.ic_language,
                AppLang.isThai(this) ? t("ภาษา: ไทย -> English") : t("Language: English -> ไทย"), false, v -> {
                    AppLang.toggle(this);
                    dlg.dismiss();
                    rebuildUi();
                }));
        sheet.addView(spaceV(8));

        boolean isPro = ProEntitlementManager.isPro(this);
        String price = ProEntitlementManager.getDisplayPrice(this);
        if (!isPro) {
            sheet.addView(actionButton(R.drawable.ic_play, t("Watch Ad for +2 Free Credits"), false, v -> {
                dlg.dismiss();
                if (adMobManager == null) adMobManager = new AdMobRewardedManager(this);
                adMobManager.showRewardedAd(this, () -> {
                    DailyQuotaManager.grantBonus(this, 2);
                    rebuildUi();
                    Toast.makeText(this, t("Earned +2 free credits!"), Toast.LENGTH_LONG).show();
                }, msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
            }));
            sheet.addView(spaceV(8));
        }
        sheet.addView(actionButton(R.drawable.ic_crown,
                isPro ? t("QMenu Pro Active (Unlimited)") : tf("Unlock QMenu Pro (%s Lifetime)", price),
                !isPro, v -> { dlg.dismiss(); if (!isPro) showProPaywallDialog(); }));
        sheet.addView(spaceV(8));

        sheet.addView(actionButton(R.drawable.ic_crown, t("Restore Purchase"), false, v -> {
            dlg.dismiss();
            proManager.restorePurchases();
        }));
        sheet.addView(spaceV(12));

        LinearLayout engineCard = new LinearLayout(this);
        engineCard.setOrientation(LinearLayout.VERTICAL);
        engineCard.setBackground(MenuTheme.modalInput(this, 14, lightTheme));
        engineCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        TextView eh = new TextView(this);
        eh.setText(t("Offline Menu AI Engine"));
        eh.setTextSize(13f);
        eh.setTypeface(Typeface.DEFAULT_BOLD);
        eh.setTextColor(MenuTheme.textPrimary(lightTheme));
        engineCard.addView(eh);
        TextView eb = new TextView(this);
        String statusStr = engineState == EngineState.READY ? t("Thai/EN Menu AI Ready 100%")
                : (engineState == EngineState.LOADING ? t("Preparing offline Thai/EN menu AI...")
                : tf("Failed to load AI model: %s", engineError));
        eb.setText(statusStr + "\n" + t("Menu photos & allergen profiles stay 100% on your phone. Zero cloud uploads."));
        eb.setTextSize(12f);
        eb.setTextColor(MenuTheme.textMuted(lightTheme));
        engineCard.addView(eb);
        sheet.addView(engineCard);

        dlg.setContentView(sheet);
        styleModalWindow(dlg, 380);
        dlg.show();
    }

    private void showProPaywallDialog() {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(MenuTheme.modalSurface(this, 24, lightTheme));
        box.setElevation(dp(18));
        box.setPadding(dp(18), dp(18), dp(18), dp(18));

        String price = ProEntitlementManager.getDisplayPrice(this);
        TextView title = new TextView(this);
        title.setText(tf("Unlock QMenu Pro (%s · One-Time)", price));
        title.setTextSize(17.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(MenuTheme.textPrimary(lightTheme));
        box.addView(title);
        box.addView(spaceV(6));

        TextView sub = new TextView(this);
        sub.setText(t("Dine anywhere offline — unlimited Thai/EN menu translations, allergen flags, calorie macros & order cards."));
        sub.setTextSize(13f);
        sub.setTextColor(MenuTheme.textMuted(lightTheme));
        box.addView(sub);
        box.addView(spaceV(12));

        String[] perks = {
                t("Unlimited Thai & English menu OCR translations"),
                t("Instant Halal, Peanut, Seafood, Dairy & Gluten warnings"),
                t("Ad-free forever & works anywhere offline")
        };
        for (String pk : perks) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(MenuTheme.vectorIcon(this, R.drawable.ic_check, 16, MenuTheme.primary(lightTheme)));
            row.addView(spaceH(8));
            TextView tv = new TextView(this);
            tv.setText(pk);
            tv.setTextSize(13f);
            tv.setTextColor(MenuTheme.textPrimary(lightTheme));
            row.addView(tv);
            box.addView(row);
            box.addView(spaceV(6));
        }

        box.addView(spaceV(8));
        box.addView(actionButton(R.drawable.ic_play, t("Watch Ad for +2 Free Credits"), false, v -> {
            dlg.dismiss();
            if (adMobManager == null) adMobManager = new AdMobRewardedManager(this);
            adMobManager.showRewardedAd(this, () -> {
                DailyQuotaManager.grantBonus(this, 2);
                rebuildUi();
                Toast.makeText(this, t("Earned +2 free credits!"), Toast.LENGTH_LONG).show();
            }, msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
        }));
        box.addView(spaceV(8));
        box.addView(actionButton(R.drawable.ic_crown, tf("Buy Lifetime Pro (%s)", price), true, v -> {
            dlg.dismiss();
            proManager.launchPurchase();
        }));
        box.addView(spaceV(8));
        box.addView(actionButton(R.drawable.ic_close, t("Close"), false, v -> dlg.dismiss()));

        dlg.setContentView(box);
        styleModalWindow(dlg, 385);
        dlg.show();
    }

    private void shareMenuPng(MenuModels.MenuScan scan, Set<String> avoids) {
        executor.execute(() -> {
            try {
                File f = MenuCardExporter.exportBreakdownPng(this, scan, avoids);
                Uri u = MenuShareProvider.getUriForFile(f);
                runOnUiThread(() -> startActivity(Intent.createChooser(
                        new Intent(Intent.ACTION_SEND).setType("image/png")
                                .putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                        t("Share Breakdown PNG"))));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, tf("Export failed: %s", e.getMessage()), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void openGalleryPicker() {
        Intent i = Build.VERSION.SDK_INT >= 33
                ? new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*")
                : new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, REQ_PICK_IMAGE);
    }

    private void openCameraCapture() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
            return;
        }
        File f = new File(MenuShareProvider.getSharedDir(this), "menu_" + System.currentTimeMillis() + ".jpg");
        pendingCameraUri = MenuShareProvider.getUriForFile(f);
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, pendingCameraUri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        startActivityForResult(i, REQ_CAMERA);
    }

    @Override
    public void onRequestPermissionsResult(int rc, String[] perms, int[] res) {
        if (rc == REQ_CAMERA_PERM) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) openCameraCapture();
            else Toast.makeText(this, t("Camera permission is required to scan menus"), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int rc, int resCode, Intent data) {
        if (resCode != RESULT_OK) return;
        if (rc == REQ_PICK_IMAGE && data != null && data.getData() != null) processMenuUri(data.getData());
        else if (rc == REQ_CAMERA && pendingCameraUri != null) processMenuUri(pendingCameraUri);
    }

    private void processMenuUri(Uri uri) {
        boolean pro = ProEntitlementManager.isPro(this);
        if (!DailyQuotaManager.canScan(this, pro)) {
            Toast.makeText(this, t("Daily free limit (5/5) reached — Unlock Pro for unlimited scans"), Toast.LENGTH_LONG).show();
            showProPaywallDialog();
            return;
        }
        scanning = true;
        rebuildUi();
        executor.execute(() -> {
            try {
                ensureEngineLoaded();
                File photo = persistScanPhoto(uri);
                String ocr = QTensorOcrNative.nativeRunTextFile(nativeHandle, photo.getAbsolutePath());
                MenuModels.MenuScan scan = MenuAnalyzer.parse(ocr);
                scan.imagePath = photo.getAbsolutePath();
                if (!scan.dishes.isEmpty()) MenuRepository.upsert(this, scan);
                DailyQuotaManager.consumeOne(this, pro);
                runOnUiThread(() -> {
                    scanning = false;
                    rebuildUi();
                    Toast.makeText(this, t("Menu saved"), Toast.LENGTH_SHORT).show();
                });
            } catch (Throwable t) {
                Log.e("QMenuScan", "scan failed", t);
                runOnUiThread(() -> {
                    scanning = false;
                    rebuildUi();
                    Toast.makeText(this, tf("Failed to load AI model: %s", t.getMessage()), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private File persistScanPhoto(Uri uri) throws Exception {
        File dir = new File(getFilesDir(), "menu_photos");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, "menu_" + System.currentTimeMillis() + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dst)) {
            if (in == null) throw new IllegalStateException("Cannot open image");
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
        }
        return dst;
    }

    private View actionButton(int iconRes, String label, boolean primary, View.OnClickListener click) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(primary ? MenuTheme.luminousPill(this, 16) : MenuTheme.modalInput(this, 16, lightTheme));
        b.setElevation(primary ? dp(6) : dp(2));
        b.setPadding(dp(14), dp(12), dp(14), dp(12));
        b.setClickable(true);
        MenuTheme.attachPressScale(b);
        b.addView(MenuTheme.vectorIcon(this, iconRes, 17, primary ? Color.WHITE : MenuTheme.textPrimary(lightTheme)));
        b.addView(spaceH(8));
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(primary ? Color.WHITE : MenuTheme.textPrimary(lightTheme));
        b.addView(tv);
        b.setOnClickListener(click);
        return b;
    }

    private void styleModalWindow(Dialog dlg, int maxWidthDp) {
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.76f);
            if (Build.VERSION.SDK_INT >= 31) w.setBackgroundBlurRadius(dp(22));
            int screenW = getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(screenW - dp(24), dp(maxWidthDp)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private View spaceH(int dpVal) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(dp(dpVal), 1)); return v; }
    private View spaceV(int dpVal) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dpVal))); return v; }
}
