package com.pmdeveloper.qmenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 100% offline Thai <-> English Dish Translator, Calorie/Macro Estimator, & Allergen Tagger.
 * Never outputs raw JSON, HTML BBOX tags, or Markdown syntax (KAIZEN-016).
 */
public final class MenuAnalyzer {
    private static final Pattern BBOX_PATTERN = Pattern.compile("<!--\\s*BBOX:[^>]*-->");
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern PRICE_PATTERN = Pattern.compile("(?:฿|THB|บาท)?\\s*([0-9]{2,4})(?:\\s*(?:฿|THB|บาท|\\.-))?$");

    private static final class DishEntry {
        final String th;
        final String en;
        final int kcal, p, c, f;
        final String[] tags;

        DishEntry(String th, String en, int kcal, int p, int c, int f, String... tags) {
            this.th = th;
            this.en = en;
            this.kcal = kcal;
            this.p = p;
            this.c = c;
            this.f = f;
            this.tags = tags;
        }
    }

    private static final List<DishEntry> DICT = new ArrayList<>();
    static {
        add("ผัดไทยกุ้งสด", "Pad Thai with Fresh Shrimp", 540, 24, 62, 21, MenuModels.ALLERGEN_SEAFOOD, MenuModels.ALLERGEN_PEANUTS, MenuModels.ALLERGEN_GLUTEN);
        add("ผัดไทย", "Pad Thai (Stir-Fried Rice Noodles)", 480, 16, 62, 18, MenuModels.ALLERGEN_PEANUTS);
        add("ต้มยำกุ้ง", "Tom Yum Goong (Spicy Shrimp Soup)", 240, 22, 12, 11, MenuModels.ALLERGEN_SEAFOOD, MenuModels.ALLERGEN_SPICY);
        add("ส้มตำไทย", "Som Tum Thai (Green Papaya Salad)", 175, 5, 26, 6, MenuModels.ALLERGEN_PEANUTS, MenuModels.ALLERGEN_SEAFOOD, MenuModels.ALLERGEN_SPICY);
        add("ส้มตำปูปลาร้า", "Som Tum Pu Pla Ra (Crab & Fermented Fish)", 160, 8, 22, 4, MenuModels.ALLERGEN_SEAFOOD, MenuModels.ALLERGEN_SPICY);
        add("กะเพราหมูสับ", "Pad Kra Pao Moo (Spicy Basil Minced Pork)", 520, 28, 48, 24, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_SPICY, MenuModels.ALLERGEN_GLUTEN);
        add("กะเพราไก่", "Pad Kra Pao Gai (Spicy Basil Chicken)", 465, 31, 48, 16, MenuModels.ALLERGEN_SPICY, MenuModels.ALLERGEN_GLUTEN);
        add("ข้าวมันไก่", "Khao Man Gai (Hainanese Chicken Rice)", 590, 28, 64, 24);
        add("ข้าวขาหมู", "Khao Kha Moo (Braised Pork Leg on Rice)", 690, 32, 66, 33, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_GLUTEN);
        add("ข้าวผัดปู", "Crab Fried Rice", 520, 24, 64, 18, MenuModels.ALLERGEN_SEAFOOD);
        add("ข้าวผัดหมู", "Pork Fried Rice", 545, 22, 65, 21, MenuModels.ALLERGEN_PORK);
        add("ข้าวผัดกุ้ง", "Shrimp Fried Rice", 510, 23, 64, 17, MenuModels.ALLERGEN_SEAFOOD);
        add("แกงเขียวหวานไก่", "Green Curry with Chicken", 420, 26, 16, 28, MenuModels.ALLERGEN_SPICY);
        add("แกงมัสมั่น", "Massaman Curry", 495, 24, 24, 34, MenuModels.ALLERGEN_PEANUTS);
        add("พะแนงหมู", "Panang Pork Curry", 460, 25, 18, 32, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_PEANUTS, MenuModels.ALLERGEN_SPICY);
        add("ข้าวซอยไก่", "Khao Soi Chiang Mai Curry Noodles", 580, 28, 56, 27, MenuModels.ALLERGEN_GLUTEN, MenuModels.ALLERGEN_SPICY);
        add("ต้มข่าไก่", "Tom Kha Gai (Coconut Galangal Chicken Soup)", 340, 22, 14, 22);
        add("ลาบหมู", "Larb Moo (Spicy Minced Pork Salad)", 280, 26, 9, 15, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_SPICY);
        add("หมูปิ้ง", "Moo Ping (Grilled Pork Skewers)", 310, 22, 14, 18, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_GLUTEN);
        add("คอหมูย่าง", "Grilled Pork Neck", 390, 27, 6, 29, MenuModels.ALLERGEN_PORK);
        add("หมูกรอบ", "Crispy Pork Belly", 480, 20, 8, 41, MenuModels.ALLERGEN_PORK);
        add("ราดหน้าหมู", "Rad Na (Gravy Wide Noodles with Pork)", 460, 22, 58, 15, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_GLUTEN);
        add("ผัดซีอิ๊ว", "Pad See Ew (Soy Sauce Stir-Fried Noodles)", 540, 22, 62, 22, MenuModels.ALLERGEN_GLUTEN);
        add("ก๋วยเตี๋ยวเรือ", "Boat Noodles Soup", 390, 24, 48, 11, MenuModels.ALLERGEN_GLUTEN);
        add("ปลากะพงทอดน้ำปลา", "Deep-Fried Sea Bass with Fish Sauce", 520, 44, 12, 32, MenuModels.ALLERGEN_SEAFOOD);
        add("กุ้งเผา", "Grilled River Prawns", 260, 42, 2, 8, MenuModels.ALLERGEN_SEAFOOD);
        add("หมึกนึ่งมะนาว", "Steamed Squid with Spicy Lime", 210, 32, 8, 5, MenuModels.ALLERGEN_SEAFOOD, MenuModels.ALLERGEN_SPICY);
        add("ข้าวเหนียวมะม่วง", "Mango Sticky Rice", 430, 6, 78, 11);
        add("ชาไทยเย็น", "Thai Iced Tea (with Condensed Milk)", 260, 3, 44, 8, MenuModels.ALLERGEN_DAIRY);
        add("กาแฟเย็น", "Iced Milk Coffee", 210, 4, 32, 7, MenuModels.ALLERGEN_DAIRY);
        add("มัทฉะลาเต้", "Matcha Green Tea Latte", 190, 6, 26, 7, MenuModels.ALLERGEN_DAIRY);
        add("สลัดไก่ย่าง", "Grilled Chicken Garden Salad", 310, 32, 16, 12);
        add("พิซซ่า", "Cheese Pizza", 680, 28, 74, 29, MenuModels.ALLERGEN_DAIRY, MenuModels.ALLERGEN_GLUTEN);
        add("พาสต้าคาโบนาร่า", "Spaghetti Carbonara", 640, 24, 68, 30, MenuModels.ALLERGEN_DAIRY, MenuModels.ALLERGEN_GLUTEN, MenuModels.ALLERGEN_PORK);
        add("สเต๊กปลาแซลมอน", "Grilled Salmon Steak", 450, 40, 6, 29, MenuModels.ALLERGEN_SEAFOOD);
        add("เบอร์เกอร์เนื้อ", "Classic Beef Burger", 610, 34, 46, 32, MenuModels.ALLERGEN_GLUTEN, MenuModels.ALLERGEN_DAIRY);
        add("ราเมนหมูชาชู", "Tonkotsu Chashu Ramen", 620, 28, 66, 26, MenuModels.ALLERGEN_PORK, MenuModels.ALLERGEN_GLUTEN);
        add("ข้าวหน้าเนื้อ", "Beef Gyudon Rice Bowl", 590, 29, 72, 20, MenuModels.ALLERGEN_GLUTEN);
    }

    private static void add(String th, String en, int kcal, int p, int c, int f, String... tags) {
        DICT.add(new DishEntry(th, en, kcal, p, c, f, tags));
    }

    private MenuAnalyzer() {}

    public static MenuModels.MenuScan parse(String rawOcr) {
        MenuModels.MenuScan scan = new MenuModels.MenuScan();
        scan.id = "menu_" + System.currentTimeMillis();
        scan.createdAt = System.currentTimeMillis();

        String clean = sanitize(rawOcr);
        String[] lines = clean.split("\\r?\\n");
        String pickedTitle = "";

        for (String line : lines) {
            String ln = line.replaceFirst("^(#+|\\*|\\-|•)\\s*", "").trim();
            if (ln.length() < 2 || ln.startsWith("{") || ln.startsWith("}")) continue;
            if (ln.toLowerCase(Locale.US).startsWith("menu") || ln.contains("เมนู") || ln.contains("ร้าน") || ln.contains("restaurant")) {
                if (pickedTitle.isEmpty()) pickedTitle = ln;
                continue;
            }
            MenuModels.DishItem d = analyzeSingleLine(ln);
            if (d != null) {
                scan.dishes.add(d);
            }
        }
        if (pickedTitle.isEmpty()) {
            pickedTitle = !scan.dishes.isEmpty() ? scan.dishes.get(0).translatedEn : "Scanned Menu";
        }
        scan.title = pickedTitle.length() > 48 ? pickedTitle.substring(0, 47) + "…" : pickedTitle;
        return scan;
    }

    public static MenuModels.DishItem analyzeSingleLine(String line) {
        String s = sanitize(line);
        if (s.length() < 2) return null;

        int price = 0;
        Matcher pm = PRICE_PATTERN.matcher(s);
        if (pm.find()) {
            try { price = Integer.parseInt(pm.group(1)); } catch (Throwable ignored) {}
            s = s.substring(0, pm.start()).trim();
        }
        if (s.length() < 2) return null;

        String low = s.toLowerCase(Locale.US);
        DishEntry best = null;
        for (DishEntry e : DICT) {
            if (s.contains(e.th) || low.contains(e.en.toLowerCase(Locale.US))) {
                best = e;
                break;
            }
        }

        Set<String> allergens = new LinkedHashSet<>();
        if (best != null) {
            for (String tag : best.tags) allergens.add(tag);
        }
        // Heuristic ingredient keywords for unlisted items
        if (s.contains("หมู") || s.contains("เบคอน") || low.contains("pork") || low.contains("bacon") || low.contains("ham")) {
            allergens.add(MenuModels.ALLERGEN_PORK);
        }
        if (s.contains("ถั่ว") || low.contains("peanut") || low.contains("cashew") || low.contains("nut")) {
            allergens.add(MenuModels.ALLERGEN_PEANUTS);
        }
        if (s.contains("กุ้ง") || s.contains("ปู") || s.contains("ปลาหมึก") || s.contains("หอย") || s.contains("ทะเล") || s.contains("แซลมอน")
                || low.contains("shrimp") || low.contains("prawn") || low.contains("crab") || low.contains("squid") || low.contains("seafood") || low.contains("salmon") || low.contains("fish")) {
            allergens.add(MenuModels.ALLERGEN_SEAFOOD);
        }
        if (s.contains("นม") || s.contains("ชีส") || s.contains("เนย") || s.contains("ครีม")
                || low.contains("milk") || low.contains("cheese") || low.contains("cream") || low.contains("butter") || low.contains("latte")) {
            allergens.add(MenuModels.ALLERGEN_DAIRY);
        }
        if (s.contains("บะหมี่") || s.contains("พาสต้า") || s.contains("แป้ง") || s.contains("ขนมปัง") || s.contains("ซีอิ๊ว")
                || low.contains("pasta") || low.contains("noodle") || low.contains("bread") || low.contains("burger") || low.contains("pizza")) {
            allergens.add(MenuModels.ALLERGEN_GLUTEN);
        }
        if (s.contains("เผ็ด") || s.contains("พริก") || s.contains("ต้มยำ") || s.contains("กะเพรา") || s.contains("ตำ") || s.contains("แกง")
                || low.contains("spicy") || low.contains("chili") || low.contains("curry")) {
            allergens.add(MenuModels.ALLERGEN_SPICY);
        }

        String en = best != null ? best.en : s;
        String th = best != null ? best.th : s;
        int kcal = best != null ? best.kcal : estimateCalories(s, allergens);
        int p = best != null ? best.p : Math.max(8, Math.round(kcal * 0.18f / 4f));
        int c = best != null ? best.c : Math.max(12, Math.round(kcal * 0.48f / 4f));
        int f = best != null ? best.f : Math.max(6, Math.round(kcal * 0.34f / 9f));

        return new MenuModels.DishItem(s, en, th, price, kcal, p, c, f, new ArrayList<>(allergens));
    }

    private static int estimateCalories(String name, Set<String> allergens) {
        int base = 390;
        String low = name.toLowerCase(Locale.US);
        if (name.contains("ทอด") || name.contains("กรอบ") || low.contains("fried") || low.contains("crispy")) base += 160;
        if (name.contains("ต้ม") || name.contains("นึ่ง") || name.contains("ยำ") || low.contains("steamed") || low.contains("salad") || low.contains("soup")) base -= 110;
        if (allergens.contains(MenuModels.ALLERGEN_DAIRY) || allergens.contains(MenuModels.ALLERGEN_PORK)) base += 70;
        return Math.max(120, Math.min(850, base));
    }

    public static String sanitize(String raw) {
        if (raw == null) return "";
        String s = BBOX_PATTERN.matcher(raw).replaceAll(" ");
        s = HTML_TAG_PATTERN.matcher(s).replaceAll(" ");
        return s.replace("**", "").replace("__", "").replace("`", "").trim();
    }

    public static int countMatches(MenuModels.DishItem d, Set<String> userAvoids) {
        int hits = 0;
        for (String a : d.allergens) {
            if (userAvoids.contains(a)) hits++;
        }
        return hits;
    }

    public static String buildThaiOrderCardText(MenuModels.DishItem d, Set<String> userAvoids) {
        StringBuilder sb = new StringBuilder();
        sb.append("ขอสั่ง: ").append(d.translatedTh);
        List<String> reqs = new ArrayList<>();
        if (userAvoids.contains(MenuModels.ALLERGEN_PORK)) reqs.add("ไม่ใส่หมู/น้ำมันหมู");
        if (userAvoids.contains(MenuModels.ALLERGEN_PEANUTS)) reqs.add("ไม่ใส่ถั่วลิสง");
        if (userAvoids.contains(MenuModels.ALLERGEN_SEAFOOD)) reqs.add("ไม่ใส่อาหารทะเล/น้ำปลา");
        if (userAvoids.contains(MenuModels.ALLERGEN_DAIRY)) reqs.add("ไม่ใส่นม/เนย");
        if (userAvoids.contains(MenuModels.ALLERGEN_SPICY)) reqs.add("ไม่เผ็ด (ไม่ใส่พริก)");
        if (!reqs.isEmpty()) {
            sb.append(" (").append(String.join(", ", reqs)).append(")");
        }
        return sb.toString();
    }
}
