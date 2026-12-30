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

    // On cold start no root tab is active yet, and a library page that is not a
    // Library tab root (Subscriptions) opens outside the Library tab and shows blank.
    runCatching {
        val openInLibFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "Z",
            parameters = listOf("Ljava/lang/String;"),
            filters = listOf(
                string("FEmusic_library_landing"),
                io.github.a092devs.nexfusion.morphe.methodCall(
                    definingClass = "Ljava/lang/String;",
                    name = "equals",
                    location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(6),
                ),
            ),
        )
        val stringEquals = String::class.java.getMethod("equals", Any::class.java)
        openInLibFp.hookMethod(io.github.a092devs.nexfusion.scopedHook(stringEquals) {
            before { param ->
                if (innerDepth != 0) return@before
                val arg = param.args.getOrNull(0) as? String ?: return@before
                param.args[0] = ChangeStartPagePatch.overrideActiveRootTag(arg)
            }
        })
    }

    runCatching {
        val musicActCls = classLoader.loadClass("com.google.android.apps.youtube.music.activities.MusicActivity")
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            musicActCls,
            "onCreate",
            android.os.Bundle::class.java,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val act = param.thisObject as? android.app.Activity ?: return
                    ChangeStartPagePatch.overrideIntentActionOnCreate(act, param.args[0] as? android.os.Bundle)
                }
            },
        )
    }
}
