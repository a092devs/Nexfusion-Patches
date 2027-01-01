package io.github.a092devs.nexfusion.morphe.music.layout.buttons.navigation

import android.app.Activity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import app.morphe.extension.music.patches.MusicGlassMiniplayer
import app.morphe.extension.music.patches.MusicGlassNavigationBar
import app.morphe.extension.music.patches.NavigationBarPatch as ExtNavBar
import app.morphe.extension.music.settings.preference.MusicGlassMiniplayerPreference
import app.morphe.extension.music.settings.preference.MusicGlassNavigationBarPreference
import app.morphe.extension.music.settings.preference.NavigationButtonsOrderPreference
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceType as ExtResourceType
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setPlaybackStateHooks
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Modifier

internal object TabLayoutTextFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        anyInstruction(
            string("FEmusic_search"),
            string("FEsearch"),
            newInstance("Ljava/util/ArrayList;")
        ),
        resourceLiteral(type = ResourceType.ID, name = "text1"),
        methodCall(
            smali = "Landroid/view/View;->findViewById(I)Landroid/view/View;",
            location = MatchAfterWithin(5)
        ),
        checkCast(type = "Landroid/widget/TextView;", location = MatchAfterWithin(5)),
        methodCall(opcode = Opcode.INVOKE_STATIC, returnType = "L", parameters = listOf("I")),
        methodCall(name = "getVisibility")
    )
)

internal object MusicActivityOnCreateOptionsMenuFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/activities/MusicActivity;",
    name = "onCreateOptionsMenu",
    returnType = "Z",
    parameters = listOf("Landroid/view/Menu;"),
    filters = listOf(
        resourceLiteral(ResourceType.MENU, "main_menu"),
        resourceLiteral(ResourceType.ID, "action_search")
    )
)

internal object FloatingMiniplayerFeatureFlagFingerprint : Fingerprint(
    filters = listOf(literal(45823962L))
)

private val floatingMiniplayerFlagReaders = findMethodListDirect {
    FloatingMiniplayerFeatureFlagFingerprint.matchAll().flatMap { match ->
        match.method.instructions.mapNotNull { it.methodRef }.filter { method ->
            method.returnType?.descriptor == "Z" && method.paramTypes.any { it.descriptor == "J" }
        }
    }.distinctBy { it.descriptor }
}

internal object WatchWhileLayoutOnMeasureFingerprint : Fingerprint(
    definingClass = "WatchWhileLayout;",
    name = "onMeasure",
    returnType = "V",
    parameters = listOf("I", "I"),
    filters = listOf(
        string("visiblePivotBarHeight is 0"),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            returnType = "V",
            parameters = listOf("Landroid/view/View;", "I", "I")
        )
    )
)

private val musicContentMeasureMethod = findMethodDirect {
    WatchWhileLayoutOnMeasureFingerprint.instructionMatches.last().instruction.methodRef!!
}

internal object MediaRouteButtonFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "Z",
    strings = listOf("MediaRouteButton")
)

internal object PlayerOverlayChipFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    filters = listOf(resourceLiteral(ResourceType.ID, "player_overlay_chip"))
)

internal object HistoryMenuItemFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/Menu;"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "history_menu_item"),
        methodCall(smali = "Landroid/view/MenuItem;->setVisible(Z)Landroid/view/MenuItem;"),
        opcode(Opcode.RETURN_VOID, MatchAfterImmediately()),
    ),
    custom = {
        declaredClass {
            methodCount(4..5)
        }
    }
)

internal object HistoryMenuItemOfflineTabFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/Menu;"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "offline_settings_menu_item"),
        resourceLiteral(ResourceType.ID, "history_menu_item"),
        methodCall(smali = "Landroid/view/MenuItem;->setVisible(Z)Landroid/view/MenuItem;"),
    )
)

internal object SearchActionViewFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/search/SearchActionProvider;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    parameters = listOf(),
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "search_button"))
)

internal object SearchVoiceButtonsFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.ID, "voice_search"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterWithin(3)),
        resourceLiteral(ResourceType.ID, "sound_search"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterWithin(3))
    )
)

internal object PlayerAskMusicButtonFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    filters = listOf(resourceLiteral(ResourceType.ID, "ask_music_global_entry_button"))
)

internal object PlayerAskMusicButtonBindFingerprint : Fingerprint(
    classFingerprint = PlayerAskMusicButtonFingerprint,
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(methodCall(smali = "Landroid/widget/Space;->setVisibility(I)V"))
)

internal object TopBarMenuItemImageViewFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "top_bar_menu_item_image_view"),
        opcode(Opcode.MOVE_RESULT_OBJECT),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Lj$/util/Optional;"
        )
    )
)

private val navEnumLookupMethod = findMethodDirect {
    TabLayoutTextFingerprint.instructionMatches[
        TabLayoutTextFingerprint.instructionMatches.size - 2
    ].instruction.methodRef!!
}

private val askMusicRendererCallerMethod = findMethodDirect {
    val bindData = PlayerAskMusicButtonBindFingerprint()
    val rendererType = "L${bindData.paramTypeNames.first().replace('.', '/')};"
    val bindClass = "L${bindData.className.replace('.', '/')};"
    Fingerprint(
        filters = listOf(
            methodCall(opcode = Opcode.INVOKE_STATIC, returnType = rendererType),
            opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
            methodCall(definingClass = bindClass, name = bindData.name, returnType = "V", parameters = listOf(rendererType), location = MatchAfterWithin(5))
        )
    ).instructionMatches.first().instruction.methodRef!!
}

val NavigationBar = patch(
    name = "Navigation bar",
    description = "Adds options to hide and change the bottom navigation bar (such as the Upgrade button) " +
        "and the upper navigation toolbar.",
    use = false,
) {
    dependsOn(SettingsHook)

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_navigation_bar_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_navigation_bar_buttons_category",
                    titleKey = "morphe_buttons_category_title",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_hide_navigation_bar_home_button"),
                        SwitchPreference("morphe_music_hide_navigation_bar_samples_button"),
                        SwitchPreference("morphe_music_hide_navigation_bar_explore_button"),
                        SwitchPreference("morphe_music_hide_navigation_bar_library_button"),
                        SwitchPreference("morphe_music_hide_navigation_bar_upgrade_button"),
                        SwitchPreference("morphe_music_show_navigation_bar_subscriptions_button"),
                        SwitchPreference("morphe_music_show_navigation_bar_downloads_button"),
                        SwitchPreference("morphe_music_show_navigation_bar_settings_button", titleKey = "morphe_show_settings_button_title"),
                        SwitchPreference("morphe_music_show_navigation_bar_settings_button_type", titleKey = "morphe_show_settings_button_type_title", summary = true),
                        NonInteractivePreference(
                            "morphe_music_navigation_buttons_order",
                            titleKey = "morphe_navigation_buttons_order_title",
                            summaryKey = "morphe_navigation_buttons_order_summary",
                            tag = NavigationButtonsOrderPreference::class.java,
                            selectable = true
                        ),
                    )
                ),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_navigation_bar_appearance_category",
                    titleKey = "morphe_appearance_title",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_hide_navigation_bar", titleKey = "morphe_hide_navigation_bar_title"),
                        SwitchPreference("morphe_music_hide_navigation_bar_labels", titleKey = "morphe_hide_navigation_button_labels_title"),
                    )
                ),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_navigation_bar_glass_category",
                    titleKey = "morphe_glass_category_title",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_navigation_bar_glass", titleKey = "morphe_navigation_bar_glass_title", summary = true),
                        NonInteractivePreference(
                            key = "morphe_music_navigation_bar_glass_height",
                            titleKey = "morphe_music_navigation_bar_glass_size_title",
                            summaryKey = "morphe_music_navigation_bar_glass_size_summary",
                            tag = MusicGlassNavigationBarPreference::class.java,
                            selectable = true
                        ),
                        SwitchPreference("morphe_music_navigation_bar_glass_full_width", summary = true),
                        SwitchPreference("morphe_music_navigation_bar_glass_round", summary = true),
                        NonInteractivePreference(
                            key = "morphe_music_navigation_bar_glass_blur",
                            tag = SeekBarPreference::class.java,
                            selectable = true
                        ),
                        SwitchPreference("morphe_music_navigation_bar_glass_light", summary = true),
                        SwitchPreference("morphe_music_navigation_bar_glass_album_tint", summary = true),
                        SwitchPreference("morphe_music_navigation_bar_glass_hide_indicator", summary = true),
                    )
                ),
                ListPreference("morphe_music_back_action"),
            )
        ),
        PreferenceScreenPreference(
            key = "morphe_toolbar_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_hide_activity_button"),
                SwitchPreference("morphe_music_hide_ask_music_button"),
                SwitchPreference("morphe_music_hide_cast_button", titleKey = "morphe_hide_cast_button_title"),
                SwitchPreference("morphe_music_hide_history_button"),
                SwitchPreference(
                    "morphe_music_hide_samples_button",
                    titleKey = "morphe_music_hide_navigation_bar_samples_button_title"
                ),
                SwitchPreference("morphe_music_hide_search_button", titleKey = "morphe_hide_search_button_title"),
                SwitchPreference("morphe_music_hide_sound_search_button"),
                SwitchPreference("morphe_music_hide_voice_search_button"),
                SwitchPreference(
                    "morphe_music_show_toolbar_settings_button",
                    titleKey = "morphe_show_settings_button_title"
                ),
                SwitchPreference(
                    "morphe_music_show_toolbar_settings_button_type",
                    titleKey = "morphe_show_settings_button_type_title",
                    summaryKey = "morphe_music_show_navigation_bar_settings_button_type_summary"
                ),
            )
        )
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_miniplayer_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_miniplayer_glass", summary = true),
                SwitchPreference("morphe_music_miniplayer_glass_merge_navigation_bar", summary = true),
                SwitchPreference("morphe_music_miniplayer_glass_normal_in_panels", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_miniplayer_glass_corner_radius",
                    titleKey = "morphe_music_miniplayer_glass_style_title",
                    summaryKey = "morphe_music_miniplayer_glass_style_summary",
                    tag = MusicGlassMiniplayerPreference::class.java,
                    selectable = true
                ),
                NonInteractivePreference(
                    key = "morphe_music_miniplayer_glass_blur",
                    titleKey = "morphe_music_navigation_bar_glass_blur_title",
                    tag = SeekBarPreference::class.java,
                    selectable = true
                ),
                SwitchPreference(
                    "morphe_music_miniplayer_glass_light",
                    titleKey = "morphe_music_navigation_bar_glass_light_title",
                    summary = true
                ),
                SwitchPreference(
                    "morphe_music_miniplayer_glass_album_tint",
                    titleKey = "morphe_music_navigation_bar_glass_album_tint_title",
                    summary = true
                ),
                SwitchPreference("morphe_music_miniplayer_glass_spinning_artwork", summary = true),
                SwitchPreference("morphe_music_miniplayer_glass_hide_progress_bar", summary = true),
            )
        )
    )

    setPlaybackStateHooks.add { MusicGlassMiniplayer.onSetPlaybackState(it) }

    runCatching {
        MusicActivityOnCreateOptionsMenuFingerprint.hookMethod {
            after { param ->
                val menu = param.args.getOrNull(0) as? Menu ?: return@after
                ExtNavBar.showToolbarSettingsButton(menu)
            }
        }
    }

    // Bottom navigation bar: hide tabs, labels, and notify glass nav bar.
    try {
        val findViewById = View::class.java.getMethod("findViewById", Int::class.javaPrimitiveType)
        val getVisibility = View::class.java.getMethod("getVisibility")
        val text1Id = ResourceUtils.getIdentifier(ExtResourceType.ID, "text1")
        val pivotBarId = ResourceUtils.getIdentifier(ExtResourceType.ID, "pivot_bar")

        TabLayoutTextFingerprint.hookMethod(
            scopedHook(
                findViewById to {
                    after { param ->
                        if (innerDepth == 0 && (param.args[0] as? Int) == text1Id) {
                            (param.result as? TextView)?.let { ExtNavBar.hideNavigationLabel(it) }
                        }
                    }
                },
                getVisibility to {
                    before { param ->
                        if (innerDepth == 0) {
                            val view = param.thisObject as? View ?: return@before
                            val tabs = view.parent as? View ?: return@before
                            val bar = tabs.parent as? View ?: return@before
                            if (pivotBarId == 0 || bar.id != pivotBarId) return@before
                            // Match upstream image_with_text_tab.xml: ensure the icon ImageView has
                            // layout_weight=0.5 so it stays properly sized/aligned when labels are hidden.
                            if (view is ViewGroup) {
                                for (i in 0 until view.childCount) {
                                    val child = view.getChildAt(i)
                                    if (child is ImageView) {
                                        val lp = child.layoutParams as? LinearLayout.LayoutParams
                                        if (lp != null && lp.weight == 0f) {
                                            lp.weight = 0.5f
                                            child.layoutParams = lp
                                        }
                                        break
                                    }
                                }
                            }
                            ExtNavBar.hideNavigationButton(view)
                            ExtNavBar.setNavigationSubscriptionsButton(view)
                            ExtNavBar.setNavigationSettingsButton(view)
                            ExtNavBar.setNavigationDownloadsButton(view)
                            MusicGlassNavigationBar.navigationTabCreated(view)
                        }
                    }
                }
            )
        )

        ::navEnumLookupMethod.method.hookMethod {
            after { param ->
                (param.result as? Enum<*>)?.let { ExtNavBar.setLastAppNavigationEnum(it) }
            }
        }
    } catch (t: Throwable) {
        Logger.printException({ "NavigationBar: TabLayoutText hook failed" }, t)
    }

    // Floating miniplayer feature flag.
    runCatching {
        ::floatingMiniplayerFlagReaders.dexMethodList.forEach { reader ->
            reader.hookMethod {
                after { param ->
                    if (param.args.none { it == 45823962L }) return@after
                    val orig = param.result as? Boolean ?: return@after
                    param.result = MusicGlassNavigationBar.useFloatingMiniplayer(orig)
                }
            }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: FloatingMiniplayer hook failed" }, it)
    }

    // Extend only the main page container measured by WatchWhileLayout behind the glass navigation bar.
    runCatching {
        val fragmentContainerId = ResourceUtils.getIdentifier(ExtResourceType.ID, "fragment_container")
        WatchWhileLayoutOnMeasureFingerprint.hookMethod(
            scopedHook(::musicContentMeasureMethod.method) {
                before { param ->
                    if (innerDepth != 0) return@before
                    val content = param.args[0] as? View ?: return@before
                    if (fragmentContainerId != 0 && content.id != fragmentContainerId) return@before
                    val height = param.args[2] as? Int ?: return@before
                    param.args[2] = MusicGlassNavigationBar.getContentHeight(content, height)
                }
            }
        )
    }.onFailure {
        Logger.printException({ "NavigationBar: WatchWhileLayout content height hook failed" }, it)
    }

    // History menu item visibility.
    val historyMenuItemId = ResourceUtils.getIdentifier(ExtResourceType.ID, "history_menu_item")
    val hookHistoryMenu: (Any?) -> Unit = { menuObj ->
        val menu = menuObj as? android.view.Menu
        val item = menu?.findItem(historyMenuItemId)
        if (item != null) {
            item.isVisible = ExtNavBar.hideHistoryButton(item.isVisible)
        }
    }
    runCatching {
        HistoryMenuItemFingerprint.hookMethod {
            after { param -> hookHistoryMenu(param.args.firstOrNull()) }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: HistoryMenuItem hook failed" }, it)
    }
    runCatching {
        HistoryMenuItemOfflineTabFingerprint.hookMethod {
            after { param -> hookHistoryMenu(param.args.firstOrNull()) }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: HistoryMenuItemOfflineTab hook failed" }, it)
    }

    // Cast & Search buttons in toolbar.
    runCatching {
        val findViewById = View::class.java.getMethod("findViewById", Int::class.javaPrimitiveType)
        val playerOverlayChipId = ResourceUtils.getIdentifier(ExtResourceType.ID, "player_overlay_chip")
        val hasMappedChipId = runCatching {
            io.github.a092devs.nexfusion.morphe.getResourceId(ResourceType.ID, "player_overlay_chip")
        }.isSuccess
        if (playerOverlayChipId > 0 && hasMappedChipId) {
            PlayerOverlayChipFingerprint.hookMethod(
                scopedHook(findViewById) {
                    after { param ->
                        if (innerDepth == 0 && (param.args[0] as? Int) == playerOverlayChipId) {
                            (param.result as? View)?.let { ExtNavBar.hideCastButton(it) }
                        }
                    }
                }
            )
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: PlayerOverlayChip hook failed" }, it)
    }

    runCatching {
        SearchActionViewFingerprint.hookMethod {
            after { param ->
                (param.result as? View)?.let { ExtNavBar.hideSearchButton(it) }
            }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: SearchActionView hook failed" }, it)
    }

    // TopBarMenuItem (activity / Ask Music / Samples buttons).
    runCatching {
        val topBarClass = TopBarMenuItemImageViewFingerprint.method.declaringClass
        val optionalField = topBarClass.declaredFields.firstOrNull {
            it.type.name == "j$.util.Optional" || it.type.name == "java.util.Optional"
        }?.apply { isAccessible = true }
        val isPresentMethod = optionalField?.type?.let {
            runCatching { it.getMethod("isPresent") }.getOrNull()
        }
        val rendererField = optionalField?.let { optField ->
            topBarClass.declaredConstructors.firstNotNullOfOrNull { ctor ->
                val params = ctor.parameterTypes
                val optIdx = params.indexOf(optField.type)
                if (optIdx > 0) {
                    val rendererType = params[optIdx - 1]
                    topBarClass.declaredFields.singleOrNull { it.type == rendererType }
                } else null
            }
        }?.apply { isAccessible = true }

        TopBarMenuItemImageViewFingerprint.hookMethod {
            after { param ->
                val view = param.result as? View ?: return@after
                val opt = optionalField?.get(param.thisObject)
                val isPresent = opt != null && (isPresentMethod?.invoke(opt) as? Boolean ?: false)
                if (isPresent) {
                    ExtNavBar.hideActivityButton(view)
                }
                val renderer = rendererField?.get(param.thisObject)
                if (renderer != null) {
                    ExtNavBar.hideTopBarButton(view, asBundleMessageLite(renderer) ?: renderer)
                }
            }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: TopBarMenuItem hook failed" }, it)
    }

    // Search voice & sound search buttons.
    runCatching {
        val findViewById = View::class.java.getMethod("findViewById", Int::class.javaPrimitiveType)
        val voiceSearchId = ResourceUtils.getIdentifier(ExtResourceType.ID, "voice_search")
        val soundSearchId = ResourceUtils.getIdentifier(ExtResourceType.ID, "sound_search")
        SearchVoiceButtonsFingerprint.hookMethod(
            scopedHook(findViewById) {
                after { param ->
                    if (innerDepth != 0) return@after
                    val id = param.args[0] as? Int ?: return@after
                    val view = param.result as? View ?: return@after
                    when (id) {
                        voiceSearchId -> ExtNavBar.hideVoiceSearchButton(view)
                        soundSearchId -> ExtNavBar.hideSoundSearchButton(view)
                    }
                }
            }
        )
    }.onFailure {
        Logger.printException({ "NavigationBar: SearchVoiceButtons hook failed" }, it)
    }

    // Cast button visibility in player.
    runCatching {
        val mediaRouteClass = MediaRouteButtonFingerprint.method.declaringClass
        mediaRouteClass.getDeclaredMethod("setVisibility", Int::class.javaPrimitiveType).hookMethod {
            before { param ->
                param.args[0] = ExtNavBar.hideCastButton(param.args[0] as Int)
            }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: MediaRouteButton hook failed" }, it)
    }

    // Player Ask Music button renderer.
    try {
        ::askMusicRendererCallerMethod.method.hookMethod {
            after { param ->
                param.result = ExtNavBar.hidePlayerAskMusicButton(param.result)
            }
        }
    } catch (t: Throwable) {
        Logger.printException({ "NavigationBar: PlayerAskMusicButton hook failed" }, t)
    }

    // Downloads and Settings buttons in navigation bar.
    runCatching {
        val navButtonFactory = ::navigationButtonFactoryMethod.method.apply { isAccessible = true }
        val iconTypeLookup = ::navigationIconTypeLookupMethod.method.apply { isAccessible = true }
        val ownerField = ::navigationButtonOwnerField.field.apply { isAccessible = true }
        val staticFactory = java.lang.reflect.Modifier.isStatic(navButtonFactory.modifiers)
        var navButtonFactoryReceiver: Any? = null
        val listFieldCache = java.util.concurrent.ConcurrentHashMap<Class<*>, java.lang.reflect.Field>()

        if (!staticFactory) {
            DefaultNavigationButtonsFingerprint.hookMethod {
                before { param ->
                    navButtonFactoryReceiver = param.thisObject
                }
            }
        }

        val createBtnMethod = ExtNavBar::class.java.getDeclaredMethod(
            "createNavigationButton",
            Any::class.java,
            String::class.java,
            String::class.java,
            Int::class.javaPrimitiveType,
        )
        XposedBridge.hookMethod(
            createBtnMethod,
            object : XC_MethodReplacement() {
                override fun replaceHookedMethod(param: MethodHookParam): Any? {
                    val receiver = if (staticFactory) {
                        null
                    } else {
                        param.args[0]?.takeIf { navButtonFactory.declaringClass.isInstance(it) }
                            ?: navButtonFactoryReceiver
                            ?: return null
                    }
                    val iconTypeObj = iconTypeLookup.invoke(null, param.args[3] as Int)
                    return navButtonFactory.invoke(receiver, param.args[1], param.args[2], iconTypeObj)
                }
            },
        )

        NavigationButtonsListFingerprint.hookMethod {
            before { param ->
                val model = param.args.getOrNull(0) ?: return@before
                val listField = listFieldCache[model.javaClass] ?: run {
                    model.javaClass.declaredFields
                        .filter { !it.type.isPrimitive && !java.lang.reflect.Modifier.isStatic(it.modifiers) }
                        .onEach { it.isAccessible = true }
                        .firstOrNull { it.get(model) is List<*> }
                        ?.also { listFieldCache[model.javaClass] = it }
                        ?: return@before
                }
                val buttons = listField.get(model) as? List<*> ?: return@before
                val owner = if (staticFactory) null else ownerField.get(param.thisObject) ?: navButtonFactoryReceiver
                param.setObjectExtra("navigationButtons", Triple(listField, model, buttons))
                @Suppress("UNCHECKED_CAST")
                val updated = ExtNavBar.addNavigationButtons(owner, buttons as List<Any?>)
                listField.set(model, updated)
            }
            after { param ->
                @Suppress("UNCHECKED_CAST")
                val saved = param.getObjectExtra("navigationButtons") as? Triple<java.lang.reflect.Field, Any, List<*>> ?: return@after
                saved.first.set(saved.second, saved.third)
            }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: AddNavigationButtons hook failed" }, it)
    }

    // Downloads button tab separation and selected indicator in navigation bar.
    runCatching {
        val iconId = ResourceUtils.getIdentifier(ExtResourceType.ID, "icon")
        val setImageResource = ImageView::class.java.getMethod("setImageResource", Int::class.javaPrimitiveType)
        val downloadsSelectedIconId = ResourceUtils.getIdentifier(
            ExtResourceType.DRAWABLE,
            "morphe_music_downloads_selected",
        )

        val buttonIdFieldsCache = java.util.concurrent.ConcurrentHashMap<Class<*>, List<java.lang.reflect.Field>>()
        NavigationButtonIconsFingerprint.hookMethod {
            before { param ->
                val selectedId = param.args.getOrNull(0) as? String ?: return@before
                val receiver = param.thisObject ?: return@before
                val fields = buttonIdFieldsCache.getOrPut(receiver.javaClass) {
                    receiver.javaClass.declaredFields
                        .filter { it.type == String::class.java }
                        .onEach { it.isAccessible = true }
                }
                for (f in fields) {
                    if (f.get(receiver) == selectedId) {
                        ExtNavBar.setSelectedButton(selectedId, selectedId)
                        break
                    }
                }
            }
        }

        NavigationButtonIconsFingerprint.hookMethod(
            scopedHook(setImageResource) {
                before { param ->
                    if (innerDepth != 0) return@before
                    val icon = param.thisObject as? ImageView ?: return@before
                    if (iconId != 0 && icon.id != iconId) return@before
                    val resId = param.args.getOrNull(0) as? Int ?: return@before
                    val mapped = ExtNavBar.getNavigationButtonIcon(icon, resId)
                    param.args[0] = mapped
                    val isSelected = mapped == downloadsSelectedIconId || icon.isSelected
                    ExtNavBar.setNavigationButtonSelected(icon, isSelected)
                    if (mapped == downloadsSelectedIconId) {
                        MusicGlassNavigationBar.navigationButtonIconSet(icon, isSelected)
                    }
                }
            }
        )

        LibraryTabPageFingerprint.hookMethod {
            after { param ->
                val pageId = param.args.getOrNull(0) as? String ?: return@after
                if (ExtNavBar.isDownloadsButtonPage(pageId)) {
                    param.result = false
                }
            }
        }

        OpenTabFingerprint.hookMethod {
            before { param ->
                val pageId = param.args.getOrNull(0) as? String ?: return@before
                ExtNavBar.openPageOfTab(pageId)
            }
        }
    }.onFailure {
        Logger.printException({ "NavigationBar: Downloads button indicator hook failed" }, it)
    }

    // Back opens the Home tab, and closes the app from there if it is used again.
    runCatching {
        val backCallbackMap = java.util.WeakHashMap<Any, ExtNavBar.BackCallback>()
        val currentPeer = ThreadLocal<Any?>()
        val updateMethod = ::updateBackCallbackMethod.method
        val setEnabledMethod = ::backCallbackSetEnabledMethod.method

        updateMethod.hookMethod {
            before { param -> currentPeer.set(param.thisObject) }
            after { currentPeer.remove() }
        }

        setEnabledMethod.hookMethod {
            before { param ->
                val peer = currentPeer.get() ?: return@before
                val enabled = param.args.getOrNull(0) as? Boolean ?: return@before
                val wrapper = synchronized(backCallbackMap) {
                    backCallbackMap.getOrPut(peer) {
                        val peerRef = java.lang.ref.WeakReference(peer)
                        ExtNavBar.BackCallback {
                            val p = peerRef.get() ?: return@BackCallback
                            updateMethod.invoke(p)
                        }
                    }
                }
                param.args[0] = ExtNavBar.isBackCallbackEnabled(wrapper, enabled)
            }
        }

        ::backCallbackMethod.method.hookMethod {
            before { param ->
                if (ExtNavBar.onBack()) {
                    param.result = null
                }
            }
        }
    }.onFailure {
        Logger.printDebug { "NavigationBar: BackCallback hook skipped: ${it.message}" }
    }
}

internal object LibraryTabPageFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Ljava/lang/String;"),
    filters = listOf(
        methodCall(name = "contains", parameters = listOf("Ljava/lang/Object;"), returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        methodCall(name = "contains", parameters = listOf("Ljava/lang/Object;"), returnType = "Z"),
        string("FEmusic_library_landing"),
    ),
)

internal object OpenPageFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("FEmusic_liked"),
        methodCall(smali = "Ljava/lang/String;->equals(Ljava/lang/Object;)Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        string("avatar_menu_activate_switch_account"),
        string("FEmusic_moods_and_genres_category"),
    ),
)

internal object OpenTabFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "L"),
    filters = listOf(
        methodCall(smali = "Ljava/lang/String;->equals(Ljava/lang/Object;)Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/lang/String;"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf("Ljava/lang/String;"), returnType = "L"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        string("FEmusic_search"),
        string("hide_search_back_action"),
    ),
)

internal object NavigationButtonIconsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;"),
    filters = listOf(
        methodCall(smali = "Ljava/lang/String;->equals(Ljava/lang/Object;)Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        resourceLiteral(ResourceType.ID, "icon"),
        methodCall(
            smali = "Landroid/view/View;->findViewById(I)Landroid/view/View;",
            location = MatchAfterWithin(5),
        ),
        checkCast("Landroid/widget/ImageView;", location = MatchAfterWithin(5)),
        methodCall(smali = "Ljava/util/EnumMap;->containsKey(Ljava/lang/Object;)Z"),
        methodCall(smali = "Landroid/widget/ImageView;->setImageResource(I)V"),
    ),
)

internal object NavigationButtonsListFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        newInstance("Ljava/util/ArrayList;"),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            type = "Ljava/util/List;",
            location = MatchAfterWithin(8),
        ),
        resourceLiteral(ResourceType.LAYOUT, "image_with_text_tab"),
    ),
)

internal object DefaultNavigationButtonsFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.STRING, "pivot_home"),
        string("FEmusic_home"),
        methodCall(
            parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "L"),
            location = MatchAfterWithin(5),
        ),
    ),
)

private val navigationButtonOwnerField = findFieldDirect {
    val owner = NavigationButtonsListFingerprint.instructionMatches[1].instruction.fieldRef!!.declaredClass
    NavigationButtonsListFingerprint().declaredClass!!.fields.single {
        it.type.descriptor == owner.descriptor
    }
}

private val navigationButtonFactoryMethod = findMethodDirect {
    DefaultNavigationButtonsFingerprint.instructionMatches.last().instruction.methodRef!!
}

private val navigationIconTypeLookupMethod = findMethodDirect {
    val factory = DefaultNavigationButtonsFingerprint.instructionMatches.last().instruction.methodRef!!
    val iconType = "L" + factory.paramTypeNames[2].replace('.', '/') + ";"
    Fingerprint(
        definingClass = iconType,
        accessFlags = listOf(AccessFlags.STATIC),
        returnType = iconType,
        parameters = listOf("I"),
    ).run()!!
}

private object MusicActivityPeerFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string("com/google/android/apps/youtube/music/activities/MusicActivityPeer"),
    ),
)

private fun org.luckypray.dexkit.DexKitBridge.findBackCallbackTriple(): Triple<
    org.luckypray.dexkit.result.MethodData,
    org.luckypray.dexkit.result.MethodData,
    org.luckypray.dexkit.result.MethodData,
> {
    val peerClass = findClass {
        matcher {
            usingStrings("com/google/android/apps/youtube/music/activities/MusicActivityPeer")
        }
    }.firstOrNull { cls ->
        cls.methods.any { it.name == "<clinit>" }
    } ?: error("MusicActivityPeer class not found")

    val candidates = peerClass.methods.filter { m ->
        Modifier.isPublic(m.modifiers) &&
            m.returnTypeName == "void" &&
            m.paramCount == 0 &&
            m.invokes.any { it.returnTypeName == "void" && it.paramTypeNames == listOf("boolean") }
    }
    for (updateMethod in candidates) {
        val setEnabledCandidates = updateMethod.invokes.filter {
            it.returnTypeName == "void" && it.paramTypeNames == listOf("boolean") &&
                !it.className.contains("WatchWhileLayout")
        }
        for (setEnabledRef in setEnabledCandidates) {
            val callback = findClass {
                matcher { superClass(setEnabledRef.className) }
            }.firstNotNullOfOrNull { cls ->
                cls.methods.firstOrNull { m ->
                    Modifier.isPublic(m.modifiers) &&
                        m.returnTypeName == "void" &&
                        m.paramCount == 0 &&
                        m.invokes.any { it.className == updateMethod.className && it.methodName == updateMethod.methodName }
                }
            }
            if (callback != null) {
                return Triple(updateMethod, setEnabledRef, callback)
            }
        }
    }
    error("UpdateBackCallback / BackCallback not found in ${peerClass.name} (candidates=${candidates.size})")
}

private val updateBackCallbackMethod = findMethodDirect {
    findBackCallbackTriple().first
}

private val backCallbackSetEnabledMethod = findMethodDirect {
    findBackCallbackTriple().second
}

private val backCallbackMethod = findMethodDirect {
    findBackCallbackTriple().third
}
