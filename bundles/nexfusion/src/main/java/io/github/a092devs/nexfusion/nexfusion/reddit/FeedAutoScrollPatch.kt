package io.github.a092devs.nexfusion.nexfusion.reddit

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import app.morphe.extension.reddit.patches.FeedAutoScrollPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object MainActivityOnResumeFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/launch/main/MainActivity;",
    name = "onResume",
    returnType = "V",
    parameters = listOf(),
)

private object MainActivityOnPauseFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/launch/main/MainActivity;",
    name = "onPause",
    returnType = "V",
    parameters = listOf(),
)

private object AutoScrollNavBarStateChangeFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/launch/bottomnav/BottomNavScreen;",
    returnType = "V",
    parameters = listOf("F"),
)

private object PostDetailPagerInflateFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "fragment_pager"),
        methodCall(definingClass = "Landroid/view/LayoutInflater;", name = "inflate"),
    ),
)

private val PostDetailPagerInflateCall = findMethodDirect {
    PostDetailPagerInflateFingerprint.instructionMatches[1].instruction.methodRef!!
}

private object AutoScrollScreenAttachFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/navstack/",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        fieldAccess(definingClass = "Landroidx/lifecycle/Lifecycle\$State;", name = "DESTROYED"),
        fieldAccess(definingClass = "Landroidx/lifecycle/Lifecycle\$State;", name = "RESUMED"),
    ),
)

private object AutoScrollScreenDetachFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/navstack/",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        fieldAccess(definingClass = "Landroidx/lifecycle/Lifecycle\$State;", name = "RESUMED"),
        methodCall(definingClass = "Landroidx/lifecycle/Lifecycle\$State;", name = "isAtLeast"),
        fieldAccess(definingClass = "Landroidx/lifecycle/Lifecycle\$State;", name = "STARTED"),
    ),
)

val FeedAutoScroll = patch(
    name = "Feed auto-scroll",
    description = "Adds an option to slowly scroll the feed on screen automatically.",
    use = false,
) {
    dependsOn(RedditSettings)
    setExtensionIsPatchIncluded(FeedAutoScrollPatch::class.java)

    runCatching {
        MainActivityOnResumeFingerprint.hookMethod {
            before { param ->
                (param.thisObject as? Activity)?.let { FeedAutoScrollPatch.onMainActivityResumed(it) }
            }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit FeedAutoScroll: onResume skipped" } }

    runCatching {
        MainActivityOnPauseFingerprint.hookMethod {
            before { FeedAutoScrollPatch.onMainActivityPaused() }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit FeedAutoScroll: onPause skipped" } }

    runCatching {
        AutoScrollNavBarStateChangeFingerprint.hookMethod {
            before { param ->
                val state = param.args.firstOrNull() as? Float ?: return@before
                FeedAutoScrollPatch.onNavBarStateChange(state)
            }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit FeedAutoScroll: navBarState skipped" } }

    runCatching {
        val inflateMethod = ::PostDetailPagerInflateCall.method
        PostDetailPagerInflateFingerprint.hookMethod(
            scopedHook(inflateMethod) {
                after { param ->
                    (param.result as? View)?.let { FeedAutoScrollPatch.onPostDetailPagerViewCreated(it) }
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "Reddit FeedAutoScroll: postDetailPager skipped" } }

    runCatching {
        AutoScrollScreenAttachFingerprint.hookMethod {
            before { param -> FeedAutoScrollPatch.onScreenAttached(param.thisObject) }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit FeedAutoScroll: screenAttach skipped" } }

    runCatching {
        AutoScrollScreenDetachFingerprint.hookMethod {
            before { param -> FeedAutoScrollPatch.onScreenDetached(param.thisObject) }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit FeedAutoScroll: screenDetach skipped" } }
}
