package io.github.a092devs.nexfusion.nexfusion.extension.spotify;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.a092devs.nexfusion.nexfusion.extension.shared.Logger;
import io.github.a092devs.nexfusion.nexfusion.extension.shared.Reflection;

/**
 * Removes brand ad sections from the home and browse (search) pages.
 */
@SuppressWarnings("unused")
public final class HideAdSectionsPatch {
    private static final int[] HOME_AD_FEATURE_TYPES_FALLBACK = {4, 13, 18, 19, 20, 21, 23, 28, 32, 33, 40};
    private static final int[] BROWSE_AD_SECTION_TYPES_FALLBACK = {6};

    private static final String[] HOME_AD_FIELD_NAMES = {
            "VIDEO_BRAND_AD_FIELD_NUMBER",
            "IMAGE_BRAND_AD_FIELD_NUMBER",
            "PROMOTION_V1_FIELD_NUMBER",
            "PROMOTION_V3_FIELD_NUMBER",
            "BANNER_FIELD_NUMBER",
            "BANNER_WITH_ANIMATIONS_FIELD_NUMBER",
            "FULL_BLEED_BANNER_FIELD_NUMBER",
            "PREVIEW_PROMOTION_CAROUSEL_FIELD_NUMBER",
            "CAMPAIGN_LINK_CAROUSEL_FIELD_NUMBER",
            "AUDIO_PROMO_FIELD_NUMBER",
            "VIDEO_PROMO_FIELD_NUMBER",
            "PLAY_LINK_PROMO_FIELD_NUMBER",
            "CALL_TO_ACTION_FIELD_NUMBER",
    };

    private static final String[] BROWSE_AD_FIELD_NAMES = {
            "BRAND_ADS_FIELD_NUMBER",
            "PROMOTION_V1_FIELD_NUMBER",
            "PROMOTION_V3_FIELD_NUMBER",
            "PREVIEW_PROMOTION_CAROUSEL_FIELD_NUMBER",
            "AUDIO_PROMO_FIELD_NUMBER",
            "VIDEO_PROMO_FIELD_NUMBER",
            "PLAY_LINK_PROMO_FIELD_NUMBER",
    };

    private static final Map<Class<?>, Set<Integer>> resolvedAdCases = new ConcurrentHashMap<>();

    private HideAdSectionsPatch() {
    }

    private static Set<Integer> getAdCases(Class<?> sectionClass, String[] fieldNames, int[] fallback) {
        Set<Integer> cached = resolvedAdCases.get(sectionClass);
        if (cached != null) return cached;

        Set<Integer> cases = new HashSet<>();
        for (String fieldName : fieldNames) {
            try {
                Field field = Reflection.findField(sectionClass, fieldName);
                int value = field.getInt(null);
                if (value > 0) cases.add(value);
            } catch (Throwable ignored) {
            }
        }
        if (cases.isEmpty()) {
            for (int v : fallback) cases.add(v);
        }
        resolvedAdCases.put(sectionClass, cases);
        return cases;
    }

    private static Object getOneOfFeatureType(Object section) {
        try {
            return Reflection.getField(section, "featureType_");
        } catch (ReflectiveOperationException ignored) {
        }
        // R8-obfuscated protobuf Section: the oneof payload is the java.lang.Object field (e.g. `c`).
        for (Field f : section.getClass().getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            if (f.getType() == Object.class) {
                try {
                    f.setAccessible(true);
                    return f.get(section);
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static boolean isHomeAd(Object section, Set<Integer> adCases) throws ReflectiveOperationException {
        try {
            if (adCases.contains(Reflection.getIntField(section, "featureTypeCase_"))) return true;
        } catch (NoSuchFieldException ignored) {
        }

        Object featureType = getOneOfFeatureType(section);
        if (featureType == null) return false;
        try {
            if (Reflection.getField(featureType, "adMetadata_") != null) return true;
        } catch (NoSuchFieldException ignored) {
        }
        String name = featureType.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
        return name.contains("promo") || name.contains("banner") || name.contains("upsell") ||
                name.contains("brandad") || name.contains("campaign") || name.contains("calltoaction") ||
                name.contains("embeddedad");
    }

    private static boolean isSectionList(Class<?> sectionClass) {
        try {
            Reflection.findField(sectionClass, "featureTypeCase_");
            return true;
        } catch (Throwable ignored) {
        }
        String name = sectionClass.getName();
        return name.endsWith(".Section") && (name.contains("casita") || name.contains("homeapi"));
    }

    /**
     * Injection point: return value of {@code HomeStructure.getSections()}.
     */
    public static void removeHomeSections(List<?> sections) {
        if (sections == null || sections.isEmpty()) return;
        Class<?> sectionClass = sections.get(0).getClass();
        if (!isSectionList(sectionClass)) return;

        Set<Integer> adCases = getAdCases(sectionClass, HOME_AD_FIELD_NAMES, HOME_AD_FEATURE_TYPES_FALLBACK);
        try {
            Reflection.makeProtobufListMutable(sections);
            for (Iterator<?> it = sections.iterator(); it.hasNext(); ) {
                if (isHomeAd(it.next(), adCases)) it.remove();
            }
        } catch (Throwable ex) {
            Logger.error("removeHomeSections failure", ex);
        }
    }

    public static void removeAdsFromHomeStructure(Object homeStructure) {
        if (homeStructure == null || !homeStructure.getClass().getName().endsWith(".HomeStructure")) return;
        for (Field f : homeStructure.getClass().getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            if (List.class.isAssignableFrom(f.getType())) {
                try {
                    f.setAccessible(true);
                    Object list = f.get(homeStructure);
                    if (list instanceof List<?>) {
                        removeHomeSections((List<?>) list);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static void removeAdsFromBrowseStructure(Object browseStructure) {
        if (browseStructure == null || !browseStructure.getClass().getName().endsWith(".BrowseStructure")) return;
        for (Field f : browseStructure.getClass().getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            if (List.class.isAssignableFrom(f.getType())) {
                try {
                    f.setAccessible(true);
                    Object list = f.get(browseStructure);
                    if (list instanceof List<?>) {
                        removeBrowseSections((List<?>) list);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static void removeAdsFromNpvStructure(Object npvStructure) {
        if (npvStructure == null || !npvStructure.getClass().getName().endsWith(".NpvScrollStructure")) return;
        for (Field f : npvStructure.getClass().getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            if (List.class.isAssignableFrom(f.getType())) {
                try {
                    f.setAccessible(true);
                    Object list = f.get(npvStructure);
                    if (list instanceof List<?>) {
                        HideNpvBrandAdsPatch.removeNpvBrandAdSections((List<?>) list);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /**
     * Injection point: return value of {@code BrowseStructure.getSections()}.
     */
    public static void removeBrowseSections(List<?> sections) {
        if (sections == null || sections.isEmpty()) return;
        Class<?> sectionClass = sections.get(0).getClass();
        Set<Integer> adCases = getAdCases(sectionClass, BROWSE_AD_FIELD_NAMES, BROWSE_AD_SECTION_TYPES_FALLBACK);
        try {
            Reflection.makeProtobufListMutable(sections);
            for (Iterator<?> it = sections.iterator(); it.hasNext(); ) {
                if (adCases.contains(Reflection.getIntField(it.next(), "sectionTypeCase_"))) {
                    it.remove();
                }
            }
        } catch (Throwable ex) {
            Logger.error("removeBrowseSections failure", ex);
        }
    }
}
