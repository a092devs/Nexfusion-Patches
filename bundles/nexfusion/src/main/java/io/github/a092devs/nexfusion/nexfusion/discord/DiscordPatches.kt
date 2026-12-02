package io.github.a092devs.nexfusion.nexfusion.discord

import android.app.Application
import android.content.res.AssetManager
import android.content.res.Resources
import android.os.Build
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

private fun isMainProcess(packageName: String): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return Application.getProcessName() == packageName
    }
    return true
}

val DiscordRevengeLoader = patch(
    name = "Revenge Loader",
    description = "Loads the Revenge client mod bundle into Discord with bridge, filesystem, and cache support.",
    use = false,
) {
    if (!isMainProcess(appContext.packageName)) return@patch

    DiscordRevengeBridge.install(appContext, classLoader)
    DiscordRevengeUpdater.startAsyncDownload(appContext)

    val delegateClass = XposedHelpers.findClassIfExists(
        $$"com.facebook.react.runtime.ReactInstance$loadJSBundle$1",
        classLoader,
    ) ?: runCatching { ::jsBundleLoaderDelegateMethod.method.declaringClass }.getOrNull()

    if (delegateClass == null) {
        PatcherLog.info { "Discord Revenge: unable to find JSBundleLoaderDelegate" }
        return@patch
    }

    val loadFromAssets = runCatching {
        delegateClass.getDeclaredMethod(
            "loadScriptFromAssets",
            AssetManager::class.java,
            String::class.java,
            Boolean::class.javaPrimitiveType,
        ).apply { isAccessible = true }
    }.getOrNull()

    val loadFromFile = runCatching {
        delegateClass.getDeclaredMethod(
            "loadScriptFromFile",
            String::class.java,
            String::class.java,
            Boolean::class.javaPrimitiveType,
        ).apply { isAccessible = true }
    }.getOrNull()

    if (loadFromFile == null) {
        PatcherLog.info { "Discord Revenge: loadScriptFromFile missing on ${delegateClass.name}" }
        return@patch
    }

    val injected = AtomicBoolean(false)
    val injectBeforeBundle = object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            if (!injected.compareAndSet(false, true)) return
            val thisObj = param.thisObject ?: return
            val sync = param.args.getOrNull(2) ?: false
            injectRevengeScripts(thisObj, loadFromFile, sync)
        }
    }

    XposedBridge.hookMethod(loadFromFile, injectBeforeBundle)
    if (loadFromAssets != null) {
        XposedBridge.hookMethod(loadFromAssets, injectBeforeBundle)
    }
}

private fun injectRevengeScripts(delegate: Any, loadFromFile: Method, loadSync: Any) {
    val (preloads, mainBundle) = DiscordRevengeUpdater.awaitBundleAndGetPaths()
    val payloadPreload = runCatching { DiscordRevengeUpdater.writePayloadPreload() }.getOrNull()
    try {
        payloadPreload?.let {
            XposedBridge.invokeOriginalMethod(loadFromFile, delegate, arrayOf(it.absolutePath, it.absolutePath, loadSync))
        }
        for (file in preloads) {
            if (file.name == payloadPreload?.name) continue
            runCatching {
                XposedBridge.invokeOriginalMethod(loadFromFile, delegate, arrayOf(file.absolutePath, file.absolutePath, loadSync))
            }
        }
        if (mainBundle != null) {
            XposedBridge.invokeOriginalMethod(loadFromFile, delegate, arrayOf(mainBundle.absolutePath, mainBundle.absolutePath, loadSync))
        }
    } finally {
        payloadPreload?.delete()
    }
}

val DiscordThemes = patch(
    name = "Revenge Themes",
    description = "Enables custom Discord themes via Revenge (current-theme.json).",
    use = false,
) {
    if (!isMainProcess(appContext.packageName)) return@patch
    DiscordAppearance.installThemes(appContext, classLoader)
}

val DiscordFonts = patch(
    name = "Revenge Fonts",
    description = "Enables custom Discord fonts via Revenge (fonts.json).",
    use = false,
) {
    if (!isMainProcess(appContext.packageName)) return@patch
    DiscordAppearance.installFonts(appContext, classLoader)
}

val DiscordSysColors = patch(
    name = "Revenge System Colors",
    description = "Exposes Android 12+ Material You dynamic colors to Revenge themes.",
    use = false,
) {
    if (!isMainProcess(appContext.packageName)) return@patch
    DiscordAppearance.installSysColors(appContext)
}

val DiscordFixResources = patch(
    name = "Fix Repackaged Resources",
    description = "Rewrites Resources.getIdentifier package lookups to com.discord when Discord is repackaged.",
    use = false,
) {
    val hostPkg = appContext.packageName
    if (hostPkg == DiscordConstants.TARGET_PACKAGE) return@patch

    val getId = Resources::class.java.getMethod(
        "getIdentifier",
        String::class.java,
        String::class.java,
        String::class.java,
    )
    XposedBridge.hookMethod(getId, object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            if (param.args.getOrNull(2) == hostPkg) {
                param.args[2] = DiscordConstants.TARGET_PACKAGE
            }
        }
    })
}

val DiscordDevSupport = patch(
    name = "Enable Developer Support",
    description = "Enables React Native developer support in Discord.",
    use = false,
) {
    if (!isMainProcess(appContext.packageName)) return@patch
    val hostClass = XposedHelpers.findClassIfExists("com.discord.bridge.DCDReactNativeHost", classLoader) ?: return@patch
    val method = hostClass.declaredMethods.firstOrNull { it.name == "getUseDeveloperSupport" } ?: return@patch
    method.isAccessible = true
    XposedBridge.hookMethod(method, object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            param.result = true
        }
    })
}

val DiscordPatches = arrayOf(
    DiscordRevengeLoader,
    DiscordThemes,
    DiscordFonts,
    DiscordSysColors,
    DiscordFixResources,
    DiscordDevSupport,
)
