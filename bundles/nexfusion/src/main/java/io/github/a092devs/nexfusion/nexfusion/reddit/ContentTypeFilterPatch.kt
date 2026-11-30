package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.ContentTypeFilterPatch.ContentType
import app.morphe.extension.reddit.settings.Settings
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object FeedElementProcessorFingerprint : Fingerprint(
    returnType = "Lkotlin/Pair;",
    parameters = listOf(
        "Lcom/reddit/feeds/data/FeedType;",
        "Ljava/util/List;",
        "Ljava/util/List;",
    ),
    filters = listOf(
        methodCall(
            smali = "Lkotlin/Pair;-><init>(Ljava/lang/Object;Ljava/lang/Object;)V",
        ),
    ),
)

private fun feedElementToStringFingerprint(name: String) = Fingerprint(
    name = "toString",
    parameters = emptyList(),
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string("$name(linkId="),
    ),
)

private object PostElementConstructorFingerprint : Fingerprint(
    classFingerprint = feedElementToStringFingerprint("PostElement"),
    name = "<init>",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/String;",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            location = MatchAfterImmediately(),
        ),
    ),
)

private object CrosspostElementConstructorFingerprint : Fingerprint(
    classFingerprint = feedElementToStringFingerprint("CrosspostElement"),
    name = "<init>",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/String;",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            location = MatchAfterImmediately(),
        ),
    ),
)

private val postChildrenField = findFieldDirect {
    PostElementConstructorFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val crosspostPostField = findFieldDirect {
    CrosspostElementConstructorFingerprint.instructionMatches[1].instruction.fieldRef!!
}

/**
 * Ported from MorpheApp/morphe-patches#5615 (GPL-3.0).
 * Filters Home and Popular feed posts by content type (videos, images, text, or links).
 */
val ContentTypeFilter = patch(
    name = "Content-type filter",
    description = "Adds an option to show only video, image, text or link posts in the Home and Popular feeds.",
    use = false,
) {
    val childrenField = runCatching { ::postChildrenField.field.apply { isAccessible = true } }.getOrNull()
    val crosspostField = runCatching { ::crosspostPostField.field.apply { isAccessible = true } }.getOrNull()
    val postClass = childrenField?.declaringClass
    val crosspostClass = crosspostField?.declaringClass

    if (postClass == null && crosspostClass == null) return@patch

    fun resolveElementClasses(names: List<String>): Set<Class<*>> =
        names.mapNotNull { name ->
            runCatching { feedElementToStringFingerprint(name).memberOrNull?.declaringClass }.getOrNull()
        }.toSet()

    val videoClasses = resolveElementClasses(listOf("VideoElement", "YouTubeElement"))
    val imageClasses = resolveElementClasses(listOf("PostSelfImageElement", "GalleryElement", "GalleryWithLinkFooterElement"))
    val linkClasses = resolveElementClasses(listOf("PostMediaWebsiteElement", "TitleWithLinkedPreviewElement", "TitleWithThumbnailElement"))
    val classicClasses = resolveElementClasses(listOf("ClassicPostElement"))

    fun addElements(element: Any?, out: MutableList<Any>) {
        if (element == null) return
        out.add(element)
        when {
            crosspostClass != null && crosspostClass.isInstance(element) -> {
                addElements(crosspostField?.get(element), out)
            }
            postClass != null && postClass.isInstance(element) -> {
                val children = childrenField?.get(element) as? List<*> ?: return
                for (child in children) {
                    addElements(child, out)
                }
            }
        }
    }

    fun isShown(post: Any, shownType: ContentType): Boolean {
        val elements = ArrayList<Any>()
        addElements(post, elements)

        var postType = ContentType.TEXT
        for (element in elements) {
            val cls = element.javaClass
            if (cls in classicClasses) return true
            if (postType == ContentType.TEXT) {
                when (cls) {
                    in videoClasses -> postType = ContentType.VIDEOS
                    in imageClasses -> postType = ContentType.IMAGES
                    in linkClasses -> postType = ContentType.LINKS
                }
            }
        }
        return postType == shownType
    }

    FeedElementProcessorFingerprint.hookMethod {
        before { param ->
            val shownType = Settings.CONTENT_TYPE_FILTER.get()
            if (shownType == ContentType.ALL) return@before

            val feedType = param.args.getOrNull(0) as? Enum<*> ?: return@before
            if (feedType.name != "HOME" && feedType.name != "POPULAR") return@before

            val elements = param.args.getOrNull(1) as? List<*> ?: return@before
            val filtered = ArrayList<Any?>(elements.size)
            var lastPostIndex = -1
            var lastPostFilteredIndex = -1
            var keptPost = false

            for (i in elements.indices) {
                val element = elements[i]
                if (element != null && ((postClass != null && postClass.isInstance(element)) ||
                        (crosspostClass != null && crosspostClass.isInstance(element)))) {
                    lastPostIndex = i
                    if (isShown(element, shownType)) {
                        keptPost = true
                        filtered.add(element)
                    } else {
                        lastPostFilteredIndex = filtered.size
                    }
                } else {
                    filtered.add(element)
                }
            }

            if (lastPostIndex >= 0 && !keptPost) {
                filtered.add(lastPostFilteredIndex, elements[lastPostIndex])
            }

            if (filtered.size != elements.size) {
                Logger.printDebug { "ContentTypeFilter: hiding ${elements.size - filtered.size} posts that are not $shownType" }
                param.args[1] = filtered
            }
        }
    }
}
