package io.github.a092devs.nexfusion.revanced.googlephotos.misc.features

import android.os.Build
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
    val unsafeTriple = runCatching {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val staticFieldBase = unsafeClass.getMethod("staticFieldBase", Field::class.java)
        val staticFieldOffset = unsafeClass.getMethod("staticFieldOffset", Field::class.java)
        val putObject = unsafeClass.getMethod("putObject", Any::class.java, Long::class.javaPrimitiveType, Any::class.java)
        Triple(unsafe, Triple(staticFieldBase, staticFieldOffset, putObject), true)
    }.getOrNull()

    for ((k, v) in buildInfo) {
        if (unsafeTriple != null) {
            runCatching {
                val (unsafe, methods, _) = unsafeTriple
                val (staticFieldBase, staticFieldOffset, putObject) = methods
                val field = buildClazz.getDeclaredField(k)
                val base = staticFieldBase.invoke(unsafe, field)
                val offset = staticFieldOffset.invoke(unsafe, field) as Long
                putObject.invoke(unsafe, base, offset, v)
            }.onFailure { XposedHelpers.setStaticObjectField(buildClazz, k, v) }
        } else {
            XposedHelpers.setStaticObjectField(buildClazz, k, v)
        }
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
