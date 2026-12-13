package io.github.a092devs.nexfusion.nexfusion.reddit

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import app.morphe.extension.reddit.patches.HideCommunityMenuBadgePatch
import app.morphe.extension.reddit.patches.HideInAppToastsPatch
import app.morphe.extension.reddit.patches.HideInteractivePostsPatch
import app.morphe.extension.reddit.patches.SharePostContentPatch
import com.reddit.domain.model.Link
import io.github.a092devs.nexfusion.HookDsl
import io.github.a092devs.nexfusion.IScopedHookCallback
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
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

    runCatching {
        CustomPostFeedElementConstructorFingerprint.hookMethod {
            after { param ->
                val obj = param.thisObject ?: return@after
                val linkId = runCatching {
                    obj.javaClass.getMethod("getLinkId").invoke(obj) as? String
                }.getOrNull() ?: return@after
                val proxy = Proxy.newProxyInstance(
                    HideInteractivePostsPatch.FeedElement::class.java.classLoader,
                    arrayOf(HideInteractivePostsPatch.FeedElement::class.java)
                ) { _, method, _ ->
                    if (method.name == "getLinkId") linkId else null
                } as HideInteractivePostsPatch.FeedElement
                HideInteractivePostsPatch.setCustomPost(proxy)
            }
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: HideInteractivePosts CustomPost hook failed" } }

    runCatching {
        InteractiveFeedElementProcessorFingerprint.hookMethod {
            before { param ->
                val feedType = param.args[0] ?: return@before
                @Suppress("UNCHECKED_CAST")
                val elements = param.args[1] as? List<Any?> ?: return@before
                val wrapped = elements.map { elem ->
                    if (elem == null) null else {
                        val linkId = runCatching {
                            elem.javaClass.getMethod("getLinkId").invoke(elem) as? String
                        }.getOrNull()
                        if (linkId != null) {
                            Proxy.newProxyInstance(
                                HideInteractivePostsPatch.FeedElement::class.java.classLoader,
                                arrayOf(HideInteractivePostsPatch.FeedElement::class.java)
                            ) { _, method, _ ->
                                if (method.name == "getLinkId") linkId else null
                            }
                        } else elem
                    }
                }
                val filteredWrapped = HideInteractivePostsPatch.filterFeedElements(feedType, wrapped)
                if (filteredWrapped.size != wrapped.size) {
                    val keptIds = filteredWrapped.mapNotNull {
                        (it as? HideInteractivePostsPatch.FeedElement)?.linkId
                    }.toHashSet()
                    param.args[1] = elements.filter { elem ->
                        if (elem == null) false else {
                            val linkId = runCatching {
                                elem.javaClass.getMethod("getLinkId").invoke(elem) as? String
                            }.getOrNull()
                            linkId == null || linkId in keptIds
                        }
                    }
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
