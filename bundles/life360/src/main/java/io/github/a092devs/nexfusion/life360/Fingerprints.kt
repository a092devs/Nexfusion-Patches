package io.github.a092devs.nexfusion.life360

import io.github.a092devs.nexfusion.morphe.Fingerprint

/*
 * Fingerprints for Life360 26.48.0 (com.life360.android.safetymapd, versionCode 2966390).
 *
 * Every entry mirrors app/template/patches/life360/Fingerprints.kt in morphe-life360 one to one.
 * The classes are not obfuscated, so an exact definingClass + name + returnType + parameters match
 * is unique; no opcode filters are needed. Verified against the 11-dex stock APK: all 48 resolve.
 */

// ---------------------------------------------------------------- CircleFeatures

internal object CircleFeaturesIsPremiumFingerprint : Fingerprint(
    definingClass = "Lcom/life360/model_store/base/localstore/CircleFeatures;",
    name = "isPremium",
    returnType = "Z",
    parameters = listOf(),
)

// ------------------------------------------------- FeatureSetEntitlementManager booleans

internal object FeatureSetIsAvailableFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "isAvailable",
    returnType = "Z",
    parameters = listOf(
        "Lu2h;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

internal object FeatureSetIsEnabledForAnyCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "isEnabledForAnyCircle",
    returnType = "Z",
    parameters = listOf(
        "Lu2h;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

internal object FeatureSetIsEnabledForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "isEnabledForCircle",
    returnType = "Z",
    parameters = listOf(
        "Lu2h;",
        "Ljava/lang/String;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

internal object FeatureSetIsOnVictimOnlyCollisionDispatchAvailableFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "isOnVictimOnlyCollisionDispatchAvailable",
    returnType = "Z",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetIsOnVictimOnlyPremiumSosAvailableFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "isOnVictimOnlyPremiumSosAvailable",
    returnType = "Z",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

// ------------------------------------------------ FeatureSetEntitlementManager numeric limits

internal object FeatureSetResolveGpsTrackerForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveGpsTrackerForCircle",
    returnType = "I",
    parameters = listOf(
        "Ljava/lang/String;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

internal object FeatureSetResolveLocationHistoryForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveLocationHistoryForCircle",
    returnType = "I",
    parameters = listOf(
        "Ljava/lang/String;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

internal object FeatureSetResolvePlaceAlertsForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolvePlaceAlertsForCircle",
    returnType = "I",
    parameters = listOf(
        "Ljava/lang/String;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

// ------------------------------------------------ FeatureSetEntitlementManager per-SKU maps

internal object FeatureSetResolveLocationHistoryPerSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveLocationHistoryPerSkus",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetIsAvailableForPerSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "isAvailableForPerSkus",
    returnType = "Ljava/util/Map;",
    parameters = listOf(
        "Lu2h;",
        "Lcom/life360/inapppurchase/Premium;",
    ),
)

internal object FeatureSetResolvePlaceAlertsPerSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolvePlaceAlertsPerSkus",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

// ------------------------------------------- FeatureSetEntitlementManager object returns

internal object FeatureSetResolveIdTheftReimbursementForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveIdTheftReimbursementForCircle",
    returnType = "Lho10;",
    parameters = listOf("Ljava/lang/String;", "Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveStolenPhoneReimbursementForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveStolenPhoneReimbursementForCircle",
    returnType = "Lho10;",
    parameters = listOf("Ljava/lang/String;", "Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveRoadsideAssistanceForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveRoadsideAssistanceForCircle",
    returnType = "Li130;",
    parameters = listOf("Ljava/lang/String;", "Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveSosEmergencyDispatchForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveSosEmergencyDispatchForCircle",
    returnType = "Ljwz;",
    parameters = listOf("Ljava/lang/String;", "Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveTileDevicePackageForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveTileDevicePackageForCircle",
    returnType = "Lqwz;",
    parameters = listOf("Ljava/lang/String;", "Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveIdTheftReimbursementPerSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveIdTheftReimbursementPerSkus",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveStolenPhoneReimbursementPerSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveStolenPhoneReimbursementPerSkus",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetResolveRoadsideAssistancePerSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "resolveRoadsideAssistancePerSkus",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

internal object FeatureSetSkuTileClassicFulfillmentsFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "skuTileClassicFulfillments",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

// ------------------------------------------------------- DefaultMembershipUtil lambdas

internal object DefaultResolveLocationHistoryForCircleValueFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil;",
    name = "resolveLocationHistoryForCircle\$lambda\$1",
    returnType = "Ljava/lang/Integer;",
    parameters = listOf("Lkotlin/jvm/functions/Function2;", "Ljava/lang/Object;", "Ljava/lang/Object;"),
)

internal object DefaultResolveLocationHistoryPerSkusValueFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil;",
    name = "resolveLocationHistoryPerSkus\$lambda\$1",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lkotlin/jvm/functions/Function1;", "Ljava/lang/Object;"),
)

internal object DefaultResolvePlaceAlertsForCircleValueFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil;",
    name = "resolvePlaceAlertsForCircle\$lambda\$2",
    returnType = "Ljava/lang/Integer;",
    parameters = listOf("Lkotlin/jvm/functions/Function2;", "Ljava/lang/Object;", "Ljava/lang/Object;"),
)

internal object DefaultResolvePlaceAlertsPerSkusValueFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil;",
    name = "resolvePlaceAlertsPerSkus\$lambda\$1",
    returnType = "Ljava/util/Map;",
    parameters = listOf("Lkotlin/jvm/functions/Function1;", "Ljava/lang/Object;"),
)

internal object PremiumCircleResolvePlaceAlertsForCircleValueFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/PremiumCircleUtilImpl;",
    name = "resolvePlaceAlertsForCircle\$lambda\$1",
    returnType = "Ljava/lang/Integer;",
    parameters = listOf("Lkotlin/jvm/functions/Function2;", "Ljava/lang/Object;", "Ljava/lang/Object;"),
)

/*
 * The active-SKU lambdas, 26.48.0 verification notes.
 *
 * These were aimed at `getActiveSkuOrFree$lambda$0(Function1, Object)` and friends. Those
 * synthetic bridges DO exist in DefaultMembershipUtil, but nothing invokes them — the flow is
 * wired to the anonymous `$1` class instead:
 *
 *   getActiveSkuOrFree()      -> new a1v(getActiveCircleSku(), DefaultMembershipUtil$getActiveSkuOrFree$1.INSTANCE)
 *   getActiveMappedSkuOrFree() -> ... DefaultMembershipUtil$getActiveMappedSkuOrFree$1 ...
 *   isActiveCircleFree()      -> ... DefaultMembershipUtil$isActiveCircleFree$1 ...
 *
 * `isActiveCircleFree$lambda$0` does not exist at all in the stock dex, so that hook always threw
 * FingerprintNotFoundException into a runCatching{} and was swallowed. The dead-code hooks are
 * the reason the paywall survived while the numeric caps worked: the manager caps are called
 * directly, the active-SKU path never was.
 *
 * Each `$1` is a Function1<Optional<iq60>, iq60> (or Optional<Boolean>) whose entire body is
 * `it.orElse(<free default>)` — so returning the wanted value from `invoke` is the whole fix.
 */
internal object DefaultActiveMappedSkuOrFreeFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil\$getActiveMappedSkuOrFree\$1;",
    name = "invoke",
    returnType = "Liq60;",
    parameters = listOf("Ljava/util/Optional;"),
)

internal object DefaultActiveSkuOrFreeFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil\$getActiveSkuOrFree\$1;",
    name = "invoke",
    returnType = "Liq60;",
    parameters = listOf("Ljava/util/Optional;"),
)

internal object DefaultIsActiveCircleFreeFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil\$isActiveCircleFree\$1;",
    name = "invoke",
    returnType = "Ljava/lang/Boolean;",
    parameters = listOf("Ljava/util/Optional;"),
)

internal object PremiumCircleActiveMappedSkuOrFreeFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/PremiumCircleUtilImpl\$getActiveMappedSkuOrFree\$1;",
    name = "invoke",
    returnType = "Liq60;",
    parameters = listOf("Ljava/util/Optional;"),
)

// The membership tab binds its CTA from this one call. The state is either
// g1s (FreeCircle) or h1s(selectedSku, selectedSkuIsPurchased); h1s.a == false is
// exactly what shows "Start free trial". See setMembershipState in pwr.smali.
internal object MembershipTabSetMembershipStateFingerprint : Fingerprint(
    definingClass = "Lpwr;",
    name = "setMembershipState",
    returnType = "V",
    parameters = listOf("Li1s;"),
)

/**
 * `pwr.setFooterPrice(wgi)` paints the trial strip under the comparison matrix
 * ("7 day trial then billed automatically $19.99/mo/month"). It runs on every
 * carousel page change, which makes it the reliable place to suppress the CTA.
 */
internal object MembershipTabSetFooterPriceFingerprint : Fingerprint(
    definingClass = "Lpwr;",
    name = "setFooterPrice",
    returnType = "V",
    parameters = listOf("Lwgi;"),
)

/**
 * `pwr.onAttachedToWindow()` is the reliable anchor: the Membership tab inflates `pwr` and attaches
 * it, but never calls `setMembershipState` on this build (the state is driven by `setCarouselState`
 * from a different pipeline). After attach we hide the CTA strip (`R` = start_free_trial_button,
 * `O` = tryForFreeUpdatedContainer) and show the "your membership" label (`C`).
 */
internal object MembershipTabOnAttachedFingerprint : Fingerprint(
    definingClass = "Lpwr;",
    name = "onAttachedToWindow",
    returnType = "V",
    parameters = emptyList(),
)

// ------------------------------------------------------------- PurchasedSkuInfo

internal object PurchasedSkuInfoGetSkuFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/PurchasedSkuInfo;",
    name = "getSku",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
)

internal object PurchasedSkuInfoGetProductIdFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/PurchasedSkuInfo;",
    name = "getProductId",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
)

internal object PurchasedSkuInfoGetPeriodFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/PurchasedSkuInfo;",
    name = "getPeriod",
    returnType = "Lcom/life360/model_store/base/localstore/room/premium/PurchasePeriod;",
    parameters = listOf(),
)

internal object PurchasedSkuInfoGetPaymentStateFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/PurchasedSkuInfo;",
    name = "getPaymentState",
    returnType = "Lcom/life360/inapppurchase/PaymentState;",
    parameters = listOf(),
)

internal object PurchasedSkuInfoEntityGetProductIdFingerprint : Fingerprint(
    definingClass = "Lcom/life360/model_store/base/localstore/premium/PurchasedSkuInfoEntity;",
    name = "getProductId",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
)

// ------------------------------------------------------------------- Premium

internal object PremiumSkuInfoForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "skuInfoForCircle",
    returnType = "Lcom/life360/inapppurchase/PurchasedSkuInfo;",
    parameters = listOf("Ljava/lang/String;"),
)

internal object PremiumSkuForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "skuForCircle",
    returnType = "Ljava/lang/String;",
    parameters = listOf("Ljava/lang/String;"),
)

internal object PremiumPaymentStateForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "paymentStateForCircle",
    returnType = "Lcom/life360/inapppurchase/PaymentState;",
    parameters = listOf("Ljava/lang/String;"),
)

internal object PremiumAvailableProductsForSkuFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "availableProductsForSku",
    returnType = "Lcom/life360/inapppurchase/AvailableProductIds;",
    parameters = listOf("Ljava/lang/String;"),
)

internal object PremiumGetSkuForProductIdFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "getSkuForProductId",
    returnType = "Ljava/lang/String;",
    parameters = listOf("Ljava/lang/String;"),
)

/**
 * `FeatureSetEntitlementManager.userHasPremiumCircle(Premium)` — the whole paywall in one boolean.
 *
 * Stock returns `!circleFeatureSetInfo.skuIds.isEmpty()`. That map is synced from Life360's
 * backend, so on an account that has never subscribed it is empty and the app renders the
 * "Start free trial" upsell even when every *feature* gate below it has been forced open
 * (which is exactly what we saw: 9999 place alerts on all three tiers, still showing a trial CTA).
 *
 * Every paywall branch — the Membership tab, the map chrome, the circle switcher, the
 * `userHasPremiumCircle()` / `userHasPremiumCircleAsFlow()` flows that DefaultMembershipUtil
 * exposes on MembershipUtil — funnels through this one method.
 */
internal object FeatureSetUserHasPremiumCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/FeatureSetEntitlementManager;",
    name = "userHasPremiumCircle",
    returnType = "Z",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

/**
 * `DefaultMembershipUtil$userHasPremiumCircle$1.invoke(Premium)` — the Kotlin lambda that maps the
 * premium stream through the manager above. It is a separate class with its own `invoke`, so
 * hooking the manager alone does not stop this path from re-deriving the same answer.
 */
internal object DefaultUserHasPremiumCircleValueFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/DefaultMembershipUtil\$userHasPremiumCircle\$1;",
    name = "invoke",
    returnType = "Ljava/lang/Boolean;",
    parameters = listOf("Lcom/life360/inapppurchase/Premium;"),
)

internal object PremiumPricesForSkuFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "pricesForSku",
    returnType = "Lcom/life360/inapppurchase/Prices;",
    parameters = listOf("Ljava/lang/String;"),
)

internal object PremiumTrialForSkuFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "trialForSku",
    returnType = "Ljava/lang/Integer;",
    parameters = listOf("Ljava/lang/String;"),
)

internal object PremiumGetAvailableSkusFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "getAvailableSkus\$inapppurchase",
    returnType = "Ljava/util/Set;",
    parameters = listOf(),
)

internal object PremiumMembershipTierExperienceFingerprint : Fingerprint(
    definingClass = "Lcom/life360/inapppurchase/Premium;",
    name = "membershipTierExperience",
    returnType = "Lcom/life360/inapppurchase/MembershipTierExperience;",
    parameters = listOf(),
)

// ---------------------------------------------------------- CasperFeaturesCore

internal object FeaturesAccessGetIntForCircleFingerprint : Fingerprint(
    definingClass = "Lcom/life360/android/settings/features/internal/CasperFeaturesCore;",
    name = "getFlag",
    returnType = "I",
    parameters = listOf("Ljava/lang/String;"),
)

internal object FeaturesAccessGetIntFingerprint : Fingerprint(
    definingClass = "Lcom/life360/android/settings/features/internal/CasperFeaturesCore;",
    name = "getFlag",
    returnType = "I",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;"),
)

internal object FeaturesAccessIsEnabledFingerprint : Fingerprint(
    definingClass = "Lcom/life360/android/settings/features/internal/CasperFeaturesCore;",
    name = "isFeatureRecognized",
    returnType = "Z",
    parameters = listOf("Ljava/lang/String;"),
)

/**
 * Universal boolean flag evaluator. Every `GateFlag` (including the whole `AdsGateFlag`
 * family) is read through the two-arg overload
 * `erh.E(flag, kvf = jvf.a, lvf = new lvf(false, 0, 3))`, which forwards to
 * `unh.e(flag, kvf, lvf, llf.a)`. That is the single choke point for server-side
 * booleans, so gating it covers ads, previews and every other kill switch at once.
 */
internal object FlagValueEvalFingerprint : Fingerprint(
    definingClass = "Lunh;",
    name = "e",
    returnType = "Ljava/lang/Object;",
    parameters = listOf(
        "Lxlh;",
        "Lkvf;",
        "Llvf;",
        "Ljava/util/Map;",
    ),
)

/**
 * `GateFlag.getName()` lives on the abstract `zmh` base that owns the param list, and is
 * how the evaluator above reads the flag name.
 */
internal object FlagNameFingerprint : Fingerprint(
    definingClass = "Lzmh;",
    name = "getName",
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
)
