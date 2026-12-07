package io.github.a092devs.nexfusion.morphe.youtube.misc.spoof.dimensions

import app.morphe.extension.youtube.patches.spoof.SpoofDeviceDimensionsPatch
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object DeviceDimensionsModelToStringFingerprint : Fingerprint(
    returnType = "L",
    filters = listOf(
        string("minh."),
        string(";maxh."),
    ),
)

private object DeviceDimensionsModelConstructorFingerprint : Fingerprint(
    classFingerprint = DeviceDimensionsModelToStringFingerprint,
    name = "<init>",
    returnType = "V",
    parameters = listOf("I", "I", "I", "I"),
)

val SpoofDeviceDimensions = patch(
    name = "Spoof device dimensions",
    description = "Adds an option to spoof the device dimensions which can unlock higher video qualities.",
    use = false,
) {
    PreferenceScreen.MISC.addPreferences(
        SwitchPreference("morphe_spoof_device_dimensions", summary = true),
    )

    runCatching {
        DeviceDimensionsModelConstructorFingerprint.hookMethod {
            before { param ->
                val minH = param.args.getOrNull(0) as? Int ?: return@before
                val maxH = param.args.getOrNull(1) as? Int ?: return@before
                val minW = param.args.getOrNull(2) as? Int ?: return@before
                val maxW = param.args.getOrNull(3) as? Int ?: return@before
                param.args[0] = SpoofDeviceDimensionsPatch.getMinHeightOrWidth(minH)
                param.args[1] = SpoofDeviceDimensionsPatch.getMaxHeightOrWidth(maxH)
                param.args[2] = SpoofDeviceDimensionsPatch.getMinHeightOrWidth(minW)
                param.args[3] = SpoofDeviceDimensionsPatch.getMaxHeightOrWidth(maxW)
            }
        }
    }
}
