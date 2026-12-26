package io.github.a092devs.nexfusion.life360

import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch

/**
 * Debug sink.
 *
 * `Log.i` from a bundle never reaches logcat on this setup, and the app is not far enough along in
 * `Application.onCreate` for `currentApplication()` to be non-null, so both obvious channels are
 * dead. `PatcherLog.state` is the framework's own always-on, file-backed channel
 * (`files/nexfusion/nexfusion.log`), which we know works because the apply summary lands there.
 */
private fun dbg(msg: String) {
    io.github.a092devs.nexfusion.PatcherLog.state { "L360 $msg" }
}

/*
 * Unlock Platinum — Life360 26.48.0.
 *
 * Port of app/template/patches/life360/UnlockPremiumPatch.kt (Morphe, static dex rewrite) to the
 * NexFusion runtime hook model. Morphe cleared each method body and injected smali; here each hook
 * sets `param.result` in `before`, which makes the framework skip the original method entirely.
 * That is the same observable behaviour: callers never run the stock entitlement logic.
 *
 * What the stock code gates on:
 *   FeatureSetEntitlementManager  — the real decision layer (not isPremium). Forcing its boolean
 *                                   gates true and its numeric caps to MAX_VALUE opens Place Alerts,
 *                                   Location History, Driver Reports, Crime, SOS Dispatch, Disaster
 *                                   Response, Data Breach, Credit Monitoring, ID Theft, Roadside, Tile.
 *   DefaultMembershipUtil         — Kotlin lambdas that re-derive the same values above the manager.
 *                                   These must be patched too; the manager alone is not enough.
 *   CasperFeaturesCore            — server-delivered numeric/boolean flags per circle.
 *   Premium / PurchasedSkuInfo    — billing identity shown in the UI (cosmetic).
 *
 * This is a local entitlement bypass. Premium.availableFeatureSets is synced from Life360's backend;
 * the patches skip the decision layer rather than fabricating that data. Anything the server
 * re-validates still reads as free upstream.
 */

/** Numeric caps. Free tier gives a handful of alerts and no history; MAX_VALUE passes every check. */
private const val UNLIMITED = Int.MAX_VALUE

/** GPS tracker cap from the Morphe source (0x63). */
private const val GPS_TRACKERS = 99

/**
 * ID theft / stolen phone reimbursement ceiling.
 *
 * MembershipComparisonMatrixView.u() whitelists exactly two amounts — 25_000 and 1_000_000 —
 * and throws IllegalArgumentException for anything else, so this must stay one of those two.
 */
private const val REIMBURSEMENT_CENTS = 1_000_000

/** Fabricated billing identity used by the cosmetic SKU patches. */
private const val SYNTHETIC_SKU = "9"
private const val SYNTHETIC_PRODUCT_ID = "premium_4999_yearly_1"

/** Place-alert quota capped at MAX_VALUE rather than held as Unlimited. */
private const val PLACE_ALERT_CAP = 8_888

val UnlockPlatinum = patch(
    name = "Unlock Platinum",
    description = "Unlocks Life360 Platinum and every paid feature. Skips the local entitlement " +
        "decision layer; server-validated data still reads as free.",
    use = true,
) {
    dbg("UnlockPlatinum apply() entered, bundle build=2026-12-27-CADENCE-1S")

    // ------------------------------------------------------------------ resolved constants
    //
    // Everything below is looked up once, lazily, so a missing class degrades one feature
    // instead of killing the whole patch. The class names were verified present in the stock dex.

    val paymentState by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(
                XposedHelpers.findClass("com.life360.inapppurchase.PaymentState", classLoader),
                "PAID",
            )
        }.getOrNull()
    }

    val purchasePeriodAnnual by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(
                XposedHelpers.findClass(
                    "com.life360.model_store.base.localstore.room.premium.PurchasePeriod",
                    classLoader,
                ),
                "ANNUAL",
            )
        }.getOrNull()
    }

    val trialStateConverted by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(
                XposedHelpers.findClass("com.life360.inapppurchase.TrialState", classLoader),
                "CONVERTED",
            )
        }.getOrNull()
    }

    val tierTriple by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(
                XposedHelpers.findClass(
                    "com.life360.inapppurchase.MembershipTierExperience",
                    classLoader,
                ),
                "TRIPLE_TIER",
            )
        }.getOrNull()
    }

    /** iq60.PLATINUM — the entitlement enum used as the key of every per-SKU map. */
    val skuPlatinum by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(
                XposedHelpers.findClass("iq60", classLoader),
                "PLATINUM",
            )
        }.getOrNull()
    }

    /** The iq60 enum class itself, needed as a constructor parameter type. */
    val iq60Class by lazy {
        runCatching { XposedHelpers.findClass("iq60", classLoader) }.getOrNull()
    }

    /** h130.a — the "roadside assistance available" payload (Lh130; extends Li130;). */
    val roadsideAvailable by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(XposedHelpers.findClass("h130", classLoader), "a")
        }.getOrNull()
    }

    /** owz.a — the Tile device package (Lowz; implements Lqwz;). */
    val tilePackage by lazy {
        runCatching {
            XposedHelpers.getStaticObjectField(XposedHelpers.findClass("owz", classLoader), "a")
        }.getOrNull()
    }

    /** new ho10(cents, ewz.USD) — a reimbursement amount. */
    fun reimbursement(): Any? = runCatching {
        val ctor = XposedHelpers.findConstructorExact(
            XposedHelpers.findClass("ho10", classLoader),
            Int::class.javaPrimitiveType,
            XposedHelpers.findClass("ewz", classLoader),
        )
        ctor.newInstance(
            REIMBURSEMENT_CENTS,
            XposedHelpers.getStaticObjectField(
                XposedHelpers.findClass("ewz", classLoader),
                "USD",
            ),
        )
    }.getOrNull()

    /** new iwz(false) — SOS emergency dispatch is available, but the caller is not the victim. */
    fun sosDispatch(): Any? = runCatching {
        XposedHelpers.findConstructorExact(
            XposedHelpers.findClass("iwz", classLoader),
            Boolean::class.javaPrimitiveType,
        ).newInstance(false)
    }.getOrNull()

    /**
     * [PLACE_ALERT_CAP] as an sd3, rather than [td3.a] (Unlimited).
     *
     * The membership matrix pipes this through ((sd3) x).a; a plain int would ClassCastException.
     * Unlimited is legal here too, but Limited is the safer choice against any consumer that
     * assumes the quota is tractable arithmetic.
     */
    fun placeAlertCap(): Any? = runCatching {
        XposedHelpers.findConstructorExact(
            XposedHelpers.findClass("sd3", classLoader),
            Int::class.javaPrimitiveType,
        ).newInstance(PLACE_ALERT_CAP)
    }.getOrNull()

    /**
     * Single-entry LinkedHashMap keyed by iq60.PLATINUM.
     *
     * Must be a LinkedHashMap, not Collections.singletonMap: DefaultMembershipUtil casts these
     * results to LinkedHashMap explicitly and a SingletonMap throws ClassCastException.
     *
     * Only safe for the filler/active-SKU paths, which read exactly one key. Every consumer that
     * looks a map up *per tier* must use [tierMap] instead — see the crash note there.
     */
    fun platinumMap(value: Any?): Map<Any?, Any?> {
        val out = LinkedHashMap<Any?, Any?>(1)
        skuPlatinum?.let { out[it] = value }
        return out
    }

    /**
     * Every mapped tier, not just PLATINUM.
     *
     * This is the fix for the membership-tab crash. MembershipComparisonMatrixView builds its
     * columns from a fixed triple (SILVER, GOLD, PLATINUM) and does
     *
     *     view.w((ud3) map.get(iq60.SILVER))
     *
     * for each, then throws IllegalArgumentException("Unsupported place alerts null") when the
     * cast yields null. A PLATINUM-only map therefore renders one column and kills the app on
     * the next. Stock fills one entry per SKU in Premium.availableFeatureSets, so the map has to
     * cover the same ground; the extra PLATINUM key only widens coverage.
     *
     * Falls back to enumerate-by-name if the enum class cannot be reached, which keeps the
     * previous single-entry behaviour rather than crashing out of the whole patch.
     */
    fun tierMap(value: Any?): Map<Any?, Any?> {
        val out = LinkedHashMap<Any?, Any?>(16)
        val tiers = runCatching {
            val cls = XposedHelpers.findClass("iq60", classLoader)
            arrayOf("FREE", "SILVER", "GOLD", "PLATINUM", "LIFE360_PLUS", "DRIVER_PROTECT")
                .mapNotNull { XposedHelpers.getStaticObjectField(cls, it) }
        }.getOrDefault(emptyList())

        if (tiers.isEmpty()) return platinumMap(value)

        for (tier in tiers) {
            val skuId = runCatching {
                XposedHelpers.callStaticMethod(
                    XposedHelpers.findClass("vq60", classLoader),
                    "a",
                    tier,
                ) as? String
            }.getOrNull()
            // Stock keys this map by vq60.b(skuId), NOT by the enum constant. Anything that
            // re-resolves a tier through its SKU id has to find the same key.
            val key = runCatching {
                skuId?.let {
                    XposedHelpers.callStaticMethod(
                        XposedHelpers.findClass("vq60", classLoader),
                        "b",
                        it,
                    )
                }
            }.getOrNull() ?: tier
            out[key] = value
        }
        return out
    }

    /** Hook a fingerprint's method and replace its return value outright. */
    fun replaceReturn(fp: io.github.a092devs.nexfusion.morphe.Fingerprint, value: () -> Any?) {
        runCatching {
            fp.hookMethod {
                before { param -> param.result = value() }
            }
        }
    }

    // ------------------------------------------------- CircleFeatures.isPremium
    // Local DB model read by the map and the circle switcher. Stock returns
    // `skuId != null`; every circle now reads as premium.

    replaceReturn(CircleFeaturesIsPremiumFingerprint) { true }

    // ------------------------------------- FeatureSetEntitlementManager boolean gates
    // The actual decision layer. These six cover Place Alerts, Location History, Driver
    // Reports, Crime, SOS, Disaster Response, Data Breach, Credit Monitoring, Tile.

    listOf(
        FeatureSetIsAvailableFingerprint,
        FeatureSetIsEnabledForAnyCircleFingerprint,
        FeatureSetIsEnabledForCircleFingerprint,
        FeatureSetIsOnVictimOnlyCollisionDispatchAvailableFingerprint,
        FeatureSetIsOnVictimOnlyPremiumSosAvailableFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { true }
    }

    // -------------------------------------- FeatureSetEntitlementManager numeric caps

    replaceReturn(FeatureSetResolveGpsTrackerForCircleFingerprint) { GPS_TRACKERS }
    replaceReturn(FeatureSetResolveLocationHistoryForCircleFingerprint) { UNLIMITED }
    replaceReturn(FeatureSetResolvePlaceAlertsForCircleFingerprint) { UNLIMITED }

    // --------------------------------------------- Kotlin lambdas above the manager
    // DefaultMembershipUtil re-derives the same numbers in map(...) and combine(...) blocks.
    // Patching only the manager leaves these returning the free-tier values.

    listOf(
        DefaultResolveLocationHistoryForCircleValueFingerprint,
        DefaultResolvePlaceAlertsForCircleValueFingerprint,
        PremiumCircleResolvePlaceAlertsForCircleValueFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { UNLIMITED }
    }

    // ---------------------------------------------------------- per-SKU maps
    //
    // These are read per tier (map.get(iq60.SILVER), .get(iq60.GOLD), ...) by the membership
    // matrix, so they need tierMap's full coverage. platinumMap would leave those lookups null.

    listOf(
        FeatureSetResolveLocationHistoryPerSkusFingerprint,
        DefaultResolveLocationHistoryPerSkusValueFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { tierMap(UNLIMITED) }
    }

    replaceReturn(FeatureSetIsAvailableForPerSkusFingerprint) { tierMap(true) }

    // resolvePlaceAlertsPerSkus is Map<iq60, ud3>, not Map<iq60, Integer>. The value must be an
    // sd3 instance (the matrix casts to sd3 and reads .a) - a bare int throws ClassCastException.
    listOf(
        FeatureSetResolvePlaceAlertsPerSkusFingerprint,
        DefaultResolvePlaceAlertsPerSkusValueFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { tierMap(placeAlertCap()) }
    }

    listOf(
        FeatureSetResolveIdTheftReimbursementPerSkusFingerprint,
        FeatureSetResolveStolenPhoneReimbursementPerSkusFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { tierMap(reimbursement()) }
    }

    replaceReturn(FeatureSetResolveRoadsideAssistancePerSkusFingerprint) {
        tierMap(roadsideAvailable)
    }

    replaceReturn(FeatureSetSkuTileClassicFulfillmentsFingerprint) { tierMap(tilePackage) }

    // ------------------------------------------- per-circle object returns (reimbursements)

    listOf(
        FeatureSetResolveIdTheftReimbursementForCircleFingerprint,
        FeatureSetResolveStolenPhoneReimbursementForCircleFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { reimbursement() }
    }

    replaceReturn(FeatureSetResolveRoadsideAssistanceForCircleFingerprint) { roadsideAvailable }
    replaceReturn(FeatureSetResolveSosEmergencyDispatchForCircleFingerprint) { sosDispatch() }
    replaceReturn(FeatureSetResolveTileDevicePackageForCircleFingerprint) { tilePackage }

    // ------------------------------------------------ active SKU resolution
    // getActiveSkuOrFree / getActiveMappedSkuOrFree collapse "no purchase" into iq60.FREE.
    // Force PLATINUM so every screen that asks "what tier is this circle" sees the top tier.

    listOf(
        DefaultActiveMappedSkuOrFreeFingerprint,
        DefaultActiveSkuOrFreeFingerprint,
        PremiumCircleActiveMappedSkuOrFreeFingerprint,
    ).forEach { fp ->
        replaceReturn(fp) { skuPlatinum }
    }

    // ------------------------------------------------ the paywall boolean
    //
    // userHasPremiumCircle is the single decision every upsell screen consults. Stock derives it
    // from Premium.circleFeatureSetInfo, a map synced from Life360's backend; on an account that
    // never subscribed it is empty, so the app keeps offering a trial no matter how many feature
    // caps above are open. Both halves have to be forced: the manager method and the Kotlin lambda
    // that DefaultMembershipUtil funnels the premium stream through.

    replaceReturn(FeatureSetUserHasPremiumCircleFingerprint) { true }
    replaceReturn(DefaultUserHasPremiumCircleValueFingerprint) { java.lang.Boolean.TRUE }

    // isActiveCircleFree — false, because the circle is now paid.
    replaceReturn(DefaultIsActiveCircleFreeFingerprint) { false }

    // ------------------------------------------- membership tab CTA
    //
    // Everything above flips the entitlement layer, but the Membership tab still drew
    // "Start free trial" because its view model derives the page state independently:
    //
    //   pwr.setMembershipState(i1s state) does
    //       if (state is h1s && state.a) { show "you're subscribed" } else { show the CTA }
    //
    // where h1s.a is "the selected SKU is the one this circle already bought". The screen
    // pre-selects GOLD while the active tier is now PLATINUM, so state.a is always false and
    // the trial CTA wins regardless of which entitlement methods return true.
    //
    // Rewriting the argument keeps the view's own layout logic intact; it just feeds it a
    // state that says the displayed tier is already owned.

    val membershipHookResult = runCatching {
        MembershipTabSetMembershipStateFingerprint.hookMethod {
            before { param ->
                val state = param.args[0]
                dbg("setMembershipState fired state=${state?.javaClass?.name}")
                if (state != null) {
                    val premiumCircle = runCatching {
                        XposedHelpers.findClass("h1s", classLoader)
                    }.getOrNull()
                    val tierClass = iq60Class
                    if (premiumCircle != null && tierClass != null) {
                        // Keep the tier the screen currently has selected (`h1s.b`) and only flip the
                        // "already purchased" boolean: rewriting the tier too would desync the tab
                        // strip from the card below it.
                        val selectedSku = runCatching {
                            XposedHelpers.getObjectField(state, "b")
                        }.getOrNull() ?: skuPlatinum

                        val owned = runCatching {
                            XposedHelpers.findConstructorExact(
                                premiumCircle,
                                tierClass,
                                Boolean::class.javaPrimitiveType,
                            ).newInstance(selectedSku, true)
                        }.getOrNull()
                        dbg(
                            "setMembershipState: in=${state.javaClass.simpleName} " +
                                "sku=$selectedSku rewritten=${owned != null}",
                        )
                        if (owned != null) param.args[0] = owned
                    }
                }
            }
        }
    }
    dbg("membership hook result=${membershipHookResult.exceptionOrNull()?.toString() ?: "OK"}")

    // ------------------------------------------------- CTA suppression (id-based)
    //
    // The Membership tab on 26.48.0 never calls `setMembershipState`, so the trial strip keeps its
    // XML-default visibility no matter what the entitlement hooks return. `pwr.setFooterPrice` is
    // the method that actually repaints that strip ("7 day trial then billed automatically
    // $19.99/mo/month"), confirmed on-device, which makes it the correct anchor.
    //
    // Both the strip and the yellow button live in `membership_carousel_view.xml`, so they are
    // resolved by resource name here rather than by obfuscated field letters (which shift between
    // releases and silently no-op).

    fun scrubCta(root: android.view.View?) {
        root ?: return
        val res = root.resources
        fun id(name: String): Int = runCatching {
            res.getIdentifier(name, "id", root.context.packageName)
        }.getOrDefault(0)

        fun hide(name: String) {
            val i = id(name)
            if (i == 0) return
            runCatching {
                root.findViewById<android.view.View>(i)?.visibility = android.view.View.GONE
            }
        }

        fun show(name: String, label: String?) {
            val i = id(name)
            if (i == 0) return
            runCatching {
                val tv = root.findViewById<android.view.View>(i) ?: return@runCatching
                tv.visibility = android.view.View.VISIBLE
                if (label != null && tv is android.widget.TextView && tv.text.isNullOrBlank()) {
                    tv.text = label
                }
            }
        }

        // Yellow "Start free trial" bar + the trial/price line above it.
        hide("start_free_trial_button")
        hide("tryForFreeUpdatedContainer")
        hide("tryForFreeUpdatedLine1")
        hide("tryForFreeUpdatedLine2")
        hide("footerWithdrawalDisclosure")

        // Replacement label so the footer is not just empty space.
        show("your_membership_group", null)
        show("your_membership_text", "Platinum membership")
    }

    // Primary anchor: runs on every carousel page change, so the scrub survives re-inflation.
    runCatching {
        MembershipTabSetFooterPriceFingerprint.hookMethod {
            after { param ->
                val view = param.thisObject as? android.view.View ?: return@after
                scrubCta(view)
                // Second pass once the view body's own work has settled.
                view.post { scrubCta(view) }
                dbg("setFooterPrice: CTA scrub applied")
            }
        }
    }.onFailure { dbg("setFooterPrice hook failed: $it") }

    // Backup anchor: cheap, idempotent, covers the case where the footer is never repainted.
    runCatching {
        MembershipTabOnAttachedFingerprint.hookMethod {
            after { param ->
                val view = param.thisObject as? android.view.View ?: return@after
                scrubCta(view)
                view.post { scrubCta(view) }
                dbg("pwr.onAttachedToWindow: CTA scrub applied")
            }
        }
    }.onFailure { dbg("pwr.onAttachedToWindow hook failed: $it") }

    // ------------------------------------------------ PurchasedSkuInfo (cosmetic)

    listOf(
        PurchasedSkuInfoGetSkuFingerprint,
        PurchasedSkuInfoEntityGetProductIdFingerprint,
        PurchasedSkuInfoGetProductIdFingerprint,
        PremiumSkuForCircleFingerprint,
        PremiumGetSkuForProductIdFingerprint,
    ).forEach { fp ->
        val isProductId = fp === PurchasedSkuInfoGetProductIdFingerprint ||
            fp === PurchasedSkuInfoEntityGetProductIdFingerprint
        replaceReturn(fp) { if (isProductId) SYNTHETIC_PRODUCT_ID else SYNTHETIC_SKU }
    }

    replaceReturn(PurchasedSkuInfoGetPeriodFingerprint) { purchasePeriodAnnual }
    replaceReturn(PurchasedSkuInfoGetPaymentStateFingerprint) { paymentState }
    replaceReturn(PremiumPaymentStateForCircleFingerprint) { paymentState }
    replaceReturn(PremiumMembershipTierExperienceFingerprint) { tierTriple }

    // Premium.skuInfoForCircle builds a full PurchasedSkuInfo. 26.45.0 widened the constructor
    // to 12 params; all of them verified against the stock smali.
    runCatching {
        PremiumSkuInfoForCircleFingerprint.hookMethod {
            before { param ->
                val circleId = param.args[0] as? String
                val built = runCatching {
                    XposedHelpers.findConstructorExact(
                        XposedHelpers.findClass(
                            "com.life360.inapppurchase.PurchasedSkuInfo",
                            classLoader,
                        ),
                        String::class.java, // sku
                        String::class.java, // productId
                        String::class.java, // purchaseType
                        XposedHelpers.findClass(
                            "com.life360.model_store.base.localstore.room.premium.PurchasePeriod",
                            classLoader,
                        ),
                        String::class.java, // ownerId
                        String::class.java, // purchaseTimeSeconds
                        String::class.java, // nextBillingTimeSeconds
                        XposedHelpers.findClass("com.life360.inapppurchase.PaymentState", classLoader),
                        XposedHelpers.findClass("com.life360.inapppurchase.TrialState", classLoader),
                        String::class.java, // autoRenewingDisabledSeconds
                        String::class.java, // userCanModify
                        String::class.java, // firstChargeTimeSeconds
                    ).newInstance(
                        SYNTHETIC_SKU,
                        SYNTHETIC_PRODUCT_ID,
                        "google_play",
                        purchasePeriodAnnual,
                        circleId,
                        "1752019200",
                        "1893456000",
                        paymentState,
                        trialStateConverted,
                        null,
                        null,
                        null,
                    )
                }.getOrNull()
                if (built != null) param.result = built
            }
        }
    }

    // ------------------------------------------- Premium prices / trials / SKU set

    runCatching {
        PremiumPricesForSkuFingerprint.hookMethod {
            before { param ->
                val prices = runCatching {
                    XposedHelpers.findConstructorExact(
                        XposedHelpers.findClass("com.life360.inapppurchase.Prices", classLoader),
                        Double::class.javaPrimitiveType,
                        Double::class.javaPrimitiveType,
                        String::class.java,
                        String::class.java,
                        String::class.java,
                    ).newInstance(19.99, 49.99, "$19.99/mo", "$49.99/yr", "USD")
                }.getOrNull()
                if (prices != null) param.result = prices
            }
        }
    }

    replaceReturn(PremiumTrialForSkuFingerprint) { 7 }

    runCatching {
        PremiumGetAvailableSkusFingerprint.hookMethod {
            before { param -> param.result = linkedSetOf(SYNTHETIC_SKU) }
        }
    }

    // availableProductsForSku — the product-id lists the Play billing flow reads.
    runCatching {
        PremiumAvailableProductsForSkuFingerprint.hookMethod {
            before { param ->
                val products = runCatching {
                    XposedHelpers.findConstructorExact(
                        XposedHelpers.findClass(
                            "com.life360.inapppurchase.AvailableProductIds",
                            classLoader,
                        ),
                        List::class.java,
                        List::class.java,
                        Boolean::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType,
                        List::class.java,
                        List::class.java,
                        Integer::class.java,
                        Integer::class.java,
                    ).newInstance(
                        listOf("premium_4999_monthly_1"),
                        listOf(SYNTHETIC_PRODUCT_ID),
                        true,
                        true,
                        listOf("premium_4999_monthly_1"),
                        listOf(SYNTHETIC_PRODUCT_ID),
                        0,
                        0,
                    )
                }.getOrNull()
                if (products != null) param.result = products
            }
        }
    }

    // ------------------------------------------------ CasperFeaturesCore server flags
    //
    // The previous version of this block was the reason ads survived:
    //
    //     replaceReturn(FeaturesAccessGetIntFingerprint) { UNLIMITED }
    //     replaceReturn(FeaturesAccessIsEnabledFingerprint) { true }
    //
    // `CasperFeaturesCore.getFlag(String)` returns 0 for unknown names, and it is the generic
    // "how many of X" accessor. Returning Int.MAX_VALUE for *every* key also answered ad
    // frequency / minimum-account-age style keys with MAX_VALUE, and `isFeatureRecognized` was
    // only ever a "does this name exist" lookup. Neither hook was actually the ad gate, so the
    // engine kept running. Numeric caps are name-scoped now.

    listOf(
        FeaturesAccessGetIntForCircleFingerprint,
        FeaturesAccessGetIntFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    val name = param.args?.firstOrNull() as? String ?: return@before
                    // Ad frequency / eligibility keys are thresholds, not quotas. Leaving them
                    // untouched is what keeps the engine from being force-enabled.
                    if (!name.contains("ad", ignoreCase = true)) {
                        param.result = UNLIMITED
                    }
                }
            }
        }
    }

    replaceReturn(FeaturesAccessIsEnabledFingerprint) { true }

    // ------------------------------------------------------------ Ad engine kill
    //
    // Every `AdsGateFlag` (ads_enabled, ad_placement_enabled, fluent_ads_enabled,
    // isadvertisementsavailableforpremiumcircle, ad_banner_in_polaris_focus_mode_enabled)
    // is a `GateFlag : fi4 : ek40 : zmh`, and all of them are read through
    // `erh.E(flag, kvf, lvf, 7)` -> `unh.e(flag, kvf, lvf, llf.a)`.
    // Overriding that single evaluator for ad flag names switches the engine off without
    // depending on any per-flag class shape, and without touching unrelated gates.

    val adFlags = setOf(
        "ads_enabled",
        "ad_placement_enabled",
        "fluent_ads_enabled",
        "isadvertisementsavailableforpremiumcircle",
        "ad_banner_in_polaris_focus_mode_enabled",
    )

    runCatching {
        FlagValueEvalFingerprint.hookMethod {
            before { param ->
                val flag = param.args?.firstOrNull() ?: return@before
                val name = runCatching {
                    XposedHelpers.callMethod(flag, "getName") as? String
                }.getOrNull() ?: return@before
                if (name in adFlags) param.result = java.lang.Boolean.FALSE
            }
        }
    }

    // Premium entitlement flag becomes recognizable while the engine is being asked
    // "is this a premium circle" - `AdsAvailableForPremiumCircles` is checked with a plain
    // `!erh.E(...)` in e40.f(), and the flag override above already answers false for it.

    // ------------------------------------- GPS / location update cadence (Platinum perk)
    //
    // Faster location updates are not a feature-set flag. They resolve through
    //   UserContextAttribute.IS_ENTITLED_FASTER_LOCATION_UPDATES
    //     -> ReactiveUserContextState.isEntitledFasterLocationUpdates()
    //          -> pref "is_in_premium_circle"
    // and that pref is only refreshed by the premium-state writer, so it can sit stale at
    // false and keep the slow cadence. Force the getter instead of the pref so every reader
    // (Statsig context, location retention in b3g.a) agrees.

    runCatching {
        val reactiveState = XposedHelpers.findClass(
            "com.life360.android.settings.features.internal.contextProvider.ReactiveUserContextState",
            classLoader,
        )
        XposedHelpers.findAndHookMethod(
            reactiveState,
            "isEntitledFasterLocationUpdates",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    param.result = java.lang.Boolean.TRUE
                }
            },
        )
    }

    // `too0.a` is the process-wide premium boolean the location-history retention path
    // (b3g.a -> too0.b()) reads to pick its 30-day vs 2-day window.
    runCatching {
        val premiumFlag = XposedHelpers.findClass("too0", classLoader)
        XposedHelpers.setStaticObjectField(premiumFlag, "a", java.lang.Boolean.TRUE)
    }

    // ------------------------------------------- Faster location updates (actual cadence)
    //
    // The entitlement getter above only says "you may". The cadence itself is decided one layer
    // down, in the Sentiance fusion SDK, at a single chokepoint:
    //
    //   com.sentiance.sdk.location.e.a(J, Long):LocationRequest
    //     LocationRequest.create()
    //       .setInterval(intervalMs)          <- the value every caller passes
    //       .setFastestInterval(intervalMs)
    //       .setPriority(100)                 <- PRIORITY_HIGH_ACCURACY
    //
    // Forcing the getter alone never changed anything observable because that builder still ran
    // with its own stock interval. Clamp the two setters instead: whatever the app asks for, the
    // request that reaches the OS is 1 s. `LocationRequest` is a system-framework value object, so
    // the setter args are rewritten in `before` and the stock method still runs - the object keeps
    // a consistent internal state (isFastestIntervalExplicitlySet stays true, hashCode stays sane).
    //
    // 1000 ms is the floor FusedLocationProvider enforces on Android 12+; asking for less just
    // gets clamped back up, so there is no reason to go lower.

    val fastestMs = 1_000L

    runCatching {
        val request = XposedHelpers.findClass(
            "com.google.android.gms.location.LocationRequest",
            classLoader,
        )

        for (setter in arrayOf("setInterval", "setFastestInterval", "setIntervalMillis")) {
            runCatching {
                XposedHelpers.findAndHookMethod(
                    request,
                    setter,
                    Long::class.javaPrimitiveType,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val requested = param.args[0] as? Long ?: return
                            if (requested > fastestMs) param.args[0] = fastestMs
                        }
                    },
                )
            }
        }

        // Belt and braces: some SDK paths read the interval back out of an already-built request
        // (Sentiance's own duration accounting, and the Life360 battery heuristics). Clamp the
        // getters too so those readers agree with what was actually requested.
        for (getter in arrayOf(
            "getInterval",
            "getFastestInterval",
            "getIntervalMillis",
            "getMinUpdateIntervalMillis",
        )) {
            runCatching {
                XposedHelpers.findAndHookMethod(
                    request,
                    getter,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val current = param.result as? Long ?: return
                            if (current > fastestMs) param.result = fastestMs
                        }
                    },
                )
            }
        }

        dbg("faster-location: LocationRequest interval clamped to $fastestMs ms")
    }
}
