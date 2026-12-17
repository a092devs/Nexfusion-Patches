package io.github.a092devs.nexfusion.nexfusion.maps

// Ported from k4z3x0r/kazexor-patches (https://github.com/k4z3x0r/kazexor-patches, GPL-3.0-or-later).

import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.URLUtil
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch

val MapsHideAds = patch(
    name = "Hide ads",
    description = "Hides promoted map pins, sponsored search result rows, navigation ad labels, and ad impression beacons in Google Maps.",
    use = false,
) {
    // 1. Suppress ad impression beacons and telemetry pings
    runCatching {
        XposedBridge.hookAllMethods(
            URLUtil::class.java,
            "isNetworkUrl",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val url = param.args.firstOrNull() as? String ?: return
                    if (url.contains("/adview") ||
                        url.contains("google.com/adview") ||
                        url.contains("adview?avs=") ||
                        url.contains("pagead") ||
                        url.contains("googleads") ||
                        url.contains("&ved=")
                    ) {
                        param.result = false
                    }
                }
            }
        )
    }

    // 2. Filter sponsored oneof case (c == 5) from search rows and result lists
    runCatching {
        val adapterClass = runCatching { classLoader.loadClass("androidx.recyclerview.widget.RecyclerView\$Adapter") }.getOrNull()
        if (adapterClass != null) {
            XposedBridge.hookAllMethods(
                adapterClass,
                "onBindViewHolder",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val holder = param.args.firstOrNull() ?: return
                        val itemView = runCatching {
                            XposedHelpers.getObjectField(holder, "itemView") as? View
                        }.getOrNull() ?: return

                        itemView.scanAndCollapseAdView()
                    }
                }
            )
        }
    }

    // 3. Navigation ad label controller and promoted pin drawers
    runCatching {
        val navAdControllers = listOf(
            "com.google.android.apps.gmm.navigation.ui.NavigationAdsLabelController",
            "NavigationAdsLabelController",
        )
        for (controllerName in navAdControllers) {
            val clazz = runCatching { classLoader.loadClass(controllerName) }.getOrNull() ?: continue
            clazz.declaredMethods.forEach { method ->
                if (method.name.contains("onNavigationUiStateChanged", ignoreCase = true) ||
                    method.name.contains("draw", ignoreCase = true)
                ) {
                    XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING)
                }
            }
        }
    }

    // 4. Suppress sponsored placemark objects and ad view impression pings
    runCatching {
        val metricClass = runCatching {
            classLoader.loadClass("com.google.android.apps.gmm.util.clearcut.metrics.Metrics\$IntegerMetric")
        }.getOrNull()

        if (metricClass != null) {
            val pingSenders = listOf(
                "com.google.android.apps.gmm.shared.ad.AdViewImpressionSender",
                "com.google.android.apps.gmm.search.ads.SearchAdPingSender",
            )
            for (senderName in pingSenders) {
                val clazz = runCatching { classLoader.loadClass(senderName) }.getOrNull() ?: continue
                clazz.declaredMethods.forEach { method ->
                    XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING)
                }
            }
        }
    }

    // 5. Promoted pin request cancellation
    runCatching {
        val pinRequestClasses = listOf(
            "com.google.android.apps.gmm.shared.ad.PromotedPinAdsRequest",
            "com.google.android.apps.gmm.search.ads.PromotedPinAdsRequest",
        )
        for (className in pinRequestClasses) {
            val clazz = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            clazz.declaredMethods.forEach { method ->
                if (method.returnType == java.lang.Void.TYPE) {
                    XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING)
                }
            }
        }
    }
}

val MapsHighRefreshRate = patch(
    name = "High refresh rate",
    description = "Removes Google Maps' 60 Hz window cap and unlocks 90 Hz / 120 Hz display refresh rate and map rendering.",
    use = false,
) {
    // 1. Remove 60.0 Hz preferredRefreshRate cap on Window.setAttributes
    runCatching {
        XposedBridge.hookAllMethods(
            Window::class.java,
            "setAttributes",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val lp = param.args.firstOrNull() as? WindowManager.LayoutParams ?: return
                    if (lp.preferredRefreshRate == 60.0f) {
                        lp.preferredRefreshRate = 0.0f
                    }
                }
            }
        )
    }

    // 2. Reset preferredRefreshRate on Activity lifecycle callbacks
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onStart",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    val window = activity.window ?: return
                    val lp = window.attributes
                    if (lp != null && lp.preferredRefreshRate == 60.0f) {
                        lp.preferredRefreshRate = 0.0f
                        window.attributes = lp
                    }
                }
            }
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    val window = activity.window ?: return
                    val lp = window.attributes
                    if (lp != null && lp.preferredRefreshRate == 60.0f) {
                        lp.preferredRefreshRate = 0.0f
                        window.attributes = lp
                    }
                }
            }
        )
    }

    // 3. Unlock frame rate controller adaptive limits
    runCatching {
        val frameControllerClasses = listOf(
            "com.google.android.apps.gmm.mapcore.FrameRateController",
            "com.google.android.apps.gmm.mapcore.MapFrameLimiter",
        )
        for (className in frameControllerClasses) {
            val clazz = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            clazz.declaredMethods.forEach { method ->
                if (method.name.contains("setTargetFrameRate", ignoreCase = true) ||
                    method.name.contains("setMinAdaptiveFrameRate", ignoreCase = true)
                ) {
                    XposedBridge.hookMethod(
                        method,
                        object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                val fps = param.args.firstOrNull() as? Long
                                if (fps != null && (fps == 0L || fps == 30L || fps == 60L)) {
                                    param.args[0] = 120L
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

val MapsEnableSpeedometer = patch(
    name = "Enable speedometer & speed limits",
    description = "Forces the real-time driving speedometer and speed limit indicators to be permanently enabled and visible regardless of country or regional restrictions.",
    use = false,
) {
    val speedometerKeys = setOf(
        "speedometer_enabled",
        "speed_limits_enabled",
        "speed_limits_ever_shown",
        "show_speedometer",
        "driving_mode_speedometer",
        "isSpeedometerEligible",
        "speedometerSettingEnabled",
        "speedLimitSettingEnabled",
        "allowShowSpeedLimitAndWatermark",
        "displayConfig.isSpeedometerClickable",
        "displayConfig.isSpeedometerMphLabelEnabled",
    )

    runCatching {
        val spImplClass = runCatching { Class.forName("android.app.SharedPreferencesImpl") }.getOrNull()
        if (spImplClass != null) {
            XposedBridge.hookAllMethods(
                spImplClass,
                "getBoolean",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val key = param.args.firstOrNull() as? String ?: return
                        if (key in speedometerKeys) {
                            param.result = true
                        }
                    }
                }
            )
        }
    }
}

val MapsKeepScreenOn = patch(
    name = "Keep screen awake",
    description = "Prevents the screen from dimming or turning off during active navigation and map exploration.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onStart",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    activity.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    activity.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            Window::class.java,
            "clearFlags",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val flags = param.args.firstOrNull() as? Int ?: return
                    if ((flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0) {
                        param.args[0] = flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
                    }
                }
            }
        )
    }
}

val MapsAlwaysShowCompass = patch(
    name = "Always show compass",
    description = "Keeps the compass needle and bearing indicator permanently visible on the map instead of automatically hiding when facing North.",
    use = false,
) {
    runCatching {
        val compassButtonClasses = listOf(
            "com.google.android.libraries.geo.mapcore.internal.ui.CompassButtonView",
            "com.google.android.apps.gmm.mapcore.CompassButtonView",
        )
        for (className in compassButtonClasses) {
            val clazz = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            XposedBridge.hookAllMethods(
                clazz,
                "setVisibility",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = View.VISIBLE
                    }
                }
            )
            XposedBridge.hookAllMethods(
                clazz,
                "setAlpha",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val alpha = (param.args.firstOrNull() as? Number)?.toFloat() ?: 1.0f
                        if (alpha < 0.2f) {
                            param.args[0] = 1.0f
                        }
                    }
                }
            )
        }
    }

    runCatching {
        XposedBridge.hookAllMethods(
            View::class.java,
            "setVisibility",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    val desc = view.contentDescription?.toString().orEmpty()
                    val tag = view.tag?.toString().orEmpty()
                    if (tag.contains("compass", ignoreCase = true) ||
                        desc.contains("compass", ignoreCase = true)
                    ) {
                        param.args[0] = View.VISIBLE
                    }
                }
            }
        )
    }
}

val MapsZoomButtons = patch(
    name = "Force zoom buttons",
    description = "Forces dedicated zoom in and zoom out (+/-) buttons to always appear on map screens for easier one-handed navigation.",
    use = false,
) {
    runCatching {
        val spImplClass = runCatching { Class.forName("android.app.SharedPreferencesImpl") }.getOrNull()
        if (spImplClass != null) {
            XposedBridge.hookAllMethods(
                spImplClass,
                "getBoolean",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val key = param.args.firstOrNull() as? String ?: return
                        if (key.contains("zoom_button", ignoreCase = true) ||
                            key == "allowZoomButtonsEnabled"
                        ) {
                            param.result = true
                        }
                    }
                }
            )
        }
    }
}

val MapsDisablePrompts = patch(
    name = "Suppress calibration prompts",
    description = "Suppresses repetitive compass figure-8 calibration popups and location accuracy alert dialogs.",
    use = false,
) {
    runCatching {
        val spImplClass = runCatching { Class.forName("android.app.SharedPreferencesImpl") }.getOrNull()
        if (spImplClass != null) {
            XposedBridge.hookAllMethods(
                spImplClass,
                "getInt",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val key = param.args.firstOrNull() as? String ?: return
                        if (key == "calibrate_compass_figure_eight_dialog_shown_count" ||
                            key == "calibrate_compass_ar_camera_dialog_shown_count"
                        ) {
                            param.result = 999
                        }
                    }
                }
            )
            XposedBridge.hookAllMethods(
                spImplClass,
                "getBoolean",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val key = param.args.firstOrNull() as? String ?: return
                        if (key == "calibrate_compass_dialog" ||
                            key == "calibrate_compass_dialog_ar_camera"
                        ) {
                            param.result = false
                        }
                    }
                }
            )
        }
    }
}

val MapsDisableTelemetry = patch(
    name = "Disable telemetry",
    description = "Disables Clearcut logging, Firebase analytics, Play services compliance check-ins, and performance monitoring in Google Maps.",
    use = false,
) {
    // 1. Clearcut Logger
    runCatching {
        val clearcutClass = runCatching { classLoader.loadClass("com.google.android.gms.clearcut.ClearcutLogger") }.getOrNull()
        if (clearcutClass != null) {
            clearcutClass.declaredMethods.forEach { method ->
                if (method.name == "log" || method.name == "logAsync") {
                    XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING)
                }
            }
        }
    }

    // 2. Firebase Analytics
    runCatching {
        val firebaseClass = runCatching { classLoader.loadClass("com.google.firebase.analytics.FirebaseAnalytics") }.getOrNull()
        if (firebaseClass != null) {
            XposedBridge.hookAllMethods(
                firebaseClass,
                "setAnalyticsCollectionEnabled",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = false
                    }
                }
            )
            XposedBridge.hookAllMethods(
                firebaseClass,
                "logEvent",
                XC_MethodReplacement.returnConstant(null)
            )
        }
    }

    // 3. Primes Performance Monitoring
    runCatching {
        val lifeboatClass = runCatching {
            classLoader.loadClass("com.google.android.libraries.performance.primes.transmitter.LifeboatReceiver")
        }.getOrNull()
        if (lifeboatClass != null) {
            XposedBridge.hookAllMethods(lifeboatClass, "onReceive", XC_MethodReplacement.DO_NOTHING)
        }
    }
}

val MapsHideClutter = patch(
    name = "Hide clutter & AI summaries",
    description = "Hides Gemini AI summaries, Ask Maps navigation entrypoints, promotional sign-in prompts, and place sheet clutter.",
    use = false,
) {
    // 1. Disable Ask Maps in navigation
    runCatching {
        val askMapsClasses = listOf(
            "com.google.android.apps.gmm.features.askmaps.AskMapsNavigationFeatureAvailabilityImpl",
            "AskMapsNavigationFeatureAvailabilityImpl",
        )
        for (className in askMapsClasses) {
            val clazz = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            clazz.declaredMethods.filter { it.name.contains("isAskMapsInNavigationEnabled") }.forEach { method ->
                XposedBridge.hookMethod(method, XC_MethodReplacement.returnConstant(false))
            }
        }
    }

    // 2. Collapse promotional cards and AI review summaries on attach
    runCatching {
        val viewGroupClass = ViewGroup::class.java
        XposedBridge.hookAllMethods(
            viewGroupClass,
            "addView",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val child = param.args.firstOrNull() as? View ?: return
                    child.scanAndCollapseClutterView()
                }
            }
        )
    }
}

val MapsBlackTheme = patch(
    name = "AMOLED black theme",
    description = "Applies pure AMOLED black backgrounds to Google Maps dark mode interface elements.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onPostCreate",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    val isDark = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                    if (isDark) {
                        activity.window?.setBackgroundDrawable(ColorDrawable(Color.BLACK))
                        activity.window?.decorView?.setBackgroundColor(Color.BLACK)
                    }
                }
            }
        )
    }
}

val MapsCleanShareLinks = patch(
    name = "Clean share links",
    description = "Strips g_st, g_ep, entry, coh, utm_*, fbclid, and other tracking parameters from shared Google Maps links.",
    use = false,
) {
    val trackingParams = setOf(
        "g_st", "entry", "coh", "g_ep", "utm_source", "utm_medium",
        "utm_campaign", "utm_term", "utm_content", "fbclid", "gclid",
        "srsltid", "ved", "ei",
    )
    val urlRegex = Regex("https?://[^\\s<>\"']+")
    fun stripMapsTracking(text: String): String {
        if (!text.contains("http")) return text
        return urlRegex.replace(text) { match ->
            val raw = match.value
            val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return@replace raw
            val host = uri.host?.lowercase().orEmpty()
            if (!host.contains("google.") && !host.contains("goo.gl") && !host.contains("g.co")) {
                return@replace raw
            }
            val names = runCatching { uri.queryParameterNames }.getOrNull() ?: return@replace raw
            if (names.none { it in trackingParams }) return@replace raw
            val builder = uri.buildUpon().clearQuery()
            for (name in names) {
                if (name in trackingParams) continue
                for (value in uri.getQueryParameters(name)) {
                    builder.appendQueryParameter(name, value)
                }
            }
            builder.build().toString()
        }
    }

    runCatching {
        XposedBridge.hookAllMethods(
            Intent::class.java,
            "putExtra",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size < 2) return
                    if (param.args[0] != Intent.EXTRA_TEXT) return
                    val value = param.args[1] ?: return
                    if (value is String) {
                        val cleaned = stripMapsTracking(value)
                        if (cleaned != value) param.args[1] = cleaned
                    } else if (value is CharSequence) {
                        val raw = value.toString()
                        val cleaned = stripMapsTracking(raw)
                        if (cleaned != raw) param.args[1] = cleaned
                    }
                }
            }
        )
    }
}

val MapsMuteHaptics = patch(
    name = "Mute map touch haptics",
    description = "Disables haptic vibration feedback on map touches, pin drops, and navigation controls.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            View::class.java,
            "performHapticFeedback",
            object : XC_MethodReplacement() {
                override fun replaceHookedMethod(param: MethodHookParam): Any = false
            }
        )
    }
}

val MapsDisablePip = patch(
    name = "Disable Picture-in-Picture",
    description = "Prevents Google Maps from automatically entering Picture-in-Picture mode during navigation.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "enterPictureInPictureMode",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        param.args.firstOrNull() is PictureInPictureParams
                    ) {
                        false
                    } else {
                        null
                    }
                }
            }
        )
    }
}

val MapsRecentsPrivacyShield = patch(
    name = "Hide Maps in Recents",
    description = "Applies FLAG_SECURE to Google Maps windows to hide map content and addresses in the Recents switcher.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    runCatching {
                        activity.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        )
    }
}

val MapsBlockUpdatePrompts = patch(
    name = "Block update prompts",
    description = "Suppresses Play Core in-app update checks and update nag prompts in Google Maps.",
    use = false,
) {
    for (clsName in listOf(
        "com.google.android.play.core.appupdate.AppUpdateManagerFactory",
        "com.google.android.play.core.appupdate.zzg",
        "com.google.android.play.core.appupdate.zzh",
    )) {
        val cls = runCatching { classLoader.loadClass(clsName) }.getOrNull() ?: continue
        for (m in cls.declaredMethods) {
            if (m.name == "getAppUpdateInfo" || m.name == "startUpdateFlowForResult" || m.name == "startUpdateFlow") {
                runCatching {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING)
                }
            }
        }
    }
}

val MapsSpoofPlayInstaller = patch(
    name = "Spoof Play Store installer",
    description = "Spoofs the app installer package to Google Play Store (com.android.vending).",
    use = false,
) {
    runCatching {
        val apmClass = classLoader.loadClass("android.app.ApplicationPackageManager")
        XposedBridge.hookAllMethods(
            apmClass,
            "getInstallerPackageName",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val pkg = param.args.firstOrNull() as? String ?: return
                    if (pkg == "com.google.android.apps.maps") {
                        param.result = "com.android.vending"
                    }
                }
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            XposedBridge.hookAllMethods(
                apmClass,
                "getInstallSourceInfo",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val pkg = param.args.firstOrNull() as? String ?: return
                        if (pkg != "com.google.android.apps.maps") return
                        val orig = param.result ?: return
                        runCatching {
                            XposedHelpers.setObjectField(orig, "mInstallingPackageName", "com.android.vending")
                            XposedHelpers.setObjectField(orig, "mInitiatingPackageName", "com.android.vending")
                        }
                    }
                }
            )
        }
    }
}

val MapsDoubleBackToExit = patch(
    name = "Double-back to exit",
    description = "Requires pressing Back twice within two seconds on the main Maps screen to prevent accidental exits.",
    use = false,
) {
    var lastBackPressMs = 0L
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onBackPressed",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    if (!activity.isTaskRoot) return
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastBackPressMs > 2000L) {
                        lastBackPressMs = now
                        Toast.makeText(activity, "Press back again to exit", Toast.LENGTH_SHORT).show()
                        param.result = null
                    }
                }
            }
        )
    }
}

val MapsImmersiveMode = patch(
    name = "Immersive fullscreen mode",
    description = "Hides system status and navigation bars in Google Maps for a larger map viewport.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onWindowFocusChanged",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val hasFocus = param.args.firstOrNull() as? Boolean ?: false
                    if (!hasFocus) return
                    val activity = param.thisObject as? Activity ?: return
                    val window = activity.window ?: return
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        window.insetsController?.let { controller ->
                            controller.hide(WindowInsets.Type.systemBars())
                            controller.systemBarsBehavior =
                                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        window.decorView.systemUiVisibility = (
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                or View.SYSTEM_UI_FLAG_FULLSCREEN
                                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            )
                    }
                }
            }
        )
    }
}

val MapsNightVisionTint = patch(
    name = "Night-vision tint",
    description = "Applies a subtle warm amber night-driving overlay to reduce glare in low-light conditions.",
    use = false,
) {
    val overlayTag = "nexfusion_maps_night_vision_overlay"
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    val decor = activity.window?.decorView as? ViewGroup ?: return
                    if (decor.findViewWithTag<View>(overlayTag) != null) return
                    val overlay = View(activity).apply {
                        tag = overlayTag
                        setBackgroundColor(Color.argb(36, 255, 140, 0))
                        isClickable = false
                        isFocusable = false
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                    decor.addView(
                        overlay,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                        )
                    )
                }
            }
        )
    }
}

val MapsSuppressLiveUpdateNotification = patch(
    name = "Suppress Live Update notifications",
    description = "Filters out promotional Live Update ongoing notifications while preserving active turn-by-turn navigation notifications.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            NotificationManager::class.java,
            "notify",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val notification = param.args.firstOrNull { it is Notification } as? Notification ?: return
                    val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        notification.channelId.orEmpty()
                    } else {
                        ""
                    }
                    if (channelId.contains("navigation", ignoreCase = true) ||
                        channelId.contains("turn_by_turn", ignoreCase = true)
                    ) {
                        return
                    }
                    val extras = notification.extras ?: return
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                    if (title.contains("Live Update", ignoreCase = true) ||
                        text.contains("Live Update", ignoreCase = true) ||
                        channelId.contains("live_update", ignoreCase = true)
                    ) {
                        param.result = null
                    }
                }
            }
        )
    }
}

val MapsNavigationAudioChannel = patch(
    name = "Navigation audio media routing",
    description = "Routes Google Maps navigation voice guidance through the media audio stream instead of the navigation guidance stream.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            AudioAttributes.Builder::class.java,
            "setUsage",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val usage = param.args.firstOrNull() as? Int ?: return
                    if (usage == AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE) {
                        param.args[0] = AudioAttributes.USAGE_MEDIA
                    }
                }
            }
        )
    }
}

val GoogleMapsPatches = arrayOf(
    MapsHideAds,
    MapsHighRefreshRate,
    MapsEnableSpeedometer,
    MapsKeepScreenOn,
    MapsAlwaysShowCompass,
    MapsZoomButtons,
    MapsDisablePrompts,
    MapsDisableTelemetry,
    MapsHideClutter,
    MapsBlackTheme,
    MapsCleanShareLinks,
    MapsMuteHaptics,
    MapsDisablePip,
    MapsRecentsPrivacyShield,
    MapsBlockUpdatePrompts,
    MapsSpoofPlayInstaller,
    MapsDoubleBackToExit,
    MapsImmersiveMode,
    MapsNightVisionTint,
    MapsSuppressLiveUpdateNotification,
    MapsNavigationAudioChannel,
)

private fun View.scanAndCollapseAdView() {
    val desc = contentDescription?.toString().orEmpty()
    val tag = tag?.toString().orEmpty()
    if (desc.contains("Sponsored", ignoreCase = true) ||
        desc.contains("Ad ", ignoreCase = true) ||
        desc.startsWith("Ad") ||
        tag.contains("sponsored", ignoreCase = true) ||
        tag.contains("ad_view", ignoreCase = true)
    ) {
        collapse()
        return
    }

    if (this is ViewGroup) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child is TextView) {
                val text = child.text?.toString().orEmpty()
                if (text.equals("Ad", ignoreCase = true) ||
                    text.equals("Sponsored", ignoreCase = true) ||
                    text.startsWith("Sponsored ·", ignoreCase = true)
                ) {
                    collapse()
                    return
                }
            }
        }
    }
}

private fun View.scanAndCollapseClutterView() {
    val desc = contentDescription?.toString().orEmpty()
    val tag = tag?.toString().orEmpty()
    if (desc.contains("Know before you go", ignoreCase = true) ||
        desc.contains("Summarized with Gemini", ignoreCase = true) ||
        tag.contains("SuggestPromoCard", ignoreCase = true)
    ) {
        collapse()
        return
    }

    if (this is ViewGroup) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child is TextView) {
                val text = child.text?.toString().orEmpty()
                if (text.contains("Summarized with Gemini", ignoreCase = true) ||
                    text.contains("Know before you go", ignoreCase = true) ||
                    text.contains("Ask Maps", ignoreCase = true) ||
                    text.contains("Tired of typing? Sign in", ignoreCase = true)
                ) {
                    collapse()
                    return
                }
            }
        }
    }
}

private fun View.collapse() {
    if (visibility != View.GONE) visibility = View.GONE
    val lp = layoutParams ?: return
    if (lp.height != 0) {
        lp.height = 0
        if (lp is ViewGroup.MarginLayoutParams) {
            lp.topMargin = 0
            lp.bottomMargin = 0
        }
        layoutParams = lp
    }
}

