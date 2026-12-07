package com.pmdeveloper.qmenu;

import android.content.Context;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 1-tap EN/TH localization dictionary for QMenu Offline Menu Translator, Calories & Allergens.
 */
public final class AppLang {
    private static final String PREFS = "qmenu_lang_prefs";
    private static final String KEY_LANG = "app_lang";
    public static final String EN = "en";
    public static final String TH = "th";

    private static volatile String cachedLang = null;
    private static final Map<String, String> EN_TO_TH;

    static {
        Map<String, String> m = new HashMap<>();
        m.put("Free %d/5 today", "ฟรีวันนี้ %d/5");
        m.put("Pro Active", "Pro พร้อมใช้งาน");
        m.put("Menus", "เมนูล่าสุด");
        m.put("Scan Menu", "สแกนเมนู");
        m.put("Allergens", "ภูมิแพ้ของฉัน");

        m.put("ALLERGEN SHIELD", "เกราะคัดกรองสารแพ้");
        m.put("Avoid Pork", "ไม่ทานหมู");
        m.put("No Peanuts", "แพ้ถั่ว");
        m.put("No Seafood", "แพ้อาหารทะเล");
        m.put("No Dairy", "แพ้นม/เนย");
        m.put("No Gluten", "เลี่ยงกลูเตน");
        m.put("No Spicy", "ไม่ทานเผ็ด");

        m.put("Pork", "หมู");
        m.put("Peanuts", "ถั่ว");
        m.put("Seafood", "อาหารทะเล");
        m.put("Dairy", "นม/ครีม");
        m.put("Gluten", "กลูเตน");
        m.put("Spicy", "เผ็ด");

        m.put("Safe", "ปลอดภัย");
        m.put("Caution", "ควรระวัง");
        m.put("Avoid", "ควรเลี่ยง");

        m.put("Translating dishes & checking allergens...", "กำลังแปลเมนู ประเมินแคลอรี และเช็กสารแพ้ด้วย AI...");
        m.put("No scanned menus yet — tap + Scan Menu below", "ยังไม่มีเมนูที่สแกน — แตะ + สแกนเมนู ด้านล่างได้เลย");
        m.put("Tap any allergen below to highlight risky dishes automatically across every menu scan.", "แตะเลือกสารก่อภูมิแพ้หรือข้อห้ามด้านล่าง ระบบจะแจ้งเตือนเมนูเสี่ยงให้ทันทีทุกครั้งที่สแกน");
        m.put("%d kcal · P %dg / C %dg / F %dg", "%d kcal · โปรตีน %dg / คาร์บ %dg / ไขมัน %dg");
        m.put("%d dishes decoded · %d flagged", "ถอดเมนู %d จาน · เตือน %d จาน");

        m.put("Scan Restaurant Menu", "สแกนเมนูร้านอาหาร");
        m.put("Take Menu Photo", "ถ่ายรูปเมนูอาหาร");
        m.put("Select Menu Photo", "เลือกรูปเมนูในเครื่อง");
        m.put("Type Dish Name to Check", "พิมพ์ชื่ออาหารเพื่อเช็กเอง");

        m.put("Review Menu Analysis", "ผลการวิเคราะห์เมนูอาหาร");
        m.put("Enter dish names (1 per line)", "พิมพ์ชื่อเมนูอาหาร (บรรทัดละ 1 เมนู)");
        m.put("Analyze Dishes", "วิเคราะห์เมนูเลย");
        m.put("Show Thai Order Card", "แสดงการ์ดสั่งอาหาร (ภาษาไทย)");
        m.put("Copy Order Text", "คัดลอกข้อความสั่งอาหาร");
        m.put("Share Breakdown PNG", "แชร์ภาพสรุปแคลอรี (PNG)");
        m.put("Order copied", "คัดลอกคำสั่งอาหารแล้ว");
        m.put("Save Menu", "บันทึกเมนูนี้");
        m.put("Menu saved", "บันทึกเมนูเรียบร้อยแล้ว");
        m.put("Delete", "ลบ");
        m.put("Close", "ปิด");
        m.put("Cancel", "ยกเลิก");

        m.put("More & Settings", "เมนูเพิ่มเติม & ตั้งค่า");
        m.put("Switch to Dark Roast", "สลับเป็นธีม Dark Roast");
        m.put("Switch to Peach Cream Glass", "สลับเป็นธีม Peach Cream Glass");
        m.put("Language: English -> ไทย", "Language: English -> ไทย");
        m.put("ภาษา: ไทย -> English", "ภาษา: ไทย -> English");
        m.put("Unlock QMenu Pro (%s Lifetime)", "ปลดล็อก QMenu Pro (%s ตลอดชีพ)");
        m.put("QMenu Pro Active (Unlimited)", "QMenu Pro ใช้งานอยู่ (ไม่จำกัด)");
        m.put("Restore Purchase", "กู้คืนสิทธิ์การซื้อ (Restore Purchase)");
        m.put("Offline Menu AI Engine", "ระบบ AI แปลเมนูออฟไลน์");
        m.put("Thai/EN Menu AI Ready 100%", "AI แปลเมนูไทย/อังกฤษ พร้อมใช้งาน 100%");
        m.put("Preparing offline Thai/EN menu AI...", "กำลังเตรียมระบบ AI อ่านเมนูอาหาร...");
        m.put("Failed to load AI model: %s", "โหลดโมเดล AI ไม่สำเร็จ: %s");
        m.put("Menu photos & allergen profiles stay 100% on your phone. Zero cloud uploads.", "รูปเมนูและข้อมูลแพ้อาหารทั้งหมดเก็บในเครื่อง 100% ไม่ส่งขึ้นคลาวด์");

        m.put("Unlock QMenu Pro (%s · One-Time)", "ปลดล็อก QMenu Pro (%s · จ่ายครั้งเดียว)");
        m.put("Dine anywhere offline — unlimited Thai/EN menu translations, allergen flags, calorie macros & order cards.", "ทานข้าวนอกบ้านมั่นใจไร้กังวล — สแกนเมนูไม่จำกัด เช็กสารก่อภูมิแพ้ คำนวณแคลอรี และการ์ดสั่งอาหารออฟไลน์");
        m.put("Unlimited Thai & English menu OCR translations", "สแกนแปลเมนูไทย/อังกฤษแบบออฟไลน์ได้ไม่จำกัด");
        m.put("Instant Halal, Peanut, Seafood, Dairy & Gluten warnings", "แจ้งเตือนส่วนผสมต้องห้ามและสารก่อภูมิแพ้อัตโนมัติ");
        m.put("Ad-free forever & works anywhere offline", "ไร้โฆษณาถาวร ใช้งานได้ทุกที่แม้ออฟไลน์");
        m.put("Buy Lifetime Pro (%s)", "ซื้อสิทธิ์ Pro ตลอดชีพ (%s)");

        m.put("Checking Play Store...", "กำลังตรวจสอบ Play Store...");
        m.put("Play Store unavailable offline — check connection to buy or restore", "ไม่สามารถเชื่อมต่อ Play Store ได้ — กรุณาเช็กอินเทอร์เน็ตเพื่อซื้อหรือกู้คืนสิทธิ์");
        m.put("Pro license restored!", "กู้คืนสิทธิ์ Pro เรียบร้อยแล้ว!");
        m.put("Pro unlocked!", "ปลดล็อกสิทธิ์ Pro เรียบร้อยแล้ว!");
        m.put("Watch Ad for +2 Free Credits", "ดูโฆษณาสั้น รับเพิ่ม +2 ครั้งฟรี");
        m.put("Earned +2 free credits!", "รับสิทธิ์เพิ่มฟรี +2 ครั้งแล้ว!");
        m.put("Ad loading... please try again in a moment", "กำลังโหลดโฆษณา กรุณาลองอีกครั้งสักครู่");
        m.put("No previous purchase found for this Google account", "ไม่พบประวัติการสั่งซื้อในบัญชี Google นี้");
        m.put("Camera permission is required to scan menus", "ต้องอนุญาตใช้กล้องเพื่อถ่ายรูปเมนูอาหาร");
        m.put("Daily free limit (5/5) reached — Unlock Pro for unlimited scans", "ใช้สิทธิ์สแกนฟรีครบ 5 ครั้งวันนี้แล้ว — ปลดล็อก Pro เพื่อสแกนไม่จำกัด");
        m.put("Export failed: %s", "ส่งออกไม่สำเร็จ: %s");
        EN_TO_TH = Collections.unmodifiableMap(m);
    }

    private AppLang() {}

    public static String get(Context ctx) {
        if (cachedLang != null) return cachedLang;
        if (ctx != null) {
            String saved = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANG, null);
            if (EN.equals(saved) || TH.equals(saved)) {
                cachedLang = saved;
                return cachedLang;
            }
        }
        String sys = Locale.getDefault().getLanguage();
        cachedLang = "th".equalsIgnoreCase(sys) ? TH : EN;
        return cachedLang;
    }

    public static boolean isThai(Context ctx) { return TH.equals(get(ctx)); }

    public static void toggle(Context ctx) {
        String next = isThai(ctx) ? EN : TH;
        cachedLang = next;
        if (ctx != null) {
            ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_LANG, next).apply();
        }
    }

    public static String t(Context ctx, String en) {
        if (en == null) return "";
        if (!isThai(ctx)) return en;
        String mapped = EN_TO_TH.get(en);
        return mapped != null ? mapped : en;
    }

    public static String tf(Context ctx, String enFmt, Object... args) {
        return String.format(isThai(ctx) ? Locale.forLanguageTag("th-TH") : Locale.US, t(ctx, enFmt), args);
    }
}
