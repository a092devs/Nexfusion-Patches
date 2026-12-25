package io.github.a092devs.nexfusion.revanced.googlephotos.misc.features

import android.os.Build
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Field

val SpoofFeaturesPatch = patch(
    name = "Spoof Pixel features",
    description = "Spoofs the device as a Google Pixel XL to enable Pixel-exclusive features, including unlimited Original Quality backup.",
) {
    val buildInfo = mapOf(
        "BRAND" to "google",
        "MANUFACTURER" to "Google",
        "DEVICE" to "marlin",
        "PRODUCT" to "marlin",
        "MODEL" to "Pixel XL",
        "FINGERPRINT" to "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys",
    )

    val buildClazz = Build::class.java
    val getUnsafeInstance: (Class<*>) -> Any? = { cls ->
        runCatching { cls.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) }.getOrNull()
            ?: runCatching { cls.getDeclaredField("THE_ONE").apply { isAccessible = true }.get(null) }.getOrNull()
            ?: runCatching { cls.getMethod("getUnsafe").invoke(null) }.getOrNull()
    }
    val getFieldOffset: (Field) -> Long? = { field ->
        runCatching { (Field::class.java.getDeclaredMethod("getOffset").apply { isAccessible = true }.invoke(field) as Number).toLong() }.getOrNull()
            ?: runCatching { (Field::class.java.getDeclaredField("offset").apply { isAccessible = true }.get(field) as Number).toLong() }.getOrNull()
    }
    val unsafeSetter: ((String, String) -> Boolean)? = runCatching {
        val unsafeClass = Class.forName("jdk.internal.misc.Unsafe")
        val unsafe = getUnsafeInstance(unsafeClass) ?: error("no jdk.internal.misc.Unsafe")
        val putMethod = runCatching {
            unsafeClass.getMethod("putReference", Any::class.java, Long::class.javaPrimitiveType, Any::class.java)
        }.getOrElse {
            unsafeClass.getMethod("putObject", Any::class.java, Long::class.javaPrimitiveType, Any::class.java)
        }
        val staticBase = runCatching { unsafeClass.getMethod("staticFieldBase", Field::class.java) }.getOrNull()
        val staticOffset = runCatching { unsafeClass.getMethod("staticFieldOffset", Field::class.java) }.getOrNull()
        val setter: (String, String) -> Boolean = { k, v ->
            val field = buildClazz.getDeclaredField(k)
            val base = staticBase?.invoke(unsafe, field) ?: buildClazz
            val offset = (staticOffset?.invoke(unsafe, field) as? Number)?.toLong()
                ?: getFieldOffset(field)
                ?: error("no offset for $k")
            putMethod.invoke(unsafe, base, offset, v)
            true
        }
        setter
    }.getOrNull() ?: runCatching {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = getUnsafeInstance(unsafeClass) ?: error("no sun.misc.Unsafe")
        val putObject = unsafeClass.getMethod("putObject", Any::class.java, Long::class.javaPrimitiveType, Any::class.java)
        val staticBase = runCatching { unsafeClass.getMethod("staticFieldBase", Field::class.java) }.getOrNull()
        val staticOffset = runCatching { unsafeClass.getMethod("staticFieldOffset", Field::class.java) }.getOrNull()
        val setter: (String, String) -> Boolean = { k, v ->
            val field = buildClazz.getDeclaredField(k)
            val base = staticBase?.invoke(unsafe, field) ?: buildClazz
            val offset = (staticOffset?.invoke(unsafe, field) as? Number)?.toLong()
                ?: getFieldOffset(field)
                ?: error("no offset for $k")
            putObject.invoke(unsafe, base, offset, v)
            true
        }
        setter
    }.getOrNull()

    val results = mutableListOf<String>()
    for ((k, v) in buildInfo) {
        var setOk = false
        if (unsafeSetter != null) {
            runCatching {
                setOk = unsafeSetter(k, v)
            }.onFailure {
                PatcherLog.info { "Photos SpoofFeatures: unsafeSetter failed for Build.$k: ${it.message}" }
            }
        }
        if (!setOk) {
            runCatching {
                val field = buildClazz.getDeclaredField(k)
                field.isAccessible = true
                // Android ART stores ArtField modifiers in 'accessFlags'; clear FINAL (0x0010) before Field.set
                runCatching {
                    val af = Field::class.java.getDeclaredField("accessFlags").apply { isAccessible = true }
                    af.setInt(field, af.getInt(field) and java.lang.reflect.Modifier.FINAL.inv())
                }
                field.set(null, v)
                setOk = true
            }.onFailure {
                runCatching {
                    XposedHelpers.setStaticObjectField(buildClazz, k, v)
                    setOk = true
                }.onFailure { ex2 ->
                    PatcherLog.info { "Photos SpoofFeatures: fallback set failed for Build.$k: ${ex2.message}" }
                }
            }
        }
        val actual = runCatching { buildClazz.getDeclaredField(k).get(null) as? String }.getOrNull()
        results += "$k=${if (actual == v) "OK" else "FAIL(actual=$actual)"}"
    }
    PatcherLog.info { "Photos SpoofFeatures: unsafe=${unsafeSetter != null} ${results.joinToString(", ")}" }

    val sysPropInfo = mapOf(
        "ro.product.brand" to "google",
        "ro.product.manufacturer" to "Google",
        "ro.product.device" to "marlin",
        "ro.product.name" to "marlin",
        "ro.product.model" to "Pixel XL",
        "ro.build.fingerprint" to "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys",
    )
    runCatching {
        val sysPropCls = Class.forName("android.os.SystemProperties")
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(
            sysPropCls,
            "get",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val key = param.args.getOrNull(0) as? String ?: return
                    sysPropInfo[key]?.let { param.result = it }
                }
            },
        )
    }

    val featuresToEnable = setOf(
        "com.google.android.apps.photos.NEXUS_PRELOAD",
        "com.google.android.apps.photos.nexus_preload",
    )

    val featuresToDisable = setOf(
        "com.google.android.apps.photos.PIXEL_2017_PRELOAD",
        "com.google.android.apps.photos.PIXEL_2018_PRELOAD",
        "com.google.android.apps.photos.PIXEL_2019_MIDYEAR_PRELOAD",
        "com.google.android.apps.photos.PIXEL_2019_PRELOAD",
        "com.google.android.feature.PIXEL_2020_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2020_EXPERIENCE",
        "com.google.android.feature.PIXEL_2021_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2021_EXPERIENCE",
        "com.google.android.feature.PIXEL_2022_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2022_EXPERIENCE",
        "com.google.android.feature.PIXEL_2023_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2023_EXPERIENCE",
        "com.google.android.feature.PIXEL_2024_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2024_EXPERIENCE",
        "com.google.android.feature.PIXEL_2025_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2025_EXPERIENCE",
        "com.google.android.feature.PIXEL_2026_EXPERIENCE",
    )

    val hook = object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            val feature = param.args[0] as? String ?: return
            param.result = when (feature) {
                in featuresToEnable -> true
                in featuresToDisable -> false
                else -> return
            }
        }
    }

    DexMethod("Landroid/app/ApplicationPackageManager;->hasSystemFeature(Ljava/lang/String;)Z")
        .hookMethod(hook)
    DexMethod("Landroid/app/ApplicationPackageManager;->hasSystemFeature(Ljava/lang/String;I)Z")
        .hookMethod(hook)
}
