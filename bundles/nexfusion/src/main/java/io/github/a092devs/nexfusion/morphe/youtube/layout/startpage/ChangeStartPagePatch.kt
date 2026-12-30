package io.github.a092devs.nexfusion.morphe.youtube.layout.startpage

import android.content.Intent
import app.morphe.extension.shared.settings.preference.SortedListPreference
import app.morphe.extension.youtube.patches.ChangeStartPagePatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook


val changeStartPagePatch = patch(
    name = "Change start page",
    description = "Adds an option to set which page the app opens in instead of the homepage.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        noTitleUnsortedPreferenceCategory(
            ListPreference(
                key = "morphe_change_start_page",
                tag = SortedListPreference::class.java
            )
        )
    )

    // Hook browseId.
    BrowseIdFingerprint.hookMethod(scopedHook(::browserIdProtoBuilder.member){
        before {
            it.args[0] = ChangeStartPagePatch.overrideBrowseId(it.args[0] as String)
        }
    })

    // There is no browserId assigned to Shorts and Search.
    // Just hook the Intent action.
    IntentActionFingerprint.hookMethod {
        before {
            ChangeStartPagePatch.overrideIntentAction(it.args[0] as Intent)
        }
    }

    // Without a guide in the cache, the top bar and the navigation bar wait for a milestone
    // that is reached when the homepage is shown.
    // Note: GuideRequestFingerprint overrides an integer milestone ID (1074004527L / 268698159L)
    // which is distinct from boolean feature flag overrides.
    try {
        io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride(1074004527L) { orig ->
            ChangeStartPagePatch.overrideGuideMilestone(if (orig) 1 else 0) != 0
        }
    } catch (_: Throwable) {}

    // If the start page is opened before the navigation buttons are loaded, its button gets the index of Home.
    runCatching {
        val navTabIndexesFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "V",
            parameters = listOf("L"),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"),
                io.github.a092devs.nexfusion.morphe.string(
                    "Reused correlations had assigned Home to non-zero index: ",
                    location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(8),
                ),
            ),
        )
        val mapPut = java.util.Map::class.java.getMethod("put", Any::class.java, Any::class.java)
        navTabIndexesFp.hookMethod(scopedHook(mapPut) {
            before { param ->
                @Suppress("UNCHECKED_CAST")
                val map = param.thisObject as? MutableMap<String, Int> ?: return@before
                ChangeStartPagePatch.removeHomeIndex(map)
            }
        })
    }

}