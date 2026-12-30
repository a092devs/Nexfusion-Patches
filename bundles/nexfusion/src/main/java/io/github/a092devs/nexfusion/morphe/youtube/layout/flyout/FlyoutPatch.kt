package io.github.a092devs.nexfusion.morphe.youtube.layout.flyout

import android.app.Dialog
import android.widget.PopupWindow
import android.widget.TextView
import app.morphe.extension.youtube.patches.utils.FlyoutUtils
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general.ContextualMenuItemBuilderFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general.contextualMenuItemTextFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general.contextualMenuItemTextViewField
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Field

lateinit var protocolBufferField: Field
lateinit var protocolBufferFieldClass: Class<*>
lateinit var flyoutMenuVideoIdField: Field
lateinit var flyoutMenuVideoIdClass: Class<*>

/* unused */
val flyoutPatch = patch(
    description = "Provides shared flyout menu hooks.",
) {
    dependsOn(
        LithoFilter,
        VideoInformationPatch,
        elementProtoParserHookPatch,
    )

    protocolBufferField = ::ProtocolBufferField.field
    protocolBufferFieldClass = ::ProtocolBufferFieldClass.clazz
    flyoutMenuVideoIdField = ::FlyoutMenuVideoIdField.field
    flyoutMenuVideoIdClass = ::FlyoutMenuVideoIdClass.clazz

    FeedFlyoutBufferObjectFingerprint.hookMethod {
        before {
            val map = it.args.getOrNull(1) as? Map<*, *> ?: return@before
            FlyoutUtils.extractFlyoutIdFromMap(wrapMap(map))
        }
    }

    FeedBottomSheetFlyoutFingerprint.hookMethod {
        after {
            FlyoutUtils.setBottomSheetFlyout(it.result as? Dialog)
        }
    }

    ::FeedPopupWindowFlyout.dexMethodList.forEach {
        it.hookMethod(
            scopedHook(
                DexMethod($$"Landroid/widget/PopupWindow;->setOnDismissListener(Landroid/widget/PopupWindow$OnDismissListener;)V").toMethod(),
                {
                    before {
                        FlyoutUtils.setPopupWindowFlyout(it.thisObject as PopupWindow)
                    }
                })
        )
    }



    // Track and initialize flyout menu buttons generically.
    val getSubMessageMethod = ::getSubMessageReference.method
    val getButtonTextMethod = ::getButtonTextReference.method
    val enumIntField = ::enumIntField.field
    val enumMethodCall = ::enumMethodCall.method
    val currentButtonEnum = ThreadLocal<Enum<*>?>()

    FeedFlyoutButtonsInitializerFingerprint.hookMethod(scopedHook(getSubMessageMethod) {
        after {
            val subMsg = it.result ?: return@after
            val enumVal = runCatching {
                enumMethodCall(null, enumIntField.get(subMsg)) as? Enum<*>
            }.getOrNull()
            currentButtonEnum.set(enumVal)
        }
    })

    FeedFlyoutButtonsInitializerFingerprint.hookMethod(scopedHook(getButtonTextMethod) {
        after {
            val enumValue = currentButtonEnum.get()
            currentButtonEnum.remove()
            if (enumValue != null) {
                val buttonText = it.result as? CharSequence
                val filtered = FlyoutUtils.hideShortsSaveButton(enumValue, buttonText)
                if (filtered !== buttonText) {
                    it.result = filtered
                }
                FlyoutUtils.setCurrentButtonInfo(enumValue, filtered, filtered)
            }
        }
    })

    runCatching {
        ContextualMenuItemBuilderFingerprint.hookMethod(scopedHook(::contextualMenuItemTextFingerprint.member) {
            val textViewField = ::contextualMenuItemTextViewField.field
            after {
                val textView = textViewField.get(outerParam.thisObject) as? TextView

                val messageLite = it.args[0]
                val enumValue = enumMethodCall(null, enumIntField.get(getSubMessageMethod(messageLite)))
                FlyoutUtils.setCurrentButtonInfo(enumValue as Enum<*>, textView)
            }
        })
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: flyoutPatch ContextualMenuItemBuilderFingerprint skipped" }
    }
}

private fun wrapMap(map: Map<*, *>): Map<*, *> {
    val newMap = mutableMapOf<Any?, Any?>()
    val tag = "com.google.android.libraries.youtube.innertube.endpoint.tag"
    val sender_view = "com.google.android.libraries.youtube.rendering.elements.sender_view"
    newMap[tag] = wrap(map[tag])
    newMap[sender_view] = map[sender_view]
    return newMap
}

private fun wrap(obj: Any?): Any? {
    if (obj == null) return null

    return if (flyoutMenuVideoIdClass.isAssignableFrom(obj::class.java)) {
        FlyoutUtils.FlyoutMenuVideoIdInterface { flyoutMenuVideoIdField.get(obj) as String? }
    } else if (protocolBufferFieldClass.isAssignableFrom(obj::class.java)) {
        FlyoutUtils.ProtocolBufferFieldInterface { protocolBufferField.get(obj) as ByteArray? }
    } else {
        obj
    }
}
