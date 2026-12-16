package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.accessibility

import io.github.a092devs.nexfusion.RequireAppVersion
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.resourceMappings

@get:RequireAppVersion(maxVersion = "21.23.000")
internal val captionTextViewConstructorMethod = findMethodDirect {
    val id = resourceMappings["id", "subtitle_window_identifier"].toLong()
    findMethod {
        matcher {
            name = "<init>"
            paramTypes("android.content.Context")
            declaredClass {
                superClass("android.view.View")
            }
            usingNumbers(id)
        }
    }.single()
}

@get:RequireAppVersion("20.51.000", "21.42.000")
internal val touchDelegateConstructorMethod = findMethodDirect {
    findMethod {
        matcher {
            name = "<init>"
            paramTypes("com.facebook.litho.ComponentHost")
            declaredClass {
                superClass("android.view.TouchDelegate")
            }
        }
    }.single()
}

@get:RequireAppVersion("21.30.000", "21.42.000")
internal val touchExplorationHoverEventMethod = findMethodDirect {
    val delegateCls = findMethod {
        matcher {
            name = "<init>"
            paramTypes("com.facebook.litho.ComponentHost")
            declaredClass {
                superClass("android.view.TouchDelegate")
            }
        }
    }.single().declaredClass!!.name
    findMethod {
        matcher {
            declaredClass = delegateCls
            name = "onTouchExplorationHoverEvent"
            returnType = "boolean"
            paramTypes("android.view.MotionEvent")
        }
    }.single()
}
