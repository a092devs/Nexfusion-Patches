// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import app.morphe.extension.reddit.patches.HideCommunityMenuBadgePatch
import app.morphe.extension.reddit.patches.HideInAppToastsPatch
import app.morphe.extension.reddit.patches.HidePinnedPostsPatch
import app.morphe.extension.reddit.patches.RecentlyVisitedLimitPatch
import app.morphe.extension.reddit.patches.HideInteractivePostsPatch
import app.morphe.extension.reddit.patches.SharePostContentPatch
import com.reddit.domain.model.Link
import io.github.a092devs.nexfusion.HookDsl
import io.github.a092devs.nexfusion.IScopedHookCallback
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Proxy

private object SharePostSubjectFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("L", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
    filters = listOf(
        checkCast("Lcom/reddit/domain/model/Link;"),
        methodCall(
            definingClass = "Lcom/reddit/domain/model/Link;",
            name = "getSubredditNamePrefixed"
        ),
        string("] ")
    )
)

private fun sharePostAppTargetFingerprint(definingClass: String) = Fingerprint(
    definingClass = definingClass,
    returnType = "Ljava/lang/Object;",
    parameters = listOf("L", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
    filters = listOf(
        methodCall(
            returnType = "Landroid/content/Intent;"
        ),
        methodCall(
            parameters = listOf(
                "Landroid/content/Context;",
                "Landroid/content/Intent;",
                "Ljava/lang/String;"
            ),
            returnType = "V"
        )
    )
)

private fun sharePostAppTargetLegacyFingerprint(definingClass: String) = Fingerprint(
    definingClass = definingClass,
    returnType = "Ljava/lang/Object;",
    parameters = listOf("L", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
    filters = listOf(
        methodCall(
            returnType = "Landroid/content/Intent;"
        ),
        methodCall(
            definingClass = "Landroid/app/Activity;",
            name = "startActivity",
            parameters = listOf("Landroid/content/Intent;")
        )
    )
)

private val sharePostSubjectMethods = findMethodListDirect {
    SharePostSubjectFingerprint.matchAll().map { it.method }
}

private val sharePostTargetHooks = findMethodListDirect {
    SharePostSubjectFingerprint.matchAll().mapNotNull { subject ->
        val defClass = "L${subject.method.className.replace('.', '/')};"
        runCatching { sharePostAppTargetFingerprint(defClass)() }.getOrNull()
            ?: runCatching { sharePostAppTargetLegacyFingerprint(defClass)() }.getOrNull()
    }
}

private val sharePostLaunchMethods = findMethodListDirect {
    SharePostSubjectFingerprint.matchAll().mapNotNull { subject ->
        val defClass = "L${subject.method.className.replace('.', '/')};"
        val fp = sharePostAppTargetFingerprint(defClass)
        val match = runCatching { fp.match() }.getOrNull()
            ?: runCatching { sharePostAppTargetLegacyFingerprint(defClass).match() }.getOrNull()
            ?: return@mapNotNull null
        match.instructionMatches.last().instruction.methodRef
    }
}

val SharePostContent = patch(
    name = "Share post content",
    description = "Adds an option to share the image, video or text of a post instead of its link " +
        "when using app shortcuts or \"Share via...\" in the share sheet.",
    use = false,
) {
    runCatching {
        val getSubredditHook = scopedHook(
            DexMethod("Lcom/reddit/domain/model/Link;->getSubredditNamePrefixed()Ljava/lang/String;").toMember()
        ) {
            before { param ->
                val link = param.thisObject as? Link ?: return@before
                SharePostContentPatch.setLink(link)
            }
        }

        ::sharePostSubjectMethods.dexMethodList.forEach { subjectMethod ->
            subjectMethod.hookMethod {
                before {
                    SharePostContentPatch.clearLink()
                }
            }
            subjectMethod.hookMethod(getSubredditHook)
        }

        val targetMethods = ::sharePostTargetHooks.dexMethodList
        val launchMethods = ::sharePostLaunchMethods.dexMethodList
        targetMethods.zip(launchMethods).forEach { (targetMethod, launchMethod) ->
            targetMethod.hookMethod(
                scopedHook(launchMethod.toMember()) {
                    before { param ->
                        val args = param.args
                        val context: Context?
                        val intent: Intent?
                        if (args.size >= 2 && args[0] is Context && args[1] is Intent) {
                            context = args[0] as Context
                            intent = args[1] as Intent
                        } else if (args.size == 1 && args[0] is Intent && param.thisObject is Activity) {
                            context = param.thisObject as Activity
                            intent = args[0] as Intent
                        } else {
                            return@before
                        }
                        if (SharePostContentPatch.onShare(context, intent)) {
                            param.result = null
                        }
                    }
                }
            )
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: SharePostContent hook failed" } }
}

private object CommunityMenuBadgeFingerprint : Fingerprint(
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Lcom/reddit/ui/compose/ds/BadgeSentiment;",
            name = "Brand"
        ),
        string("community_menu_badge", location = MatchAfterWithin(5)),
        methodCall(
            opcode = Opcode.INVOKE_STATIC_RANGE,
            parameters = listOf(
                "Ljava/lang/String;",
                "L",
                "Lcom/reddit/ui/compose/ds/BadgeSentiment;",
                "Z",
                "Z",
                "L",
                "L",
                "I",
                "I"
            ),
            returnType = "V",
            location = MatchAfterWithin(12)
        ),
        opcode(Opcode.GOTO, location = MatchAfterImmediately())
    )
)

private val communityMenuBadgeCallMethod = findMethodDirect {
    CommunityMenuBadgeFingerprint.instructionMatches[2].instruction.methodRef!!
}

val HideCommunityMenuBadge = patch(
    name = "Hide community menu badge",
    description = "Adds an option to hide the red dot on the community menu button.",
    use = false,
) {
    runCatching {
        val badgeMember = ::communityMenuBadgeCallMethod.member
        CommunityMenuBadgeFingerprint.hookMethod(
            scopedHook(badgeMember) {
                before { param ->
                    if (HideCommunityMenuBadgePatch.hideCommunityMenuBadge()) {
                        param.result = null
                    }
                }
            }
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: HideCommunityMenuBadge hook failed" } }
}

private object InteractiveFeedElementProcessorFingerprint : Fingerprint(
    returnType = "Lkotlin/Pair;",
    parameters = listOf(
        "Lcom/reddit/feeds/data/FeedType;",
        "Ljava/util/List;",
        "Ljava/util/List;"
    ),
    filters = listOf(
        methodCall(
            smali = "Lkotlin/Pair;-><init>(Ljava/lang/Object;Ljava/lang/Object;)V"
        )
    )
)

private object CustomPostFeedElementResourcesFingerprint : Fingerprint(
    returnType = "Ljava/util/List;",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            smali = "Lcom/reddit/qsf/components/QsfContentType;->CUSTOM_POST_WEBVIEW:Lcom/reddit/qsf/components/QsfContentType;"
        ),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            smali = "Lcom/reddit/qsf/components/QsfSourceName;->CUSTOM_POST_FEED_ELEMENT:Lcom/reddit/qsf/components/QsfSourceName;"
        )
    )
)

private object CustomPostFeedElementConstructorFingerprint : Fingerprint(
    classFingerprint = CustomPostFeedElementResourcesFingerprint,
    name = "<init>",
    returnType = "V"
)

val HideInteractivePosts = patch(
    name = "Hide interactive posts",
    description = "Adds an option to hide game and other interactive app posts from the home feed and other recommended feeds.",
    use = false,
) {
    runCatching {
        val listingClass = classLoader.loadClass("com.reddit.domain.model.listing.Listing")
        val linkClass = classLoader.loadClass("com.reddit.domain.model.Link")
        val childrenField = listingClass.getDeclaredField("children").apply { isAccessible = true }
        val customPostField = linkClass.declaredFields.firstOrNull {
            it.name == "isDevPlatformCustomPost" && it.type == Boolean::class.javaPrimitiveType
        }?.apply { isAccessible = true }

        if (customPostField != null) {
            XposedBridge.hookAllConstructors(
                listingClass,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val listing = param.thisObject ?: return
                        @Suppress("UNCHECKED_CAST")
                        val children = childrenField.get(listing) as? List<Any?> ?: return
                        val filtered = children.filterNot { item ->
                            item != null && linkClass.isInstance(item) &&
                                runCatching { customPostField.getBoolean(item) }.getOrDefault(false)
                        }
                        if (filtered.size != children.size) {
                            val testCustom = Proxy.newProxyInstance(
                                HideInteractivePostsPatch.CustomPostLink::class.java.classLoader,
                                arrayOf(HideInteractivePostsPatch.CustomPostLink::class.java)
                            ) { _, method, _ ->
                                if (method.name == "patch_isDevPlatformCustomPost") true else null
                            }
                            if (HideInteractivePostsPatch.filterLinks(listOf(testCustom)).isEmpty()) {
                                childrenField.set(listing, filtered)
                            }
                        }
                    }
                }
            )
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: HideInteractivePosts Listing hook failed" } }

    val linkIdMethodCache = java.util.concurrent.ConcurrentHashMap<Class<*>, java.util.Optional<java.lang.reflect.Method>>()
    fun getLinkIdFast(obj: Any): String? {
        val method = linkIdMethodCache.computeIfAbsent(obj.javaClass) { cls ->
            java.util.Optional.ofNullable(runCatching { cls.getMethod("getLinkId") }.getOrNull())
        }.orElse(null) ?: return null
        return runCatching { method.invoke(obj) as? String }.getOrNull()
    }

    runCatching {
        CustomPostFeedElementConstructorFingerprint.hookMethod {
            after { param ->
                val obj = param.thisObject ?: return@after
                val linkId = getLinkIdFast(obj) ?: return@after
                HideInteractivePostsPatch.setCustomPost(HideInteractivePostsPatch.FeedElement { linkId })
            }
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: HideInteractivePosts CustomPost hook failed" } }

    runCatching {
        InteractiveFeedElementProcessorFingerprint.hookMethod {
            before { param ->
                val feedType = param.args[0] ?: return@before
                @Suppress("UNCHECKED_CAST")
                val elements = param.args[1] as? List<Any?> ?: return@before
                if (elements.isEmpty()) return@before
                val ids = arrayOfNulls<String>(elements.size)
                val wrapped = ArrayList<Any?>(elements.size)
                for (i in elements.indices) {
                    val elem = elements[i]
                    if (elem == null) {
                        wrapped.add(null)
                    } else {
                        val linkId = getLinkIdFast(elem)
                        ids[i] = linkId
                        wrapped.add(if (linkId != null) HideInteractivePostsPatch.FeedElement { linkId } else elem)
                    }
                }
                val filteredWrapped = HideInteractivePostsPatch.filterFeedElements(feedType, wrapped)
                if (filteredWrapped.size != wrapped.size) {
                    val keptIds = HashSet<String>(filteredWrapped.size)
                    for (item in filteredWrapped) {
                        (item as? HideInteractivePostsPatch.FeedElement)?.linkId?.let { keptIds.add(it) }
                    }
                    val filteredElements = ArrayList<Any?>(filteredWrapped.size)
                    for (i in elements.indices) {
                        val elem = elements[i] ?: continue
                        val linkId = ids[i]
                        if (linkId == null || linkId in keptIds) {
                            filteredElements.add(elem)
                        }
                    }
                    param.args[1] = filteredElements
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: HideInteractivePosts FeedElementProcessor hook failed" } }
}

private object ComposeToastPlacementFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Lcom/reddit/ui/compose/ds/ToastPosition;"),
        methodCall(smali = "Ljava/lang/System;->nanoTime()J"),
        methodCall(
            name = "setValue",
            parameters = listOf("Ljava/lang/Object;"),
            returnType = "V",
            location = MatchAfterWithin(12)
        ),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            smali = "Landroidx/compose/ui/unit/LayoutDirection;->Ltr:Landroidx/compose/ui/unit/LayoutDirection;"
        ),
    )
)

private object ToastWindowFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "I"),
    filters = listOf(
        string("Toast"),
        methodCall(definingClass = "Landroid/view/WindowManager\$LayoutParams;", name = "setTitle"),
        string("Can't show an already-dismissed toast")
    )
)

private val composeToastPlaceMethods = findMethodListDirect {
    ComposeToastPlacementFingerprint.match().method.instructions
        .mapNotNull { it.methodRef }
        .filter { it.className.contains("PlacementScope") }
        .distinct()
}

val HideInAppToasts = patch(
    name = "Hide in-app toasts",
    description = "Adds an option to hide Reddit's in-app toast messages.",
    use = false,
) {
    runCatching {
        ToastWindowFingerprint.hookMethod(
            scopedHook(DexMethod("Landroid/view/WindowManager\$LayoutParams;->setTitle(Ljava/lang/CharSequence;)V").toMember()) {
                after { param ->
                    val params = param.thisObject as? WindowManager.LayoutParams ?: return@after
                    HideInAppToastsPatch.hideToastWindow(params)
                }
            }
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: HideInAppToasts ToastWindow hook failed" } }

    runCatching {
        val placeHook: HookDsl<IScopedHookCallback>.() -> Unit = {
            before { param ->
                if (HideInAppToastsPatch.hideToasts()) {
                    param.result = null
                }
            }
        }
        val placeHooks = ::composeToastPlaceMethods.dexMethodList.map { placeMethod ->
            placeMethod.toMember() to placeHook
        }.toTypedArray()
        if (placeHooks.isNotEmpty()) {
            ComposeToastPlacementFingerprint.hookMethod(scopedHook(*placeHooks))
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: HideInAppToasts ComposeToastPlacement hook failed" } }
}

private object PinnedPostsElementFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        string("PinnedPostsElement(pinnedPosts="),
    )
)

val HidePinnedPosts = patch(
    name = "Hide pinned posts",
    description = "Adds an option to hide pinned posts in subreddit feeds.",
    use = false,
) {
    runCatching {
        val method = PinnedPostsElementFingerprint.memberOrNull ?: run {
            PatcherLog.info { "Reddit: HidePinnedPosts skipped (fingerprint absent in this version)" }
            return@runCatching
        }
        val arrayListIsEmpty = java.util.ArrayList::class.java.getDeclaredMethod("isEmpty")
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            method,
            scopedHook(arrayListIsEmpty) {
                after { param ->
                    val res = param.result as? Boolean ?: return@after
                    param.result = HidePinnedPostsPatch.isPinnedPostsListEmpty(res)
                }
            }
        )
    }.onFailure { PatcherLog.info { "Reddit: HidePinnedPosts hook skipped: ${it.message}" } }
}

private object RecentSubredditsQueryFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        literal(25),
        methodCall(smali = "Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;", location = MatchAfterImmediately()),
        methodCall(smali = "Ljava/util/List;->subList(II)Ljava/util/List;", location = MatchAfterWithin(10)),
    ),
    strings = listOf("call to 'resume' before 'invoke' with coroutine")
)

private object RecentSubredditsCleanupFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        string(
            "SELECT subredditId FROM recent_subreddits ORDER BY lastVisited DESC LIMIT 25",
            StringComparisonType.CONTAINS,
        ),
    )
)

val RecentlyVisitedLimit = patch(
    name = "Recently visited community limit",
    description = "Adds an option to change the number of recently visited communities Reddit keeps.",
    use = false,
) {
    runCatching {
        val method = RecentSubredditsQueryFingerprint.memberOrNull ?: run {
            PatcherLog.info { "Reddit: RecentlyVisitedLimit query skipped (fingerprint absent in this version)" }
            return@runCatching
        }
        val subListMethod = java.util.AbstractList::class.java.getDeclaredMethod(
            "subList",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            method,
            scopedHook(subListMethod) {
                before { param ->
                    val end = param.args.getOrNull(1) as? Int ?: return@before
                    param.args[1] = RecentlyVisitedLimitPatch.getQueryLimit(end)
                }
            }
        )
    }.onFailure { PatcherLog.info { "Reddit: RecentlyVisitedLimit query hook skipped: ${it.message}" } }

    runCatching {
        val execSqlMethod = android.database.sqlite.SQLiteDatabase::class.java.getDeclaredMethod(
            "execSQL",
            String::class.java,
        )
        val compileMethod = android.database.sqlite.SQLiteDatabase::class.java.getDeclaredMethod(
            "compileStatement",
            String::class.java,
        )
        val sqlHook: HookDsl<IScopedHookCallback>.() -> Unit = {
            before { param ->
                val sql = param.args[0] as? String ?: return@before
                if (sql.contains("recent_subreddits")) {
                    param.args[0] = RecentlyVisitedLimitPatch.getCleanupQuery(sql)
                }
            }
        }
        RecentSubredditsCleanupFingerprint.hookMethod(
            scopedHook(execSqlMethod to sqlHook, compileMethod to sqlHook)
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: RecentlyVisitedLimit cleanup hook failed" } }
}

private val MetadataHeaderElementCtorFingerprint = Fingerprint(
    classFingerprint = Fingerprint(
        name = "toString",
        returnType = "Ljava/lang/String;",
        strings = listOf(", shouldHideOverflowButton="),
    ),
    name = "<init>",
    returnType = "V",
)

val HidePostMenuButton = patch(
    name = "Hide post menu button",
    description = "Hides the three-dot menu button of posts in Reddit feeds.",
    use = false,
) {
    runCatching {
        MetadataHeaderElementCtorFingerprint.hookMethod {
            before { param ->
                val orig = param.args.getOrNull(0) as? Boolean ?: return@before
                param.args[0] = app.morphe.extension.reddit.patches.HidePostMenuButtonPatch.hideMenuButton(orig)
            }
        }
        PatcherLog.info { "Reddit: HidePostMenuButton MetadataHeaderElement hook registered" }
    }.onFailure { PatcherLog.error(it) { "Reddit: HidePostMenuButton MetadataHeaderElement hook failed" } }

    runCatching {
        val classicClass = classLoader.loadClass("com.reddit.feeds.impl.ui.element.ClassicPostElement")
        for (ctor in classicClass.declaredConstructors) {
            if (ctor.parameterTypes.size > 3 && ctor.parameterTypes[3] == Boolean::class.javaPrimitiveType) {
                io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                    ctor,
                    object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val orig = param.args.getOrNull(3) as? Boolean ?: return
                            param.args[3] = app.morphe.extension.reddit.patches.HidePostMenuButtonPatch.hideMenuButton(orig)
                        }
                    },
                )
            }
        }
        PatcherLog.info { "Reddit: HidePostMenuButton ClassicPostElement hook registered" }
    }.onFailure { PatcherLog.info(it) { "Reddit: HidePostMenuButton ClassicPostElement hook skipped" } }
}

val HideSearchBarLogo = patch(
    name = "Hide search bar logo",
    description = "Hides the Reddit logo in the search bar.",
    use = false,
) {
    runCatching {
        val brandId = appContext.resources.getIdentifier("icon_brand_full_color", "drawable", appContext.packageName)
        val snooId = appContext.resources.getIdentifier("icon_global_search_snoo", "drawable", appContext.packageName)
        if (brandId == 0 && snooId == 0) {
            PatcherLog.info { "Reddit: HideSearchBarLogo drawable ids not found" }
            return@runCatching
        }
        val logoPainters = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Any, Boolean>())
        val painterResCls = runCatching {
            classLoader.loadClass("androidx.compose.ui.res.PainterResources_androidKt")
        }.getOrNull() ?: run {
            PatcherLog.info { "Reddit: HideSearchBarLogo skipped (PainterResources_androidKt obfuscated/absent)" }
            return@runCatching
        }
        for (m in painterResCls.declaredMethods) {
            if (m.name == "painterResource" && m.parameterTypes.isNotEmpty() && m.parameterTypes[0] == Int::class.javaPrimitiveType) {
                io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                    m,
                    object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val id = param.args.getOrNull(0) as? Int ?: return
                            if (id == brandId || id == snooId) {
                                param.result?.let { logoPainters[it] = true }
                            }
                        }
                    },
                )
            }
        }
        val imageKtCls = classLoader.loadClass("androidx.compose.foundation.ImageKt")
        for (m in imageKtCls.declaredMethods) {
            val pt = m.parameterTypes
            if (m.name == "Image" && pt.size >= 9 && pt[0].name == "androidx.compose.ui.graphics.painter.Painter") {
                io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                    m,
                    object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val painter = param.args.getOrNull(0) ?: return
                            if (logoPainters.containsKey(painter) &&
                                app.morphe.extension.reddit.patches.HideSearchBarLogoPatch.hideSearchBarLogo()
                            ) {
                                param.result = null
                            }
                        }
                    },
                )
            }
        }
        PatcherLog.info { "Reddit: HideSearchBarLogo hooks registered (brand=$brandId snoo=$snooId)" }
    }.onFailure { PatcherLog.error(it) { "Reddit: HideSearchBarLogo hook failed" } }
}

private object ComposeRichTextFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        literal(1546229805L),
    ),
)

private object PostTitleFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("post_title"),
    ),
)

private object PostTitleSectionToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string("PostUnitTitleSection(data="),
    ),
)

private object ComposeSelectionContainerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I", "I", "L", "L", "Landroidx/compose/runtime/internal/"),
    filters = listOf(
        literal(1949207773L),
    ),
)

private object ComposeComposableLambdaFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Landroidx/compose/runtime/internal/",
    parameters = listOf("I", "L", "L"),
)

val CopyText = patch(
    name = "Copy text",
    description = "Adds an option to make post and comment text selectable and copyable.",
    use = false,
) {
    runCatching {
        val richTextMethod = ComposeRichTextFingerprint.method
        val composableLambdaMethod = ComposeComposableLambdaFingerprint.method
        val selectionContainerMethod = ComposeSelectionContainerFingerprint.method
        val postTitleMethod = runCatching { PostTitleFingerprint.method }.getOrNull()
        val postTitleSectionCls = runCatching { PostTitleSectionToStringFingerprint.method.declaringClass }.getOrNull()

        val blockCls = composableLambdaMethod.parameterTypes[1]
        val composerCls = composableLambdaMethod.parameterTypes[2]
        val richComposerIdx = richTextMethod.parameterTypes.indexOfFirst { it == composerCls }
        val titleComposerIdx = postTitleMethod?.parameterTypes?.indexOfFirst { it == composerCls } ?: -1
        if (richComposerIdx < 0) return@patch

        val unitInstance = runCatching {
            classLoader.loadClass("kotlin.Unit").getField("INSTANCE").get(null)
        }.getOrNull()

        fun makeBlockProxy(content: Any): Any = Proxy.newProxyInstance(
            classLoader,
            arrayOf(blockCls),
        ) { _, method, args ->
            if (method.name == "invoke") {
                val composer = args?.getOrNull(0)
                if (composer != null) {
                    content.javaClass.getMethod("render", Any::class.java).invoke(content, composer)
                }
                unitInstance
            } else {
                null
            }
        }

        val invokeRichTextMethod = app.morphe.extension.reddit.patches.CopyTextPatch::class.java
            .getDeclaredMethod("invokeRichText", Array<Any>::class.java, Any::class.java)
            .apply { isAccessible = true }
        XposedBridge.hookMethod(
            invokeRichTextMethod,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    @Suppress("UNCHECKED_CAST")
                    val origArgs = param.args[0] as? Array<Any?> ?: return
                    val composer = param.args[1] ?: return
                    val cloned = origArgs.clone()
                    cloned[richComposerIdx] = composer
                    XposedBridge.invokeOriginalMethod(richTextMethod, null, cloned)
                    param.result = null
                }
            },
        )

        XposedBridge.hookMethod(
            richTextMethod,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!app.morphe.extension.reddit.patches.CopyTextPatch.shouldWrapRichText()) return
                    val composer = param.args.getOrNull(richComposerIdx) ?: return
                    val content = app.morphe.extension.reddit.patches.CopyTextPatch
                        .createRichTextContent(param.args)
                    val block = makeBlockProxy(content)
                    val lambda = composableLambdaMethod.invoke(null, 0x4D4F5250, block, composer)
                    selectionContainerMethod.invoke(null, 48, 1, composer, null, lambda)
                    param.result = null
                }
            },
        )

        if (postTitleMethod != null && titleComposerIdx >= 0 && postTitleSectionCls != null) {
            val inTitleSection = ThreadLocal<Boolean>()
            val invokePostTitleMethod = app.morphe.extension.reddit.patches.CopyTextPatch::class.java
                .getDeclaredMethod("invokePostTitle", Array<Any>::class.java, Any::class.java)
                .apply { isAccessible = true }
            XposedBridge.hookMethod(
                invokePostTitleMethod,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        @Suppress("UNCHECKED_CAST")
                        val origArgs = param.args[0] as? Array<Any?> ?: return
                        val composer = param.args[1] ?: return
                        val cloned = origArgs.clone()
                        cloned[titleComposerIdx] = composer
                        XposedBridge.invokeOriginalMethod(postTitleMethod, null, cloned)
                        param.result = null
                    }
                },
            )
            for (m in postTitleSectionCls.declaredMethods) {
                if (m.returnType == Void.TYPE && m.parameterTypes.contains(composerCls)) {
                    XposedBridge.hookMethod(
                        m,
                        object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                inTitleSection.set(true)
                            }
                            override fun afterHookedMethod(param: MethodHookParam) {
                                inTitleSection.remove()
                            }
                        },
                    )
                }
            }
            XposedBridge.hookMethod(
                postTitleMethod,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (inTitleSection.get() != true) return
                        if (!app.morphe.extension.reddit.patches.CopyTextPatch.shouldWrapPostTitle()) return
                        val composer = param.args.getOrNull(titleComposerIdx) ?: return
                        val content = app.morphe.extension.reddit.patches.CopyTextPatch
                            .createPostTitleContent(param.args)
                        val block = makeBlockProxy(content)
                        val lambda = composableLambdaMethod.invoke(null, 0x4D4F5250, block, composer)
                        selectionContainerMethod.invoke(null, 48, 1, composer, null, lambda)
                        param.result = null
                    }
                },
            )
        }
        PatcherLog.info { "Reddit: CopyText hooks registered" }
    }.onFailure { PatcherLog.error(it) { "Reddit: CopyText hook failed" } }
}

private object PostDetailPageToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string("PostDetailPage(linkId="),
        string(", basePostId="),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/String;",
            location = MatchAfterWithin(5),
        ),
    ),
)

private object PostDetailPagerPageSelectedFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/frontpage/presentation/listing/linkpager/refactor/PostDetailPagerScreen;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = listOf(
        "Lcom/reddit/frontpage/presentation/listing/linkpager/refactor/PostDetailPagerScreen;",
        "I",
    ),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "Lcom/reddit/frontpage/presentation/listing/linkpager/refactor/PostDetailPagerScreen;",
            type = "Ljava/lang/String;",
        ),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Lcom/reddit/domain/model/SwipeDirection;",
        ),
    ),
)

val FeedFollowsSwipedPosts = patch(
    name = "Feed follows swiped posts",
    description = "Adds an option to show the last viewed post in the feed after swiping between posts, instead of the post that was opened first.",
    use = false,
) {
    runCatching {
        val rememberMethod = ::rememberOpenedPostMethod.method
        val providerCls = rememberMethod.declaringClass
        val wrapperField = providerCls.declaredFields.firstOrNull { f ->
            f.type != String::class.java && runCatching { f.type.getDeclaredConstructor(String::class.java) }.isSuccess
        }?.apply { isAccessible = true } ?: return@patch
        val wrapperCls = wrapperField.type
        val wrapperCtor = wrapperCls.getDeclaredConstructor(String::class.java).apply { isAccessible = true }

        val flowField = providerCls.declaredFields.firstOrNull { f ->
            f.type != wrapperCls && f.type.methods.any { m -> m.name == "tryEmit" && m.parameterCount == 1 }
        }?.apply { isAccessible = true }
        val emitMethod = flowField?.type?.methods?.firstOrNull {
            it.name == "tryEmit" && it.parameterCount == 1
        }?.apply { isAccessible = true }

        val pageCls = PostDetailPageToStringFingerprint.method.declaringClass
        val stringFields = pageCls.declaredFields.filter { it.type == String::class.java }
        val basePostIdField = (stringFields.getOrNull(1) ?: stringFields.firstOrNull())
            ?.apply { isAccessible = true } ?: return@patch

        val pageSelectedMethod = PostDetailPagerPageSelectedFingerprint.method
        val screenCls = pageSelectedMethod.parameterTypes[0]
        val linkIdField = screenCls.declaredFields.firstOrNull { it.type == String::class.java }
            ?.apply { isAccessible = true } ?: return@patch
        val pageField = screenCls.declaredFields.firstOrNull { it.type == pageCls }
            ?.apply { isAccessible = true } ?: return@patch

        fun makeProvider(target: Any): app.morphe.extension.reddit.patches.FeedFollowSwipePatch.OpenedPostProvider =
            object : app.morphe.extension.reddit.patches.FeedFollowSwipePatch.OpenedPostProvider {
                override fun patch_setOpenedPost(postId: String?) {
                    if (postId == null) return
                    runCatching {
                        val wrapper = wrapperCtor.newInstance(postId)
                        wrapperField.set(target, wrapper)
                    }
                }

                override fun patch_applyOpenedPost() {
                    if (flowField == null || emitMethod == null) return
                    runCatching {
                        val flow = flowField.get(target) ?: return@runCatching
                        val wrapper = wrapperField.get(target)
                        emitMethod.invoke(flow, wrapper)
                    }
                }
            }

        XposedBridge.hookMethod(
            rememberMethod,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val target = param.thisObject ?: return
                    val id = param.args.getOrNull(0) as? String
                    app.morphe.extension.reddit.patches.FeedFollowSwipePatch.onPostOpened(
                        makeProvider(target),
                        id,
                    )
                }
            },
        )

        XposedBridge.hookAllConstructors(
            screenCls,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val screen = param.thisObject ?: return
                    val args = param.args.firstOrNull { it is android.os.Bundle } as? android.os.Bundle
                    app.morphe.extension.reddit.patches.FeedFollowSwipePatch.onPagerCreated(screen, args)
                }
            },
        )

        XposedBridge.hookMethod(
            pageSelectedMethod,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val screen = param.args.getOrNull(0) ?: return
                    val linkId = linkIdField.get(screen) as? String ?: return
                    val pageObj = pageField.get(screen) ?: return
                    val basePostId = basePostIdField.get(pageObj) as? String ?: return
                    val postPage = app.morphe.extension.reddit.patches.FeedFollowSwipePatch.PostPage { basePostId }
                    app.morphe.extension.reddit.patches.FeedFollowSwipePatch.onPageSelected(
                        screen,
                        postPage,
                        linkId,
                    )
                }
            },
        )
        PatcherLog.info { "Reddit: FeedFollowsSwipedPosts hooks registered" }
    }.onFailure { PatcherLog.error(it) { "Reddit: FeedFollowsSwipedPosts hook failed" } }
}

val VolumeKeyNavigation = patch(
    name = "Volume key navigation",
    description = "Adds an option to use volume keys to move between posts and comments.",
    use = false,
) {
    runCatching {
        val appCompatActivity = classLoader.loadClass("androidx.appcompat.app.AppCompatActivity")
        val dispatchKey = appCompatActivity.getDeclaredMethod("dispatchKeyEvent", android.view.KeyEvent::class.java)
        XposedBridge.hookMethod(
            dispatchKey,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    val event = param.args.getOrNull(0) as? android.view.KeyEvent ?: return
                    if (app.morphe.extension.reddit.patches.VolumeKeyNavigationPatch.dispatchKeyEvent(activity, event)) {
                        param.result = true
                    }
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "Reddit: VolumeKeyNavigation hook skipped" } }
}

val VideoPip = patch(
    name = "Video picture-in-picture",
    description = "Adds options to continue a playing full screen video in PiP.",
    use = false,
) {
    runCatching {
        val fbpActivity = classLoader.loadClass("com.reddit.fullbleedplayer.common.FbpActivity")
        XposedBridge.hookMethod(
            fbpActivity.getDeclaredMethod("onUserLeaveHint"),
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    app.morphe.extension.reddit.patches.VideoPipPatch.onUserLeaveHint(activity)
                }
            },
        )
        XposedBridge.hookMethod(
            fbpActivity.getDeclaredMethod("onPictureInPictureModeChanged", Boolean::class.javaPrimitiveType),
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    val isInPip = param.args.getOrNull(0) as? Boolean ?: return
                    app.morphe.extension.reddit.patches.VideoPipPatch.onPictureInPictureModeChanged(activity, isInPip)
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "Reddit: VideoPip hook skipped" } }
}
