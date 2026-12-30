package io.github.a092devs.nexfusion.morphe.youtube.layout.feedcards

import app.morphe.extension.youtube.patches.FeedCardLayoutPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object ResourceMetadataConstructorFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/elements/interfaces/ResourceMetadata;",
    name = "<init>",
    returnType = "V",
)

private object EngagementPanelControllerFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf("L", "L", "Z", "Z"),
    filters = listOf(
        string("EngagementPanelController: cannot show EngagementPanel before EngagementPanelController.init() has been called."),
        methodCall(definingClass = "Lj$/util/Optional;", name = "orElse"),
        methodCall(definingClass = "Lj$/util/Optional;", name = "orElse"),
        opcode(Opcode.CHECK_CAST, location = MatchAfterWithin(4)),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
    ),
)

private val EngagementPanelControllerShownPanelIdMethod = findMethodDirect {
    Fingerprint(
        classFingerprint = EngagementPanelControllerFingerprint,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "Ljava/lang/String;",
        parameters = listOf(),
    )()
}

private val EngagementPanelControllerOfSurfaceMethod = findMethodDirect {
    val controllerType = "L${EngagementPanelControllerFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "L",
        parameters = listOf("L"),
        filters = listOf(
            methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "contains", parameters = listOf("Ljava/lang/Object;"), returnType = "Z"),
            opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
            opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
            fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterImmediately()),
            methodCall(opcode = Opcode.INVOKE_INTERFACE, location = MatchAfterImmediately()),
            checkCast(type = controllerType, location = MatchAfterWithin(2)),
        ),
    )()
}

private val FeedControllerProviderField = findFieldDirect {
    val controllerType = "L${EngagementPanelControllerFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "L",
        parameters = listOf("L"),
        filters = listOf(
            methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "contains", parameters = listOf("Ljava/lang/Object;"), returnType = "Z"),
            opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
            opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
            fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterImmediately()),
            methodCall(opcode = Opcode.INVOKE_INTERFACE, location = MatchAfterImmediately()),
            checkCast(type = controllerType, location = MatchAfterWithin(2)),
        ),
    ).instructionMatches[3].instruction.fieldRef!!
}

private val FeedControllerProviderGetMethod = findMethodDirect {
    val controllerType = "L${EngagementPanelControllerFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "L",
        parameters = listOf("L"),
        filters = listOf(
            methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "contains", parameters = listOf("Ljava/lang/Object;"), returnType = "Z"),
            opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
            opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
            fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterImmediately()),
            methodCall(opcode = Opcode.INVOKE_INTERFACE, location = MatchAfterImmediately()),
            checkCast(type = controllerType, location = MatchAfterWithin(2)),
        ),
    ).instructionMatches[4].instruction.methodRef!!
}

val FeedCardLayout = patch(
    name = "Feed card layout",
    description = "Adds an option to show or hide the card layout of feed videos, which YouTube sends as an A/B test.",
    use = false,
) {
    PreferenceScreen.FEED.addPreferences(
        ListPreference("morphe_feed_card_layout")
    )

    setExtensionIsPatchIncluded(FeedCardLayoutPatch::class.java)

    hookElement(FeedCardLayoutPatch::setFeedCardLayout)

    runCatching {
        ResourceMetadataConstructorFingerprint.hookMethod {
            before { param ->
                val id = param.args.firstOrNull() as? String ?: return@before
                FeedCardLayoutPatch.onResourceReceived(id)
            }
        }
    }.onFailure { PatcherLog.info(it) { "FeedCardLayout: ResourceMetadata skipped" } }

    runCatching {
        val getShownPanelId = ::EngagementPanelControllerShownPanelIdMethod.method.apply { isAccessible = true }
        val providerField = ::FeedControllerProviderField.field.apply { isAccessible = true }
        val getController = ::FeedControllerProviderGetMethod.method.apply { isAccessible = true }
        ::EngagementPanelControllerOfSurfaceMethod.hookMethod {
            before { param ->
                val surface = param.args.firstOrNull() as? Enum<*> ?: return@before
                if (FeedCardLayoutPatch.isPanelWithoutSurface(surface)) {
                    val provider = providerField.get(param.thisObject) ?: return@before
                    val controller = getController.invoke(provider) ?: return@before
                    val panelId = getShownPanelId.invoke(controller) as? String
                    if (FeedCardLayoutPatch.isCommentsPanel(panelId)) {
                        param.result = controller
                    }
                }
            }
            after { param ->
                val controller = param.result ?: return@after
                FeedCardLayoutPatch.setFeedPanelController(controller)
            }
        }
    }.onFailure { PatcherLog.info(it) { "FeedCardLayout: EngagementPanelControllerOfSurface skipped" } }

    runCatching {
        val getShownPanelId = ::EngagementPanelControllerShownPanelIdMethod.method.apply { isAccessible = true }
        val closeMethod = ::WatchPanelControllerCloseMethod.method.apply { isAccessible = true }
        WatchPanelCloseFingerprint.hookMethod {
            before { param ->
                val feedController = FeedCardLayoutPatch.getFeedPanelController() ?: return@before
                val panelId = getShownPanelId.invoke(feedController) as? String
                if (FeedCardLayoutPatch.isCommentsPanel(panelId)) {
                    closeMethod.invoke(feedController, false)
                    param.result = true
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "FeedCardLayout: WatchPanelClose skipped" } }
}

private object WatchPanelCloseFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = listOf("L", "Z"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT),
        opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "Z", location = MatchAfterImmediately()),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf("Z"), returnType = "V"),
    ),
)

private val WatchPanelControllerCloseMethod = findMethodDirect {
    val controllerType = "L${EngagementPanelControllerFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
        returnType = "Z",
        parameters = listOf("L", "Z"),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, type = controllerType),
            opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
            methodCall(opcode = Opcode.INVOKE_VIRTUAL, definingClass = controllerType, parameters = listOf(), returnType = "Z", location = MatchAfterImmediately()),
            methodCall(opcode = Opcode.INVOKE_VIRTUAL, definingClass = controllerType, parameters = listOf("Z"), returnType = "V"),
        ),
    ).instructionMatches.last().instruction.methodRef!!
}
