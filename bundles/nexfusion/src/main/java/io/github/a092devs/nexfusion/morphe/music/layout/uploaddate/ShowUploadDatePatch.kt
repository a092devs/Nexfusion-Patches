package io.github.a092devs.nexfusion.morphe.music.layout.uploaddate

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import app.morphe.extension.music.patches.components.UploadDateMenuFilter
import app.morphe.extension.music.patches.uploaddate.ShowUploadDatePatch
import app.morphe.extension.music.patches.uploaddate.UploadDateView
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private const val UPLOAD_DATE_TAG = "morphe_music_upload_date_view"

private object TextComponentConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(string("TextComponent")),
)

private object TextComponentMaxLinesFingerprint : Fingerprint(
    classFingerprint = TextComponentConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Ljava/lang/CharSequence;"),
        opcode(Opcode.IF_LEZ),
        methodCall(returnType = "I", parameters = listOf(), location = MatchAfterWithin(5)),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT, type = "I", location = MatchAfterWithin(5)),
    ),
)

private object MusicMenuBottomSheetLayoutFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf(),
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "music_menu_bottom_sheet_dialog_fragment")),
)

private object MusicMenuBottomSheetItemsFingerprint : Fingerprint(
    classFingerprint = MusicMenuBottomSheetLayoutFingerprint,
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/lang/Object;"),
        methodCall(smali = "Ljava/util/List;->iterator()Ljava/util/Iterator;"),
        methodCall(smali = "Ljava/util/Iterator;->next()Ljava/lang/Object;"),
        opcode(Opcode.CHECK_CAST, location = MatchAfterWithin(3)),
        methodCall(name = "add", parameters = listOf("Ljava/lang/Object;"), returnType = "Z", location = MatchAfterImmediately()),
    ),
)

private object MenuHeaderConstructorFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "music_menu_title")),
)

private object MenuHeaderBindFingerprint : Fingerprint(
    classFingerprint = MenuHeaderConstructorFingerprint,
    returnType = "V",
    parameters = listOf("L", "Ljava/lang/Object;"),
    filters = listOf(methodCall(smali = "Landroid/widget/TextView;->setSelected(Z)V")),
)

private val lithoTextField = findFieldDirect {
    TextComponentMaxLinesFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private val lithoMaxLinesField = findFieldDirect {
    TextComponentMaxLinesFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val nativeMenuField = findFieldDirect {
    MusicMenuBottomSheetItemsFingerprint.instructionMatches.first().instruction.fieldRef!!
}

val ShowUploadDate = patch(
    name = "Show upload date",
    description = "Adds an option to show the upload date of songs and videos under the artist, in the player and in the song menu.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MusicVideoInformation,
        textComponentPatch,
        LithoFilter,
    )

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference(
            "morphe_music_upload_date",
            titleKey = "morphe_music_show_upload_date_title",
            tag = app.morphe.extension.shared.settings.preference.ExplainedListPreference::class.java,
        ),
    )

    addLithoFilter(UploadDateMenuFilter())

    hookSpannableStringOverride { ctx, text ->
        ShowUploadDatePatch.onLithoTextLoaded(ctx, text)
    }

    musicVideoIdHooks.add { videoId ->
        ShowUploadDatePatch.onPlayerSongBound(videoId)
    }

    runCatching {
        val watchWhileClass = runCatching {
            classLoader.loadClass("com.google.android.apps.youtube.music.watchpage.ui.WatchWhileLayout")
        }.getOrNull() ?: return@runCatching

        val onFinish = watchWhileClass.getDeclaredMethod("onFinishInflate")
        XposedBridge.hookMethod(onFinish, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val root = param.thisObject as? ViewGroup ?: return
                if (root.findViewWithTag<UploadDateView>(UPLOAD_DATE_TAG) != null) return
                runCatching {
                    val res = root.resources
                    val pkg = root.context.packageName
                    val containerId = res.getIdentifier("title_and_artist_container", "id", pkg)
                        .takeIf { it != 0 }
                        ?: res.getIdentifier("current_song_view", "id", pkg)
                    val artistId = res.getIdentifier("artist", "id", pkg)
                    if (containerId == 0 || artistId == 0) return@runCatching
                    val container = root.findViewById<ViewGroup>(containerId) ?: return@runCatching
                    var artistRow: View? = root.findViewById(artistId) ?: return@runCatching
                    while (artistRow != null && artistRow.parent !== container) {
                        artistRow = artistRow.parent as? View
                    }
                    if (artistRow == null) return@runCatching
                    val idx = container.indexOfChild(artistRow)
                    if (idx < 0) return@runCatching
                    val view = UploadDateView(root.context, null).apply {
                        tag = UPLOAD_DATE_TAG
                        visibility = View.GONE
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    }
                    container.addView(view, idx + 1)
                }.onFailure {
                    Logger.printDebug { "ShowUploadDate: failed to attach view: ${it.message}" }
                }
            }
        })
    }.onFailure {
        Logger.printInfo { "ShowUploadDate: hook failed" + ": " + it.message }
    }

    try {
        val textField = ::lithoTextField.field.apply { isAccessible = true }
        val maxLinesField = ::lithoMaxLinesField.field.apply { isAccessible = true }
        TextComponentMaxLinesFingerprint.hookMethod {
            after { param ->
                val result = param.result ?: return@after
                val text = textField.get(result) as? CharSequence ?: return@after
                val bound = ShowUploadDatePatch.onLithoTextBound(text)
                if (bound !== text) {
                    textField.set(result, bound)
                }
                val maxLines = maxLinesField.getInt(result)
                val updatedMax = ShowUploadDatePatch.getLithoTextMaxLines(bound, maxLines)
                if (updatedMax != maxLines) {
                    maxLinesField.setInt(result, updatedMax)
                }
            }
        }
    } catch (t: Throwable) {
        Logger.printInfo { "ShowUploadDate: LithoTextMaxLines hook skipped" + ": " + t.message }
    }

    try {
        val menuField = ::nativeMenuField.field.apply { isAccessible = true }
        MusicMenuBottomSheetItemsFingerprint.hookMethod {
            before { param ->
                val menu = menuField.get(param.thisObject) ?: return@before
                ShowUploadDatePatch.onNativeMenuCreated(menu)
            }
        }
        val setSelected = TextView::class.java.getMethod("setSelected", Boolean::class.javaPrimitiveType)
        MenuHeaderBindFingerprint.hookMethod(
            scopedHook(setSelected) {
                after { param ->
                    val tv = param.thisObject as? TextView ?: return@after
                    ShowUploadDatePatch.onNativeMenuHeaderBound(tv)
                }
            },
        )
    } catch (t: Throwable) {
        Logger.printInfo { "ShowUploadDate: NativeMenuHeader hook skipped" + ": " + t.message }
    }
}
