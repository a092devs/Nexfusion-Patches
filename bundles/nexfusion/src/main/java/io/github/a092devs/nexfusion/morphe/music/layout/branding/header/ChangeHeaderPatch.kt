package io.github.a092devs.nexfusion.morphe.music.layout.branding.header

import android.widget.ImageView
import app.morphe.extension.music.patches.ChangeHeaderPatch
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.patch

val ChangeHeader = patch(
    name = "Change header",
    description = "Adds an option to change the header logo in YouTube Music.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        ListPreference("morphe_header_switch")
    )

    runCatching {
        val ringo2 = ResourceUtils.getDrawableIdentifier("action_bar_logo_ringo2")
        val ringo3 = ResourceUtils.getDrawableIdentifier("action_bar_logo_ringo3")
        if (ringo2 != 0 || ringo3 != 0) {
            ImageView::class.java.getDeclaredMethod("setImageResource", Int::class.javaPrimitiveType)
                .hookMethod {
                    before { param ->
                        val resId = param.args.firstOrNull() as? Int ?: return@before
                        if ((ringo2 != 0 && resId == ringo2) || (ringo3 != 0 && resId == ringo3)) {
                            param.args[0] = ChangeHeaderPatch.getHeaderDrawableId(resId)
                        }
                    }
                }
        }
    }.onFailure { PatcherLog.info(it) { "YTM ChangeHeader: setImageResource skipped" } }
}
