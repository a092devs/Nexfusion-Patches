package io.github.a092devs.nexfusion.revanced.googlephotos.misc.backup

import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.patch

val EnableDCIMFoldersBackupControl = patch(
    name = "DCIM folder backup control",
    description = "Disables automatic backup for the Camera and other DCIM folders so each folder can be controlled individually.",
    use = false,
) {
    isDCIMFolderBackupControlMethod.hookMethod(XC_MethodReplacement.returnConstant(false))
}
