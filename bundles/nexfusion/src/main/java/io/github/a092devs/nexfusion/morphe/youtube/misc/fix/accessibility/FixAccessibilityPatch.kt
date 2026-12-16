package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.accessibility

import android.os.Build
import android.view.MotionEvent
import android.view.TouchDelegate
import android.view.View
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement.returnConstant
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_51_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_23_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.patch

internal val FixAccessibility = patch {
    dependsOn(VersionCheck)
    if (!is_21_23_or_greater) {
        runCatching {
            ::captionTextViewConstructorMethod.hookMethod {
                after { (it.thisObject as View).accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
            }
        }
    }
    if (is_20_51_or_greater && !is_21_42_or_greater) {
        runCatching {
            if (is_21_30_or_greater) {
                ::touchExplorationHoverEventMethod.hookMethod(returnConstant(false))
            } else if (Build.VERSION.SDK_INT >= 29) {
                val delegateClass = ::touchDelegateConstructorMethod.method.declaringClass
                TouchDelegate::class.java.getMethod("onTouchExplorationHoverEvent", MotionEvent::class.java)
                    .hookMethod {
                        before { if (delegateClass.isInstance(it.thisObject)) it.result = false }
                    }
            }
        }
    }
}
