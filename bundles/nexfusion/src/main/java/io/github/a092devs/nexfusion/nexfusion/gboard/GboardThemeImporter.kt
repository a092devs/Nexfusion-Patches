// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Native Rboard / Gboard theme importer with NexFusion-themed dialogs.
 *
 * Supports `.zip`, `.pack`, `.themepack`, `.rboard`, and `.gbtheme` archives (validated by ZIP
 * magic bytes rather than extension alone), including:
 * - Direct root-level theme archives (`metadata.json`, `theme_package_metadata.json`,
 *   `metadata.binarypb`, or `style_sheet*.binarypb` / `.css`).
 * - Subfolder-rooted theme archives (automatically repackaged to root level before install).
 * - Multi-theme packs containing nested theme archives.
 */
object GboardThemeImporter {
    private const val MAX_ENTRY_BYTES = 24L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 64L * 1024L * 1024L
    private const val MAX_ENTRIES = 512
    private const val REQ_PICK_THEME = 0x4E46
    private val SUPPORTED_EXTENSIONS = setOf("zip", "pack", "themepack", "rboard", "gbtheme")
    private val resultHookInstalled = AtomicBoolean(false)
    @Volatile private var pendingKeyBorder = false
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun isSupportedArchiveName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in SUPPORTED_EXTENSIONS
    }

    private fun stripArchiveExtension(path: String): String {
        val base = path.substringAfterLast('/')
        val dot = base.lastIndexOf('.')
        return if (dot > 0) base.substring(0, dot) else base
    }

    private fun isZipMagic(file: File): Boolean {
        if (!file.isFile || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val b = ByteArray(4)
                if (input.read(b) < 4) return false
                b[0] == 'P'.code.toByte() &&
                    b[1] == 'K'.code.toByte() &&
                    ((b[2] == 3.toByte() && b[3] == 4.toByte()) ||
                        (b[2] == 5.toByte() && b[3] == 6.toByte()) ||
                        (b[2] == 7.toByte() && b[3] == 8.toByte()))
            }
        }.getOrDefault(false)
    }

    fun launchSystemThemeBrowser(activity: Activity, keyBorder: Boolean = false) {
        ensureResultHook()
        pendingKeyBorder = keyBorder
        runCatching {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    arrayOf(
                        "application/zip",
                        "application/x-zip-compressed",
                        "application/octet-stream",
                        "*/*",
                    ),
                )
            }
            activity.startActivityForResult(intent, REQ_PICK_THEME)
        }.onFailure { err ->
            Toast.makeText(activity, "Unable to open file picker: ${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun ensureResultHook() {
        if (!resultHookInstalled.compareAndSet(false, true)) return
        runCatching {
            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onActivityResult",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Intent::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val req = param.args[0] as? Int ?: return
                        if (req != REQ_PICK_THEME) return
                        val res = param.args[1] as? Int ?: return
                        val data = param.args[2] as? Intent
                        val activity = param.thisObject as? Activity ?: return
                        if (res == Activity.RESULT_OK && data?.data != null) {
                            importUri(activity, data.data!!, pendingKeyBorder)
                        }
                        param.result = null
                    }
                },
            )
        }
    }

    private fun importUri(activity: Activity, uri: Uri, keyBorder: Boolean) {
        Toast.makeText(activity, "Loading selected theme...", Toast.LENGTH_SHORT).show()
        executor.execute {
            var temp: File? = null
            runCatching {
                temp = File(activity.cacheDir, ".nf_picked_${UUID.randomUUID()}.pack")
                val input = activity.contentResolver.openInputStream(uri)
                    ?: throw IOException("Cannot read selected file")
                copyBounded(input, temp!!, MAX_TOTAL_BYTES)
                val keepTemp = handleArchiveFile(activity, temp!!, keyBorder, deletePackOnCancel = true)
                if (keepTemp) temp = null
            }.onFailure { err ->
                mainHandler.post {
                    Toast.makeText(activity, "Theme import failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }.also {
                runCatching { temp?.delete() }
            }
        }
    }

    fun showThemePicker(activity: Activity, keyBorder: Boolean = false) {
        val dirs = listOfNotNull(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NexFusion/Gboard/Themes"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NexFusion/Gboard"),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        ).distinct()

        val found = LinkedHashMap<String, File>()
        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            dir.listFiles { f -> f.isFile && isSupportedArchiveName(f.name) }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { f -> found.putIfAbsent(f.absolutePath, f) }
        }

        val files = found.values.toList()
        val items = ArrayList<Pair<String, String>>()
        items.add("Browse device for theme..." to "Supports .zip, .pack, .themepack, .rboard, .gbtheme")
        files.forEach { f ->
            val kb = (f.length() / 1024L).coerceAtLeast(1L)
            items.add(f.name to "$kb KB · ${f.parentFile?.name.orEmpty()}")
        }
        val subtitle = if (files.isEmpty()) {
            "No theme packs found in Download/ · Tap Browse to pick anywhere"
        } else {
            "${files.size} theme pack(s) found · Or browse device"
        }
        showThemedListDialog(
            activity = activity,
            title = "Import Theme [Beta]",
            subtitle = subtitle,
            items = items,
        ) { idx ->
            if (idx == 0) {
                launchSystemThemeBrowser(activity, keyBorder)
            } else {
                importFile(activity, files[idx - 1], keyBorder)
            }
        }
    }

    fun deactivateCustomTheme(context: Context): Boolean {
        return runCatching {
            val prefs = targetPrefs(context)
            val current = prefs.getString("additional_keyboard_theme", null)
            if (current != null && current.startsWith("files:")) {
                prefs.edit().remove("additional_keyboard_theme").commit()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun targetPrefs(context: Context) =
        context.createDeviceProtectedStorageContext()
            .getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)

    private fun importFile(activity: Activity, sourceFile: File, keyBorder: Boolean) {
        Toast.makeText(activity, "Inspecting ${sourceFile.name}...", Toast.LENGTH_SHORT).show()
        executor.execute {
            runCatching {
                handleArchiveFile(activity, sourceFile, keyBorder, deletePackOnCancel = false)
            }.onFailure { err ->
                mainHandler.post {
                    Toast.makeText(activity, "Theme import failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Inspects and installs or opens a chooser for a theme archive.
     * Returns `true` if the caller should NOT delete [sourceFile] yet (chooser dialog holds it).
     */
    private fun handleArchiveFile(
        activity: Activity,
        sourceFile: File,
        keyBorder: Boolean,
        deletePackOnCancel: Boolean,
    ): Boolean {
        if (!isZipMagic(sourceFile)) {
            throw IOException("Unsupported or corrupted theme file (not a valid ZIP-based theme archive)")
        }
        val info = inspectArchive(sourceFile)
        return when {
            info.isDirectTheme -> {
                val installed = installThemeArchive(activity, sourceFile, keyBorder)
                mainHandler.post {
                    Toast.makeText(
                        activity,
                        "Theme installed (${installed.name}) — restart Gboard to apply",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                false
            }
            info.subfolderThemePrefixes.size == 1 && info.innerThemeEntries.isEmpty() -> {
                val prefix = info.subfolderThemePrefixes.first()
                var repacked: File? = null
                try {
                    repacked = File(activity.cacheDir, ".nf_repack_${UUID.randomUUID()}.zip")
                    repackageSubfolderToRoot(sourceFile, prefix, repacked)
                    val installed = installThemeArchive(activity, repacked, keyBorder)
                    mainHandler.post {
                        Toast.makeText(
                            activity,
                            "Theme installed (${installed.name}) — restart Gboard to apply",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                } finally {
                    runCatching { repacked?.delete() }
                }
                false
            }
            info.innerThemeEntries.isNotEmpty() || info.subfolderThemePrefixes.isNotEmpty() -> {
                val choices = buildList {
                    info.innerThemeEntries.forEach { add(PackChoice.InnerArchive(it)) }
                    info.subfolderThemePrefixes.forEach { add(PackChoice.SubfolderTheme(it)) }
                }
                mainHandler.post {
                    showPackThemeChooser(activity, sourceFile, choices, keyBorder, deletePackOnCancel)
                }
                true
            }
            else -> {
                throw IOException("Archive does not contain Gboard theme metadata, stylesheets, or inner theme packs")
            }
        }
    }

    private sealed class PackChoice {
        data class InnerArchive(val entryPath: String) : PackChoice()
        data class SubfolderTheme(val prefix: String) : PackChoice()
    }

    private fun showPackThemeChooser(
        activity: Activity,
        packFile: File,
        choices: List<PackChoice>,
        keyBorder: Boolean,
        deletePackOnCancel: Boolean,
    ) {
        val items = choices.map { choice ->
            when (choice) {
                is PackChoice.InnerArchive ->
                    stripArchiveExtension(choice.entryPath).replace('_', ' ') to choice.entryPath
                is PackChoice.SubfolderTheme ->
                    choice.prefix.trimEnd('/').substringAfterLast('/').replace('_', ' ') to "Folder: ${choice.prefix}"
            }
        }
        showThemedListDialog(
            activity = activity,
            title = "Choose Theme from Pack",
            subtitle = "${choices.size} theme(s) inside ${packFile.name}",
            items = items,
            onCancel = { if (deletePackOnCancel) runCatching { packFile.delete() } },
        ) { idx ->
            val choice = choices[idx]
            val displayName = items[idx].first
            executor.execute {
                var temp: File? = null
                var repacked: File? = null
                runCatching {
                    val installSource = when (choice) {
                        is PackChoice.InnerArchive -> {
                            temp = File(activity.cacheDir, ".nf_theme_${UUID.randomUUID()}.zip")
                            ZipFile(packFile).use { zip ->
                                val entry = zip.getEntry(choice.entryPath)
                                    ?: throw IOException("Selected theme missing from pack")
                                copyBounded(zip.getInputStream(entry), temp!!, MAX_ENTRY_BYTES)
                            }
                            if (!isZipMagic(temp!!)) {
                                throw IOException("Inner theme entry is not a valid ZIP archive")
                            }
                            val innerInfo = inspectArchive(temp!!)
                            when {
                                innerInfo.isDirectTheme -> temp!!
                                innerInfo.subfolderThemePrefixes.isNotEmpty() -> {
                                    repacked = File(activity.cacheDir, ".nf_repack_${UUID.randomUUID()}.zip")
                                    repackageSubfolderToRoot(temp!!, innerInfo.subfolderThemePrefixes.first(), repacked!!)
                                    repacked!!
                                }
                                else -> throw IOException("Inner archive is missing Gboard theme metadata")
                            }
                        }
                        is PackChoice.SubfolderTheme -> {
                            repacked = File(activity.cacheDir, ".nf_repack_${UUID.randomUUID()}.zip")
                            repackageSubfolderToRoot(packFile, choice.prefix, repacked!!)
                            repacked!!
                        }
                    }
                    val installed = installThemeArchive(activity, installSource, keyBorder)
                    mainHandler.post {
                        Toast.makeText(
                            activity,
                            "Installed '$displayName' (${installed.name}) — restart Gboard to apply",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }.onFailure { err ->
                    mainHandler.post {
                        Toast.makeText(activity, "Pack extract failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                }.also {
                    runCatching { temp?.delete() }
                    runCatching { repacked?.delete() }
                    if (deletePackOnCancel) runCatching { packFile.delete() }
                }
            }
        }
    }

    // =========================================================================
    // NexFusion-themed Dialogs (matches GboardSettingsUi & GboardStudios)
    // =========================================================================
    private fun showThemedListDialog(
        activity: Activity,
        title: String,
        subtitle: String,
        items: List<Pair<String, String>>,
        onCancel: (() -> Unit)? = null,
        onPick: (Int) -> Unit,
    ) {
        val isDark = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val bg = if (isDark) Color.parseColor("#181A1F") else Color.parseColor("#FFFFFF")
        val cardBg = if (isDark) Color.parseColor("#23262E") else Color.parseColor("#F2F4F7")
        val titleColor = if (isDark) Color.WHITE else Color.parseColor("#111318")
        val subColor = if (isDark) Color.parseColor("#9DA4B0") else Color.parseColor("#5F6673")
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            background = GradientDrawable().apply {
                setColor(bg)
                cornerRadius = dp(24).toFloat()
            }
        }
        root.addView(TextView(activity).apply {
            text = title
            setTextColor(titleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(activity).apply {
            text = subtitle
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(2), 0, dp(12))
        })

        var picked = false
        val dialog = android.app.Dialog(activity).apply {
            requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
            setContentView(root)
            setOnDismissListener { if (!picked) onCancel?.invoke() }
        }
        val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        items.forEachIndexed { idx, (label, meta) ->
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener {
                    picked = true
                    dialog.dismiss()
                    onPick(idx)
                }
            }
            card.addView(TextView(activity).apply {
                text = label
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
            })
            card.addView(TextView(activity).apply {
                text = meta
                setTextColor(subColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            })
            list.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) })
        }
        val scroll = ScrollView(activity).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val btnBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        }
        btnBar.addView(TextView(activity).apply {
            text = "Cancel"
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { dialog.dismiss() }
        })
        root.addView(btnBar)
        val dm = activity.resources.displayMetrics
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.CENTER)
            setDimAmount(0.55f)
            clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
            attributes = attributes.apply {
                y = 0
                gravity = Gravity.CENTER
            }
        }
        dialog.show()
        dialog.window?.setLayout((dm.widthPixels * 0.92f).toInt(), (dm.heightPixels * 0.56f).toInt())
    }

    // =========================================================================
    // Theme Inspection, Subfolder Repackaging & Atomic Install
    // =========================================================================
    private data class ArchiveInfo(
        val isDirectTheme: Boolean,
        val innerThemeEntries: List<String>,
        val subfolderThemePrefixes: List<String>,
    )

    private fun inspectArchive(file: File): ArchiveInfo {
        var direct = false
        val inner = ArrayList<String>()
        val subfolderRoots = LinkedHashSet<String>()
        var count = 0
        ZipFile(file).use { zip ->
            val en = zip.entries()
            while (en.hasMoreElements()) {
                val e = en.nextElement()
                count++
                if (count > MAX_ENTRIES) throw IOException("Theme archive has too many entries")
                val rawName = e.name
                if (!isSafeEntryName(rawName)) throw IOException("Unsafe path in archive: $rawName")
                if (e.isDirectory) continue
                val norm = rawName.replace('\\', '/')
                val baseName = norm.substringAfterLast('/')
                if (isThemeMetadataFile(baseName)) {
                    val slash = norm.lastIndexOf('/')
                    if (slash < 0) {
                        direct = true
                    } else {
                        subfolderRoots.add(norm.substring(0, slash + 1))
                    }
                } else if (isSupportedArchiveName(baseName)) {
                    inner.add(rawName)
                }
            }
        }
        return ArchiveInfo(
            isDirectTheme = direct,
            innerThemeEntries = inner.sorted(),
            subfolderThemePrefixes = subfolderRoots.sorted(),
        )
    }

    private fun repackageSubfolderToRoot(packFile: File, prefix: String, destFile: File) {
        val normPrefix = prefix.replace('\\', '/').let { if (it.endsWith("/")) it else "$it/" }
        var total = 0L
        var wroteAny = false
        val buf = ByteArray(16 * 1024)
        ZipFile(packFile).use { zip ->
            ZipOutputStream(FileOutputStream(destFile)).use { out ->
                val en = zip.entries()
                while (en.hasMoreElements()) {
                    val e = en.nextElement()
                    if (e.isDirectory) continue
                    val norm = e.name.replace('\\', '/')
                    if (!norm.startsWith(normPrefix)) continue
                    val rel = norm.removePrefix(normPrefix)
                    if (rel.isBlank() || !isSafeEntryName(rel)) continue
                    out.putNextEntry(ZipEntry(rel))
                    zip.getInputStream(e).use { input ->
                        var entryBytes = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            entryBytes += n
                            total += n
                            if (entryBytes > MAX_ENTRY_BYTES || total > MAX_TOTAL_BYTES) {
                                throw IOException("Theme exceeds size limit")
                            }
                            out.write(buf, 0, n)
                        }
                    }
                    out.closeEntry()
                    wroteAny = true
                }
            }
        }
        if (!wroteAny) throw IOException("Selected theme folder is empty")
    }

    private fun installThemeArchive(context: Context, source: File, keyBorder: Boolean): File {
        val info = inspectArchive(source)
        if (!info.isDirectTheme) throw IOException("Archive is missing theme metadata or stylesheets")

        val filesDir = context.filesDir
        val staging = File(filesDir, ".nf_staging_${UUID.randomUUID()}.part")
        try {
            FileInputStream(source).use { copyBounded(it, staging, MAX_TOTAL_BYTES) }
            val existing = findDuplicate(filesDir, staging)
            val committed = if (existing != null) {
                staging.delete()
                existing
            } else {
                atomicCommit(filesDir, staging)
            }
            val ok = targetPrefs(context).edit()
                .putString("additional_keyboard_theme", "files:${committed.name}")
                .putBoolean("enable_key_border", keyBorder)
                .commit()
            if (!ok) throw IOException("Failed to save theme preference")
            return committed
        } catch (t: Throwable) {
            staging.delete()
            throw t
        }
    }

    private fun isSafeEntryName(name: String): Boolean {
        if (name.isBlank() || name.startsWith("/") || name.startsWith("\\")) return false
        return !name.split('/', '\\').any { it == ".." }
    }

    private fun isThemeMetadataFile(fileName: String): Boolean {
        val n = fileName.lowercase()
        return n == "metadata.json" ||
            n == "theme_package_metadata.json" ||
            n == "metadata.binarypb" ||
            (n.startsWith("style_sheet") && (n.endsWith(".binarypb") || n.endsWith(".css")))
    }

    private fun atomicCommit(filesDir: File, staging: File): File {
        val now = System.currentTimeMillis()
        for (attempt in 0 until 100) {
            val dest = File(filesDir, "user_theme_${now}_$attempt.zip")
            if (!dest.exists() && staging.renameTo(dest)) return dest
        }
        throw IOException("Unable to commit theme file")
    }

    private fun findDuplicate(filesDir: File, staging: File): File? {
        val hash = sha256(staging)
        val existing = filesDir.listFiles { _, name -> name.startsWith("user_theme_") } ?: return null
        for (cand in existing) {
            if (cand.isFile && cand.length() == staging.length() && MessageDigest.isEqual(hash, sha256(cand))) {
                return cand
            }
        }
        return null
    }

    private fun sha256(file: File): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest()
    }

    private fun copyBounded(input: java.io.InputStream, dest: File, limit: Long) {
        val buf = ByteArray(16 * 1024)
        var total = 0L
        input.use { src ->
            FileOutputStream(dest).use { out ->
                while (true) {
                    val n = src.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > limit) throw IOException("Theme archive exceeds size limit")
                    out.write(buf, 0, n)
                }
            }
        }
    }
}
