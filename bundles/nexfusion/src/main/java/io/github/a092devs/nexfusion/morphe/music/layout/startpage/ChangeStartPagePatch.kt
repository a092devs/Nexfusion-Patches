package io.github.a092devs.nexfusion.morphe.music.layout.startpage

import app.morphe.extension.music.patches.ChangeStartPagePatch
import app.morphe.extension.shared.settings.preference.SortedListPreference
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object ColdStartUpFingerprint : Fingerprint(
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(
        string("FEmusic_library_sideloaded_tracks"),
        string("FEmusic_home"),
    ),
)

val ChangeStartPage = patch(
    name = "Change start page",
    description = "Adds an option to set which page the app opens in instead of the homepage.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        ListPreference(
            key = "morphe_change_start_page",
            tag = SortedListPreference::class.java,
        )
    )

    runCatching {
        ColdStartUpFingerprint.hookMethod {
            after { param ->
                val browseId = param.result as? String ?: return@after
                param.result = ChangeStartPagePatch.overrideBrowseId(browseId)
            }
        }
    }
}
