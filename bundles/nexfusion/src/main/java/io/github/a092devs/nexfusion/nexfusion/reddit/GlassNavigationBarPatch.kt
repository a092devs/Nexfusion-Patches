// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import android.graphics.Canvas
import android.view.View
import app.morphe.extension.reddit.patches.GlassNavigationBarPatch as ExtGlassNav
import app.morphe.extension.reddit.settings.Settings
import app.morphe.extension.reddit.utils.ComposeUtils
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Field
import java.lang.reflect.Member
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.WeakHashMap

private class ModifierAdapter(var raw: Any) : ComposeUtils.Modifier {
    companion object {
        lateinit var bridge: FastComposeBridge
    }

    override fun patch_drawWithContent(draw: Function1<*, *>): Any =
        bridge.wrapModifier(bridge.drawWithContentMethod.invoke(null, raw, bridge.wrapDrawFunction(draw))!!)

    override fun patch_offset(x: Float, y: Float): Any =
        bridge.wrapModifier(bridge.offsetMethod.invoke(null, raw, x, y)!!)

    override fun patch_padding(start: Float, top: Float, end: Float, bottom: Float): Any =
        bridge.wrapModifier(bridge.paddingMethod.invoke(null, raw, start, top, end, bottom)!!)

    override fun patch_windowInsetsPadding(insets: ComposeUtils.WindowInsets): Any = this

    override fun patch_clip(shape: Any): Any = this

    override fun patch_graphicsLayer(block: Function1<*, *>): Any = this

    override fun patch_onGloballyPositioned(callback: Function1<*, *>?): Any = this

    override fun patch_wrapContentHeight(alignmentBias: Float, unbounded: Boolean): Any = this

    override fun patch_requiredHeight(heightDp: Float): Any = this

    override fun patch_then(other: Any): Any =
        bridge.thenMethod?.let { m -> bridge.wrapModifier(m.invoke(raw, unwrapModifier(other))!!) } ?: this
}

private fun unwrapModifier(obj: Any): Any =
    if (obj is ModifierAdapter) obj.raw else obj

private class ComposeCanvasAdapter : ComposeUtils.ComposeCanvas {
    lateinit var raw: Any

    override fun patch_getNativeCanvas(): Canvas =
        ModifierAdapter.bridge.internalCanvasField.get(raw) as Canvas

    override fun patch_setNativeCanvas(canvas: Canvas) {
        ModifierAdapter.bridge.internalCanvasField.set(raw, canvas)
    }
}

private class ContentDrawScopeAdapter : ComposeUtils.ContentDrawScope {
    var raw: Any? = null
    private val canvasAdapter = ComposeCanvasAdapter()

    override fun patch_getCanvas(): ComposeUtils.ComposeCanvas {
        val r = raw!!
        val b = ModifierAdapter.bridge
        val drawContext = b.drawContextMethod.invoke(r)!!
        canvasAdapter.raw = b.drawContextCanvasMethod.invoke(drawContext)!!
        return canvasAdapter
    }

    override fun patch_getSize(): Long =
        ModifierAdapter.bridge.drawScopeSizeMethod.invoke(raw!!) as Long

    override fun patch_drawContent() {
        ModifierAdapter.bridge.drawContentMethod.invoke(raw!!)
    }

    override fun patch_drawRoundRect(color: Long, topLeft: Long, size: Long, cornerRadius: Long) {
        ModifierAdapter.bridge.drawRoundRectMethod.invoke(
            null,
            raw!!,
            color,
            topLeft,
            size,
            cornerRadius,
            null,
            0f,
            0xf0,
        )
    }
}

private class FastComposeBridge(
    val drawWithContentMethod: Method,
    val offsetMethod: Method,
    val paddingMethod: Method,
    val drawContentMethod: Method,
    val drawContextMethod: Method,
    val drawContextCanvasMethod: Method,
    val internalCanvasField: Field,
    val drawScopeSizeMethod: Method,
    val drawRoundRectMethod: Method,
    private val backgroundMethod: Method,
    private val railBackgroundMethod: Method,
) {
    private val appFunction1Class: Class<*> = drawWithContentMethod.parameterTypes[1]
    val thenMethod: Method? = runCatching {
        val modCls = drawWithContentMethod.parameterTypes[0]
        modCls.declaredMethods.firstOrNull {
            it.parameterCount == 1 && it.parameterTypes[0] == modCls && it.returnType == modCls
        }?.apply { isAccessible = true }
    }.getOrNull()
    private val sameFunction1Type: Boolean = appFunction1Class === Function1::class.java
    private val drawProxyCache = WeakHashMap<Function1<*, *>, Any>()
    private val mainScopeAdapter = ContentDrawScopeAdapter()
    private var mainThreadInContentDraw = false
    private val mainThread = android.os.Looper.getMainLooper().thread
    private val scopeThreadLocal = ThreadLocal.withInitial { ContentDrawScopeAdapter() }
    private val inContentDraw = ThreadLocal.withInitial { false }

    init {
        drawWithContentMethod.isAccessible = true
        offsetMethod.isAccessible = true
        paddingMethod.isAccessible = true
        drawContentMethod.isAccessible = true
        drawContextMethod.isAccessible = true
        drawContextCanvasMethod.isAccessible = true
        internalCanvasField.isAccessible = true
        drawScopeSizeMethod.isAccessible = true
        drawRoundRectMethod.isAccessible = true
        backgroundMethod.isAccessible = true
        railBackgroundMethod.isAccessible = true
        ModifierAdapter.bridge = this
    }

    fun wrapModifier(rawModifier: Any): ComposeUtils.Modifier =
        if (rawModifier is ComposeUtils.Modifier) rawModifier else ModifierAdapter(rawModifier)

    fun wrapDrawFunction(fn: Function1<*, *>): Any {
        synchronized(drawProxyCache) {
            drawProxyCache[fn]?.let { return it }
        }
        val isPageContentDraw = fn.javaClass.name.endsWith("\$ContentDraw")
        @Suppress("UNCHECKED_CAST")
        val typedFn = fn as Function1<Any?, Any?>

        fun invokeWithScope(rawScope: Any?): Any? {
            if (rawScope == null) return null
            val onMain = Thread.currentThread() === mainThread
            if (isPageContentDraw) {
                if (if (onMain) mainThreadInContentDraw else inContentDraw.get() == true) {
                    drawContentMethod.invoke(rawScope)
                    return null
                }
                if (onMain) mainThreadInContentDraw = true else inContentDraw.set(true)
                try {
                    if (rawScope is ComposeUtils.ContentDrawScope) {
                        typedFn.invoke(rawScope)
                    } else {
                        val adapter = if (onMain) mainScopeAdapter else scopeThreadLocal.get()!!
                        val prevRaw = adapter.raw
                        adapter.raw = rawScope
                        try {
                            typedFn.invoke(adapter)
                        } finally {
                            adapter.raw = prevRaw
                        }
                    }
                } finally {
                    if (onMain) mainThreadInContentDraw = false else inContentDraw.set(false)
                }
            } else if (rawScope is ComposeUtils.ContentDrawScope) {
                typedFn.invoke(rawScope)
            } else {
                val adapter = if (onMain) mainScopeAdapter else scopeThreadLocal.get()!!
                val prevRaw = adapter.raw
                adapter.raw = rawScope
                try {
                    typedFn.invoke(adapter)
                } finally {
                    adapter.raw = prevRaw
                }
            }
            return null
        }

        val wrapped: Any = if (sameFunction1Type) {
            { rawScope: Any? -> invokeWithScope(rawScope) }
        } else {
            Proxy.newProxyInstance(
                appFunction1Class.classLoader,
                arrayOf(appFunction1Class),
            ) { p, method, args ->
                when (method.name) {
                    "invoke" -> invokeWithScope(args?.getOrNull(0))
                    "hashCode" -> System.identityHashCode(p)
                    "equals" -> p === args?.getOrNull(0)
                    "toString" -> "NexFusionDrawProxy"
                    else -> null
                }
            }
        }
        synchronized(drawProxyCache) {
            drawProxyCache[fn] = wrapped
        }
        return wrapped
    }

    fun wrapNeutralColors(rawColors: Any): ExtGlassNav.NeutralColors {
        return object : ExtGlassNav.NeutralColors {
            override fun patch_getBackground(): Long = backgroundMethod.invoke(rawColors) as Long
            override fun patch_getRailBackground(): Long = railBackgroundMethod.invoke(rawColors) as Long
        }
    }
}

val GlassNavigationBar = patch(
    name = "Glass navigation bar",
    description = "Shows the Reddit bottom navigation bar, or tablet side rail, as a floating translucent glass capsule.",
    use = false,
) {
    val bottomNavBarMember = BottomNavBarFingerprint.memberOrNull
    if (bottomNavBarMember == null) {
        PatcherLog.info { "NexFusion: GlassNavigationBar BottomNavBarFingerprint not found; skipping" }
        return@patch
    }

    val drawWithContentMethod = ::drawWithContentMethodRef.method
    val surfaceMember = ::surfaceMethodRef.member

    val offsetMethod = OffsetFingerprint.memberOrNull as? Method ?: return@patch
    val paddingMethod = PaddingFingerprint.memberOrNull as? Method ?: return@patch
    val drawContentMethod = DrawContentFingerprint.memberOrNull as? Method ?: return@patch
    val drawRoundRectMethod = DrawRoundRectFingerprint.memberOrNull as? Method ?: return@patch
    val drawScopeSizeMethod = ::drawScopeSizeMethodRef.method
    val drawContextMethod = ::drawContextMethodRef.method
    val drawContextCanvasMethod = ::drawContextCanvasMethodRef.method
    val internalCanvasField = ::internalCanvasFieldRef.field.apply { isAccessible = true }

    val backdropMember: Member
    val backgroundMethod: Method
    val modernBackdrop = BottomNavBackdropFingerprint.memberOrNull
    if (modernBackdrop != null) {
        backdropMember = modernBackdrop
        backgroundMethod = ::modernBackgroundMethodRef.method
    } else {
        backdropMember = BottomNavBackdropLegacyFingerprint.memberOrNull ?: return@patch
        backgroundMethod = ::legacyBackgroundMethodRef.method
    }

    val railBgMember = RailBackgroundFingerprint.memberOrNull
    val railBackgroundMethod = if (railBgMember != null) {
        ::railBackgroundMethodRef.method
    } else {
        backgroundMethod
    }

    val bridge = FastComposeBridge(
        drawWithContentMethod = drawWithContentMethod,
        offsetMethod = offsetMethod,
        paddingMethod = paddingMethod,
        drawContentMethod = drawContentMethod,
        drawContextMethod = drawContextMethod,
        drawContextCanvasMethod = drawContextCanvasMethod,
        internalCanvasField = internalCanvasField,
        drawScopeSizeMethod = drawScopeSizeMethod,
        drawRoundRectMethod = drawRoundRectMethod,
        backgroundMethod = backgroundMethod,
        railBackgroundMethod = railBackgroundMethod,
    )

    // Search button (2026.47.0+)
    val navScreenStateCtor = NavScreenContentStateConstructorFingerprint.memberOrNull
    val homeTopBarMember = HomeTopBarFingerprint.memberOrNull
    val screenAttach = ScreenAttachFingerprint.memberOrNull
    val screenDetach = ScreenDetachFingerprint.memberOrNull
    val searchButtonSupported = navScreenStateCtor != null &&
        homeTopBarMember != null &&
        screenAttach != null &&
        screenDetach != null
    if (searchButtonSupported) {
        ExtGlassNav.FeatureSupport.searchButtonSupported = true
        runCatching {
            val supportedMethod = ExtGlassNav::class.java.getDeclaredMethod("isSearchButtonSupported")
            XposedBridge.hookMethod(supportedMethod, XC_MethodReplacement.returnConstant(true))
        }
    }

    // Side rail (tablet layout only — avoids hooking Dp.compareTo / Modifier.then globally on phones)
    if (appContext.resources.configuration.smallestScreenWidthDp >= 600) SideNavRailContentFingerprint.memberOrNull?.let { sideRailMember ->
        val dpCompareMember = ::sideRailDpCompareMethodRef.member
        val railModifierThenMember = ::sideRailModifierThenMethodRef.member
        val labelCtor = ::sideRailLabelCtorRef.member

        XposedBridge.hookMethod(
            sideRailMember,
            scopedHook(dpCompareMember) {
                before { param ->
                    ExtGlassNav.setRailHeight(param.args[0] as Float)
                }
            },
        )
        XposedBridge.hookMethod(
            sideRailMember,
            scopedHook(railModifierThenMember) {
                before { param ->
                    val rawMod = param.args[1] ?: return@before
                    param.args[1] = unwrapModifier(ExtGlassNav.getRailModifier(bridge.wrapModifier(rawMod)))
                }
            },
        )
        XposedBridge.hookMethod(
            labelCtor,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.args[1] = ExtGlassNav.showLabel(param.args[1] as Boolean) as Any
                }
            },
        )
    }

    if (railBgMember != null) {
        val inRailBg = ThreadLocal.withInitial { false }
        val railImpls = runCatching {
            if (java.lang.reflect.Modifier.isAbstract(railBackgroundMethod.modifiers)) {
                ::railBackgroundImplMethods.dexMethodList.mapNotNull { dm ->
                    runCatching { dm.getMethodInstance(classLoader) as? Method }.getOrNull()
                        ?.takeIf { !java.lang.reflect.Modifier.isAbstract(it.modifiers) }
                }
            } else {
                listOf(railBackgroundMethod)
            }
        }.getOrDefault(emptyList())
        for (implMethod in railImpls) {
            runCatching {
                XposedBridge.hookMethod(
                    railBgMember,
                    scopedHook(implMethod) {
                        after { param ->
                            if (inRailBg.get() == true) return@after
                            val rawColors = param.thisObject ?: return@after
                            inRailBg.set(true)
                            try {
                                param.result = ExtGlassNav.getRailBackground(bridge.wrapNeutralColors(rawColors))
                            } finally {
                                inRailBg.set(false)
                            }
                        }
                    },
                )
            }
        }
    }

    // Bottom navigation bar backdrop color
    if (Settings.GLASS_NAVIGATION_BAR.get()) {
        val backdropBackgroundMethod = (
            if (modernBackdrop != null) ::modernBackdropBackgroundMethodRef else ::legacyBackdropBackgroundMethodRef
        ).memberOrNull
        if (backdropBackgroundMethod != null) {
            XposedBridge.hookMethod(
                backdropMember,
                scopedHook(backdropBackgroundMethod) {
                    before { param ->
                        param.args[1] = ExtGlassNav.getBarColor(param.args[1] as Long)
                    }
                },
            )
        }
    }

    val modifierCompanion = runCatching {
        ::modifierCompanionFieldRef.field.apply { isAccessible = true }.get(null)
    }.getOrNull()

    // Screens that use BottomNavScreen scaffold reserve a bottom inset and paint behind it.
    if (Settings.GLASS_NAVIGATION_BAR.get()) {
        runCatching {
            val scaffold = BottomNavScaffoldBackdropFingerprint.memberOrNull
            val background = if (scaffold != null) ::bottomNavScaffoldBackgroundMethodRef.memberOrNull else null
            if (scaffold != null && background != null) {
                XposedBridge.hookMethod(
                    scaffold,
                    scopedHook(background) {
                        before { param -> param.args[1] = 0L }
                    },
                )
            }
            PatcherLog.info { "NexFusion: GlassNav scaffoldBackdrop=${scaffold != null} bg=${background != null}" }
        }
        if (modernBackdrop == null) runCatching {
            val content = BottomNavScreenPaddingFingerprint.memberOrNull
            val padding = if (content != null) ::bottomNavScreenPaddingMethodRef.memberOrNull else null
            if (content != null && padding != null) {
                XposedBridge.hookMethod(
                    content,
                    scopedHook(padding) {
                        before { param ->
                            if (param.args[4] == 50f && appContext.resources.configuration.smallestScreenWidthDp < 600) {
                                param.args[4] = 0f
                            }
                        }
                    },
                )
            }
        }
    }

    // Bottom navigation bar Surface + drawWithContent
    if (Settings.GLASS_NAVIGATION_BAR.get()) {
        XposedBridge.hookMethod(
            bottomNavBarMember,
            scopedHook(drawWithContentMethod) {
                before { param ->
                    val barDraw = ExtGlassNav.getBarDraw(null) ?: return@before
                    param.args[1] = bridge.wrapDrawFunction(barDraw)
                }
            },
        )
        XposedBridge.hookMethod(
            bottomNavBarMember,
            scopedHook(surfaceMember) {
                before { param ->
                    val rawMod = param.args[0] ?: return@before
                    param.args[0] = unwrapModifier(ExtGlassNav.getBarModifier(bridge.wrapModifier(rawMod)))
                    param.args[2] = ExtGlassNav.getBarElevation(param.args[2] as Float)
                    param.args[3] = ExtGlassNav.getBarColor(param.args[3] as Long)
                }
            },
        )
    }

    // BottomNavRowHeight (capsule height + sliding selection row modifier)
    if (Settings.GLASS_NAVIGATION_BAR.get()) BottomNavRowHeightFingerprint.memberOrNull?.let { rowHeightMember ->
        val heightMethod = ::bottomNavRowHeightMethodRef.member
        XposedBridge.hookMethod(
            rowHeightMember,
            scopedHook(heightMethod) {
                before { param ->
                    val h = param.args[1] as? Float ?: return@before
                    if (h == 50f) {
                        param.args[1] = ExtGlassNav.getBarRowHeight(
                            app.morphe.extension.reddit.patches.NavigationLabelSizePatch.getBarRowHeight(h),
                        )
                    }
                }
                after { param ->
                    val rawMod = param.result ?: return@after
                    ExtGlassNav.getBarRowModifier(bridge.wrapModifier(rawMod))?.let {
                        param.result = unwrapModifier(it)
                    }
                }
            },
        )
    }

    // BottomNavBarHeight (total bar height = 50dp row + system nav bar inset)
    // Prevents the floating capsule from clipping/truncating before sliding down on scroll.
    if (Settings.GLASS_NAVIGATION_BAR.get()) BottomNavBarHeightFingerprint.memberOrNull?.let { barHeightMember ->
        XposedBridge.hookMethod(
            barHeightMember,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val totalDp = param.result as? Float ?: return
                    val baseRow = 50f
                    val newRow = ExtGlassNav.getBarRowHeight(
                        app.morphe.extension.reddit.patches.NavigationLabelSizePatch.getBarRowHeight(baseRow),
                    )
                    if (newRow != baseRow) {
                        param.result = totalDp - baseRow + newRow
                    }
                }
            },
        )
    }

    // BottomNavButton (selected pill highlight + top spacing + labels)
    if (Settings.GLASS_NAVIGATION_BAR.get()) runCatching {
        val btnHeightMethod = ::bottomNavButtonHeightMethodRef.member
        val hiddenLabels = java.util.WeakHashMap<Any, Any>()
        var cachedLabelClass: Class<*>? = null
        var cachedTextField: Field? = null
        var cachedShownField: Field? = null
        var cachedLabelCtor: java.lang.reflect.Constructor<*>? = null
        ::bottomNavButtonMethods.dexMethodList.forEach { dexMethod ->
            val btnMethod = dexMethod.toMethod()
            XposedBridge.hookMethod(
                btnMethod,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val labelObj = param.args.getOrNull(0)
                        val selected = param.args.getOrNull(3) as? Boolean ?: return
                        if (labelObj != null) {
                            runCatching {
                                val cls = labelObj.javaClass
                                if (cachedLabelClass !== cls) {
                                    cachedTextField = cls.declaredFields
                                        .firstOrNull { it.type == String::class.java }
                                        ?.apply { isAccessible = true }
                                    cachedShownField = cls.declaredFields
                                        .firstOrNull { it.type == Boolean::class.javaPrimitiveType }
                                        ?.apply { isAccessible = true }
                                    cachedLabelCtor = cls.getDeclaredConstructor(
                                        String::class.java,
                                        Boolean::class.javaPrimitiveType,
                                    ).apply { isAccessible = true }
                                    cachedLabelClass = cls
                                }
                                val textField = cachedTextField
                                val shownField = cachedShownField
                                val barLabel = ExtGlassNav.BarLabel { textField?.get(labelObj) as? String }
                                ExtGlassNav.onBarButton(barLabel, selected)
                                if (shownField != null && shownField.getBoolean(labelObj) &&
                                    !ExtGlassNav.showBarButtonLabel(barLabel, selected)
                                ) {
                                    val hidden = synchronized(hiddenLabels) {
                                        hiddenLabels.getOrPut(labelObj) {
                                            cachedLabelCtor!!.newInstance(textField?.get(labelObj), false)
                                        }
                                    }
                                    param.args[0] = hidden
                                }
                            }
                        }
                        val rawMod = param.args.getOrNull(4)
                        val wrapped = rawMod?.let { bridge.wrapModifier(it) }
                        val updated = ExtGlassNav.getBarButtonModifier(selected, wrapped)
                        if (updated != null) {
                            param.args[4] = unwrapModifier(updated)
                        }
                    }
                },
            )
            XposedBridge.hookMethod(
                btnMethod,
                scopedHook(btnHeightMethod) {
                    before { param ->
                        val space = param.args[1] as? Float ?: return@before
                        if (space == 8f) {
                            param.args[1] = ExtGlassNav.getBarButtonTopSpace(space)
                        }
                    }
                },
            )
        }
    }

    // BottomNavStackHost content modifier (frosted blur) — hook ALL matches (phone + tablet layouts)
    if (Settings.GLASS_NAVIGATION_BAR.get()) runCatching {
        val navStackHostMember = ::navStackHostMethodRef.member
        ::bottomNavStackHostMethods.dexMethodList.forEach { dexMethod ->
            XposedBridge.hookMethod(
                dexMethod.toMethod(),
                scopedHook(navStackHostMember) {
                    before { param ->
                        var flags = param.args[6] as Int
                        if (((flags and 0x2) != 0 || param.args[1] == null) && modifierCompanion != null) {
                            param.args[1] = modifierCompanion
                            flags = flags and 0x2.inv()
                            param.args[6] = flags
                        }
                        val rawMod = param.args[1] ?: return@before
                        param.args[1] = unwrapModifier(ExtGlassNav.getContentModifier(bridge.wrapModifier(rawMod)))
                    }
                },
            )
        }
    }

    // Bar placement (slide + lift) - only hook if lift/blur/search button needs offset tracking
    val needsPlacementHook = Settings.GLASS_NAVIGATION_BAR.get() && (
        Settings.GLASS_NAVIGATION_BAR_POSITION.get() > 0 ||
            Settings.GLASS_NAVIGATION_BAR_STYLE.get() == ExtGlassNav.GlassStyle.FROSTED ||
            (searchButtonSupported && Settings.GLASS_NAVIGATION_BAR_SEARCH_BUTTON.get())
        )
    if (needsPlacementHook) {
        BottomNavBarPlacementFingerprint.memberOrNull?.let { placementMember ->
            val barHeightField = ::barHeightFieldRef.field.apply { isAccessible = true }
            val holderClass = barHeightField.declaringClass
            val placementIsHolder = holderClass.isAssignableFrom(placementMember.declaringClass)
            var cachedHolderField: Field? = if (!placementIsHolder) {
                placementMember.declaringClass.declaredFields.firstOrNull {
                    it.type == holderClass
                }?.apply { isAccessible = true }
            } else {
                null
            }
            var holderFieldResolved = placementIsHolder || cachedHolderField != null
            val roundToIntMember = ::roundToIntMethodRef.member
            val currentThis = ThreadLocal<Any?>()
            XposedBridge.hookMethod(
                placementMember,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        currentThis.set(param.thisObject)
                    }

                    override fun afterHookedMethod(param: MethodHookParam) {
                        currentThis.remove()
                    }
                },
            )
            XposedBridge.hookMethod(
                placementMember,
                scopedHook(roundToIntMember) {
                    before { param ->
                        val outer = currentThis.get() ?: return@before
                        val holder = if (placementIsHolder) {
                            outer
                        } else {
                            if (!holderFieldResolved) {
                                cachedHolderField = outer.javaClass.declaredFields.firstOrNull { f ->
                                    !f.type.isPrimitive && runCatching {
                                        f.isAccessible = true
                                        holderClass.isInstance(f.get(outer))
                                    }.getOrDefault(false)
                                }
                                holderFieldResolved = true
                            }
                            cachedHolderField?.get(outer)
                        } ?: return@before
                        if (!holderClass.isInstance(holder)) return@before
                        val barHeight = runCatching { barHeightField.getInt(holder).toFloat() }.getOrNull() ?: return@before
                        param.args[0] = ExtGlassNav.getBarSlide(param.args[0] as Float, barHeight)
                    }
                },
            )
        }
    }

    // Static bottom navigation bar (Inbox / You tabs)
    if (Settings.GLASS_NAVIGATION_BAR.get()) StaticBottomNavBarFingerprint.memberOrNull?.let { staticBarMember ->
        val staticBarModMethod = ::staticBarModifierMethodRef.member
        val appliedInStaticBar = ThreadLocal.withInitial { false }
        XposedBridge.hookMethod(
            staticBarMember,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    appliedInStaticBar.set(false)
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    appliedInStaticBar.remove()
                }
            },
        )
        XposedBridge.hookMethod(
            staticBarMember,
            scopedHook(staticBarModMethod) {
                before { param ->
                    if (appliedInStaticBar.get() == true) return@before
                    val rawMod = param.args.getOrNull(1) ?: return@before
                    appliedInStaticBar.set(true)
                    param.args[1] = unwrapModifier(ExtGlassNav.getStaticBarModifier(bridge.wrapModifier(rawMod)))
                }
            },
        )
    }

    // Create button offset (2026.45.0+) — only needed when bar position > 0
    if (Settings.GLASS_NAVIGATION_BAR.get() && Settings.GLASS_NAVIGATION_BAR_POSITION.get() > 0) CreateButtonOffsetFingerprint.memberOrNull?.let { createBtnMember ->
        val mathMaxMember = ::createBtnMathMaxMethodRef.member
        XposedBridge.hookMethod(
            createBtnMember,
            scopedHook(mathMaxMember) {
                before { param ->
                    val barHeight = (param.args[0] as Int).toFloat()
                    param.args[0] = Math.round(ExtGlassNav.getCreateButtonOffset(barHeight))
                }
            },
        )
    }

    // Create chat button offset (2026.47.0+)
    CreateChatButtonFingerprint.memberOrNull?.let { createChatMember ->
        XposedBridge.hookMethod(
            createChatMember,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val rawMod = param.args.getOrNull(0) ?: return
                    param.args[0] = unwrapModifier(
                        ExtGlassNav.getCreateChatButtonModifier(bridge.wrapModifier(rawMod), param.args.getOrNull(1)),
                    )
                }
            },
        )
    }

    val searchButtonActive = searchButtonSupported && Settings.GLASS_NAVIGATION_BAR_SEARCH_BUTTON.get()
    val glassEnabled = Settings.GLASS_NAVIGATION_BAR.get()
    if ((glassEnabled || searchButtonActive) && navScreenStateCtor != null) {
        XposedBridge.hookMethod(
            navScreenStateCtor,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (searchButtonActive) {
                        ExtGlassNav.setShowBottomNav(param.args[0] as Boolean)
                    }
                    if (glassEnabled) {
                        param.args[1] = false
                    }
                }
            },
        )
    }
    if (searchButtonActive && navScreenStateCtor != null) {
        val navScreenContentFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "V",
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.checkCast("Lcom/reddit/screen/BaseScreen;"),
                io.github.a092devs.nexfusion.morphe.newInstance(
                    "L" + navScreenStateCtor.declaringClass.name.replace('.', '/') + ";",
                ),
            ),
        )
        navScreenContentFp.memberOrNull?.let { navScreenContentMember ->
            val baseScreenClass = runCatching {
                classLoader.loadClass("com.reddit.screen.BaseScreen")
            }.getOrNull()
            if (baseScreenClass != null) {
                XposedBridge.hookMethod(
                    navScreenContentMember,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val screen = param.args.firstOrNull { baseScreenClass.isInstance(it) } ?: return
                            ExtGlassNav.setComposingScreen(screen)
                        }
                    },
                )
            }
        }
    }
    // Custom feeds & communities list padding behind floating nav bar (#7122)
    runCatching {
        val rvClass = classLoader.loadClass("androidx.recyclerview.widget.RecyclerView")
        val rvSetLayoutManager = rvClass.methods
            .firstOrNull { it.name == "setLayoutManager" && it.parameterCount == 1 }
        if (rvSetLayoutManager != null) {
            listOf(
                "Lcom/reddit/screen/customfeed/mine/MyCustomFeedsScreen;" to { vg: android.view.ViewGroup ->
                    ExtGlassNav.setCustomFeedsListPadding(vg)
                },
                "Lcom/reddit/screen/customfeed/communitylist/CustomFeedCommunityListScreen;" to { vg: android.view.ViewGroup ->
                    ExtGlassNav.setCustomFeedCommunitiesListPadding(vg)
                },
            ).forEach { (definingCls, paddingFn) ->
                runCatching {
                    val fp = io.github.a092devs.nexfusion.morphe.Fingerprint(
                        definingClass = definingCls,
                        returnType = "Landroid/view/View;",
                        filters = listOf(
                            io.github.a092devs.nexfusion.morphe.methodCall(
                                definingClass = "Landroidx/recyclerview/widget/RecyclerView;",
                                name = "setLayoutManager",
                            ),
                        ),
                    )
                    fp.memberOrNull?.let { m ->
                        XposedBridge.hookMethod(
                            m,
                            scopedHook(rvSetLayoutManager) {
                                after { p ->
                                    val vg = p.thisObject as? android.view.ViewGroup ?: return@after
                                    paddingFn(vg)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
    // Search button hooks (2026.47.0+)
    if (searchButtonSupported && Settings.GLASS_NAVIGATION_BAR_SEARCH_BUTTON.get()) {
        runCatching {
            val menuInvoke = ::homeMenuInvokeMethodRef.member
            val searchFieldMethod = ::homeSearchFieldMethodRef.method
            val avatarMember = ::homeAvatarMethodRef.member
            val modifierClass = drawWithContentMethod.parameterTypes[0]
            XposedBridge.hookMethod(
                screenAttach!!,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        ExtGlassNav.onScreenAttached(param.thisObject, param.args[0] as? View)
                    }
                },
            )
            XposedBridge.hookMethod(
                screenDetach!!,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        ExtGlassNav.onScreenDetached(param.thisObject, param.args[0] as? View)
                    }
                },
            )
            if (!java.lang.reflect.Modifier.isAbstract(menuInvoke.modifiers)) {
                XposedBridge.hookMethod(
                    homeTopBarMember!!,
                    scopedHook(menuInvoke) {
                        before { param ->
                            val rawMod = param.args.getOrNull(0) ?: return@before
                            if (modifierClass.isInstance(rawMod)) {
                                param.args[0] = unwrapModifier(ExtGlassNav.getTopBarButtonModifier(bridge.wrapModifier(rawMod)))
                            }
                        }
                    },
                )
            }
            val fieldParams = searchFieldMethod.parameterTypes
            val clickIdx = fieldParams.indexOfFirst { it.name == "kotlin.jvm.functions.Function0" }
            val modIdx = fieldParams.indexOfFirst { it == modifierClass }
            XposedBridge.hookMethod(
                homeTopBarMember!!,
                scopedHook(searchFieldMethod) {
                    before { param ->
                        if (clickIdx >= 0) {
                            val rawFn = param.args[clickIdx]
                            if (rawFn != null) {
                                val fn0Class = fieldParams[clickIdx]
                                val invokeMethod = fn0Class.getMethod("invoke")
                                val wrappedFn: () -> Any? = { invokeMethod.invoke(rawFn) }
                                val resultFn = ExtGlassNav.getSearchFieldClick(wrappedFn)
                                param.args[clickIdx] = Proxy.newProxyInstance(
                                    fn0Class.classLoader,
                                    arrayOf(fn0Class),
                                ) { proxy, method, mArgs ->
                                    when (method.name) {
                                        "invoke" -> resultFn.invoke()
                                        "equals" -> proxy === mArgs?.getOrNull(0)
                                        "hashCode" -> System.identityHashCode(proxy)
                                        "toString" -> "NexFusionSearchClickProxy"
                                        else -> null
                                    }
                                }
                            }
                        }
                        if (modIdx >= 0) {
                            val rawMod = param.args[modIdx]
                            if (rawMod != null) {
                                param.args[modIdx] = unwrapModifier(ExtGlassNav.getSearchFieldModifier(bridge.wrapModifier(rawMod)))
                            }
                        }
                    }
                },
            )
            val avatarModIdx = (avatarMember as? Method)?.parameterTypes?.indexOfFirst { it == modifierClass } ?: 2
            if (avatarModIdx >= 0) {
                XposedBridge.hookMethod(
                    homeTopBarMember,
                    scopedHook(avatarMember) {
                        before { param ->
                            val rawMod = param.args[avatarModIdx] ?: return@before
                            param.args[avatarModIdx] = unwrapModifier(ExtGlassNav.getTopBarButtonModifier(bridge.wrapModifier(rawMod)))
                        }
                    },
                )
            }
        }.onFailure {
            PatcherLog.error(it) { "NexFusion: GlassNavigationBar optional search button hooks skipped" }
        }
    }
}
