import com.google.protobuf.gradle.proto
import groovy.xml.MarkupBuilder
import groovy.xml.XmlSlurper
import groovy.xml.slurpersupport.NodeChild
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import java.util.Properties

plugins {
    id("nexfusion.bundle")
    alias(libs.plugins.protobuf)
}

android {
    namespace = "io.github.a092devs.nexfusion.patches"

    lint {
        abortOnError = false
    }

    testOptions {
        unitTests.all {
            it.maxHeapSize = "4g"
        }
    }

    defaultConfig {
        applicationId = "io.github.a092devs.nexfusion"
        versionCode = 225
        val patchVersion = Properties().apply {
            rootProject.file("morphe-patches/gradle.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
        }["version"]
        versionName = "5.1.88"
        buildConfigField("String", "PATCH_VERSION", "\"$patchVersion\"")
        resourceConfigurations += listOf(
            "en",
            "zh-rCN", "zh-rTW",
            "es-rES", "pt-rBR", "pt-rPT",
            "hi-rIN", "ar-rSA", "bn-rBD",
            "ru-rRU", "ja-rJP", "ko-rKR",
            "fr-rFR", "de-rDE", "in-rID",
            "tr-rTR", "vi-rVN", "it-rIT",
            "pl-rPL", "uk-rUA", "th-rTH",
            "fa-rIR", "nl-rNL", "ms-rMY",
            "fil-rPH",
            "ur-rIN", "ta-rIN", "te-rIN",
            "mr-rIN", "gu-rIN", "kn-rIN",
            "ml-rIN", "pa-rIN", "ro-rRO",
            "cs-rCZ", "hu-rHU", "el-rGR",
            "sv-rSE", "iw-rIL", "az-rAZ",
        )
    }

    val signingPropsFile = rootProject.file("signing.properties")
    val signingProps = Properties()
    val hasReleaseSigning = if (signingPropsFile.exists()) {
        signingPropsFile.inputStream().use { signingProps.load(it) }
        val ksPath = signingProps.getProperty("KEYSTORE_FILE", "")
        ksPath.isNotBlank() && file(ksPath).exists()
    } else {
        false
    }
    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = file(signingProps.getProperty("KEYSTORE_FILE"))
                storePassword = signingProps.getProperty("KEYSTORE_PASSWORD")
                keyAlias = signingProps.getProperty("KEYSTORE_ALIAS")
                keyPassword = signingProps.getProperty("KEYSTORE_ALIAS_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName(if (hasReleaseSigning) "release" else "debug")
        }
    }
    packaging {
        resources {
            excludes += listOf(
                "META-INF/**",
                "kotlin/**",
                "**.bin",
                "**/*.proto",
                "**/*.textproto",
            )
        }
    }
    sourceSets {
        named("main") {
            val srcDirs = arrayOf(
                "../../morphe-patches/extensions/shared/library/src/main/java",
                "../../morphe-patches/extensions/assistant/library/src/main/java",
                "../../morphe-patches/extensions/shared-youtube/library/src/main/java",
                "../../morphe-patches/extensions/youtube/src/main/java",
                "../../morphe-patches/extensions/music/src/main/java",
                "../../morphe-patches/extensions/reddit/src/main/java",
                "../../morphe-patches-library/extension-library/src/main/java",
            )
            java.directories += srcDirs
            kotlin.directories += srcDirs

            proto {
                srcDirs(
                    "../../morphe-patches/extensions/youtube/src/main/proto",
                    "../../morphe-patches/extensions/shared-youtube/library/src/main/proto",
                )
            }
        }
    }
}

nexfusionBundle {
    entry = "io.github.a092devs.nexfusion.nexfusion.NexFusionPatches"
    author = "a092devs"
    descriptionResource = "bundle_description"
    resourcePackageId = 0x4e
    compatibilitySeries = "3.6"
    minManagerVersion = ""
}

// Exclude Morphe-specific files that depend on protobuf/innertube/javascriptengine
// which are not available in the Xposed module build context.
tasks.withType<JavaCompile>().configureEach {
    exclude(
        "**/HideRelatedVideosPatch.java",
        "**/PrioritizeVideoQualityPatch.java",
        "**/OAuth2Preference.java",
        "**/SpoofVideoStreamsSignInPreference.java",
        "**/SpoofSignaturePatch.java",
    )
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}

dependencies {
    compileOnly(libs.nexfusion.patcher)
    compileOnly(project(":stub"))
    compileOnly("androidx.core:core:1.15.0")
    compileOnly("androidx.concurrent:concurrent-futures:1.2.0")
    compileOnly("com.google.mlkit:genai-prompt:1.0.0-beta5") {
        exclude(group = "androidx.appcompat")
        exclude(group = "org.jetbrains.kotlin")
        exclude(group = "org.jetbrains.kotlinx")
    }
    compileOnly("com.google.mlkit:genai-speech-recognition:1.0.0-beta1") {
        exclude(group = "androidx.appcompat")
        exclude(group = "org.jetbrains.kotlin")
        exclude(group = "org.jetbrains.kotlinx")
    }
    compileOnly("com.google.android.gms:play-services-mlkit-text-recognition:19.0.2") {
        exclude(group = "androidx.appcompat")
        exclude(group = "org.jetbrains.kotlin")
        exclude(group = "org.jetbrains.kotlinx")
    }
    compileOnly("com.google.ai.edge.litertlm:litertlm-android:0.19.1") {
        exclude(group = "org.jetbrains.kotlin")
        exclude(group = "org.jetbrains.kotlinx")
    }
    implementation(libs.annotation)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.javascriptengine)
    implementation(libs.protobuf.javalite)
    implementation(libs.collections4)
    implementation(libs.lang3)
    implementation(libs.hiddenapi)
    implementation("io.github.fastfilter.fastfilter_java:fastfilter:1.0.5")
}

protobuf {
    protoc {
        artifact = libs.protobuf.protoc.get().toString()
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("java") {
                    option("lite")
                }
            }
        }
    }
}

abstract class GenerateStringsTask @Inject constructor() : DefaultTask() {
    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    private fun writeNode(builder: MarkupBuilder, node: Any?) {
        if (node !is NodeChild) return
        val attributes = node.attributes()
        builder.withGroovyBuilder {
            if (node.children().any()) {
                node.name()(attributes) {
                    node.children().forEach {
                        writeNode(builder, it)
                    }
                }
            } else {
                node.name()(attributes, node.text())
            }
        }
    }

    private fun mergeResources(inputFiles: List<File>, output: File) {
        output.parentFile.mkdirs()
        output.writer().use { writer ->
            val builder = MarkupBuilder(writer)
            builder.doubleQuotes = true
            builder.withGroovyBuilder {
                val keys = mutableSetOf<String>()
                "resources" {
                    for (inputFile in inputFiles) {
                        if (!inputFile.exists()) continue
                        val inputXml = XmlSlurper().parse(inputFile)
                        inputXml.children().forEach {
                            if (it !is NodeChild) return@forEach
                            val key = it.attributes()["name"] as? String ?: return@forEach
                            if (keys.contains(key)) return@forEach
                            writeNode(builder, it)
                            keys.add(key)
                        }
                    }
                }
            }
        }
    }

    private val subDirs = listOf("shared", "shared-youtube", "youtube", "music", "reddit", "sponsorblock")

    @TaskAction
    fun action() {
        if (!inputDirectory.isPresent) return
        val inputDir = inputDirectory.get().asFile
        if (!inputDir.exists()) return
        val outputDir = outputDirectory.get().asFile

        runCatching {
            inputDir.listFiles()?.filter { it.isDirectory }?.forEach { variant ->
                val genResDir = File(outputDir, variant.name).apply { mkdirs() }

                val stringFiles = subDirs.map { File(variant, "$it/strings.xml") }
                mergeResources(stringFiles, File(genResDir, "strings.xml"))

                val arrayFiles = subDirs.map { File(variant, "$it/arrays.xml") }
                if (arrayFiles.any { it.exists() }) {
                    mergeResources(arrayFiles, File(genResDir, "arrays.xml"))
                }
            }
        }.onFailure {
            System.err.println(it)
            throw it
        }
    }
}

abstract class CopyResourcesTask @Inject constructor() : DefaultTask() {
    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun action() {
        if (!inputDirectory.isPresent) return
        val baseDir = inputDirectory.get().asFile
        if (!baseDir.exists()) return
        val outputDir = outputDirectory.get().asFile
        outputDir.deleteRecursively()

        val excludes = setOf(
            "morphe_settings_with_toolbar.xml",
            "morphe_sb_skip_sponsor_button.xml",
            "morphe_ic_video_delay.xml",
        )
        val validPrefixes = listOf("drawable", "layout", "xml", "menu", "raw")

        baseDir.walkTopDown().forEach { dir ->
            if (dir.isDirectory) {
                val rel = dir.relativeTo(baseDir).path.replace('\\', '/')
                val parts = rel.split('/')
                if (parts.size >= 2 && parts[0] != "addresources" && !parts.contains("host")) {
                    val leaf = parts.last()
                    if (validPrefixes.any { leaf.startsWith(it) }) {
                        val targetDir = File(outputDir, leaf)
                        dir.listFiles()?.filter { it.isFile }?.forEach { file ->
                            if (!excludes.contains(file.name)) {
                                val targetName = if (leaf == "raw") {
                                    val base = file.nameWithoutExtension.replace('-', '_').replace('.', '_')
                                    if (file.extension.isNotEmpty()) "$base.${file.extension}" else base
                                } else {
                                    file.name
                                }
                                val targetFile = File(targetDir, targetName)
                                if (leaf.startsWith("drawable") && file.extension == "xml") {
                                    targetFile.parentFile?.mkdirs()
                                    targetFile.writeText(
                                        file.readText().replace("\"?colorControlNormal\"", "\"?android:colorControlNormal\"")
                                    )
                                } else {
                                    file.copyTo(targetFile, overwrite = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

androidComponents {
    onVariants { variant ->
        val variantName = variant.name.uppercaseFirstChar()
        val strFile = project.file("../../morphe-patches/patches/src/main/resources/addresources")
        val strTask = project.tasks.register<GenerateStringsTask>("generateStrings$variantName") {
            if (strFile.exists()) {
                inputDirectory.set(strFile)
            }
        }
        variant.sources.res?.addGeneratedSourceDirectory(
            strTask, GenerateStringsTask::outputDirectory
        )

        val resFile = project.file("../../morphe-patches/patches/src/main/resources")
        val resTask = project.tasks.register<CopyResourcesTask>("copyResources$variantName") {
            if (resFile.exists()) {
                inputDirectory.set(resFile)
            }
        }
        variant.sources.res?.addGeneratedSourceDirectory(
            resTask, CopyResourcesTask::outputDirectory
        )
    }
}

// Fingerprint tests run against the APKs in `binaries/`, named `<package name>…apk`.
android.sourceSets.named("test") {
    java.directories += "../testing/java"
    kotlin.directories += "../testing/java"
}
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    systemProperty("java.library.path", file("../testing/jniLibs").path)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}

dependencies {
    testImplementation(libs.nexfusion.patcher)
    testImplementation(kotlin("test-junit5"))
    testImplementation("org.jetbrains.kotlin:kotlin-reflect:1.9.20")
    testImplementation(libs.junit.jupiter.params)
    testImplementation(libs.jadx.core)
    testImplementation(libs.slf4j.simple)
}
