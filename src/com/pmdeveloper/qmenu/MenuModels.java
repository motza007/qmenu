package com.pmdeveloper.qmenu;

import java.util.ArrayList;
import java.util.List;

/**
 * Data models for QMenu translated dishes, calories, P/C/F macros, and allergen alerts.
 */
public final class MenuModels {
    public static final String ALLERGEN_PORK = "Pork";
    public static final String ALLERGEN_PEANUTS = "Peanuts";
    public static final String ALLERGEN_SEAFOOD = "Seafood";
    public static final String ALLERGEN_DAIRY = "Dairy";
    public static final String ALLERGEN_GLUTEN = "Gluten";
    public static final String ALLERGEN_SPICY = "Spicy";

    private MenuModels() {}

    public static class DishItem {
        public String rawName;
        public String translatedEn;
        public String translatedTh;
        public int priceThb;
        public int calories;
        public int proteinG;
        public int carbsG;
        public int fatG;
        public List<String> allergens = new ArrayList<>();

        public DishItem() {}

        public DishItem(String rawName, String translatedEn, String translatedTh,
                        int priceThb, int calories, int proteinG, int carbsG, int fatG, List<String> allergens) {
            this.rawName = rawName;
            this.translatedEn = translatedEn;
            this.translatedTh = translatedTh;
            this.priceThb = priceThb;
            this.calories = calories;
            this.proteinG = proteinG;
            this.carbsG = carbsG;
            this.fatG = fatG;
            if (allergens != null) this.allergens.addAll(allergens);
        }
    }

    public static class MenuScan {
        public String id;
        public String title;
        public String imagePath;
        public long createdAt;
        public List<DishItem> dishes = new ArrayList<>();
    }
}
