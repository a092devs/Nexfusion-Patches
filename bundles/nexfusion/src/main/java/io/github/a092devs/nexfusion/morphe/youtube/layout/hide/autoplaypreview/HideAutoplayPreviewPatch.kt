package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.autoplaypreview

import android.view.View
import android.view.ViewStub
import app.morphe.extension.shared.ResourceType
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.youtube.patches.HideAutoplayPreviewPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.hookMethod
import org.luckypray.dexkit.wrap.DexMethod

val HideAutoplayPreview = patch(
    name = "Hide autoplay preview",
    description = "Adds an option to hide the autoplay preview at the end of videos.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_hide_autoplay_preview", summary = true),
    )

    runCatching {
        val autonavStubId = ResourceUtils.getIdentifier(ResourceType.ID, "autonav_preview_stub")
        if (autonavStubId != 0) {
            DexMethod("Landroid/view/ViewStub;->inflate()Landroid/view/View;").hookMethod {
                before { param ->
                    val stub = param.thisObject as? ViewStub ?: return@before
                    if (stub.id == autonavStubId && HideAutoplayPreviewPatch.hideAutoplayPreview()) {
                        stub.visibility = View.GONE
                        param.result = View(stub.context).apply { visibility = View.GONE }
                    }
                }
            }
        }
    }
}
