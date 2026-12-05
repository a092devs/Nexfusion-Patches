package io.github.a092devs.nexfusion.revanced.googlephotos.misc.features

import android.content.pm.FeatureInfo
import android.os.Build
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import java.util.Collections
import java.util.WeakHashMap

val SpoofFeaturesPatch = patch(
    name = "Spoof features",
    description = "Spoofs the device to enable Google Pixel exclusive features, including unlimited storage.",
    use = false,
) {
    val buildInfo = mapOf(
        "BRAND" to "google",
        "MANUFACTURER" to "Google",
        "DEVICE" to "marlin",
        "PRODUCT" to "marlin",
        "BOARD" to "marlin",
        "HARDWARE" to "marlin",
        "MODEL" to "Pixel XL",
        "ID" to "QP1A.191005.007.A3",
        "DISPLAY" to "QP1A.191005.007.A3",
        "TAGS" to "release-keys",
        "TYPE" to "user",
        "FINGERPRINT" to "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys"
    )

    val buildClazz = Build::class.java
    val unsafe = runCatching {
        val uClass = Class.forName("sun.misc.Unsafe")
        val f = uClass.getDeclaredField("theUnsafe").apply { isAccessible = true }
        f.get(null)
    }.getOrNull()
    val staticFieldBase = unsafe?.let {
        runCatching { it.javaClass.getMethod("staticFieldBase", java.lang.reflect.Field::class.java) }.getOrNull()
    }
    val staticFieldOffset = unsafe?.let {
        runCatching { it.javaClass.getMethod("staticFieldOffset", java.lang.reflect.Field::class.java) }.getOrNull()
    }
    val putObject = unsafe?.let {
        runCatching { it.javaClass.getMethod("putObject", Any::class.java, Long::class.javaPrimitiveType, Any::class.java) }.getOrNull()
    }

    var buildSpoofCount = 0
    for ((k, v) in buildInfo) {
        val ok = runCatching {
            XposedHelpers.setStaticObjectField(buildClazz, k, v)
            true
        }.getOrElse {
            // Android 15-17 ART boot image marks Build static final fields read-only to Field.set;
            // fall back to Unsafe.putObject on the static field base + offset.
            runCatching {
                val field = buildClazz.getDeclaredField(k).apply { isAccessible = true }
                val base = staticFieldBase!!.invoke(unsafe, field)
                val offset = staticFieldOffset!!.invoke(unsafe, field) as Long
                putObject!!.invoke(unsafe, base, offset, v)
                true
            }.onFailure { err ->
                PatcherLog.info(err) { "NexFusion Photos: failed to set Build.$k" }
            }.getOrDefault(false)
        }
        if (ok) buildSpoofCount++
    }
    PatcherLog.info { "NexFusion Photos: spoofed $buildSpoofCount/${buildInfo.size} Build fields" }

    // Also spoof SystemProperties for callers (e.g. GMS/Photos on ColorOS 17 / Android 17)
    // that query ro.product.* or ro.build.* directly instead of reading Build fields.
    runCatching {
        val spClass = XposedHelpers.findClassIfExists("android.os.SystemProperties", classLoader)
            ?: return@runCatching
        val sysProps = mapOf(
            "ro.product.brand" to "google",
            "ro.product.manufacturer" to "Google",
            "ro.product.device" to "marlin",
            "ro.product.name" to "marlin",
            "ro.product.model" to "Pixel XL",
            "ro.product.board" to "marlin",
            "ro.hardware" to "marlin",
            "ro.product.system.brand" to "google",
            "ro.product.system.manufacturer" to "Google",
            "ro.product.system.device" to "marlin",
            "ro.product.system.name" to "marlin",
            "ro.product.system.model" to "Pixel XL",
            "ro.product.vendor.brand" to "google",
            "ro.product.vendor.manufacturer" to "Google",
            "ro.product.vendor.device" to "marlin",
            "ro.product.vendor.name" to "marlin",
            "ro.product.vendor.model" to "Pixel XL",
            "ro.product.odm.brand" to "google",
            "ro.product.odm.manufacturer" to "Google",
            "ro.product.odm.device" to "marlin",
            "ro.product.odm.name" to "marlin",
            "ro.product.odm.model" to "Pixel XL",
            "ro.build.id" to "QP1A.191005.007.A3",
            "ro.build.display.id" to "QP1A.191005.007.A3",
            "ro.build.tags" to "release-keys",
            "ro.build.type" to "user",
            "ro.build.fingerprint" to "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys",
        )
        val sysPropHook = object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val key = param.args.getOrNull(0) as? String ?: return
                sysProps[key]?.let { param.result = it }
            }
        }
        XposedBridge.hookAllMethods(spClass, "get", sysPropHook)
        runCatching { XposedBridge.hookAllMethods(spClass, "native_get", sysPropHook) }
    }.onFailure { PatcherLog.info(it) { "NexFusion Photos: SystemProperties hook skipped" } }

    val featuresToEnable = setOf(
        "com.google.android.apps.photos.NEXUS_PRELOAD",
        "com.google.android.apps.photos.nexus_preload",
    )

    val featuresToDisable = setOf(
        "com.google.android.apps.photos.PIXEL_2017_PRELOAD",
        "com.google.android.apps.photos.PIXEL_2018_PRELOAD",
        "com.google.android.apps.photos.PIXEL_2019_MIDYEAR_PRELOAD",
        "com.google.android.apps.photos.PIXEL_2019_PRELOAD",
        "com.google.android.feature.PIXEL_EXPERIENCE",
        "com.google.android.feature.PIXEL_2017_EXPERIENCE",
        "com.google.android.feature.PIXEL_2018_EXPERIENCE",
        "com.google.android.feature.PIXEL_2019_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2019_EXPERIENCE",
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
        "com.google.android.feature.PIXEL_2026_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2026_EXPERIENCE",
        "com.google.android.feature.PIXEL_2027_MIDYEAR_EXPERIENCE",
        "com.google.android.feature.PIXEL_2027_EXPERIENCE",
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

    val availableFeaturesHook = object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            val orig = param.result as? Array<*> ?: return
            val filtered = orig.filterIsInstance<FeatureInfo>()
                .filter { it.name !in featuresToDisable }
                .toMutableList()
            val existingNames = filtered.mapNotNullTo(HashSet()) { it.name }
            for (featName in featuresToEnable) {
                if (featName !in existingNames) {
                    filtered.add(FeatureInfo().apply { name = featName })
                }
            }
            param.result = filtered.toTypedArray()
        }
    }

    val hookedPmClasses = Collections.newSetFromMap(WeakHashMap<Class<*>, Boolean>())
    fun hookPmClass(pmClass: Class<*>) {
        synchronized(hookedPmClasses) {
            if (!hookedPmClasses.add(pmClass)) return
        }
        runCatching { XposedBridge.hookAllMethods(pmClass, "hasSystemFeature", hook) }
            .onFailure { PatcherLog.info(it) { "NexFusion Photos: hasSystemFeature hook failed on ${pmClass.name}" } }
        runCatching { XposedBridge.hookAllMethods(pmClass, "getSystemAvailableFeatures", availableFeaturesHook) }
            .onFailure { PatcherLog.info(it) { "NexFusion Photos: getSystemAvailableFeatures hook failed on ${pmClass.name}" } }
    }

    runCatching {
        val apm = classLoader.loadClass("android.app.ApplicationPackageManager")
        hookPmClass(apm)
    }.onFailure { PatcherLog.info(it) { "NexFusion Photos: ApplicationPackageManager not found" } }

    for (oemPm in listOf(
        "android.app.OplusApplicationPackageManager",
        "android.app.OppoApplicationPackageManager",
    )) {
        runCatching {
            XposedHelpers.findClassIfExists(oemPm, classLoader)?.let { hookPmClass(it) }
        }
    }

    // On ColorOS / OxygenOS (e.g. ColorOS 17), ContextImpl.getPackageManager() may return
    // an OEM subclass of ApplicationPackageManager that overrides hasSystemFeature.
    runCatching {
        val ctxImpl = classLoader.loadClass("android.app.ContextImpl")
        XposedBridge.hookAllMethods(ctxImpl, "getPackageManager", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val pm = param.result ?: return
                hookPmClass(pm.javaClass)
            }
        })
    }.onFailure { PatcherLog.info(it) { "NexFusion Photos: ContextImpl.getPackageManager hook skipped" } }
}
