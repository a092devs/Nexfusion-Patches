package io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.navigation

import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.widget.TextView
import app.morphe.extension.youtube.patches.ClassicSubscriptionsLayoutPatch
import app.morphe.extension.youtube.patches.NavigationBarPatch
import io.github.a092devs.nexfusion.HookDsl
import io.github.a092devs.nexfusion.IScopedHookCallback
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shorts.ShortsBottomBarContainerFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.Endpoint
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.addOSNameHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.clientContextHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.NavigationBarHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.hookNavigationButtonCreated
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_31_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_35_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_45_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private val recordedBlurFieldRef = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    val blurClass = NavigationBarBlurDrawFingerprint().declaredClass!!
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        definingClass = blurClass.descriptor,
        name = "draw",
        returnType = "V",
        parameters = listOf("Landroid/graphics/Canvas;"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.methodCall(
                smali = "Landroid/view/View;->draw(Landroid/graphics/Canvas;)V",
            ),
            io.github.a092devs.nexfusion.morphe.fieldAccess(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.IPUT_BOOLEAN,
                definingClass = "this",
                type = "Z",
            ),
        ),
    ).instructionMatches.last().instruction.fieldRef!!
}

val NavigationBar = patch(
    name = "Navigation bar",
    description = "Adds options to configure the bottom navigation bar (including floating Glass navigation bar with custom size/opacity, animated tabs, and hiding buttons) and toolbar.",
) {
    dependsOn(
        NavigationBarHook,
        CommandRouterHook,
        VersionCheck,
        clientContextHookPatch,
    )

    val buttonPreferences = mutableSetOf<io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreference>(
        SwitchPreference("morphe_hide_home_button"),
        SwitchPreference("morphe_hide_shorts_button"),
        SwitchPreference("morphe_hide_create_button"),
        SwitchPreference("morphe_hide_subscriptions_button"),
        SwitchPreference("morphe_hide_notifications_button"),
        SwitchPreference("morphe_hide_you_button"),
        SwitchPreference("morphe_show_search_button"),
        SwitchPreference("morphe_show_watch_later_button"),
        SwitchPreference("morphe_show_settings_button"),
        SwitchPreference("morphe_show_settings_button_type", summary = true),
        NonInteractivePreference(
            key = "morphe_navigation_buttons_order",
            tag = app.morphe.extension.youtube.settings.preference.NavigationButtonsOrderPreference::class.java,
            selectable = true
        ),
        SwitchPreference("morphe_swap_create_with_notifications_button", summary = true),
        SwitchPreference("morphe_you_button_account_switcher", summary = true)
    )

    if (is_21_35_or_greater) {
        buttonPreferences += SwitchPreference("morphe_disable_toolbar_navigation_tabs", summary = true)
    }

    val appearancePreferences = mutableSetOf<io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreference>(
        SwitchPreference("morphe_hide_navigation_bar"),
        // Narrow navigation buttons requires mid-method bytecode injection.
//        SwitchPreference("morphe_narrow_navigation_buttons", summary = true),
        SwitchPreference("morphe_hide_navigation_button_labels"),
        SwitchPreference("morphe_hide_navigation_new_content_dot"),
        SwitchPreference("morphe_navigation_bar_animations", summary = true),
        ListPreference("morphe_navigation_bar_style"),
    )

    if (is_20_31_or_greater) {
        appearancePreferences += SwitchPreference("morphe_disable_auto_hide_navigation_bar", summary = true)
    }

    val glassPreferences = mutableSetOf<io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreference>(
        SwitchPreference("morphe_navigation_bar_glass", summary = true),
        NonInteractivePreference(
            key = "morphe_navigation_bar_glass_opacity",
            titleKey = "morphe_glass_opacity_title",
            tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
            selectable = true
        ),
        SwitchPreference("morphe_navigation_bar_glass_round", summary = true),
        SwitchPreference("morphe_navigation_bar_glass_edge", summary = true),
        NonInteractivePreference(
            key = "morphe_navigation_bar_glass_bottom_margin",
            tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
            selectable = true
        ),
        NonInteractivePreference(
            key = "morphe_navigation_bar_glass_height",
            titleKey = "morphe_navigation_bar_glass_size_title",
            summaryKey = "morphe_navigation_bar_glass_size_summary",
            tag = app.morphe.extension.youtube.settings.preference.YouTubeGlassNavigationBarPreference::class.java,
            selectable = true
        )
    )

    val navPreferences = setOf(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
            key = "morphe_navigation_bar_buttons_category",
            titleKey = "morphe_buttons_category_title",
            sorting = Sorting.UNSORTED,
            preferences = buttonPreferences
        ),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
            key = "morphe_navigation_bar_appearance_category",
            titleKey = "morphe_appearance_title",
            sorting = Sorting.UNSORTED,
            preferences = appearancePreferences
        ),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
            key = "morphe_navigation_bar_glass_category",
            titleKey = "morphe_glass_category_title",
            sorting = Sorting.UNSORTED,
            preferences = glassPreferences
        )
    )

    val toolbarPreferences = mutableSetOf(
        SwitchPreference("morphe_hide_toolbar_cast_button", titleKey = "morphe_hide_cast_button_title"),
        SwitchPreference("morphe_hide_toolbar_chat_button"),
        SwitchPreference("morphe_hide_toolbar_companion_button"),
        SwitchPreference("morphe_hide_toolbar_create_button", titleKey = "morphe_hide_create_button_title"),
        SwitchPreference("morphe_hide_toolbar_microphone_button"),
        SwitchPreference("morphe_hide_toolbar_notification_button", titleKey = "morphe_hide_notifications_button_title"),
        SwitchPreference("morphe_hide_toolbar_search_button", titleKey = "morphe_hide_search_button_title"),
        SwitchPreference("morphe_hide_toolbar_settings_button", summary = true),
        SwitchPreference("morphe_show_toolbar_settings_button", titleKey = "morphe_show_settings_button_title"),
        SwitchPreference("morphe_clear_search_on_open", summary = true),
        SwitchPreference(
            "morphe_show_toolbar_settings_button_type",
            titleKey = "morphe_show_settings_button_type_title",
            summaryKey = "morphe_show_settings_button_type_summary"
        ),
        NonInteractivePreference(
            "morphe_toolbar_buttons_order",
            tag = app.morphe.extension.youtube.settings.preference.NavigationButtonsOrderPreference::class.java,
            selectable = true
        )
    )

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_navigation_bar_screen",
            sorting = Sorting.UNSORTED,
            preferences = navPreferences
        ),
        PreferenceScreenPreference(
            key = "morphe_toolbar_screen",
            sorting = Sorting.UNSORTED,
            preferences = toolbarPreferences
        )
    )

    // Swap create with notifications button.
    addOSNameHook(Endpoint.GUIDE) { osName ->
        NavigationBarPatch.swapCreateWithNotificationButton(osName)
    }
    setExtensionIsPatchIncluded(NavigationBarPatch::class.java)

    // Clear search when opened.
    io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.SearchFragmentOnCreateViewFingerprint.hookMethod {
        before { param ->
            val frag = param.thisObject ?: return@before
            val args = runCatching {
                frag.javaClass.getMethod("getArguments").invoke(frag) as? android.os.Bundle
            }.getOrNull() ?: return@before
            val cur = args.getString("query") ?: return@before
            val updated = NavigationBarPatch.getOpenedSearchQuery(cur)
            if (updated != cur) args.putString("query", updated)
        }
    }

    // Hide navigation button labels.
    CreatePivotBarFingerprint.hookMethod(scopedHook(DexMethod("Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V").toMethod()) {
        before { param ->
            NavigationBarPatch.hideNavigationButtonLabels(param.thisObject as TextView)
        }
    })

    // Hook navigation button created, in order to hide them and initialize navigation bar styles.
    hookNavigationButtonCreated.add { button, view ->
        NavigationBarPatch.navigationTabCreated(button, view)
    }

    // Hook PivotBar measurement and padding (matches upstream morphe-patches NavigationBarPatch).
    runCatching {
        val pivotBarClass = runCatching {
            classLoader.loadClass("com.google.android.libraries.youtube.rendering.ui.pivotbar.PivotBar")
        }.getOrNull()
        if (pivotBarClass != null) {
            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                pivotBarClass,
                "onMeasure",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val view = param.thisObject as? View ?: return
                        if (!pivotBarClass.isInstance(view)) return
                        param.args[1] = NavigationBarPatch.getNavigationBarHeightMeasureSpec(view, param.args[1] as Int)
                    }
                }
            )

            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                pivotBarClass,
                "setTranslationY",
                Float::class.javaPrimitiveType,
                object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val view = param.thisObject as? View ?: return
                        if (!pivotBarClass.isInstance(view)) return
                        param.args[0] = NavigationBarPatch.getNavigationBarTranslationY(view, param.args[0] as Float)
                    }
                }
            )

            val paddingHook = object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    if (!pivotBarClass.isInstance(view)) return
                    param.args[3] = NavigationBarPatch.getNavigationBarPadding(view, param.args[3] as Int)
                }
            }
            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                pivotBarClass,
                "setPadding",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                paddingHook
            )
            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                pivotBarClass,
                "setPaddingRelative",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                paddingHook
            )
        }
    }

    // Lighten the blur tint Paint used over the glass navigation bar so opacity slider works.
    runCatching {
        val setAlphaMethod = android.graphics.Paint::class.java.getMethod("setAlpha", Int::class.javaPrimitiveType)
        ::navigationBarBlurTintMethod.hookMethod(scopedHook(setAlphaMethod) {
            after { param ->
                NavigationBarPatch.setNavigationBarBlurTint(param.thisObject as android.graphics.Paint)
            }
        })
    }

    // Disable toolbar navigation tabs and restore Subscriptions in the bottom navigation bar.
    if (is_21_35_or_greater) {
        insertLiteralOverride(45780222L, ClassicSubscriptionsLayoutPatch::hideOfflineSubscriptionsButton)

        runCatching {
            val streamMethod = java.util.Collection::class.java.getMethod("stream")
            BrowseResponseTabsFingerprint.hookMethod(scopedHook(streamMethod) {
                before { param ->
                    if (innerDepth != 0) return@before
                    @Suppress("UNCHECKED_CAST")
                    val tabs = param.thisObject as? List<Any> ?: return@before
                    val filtered = ClassicSubscriptionsLayoutPatch.filterBrowseTabs(tabs)
                    if (filtered !== tabs) {
                        param.result = filtered.stream()
                    }
                }
            })
        }.onFailure {
            io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: BrowseResponseTabsFingerprint hook failed" }
        }
    }

    // Build PivotBar items (Search, Settings, Watch Later, and Subscriptions)
    val subsFactoryMethod = runCatching { PivotBarItemProtoFactoryFingerprint.method }
        .onFailure { io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: PivotBarItemProtoFactoryFingerprint failed" } }
        .getOrNull()
    val subsIconLookupMethod = subsFactoryMethod?.parameterTypes?.getOrNull(2)?.let { iconEnumClass ->
        iconEnumClass.declaredMethods.firstOrNull {
            java.lang.reflect.Modifier.isStatic(it.modifiers) &&
                    it.returnType == iconEnumClass &&
                    it.parameterTypes.size == 1 &&
                    it.parameterTypes[0] == Int::class.javaPrimitiveType
        }?.apply { isAccessible = true }
    }
    var pivotBarParseMethod: java.lang.reflect.Method? = null
    var pivotBarDefaultInstance: Any? = null
    var pivotBarRegistry: Any? = null
    var pivotBarRendererFactory: java.lang.reflect.Method? = null

    runCatching {
        val factoryMethod = PivotBarRendererFingerprint.method
        pivotBarRendererFactory = factoryMethod
        val protoParamType = factoryMethod.parameterTypes[0]
        val defaultInstanceField = protoParamType.declaredFields.firstOrNull {
            java.lang.reflect.Modifier.isStatic(it.modifiers) && it.type == protoParamType
        } ?: protoParamType.getDeclaredField("a")
        defaultInstanceField.isAccessible = true
        val defaultInstance = defaultInstanceField.get(null)
        pivotBarDefaultInstance = defaultInstance

        val parseMethod = protoParamType.superclass.methods.firstOrNull {
            it.name == "parseFrom" &&
                    java.lang.reflect.Modifier.isStatic(it.modifiers) &&
                    it.parameterTypes.size == 3 &&
                    it.parameterTypes[0].isAssignableFrom(protoParamType) &&
                    it.parameterTypes[1] == ByteArray::class.java
        } ?: protoParamType.superclass.methods.firstOrNull {
            it.name == "parseFrom" &&
                    java.lang.reflect.Modifier.isStatic(it.modifiers) &&
                    it.parameterTypes.size == 2 &&
                    it.parameterTypes[0].isAssignableFrom(protoParamType) &&
                    it.parameterTypes[1] == ByteArray::class.java
        }
        pivotBarParseMethod = parseMethod

        val registry = runCatching {
            val registryClass = classLoader.loadClass("com.google.protobuf.ExtensionRegistryLite")
            val registryMethod = registryClass.getDeclaredMethod("getGeneratedRegistry")
            registryMethod.isAccessible = true
            registryMethod.invoke(null)
        }.getOrNull()
        pivotBarRegistry = registry

        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            NavigationBarPatch::class.java,
            "buildPivotBarItem",
            ByteArray::class.java,
            object : io.github.a092devs.nexfusion.compat.XC_MethodReplacement() {
                override fun replaceHookedMethod(param: MethodHookParam): Any? {
                    val bytes = param.args[0] as? ByteArray ?: return null
                    val proto = runCatching {
                        if (parseMethod != null) {
                            if (parseMethod.parameterTypes.size == 3 && registry != null) {
                                parseMethod.invoke(null, defaultInstance, bytes, registry)
                            } else {
                                parseMethod.invoke(null, defaultInstance, bytes)
                            }
                        } else null
                    }.onFailure { io.github.a092devs.nexfusion.PatcherLog.error(it) { "Error parsing proto in buildPivotBarItem" } }.getOrNull() ?: return null
                    val optional = runCatching { factoryMethod.invoke(null, proto) }.onFailure { io.github.a092devs.nexfusion.PatcherLog.error(it) { "Error factoryMethod in buildPivotBarItem" } }.getOrNull() ?: return null
                    val item = runCatching {
                        optional.javaClass.getMethod("orElse", Any::class.java).invoke(optional, null)
                    }.onFailure { io.github.a092devs.nexfusion.PatcherLog.error(it) { "Error orElse in buildPivotBarItem" } }.getOrNull()
                    return item
                }
            }
        )
    }

    // Initialize custom pivot bar buttons and convert icon-only buttons when needed
    runCatching {
        PivotBarRendererFingerprint.hookMethod {
            before { param ->
                val obj = param.args[0] ?: return@before
                val msg = asBundleMessageLite(obj) ?: obj
                NavigationBarPatch.createPivotBarItems(msg)
                val converted = asBundleMessageLite(obj)?.let {
                    ClassicSubscriptionsLayoutPatch.convertIconOnlyPivotBarItem(it)
                }
                if (converted != null && pivotBarParseMethod != null && pivotBarDefaultInstance != null) {
                    runCatching {
                        val parsed = if (pivotBarParseMethod!!.parameterTypes.size == 3 && pivotBarRegistry != null) {
                            pivotBarParseMethod!!.invoke(null, pivotBarDefaultInstance, converted, pivotBarRegistry)
                        } else {
                            pivotBarParseMethod!!.invoke(null, pivotBarDefaultInstance, converted)
                        }
                        if (parsed != null) {
                            param.args[0] = parsed
                        }
                    }
                }
            }
        }
    }
    runCatching {
        PivotBarIconOnlyRendererFingerprint.hookMethod {
            before { param ->
                val obj = param.args[0] ?: return@before
                NavigationBarPatch.createIconOnlyPivotBarItems(asBundleMessageLite(obj) ?: obj)
            }
        }
    }

    // Apply Navigation Bar buttons ordering and custom items list
    runCatching {
        val listBuilderMethod = ::pivotBarRendererListBuilderMethod.method.apply { isAccessible = true }
        val listField = ::pivotBarRendererListField.field.apply { isAccessible = true }
        PivotBarRendererListFingerprint.hookMethod {
            after { param ->
                runCatching {
                    val thiz = param.thisObject ?: return@after
                    @Suppress("UNCHECKED_CAST")
                    val currentList = listField.get(thiz) as? List<Any> ?: return@after
                    var modified = NavigationBarPatch.getPivotBarRendererList(currentList) ?: currentList
                    val needsSubs = if (is_21_35_or_greater &&
                        subsFactoryMethod != null &&
                        subsIconLookupMethod != null &&
                        pivotBarRendererFactory != null
                    ) ClassicSubscriptionsLayoutPatch.needsSubscriptionsPivotBarItem(modified) else false
                    if (needsSubs) {
                        val iconEnum = subsIconLookupMethod!!.invoke(
                            null,
                            ClassicSubscriptionsLayoutPatch.getSubscriptionsIconType()
                        )
                        val proto = subsFactoryMethod!!.invoke(
                            null,
                            "FEsubscriptions",
                            ClassicSubscriptionsLayoutPatch.getSubscriptionsLabel(),
                            iconEnum,
                            ClassicSubscriptionsLayoutPatch.isSubscriptionsIconOnly()
                        )
                        val optional = pivotBarRendererFactory!!.invoke(null, proto)
                        val subsItem = optional?.javaClass?.getMethod("orElse", Any::class.java)?.invoke(optional, null)
                        if (subsItem != null) {
                            modified = ClassicSubscriptionsLayoutPatch.addSubscriptionsPivotBarItem(modified, subsItem)
                        }
                    }
                    if (modified === currentList) return@after
                    val converted = listBuilderMethod.invoke(null, modified)
                    if (converted != null && listField.type.isInstance(converted)) {
                        listField.set(thiz, converted)
                    } else if (listField.type.isInstance(modified)) {
                        listField.set(thiz, modified)
                    }
                }.onFailure {
                    io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: Error in PivotBarRendererList hook" }
                }
            }
        }
    }.onFailure {
        io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: PivotBarRendererList hook setup failed" }
    }

    // Clip Live Chat scroll button
    runCatching {
        MoreCommentsIconFingerprint.hookAllMethods {
            after { param ->
                (param.result as? View)?.let { view ->
                    NavigationBarPatch.clipLiveChatScrollButton(view)
                }
            }
        }
    }

    // The translucent navigation bar comes from three feature flags that not every account
    // gets, so all of them are turned on whenever the window is drawn edge to edge. The bar then
    // looks the same on every account, and the opaque option below paints over the same
    // translucent bar everywhere.
    insertLiteralOverride(45630927L, NavigationBarPatch::useTranslucentNavigationBarBackground)
    insertLiteralOverride(45632194L, NavigationBarPatch::useTranslucentNavigationBar)
    insertLiteralOverride(45631257L, NavigationBarPatch::useFeedBehindNavigationBar)
    insertLiteralOverride(45633329L, NavigationBarPatch::useTranslucentNavigationBarStyle)
    insertLiteralOverride(45752241L, NavigationBarPatch::useFixedBottomBarRoom)
    insertLiteralOverride(45724388L, false)

    runCatching {
        val canvases = listOfNotNull(
            Canvas::class.java,
            runCatching { Class.forName("android.graphics.RecordingCanvas") }.getOrNull()
        )
        canvases.map { it.getMethod("isHardwareAccelerated") }.distinct().forEach { hardwareAccelerated ->
            NavigationBarBlurDrawFingerprint.hookMethod(scopedHook(hardwareAccelerated) {
                after {
                    it.result = NavigationBarPatch.useNavigationBarBlur((it.result as? Boolean) ?: false)
                }
            })
        }
        if (is_21_45_or_greater) {
            val recordedField = runCatching {
                ::recordedBlurFieldRef.field.apply { isAccessible = true }
            }.getOrNull()
            if (recordedField != null) {
                NavigationBarBlurDrawFingerprint.hookMethod {
                    before { param ->
                        val drawable = param.thisObject as? Drawable ?: return@before
                        val current = recordedField.getBoolean(drawable)
                        val next = NavigationBarPatch.useRecordedNavigationBarBlur(drawable, current)
                        if (next != current) {
                            recordedField.setBoolean(drawable, next)
                        }
                    }
                }
            }
        }
    }

    // With the translucent navigation bar, the navigation bar makes room for the system
    // navigation buttons. If the navigation bar is hidden in the Shorts player, nothing makes
    // that room, so the Shorts player makes it itself. The first parameter is the layout
    // of the Shorts player fragment.
    ShortsBottomBarContainerFingerprint.hookMethod {
        before { NavigationBarPatch.setShortsPlayerBottomInset(it.args[0] as View) }
    }
    // Replace the height at the constructor call, after other hooks may have changed getHeight().
    val reserveRoom = ::shortsBottomRoomConstructor.constructor
    val heightParameter = reserveRoom.parameterTypes.toList().zipWithNext().indexOfFirst { (view, height) ->
        view == View::class.java && height == Int::class.javaPrimitiveType
    } + 1
    ShortsBottomBarContainerFingerprint.hookMethod(scopedHook(reserveRoom) {
        before {
            it.args[heightParameter] = NavigationBarPatch.getShortsPlayerBottomRoom(it.args[heightParameter] as Int)
        }
    })

    // With the keyboard open, the bottom inset also holds the keyboard, so the bar covering
    // the system navigation buttons grows as tall as the keyboard and covers the page.
    // The padding is first stored in a field of the bar, and the same register is then passed
    // to setPadding. Some targets set it in two places.
    val paddingField = ::navigationBarBottomPaddingField.field
    val updateHeight: HookDsl<IScopedHookCallback>.() -> Unit = {
        before {
            if (innerDepth == 0 && paddingField.declaringClass.isInstance(it.thisObject)) {
                val view = it.thisObject as View
                paddingField.setInt(view, NavigationBarPatch.getNavigationBarBottomPadding(view, paddingField.getInt(view)))
            }
        }
    }
    val updatePadding: HookDsl<IScopedHookCallback>.() -> Unit = {
        before {
            if (innerDepth == 0 && paddingField.declaringClass.isInstance(it.thisObject)) {
                it.args[3] = NavigationBarPatch.getNavigationBarBottomPadding(it.thisObject as View, it.args[3] as Int)
            }
        }
    }
    val setPadding = paddingField.declaringClass.getMethod(
        "setPadding", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
        Int::class.javaPrimitiveType, Int::class.javaPrimitiveType
    )
    val paddingHooks = (::navigationBarRelayoutMethods.dexMethodList.map {
        it.toMethod() to updateHeight
    } + (setPadding to updatePadding)).toTypedArray()
    ::navigationBarBottomPaddingMethods.dexMethodList.forEach {
        it.toMethod().hookMethod(scopedHook(*paddingHooks))
    }

    // The keyboard branch reads its insets before constructing the bottom-margin update.
    // Replace that margin where it is consumed, while leaving the other margins unchanged.
    val hasModernBottomMargin = runCatching {
        PageBottomMarginFingerprint.hookMethod(scopedHook(::pageKeyboardInsetsMethod.method) {
            before { outerParam.setObjectExtra("navigationKeyboardMargin", true) }
        })
        PageBottomMarginFingerprint.hookMethod(scopedHook(::pageBottomMarginConstructor.constructor) {
            before {
                if (it.args[1] == 1 && outerParam.getObjectExtra("navigationKeyboardMargin") == true) {
                    it.args[0] = 0
                }
            }
        })
        true
    }.getOrDefault(false)
    if (!hasModernBottomMargin) {
        runCatching {
            PageBottomMarginLegacyFingerprint.hookMethod(scopedHook(::pageKeyboardInsetsMethod.method) {
                before { outerParam.setObjectExtra("navigationKeyboardMargin", true) }
            })
            PageBottomMarginLegacyFingerprint.hookMethod(scopedHook(::pageBottomMarginConstructor.constructor) {
                before {
                    if (it.args[1] == 1 && outerParam.getObjectExtra("navigationKeyboardMargin") == true) {
                        it.args[0] = 0
                    }
                }
            })
        }
    }

    // A feed behind the navigation bar includes the keyboard in its bottom padding.
    if (is_20_26_or_greater && Build.VERSION.SDK_INT >= 30) {
        val setFeedPadding = View::class.java.getMethod(
            "setPadding", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType, Int::class.javaPrimitiveType
        )
        FeedListPaddingFingerprint.hookMethod(scopedHook(setFeedPadding) {
            before {
                if (innerDepth != 0) return@before
                val insets = (it.thisObject as View).rootWindowInsets ?: return@before
                val keyboard = insets.getInsets(WindowInsets.Type.ime()).bottom
                val systemBars = insets.getInsets(WindowInsets.Type.systemBars()).bottom
                val bottom = it.args[3] as Int
                if (bottom >= keyboard && keyboard > systemBars) {
                    it.args[3] = bottom - keyboard + systemBars
                }
            }
        })
    }

    // System navigation bar color override (matches upstream SystemNavigationBarColorFingerprint).
    runCatching {
        val systemNavColorFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "V",
            parameters = listOf("Landroid/content/res/TypedArray;"),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Landroid/content/res/TypedArray;->getColor(II)I"),
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Landroid/view/Window;->getNavigationBarColor()I"),
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Landroid/view/Window;->setNavigationBarColor(I)V"),
            ),
        )
        val setNavBarColor = android.view.Window::class.java.getMethod("setNavigationBarColor", Int::class.javaPrimitiveType)
        systemNavColorFp.hookMethod(scopedHook(setNavBarColor) {
            before { param ->
                val color = param.args[0] as? Int ?: return@before
                param.args[0] = NavigationBarPatch.getSystemNavigationBarColor(color)
            }
        })
    }

    // Animated navigation tabs.
    insertLiteralOverride(45680008L, NavigationBarPatch::useAnimatedNavigationButtons)

    // Auto-hide navigation bar flag (legacy targets < 21.20).
    if (is_20_31_or_greater) {
        insertLiteralOverride(45677535L, NavigationBarPatch::useAutoHideNavigationBarFlag)
    }

    // disableAutoHidingNavigationBar
    if (is_20_31_or_greater) {
        AutoHideNavigationBarOnFeedScrollingFingerprint.hookMethod {
            before { param ->
                if (app.morphe.extension.youtube.settings.Settings.DISABLE_AUTO_HIDE_NAVIGATION_BAR.get()) {
                    param.result = null
                }
            }
        }
        AutoHideNavigationBarOnDismissMiniplayerFingerprint.hookMethod {
            before { param ->
                param.result = null
            }
        }
    }

    // Toolbar buttons (hide search, chat, create, notifications, and settings onClick)
    runCatching {
        val pendingEnum = ThreadLocal<String?>()
        val imageViewField = ::toolBarImageViewField.field
        ToolBarButtonFingerprint.hookMethod(scopedHook(::toolBarEnumLookupMethod.method) {
            after { param ->
                pendingEnum.set((param.result as? Enum<*>)?.name)
            }
        })
        ToolBarButtonFingerprint.hookMethod {
            before {
                pendingEnum.remove()
            }
            after { param ->
                val enumName = pendingEnum.get()
                pendingEnum.remove()
                if (enumName != null) {
                    val imageView = runCatching { imageViewField.get(param.thisObject) as? android.widget.ImageView }.getOrNull()
                    val parentView = imageView?.parent as? View
                    if (imageView != null && parentView != null) {
                        NavigationBarPatch.hideChatButton(enumName, parentView, imageView)
                        NavigationBarPatch.hideCreateButton(enumName, parentView, imageView)
                        NavigationBarPatch.hideNotificationButton(enumName, parentView, imageView)
                        NavigationBarPatch.hideSearchButton(enumName, parentView, imageView)
                        NavigationBarPatch.setToolbarSettingsOnClickListener(enumName, parentView, imageView)
                        runCatching {
                            app.morphe.extension.youtube.patches.ChannelSearchPatch.setSearchButtonView(
                                enumName, parentView, imageView
                            )
                        }
                    }
                }
            }
        }
    }.onFailure {
        io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: ToolBarButtonFingerprint hook failed" }
    }

    // Hide old search button (Library tab / Disable layout update)
    runCatching {
        val menuItemImplClasses = listOfNotNull(
            runCatching { classLoader.loadClass("androidx.appcompat.view.menu.MenuItemImpl") }.getOrNull(),
            runCatching { classLoader.loadClass("com.android.internal.view.menu.MenuItemImpl") }.getOrNull(),
        )
        val setShowAsActionMethods = menuItemImplClasses.mapNotNull { cls ->
            runCatching { cls.getMethod("setShowAsAction", Int::class.javaPrimitiveType) }.getOrNull()
        }
        if (setShowAsActionMethods.isNotEmpty()) {
            val hideOldSearchHook: HookDsl<IScopedHookCallback>.() -> Unit = {
                before { param ->
                    if (innerDepth == 0) {
                        NavigationBarPatch.hideOldSearchButton(
                            param.thisObject as android.view.MenuItem,
                            param.args[0] as Int
                        )
                        param.result = null
                    }
                }
            }
            OldSearchButtonVisibilityFingerprint.hookMethod(
                scopedHook(*setShowAsActionMethods.map { it to hideOldSearchHook }.toTypedArray())
            )
        }
    }.onFailure {
        io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: OldSearchButtonVisibilityFingerprint hook failed" }
    }

    // Hide microphone button in search results
    runCatching {
        val setOnClick = View::class.java.getMethod(
            "setOnClickListener", View.OnClickListener::class.java
        )
        SearchResultButtonVisibilityFingerprint.hookMethod(scopedHook(setOnClick) {
            after { param ->
                if (innerDepth == 0) {
                    (param.thisObject as? View)?.let { NavigationBarPatch.hideMicrophoneButton(it) }
                }
            }
        })
    }.onFailure {
        io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: SearchResultButtonVisibilityFingerprint hook failed" }
    }

    // Filter/reorder toolbar proto buttons
    runCatching {
        val iteratorMethod = java.util.AbstractList::class.java.getMethod("iterator")
        val handledLists = ThreadLocal<MutableSet<Any>>()
        TopBarRendererSecondaryFilterFingerprint.hookMethod {
            before { handledLists.set(java.util.Collections.newSetFromMap(java.util.IdentityHashMap())) }
            after { handledLists.remove() }
        }
        TopBarRendererSecondaryFilterFingerprint.hookMethod(scopedHook(iteratorMethod) {
            before { param ->
                if (innerDepth != 0) return@before
                @Suppress("UNCHECKED_CAST")
                val list = param.thisObject as? MutableList<com.google.protobuf.MessageLite> ?: return@before
                val seen = handledLists.get() ?: return@before
                if (!seen.add(list)) return@before
                if (list.isNotEmpty() && list.first() is com.google.protobuf.MessageLite) {
                    runCatching {
                        NavigationBarPatch.modifyToolbarButtons(list)
                        NavigationBarPatch.applyToolbarButtonsOrder(list)
                    }
                }
            }
        })
    }.onFailure {
        io.github.a092devs.nexfusion.PatcherLog.error(it) { "NexFusionNav: TopBarRendererSecondaryFilterFingerprint hook failed" }
    }

    insertLiteralOverride(45759129L, NavigationBarPatch::useCastCompanion)
    insertLiteralOverride(45758238L, NavigationBarPatch::useCastCompanion)
    insertLiteralOverride(45690090L, NavigationBarPatch::useCastCompanion)
    insertLiteralOverride(45673420L, NavigationBarPatch::useCastCompanion)
    insertLiteralOverride(45823676L, NavigationBarPatch::useCastCompanion)

    runCatching {
        ListScrolledFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? android.view.View ?: return@before
                val dy = param.args.getOrNull(1) as? Int ?: return@before
                NavigationBarPatch.onListScrolled(view, dy)
            }
        }
    }

    if (is_21_30_or_greater) {
        runCatching {
            SidePaneBottomPaddingFingerprint.hookMethod(
                scopedHook(
                    android.widget.FrameLayout::class.java.getMethod(
                        "setPadding",
                        Int::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType,
                    )
                ) {
                    before { param ->
                        val pane = param.thisObject as? android.view.View ?: return@before
                        val bottom = param.args.getOrNull(3) as? Int ?: return@before
                        param.args[3] = NavigationBarPatch.getSidePaneBottomPadding(pane, bottom)
                    }
                }
            )
        }
    }

    runCatching {
        val rendererField = ::ToolBarButtonRendererField.field.apply { isAccessible = true }
        ::ToolBarButtonOrderMethod.hookMethod {
            after { param ->
                val order = param.result as? Int ?: return@after
                val inst = param.thisObject ?: return@after
                val raw = rendererField.get(inst) ?: return@after
                val msg = io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite(raw)
                    ?: (raw as? com.google.protobuf.MessageLite) ?: return@after
                param.result = NavigationBarPatch.getToolbarButtonOrder(order, msg)
            }
        }
    }

    runCatching {
        val mediaRouteButtonClass = Class.forName(
            "androidx.mediarouter.app.MediaRouteButton",
            false,
            NavigationBarPatch::class.java.classLoader,
        )
        mediaRouteButtonClass.getMethod("setVisibility", Int::class.javaPrimitiveType).hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                val visibility = param.args.getOrNull(0) as? Int ?: return@before
                param.args[0] = NavigationBarPatch.getToolbarCastButtonVisibility(view, visibility)
            }
        }
        View::class.java.getMethod("setEnabled", Boolean::class.javaPrimitiveType).hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                if (mediaRouteButtonClass.isInstance(view)) {
                    val enabled = param.args.getOrNull(0) as? Boolean ?: return@before
                    param.args[0] = NavigationBarPatch.getToolbarCastButtonEnabled(view, enabled)
                }
            }
        }
    }

    runCatching {
        PagePivotIdentifierFingerprint.hookMethod {
            after { param ->
                val opt = param.result as? java.util.Optional<*> ?: return@after
                val pivot = opt.orElse(null) as? String ?: return@after
                val wrapper = param.args.getOrNull(0) ?: return@after
                val endpoint = wrapper.javaClass.methods
                    .firstOrNull {
                        it.parameterCount == 0 &&
                            it.returnType != Void.TYPE &&
                            !it.returnType.isPrimitive &&
                            it.declaringClass != Any::class.java &&
                            (com.google.protobuf.MessageLite::class.java.isAssignableFrom(it.returnType) ||
                                io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite(
                                    runCatching { it.invoke(wrapper) }.getOrNull()
                                ) != null)
                    }
                    ?.let { runCatching { it.invoke(wrapper) }.getOrNull() }
                    ?.let {
                        io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite(it)
                            ?: (it as? com.google.protobuf.MessageLite)
                    } ?: return@after
                val updated = NavigationBarPatch.getDownloadsPivotIdentifier(pivot, endpoint)
                if (updated !== pivot) {
                    param.result = java.util.Optional.ofNullable(updated)
                }
            }
        }
    }

    runCatching {
        val enumConvertMethod = ::AutoHideNavBehaviorEnumMethod.method
        AutoHideNavBehaviorFingerprint.hookMethod(
            scopedHook(enumConvertMethod) {
                after { param ->
                    param.result = NavigationBarPatch.getFeedScrollNavigationBarBehavior()
                }
            }
        )
    }

    runCatching {
        PivotBarNarrowChangedFingerprint.hookMethod(
            scopedHook(::PivotBarNarrowBoolMethod.method) {
                after { param ->
                    val orig = param.result as? Boolean ?: return@after
                    param.result = NavigationBarPatch.enableNarrowNavigationButton(orig)
                }
            }
        )
    }

    runCatching {
        ToolbarCompanionButtonFingerprint.hookMethod {
            after { param ->
                @Suppress("UNCHECKED_CAST")
                val arr = param.args.getOrNull(2) as? android.util.SparseArray<Any?> ?: return@after
                NavigationBarPatch.addToolbarCompanionButton(arr)
                NavigationBarPatch.getToolbarCompanionButtonId()
            }
        }
    }

    runCatching {
        ToolbarCastButtonVisibilityFingerprint.hookMethod {
            before { param ->
                val v = param.thisObject as? View ?: return@before
                val vis = param.args.getOrNull(0) as? Int ?: return@before
                param.args[0] = NavigationBarPatch.getToolbarCastButtonVisibility(v, vis)
            }
        }
    }

    runCatching {
        ToolbarCastButtonEnabledFingerprint.hookMethod {
            before { param ->
                val v = param.thisObject as? View ?: return@before
                val enabled = param.args.getOrNull(0) as? Boolean ?: return@before
                param.args[0] = NavigationBarPatch.getToolbarCastButtonEnabled(v, enabled)
            }
        }
    }

    runCatching {
        ToolbarSettingsButtonFingerprint.hookMethod {
            before { param ->
                @Suppress("UNCHECKED_CAST")
                val list = param.args.getOrNull(0) as? MutableList<com.google.protobuf.MessageLite> ?: return@before
                NavigationBarPatch.createToolbarSettingsButton(list)
            }
        }
    }
}

private object ToolbarCompanionButtonFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "V",
    parameters = listOf("L", "L", "Landroid/util/SparseArray;"),
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("toolbar_companion_button")),
)

private object ToolbarCastButtonVisibilityFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    name = "setVisibility",
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("toolbar_cast_button")),
)

private object ToolbarCastButtonEnabledFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    name = "setEnabled",
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("toolbar_cast_button")),
)

private object ToolbarSettingsButtonFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/util/List;"),
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("toolbar_settings_button")),
)

private object SidePaneBottomPaddingFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.DIMEN,
            "parent_view_width_in_wide_mode",
        ),
        io.github.a092devs.nexfusion.morphe.literal(45700803L),
        io.github.a092devs.nexfusion.morphe.methodCall(
            definingClass = "Landroid/widget/FrameLayout;",
            name = "setPadding",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(15),
        ),
    ),
)

private object ToolBarButtonBaseFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(io.github.a092devs.nexfusion.morphe.ResourceType.ID, "menu_item_view"),
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Landroid/view/MenuItem;", name = "setShowAsAction"),
    ),
)

private val ToolBarButtonOrderMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        classFingerprint = ToolBarButtonBaseFingerprint,
        returnType = "I",
        parameters = listOf(),
        filters = listOf(io.github.a092devs.nexfusion.morphe.literal(1000L)),
    )()
}

private val ToolBarButtonRendererField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    val cls = ToolBarButtonBaseFingerprint().declaredClass!!
    cls.fields.first { f ->
        !java.lang.reflect.Modifier.isStatic(f.modifiers) &&
            (f.typeName.contains("TopBarRenderer") || f.typeName.contains("OuterClass"))
    }
}

private object ListScrolledFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    definingClass = "Landroid/support/v7/widget/RecyclerView;",
    returnType = "V",
    parameters = listOf("I", "I"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "onScrollChanged",
        ),
    ),
)

private val pivotBytesExtractorCache = java.util.concurrent.ConcurrentHashMap<Class<*>, (Any) -> ByteArray>()

private fun getPivotBarBytes(pivotBarItem: Any): ByteArray {
    if (pivotBarItem is ByteArray) return pivotBarItem
    val extractor = pivotBytesExtractorCache.computeIfAbsent(pivotBarItem.javaClass) { itemClass ->
        val direct = runCatching { itemClass.getMethod("toByteArray") }.getOrNull()
        if (direct != null) {
            return@computeIfAbsent { obj -> direct.invoke(obj) as ByteArray }
        }
        var cls: Class<*>? = itemClass
        while (cls != null && cls != Any::class.java) {
            for (field in cls.declaredFields) {
                if (java.lang.reflect.Modifier.isStatic(field.modifiers) || field.type.isPrimitive) continue
                val fieldToBytes = runCatching { field.type.getMethod("toByteArray") }.getOrNull() ?: continue
                field.isAccessible = true
                return@computeIfAbsent { obj ->
                    val value = field.get(obj)
                    if (value != null) fieldToBytes.invoke(value) as ByteArray else ByteArray(0)
                }
            }
            cls = cls.superclass
        }
        { obj ->
            var c: Class<*>? = obj.javaClass
            var result = ByteArray(0)
            outer@ while (c != null && c != Any::class.java) {
                for (field in c.declaredFields) {
                    if (java.lang.reflect.Modifier.isStatic(field.modifiers) || field.type.isPrimitive) continue
                    field.isAccessible = true
                    val value = runCatching { field.get(obj) }.getOrNull() ?: continue
                    val m = runCatching { value.javaClass.getMethod("toByteArray") }.getOrNull() ?: continue
                    result = m.invoke(value) as ByteArray
                    break@outer
                }
                c = c.superclass
            }
            result
        }
    }
    return extractor(pivotBarItem)
}

fun getPivotBarItemProto(pivotBarItem: Any): app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemBytes {
    return app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemBytes.parseFrom(getPivotBarBytes(pivotBarItem))
}

fun getPivotBarItemRenderer(pivotBarItem: Any): app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemRenderer? {
    val bytes = runCatching { getPivotBarBytes(pivotBarItem) }.getOrNull() ?: return null
    if (bytes.isEmpty()) return null

    val fromWrapper = runCatching {
        val item = app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemBytes.parseFrom(bytes)
        when {
            item.hasPivotBarItemRenderer() ->
                app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemRenderer.parseFrom(item.pivotBarItemRenderer)
            item.hasPivotBarIconOnlyItemRenderer() -> {
                val iconOnly = app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarIconOnlyItemRendererBytes.parseFrom(item.pivotBarIconOnlyItemRenderer)
                app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemRenderer.newBuilder()
                    .setPivotIdentifier(iconOnly.pivotIdentifier)
                    .setAccessibility(
                        app.morphe.extension.shared.innertube.GuideResponseOuterClass.Accessibility.newBuilder()
                            .setAccessibilityData(
                                app.morphe.extension.shared.innertube.GuideResponseOuterClass.AccessibilityData.newBuilder()
                                    .setLabel(iconOnly.accessibility.runs.text)
                            )
                    )
                    .build()
            }
            else -> null
        }
    }.getOrNull()
    if (fromWrapper != null) return fromWrapper

    val fromDirect = runCatching {
        app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemRenderer.parseFrom(bytes)
    }.getOrNull()?.takeIf { it.pivotIdentifier.isNotEmpty() }
    if (fromDirect != null) return fromDirect

    val fromIconOnly = runCatching {
        val iconOnly = app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarIconOnlyItemRendererBytes.parseFrom(bytes)
        if (iconOnly.pivotIdentifier.isNotEmpty()) {
            app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemRenderer.newBuilder()
                .setPivotIdentifier(iconOnly.pivotIdentifier)
                .setAccessibility(
                    app.morphe.extension.shared.innertube.GuideResponseOuterClass.Accessibility.newBuilder()
                        .setAccessibilityData(
                            app.morphe.extension.shared.innertube.GuideResponseOuterClass.AccessibilityData.newBuilder()
                                .setLabel(iconOnly.accessibility.runs.text)
                        )
                )
                .build()
        } else null
    }.getOrNull()
    if (fromIconOnly != null) return fromIconOnly

    // Fallback: scan raw protobuf bytes for top-level string field 1 (pivotIdentifier) or nested 117501096 / 318370163
    return runCatching {
        val cis = com.google.protobuf.CodedInputStream.newInstance(bytes)
        var pivotId: String? = null
        while (!cis.isAtEnd) {
            val tag = cis.readTag()
            if (tag == 0) break
            val fieldNumber = tag ushr 3
            val wireType = tag and 7
            if (fieldNumber == 1 && wireType == 2) {
                pivotId = cis.readString()
                break
            }
            cis.skipField(tag)
        }
        pivotId?.takeIf { it.isNotEmpty() }?.let { id ->
            app.morphe.extension.shared.innertube.GuideResponseOuterClass.PivotBarItemRenderer.newBuilder()
                .setPivotIdentifier(id)
                .build()
        }
    }.getOrNull()
}

fun isPivotBar(view: View?): Boolean {
    return view != null && view.javaClass.name.endsWith("PivotBar")
}

fun setNavigationBarSystemButtonsRoom(navigationBar: View?, room: Int) {
    if (navigationBar == null) return
    runCatching {
        val cls = navigationBar.javaClass
        val m = cls.methods.firstOrNull { it.name == "patch_setSystemButtonsRoom" }
        if (m != null) {
            m.invoke(navigationBar, room)
        } else {
            cls.declaredFields.firstOrNull { it.type == Int::class.javaPrimitiveType }?.let { f ->
                f.isAccessible = true
                f.setInt(navigationBar, room)
            }
        }
    }
}

private object PagePivotIdentifierFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    accessFlags = listOf(
        io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
        io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
    ),
    returnType = "Lj\$/util/Optional;",
    parameters = listOf("L"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_VIRTUAL,
            parameters = listOf(),
            returnType = "L",
        ),
        io.github.a092devs.nexfusion.morphe.string("FElibrary"),
    ),
)

private object AutoHideNavBehaviorFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    accessFlags = listOf(
        io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
        io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
    ),
    returnType = "V",
    parameters = listOf("Landroid/support/v7/widget/RecyclerView;", "I", "I"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(
            "Landroid/view/ViewConfiguration;->get(Landroid/content/Context;)Landroid/view/ViewConfiguration;"
        ),
        io.github.a092devs.nexfusion.morphe.methodCall(
            smali = "Landroid/view/ViewConfiguration;->getScaledTouchSlop()I",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
        ),
        io.github.a092devs.nexfusion.morphe.fieldAccess(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET,
            type = "I",
        ),
        io.github.a092devs.nexfusion.morphe.methodCall(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_STATIC,
            parameters = listOf("I"),
            returnType = "I",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

private val AutoHideNavBehaviorEnumMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    AutoHideNavBehaviorFingerprint.instructionMatches.last().instruction.methodRef!!
}

private object PivotBarNarrowChangedFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    definingClass = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;",
    name = "onConfigurationChanged",
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.opcode(io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_STATIC),
        io.github.a092devs.nexfusion.morphe.opcode(
            io.github.a092devs.nexfusion.morphe.Opcode.MOVE_RESULT,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

private val PivotBarNarrowBoolMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    PivotBarNarrowChangedFingerprint.instructionMatches.first().instruction.methodRef!!
}
