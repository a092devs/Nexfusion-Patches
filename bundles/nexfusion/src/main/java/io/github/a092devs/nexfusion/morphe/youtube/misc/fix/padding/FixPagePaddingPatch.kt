package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.padding

import android.support.v7.widget.RecyclerView
import android.view.View
import app.morphe.extension.youtube.patches.FixPagePaddingPatch
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_07_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_46_or_greater
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

internal val FixPagePadding = patch {
    dependsOn(VersionCheck)
    if (is_21_07_or_greater) {
        if (!is_21_46_or_greater) insertLiteralOverride(45724388L, false)
        insertLiteralOverride(45794752L, false)
    }

    runCatching {
        if (is_21_46_or_greater) {
            PageBottomMarginFingerprint.hookMethod(scopedHook(::pageKeyboardHeightMethod.method) {
                after { it.result = FixPagePaddingPatch.getKeyboardMargin(it.result as Int) }
            })
        } else {
            PageBottomMarginLegacyFingerprint.hookMethod(scopedHook(::pageKeyboardInsetsMethod.method) {
                before { outerParam.setObjectExtra("navigationKeyboardMargin", true) }
            })
            PageBottomMarginLegacyFingerprint.hookMethod(scopedHook(::pageBottomMarginConstructor.constructor) {
                before {
                    if (it.args[1] == 1 && outerParam.getObjectExtra("navigationKeyboardMargin") == true) {
                        it.args[0] = FixPagePaddingPatch.getKeyboardMargin(it.args[0] as Int)
                    }
                }
            })
        }
    }

    runCatching {
        val setPadding = RecyclerView::class.java.getMethod(
            "setPadding",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        ::searchResultsListBottomPaddingMethods.dexMethodList.forEach { method ->
            method.hookMethod(scopedHook(setPadding) {
                before {
                    if (innerDepth == 0) {
                        it.args[3] = FixPagePaddingPatch.getAdjustedFeedListBottomPadding(
                            it.thisObject as View,
                            it.args[3] as Int,
                        )
                    }
                }
            })
        }
        if (is_20_26_or_greater) {
            FeedListPaddingFingerprint.hookMethod(scopedHook(setPadding) {
                before {
                    if (innerDepth == 0) {
                        val view = it.thisObject as View
                        val bottom = FixPagePaddingPatch.getAdjustedFeedListBottomPadding(
                            view,
                            it.args[3] as Int,
                        )
                        FixPagePaddingPatch.setFeedListPadding(
                            view,
                            it.args[0] as Int,
                            it.args[1] as Int,
                            it.args[2] as Int,
                            bottom,
                        )
                        it.result = null
                    }
                }
            })
        }
        if (is_21_30_or_greater) {
            runCatching {
                val addAttachListener = RecyclerView::class.java.getMethod(
                    "addOnAttachStateChangeListener",
                    View.OnAttachStateChangeListener::class.java,
                )
                PageListCreationFingerprint.hookMethod(scopedHook(addAttachListener) {
                    before { param ->
                        if (innerDepth == 0) {
                            val listView = param.thisObject as? View ?: return@before
                            FixPagePaddingPatch.onPageListCreated(listView, false)
                        }
                    }
                })
            }
        }
    }
}
