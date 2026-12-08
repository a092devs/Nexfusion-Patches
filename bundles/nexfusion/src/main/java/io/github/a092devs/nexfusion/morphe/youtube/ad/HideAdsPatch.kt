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
    addOSNameHook(Endpoint.REEL) { osName ->
        AdsFilter.hideShortsAds(osName ?: "")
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

    XposedHelpers.findAndHookMethod(
        View::class.java.name,
        lpparam.classLoader,
        "findViewById",
        Int::class.java.name,
        object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (param.args[0] == adAttributionId) {
                    Logger.printDebug { "Hide Ad Attribution View" }
                    (param.result as? View)?.let { view ->
                        AdsFilter.hideAdAttributionView(view)
                    }
                }
            }
        })

    // Dynamic feed sponsored card and ad view suppressor
    val suppressedAdViews = java.util.Collections.synchronizedMap(java.util.WeakHashMap<View, Boolean>())

    fun isSponsoredText(text: CharSequence?): Boolean {
        if (text == null) return false
        val s = text.toString()
        return s.startsWith("Sponsored", ignoreCase = true) ||
            s.contains("Sponsored ·", ignoreCase = true) ||
            s.contains("Sponsored -", ignoreCase = true) ||
            s.contains("\nSponsored", ignoreCase = true) ||
            s.contains("· Ad ·", ignoreCase = true)
    }

    fun isExactAdBadgeText(text: CharSequence?): Boolean {
        if (text == null) return false
        val s = text.toString().trim()
        return s.equals("Sponsored", ignoreCase = true) ||
            s.equals("Promoted", ignoreCase = true) ||
            s.equals("Shop now", ignoreCase = true) ||
            s.equals("Visit site", ignoreCase = true)
    }

    fun hasAdDescendant(view: View, depth: Int = 0): Boolean {
        if (suppressedAdViews.containsKey(view)) return true
        if (isSponsoredText(view.contentDescription)) return true
        if (view is android.widget.TextView && isExactAdBadgeText(view.text)) return true
        if (depth >= 6 || view !is ViewGroup) return false
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i) ?: continue
            if (hasAdDescendant(child, depth + 1)) return true
        }
        return false
    }

    fun collapseCardView(card: View) {
        suppressedAdViews[card] = true
        card.visibility = View.GONE
        val lp = card.layoutParams
        if (lp != null && (lp.height != 0 || lp.width != 0)) {
            lp.height = 0
            lp.width = 0
            card.layoutParams = lp
        }
        if (card.height > 0 || card.width > 0) {
            card.layout(card.left, card.top, card.left, card.top)
        }
        val parentView = card.parent as? View
        parentView?.post { parentView.requestLayout() } ?: card.requestLayout()
    }

    fun hideSponsoredCardTree(view: View) {
        suppressedAdViews[view] = true
        var cur: View = view
        var parent = cur.parent
        while (parent is View) {
            val pName = parent.javaClass.name
            if (pName.endsWith("RecyclerView")) {
                collapseCardView(cur)
                return
            }
            if (pName.contains("ViewPager")) {
                break
            }
            cur = parent
            parent = cur.parent
        }
        view.visibility = View.GONE
        val lp = view.layoutParams
        if (lp != null && lp.height != 0) {
            lp.height = 0
            view.layoutParams = lp
        }
    }

    runCatching {
        XposedHelpers.findAndHookMethod(
            View::class.java.name,
            lpparam.classLoader,
            "setContentDescription",
            CharSequence::class.java.name,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (!AdsFilter.hideAds()) return
                    val view = param.thisObject as? View ?: return
                    if (isSponsoredText(view.contentDescription)) {
                        hideSponsoredCardTree(view)
                    }
                }
            }
        )
    }

    runCatching {
        XposedHelpers.findAndHookMethod(
            android.widget.TextView::class.java.name,
            lpparam.classLoader,
            "setText",
            CharSequence::class.java.name,
            android.widget.TextView.BufferType::class.java.name,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (!AdsFilter.hideAds()) return
                    val tv = param.thisObject as? android.widget.TextView ?: return
                    if (isExactAdBadgeText(tv.text)) {
                        hideSponsoredCardTree(tv)
                    }
                }
            }
        )
    }

    for (lmName in listOf(
        "android.support.v7.widget.RecyclerView\$LayoutManager",
        "androidx.recyclerview.widget.RecyclerView\$LayoutManager",
    )) {
        val lmClass = XposedHelpers.findClassIfExists(lmName, lpparam.classLoader) ?: continue
        for (m in listOf("measureChildWithMargins", "measureChild")) {
            runCatching {
                io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(
                    lmClass,
                    m,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (!AdsFilter.hideAds()) return
                            val child = param.args.firstOrNull() as? View ?: return
                            if (hasAdDescendant(child)) {
                                collapseCardView(child)
                                child.measure(
                                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
                                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
                                )
                                param.result = null
                            }
                        }
                    }
                )
            }
        }
        for (m in listOf("layoutDecoratedWithMargins", "layoutDecorated")) {
            runCatching {
                io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(
                    lmClass,
                    m,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (!AdsFilter.hideAds()) return
                            val child = param.args.firstOrNull() as? View ?: return
                            if (hasAdDescendant(child)) {
                                collapseCardView(child)
                                if (param.args.size >= 5) {
                                    param.args[3] = param.args[1]
                                    param.args[4] = param.args[2]
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    for (rvName in listOf(
        "android.support.v7.widget.RecyclerView",
        "androidx.recyclerview.widget.RecyclerView",
    )) {
        val rvClass = XposedHelpers.findClassIfExists(rvName, lpparam.classLoader) ?: continue
        runCatching {
            io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(
                rvClass,
                "onLayout",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (!AdsFilter.hideAds()) return
                        val rv = param.thisObject as? ViewGroup ?: return
                        for (i in 0 until rv.childCount) {
                            val child = rv.getChildAt(i) ?: continue
                            if (hasAdDescendant(child) && (child.height > 0 || child.visibility != View.GONE)) {
                                collapseCardView(child)
                            }
                        }
                    }
                }
            )
        }
    }

    runCatching {
        XposedHelpers.findAndHookMethod(
            ViewGroup::class.java.name,
            lpparam.classLoader,
            "addView",
            View::class.java.name,
            Int::class.javaPrimitiveType,
            ViewGroup.LayoutParams::class.java.name,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!AdsFilter.hideAds()) return
                    val child = param.args[0] as? View ?: return
                    if (isSponsoredText(child.contentDescription) || suppressedAdViews.containsKey(child)) {
                        child.visibility = View.GONE
                        val lp = param.args[2] as? ViewGroup.LayoutParams
                        if (lp != null) {
                            lp.height = 0
                        }
                    }
                }
            }
        )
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
