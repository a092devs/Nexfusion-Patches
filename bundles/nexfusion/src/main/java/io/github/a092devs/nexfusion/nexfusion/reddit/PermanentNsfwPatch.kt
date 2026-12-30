package io.github.a092devs.nexfusion.nexfusion.reddit

import android.view.View
import app.morphe.extension.reddit.patches.PermanentNsfwPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private const val ACCOUNT_PREFS = "Lcom/reddit/domain/model/AccountPreferences;"

val PermanentNsfw = patch(
    name = "Permanently disable NSFW content",
    description = "Adds an option to permanently disable NSFW content and NSFW search results.",
    use = false,
) {
    dependsOn(RedditSettings)

    runCatching {
        Fingerprint(
            returnType = "Z",
            parameters = listOf(),
            filters = listOf(
                string("nsfw_over18_enabled"),
                methodCall(definingClass = ACCOUNT_PREFS, name = "getOver18"),
            ),
        ).hookMethod {
            before { param ->
                if (PermanentNsfwPatch.isEnabled()) {
                    param.result = false
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit PermanentNsfw: NsfwViewingPreference skipped" } }

    listOf("getOver18", "getSearchIncludeOver18").forEach { methodName ->
        runCatching {
            Fingerprint(
                definingClass = ACCOUNT_PREFS,
                name = methodName,
                returnType = "Z",
                parameters = listOf(),
            ).hookMethod {
                before { param ->
                    if (PermanentNsfwPatch.isEnabled()) {
                        param.result = false
                    }
                }
            }
        }
    }

    runCatching {
        val stateClass = classLoader.loadClass("com.reddit.domain.model.AccountPreferences\$PreferenceState")
        val disabledState = stateClass.getField("Disabled").get(null)
        Fingerprint(
            definingClass = ACCOUNT_PREFS,
            name = "getNsfwEnabledPreferenceState",
            returnType = "Lcom/reddit/domain/model/AccountPreferences\$PreferenceState;",
            parameters = listOf(),
        ).hookMethod {
            before { param ->
                if (PermanentNsfwPatch.isEnabled()) {
                    param.result = disabledState
                }
            }
        }
    }

    runCatching {
        Fingerprint(
            definingClass = "Lcom/reddit/domain/SafeSearch;",
            name = "getValue",
            returnType = "Ljava/lang/String;",
            parameters = listOf(),
        ).hookMethod {
            before { param ->
                if (PermanentNsfwPatch.isEnabled()) {
                    param.result = "on"
                }
            }
        }
    }

    runCatching {
        Fingerprint(
            definingClass = "Lcom/reddit/search/domain/model/FilterValues;",
            name = "<init>",
            returnType = "V",
            parameters = listOf(
                "Lcom/reddit/domain/model/search/Query;",
                "Lcom/reddit/search/domain/model/SearchSortType;",
                "Lcom/reddit/search/domain/model/SearchSortTimeFrame;",
                "Z",
            ),
        ).hookMethod {
            before { param ->
                val safeSearch = param.args.getOrNull(3) as? Boolean ?: return@before
                param.args[3] = PermanentNsfwPatch.enforceSafeSearch(safeSearch)
            }
        }
    }

    runCatching {
        Fingerprint(
            definingClass = ACCOUNT_PREFERENCES_CLASS_DESC,
            name = "setOver18",
            returnType = "V",
            parameters = listOf("Z"),
        ).hookMethod {
            before { param ->
                val enabled = param.args.getOrNull(0) as? Boolean ?: return@before
                param.args[0] = PermanentNsfwPatch.allowNsfw(enabled)
            }
        }
    }

    listOf("label_over18", "label_blur_nsfw_images").forEach { resName ->
        runCatching {
            Fingerprint(
                returnType = "V",
                filters = listOf(resourceLiteral(ResourceType.STRING, resName)),
            ).hookMethod {
                before { param ->
                    if (PermanentNsfwPatch.isEnabled()) {
                        param.result = Unit
                    }
                }
            }
        }
    }

    runCatching {
        Fingerprint(
            definingClass = "Lcom/reddit/screen/drawer/LeaveIncognitoModeScreen;",
            name = "onCreateView",
        ).hookMethod {
            after { param ->
                (param.result as? View)?.let { PermanentNsfwPatch.hideAnonymousControls(it) }
            }
        }
    }
}

private const val ACCOUNT_PREFERENCES_CLASS_DESC = ACCOUNT_PREFS
