package io.github.a092devs.nexfusion.morphe.youtube.ad

import android.view.View
import android.view.ViewGroup
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.youtube.patches.components.AdsFilter
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.morphe.shared.ad.HideFullscreenAds
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general.HideHorizontalShelves
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.Endpoint
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.addOSNameHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.clientContextHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.engagement.EngagementPanelHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.engagement.addEngagementPanelIdHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val HideAds = patch(
    name = "Hide ads",
    description = "Adds options to hide general ads, Premium promotions and video ads.",
    use = false,
) {
    dependsOn(
        LithoFilter,
        EngagementPanelHook,
        HideHorizontalShelves,
        elementProtoParserHookPatch,

        HideFullscreenAds(PreferenceScreen.ADS),
        VersionCheck,
        clientContextHookPatch,
    )

    PreferenceScreen.ADS.addPreferences(
        SwitchPreference("morphe_hide_creator_store_shelf"),
//        SwitchPreference("morphe_hide_end_screen_store_banner"),
        SwitchPreference("morphe_hide_general_ads"),
        SwitchPreference("morphe_hide_merchandise_banners"),
        SwitchPreference("morphe_hide_paid_promotion_labels"),
        SwitchPreference("morphe_hide_player_popup_ads"),
        SwitchPreference("morphe_hide_self_sponsor_ads"),
        SwitchPreference("morphe_hide_shopping_links"),
        SwitchPreference("morphe_hide_video_ads"),
        SwitchPreference("morphe_hide_youtube_premium_promotions"),
    )

    io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(AdsFilter::class.java)
    addLithoFilter(AdsFilter())
    addEngagementPanelIdHook(AdsFilter::hidePlayerPopupAds)

    // Hide Shorts ads via Reel endpoint OS spoofing
    setOf(
        Endpoint.BROWSE,
        Endpoint.SEARCH,
        Endpoint.NEXT,
    ).forEach { endpoint ->
        addOSNameHook(endpoint) { osName ->
            AdsFilter.hideAds(osName ?: "")
        }
    }
    setOf(
        Endpoint.GET_WATCH,
        Endpoint.PLAYER,
    ).forEach { endpoint ->
        addOSNameHook(endpoint) { osName ->
            AdsFilter.hideVideoAds(osName ?: "")
        }
    }
    addOSNameHook(Endpoint.REEL) { osName ->
        AdsFilter.hideShortsAds(osName ?: "")
    }
    addOSNameHook(Endpoint.GUIDE) { osName ->
        AdsFilter.overrideGuideOSName(osName ?: "")
    }

    // Hide video ads

    setOf(
        LoadVideoAdsFingerprint,
        PlayerBytesAdLayoutFingerprint,
    ).forEach { fingerprint ->
        runCatching {
            fingerprint.hookMethod {
                before {
                    if (AdsFilter.hideVideoAds())
                        it.result = null
                }
            }
        }
    }

    // Hide YouTube Premium promotions

    hookElement(AdsFilter::hideStatementBanner)

    // TODO: Hide end screen store banner

    // Hide get premium (21.48 and older)
    if (!is_21_49_or_greater) {
        runCatching {
            GetPremiumViewFingerprint.hookMethod {
                after {
                    if (AdsFilter.hideGetPremiumView()) {
                        val view = it.thisObject as View
                        XposedHelpers.callMethod(view, "setMeasuredDimension", 0, 0)
                    }
                }
            }
        }
    }

    // Hide player overlay view. This can be hidden with a regular litho filter
    // but an empty space remains.

    runCatching {
        PlayerOverlayTimelyShelfFingerprint.hookMethod {
            before {
                if (!AdsFilter.allowAds(true) || app.morphe.extension.youtube.settings.Settings.HIDE_SHOPPING_LINKS.get()) {
                    it.result = null
                }
            }
        }
    }

    // Hide ad views
    val adAttributionId = ResourceUtils.getIdIdentifier("ad_attribution")

    if (adAttributionId != 0) {
        XposedHelpers.findAndHookMethod(
            View::class.java.name,
            lpparam.classLoader,
            "findViewById",
            Int::class.java.name,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (param.args[0] == adAttributionId) {
                        (param.result as? View)?.let { view ->
                            AdsFilter.hideAdAttributionView(view)
                        }
                    }
                }
            })
    }

    runCatching {
        MiniplayerPaidPromotionLabelFingerprint.hookMethod {
            after { param ->
                val id = io.github.a092devs.nexfusion.morphe.resourceMappings["id", "modern_miniplayer_subtitle_text"]
                val root = (param.thisObject as? View)
                    ?: (param.args.firstOrNull() as? View)
                    ?: (param.result as? View)
                val label = root?.findViewById<View>(id)
                if (label != null) {
                    AdsFilter.hideMiniplayerPaidPromotionLabelView(label)
                }
            }
        }
    }

}
