package io.github.a092devs.nexfusion.morphe.music.layout.hide.general

import app.morphe.extension.music.patches.components.CommentsFilter
import app.morphe.extension.music.patches.components.CustomFilter
import app.morphe.extension.music.patches.components.LayoutComponentsFilter
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.scopedHook
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.patch

private val chipCloudFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.LAYOUT,
            "chip_cloud",
        ),
        io.github.a092devs.nexfusion.morphe.opcode(io.github.a092devs.nexfusion.morphe.Opcode.CONST_4, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.opcode(io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_STATIC, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.opcode(io.github.a092devs.nexfusion.morphe.Opcode.MOVE_RESULT_OBJECT, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
    ),
)

private val chipCloudInflateMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    chipCloudFp.instructionMatches[2].instruction.methodRef!!
}

val HideLayoutComponents = patch(
    name = "Hide layout components",
    description = "Adds options to hide general layout components.",
    use = false,
) {
    dependsOn(LithoFilter)

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_music_hide_ask_for_music_shelf"),
        SwitchPreference("morphe_music_hide_floating_play_button", summary = true),
        SwitchPreference(
            "morphe_music_hide_podcast_episode_download_button",
            titleKey = "morphe_music_hide_download_button_title",
            summary = true
        ),
        SwitchPreference("morphe_music_hide_new_button", summary = true),
    )

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_custom_filter_screen",
            titleKey = "morphe_custom_filter_screen_title",
            summaryKey = "morphe_custom_filter_screen_summary",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference(
                    key = "morphe_music_custom_filter",
                    titleKey = "morphe_custom_filter_title"
                ),
                TextPreference(
                    key = "morphe_music_custom_filter_strings",
                    titleKey = "morphe_custom_filter_screen_title",
                    summaryKey = "morphe_custom_filter_strings_summary",
                    inputType = InputType.TEXT_MULTI_LINE
                )
            )
        )
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_comments_screen",
            titleKey = "morphe_comments_screen_title",
            summaryKey = "morphe_comments_screen_summary",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_hide_comments_community_guidelines", titleKey = "morphe_hide_comments_community_guidelines_title"),
                SwitchPreference("morphe_music_hide_comments_context"),
                SwitchPreference("morphe_music_hide_comments_emoji_button", titleKey = "morphe_hide_comments_emoji_button_title"),
                SwitchPreference("morphe_music_hide_comments_gif_button", titleKey = "morphe_hide_comments_gif_button_title"),
                SwitchPreference(
                    "morphe_music_hide_comments_gifs_and_images",
                    titleKey = "morphe_hide_comments_gifs_and_images_title",
                    summaryKey = "morphe_hide_comments_gifs_and_images_summary"
                ),
                SwitchPreference("morphe_music_hide_comments_info_button", titleKey = "morphe_hide_comments_info_button_title"),
                SwitchPreference("morphe_music_hide_comments_timestamp_button", titleKey = "morphe_hide_comments_timestamp_button_title")
            )
        ),
        SwitchPreference("morphe_music_hide_audio_video_toggle"),
        PreferenceCategory(
            titleKey = "morphe_music_hide_lyrics_panel_category_title",
            preferences = setOf(
                SwitchPreference(
                    "morphe_music_hide_lyrics_share_button",
                    titleKey = "morphe_music_hide_share_button_title"
                ),
                SwitchPreference("morphe_music_hide_lyrics_translate_button", titleKey = "morphe_hide_translate_button_title")
            )
        ),
        SwitchPreference("morphe_music_hide_repeat_button"),
        SwitchPreference("morphe_music_hide_shuffle_button"),
    )

    addLithoFilter(LayoutComponentsFilter())
    addLithoFilter(CustomFilter())
    addLithoFilter(CommentsFilter())

    // Hide comments info button.
    runCatching {
        val infoBtnId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("information_button")
        if (infoBtnId != 0) {
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                parameters = listOf("Landroid/content/Context;"),
                filters = listOf(
                    io.github.a092devs.nexfusion.morphe.resourceLiteral(
                        io.github.a092devs.nexfusion.morphe.ResourceType.ID,
                        "information_button",
                    ),
                    io.github.a092devs.nexfusion.morphe.opcode(io.github.a092devs.nexfusion.morphe.Opcode.CHECK_CAST),
                ),
            ).hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    android.view.View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType),
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == infoBtnId) {
                            (param.result as? android.view.View)?.let { CommentsFilter.hideCommentsInfoButton(it) }
                        }
                    }
                },
            )
        }
    }

    // Hide the floating Play button in playlists.
    runCatching {
        val fabId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("extended_floating_action_button")
        if (fabId != 0) {
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                name = "onCreateView",
                filters = listOf(
                    io.github.a092devs.nexfusion.morphe.resourceLiteral(
                        io.github.a092devs.nexfusion.morphe.ResourceType.ID,
                        "extended_floating_action_button"
                    ),
                )
            ).hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    android.view.View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType)
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == fabId) {
                            LayoutComponentsFilter.hideFloatingPlayButton(param.result as? android.view.View)
                        }
                    }
                }
            )
        }
    }

    // Hide filter bar + pull-to-refresh height fix.
    try {
        val inflateMethod = ::chipCloudInflateMethodRef.method
        chipCloudFp.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(inflateMethod) {
                after { param ->
                    (param.result as? android.view.View)?.let { LayoutComponentsFilter.hideFilterBar(it) }
                }
            },
        )
        val chipCloudSetHeightFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            classFingerprint = chipCloudFp,
            accessFlags = listOf(
                io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
                io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
            ),
            returnType = "V",
            parameters = listOf("I"),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Landroid/widget/RelativeLayout;", name = "getLayoutParams"),
                io.github.a092devs.nexfusion.morphe.fieldAccess(
                    opcode = io.github.a092devs.nexfusion.morphe.Opcode.IPUT,
                    definingClass = $$"Landroid/view/ViewGroup$LayoutParams;",
                    name = "height",
                ),
                io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Landroid/widget/RelativeLayout;", name = "setLayoutParams"),
            ),
        )
        chipCloudSetHeightFp.hookMethod {
            before { param ->
                val height = param.args.getOrNull(0) as? Int ?: return@before
                param.args[0] = LayoutComponentsFilter.getFilterBarHeight(height)
            }
        }
    } catch (_: Throwable) {}

    // Hide player collapse arrow and title arrow.
    runCatching {
        val collapseId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("player_collapse_button")
        if (collapseId != 0) {
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                filters = listOf(
                    io.github.a092devs.nexfusion.morphe.resourceLiteral(
                        io.github.a092devs.nexfusion.morphe.ResourceType.ID,
                        "player_collapse_button",
                    ),
                ),
            ).hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    android.view.View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType),
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == collapseId) {
                            (param.result as? android.view.View)?.let { LayoutComponentsFilter.hideCollapseArrow(it) }
                        }
                    }
                },
            )
        }
    }

    runCatching {
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "V",
            parameters = listOf(),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.methodCall(
                    definingClass = "Lcom/google/android/libraries/youtube/common/ui/YouTubeTextView;",
                    name = "getCompoundDrawablesRelative",
                ),
            ),
        ).hookMethod {
            before { param ->
                if (LayoutComponentsFilter.hideTitleArrow()) {
                    param.result = null
                }
            }
        }
    }

    // Hide the floating New button in the Library tab.
    runCatching {
        val newBtnId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("floating_action_button")
        if (newBtnId != 0) {
            val extFabCls = runCatching {
                classLoader.loadClass("com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton")
            }.getOrNull()
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                name = "onCreateView",
                filters = listOf(
                    io.github.a092devs.nexfusion.morphe.resourceLiteral(
                        io.github.a092devs.nexfusion.morphe.ResourceType.ID,
                        "floating_action_button",
                    ),
                    io.github.a092devs.nexfusion.morphe.opcode(io.github.a092devs.nexfusion.morphe.Opcode.MOVE_RESULT_OBJECT, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(3)),
                    io.github.a092devs.nexfusion.morphe.checkCast(
                        "Lcom/google/android/material/floatingactionbutton/ExtendedFloatingActionButton;",
                        location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
                    ),
                ),
            ).hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    android.view.View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType),
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == newBtnId) {
                            val v = param.result as? android.view.View ?: return@after
                            if (extFabCls == null || extFabCls.isInstance(v)) {
                                LayoutComponentsFilter.hideNewButton(v)
                            }
                        }
                    }
                },
            )
        }
    }

    // Hide offline "No connection" bar and mealbar.
    runCatching {
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            definingClass = "Lcom/google/android/libraries/youtube/slimstatusbar/SlimStatusBar;",
            name = "onFinishInflate",
            returnType = "V",
            parameters = listOf(),
        ).hookMethod {
            before { param ->
                (param.thisObject as? android.view.View)?.let { LayoutComponentsFilter.hideNoConnectionBar(it) }
            }
        }
    }

    runCatching {
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "V",
            parameters = listOf(),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.resourceLiteral(
                    io.github.a092devs.nexfusion.morphe.ResourceType.STRING,
                    "offline_mealbar_title",
                ),
                io.github.a092devs.nexfusion.morphe.resourceLiteral(
                    io.github.a092devs.nexfusion.morphe.ResourceType.STRING,
                    "offline_mealbar_message",
                ),
            ),
        ).hookMethod {
            before { param ->
                if (LayoutComponentsFilter.hideOfflineMealbar()) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        val shelfItemsField = ::MusicShelfItemsField.field.apply { isAccessible = true }
        val searchHistoryField = ::MusicSearchHistoryField.field.apply { isAccessible = true }
        val suggestedSearchField = ::MusicSuggestedSearchField.field.apply { isAccessible = true }
        val protoListType = shelfItemsField.type
        val protoListMutableCopyMethod = ::ProtoListMutableCopyMethod.method.apply { isAccessible = true }
        val wrapperInit = ::SectionListWrapperInitMethod.constructor.apply { isAccessible = true }
        val sectionListItemType = wrapperInit.declaringClass.declaredMethods.firstOrNull {
            it.parameterCount == 1 && it.returnType.name == "j$.util.Optional"
        }?.parameterTypes?.firstOrNull()
        val shelfType = shelfItemsField.declaringClass
        val sectionListItemShelfField = sectionListItemType?.declaredFields?.firstOrNull {
            it.type == shelfType
        }?.apply { isAccessible = true }

        val activeRecyclerView = ThreadLocal<android.view.View?>()
        SearchSuggestionsRenderFingerprint.hookMethod {
            before { param ->
                val rv = param.thisObject?.javaClass?.declaredFields?.firstOrNull {
                    android.view.View::class.java.isAssignableFrom(it.type) && it.type.simpleName == "RecyclerView"
                }?.apply { isAccessible = true }?.get(param.thisObject) as? android.view.View
                activeRecyclerView.set(rv)
            }
            after { activeRecyclerView.remove() }
        }
        SearchSuggestionsRenderFingerprint.hookMethod(scopedHook(wrapperInit) {
            before { param ->
                val rv = activeRecyclerView.get() ?: return@before
                if (!LayoutComponentsFilter.hideYouMayAlsoLikeSection(rv)) return@before
                val sectionList = param.args.firstOrNull() ?: return@before
                if (sectionListItemShelfField == null) return@before
                sectionList.javaClass.declaredFields.filter {
                    !java.lang.reflect.Modifier.isStatic(it.modifiers) && it.type == protoListType
                }.forEach { field ->
                    field.isAccessible = true
                    @Suppress("UNCHECKED_CAST")
                    val sections = field.get(sectionList) as? MutableList<Any?> ?: return@forEach
                    val kept = ArrayList<Any?>(sections.size)
                    var changed = false
                    for (item in sections) {
                        val shelf = if (sectionListItemType.isInstance(item)) sectionListItemShelfField.get(item) else null
                        if (shelf != null) {
                            @Suppress("UNCHECKED_CAST")
                            val shelfItems = shelfItemsField.get(shelf) as? List<Any?>
                            val isSuggestedOnly = shelfItems?.any {
                                it != null && searchHistoryField.get(it) == null && suggestedSearchField.get(it) != null
                            } == true
                            if (isSuggestedOnly) {
                                changed = true
                                continue
                            }
                        }
                        kept.add(item)
                    }
                    if (changed) {
                        @Suppress("UNCHECKED_CAST")
                        val copy = protoListMutableCopyMethod.invoke(sections, kept.size) as MutableList<Any?>
                        copy.clear()
                        copy.addAll(kept)
                        field.set(sectionList, copy)
                    }
                }
            }
        })
    }
}

private object SearchSuggestionsRenderFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L"),
    strings = listOf(
        "renderSuggestions",
        "Search Suggestions Response has Section List but also more than one renderer.",
    ),
    filters = listOf(
        opcode(Opcode.NEW_INSTANCE),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            name = "<init>",
            parameters = listOf("L"),
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            returnType = "V",
            parameters = listOf("L"),
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Lcom/google/android/apps/youtube/music/ui/components/loading/LoadingFrameLayout;",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

private val SectionListWrapperInitMethod = findMethodDirect {
    SearchSuggestionsRenderFingerprint.instructionMatches[1].instruction.methodRef!!
}

private object MusicShelfItemsFingerprint : Fingerprint(
    returnType = "Ljava/util/List;",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT),
        literal(0x8000000L),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(6)),
        literal(0x4000000L),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(6)),
    ),
)

private val MusicShelfItemsField = findFieldDirect { MusicShelfItemsFingerprint.instructionMatches[0].instruction.fieldRef!! }
private val MusicSearchHistoryField = findFieldDirect { MusicShelfItemsFingerprint.instructionMatches[2].instruction.fieldRef!! }
private val MusicSuggestedSearchField = findFieldDirect { MusicShelfItemsFingerprint.instructionMatches[4].instruction.fieldRef!! }

private val ProtoListMutableCopyMethod = findMethodDirect {
    val protoListType = "L${MusicShelfItemsField(this).typeName.replace('.', '/')};"
    Fingerprint(
        definingClass = protoListType,
        returnType = protoListType,
        parameters = listOf("I"),
    )()
}
