package io.github.a092devs.nexfusion.nexfusion.extension.spotify;

import java.lang.reflect.Field;

import io.github.a092devs.nexfusion.nexfusion.extension.shared.Logger;
import io.github.a092devs.nexfusion.nexfusion.extension.shared.Reflection;

/**
 * Blocks "Pendragon" popup ads (fullscreen promotions shown when opening the app).
 * <p>
 * The message requests are RxJava {@code Single}s ending with {@code onErrorReturn(fallback)}.
 * The request is replaced with a {@code Single} that directly emits the fallback,
 * so no message is fetched at all.
 */
@SuppressWarnings("unused")
public final class BlockPopupAdsPatch {
    private static final String RX_FUNCTION = "io.reactivex.rxjava3.functions.Function";
    private static final String RX_SINGLE = "io.reactivex.rxjava3.core.Single";

    private BlockPopupAdsPatch() {
    }

    /**
     * Injection point: return value of the Pendragon fetch message (list) request methods.
     */
    public static Object replaceRequest(Object single) {
        if (single == null) return null;
        String className = single.getClass().getName();
        boolean isErrorReturn = className.endsWith("SingleOnErrorReturn");
        boolean isResumeNext = className.endsWith("SingleResumeNext")
                || className.endsWith("SingleOnErrorResumeNext");
        if (!isErrorReturn && !isResumeNext) return single;

        try {
            ClassLoader classLoader = single.getClass().getClassLoader();
            Class<?> functionClass = Class.forName(RX_FUNCTION, false, classLoader);
            Field supplierField = Reflection.findFirstFieldByType(single.getClass(), functionClass);
            Object supplier = supplierField.get(single);
            Object fallback = null;
            if (supplier != null) {
                fallback = functionClass.getMethod("apply", Object.class)
                        .invoke(supplier, new RuntimeException("Blocked"));
            } else if (isErrorReturn) {
                for (Field f : single.getClass().getDeclaredFields()) {
                    if (f.getType() == Object.class) {
                        f.setAccessible(true);
                        fallback = f.get(single);
                        break;
                    }
                }
            }
            if (fallback == null) return single;

            if (isResumeNext) {
                return fallback;
            }

            Class<?> singleClass = Class.forName(RX_SINGLE, false, classLoader);
            return Reflection.findMethod(singleClass, "just", "java.lang.Object")
                    .invoke(null, fallback);
        } catch (Throwable ex) {
            Logger.error("replaceRequest failure", ex);
            return single;
        }
    }
}
