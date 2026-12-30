// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.view.Window
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodHook.MethodHookParam
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Method
import java.util.concurrent.Executor

// Runtime hooks for Reddit (Morphe patches).

/**
 * Upstream rewrites the [android.app.Activity.ScreenCaptureCallback] implementation and both
 * banner listeners so they never fire. The runtime port reaches the same effect one step earlier,
 * replacing the callback Reddit registers, so a screenshot never reaches Reddit's detection code.
 */
val DisableScreenshotBanner = patch(
    name = "Disable Reddit screenshot banner",
    description = "Disables the banner that shows up after taking a screenshot.",
    use = false,
) {
    val callbackClass = runCatching {
        Class.forName("android.app.Activity\$ScreenCaptureCallback", false, classLoader)
    }.getOrNull()
    if (callbackClass == null) {
        PatcherLog.info { "NexFusion: ScreenCaptureCallback not present, screenshot banner patch skipped" }
        return@patch
    }
    val register = XposedHelpers.findMethodExactIfExists(
        Activity::class.java,
        "registerScreenCaptureCallback",
        Executor::class.java,
        callbackClass,
    )
    if (register != null) {
        XposedBridge.hookMethod(register, XC_MethodReplacement.DO_NOTHING)
    }
    val unregister = XposedHelpers.findMethodExactIfExists(
        Activity::class.java,
        "unregisterScreenCaptureCallback",
        callbackClass,
    )
    if (unregister != null) {
        XposedBridge.hookMethod(unregister, XC_MethodReplacement.DO_NOTHING)
    }
}

/** Upstream replaces the click tracking getters with early returns. */
val OpenLinksDirectly = patch(
    name = "Open Reddit links directly",
    description = "Opens external links without going through the out.reddit.com redirector.",
    use = false,
) {
    GetAllowClickTrackingFingerprint.memberOrNull
        ?.let { XposedBridge.hookMethod(it, XC_MethodReplacement.returnConstant(false)) }
    GetOutboundClickTrackingFingerprint.memberOrNull
        ?.let { XposedBridge.hookMethod(it, XC_MethodReplacement.returnConstant(false)) }
}

/**
 * Upstream deletes the `OnAutoRefreshFeed` dispatch instructions; at runtime the dispatcher
 * completes without running its body, which is the same effect for this single-purpose method.
 */
val DisableAutoRefresh = patch(
    name = "Disable Reddit home feed auto-refresh",
    description = "Stops the home feed from refreshing automatically after viewing a post or being away.",
    use = false,
) {
    OnAutoRefreshFeedFingerprint.memberOrNull?.let { member ->
        XposedBridge.hookMethod(member, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                // Keep the original return shape: void dispatchers skip, value dispatchers see Unit.
                val method = param.method
                param.result = if (method is Method && method.returnType == Void.TYPE) null else Unit
            }
        })
    }
}

/**
 * Replaces default gray comment indent guidelines with distinct color-coded lines per nesting depth.
 * Colors cycle through 8 distinct theme hues with full opacity in Jetpack Compose drawScope.
 */
private val COMMENT_INDENT_COLORS = longArrayOf(
    0xFF2A9D8FL shl 32, // Teal Cascade
    0xFFC96B2CL shl 32, // Burnt Apricot
    0xFF7A8F3AL shl 32, // Olive Moss
    0xFF8C4A5BL shl 32, // Muted Mulberry
    0xFF4A6FA5L shl 32, // Slate Blue
    0xFFB85C38L shl 32, // Rust Clay
    0xFF6B7A2BL shl 32, // Juniper Berry
    0xFF7B5E8EL shl 32, // Heather Purple
)

private val isDrawingCommentIndent = ThreadLocal<Boolean>()
private val commentIndentLineIndex = ThreadLocal<Int>()

val ColorizeCommentIndentLines = patch(
    name = "Colorize comment indent lines",
    description = "Replaces the default gray comment indent lines with color-coded lines.",
    use = false,
) {
    val indentMember = ::CommentIndentMethod.memberOrNull
    val drawLineMember = ::CommentIndentDrawLineMethod.memberOrNull

    if (indentMember != null && drawLineMember != null) {
        // Track when Reddit's Compose comment indent drawing lambda is active
        XposedBridge.hookMethod(indentMember, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                isDrawingCommentIndent.set(true)
                commentIndentLineIndex.set(0)
            }

            override fun afterHookedMethod(param: MethodHookParam) {
                isDrawingCommentIndent.remove()
                commentIndentLineIndex.remove()
            }
        })

        // Intercept Compose drawLine calls made while drawing comment indent lines
        XposedBridge.hookMethod(drawLineMember, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (isDrawingCommentIndent.get() == true) {
                    val index = commentIndentLineIndex.get() ?: 0
                    commentIndentLineIndex.set(index + 1)
                    val color = COMMENT_INDENT_COLORS[index % COMMENT_INDENT_COLORS.size]
                    param.args[1] = color
                    if (param.args.size > 7) {
                        param.args[7] = 1.0f // full opacity
                    }
                }
            }
        })
    } else {
        PatcherLog.info { "NexFusion: Comment indent line methods not found for ColorizeCommentIndentLines" }
    }
}

val OpenLinksExternally = patch(
    name = "Open Reddit links externally",
    description = "Always opens links in your default external web browser instead of Reddit's in-app Custom Tabs browser.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "startActivity",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val intent = param.args.firstOrNull() as? android.content.Intent ?: return
                    if (intent.action == android.content.Intent.ACTION_VIEW && intent.data?.scheme?.startsWith("http") == true) {
                        intent.removeExtra("android.support.customtabs.extra.SESSION")
                        intent.removeExtra("androidx.browser.customtabs.extra.SESSION")
                        intent.removeExtra("android.support.customtabs.extra.TOOLBAR_COLOR")
                        intent.removeExtra("androidx.browser.customtabs.extra.TOOLBAR_COLOR")
                        intent.setPackage(null)
                        intent.component = null
                    }
                }
            }
        )
    }
}

/**
 * Filters AutoModerator comments at comment-load time instead of hooking RecyclerView.onBindViewHolder,
 * avoiding scroll and comment-section UI lag.
 */
val RedditBlockAutoModComments = patch(
    name = "AutoModerator comments",
    description = "Hides stickied and automated comments from u/AutoModerator when comments load.",
    use = false,
) {
    runCatching {
        val cls = classLoader.loadClass("com.reddit.domain.model.CommentsResultWithSource")
        XposedBridge.hookAllConstructors(
            cls,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val instance = param.thisObject ?: return
                    val comments = runCatching {
                        XposedHelpers.getObjectField(instance, "comments") as? List<*>
                    }.getOrNull() ?: return
                    if (comments.isEmpty()) return

                    val filtered = comments.filterNot { item ->
                        val author = runCatching {
                            XposedHelpers.callMethod(item, "getAuthor") as? String
                        }.getOrNull()
                        author.equals("AutoModerator", ignoreCase = true)
                    }
                    if (filtered.size != comments.size) {
                        XposedHelpers.setObjectField(instance, "comments", filtered)
                    }
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: AutoModerator comments hook skipped" } }
}

val HighQualityAvatars = patch(
    name = "High quality avatars",
    description = "Shows user avatars in full resolution instead of the downscaled preview.",
    use = false,
) {
    val requestBuilderClass = runCatching {
        Class.forName("com.bumptech.glide.RequestBuilder", false, classLoader)
    }.getOrNull()

    if (requestBuilderClass != null) {
        val targetMethods = requestBuilderClass.declaredMethods.filter {
            (it.name == "loadGeneric" || it.name == "load") && it.parameterCount == 1
        }
        for (m in targetMethods) {
            runCatching {
                XposedBridge.hookMethod(m, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val model = param.args[0] as? String ?: return
                        val queryIndex = model.indexOf('?')
                        if (queryIndex < 0 || model.contains("blur=")) return

                        val snooPreviewPrefix = "https://preview.redd.it/snoovatar/avatars/"
                        val snooOriginalPrefix = "https://i.redd.it/snoovatar/avatars/"
                        val profilePrefix = "https://styles.redditmedia.com/"
                        val profilePath = "/styles/profileIcon_"

                        if (model.startsWith(snooPreviewPrefix)) {
                            param.args[0] = snooOriginalPrefix + model.substring(snooPreviewPrefix.length, queryIndex)
                        } else if (model.startsWith(profilePrefix) && model.lastIndexOf(profilePath, queryIndex) >= 0) {
                            param.args[0] = model.substring(0, queryIndex)
                        }
                    }
                })
            }
        }
    }
}

val RemoveSubRedditDialog = patch(
    name = "Remove subreddit dialog",
    description = "Automatically dismisses NSFW community/profile warnings, mature post dialogs, and notification suggestion dialogs.",
    use = false,
) {
    runCatching {
        listOf("com.reddit.domain.model.Subreddit", "com.reddit.domain.model.UserSubreddit").forEach { className ->
            runCatching {
                val clazz = classLoader.loadClass(className)
                XposedHelpers.findMethodExactIfExists(clazz, "getHasBeenVisited")?.let { m ->
                    XposedBridge.hookMethod(
                        m,
                        object : XC_MethodHook() {
                            override fun afterHookedMethod(param: MethodHookParam) {
                                val orig = param.result as? Boolean ?: return
                                param.result = app.morphe.extension.reddit.patches.RemoveSubRedditDialogPatch
                                    .spoofHasBeenVisitedStatus(orig)
                            }
                        },
                    )
                }
            }
        }
    }
    // Reddit 2026.50.0+ removed NsfwCommunityBottomSheet and always uses the dialog.
    val redditVer = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")
    val verParts = redditVer.split(".").mapNotNull { it.toIntOrNull() }
    val is202650OrGreater = verParts.size >= 2 && (verParts[0] > 2026 || (verParts[0] == 2026 && verParts[1] >= 50))
    if (!is202650OrGreater) {
        runCatching {
            XposedBridge.hookMethod(
                ShowNsfwAlertFingerprint.method,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!app.morphe.extension.reddit.patches.RemoveSubRedditDialogPatch.spoofHasBeenVisitedStatus(false)) {
                            return
                        }
                        val onContinue = param.args.getOrNull(0) ?: return
                        runCatching {
                            onContinue.javaClass.getMethod("invoke").invoke(onContinue)
                            param.result = null
                        }
                    }
                },
            )
        }.onFailure { PatcherLog.info(it) { "Reddit: RemoveSubRedditDialog ShowNsfwAlertFingerprint hook skipped" } }
    }
    listOf(NsfwWarningTargetDialogFingerprint, NsfwLegacyDialogFingerprint).forEach { fp ->
        runCatching {
            val targetMethod = fp.method
            XposedBridge.hookMethod(
                targetMethod,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!app.morphe.extension.reddit.patches.RemoveSubRedditDialogPatch.spoofHasBeenVisitedStatus(false)) {
                            return
                        }
                        if (targetMethod.returnType == Void.TYPE) {
                            val positiveListener = param.args.getOrNull(1) as? android.content.DialogInterface.OnClickListener
                            runCatching {
                                positiveListener?.onClick(null, android.content.DialogInterface.BUTTON_POSITIVE)
                            }
                            param.result = null
                        }
                    }

                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (!app.morphe.extension.reddit.patches.RemoveSubRedditDialogPatch.spoofHasBeenVisitedStatus(false)) {
                            return
                        }
                        val dialog = param.result as? android.app.Dialog
                        val positiveListener = param.args.getOrNull(1) as? android.content.DialogInterface.OnClickListener
                        runCatching {
                            positiveListener?.onClick(dialog, android.content.DialogInterface.BUTTON_POSITIVE)
                        }
                        if (dialog != null) {
                            app.morphe.extension.reddit.patches.RemoveSubRedditDialogPatch.dismissNSFWDialog(dialog)
                        }
                    }
                },
            )
        }.onFailure { PatcherLog.info(it) { "Reddit: RemoveSubRedditDialog ${fp::class.simpleName} hook skipped" } }
    }
    runCatching {
        val handlerClass = classLoader.loadClass(
            "com.reddit.postdetail.refactor.events.handlers.PostLoadedNsfwIncognitoVerifyEventHandler",
        )
        val shownField = XposedHelpers.findFieldIfExists(handlerClass, "shownOver18Dialog")
            ?.apply { isAccessible = true }
        val verifyMethod = handlerClass.declaredMethods.firstOrNull { it.name == "continueVerifyNsfwIncognito" }
        if (shownField != null && verifyMethod != null) {
            XposedBridge.hookMethod(
                verifyMethod,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val instance = param.thisObject ?: return
                        val orig = shownField.getBoolean(instance)
                        val spoofed = app.morphe.extension.reddit.patches.RemoveSubRedditDialogPatch
                            .spoofShownOver18Dialog(orig)
                        if (spoofed != orig) {
                            shownField.setBoolean(instance, spoofed)
                        }
                    }
                },
            )
        }
    }
}

val ForceSystemFont = patch(
    name = "Force system font",
    description = "Forces Reddit to use the Android system font instead of custom bundled fonts.",
    use = false,
) {
    runCatching {
        val typefaceClass = classLoader.loadClass("android.graphics.Typeface")
        XposedHelpers.findAndHookMethod(
            typefaceClass,
            "createFromAsset",
            android.content.res.AssetManager::class.java,
            String::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val path = param.args[1] as? String ?: return
                    if (path.contains("fonts/") || path.endsWith(".ttf") || path.endsWith(".otf")) {
                        param.result = android.graphics.Typeface.DEFAULT
                    }
                }
            }
        )
    }
}

val MediaViewerBlackBackground = patch(
    name = "Media viewer black background",
    description = "Uses pure AMOLED black for the media viewer background instead of dark gray.",
    use = false,
) {
    runCatching {
        val fbpActivity = runCatching { classLoader.loadClass("com.reddit.fullbleedplayer.common.FbpActivity") }.getOrNull()
        if (fbpActivity != null) {
            XposedBridge.hookAllMethods(fbpActivity, "onPostCreate", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    activity.window?.decorView?.setBackgroundColor(Color.BLACK)
                    activity.window?.navigationBarColor = Color.BLACK
                    activity.window?.statusBarColor = Color.BLACK
                }
            })
        }
    }
}

val DisableModernHome = patch(
    name = "Disable modern home",
    description = "Disables the modern home UI on supported Reddit versions.",
    use = false,
) {
    runCatching {
        val experimentClass = runCatching { classLoader.loadClass("com.reddit.config.ExperimentGate") }.getOrNull()
            ?: runCatching { classLoader.loadClass("com.reddit.experiments.ExperimentGate") }.getOrNull()
        if (experimentClass != null) {
            experimentClass.declaredMethods.filter { it.returnType == java.lang.Boolean.TYPE }.forEach { method ->
                XposedBridge.hookMethod(method, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val experimentName = param.args.firstOrNull()?.toString() ?: return
                        if (experimentName.contains("modern_home") || experimentName.contains("home_revamp")) {
                            param.result = false
                        }
                    }
                })
            }
        }
    }
}

val RememberCollapsedComments = patch(
    name = "Remember collapsed comments",
    description = "Keeps comments you collapsed collapsed when reopening a post.",
    use = false,
) {
    runCatching {
        val commentClass = runCatching { classLoader.loadClass("com.reddit.domain.model.Comment") }.getOrNull()
        if (commentClass != null) {
            val getKindWithId = runCatching {
                commentClass.getDeclaredMethod("getKindWithId").apply { isAccessible = true }
            }.getOrNull() ?: return@patch
            var cachedPrefs: android.content.SharedPreferences? = null

            XposedBridge.hookAllMethods(commentClass, "getCollapsed", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val original = param.result as? Boolean ?: return
                    if (original) return
                    val comment = param.thisObject ?: return
                    val prefs = cachedPrefs ?: io.github.a092devs.nexfusion.compat.AndroidAppHelper.currentApplication()
                        ?.getSharedPreferences("morphe_collapsed_comments", android.content.Context.MODE_PRIVATE)
                        ?.also { cachedPrefs = it } ?: return
                    if (prefs.all.isEmpty()) return
                    val id = runCatching { getKindWithId.invoke(comment) as? String }.getOrNull() ?: return
                    if (prefs.contains(id)) {
                        param.result = true
                    }
                }
            })
        }
    }
}

val HideSearchAnswersPreview = patch(
    name = "Hide search answers preview",
    description = "Hides the Reddit Answers preview section at the top of search results.",
    use = false,
) {
    runCatching {
        AnswersPreviewStreamingSectionFingerprint.hookMethod {
            before { it.result = Unit }
        }
    }
    runCatching {
        AnswersPreviewSectionFingerprint.hookMethod {
            before { it.result = Unit }
        }
    }
}

val HideVideosForYou = patch(
    name = "Hide videos for you",
    description = "Hides the \"Videos for you\" or video carousel recommendation section between feed posts.",
    use = false,
) {
    runCatching {
        VideoCarouselConverterFingerprint.memberOrNull?.let { member ->
            XposedBridge.hookMethod(member, XC_MethodReplacement.returnConstant(null))
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: Hide videos for you hook skipped" } }
}

val OpenSystemShareSheet = patch(
    name = "Open system share sheet",
    description = "Opens the Android system share sheet instead of the in-app bottom sheet when sharing content.",
    use = false,
) {
    runCatching {
        val actionClass = runCatching { classLoader.loadClass("com.reddit.actionsheet.ActionSheetAction") }.getOrNull()
        val openShareClass = runCatching { classLoader.loadClass("com.reddit.actionsheet.ActionSheetAction\$OpenShareSheet") }.getOrNull()
        val shareViaClass = runCatching { classLoader.loadClass("com.reddit.actionsheet.ActionSheetAction\$ShareVia") }.getOrNull()
        if (actionClass != null && openShareClass != null && shareViaClass != null) {
            val shareViaInstance = runCatching {
                shareViaClass.getField("INSTANCE").get(null)
            }.getOrNull() ?: runCatching {
                val ctor = shareViaClass.declaredConstructors.firstOrNull { it.parameterCount == 0 }
                ctor?.isAccessible = true
                ctor?.newInstance()
            }.getOrNull()

            if (shareViaInstance != null) {
                val dispatcherClass = runCatching { classLoader.loadClass("com.reddit.actionsheet.ActionSheetActionHandler") }.getOrNull()
                    ?: runCatching { classLoader.loadClass("com.reddit.actionsheet.ActionSheetEventHandler") }.getOrNull()
                if (dispatcherClass != null) {
                    dispatcherClass.declaredMethods.filter { m ->
                        m.parameterTypes.any { it.isAssignableFrom(openShareClass) }
                    }.forEach { method ->
                        XposedBridge.hookMethod(method, object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                for (i in param.args.indices) {
                                    if (openShareClass.isInstance(param.args[i])) {
                                        param.args[i] = shareViaInstance
                                    }
                                }
                            }
                        })
                    }
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: Open system share sheet hook skipped" } }
}

val HidePostButtons = patch(
    name = "Hide post buttons",
    description = "Adds options to hide post action bar buttons (upvote, downvote, comment, share, award).",
    use = false,
) {
}

val HideRelatedPostsSection = patch(
    name = "Hide Related Posts section",
    description = "Hides the related posts section in post details.",
    use = false,
) {
    runCatching {
        val relatedPostSectionKeyFingerprint = io.github.a092devs.nexfusion.morphe.Fingerprint(
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
            returnType = "Ljava/lang/String;",
            parameters = listOf(),
            filters = listOf(io.github.a092devs.nexfusion.morphe.string("related_posts_"))
        )
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            classFingerprint = relatedPostSectionKeyFingerprint,
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
            returnType = "V",
            parameters = listOf("L", "L", "L", "L")
        ).hookMethod {
            before { param ->
                if (app.morphe.extension.reddit.patches.HideRelatedPostsSectionPatch.hideRelatedPostsSection()) {
                    param.result = Unit
                }
            }
        }
    }
}

val SearchHiddenProfiles = patch(
    name = "Search hidden profiles",
    description = "Allows searching and opening hidden or NSFW Reddit user profiles.",
    use = false,
) {
}

val DownloadAllFromGallery = patch(
    name = "Download all from gallery",
    description = "Adds an option to download all media items from a gallery post at once.",
    use = false,
) {
}

val DownloadLocation = patch(
    name = "Download location",
    description = "Adds options to choose the folder and file name of downloaded images and videos, " +
        "which can use the subreddit, author, post id, index and account, and can be set per account.",
    use = false,
) {
    runCatching {
        val redditVideoClass = classLoader.loadClass("com.reddit.domain.model.RedditVideo")
        XposedBridge.hookAllMethods(
            redditVideoClass,
            "getDownloadUrl",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val video = param.thisObject as? com.reddit.domain.model.RedditVideo ?: return
                    val current = param.result as? String
                    param.result = app.morphe.extension.reddit.patches.AllowVideoDownloadsPatch.getDownloadUrl(video, current)
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "Reddit: AllowVideoDownloads RedditVideo hook skipped" } }

    runCatching {
        val linkClass = classLoader.loadClass("com.reddit.domain.model.Link")
        val onLinkCreatedMethod = app.morphe.extension.reddit.patches.DownloadLocationPatch::class.java
            .getMethod("onLinkCreated", linkClass)
        XposedBridge.hookAllConstructors(
            linkClass,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val obj = param.thisObject ?: return
                    if (linkClass.isInstance(obj)) {
                        onLinkCreatedMethod.invoke(null, obj)
                    }
                }
            },
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: DownloadLocation Link hook failed" } }

    runCatching {
        val imageUseCaseClass = classLoader.loadClass("com.reddit.domain.media.usecase.RedditDownloadMediaUseCase\$downloadMediaFile\$2")
        val ifaceClass = app.morphe.extension.reddit.patches.DownloadLocationPatch.ImageDownloadParams::class.java
        val linkModelToStringFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            name = "toString",
            returnType = "Ljava/lang/String;",
            parameters = listOf(),
            strings = listOf(", author=", "LinkDownloadModel(subreddit="),
        )
        val linkModelClassName = runCatching { linkModelToStringFp.method.declaringClass.name }.getOrNull()
        XposedBridge.hookAllMethods(
            imageUseCaseClass,
            "invokeSuspend",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val obj = param.thisObject ?: return
                    val paramsField = obj.javaClass.declaredFields.firstOrNull { it.name == "\$params" }
                        ?.apply { isAccessible = true } ?: return
                    val paramsObj = paramsField.get(obj) ?: return
                    val url = paramsObj.javaClass.declaredFields.firstOrNull { it.type == String::class.java }
                        ?.apply { isAccessible = true }?.get(paramsObj) as? String ?: return
                    val modelObj = paramsObj.javaClass.declaredFields.firstOrNull { f ->
                        !f.type.isPrimitive && f.type != String::class.java &&
                            (linkModelClassName == null || f.type.name == linkModelClassName)
                    }?.apply { isAccessible = true }?.get(paramsObj)
                    val stringFields = modelObj?.javaClass?.declaredFields
                        ?.filter { it.type == String::class.java && !java.lang.reflect.Modifier.isStatic(it.modifiers) }
                        ?.onEach { it.isAccessible = true }
                        .orEmpty()
                    val subreddit = stringFields.getOrNull(0)?.get(modelObj) as? String
                    val author = stringFields.getOrNull(1)?.get(modelObj) as? String
                    val proxy = java.lang.reflect.Proxy.newProxyInstance(
                        ifaceClass.classLoader,
                        arrayOf(ifaceClass),
                    ) { _, method, _ ->
                        when (method.name) {
                            "patch_getUrl" -> url
                            "patch_getSubreddit" -> subreddit
                            "patch_getAuthor" -> author
                            else -> null
                        }
                    } as app.morphe.extension.reddit.patches.DownloadLocationPatch.ImageDownloadParams
                    app.morphe.extension.reddit.patches.DownloadLocationPatch.onImageSave(proxy)
                }
            },
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: DownloadLocation image hook failed" } }

    val inDownloadVideo = ThreadLocal<Boolean>()
    val inSaveImage = ThreadLocal<Boolean>()
    val inSaveGallery = ThreadLocal<Boolean>()

    runCatching {
        DownloadVideoFingerprint.hookMethod {
            before { inDownloadVideo.set(true) }
            after { inDownloadVideo.remove() }
        }
        val reqClass = classLoader.loadClass("android.app.DownloadManager\$Request")
        XposedBridge.hookAllConstructors(
            reqClass,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (inDownloadVideo.get() == true) {
                        app.morphe.extension.reddit.patches.DownloadLocationPatch.onVideoDownload(param.args.getOrNull(0) as? android.net.Uri)
                    }
                }
            },
        )
        XposedBridge.hookAllMethods(
            reqClass,
            "setDestinationInExternalPublicDir",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (inDownloadVideo.get() == true) {
                        val req = param.thisObject as? android.app.DownloadManager.Request ?: return
                        val dir = param.args.getOrNull(0) as? String ?: return
                        val sub = param.args.getOrNull(1) as? String ?: return
                        param.result = app.morphe.extension.reddit.patches.DownloadLocationPatch.setDestinationInExternalPublicDir(req, dir, sub)
                    }
                }
            },
        )
        val dmClass = classLoader.loadClass("android.app.DownloadManager")
        XposedBridge.hookAllMethods(
            dmClass,
            "enqueue",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (inDownloadVideo.get() == true) {
                        val dm = param.thisObject as? android.app.DownloadManager ?: return
                        val req = param.args.getOrNull(0) as? android.app.DownloadManager.Request ?: return
                        param.result = app.morphe.extension.reddit.patches.DownloadLocationPatch.enqueue(dm, req)
                    }
                }
            },
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: DownloadLocation video hook failed" } }

    runCatching {
        val saveImageFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "Landroid/net/Uri;",
            parameters = listOf("Landroid/net/Uri;", "Ljava/io/File;", "Ljava/lang/String;"),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.string("relative_path"),
                io.github.a092devs.nexfusion.morphe.string("datetaken"),
                io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Landroid/content/ContentResolver;", name = "insert"),
            ),
        )
        val saveGalleryFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            name = "invokeSuspend",
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.string("reddit_image_"),
                io.github.a092devs.nexfusion.morphe.string("datetaken"),
                io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Landroid/content/ContentResolver;", name = "insert"),
            ),
        )
        saveImageFp.hookMethod {
            before { inSaveImage.set(true) }
            after { inSaveImage.remove() }
        }
        saveGalleryFp.hookMethod {
            before { inSaveGallery.set(true) }
            after { inSaveGallery.remove() }
        }
        val crClass = classLoader.loadClass("android.content.ContentResolver")
        XposedBridge.hookAllMethods(
            crClass,
            "insert",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.size != 2) return
                    val resolver = param.thisObject as? android.content.ContentResolver ?: return
                    val uri = param.args[0] as? android.net.Uri ?: return
                    val values = param.args[1] as? android.content.ContentValues ?: return
                    if (inSaveImage.get() == true) {
                        param.result = app.morphe.extension.reddit.patches.DownloadLocationPatch.insertImage(resolver, uri, values)
                    } else if (inSaveGallery.get() == true) {
                        param.result = app.morphe.extension.reddit.patches.DownloadLocationPatch.insertSharedImage(resolver, uri, values)
                    }
                }
            },
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: DownloadLocation ContentResolver hook failed" } }
}

val DisableTrackers = patch(
    name = "Disable trackers",
    description = "Disables the AppsFlyer attribution SDK and Firebase Analytics and Crashlytics data collection.",
    use = false,
) {
    runCatching {
        val appsFlyerClass = classLoader.loadClass("com.appsflyer.AppsFlyerLib")
        XposedBridge.hookAllMethods(
            appsFlyerClass,
            "init",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val instance = param.thisObject ?: return
                    val ctx = param.args.firstOrNull { it is android.content.Context } as? android.content.Context
                    if (ctx != null) {
                        runCatching {
                            appsFlyerClass.getMethod("stop", Boolean::class.javaPrimitiveType, android.content.Context::class.java)
                                .invoke(instance, true, ctx)
                        }
                    }
                    param.result = instance
                }
            },
        )
    }

    runCatching {
        val faClass = classLoader.loadClass("com.google.firebase.analytics.FirebaseAnalytics")
        XposedBridge.hookAllMethods(
            faClass,
            "setAnalyticsCollectionEnabled",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.isNotEmpty()) param.args[0] = false
                }
            },
        )
    }

    runCatching {
        val fcClass = classLoader.loadClass("com.google.firebase.crashlytics.FirebaseCrashlytics")
        XposedBridge.hookAllMethods(
            fcClass,
            "setCrashlyticsCollectionEnabled",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.isNotEmpty()) param.args[0] = false
                }
            },
        )
    }
}

val DefaultVideoQuality = patch(
    name = "Default video quality",
    description = "Adds options to set the default video quality on Wi-Fi and mobile networks.",
    use = false,
) {
    runCatching {
        val dataSaverClass = classLoader.loadClass("com.reddit.mediacomponent.initializer.trackselector.RedditTrackSelector\$init\$1\$1\$1")
        XposedBridge.hookAllMethods(
            dataSaverClass,
            "invokeSuspend",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val obj = param.thisObject ?: return
                    val field = obj.javaClass.declaredFields.firstOrNull { it.name == "\$enabled" }
                        ?.apply { isAccessible = true } ?: return
                    val enabled = field.getBoolean(obj)
                    val updated = app.morphe.extension.reddit.patches.DefaultVideoQualityPatch
                        .isDataSaverVideoLimitEnabled(enabled)
                    field.setBoolean(obj, updated)
                }
            },
        )
    }.onFailure { PatcherLog.error(it) { "Reddit: DefaultVideoQuality DataSaver hook failed" } }
}

internal val rememberOpenedPostMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val feedStateFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        name = "toString",
        returnType = "Ljava/lang/String;",
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.string("Feed(sections="),
            io.github.a092devs.nexfusion.morphe.string(", lastPostIdVisited="),
            io.github.a092devs.nexfusion.morphe.fieldAccess(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET_OBJECT,
                definingClass = "this",
            ),
        ),
    )
    val postIdType = feedStateFp.instructionMatches.last().instruction.fieldRef!!.type.descriptor
    val rememberOpenedPostFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        accessFlags = listOf(
            io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
            io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
        ),
        returnType = "V",
        parameters = listOf("Ljava/lang/String;"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.fieldAccess(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.IPUT_OBJECT,
                definingClass = "this",
                type = postIdType,
            ),
        ),
    )
    rememberOpenedPostFp()
}

val KeepFeedPosition = patch(
    name = "Keep feed position",
    description = "Adds an option to keep the feed at the same position after closing a post, image or video, " +
        "instead of moving the opened post to the top of the screen.",
    use = false,
) {
    runCatching {
        ::rememberOpenedPostMethod.hookMethod {
            before { param ->
                if (app.morphe.extension.reddit.patches.KeepFeedPositionPatch.skipRememberOpenedPost()) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "Reddit: KeepFeedPosition hook failed" } }
}

val HideExitHint = patch(
    name = "Hide exit hint",
    description = "Adds an option to hide the \"swipe again to exit\" hint when pressing back on the home feed.",
    use = false,
) {
    val hideToastScope = io.github.a092devs.nexfusion.scopedHook(
        org.luckypray.dexkit.wrap.DexMethod("Landroid/widget/Toast;->show()V").toMember()
    ) {
        before { param ->
            if (app.morphe.extension.reddit.patches.HideExitHintPatch.hideExitHint()) {
                param.result = null
            }
        }
    }

    runCatching {
        val homeExitHintFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            name = "invoke",
            returnType = "Ljava/lang/Object;",
            parameters = listOf(),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.resourceLiteral(
                    io.github.a092devs.nexfusion.morphe.ResourceType.STRING,
                    "tap_again_to_exit",
                ),
            ),
        )
        homeExitHintFp.hookMethod(hideToastScope)
    }

    runCatching {
        val bottomNavExitHintFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            definingClass = "Lcom/reddit/launch/bottomnav/BottomNavBackExitDelegate\$onBackPressedHandler\$1;",
            name = "invoke",
            returnType = "V",
            parameters = listOf(),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.resourceLiteral(
                    io.github.a092devs.nexfusion.morphe.ResourceType.STRING,
                    "tap_again_to_exit",
                ),
            ),
        )
        bottomNavExitHintFp.hookMethod(hideToastScope)
    }
}

val HideCommunitiesShelf = patch(
    name = "Hide communities shelf",
    description = "Adds an option to hide the related or suggested communities shelf in subreddits.",
    use = false,
) {
    val parentFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        returnType = "Ljava/lang/String;",
        accessFlags = listOf(
            io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
            io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
        ),
        parameters = listOf(),
        filters = listOf(io.github.a092devs.nexfusion.morphe.string("community_recomendation_section_")),
    )
    val section202618Fp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        accessFlags = listOf(
            io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
            io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
        ),
        returnType = "V",
        parameters = listOf("L", "L", "I"),
        strings = listOf("section_title", "recommendation_chaining"),
    )
    val composeFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        classFingerprint = parentFp,
        returnType = "V",
        parameters = listOf("L", "L", "I"),
    )

    listOf(section202618Fp, composeFp).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    if (app.morphe.extension.reddit.patches.HideCommunitiesShelfPatch.hideCommunitiesShelf()) {
                        param.result = null
                    }
                }
            }
        }
    }
}

val HomeFeedTabs = patch(
    name = "Home feed tabs",
    description = "Enables options to customize or hide home feed tabs like Latest, Popular, and Watch.",
    use = false,
) {
    runCatching {
        val variantClassName = "com.reddit.feeds.domain.features.ForYouFollowingVariant"
        val variantClass = classLoader.loadClass(variantClassName)
        val forYouName = java.lang.Enum.valueOf(variantClass.asSubclass(Enum::class.java), "FOR_YOU_NAME")
        val variantDesc = "Lcom/reddit/feeds/domain/features/ForYouFollowingVariant;"

        val variantFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = variantDesc,
            parameters = listOf(),
            filters = listOf(io.github.a092devs.nexfusion.morphe.checkCast(variantDesc)),
        )
        variantFp.hookMethod {
            after { param ->
                if (app.morphe.extension.reddit.patches.HomeFeedTabsPatch.showHomeFeedTabs()) {
                    param.result = forYouName
                }
            }
        }

        val popularFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
            returnType = "Z",
            parameters = listOf(),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.fieldAccess(definingClass = variantDesc, name = "FOR_YOU_NAME"),
                io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Lcom/reddit/session/Session;", name = "isLoggedOut"),
                io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Lcom/reddit/session/Session;", name = "isIncognito"),
            ),
        )
        popularFp.hookMethod {
            before { param ->
                if (app.morphe.extension.reddit.patches.HomeFeedTabsPatch.showHomeFeedTabs()) {
                    param.result = true
                }
            }
        }

        XposedBridge.hookAllMethods(
            variantClass,
            "isPagerSwipeEnabled",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val original = param.result as? Boolean ?: return
                    param.result = app.morphe.extension.reddit.patches.HomeFeedTabsPatch.enableTabSwipe(original)
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: HomeFeedTabs hook skipped" } }
}

val CollapseAllComments = patch(
    name = "Collapse all comments",
    description = "Adds an option to show a button next to the comment count of a post that collapses or expands all comments.",
    use = false,
) {
}

val AlwaysShowHide = patch(
    name = "Always show Hide",
    description = "Adds an option to always show Hide in the menu of feed posts, even when replaced by recommendations.",
    use = false,
) {
    runCatching {
        val cls = runCatching { Class.forName("app.morphe.extension.reddit.patches.AlwaysShowHidePatch", false, XposedBridge::class.java.classLoader) }.getOrNull()
            ?: runCatching { classLoader.loadClass("app.morphe.extension.reddit.patches.AlwaysShowHidePatch") }.getOrNull()
        if (cls != null) {
            val method = cls.getDeclaredMethod("isPatchIncluded")
            XposedBridge.hookMethod(method, XC_MethodReplacement.returnConstant(true))
        }
        val xOnPostsClass = runCatching { classLoader.loadClass("com.reddit.feeds.domain.features.XOnPostsVariant") }.getOrNull()
        if (xOnPostsClass != null) {
            listOf("getEnablesShowFewerForNonRecommendedPosts", "getShowsXOnNonRecommendedPosts").forEach { mName ->
                XposedBridge.hookAllMethods(
                    xOnPostsClass,
                    mName,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val original = param.result as? Boolean ?: return
                            param.result = app.morphe.extension.reddit.patches.AlwaysShowHidePatch.isHideReplaced(original)
                        }
                    },
                )
            }
        }
        val modernFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.STATIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
            returnType = "Ljava/lang/Object;",
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.newInstance("Lcom/reddit/feeds/impl/ui/RedditOverflowMenuProvider\$buildLoggedInMenu\$1;"),
                io.github.a092devs.nexfusion.morphe.methodCall(parameters = listOf("Lcom/reddit/feeds/data/FeedType;"), returnType = "Z"),
            ),
        )
        val modernBuilder = modernFp.memberOrNull
        if (modernBuilder != null) {
            val feedTypeClass = runCatching { classLoader.loadClass("com.reddit.feeds.data.FeedType") }.getOrNull()
            if (feedTypeClass != null) {
                // Hook the FeedType->Z check inside buildLoggedInMenu$1 if resolved
                val checkFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
                    parameters = listOf("Lcom/reddit/feeds/data/FeedType;"),
                    returnType = "Z",
                )
                checkFp.memberOrNull?.let { checkMethod ->
                    XposedBridge.hookMethod(
                        modernBuilder,
                        io.github.a092devs.nexfusion.scopedHook(checkMethod) {
                            after { param ->
                                val original = param.result as? Boolean ?: return@after
                                param.result = app.morphe.extension.reddit.patches.AlwaysShowHidePatch.isHideReplaced(original)
                            }
                        },
                    )
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: AlwaysShowHide hook skipped" } }
}

val ImmersiveMode = patch(
    name = "Immersive mode",
    description = "Adds an option to hide the system status bar throughout Reddit.",
    use = false,
) {
    runCatching {
        val cls = app.morphe.extension.reddit.patches.ImmersiveModePatch::class.java
        XposedBridge.hookMethod(cls.getDeclaredMethod("isPatchIncluded"), XC_MethodReplacement.returnConstant(true))
        val application = io.github.a092devs.nexfusion.compat.AndroidAppHelper.currentApplication()
        if (application != null) {
            app.morphe.extension.reddit.patches.ImmersiveModePatch.initialize(application)
        } else {
            XposedBridge.hookAllMethods(
                android.app.Application::class.java,
                "onCreate",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val created = param.thisObject as? android.app.Application ?: return
                        app.morphe.extension.reddit.patches.ImmersiveModePatch.initialize(created)
                    }
                },
            )
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: ImmersiveMode hook skipped" } }
}

val CollapsedHeaders = patch(
    name = "Collapsed page headers",
    description = "Adds an option to open communities, custom feeds and profiles with the header collapsed into the top bar.",
    use = false,
) {
    runCatching {
        Fingerprint(
            accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
            returnType = "V",
            parameters = listOf("Z"),
            filters = listOf(literal(1.0f)),
        ).hookMethod {
            before { param ->
                val expanded = param.args.getOrNull(0) as? Boolean ?: return@before
                param.args[0] = app.morphe.extension.reddit.patches.CollapsedHeadersPatch.initialHeaderExpanded(expanded)
            }
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion: CollapsedHeaders TopAppBarState skipped" } }

    runCatching {
        val vmMethod = Fingerprint(
            definingClass = "Lcom/reddit/screens/pager/v2/SubredditPagerViewModel;",
            returnType = "V",
            filters = listOf(
                methodCall(definingClass = "Lcom/reddit/domain/model/Subreddit;", name = "getUserIsSubscriber"),
                methodCall(definingClass = "Lcom/reddit/domain/model/Subreddit;", name = "getUserIsModerator"),
            ),
        ).memberOrNull ?: return@runCatching
        val subCls = classLoader.loadClass("com.reddit.domain.model.Subreddit")
        val getSub = subCls.getMethod("getUserIsSubscriber")
        val getMod = subCls.getMethod("getUserIsModerator")
        XposedBridge.hookMethod(
            vmMethod,
            scopedHook(getSub) {
                after { param ->
                    val actual = param.result as? Boolean ?: false
                    if (app.morphe.extension.reddit.patches.CollapsedHeadersPatch.collapseSubredditHeader(actual, false)) {
                        param.result = true
                    }
                }
            },
        )
        XposedBridge.hookMethod(
            vmMethod,
            scopedHook(getMod) {
                after { param ->
                    val actual = param.result as? Boolean ?: false
                    if (actual && app.morphe.extension.reddit.patches.CollapsedHeadersPatch.collapseSubredditHeader(true, true)) {
                        param.result = false
                    }
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "NexFusion: CollapsedHeaders SubredditPagerViewModel skipped" } }
}

val MediaViewerStatusBarFix = patch(
    name = "Hide media viewer status bar",
    description = "Restores status bar toggling in the media viewer on HyperOS and Android 14+.",
    use = false,
) {
    runCatching {
        val fbpActivity = classLoader.loadClass("com.reddit.fullbleedplayer.common.FbpActivity")
        XposedBridge.hookAllMethods(
            fbpActivity,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    app.morphe.extension.reddit.patches.HideMediaViewerComponentsPatch.onMediaViewerResumed(activity)
                }
            },
        )
        XposedBridge.hookAllMethods(
            fbpActivity,
            "finishAfterTransition",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    app.morphe.extension.reddit.patches.HideMediaViewerComponentsPatch.onMediaViewerClosing(activity)
                }
            },
        )
        val cls = app.morphe.extension.reddit.patches.HideMediaViewerComponentsPatch::class.java
        XposedBridge.hookMethod(cls.getDeclaredMethod("isHideStatusBarIncluded"), XC_MethodReplacement.returnConstant(true))
    }.onFailure { PatcherLog.info(it) { "NexFusion Reddit: MediaViewerStatusBarFix hook skipped" } }
}

val RedditPatches = arrayOf(
    RedditSettings,
    io.github.a092devs.nexfusion.morphe.shared.misc.settings.ForceSystemLanguage,
    DisableScreenshotBanner,
    HighQualityAvatars,
    OpenLinksDirectly,
    OpenLinksExternally,
    RedditBlockAutoModComments,
    RedgifsAudio,
    RedgifsHd,
    DisableAutoRefresh,
    ColorizeCommentIndentLines,
    HideAds,
    PermanentNsfw,
    FullWidthFeedMedia,
    TabletGridFeed,
    FeedAutoScroll,
    SanitizeSharingLinks,
    StartAsGuest,
    RemoveSubRedditDialog,
    ForceSystemFont,
    MediaViewerBlackBackground,
    DisableModernHome,
    RememberCollapsedComments,
    CollapseAllComments,
    HideSearchAnswersPreview,
    PortedHidePeopleAlsoSearchFor,
    HideVideosForYou,
    OpenSystemShareSheet,
    HidePostButtons,
    HideRelatedPostsSection,
    SearchHiddenProfiles,
    PortedPrivateBrowsingMode,
    PortedSwipeUpForComments,
    PortedFullScreenReply,
    DownloadAllFromGallery,
    DownloadLocation,
    DisableTrackers,
    DefaultVideoQuality,
    KeepFeedPosition,
    FeedFollowsSwipedPosts,
    HideExitHint,
    HideCommunitiesShelf,
    PortedKeepMediaViewerInSubreddit,
    HomeFeedTabs,
    PortedDisableRefreshOnBack,
    AlwaysShowHide,
    PortedDisableBottomBarAutoHide,
    GlassNavigationBar,
    HighContrastNavigationButtons,
    NavigationLabelSize,
    HideNavigationButtons,
    PortedHideAskButton,
    PortedShowViewCount,
    PortedEnableDebugging,
    ImmersiveMode,
    MediaViewerStatusBarFix,
    PortedHideCommentFlairsAndBadges,
    PortedHideAnswersPreview,
    PortedVideoPlaybackSpeed,
    PortedDisablePostDetailSwipe,
    PortedHideCommunityHighlights,
    PortedHideSuspensionBanner,
    ContentTypeFilter,
    FinerTextSize,
    SharePostContent,
    HideCommunityMenuBadge,
    CollapsedHeaders,
    HideInteractivePosts,
    HideInAppToasts,
    HidePinnedPosts,
    RecentlyVisitedLimit,
    HidePostMenuButton,
    HideSearchBarLogo,
    RedditAutoCaptions,
    CopyText,
    VolumeKeyNavigation,
    VideoPip,
)


