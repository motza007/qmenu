package com.pmdeveloper.qmenu;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Local JSON persistence for scanned menus and user allergen shield preferences.
 */
public final class MenuRepository {
    private static final String FILE_MENUS = "qmenu_scans.json";
    private static final String PREFS_SHIELD = "qmenu_allergen_shield";
    private static final String KEY_AVOIDS = "avoid_list";

    private MenuRepository() {}

    public static synchronized Set<String> getAvoidSet(Context ctx) {
        Set<String> out = new LinkedHashSet<>();
        if (ctx == null) return out;
        String raw = ctx.getApplicationContext().getSharedPreferences(PREFS_SHIELD, Context.MODE_PRIVATE)
                .getString(KEY_AVOIDS, "");
        if (raw != null && !raw.isEmpty()) {
            for (String p : raw.split(",")) {
                if (!p.trim().isEmpty()) out.add(p.trim());
            }
        }
        return out;
    }

    public static synchronized void toggleAvoid(Context ctx, String allergenKey) {
        Set<String> set = getAvoidSet(ctx);
        if (set.contains(allergenKey)) set.remove(allergenKey);
        else set.add(allergenKey);
        ctx.getApplicationContext().getSharedPreferences(PREFS_SHIELD, Context.MODE_PRIVATE)
                .edit().putString(KEY_AVOIDS, String.join(",", set)).apply();
    }

    public static synchronized List<MenuModels.MenuScan> list(Context ctx) {
        List<MenuModels.MenuScan> out = new ArrayList<>();
        try {
            File f = new File(ctx.getFilesDir(), FILE_MENUS);
            if (!f.exists()) return out;
            JSONArray arr = new JSONArray(readFile(f));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                MenuModels.MenuScan scan = new MenuModels.MenuScan();
                scan.id = o.optString("id");
                scan.title = o.optString("title");
                scan.imagePath = o.optString("imagePath", "");
                scan.createdAt = o.optLong("createdAt", 0L);
                JSONArray da = o.optJSONArray("dishes");
                if (da != null) {
                    for (int j = 0; j < da.length(); j++) {
                        JSONObject d = da.getJSONObject(j);
                        List<String> als = new ArrayList<>();
                        JSONArray aa = d.optJSONArray("allergens");
                        if (aa != null) {
                            for (int k = 0; k < aa.length(); k++) als.add(aa.optString(k));
                        }
                        scan.dishes.add(new MenuModels.DishItem(
                                d.optString("rawName"),
                                d.optString("translatedEn"),
                                d.optString("translatedTh"),
                                d.optInt("priceThb", 0),
                                d.optInt("calories", 350),
                                d.optInt("proteinG", 15),
                                d.optInt("carbsG", 40),
                                d.optInt("fatG", 12),
                                als
                        ));
                    }
                }
                out.add(scan);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static synchronized void saveAll(Context ctx, List<MenuModels.MenuScan> scans) {
        try {
            JSONArray arr = new JSONArray();
            for (MenuModels.MenuScan s : scans) {
                JSONObject o = new JSONObject();
                o.put("id", s.id);
                o.put("title", s.title);
                o.put("imagePath", s.imagePath);
                o.put("createdAt", s.createdAt);
                JSONArray da = new JSONArray();
                for (MenuModels.DishItem d : s.dishes) {
                    JSONObject doj = new JSONObject();
                    doj.put("rawName", d.rawName);
                    doj.put("translatedEn", d.translatedEn);
                    doj.put("translatedTh", d.translatedTh);
                    doj.put("priceThb", d.priceThb);
                    doj.put("calories", d.calories);
                    doj.put("proteinG", d.proteinG);
                    doj.put("carbsG", d.carbsG);
                    doj.put("fatG", d.fatG);
                    JSONArray aa = new JSONArray();
                    for (String al : d.allergens) aa.put(al);
                    doj.put("allergens", aa);
                    da.put(doj);
                }
                o.put("dishes", da);
                arr.put(o);
            }
            writeFile(new File(ctx.getFilesDir(), FILE_MENUS), arr.toString());
        } catch (Throwable ignored) {}
    }

    public static synchronized void upsert(Context ctx, MenuModels.MenuScan scan) {
        List<MenuModels.MenuScan> all = list(ctx);
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(scan.id)) {
                all.set(i, scan);
                found = true;
                break;
            }
        }
        if (!found) all.add(0, scan);
        saveAll(ctx, all);
    }

    public static synchronized void delete(Context ctx, String id) {
        List<MenuModels.MenuScan> all = list(ctx);
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).id.equals(id)) {
                String img = all.get(i).imagePath;
                if (img != null && !img.isEmpty()) {
                    try { new File(img).delete(); } catch (Throwable ignored) {}
                }
                all.remove(i);
            }
        }
        saveAll(ctx, all);
    }

    private static String readFile(File f) throws Exception {
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int read = 0;
            while (read < buf.length) {
                int r = fis.read(buf, read, buf.length - read);
                if (r < 0) break;
                read += r;
            }
            return new String(buf, 0, read, StandardCharsets.UTF_8);
        }
    }

    private static void writeFile(File f, String content) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(content.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        }
    }
}
