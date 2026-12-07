package io.github.a092devs.nexfusion.morphe.music.ad

import android.view.View
import app.morphe.extension.music.patches.HideAdsPatch
import app.morphe.extension.music.patches.components.AdsFilter
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.morphe.music.layout.lyrics.musicElementProtoParserHook
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.ad.HideFullscreenAds
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

val HideAds = patch(
    name = "Hide ads",
    description = "Adds options to hide fullscreen ads, Premium promotions and video ads.",
    use = false,
) {
    dependsOn(
        LithoFilter,
        HideFullscreenAds(PreferenceScreen.ADS),
        musicElementProtoParserHook,
    )

    PreferenceScreen.ADS.addPreferences(
        SwitchPreference("morphe_music_hide_get_premium_label"),
        SwitchPreference("morphe_music_hide_music_premium_promotions"),
        SwitchPreference("morphe_music_hide_video_ads", titleKey = "morphe_hide_video_ads_title"),
    )

    addLithoFilter(AdsFilter())

    // Hide 'Get Music Premium' label
    HideGetPremiumFingerprint.hookMethod {
        val id = ResourceUtils.getIdIdentifier("unlimited_panel")
        after { param ->
            val thiz = param.thisObject
            for (field in thiz.javaClass.fields) {
                val view = field.get(thiz)
                if (view !is View) continue
                val panelView = view.findViewById<View>(id) ?: continue
                Logger.printDebug { "hide get premium" }
                panelView.visibility = View.GONE
                break
            }
        }
    }

    MembershipSettingsFingerprint.hookMethod {
        before {
            if (HideAdsPatch.hideGetPremiumLabel()) it.result = null
        }
    }

    ::showVideoAds.hookMethod {
        before { param ->
            param.args[0] = HideAdsPatch.hideVideoAds(param.args[0] as Boolean)
        }
    }

    // Hide Music Premium promotions
    hookElement(HideAdsPatch::hideMenuItemPremiumPromo)

    runCatching {
        FloatingLayoutFingerprint.hookMethod {
            after { param ->
                val view = param.result as? View ?: return@after
                HideAdsPatch.hidePremiumPromotionBottomSheet(view)
            }
        }
    }
}