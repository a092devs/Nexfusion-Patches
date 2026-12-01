package io.github.a092devs.nexfusion.nexfusion.extension.spotify;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.a092devs.nexfusion.nexfusion.extension.shared.Logger;
import io.github.a092devs.nexfusion.nexfusion.extension.shared.Reflection;

/**
 * Removes "Premium" upsell entries from context menus (long press menus of songs, albums, ...).
 */
@SuppressWarnings("unused")
public final class HideContextMenuUpsellsPatch {
    private HideContextMenuUpsellsPatch() {
    }

    /**
     * Replaced by the bytecode patch with a read of the {@code isPremiumUpsell} field of the item view model.
     */
    private static boolean isPremiumUpsell(Object viewModel) {
        return false;
    }

    private static boolean isPremiumDestinationString(Object value) {
        if (!(value instanceof String)) return false;
        String lower = ((String) value).toLowerCase(Locale.ROOT);
        return lower.contains("premium_destination")
                || lower.contains("premium-destination")
                || lower.contains("premium_upsell")
                || lower.contains("jam_premium_upsell");
    }

    private static boolean hasPremiumDestination(Object item) {
        if (item == null) return false;
        for (Field f : item.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            try {
                f.setAccessible(true);
                Object val = f.get(item);
                if (val == null) continue;
                if (isPremiumDestinationString(val)) return true;
                Class<?> type = val.getClass();
                if (type.getName().startsWith("java.") || type.isPrimitive() || type.isEnum()) continue;
                for (Field nested : type.getDeclaredFields()) {
                    if (Modifier.isStatic(nested.getModifiers()) || nested.getType() != String.class) continue;
                    nested.setAccessible(true);
                    if (isPremiumDestinationString(nested.get(val))) return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    /**
     * Injection point: List parameter of the {@code ContextMenuViewModel} constructor.
     */
    public static List<?> filterContextMenuItems(List<?> items) {
        return filterContextMenuItems(items, null);
    }

    /**
     * @param isPremiumUpsell The {@code isPremiumUpsell} field of the item view model,
     *                        or null if {@link #isPremiumUpsell(Object)} or destination matching should be used.
     */
    public static List<?> filterContextMenuItems(List<?> items, Field isPremiumUpsell) {
        if (items == null || items.isEmpty()) return items;

        try {
            List<Object> filtered = new ArrayList<>(items.size());
            for (Object item : items) {
                Object viewModel = null;
                if (item != null && isPremiumUpsell != null) {
                    try {
                        viewModel = Reflection.call(item, "getViewModel");
                    } catch (NoSuchMethodException ignored) {
                    }
                }
                if (viewModel != null) {
                    if (isPremiumUpsell.getBoolean(viewModel)) continue;
                } else if (item != null) {
                    if (hasPremiumDestination(item) || isPremiumUpsell(item)) continue;
                }
                filtered.add(item);
            }
            return filtered;
        } catch (Throwable ex) {
            Logger.error("filterContextMenuItems failure", ex);
            return items;
        }
    }
}
