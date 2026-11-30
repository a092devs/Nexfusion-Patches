package io.github.a092devs.nexfusion.nexfusion.reddit

import io.github.a092devs.nexfusion.ApkContext
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class RedditFingerprintsTest {
    @Test
    fun testRedditSettingsFingerprints() {
        val apk = File("binaries/com.reddit.frontpage-2026.45.0.apk")
        if (!apk.exists()) return

        val context = ApkContext(apk.absolutePath)
        val dexkit = context.dexkit
        context.setupCurrentThread()

        with(dexkit) {
            val registryCtor = UserSettingsRegistryConstructorFingerprint.run()
            assertNotNull(registryCtor)

            val rowCtor = PrivacyPolicySettingRowConstructorFingerprint.run()
            assertNotNull(rowCtor)

            val rowContent = PrivacyPolicySettingRowContentFingerprint.run()
            assertNotNull(rowContent)

            val composableMethod = SettingsRowComposableMethod(dexkit)
            assertNotNull(composableMethod)
        }
    }

    @Test
    fun testGlassNavigationBarFingerprints() {
        val apk = File("binaries/com.reddit.frontpage-2026.45.0.apk")
        if (!apk.exists()) return

        val context = ApkContext(apk.absolutePath)
        val dexkit = context.dexkit
        context.setupCurrentThread()

        with(dexkit) {
            assertNotNull(DrawRoundRectFingerprint.run(), "DrawRoundRectFingerprint")
            assertNotNull(DrawContentFingerprint.run(), "DrawContentFingerprint")
            assertNotNull(LottieAnimationDrawFingerprint.run(), "LottieAnimationDrawFingerprint")
            assertNotNull(OffsetFingerprint.run(), "OffsetFingerprint")
            assertNotNull(PaddingFingerprint.run(), "PaddingFingerprint")
            assertNotNull(BottomNavBarFingerprint.run(), "BottomNavBarFingerprint")
            assertNotNull(SideNavRailContentFingerprint.run(), "SideNavRailContentFingerprint")
            assertNotNull(
                runCatching { BottomNavBackdropFingerprint.run() }.getOrNull()
                    ?: BottomNavBackdropLegacyFingerprint.run(),
                "BottomNavBackdropFingerprint",
            )
            runCatching { RailBackgroundFingerprint.run() }
            runCatching { ModifierCompanionFingerprint.run() }
            assertNotNull(BottomNavBarPlacementFingerprint.run(), "BottomNavBarPlacementFingerprint")
            assertNotNull(StaticBottomNavBarFingerprint.run(), "StaticBottomNavBarFingerprint")
            val scaffoldBackground = bottomNavScaffoldBackgroundMethodRef(this)
            assertEquals("J", scaffoldBackground.paramTypes[1].descriptor)
            val screenPadding = bottomNavScreenPaddingMethodRef(this)
            assertEquals("F", screenPadding.paramTypes[4].descriptor)
            assertNotNull(CreateButtonOffsetFingerprint.run(), "CreateButtonOffsetFingerprint")
            assertNotNull(
                runCatching { FeatureFlagFingerprint.run() }.getOrNull()
                    ?: FeatureFlagLegacyFingerprint.run(),
                "FeatureFlagFingerprint",
            )
            assertNotNull(NavBarStateChangeFingerprint.run(), "NavBarStateChangeFingerprint")
            assertNotNull(IncognitoRevampEnabledFingerprint.run(), "IncognitoRevampEnabledFingerprint")
            assertNotNull(HomeBackPressedFingerprint.run(), "HomeBackPressedFingerprint")
            assertNotNull(SearchRowMapperFingerprint.run(), "SearchRowMapperFingerprint")
            assertNotNull(VerticalChainingFingerprint.run(), "VerticalChainingFingerprint")
            assertNotNull(RecommendedMediaRequestFingerprint.run(), "RecommendedMediaRequestFingerprint")
            assertNotNull(RecommendedVideosRequestFingerprint.run(), "RecommendedVideosRequestFingerprint")
        }
    }

    @Test
    fun testNavigationButtonsAndCommunityHighlightsHookTargets() {
        val apk = File("binaries/com.reddit.frontpage-2026.45.0.apk")
        if (!apk.exists()) return

        ApkContext(apk.absolutePath).use { context ->
            context.setupCurrentThread()
            with(context.dexkit) {
                val builder = BottomNavScreenListBuilderFingerprint.run()
                val tabField = bottomNavTabFieldRef(this)
                val toImmutableList = bottomNavImmutableListMethodRef(this)
                assertEquals("Lcom/reddit/launch/bottomnav/BottomNavTab;", tabField.type.descriptor)
                assertEquals(listOf("Ljava/lang/Iterable;"), toImmutableList.paramTypes.map { it.descriptor })
                assertEquals(builder.paramTypes.first().descriptor, toImmutableList.returnType?.descriptor)

                val animate = communityHighlightsAnimationMethodRef(this)
                assertEquals("Ljava/lang/Object;", animate.paramTypes[0].descriptor)
                assertEquals("Ljava/lang/String;", animate.paramTypes[4].descriptor)
                assertNotNull(ShouldShowSuspendedBannerFingerprint.run(), "ShouldShowSuspendedBannerFingerprint")
            }
        }
    }
}
