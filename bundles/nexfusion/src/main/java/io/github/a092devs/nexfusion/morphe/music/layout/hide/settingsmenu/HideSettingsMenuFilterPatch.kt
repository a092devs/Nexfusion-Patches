package io.github.a092devs.nexfusion.morphe.music.layout.hide.settingsmenu

import app.morphe.extension.music.patches.SettingsMenuFilterPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.patch

private object MusicSettingsHeadersOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/settings/SettingsHeadersFragment;",
    name = "onCreatePreferences",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;", "Ljava/lang/String;"),
)

private fun filterPreferences(group: Any, needles: Array<String>) {
    runCatching {
        val count = group.javaClass.methods
            .firstOrNull { it.name == "getPreferenceCount" && it.parameterCount == 0 }
            ?.invoke(group) as? Int ?: return
        val getPref = group.javaClass.methods
            .firstOrNull { it.name == "getPreference" && it.parameterCount == 1 } ?: return
        for (i in 0 until count) {
            val pref = getPref.invoke(group, i) ?: continue
            val title = pref.javaClass.methods
                .firstOrNull { it.name == "getTitle" && it.parameterCount == 0 }
                ?.invoke(pref)?.toString()?.lowercase()
            if (title != null && needles.any { it.isNotBlank() && title.contains(it.lowercase()) }) {
                pref.javaClass.methods
                    .firstOrNull { it.name == "setVisible" && it.parameterCount == 1 }
                    ?.invoke(pref, false)
            }
            if (pref.javaClass.methods.any { it.name == "getPreferenceCount" && it.parameterCount == 0 }) {
                filterPreferences(pref, needles)
            }
        }
    }
}

val HideSettingsMenuFilter = patch(
    name = "Settings menu filter",
    description = "Adds an option to hide items on the standard YouTube Music settings screen by their visible name.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        NonInteractivePreference(
            key = "morphe_music_settings_menu_filter",
            titleKey = "morphe_settings_menu_filter_screen_title",
            summaryKey = "morphe_settings_menu_filter_screen_summary",
            tag = app.morphe.extension.shared.patches.SettingsMenuFilterPickerPreference::class.java,
            selectable = true,
        ),
    )

    runCatching {
        MusicSettingsHeadersOnCreateFingerprint.hookMethod {
            after { param ->
                val fragment = param.thisObject ?: return@after
                val screen = fragment.javaClass.methods
                    .firstOrNull { it.name == "getPreferenceScreen" && it.parameterCount == 0 }
                    ?.invoke(fragment) ?: return@after
                val needles = SettingsMenuFilterPatch.getNeedles() ?: return@after
                if (needles.isEmpty()) return@after
                filterPreferences(screen, needles)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM SettingsMenuFilter: hook skipped" } }
}
