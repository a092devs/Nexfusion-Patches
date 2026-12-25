package io.github.a092devs.nexfusion.morphe.music.layout.comments

import app.morphe.extension.shared.patches.CommentTranslatePatch
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.patch

val CommentTranslate = patch(
    name = "Translate comments",
    description = "Adds an option to automatically translate comments.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        textComponentPatch,
    )

    PreferenceScreen.PLAYER.addPreferences(
        noTitleUnsortedPreferenceCategory(
            SwitchPreference("morphe_comment_translate", summary = true),
            ListPreference("morphe_comment_translate_style"),
            ListPreference(
                "morphe_translate_language",
                titleKey = "morphe_translation_language_title",
                entriesKey = "morphe_post_translate_language_entries",
                entryValuesKey = "morphe_post_translate_language_entry_values",
            ),
        )
    )

    hookSpannableStringOverride { ctx, text ->
        CommentTranslatePatch.onLithoTextLoaded(ctx, text)
    }
}
