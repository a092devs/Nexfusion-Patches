// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify

import io.github.a092devs.nexfusion.SkipTest
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.fingerprint
import io.github.a092devs.nexfusion.morphe.findClassDirect
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.enums.UsingType
import org.luckypray.dexkit.result.FieldData
import org.luckypray.dexkit.result.MethodData
import java.lang.reflect.Modifier

// region Ads

val contextMenuViewModelClass = findClassDirect {
    runCatching {
        fingerprint { strings("ContextMenuViewModel(header=") }
    }.getOrElse {
        fingerprint {
            accessFlags(AccessFlags.CONSTRUCTOR)
            strings("ContextMenuViewModel cannot contain items with duplicate itemResId. id=")
            parameters("L", "Ljava/util/List;", "Z")
        }
    }.declaredClass!!
}

/**
 * The context menu item view model is `ViewModel(available, enabled, isPremiumUpsell, ...)`.
 *
 * Newer app versions no longer return the view model from a `getViewModel` method, so the
 * premium upsell filter skips itself when this field cannot be found.
 */
@get:SkipTest
val premiumUpsellField = findFieldDirect {
    val viewModelClass = findMethod {
        findFirst = true
        matcher { name = "getViewModel" }
    }.single().returnType!!
    viewModelClass.fields.filter { it.typeName == "boolean" }[1]
}

private fun DexKitBridge.sectionsGetters(structureClass: String): List<MethodData> {
    val classes = findClass {
        matcher { className(structureClass, StringMatchType.EndsWith) }
    }
    if (classes.isEmpty()) return emptyList()
    // The list is stored in the `sections_` protobuf field and read by its getter.
    val byField = findMethod {
        searchInClass(classes)
        matcher { addUsingField { name("sections_") } }
    }.filterNot { it.isConstructor }
    if (byField.isNotEmpty()) return byField
    // Fallback for R8-obfuscated builds (e.g. 9.2.10.3040) where `sections_` is renamed.
    return classes.flatMap { it.methods }.filter {
        !it.isConstructor && !Modifier.isStatic(it.modifiers) &&
            it.paramCount == 0 && it.returnTypeName.contains("List")
    }
}

/** Getters of the sections list of the home page model. */
val homeSectionsGetters = findMethodListDirect {
    sectionsGetters("casita.v1.resolved.HomeStructure") + sectionsGetters("homeapi.proto.HomeStructure")
}

/** Getter of the sections list of the browse (search page) model. */
val browseSectionsGetters = findMethodListDirect {
    sectionsGetters("browsita.v1.resolved.BrowseStructure")
}

/**
 * Getter of the sections list of the now playing view scroll feed. The feed embeds a brand-ad
 * card below the lyrics card.
 *
 * Unlike Home/Browse, `NpvScrollStructure` also has an `addSection(Section)` method that reads
 * the backing `sections_` field, so the getter is pinned to the methods without parameters.
 */
val npvSectionsGetter = findMethodDirect {
    findMethod {
        matcher {
            declaredClass("scrollsita.v1.NpvScrollStructure", StringMatchType.EndsWith)
            addUsingField {
                usingType = UsingType.Read
                name = "sections_"
            }
            paramTypes(emptyList())
        }
    }.firstOrNull { it.returnTypeName != "void" }
        ?: findMethod {
            matcher {
                declaredClass("scrollsita.v1.NpvScrollStructure", StringMatchType.EndsWith)
                paramTypes(emptyList())
                returnType("java.util.List")
            }
        }.firstOrNull()
        ?: findClass {
            matcher { className("scrollsita.v1.NpvScrollStructure", StringMatchType.EndsWith) }
        }.flatMap { it.methods }.first {
            !it.isConstructor && !Modifier.isStatic(it.modifiers) &&
                it.paramCount == 0 && it.returnTypeName.contains("List")
        }
}

private fun DexKitBridge.pendragonRequests(requestClass: String) = findMethod {
    matcher {
        name = "apply"
        addInvoke {
            name = "<init>"
            declaredClass(requestClass, StringMatchType.EndsWith)
        }
    }
}

val pendragonRequestMethods = findMethodListDirect {
    pendragonRequests(".FetchMessageRequest") + pendragonRequests(".FetchMessageListRequest") +
        pendragonRequests(".FetchMessageForPreviewRequest")
}

val embeddedAdPlaylistPropertiesConstructor = findMethodDirect {
    findClass {
        matcher { usingStrings("android-embeddedadplaylist", "embedded_ad_placement") }
    }.flatMap { classes ->
        classes.methods.filter { it.isConstructor && it.paramCount > 2 }
    }.single()
}

/**
 * Plugin entries of the now playing view are created with `(String name, Plugin plugin, boolean enabled)`.
 */
val npvPluginEntryConstructors = findMethodListDirect {
    findMethod {
        matcher { usingStrings("EmbeddedAdNpvPlugin") }
    }.flatMap { it.invokes }.filter { method ->
        val parameters = method.paramTypeNames
        method.isConstructor && parameters.size == 3 &&
            parameters[0] == "java.lang.String" && parameters[2] == "boolean"
    }.distinctBy { it.descriptor }
}

/**
 * Constructor of `com.spotify.esperanto.esperanto.CoroutineClientBase`, the base class of all
 * esperanto clients, taking the `CoroutineTransport`.
 */
val coroutineClientBaseConstructor = findMethodDirect {
    findMethod {
        matcher {
            declaredClass("com.spotify.esperanto.esperanto.CoroutineClientBase")
            name = "<init>"
            paramTypes("com.spotify.esperanto.esperanto.CoroutineTransport")
        }
    }.first()
}

// endregion

// region Layout

val navigationTabEnumClass = findClassDirect {
    findClass {
        matcher {
            superClass("java.lang.Enum")
            usingStrings(listOf("HOME", "SEARCH", "YOUR_LIBRARY", "PREMIUM", "CREATE"), StringMatchType.Equals)
        }
    }.single()
}

/**
 * The bottom navigation is created with `(Tab, Tab, Tab, Tab, Tab, int flags)`.
 */
val navigationTabSetConstructor = findMethodDirect {
    val tabEnum = navigationTabEnumClass()
    val fields = findField {
        matcher { type(tabEnum.name) }
    }.filter { !Modifier.isStatic(it.modifiers) }
    val tabClasses = fields.map { it.declaredClassName }.toSet()
    findMethod {
        matcher {
            paramCount(6)
            paramTypes(listOf(null, null, null, null, null, "int"))
        }
    }.filter { method ->
        method.isConstructor &&
            tabClasses.contains(method.paramTypeNames[0]) &&
            method.paramTypeNames.subList(0, 5).distinct().size == 1
    }.single()
}

/**
 * Remote config property getter for `premium_tab_enabled` (e.g., `dzy0.b()Z`),
 * called when building the bottom navigation tabs.
 */
val premiumTabEnabledMethod = findMethodDirect {
    val tabEnum = navigationTabEnumClass()
    val propsClass = findClass {
        matcher {
            usingStrings(listOf("premium_tab_enabled", "enable_premium_marketing"), StringMatchType.Equals)
        }
    }.single()
    val propsBoolMethods = propsClass.methods.filter {
        it.returnTypeName == "boolean" && it.paramCount == 0
    }.associateBy { it.descriptor }

    val tabBuilders = findMethod {
        matcher {
            addUsingField { type(tabEnum.name) }
        }
    }
    tabBuilders.asSequence()
        .flatMap { it.invokes.asSequence() }
        .firstOrNull { it.descriptor in propsBoolMethods }
        ?: propsBoolMethods.values.elementAt(1)
}

// endregion

// region Misc

val canBindAppWidgetPermissionMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            usingStrings("android.permission.BIND_APPWIDGET")
        }
    }.firstOrNull()
        ?: findMethod {
            matcher {
                returnType = "java.lang.Boolean"
                usingStrings("android.permission.BIND_APPWIDGET")
            }
        }.firstOrNull()
        ?: error("BIND_APPWIDGET boolean check not found in this version")
}

// endregion

// region Privacy

val shareCopyUrlMethod = findMethodDirect {
    findMethod {
        matcher {
            name = "invokeSuspend"
            returnType = "java.lang.Object"
            paramTypes("java.lang.Object")
            usingStrings("clipboard", "Spotify Link")
        }
    }.firstOrNull() ?: findMethod {
        matcher {
            name = "apply"
            returnType = "java.lang.Object"
            paramTypes("java.lang.Object")
            usingStrings("clipboard", "createNewSession failed")
        }
    }.first()
}

val formatAndroidShareSheetUrlMethod = findMethodDirect {
    findMethod {
        matcher {
            modifiers = Modifier.PUBLIC or Modifier.STATIC
            returnType = "java.lang.String"
            paramTypes(null, "java.lang.String")
            addUsingNumber('\n'.code)
        }
    }.firstOrNull() ?: findMethod {
        matcher {
            modifiers = Modifier.PUBLIC or Modifier.STATIC
            returnType = "java.lang.String"
            paramTypes(null, "java.lang.String")
            usingStrings("\n")
        }
    }.firstOrNull() ?: findMethod {
        matcher {
            modifiers = Modifier.PUBLIC
            returnType = "java.lang.String"
            paramTypes("com.spotify.share.social.sharedata.ShareData", "java.lang.String")
            addUsingNumber('\n'.code)
        }
    }.first()
}

// endregion

// region Settings

private const val SETTINGS_STATE_SERIAL_NAME = "com.spotify.settings.rxsettings.SettingsState"

/**
 * Locates the boolean field of the settings state class through its generated
 * kotlinx.serialization serializer.
 */
private fun DexKitBridge.settingsStateFieldBySerializer(elementName: String): FieldData {
    val serializerClass = findMethod { matcher { usingStrings(elementName) } }
        .mapNotNull { it.declaredClass }
        .distinct()
        .firstOrNull { candidate ->
            candidate.methods.any { method ->
                method.invokes.any { it.isConstructor && it.paramCount >= 10 }
            }
        } ?: error("SettingsState serializer not found")

    val descriptorInit = serializerClass.methods.first { it.usingStrings.contains(elementName) }
    val strings = descriptorInit.usingStrings
    val serialNameIndex = strings.indexOf(SETTINGS_STATE_SERIAL_NAME)
    require(serialNameIndex >= 0) { "Serial name not found in ${serializerClass.descriptor}" }
    val elementIndex = strings.indexOf(elementName) - serialNameIndex - 1
    require(elementIndex >= 0) { "Element $elementName not found in ${serializerClass.descriptor}" }

    val stateConstructor = serializerClass.methods
        .flatMap { it.invokes }
        .filter { it.isConstructor && it.paramCount >= 10 }
        .maxByOrNull { it.paramCount }
        ?: error("SettingsState constructor not found in ${serializerClass.descriptor}")
    val stateClass = stateConstructor.declaredClass
        ?: error("SettingsState class not found in ${stateConstructor.descriptor}")

    val fields = stateClass.fields.filter { !Modifier.isStatic(it.modifiers) }
    val field = fields.getOrNull(elementIndex)
        ?: error("No field #$elementIndex in ${stateClass.descriptor}")
    require(field.typeName == "boolean") {
        "Field ${field.descriptor} for $elementName is not boolean"
    }
    return field
}

/**
 * Legacy lookup through the generated `…showUnavailableTracks` property reference.
 */
private fun DexKitBridge.settingsStateFieldByPropertyReference(propertyName: String): FieldData {
    val propertyReferenceClass = findMethod { matcher { usingStrings("${propertyName}()Z") } }
        .mapNotNull { it.declaredClass }
        .distinct()
        .firstOrNull { candidate ->
            candidate.methods.any { method ->
                method.name == "get" &&
                    method.returnTypeName == "java.lang.Object" &&
                    method.paramTypeNames == listOf("java.lang.Object")
            }
        } ?: error("Property reference class for $propertyName not found")

    val getter = propertyReferenceClass.methods.first { method ->
        method.name == "get" &&
            method.returnTypeName == "java.lang.Object" &&
            method.paramTypeNames == listOf("java.lang.Object")
    }
    return getter.usingFields.single().field
}

/**
 * The boolean field backing Spotify's own "Show unplayable songs" setting (`show_unavailable_tracks`
 * in the server-synced settings state).
 */
val showUnavailableTracksField = findFieldDirect {
    runCatching { settingsStateFieldBySerializer("show_unavailable_tracks") }
        .recoverCatching { settingsStateFieldByPropertyReference("showUnavailableTracks") }
        .getOrThrow()
}

// endregion
