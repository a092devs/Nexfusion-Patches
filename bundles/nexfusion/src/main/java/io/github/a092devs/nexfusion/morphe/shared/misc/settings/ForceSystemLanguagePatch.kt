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
    return runCatching {
        val locales = Resources.getSystem().configuration.locales
        if (!locales.isEmpty) locales.get(0) else Locale.getDefault()
    }.getOrElse { Locale.getDefault() }
}

private fun resolveSelectedLanguage(): AppLanguage? {
    return runCatching {
        BaseSettings.MORPHE_LANGUAGE.get()
    }.getOrNull()
}

val ForceSystemLanguage = patch(
    name = "Force system language",
    description = "Uses the device system language for Morphe strings and dialogs unless a custom language is chosen.",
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
                    runCatching {
                        val selected = resolveSelectedLanguage()
                        if (selected != null && selected != AppLanguage.DEFAULT) {
                            // User explicitly picked a language in settings; keep app context intact.
                            ResourceUtils.useActivityContextIfAvailable = true
                            return@runCatching
                        }
                        val systemLocale = getSystemLocale()
                        val currentLocale = runCatching {
                            val locales = appContext.resources.configuration.locales
                            if (!locales.isEmpty) locales.get(0) else null
                        }.getOrNull()
                        if (currentLocale != null && currentLocale.language == systemLocale.language) {
                            return@runCatching
                        }
                        // Avoid replacing Utils.context with a bare ContextImpl on RTL locales (e.g. Arabic)
                        // which can break Activity/Application context casts and layout direction in host apps.
                        val config = Configuration(appContext.resources.configuration).apply {
                            setLocale(systemLocale)
                            setLocales(LocaleList(systemLocale))
                            setLayoutDirection(systemLocale)
                        }
                        val localized = appContext.createConfigurationContext(config)
                        XposedHelpers.setStaticObjectField(Utils::class.java, "context", localized)
                        ResourceUtils.useActivityContextIfAvailable = true
                    }
                }
            }
        )
    }

    runCatching {
        XposedBridge.hookMethod(
            AppLanguage::class.java.getDeclaredMethod("getLocale"),
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val selected = resolveSelectedLanguage()
                    if (selected == null || selected == AppLanguage.DEFAULT) {
                        param.result = getSystemLocale()
                    }
                }
            }
        )
        XposedBridge.hookMethod(
            AppLanguage::class.java.getDeclaredMethod("getLanguage"),
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val selected = resolveSelectedLanguage()
                    if (selected == null || selected == AppLanguage.DEFAULT) {
                        param.result = getSystemLocale().language
                    }
                }
            }
        )
    }
}
