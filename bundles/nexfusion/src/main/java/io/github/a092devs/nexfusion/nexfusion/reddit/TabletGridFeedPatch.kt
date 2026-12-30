package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.TabletGridFeedPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object FixedStaggeredGridCellsFingerprint : Fingerprint(
    name = "<init>",
    parameters = listOf("I"),
    filters = listOf(string("grid with no rows/columns")),
)

private object CalculateCrossAxisCellSizesFingerprint : Fingerprint(
    classFingerprint = FixedStaggeredGridCellsFingerprint,
    returnType = "[I",
    parameters = listOf("I", "I"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "this",
            type = "I",
        ),
    ),
)

private val GridColumnsCountField = findFieldDirect {
    CalculateCrossAxisCellSizesFingerprint.instructionMatches.first().instruction.fieldRef!!
}

val TabletGridFeed = patch(
    name = "Tablet grid feed",
    description = "Adds an option to show feeds as a grid with 2 or 3 columns on tablets.",
    use = false,
) {
    dependsOn(RedditSettings)

    runCatching {
        val countField = ::GridColumnsCountField.field.apply { isAccessible = true }
        CalculateCrossAxisCellSizesFingerprint.hookMethod {
            before { param ->
                val inst = param.thisObject ?: return@before
                val availableWidth = param.args.getOrNull(0) as? Int ?: return@before
                val origCount = countField.getInt(inst)
                val updated = TabletGridFeedPatch.getGridColumns(availableWidth, origCount)
                if (updated != origCount) {
                    countField.setInt(inst, updated)
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit TabletGridFeed: getGridColumns skipped" } }
}
