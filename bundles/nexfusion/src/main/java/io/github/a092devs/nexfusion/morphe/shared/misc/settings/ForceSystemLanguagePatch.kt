package io.github.a092devs.nexfusion.morphe.shared.misc.settings

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.Utils
import app.morphe.extension.shared.settings.AppLanguage
import app.morphe.extension.shared.settings.BaseSettings
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import java.util.Locale

private fun getSystemLocale(): Locale {
    return Resources.getSystem().configuration.locales.get(0) ?: Locale.getDefault()
}

val ForceSystemLanguage = patch(
    name = "Force system language",
    description = "Forces Morphe patch strings and dialogs to use the device system language.",
    use = false,
) {
    runCatching {
        XposedHelpers.findAndHookMethod(
            Utils::class.java,
            "setContext",
            Context::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val appContext = param.args.firstOrNull() as? Context ?: return
                    val systemLocale = getSystemLocale()
                    val config = Configuration(appContext.resources.configuration).apply {
                        setLocale(systemLocale)
                        setLocales(LocaleList(systemLocale))
                    }
                    val localized = appContext.createConfigurationContext(config)
                    XposedHelpers.setStaticObjectField(Utils::class.java, "context", localized)
                    ResourceUtils.useActivityContextIfAvailable = false
                }
            }
        )
    }

    runCatching {
        XposedBridge.hookMethod(
            AppLanguage::class.java.getDeclaredMethod("getLocale"),
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = getSystemLocale()
                }
            }
        )
        XposedBridge.hookMethod(
            AppLanguage::class.java.getDeclaredMethod("getLanguage"),
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = getSystemLocale().language
                }
            }
        )
        XposedBridge.hookMethod(
            BaseSettings.MORPHE_LANGUAGE.javaClass.getMethod("get"),
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.thisObject === BaseSettings.MORPHE_LANGUAGE) {
                        param.result = AppLanguage.DEFAULT
                    }
                }
            }
        )
    }
}
