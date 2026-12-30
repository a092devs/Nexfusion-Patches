package io.github.a092devs.nexfusion.morphe.youtube.misc.settings

import android.app.Activity
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.patches.SettingsNamePatch
import app.morphe.extension.shared.settings.preference.ClearNewSettingsIndicatorPreference
import app.morphe.extension.shared.settings.preference.ImportExportPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.shared.settings.preference.SettingsNamePreference
import app.morphe.extension.shared.settings.preference.SortedListPreference
import app.morphe.extension.shared.settings.preference.about.MorpheAboutPreference
import app.morphe.extension.youtube.patches.NativeSnackbarPatch
import app.morphe.extension.youtube.settings.YouTubeActivityHook
import io.github.a092devs.nexfusion.addModuleAssets
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.patches.R
import io.github.a092devs.nexfusion.invokeOriginalMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.initialization.initializationPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.settings.preferences
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.PlayerOverlayButtonsSettings
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_31_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object BottomUiContainerMarginFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(
        fieldAccess(
            definingClass = "this",
            opcode = Opcode.IGET_OBJECT,
            type = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
        ),
        methodCall(
            definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
            name = "getLayoutParams",
        ),
    ),
)

private val bottomUiContainerField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    BottomUiContainerMarginFingerprint.instructionMatches.first().instruction.fieldRef!!
}

@Suppress("UNREACHABLE_CODE")
val SettingsHook = patch(
    name = "<SettingsHook>"
) {
    dependsOn(
        PlayerOverlayButtonsSettings,
        initializationPatch(),
        VersionCheck,
    )

    val getPreferenceScreenMethod = runCatching { ::PreferenceFragmentCompat_getPreferenceScreen.method }.getOrNull()
    val findPreferenceMethod = runCatching { ::PreferenceGroup_findPreference.method }.getOrNull()
    val setTitleMethod = runCatching { ::Preference_setTitle.method }.getOrNull()

    ::PreferenceFragmentCompat_addPreferencesFromResource.hookMethod {
        val settings_fragment = ResourceUtils.getXmlIdentifier("settings_fragment")
        val settings_fragment_cairo = ResourceUtils.getXmlIdentifier("settings_fragment_cairo")
        before { param ->
            val xml = when (param.args[0] as Int) {
                0 -> return@before
                settings_fragment -> R.xml.yt_morphe_settings
                settings_fragment_cairo -> R.xml.yt_morphe_settings_cairo
                else -> return@before
            }

            runCatching {
                val ctx = param.thisObject?.javaClass?.methods
                    ?.firstOrNull { it.name == "getContext" && it.parameterCount == 0 }
                    ?.invoke(param.thisObject) as? android.content.Context
                ctx?.addModuleAssets()
            }
            param.invokeOriginalMethod(arrayOf(xml))
            if (getPreferenceScreenMethod != null && findPreferenceMethod != null && setTitleMethod != null) {
                applyCustomSettingsName(
                    param.thisObject,
                    getPreferenceScreenMethod,
                    findPreferenceMethod,
                    setTitleMethod,
                )
            }
        }
    }

    runCatching {
        val superOnCreate = runCatching {
            xposed.getInvoker(::licenseActivitySuperOnCreate.method)
        }.getOrNull()

        val hook = object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                // Prevent original LicenseActivity.onCreate from running (which NPEs on missing license extra).
                param.result = null
                val activity = param.thisObject as Activity
                activity.addModuleAssets()
                val bgColor = app.morphe.extension.shared.theme.ThemeUtils.getAppBackgroundColor()
                activity.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bgColor))
                activity.window?.decorView?.setBackgroundColor(bgColor)
                YouTubeActivityHook.initialize(activity)
                activity.theme.applyStyle(R.style.ListDividerNull, true)
                activity.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bgColor))
                activity.window?.decorView?.setBackgroundColor(bgColor)
                @Suppress("DEPRECATION")
                activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                if (superOnCreate != null) {
                    superOnCreate.invokeSpecial(param.thisObject, *param.args)
                } else {
                    val superMethod = activity.javaClass.superclass?.getDeclaredMethod(
                        "onCreate",
                        android.os.Bundle::class.java
                    )?.apply { isAccessible = true }
                    if (superMethod != null) {
                        xposed.getInvoker(superMethod).invokeSpecial(param.thisObject, *param.args)
                    }
                }
            }
        }

        runCatching {
            ::licenseActivityOnCreateFingerprint.hookMethod(hook)
        }.onFailure {
            val licenseCls = classLoader.loadClass("com.google.android.libraries.social.licenses.LicenseActivity")
            io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                licenseCls.getDeclaredMethod("onCreate", android.os.Bundle::class.java),
                hook
            )
        }
    }.onFailure {
        android.util.Log.e("NexfusionSettings", "licenseActivityOnCreate failed", it)
    }

    runCatching {
        // Remove other methods as they will break as the onCreate method is modified above.
        ::licenseActivityNOTonCreate.dexMethodList.forEach {
            if (it.returnTypeName == "void") it.hookMethod(XC_MethodReplacement.DO_NOTHING)
        }
    }.onFailure {
        android.util.Log.e("NexfusionSettings", "licenseActivityNOTonCreate failed", it)
    }

    runCatching {
        // Update shared dark mode status based on YT theme.
        // This is needed because YT allows forcing light/dark mode
        // which then differs from the system dark mode status.
        ::setThemeFingerprint.hookMethod {
            after { param ->
                YouTubeActivityHook.updateLightDarkModeStatus(param.result as Enum<*>)
            }
        }
    }.onFailure {
        android.util.Log.e("NexfusionSettings", "setThemeFingerprint failed", it)
    }

    // Add an "About" preference to the top.
    preferences += NonInteractivePreference(
        key = "morphe_settings_screen_00_about",
        titleKey = "morphe_about_screen_title",
        icon = "@drawable/morphe_settings_screen_morphe",
        iconBold = "@drawable/morphe_settings_screen_morphe_bold",
        layout = "@layout/morphe_preference_with_icon",
        summaryKey = null,
        tag = MorpheAboutPreference::class.java,
        selectable = true,
    )

//    if (!is_21_30_or_greater) {
//        PreferenceScreen.GENERAL.addPreferences(
//            SwitchPreference("morphe_restore_old_settings_menus")
//        )
//    }

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_settings_search_bar", summary = true),
        SwitchPreference("morphe_settings_search_history"),
        SwitchPreference("morphe_show_menu_icons"),
        SwitchPreference("morphe_native_snackbar", summary = true),
        ListPreference(
            key = "morphe_settings_name",
            tag = SettingsNamePreference::class.java,
        ),
    )

    PreferenceScreen.MISC.addPreferences(
        noTitleUnsortedPreferenceCategory(
            NonInteractivePreference(
                key = "morphe_settings_new_indicator_days",
                tag = SeekBarPreference::class.java,
                selectable = true,
            ),
            NonInteractivePreference(
                key = "morphe_settings_new_indicator_clear",
                tag = ClearNewSettingsIndicatorPreference::class.java,
                selectable = true,
            ),
        ),
        TextPreference(
            key = null,
            titleKey = "morphe_pref_import_export_title",
            summaryKey = "morphe_pref_import_export_summary",
            inputType = InputType.TEXT_MULTI_LINE,
            tag = ImportExportPreference::class.java,
        ),
        ListPreference(
            key = "morphe_language",
            tag = SortedListPreference::class.java,
        ),
        ListPreference("morphe_patches_update_notice"),
    )

    runCatching {
        val showDividers = app.morphe.extension.shared.settings.preference.TitledPreferenceCategory::class.java
            .getDeclaredMethod("showDividers").apply { isAccessible = true }
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            showDividers,
            io.github.a092devs.nexfusion.compat.XC_MethodReplacement.returnConstant(true)
        )
    }.getOrNull()

    if (!is_21_30_or_greater) {
        insertLiteralOverride(45532100L, YouTubeActivityHook::useCairoSettingsFragment)
    }

    if (is_20_31_or_greater) {
        insertLiteralOverride(45685201L, YouTubeActivityHook::useBoldIcons)
    }

    runCatching {
        val bottomUiOnLayoutFp = Fingerprint(
            definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
            name = "onLayout",
            filters = listOf(methodCall(smali = "Landroid/widget/FrameLayout;->onLayout(ZIIII)V")),
        )
        bottomUiOnLayoutFp.hookMethod {
            after { param ->
                (param.thisObject as? android.widget.FrameLayout)?.let {
                    NativeSnackbarPatch.removeExtraBottomRoom(it)
                }
            }
        }
    }

    runCatching {
        val containerField = ::bottomUiContainerField.field.apply { isAccessible = true }
        BottomUiContainerMarginFingerprint.hookMethod {
            before { param ->
                val container = containerField.get(param.thisObject) as? android.widget.FrameLayout ?: return@before
                val margin = param.args.getOrNull(0) as? Int ?: return@before
                param.args[0] = NativeSnackbarPatch.getBottomMargin(container, margin)
            }
        }
    }

    runCatching {
        val ytActivityClass = io.github.a092devs.nexfusion.morphe.youtube.shared.YouTubeActivityOnCreateFingerprint.method.declaringClass
        val attachMethod = ytActivityClass.superclass?.getDeclaredMethod("attachBaseContext", android.content.Context::class.java)
        if (attachMethod != null) {
            io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                attachMethod,
                object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!ytActivityClass.isInstance(param.thisObject)) return
                        val ctx = param.args.getOrNull(0) as? android.content.Context ?: return
                        param.args[0] = app.morphe.extension.shared.settings.BaseActivityHook.getAttachBaseContext(ctx)
                    }
                },
            )
        }
    }

    PreferenceScreen.close()
}

internal fun applyCustomSettingsName(
    fragment: Any,
    getPreferenceScreen: java.lang.reflect.Method,
    findPreference: java.lang.reflect.Method,
    setTitle: java.lang.reflect.Method,
) {
    runCatching {
        val customName = SettingsNamePatch.getCustomSettingsName() ?: return
        val screen = getPreferenceScreen.invoke(fragment) ?: return
        val pref = findPreference.invoke(screen, "morphe_settings_root") ?: return
        setTitle.invoke(pref, customName)
    }
}

object PreferenceScreen : BasePreferenceScreen() {
    private val shortsPlayerPreferences = mutableSetOf<BasePreference>()

    val SHORTS_PLAYER = PreferenceScreenPreference(
        key = "morphe_shorts_player_screen",
        sorting = Sorting.UNSORTED,
        preferences = shortsPlayerPreferences,
    )

    private var shortsPlayerScreenAdded = false

    fun addShortsPlayerPreferences(vararg preferences: BasePreference) {
        shortsPlayerPreferences.addAll(preferences)

        if (!shortsPlayerScreenAdded) {
            SHORTS.addPreferences(SHORTS_PLAYER)
            shortsPlayerScreenAdded = true
        }
    }
    // Sort screens in the root menu by key, to not scatter related items apart
    // (sorting key is set in morphe_prefs.xml).
    // If no preferences are added to a screen, the screen will not be added to the settings.
    val ADS = Screen(
        key = "morphe_settings_screen_01_ads",
        titleKey = "morphe_ads_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_ads",
        iconBold = "@drawable/morphe_settings_screen_ads_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val DEARROW = Screen(
        key = "morphe_settings_screen_02_dearrow",
        titleKey = "morphe_dearrow_vote_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_dearrow",
        iconBold = "@drawable/morphe_settings_screen_dearrow_bold",
        layout = "@layout/morphe_preference_with_icon",
        sorting = Sorting.UNSORTED
    )
    val FEED = Screen(
        key = "morphe_settings_screen_03_feed",
        titleKey = "morphe_feed_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_feed",
        iconBold = "@drawable/morphe_settings_screen_feed_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val GENERAL = Screen(
        key = "morphe_settings_screen_04_general",
        titleKey = "morphe_general_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_general",
        iconBold = "@drawable/morphe_settings_screen_general_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val PLAYER = Screen(
        key = "morphe_settings_screen_05_player",
        titleKey = "morphe_player_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_player",
        iconBold = "@drawable/morphe_settings_screen_player_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val SHORTS = Screen(
        key = "morphe_settings_screen_06_shorts",
        titleKey = "morphe_shorts_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_shorts",
        iconBold = "@drawable/morphe_settings_screen_shorts",
        layout = "@layout/morphe_preference_with_icon",
    )
    val SEEKBAR = Screen(
        key = "morphe_settings_screen_07_seekbar",
        titleKey = "morphe_settings_screen_07_seekbar_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_player",
        iconBold = "@drawable/morphe_settings_screen_player_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val SWIPE_CONTROLS = Screen(
        key = "morphe_settings_screen_08_swipe_controls",
        titleKey = "morphe_settings_screen_08_swipe_controls_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_gestures",
        iconBold = "@drawable/morphe_settings_screen_gestures_bold",
        layout = "@layout/morphe_preference_with_icon",
        sorting = Sorting.UNSORTED,
    )
    val RETURN_YOUTUBE_DISLIKE = Screen(
        key = "morphe_settings_screen_09_return_youtube_dislike",
        titleKey = "morphe_ryd_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_return_youtube_dislike",
        iconBold = "@drawable/morphe_settings_screen_return_youtube_dislike_bold",
        layout = "@layout/morphe_preference_with_icon",
        sorting = Sorting.UNSORTED,
    )
    val SPONSORBLOCK = Screen(
        key = "morphe_settings_screen_10_sponsorblock",
        titleKey = "morphe_sponsorblock_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_sponsorblock",
        iconBold = "@drawable/morphe_settings_screen_sponsorblock_bold",
        layout = "@layout/morphe_preference_with_icon",
        sorting = Sorting.UNSORTED,
    )
    val MISC = Screen(
        key = "morphe_settings_screen_11_misc",
        titleKey = "morphe_misc_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_advanced",
        iconBold = "@drawable/morphe_settings_screen_advanced_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val VIDEO = Screen(
        key = "morphe_settings_screen_12_video",
        titleKey = "morphe_video_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_video",
        iconBold = "@drawable/morphe_settings_screen_video_bold",
        layout = "@layout/morphe_preference_with_icon",
        sorting = Sorting.BY_KEY,
    )

    override fun commit(screen: PreferenceScreenPreference) {
        preferences += screen
    }
}

