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
import java.util.zip.ZipFile

/**
 * Native Rboard / Gboard theme ZIP importer with NexFusion-themed dialogs.
 * Supports both direct theme ZIPs (containing root `metadata.json` / `theme_package_metadata.json`
 * / `metadata.binarypb`) and multi-theme pack ZIPs (inner `.zip` theme archives).
 */
object GboardThemeZipImporter {
    private const val MAX_ENTRY_BYTES = 24L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 64L * 1024L * 1024L
    private const val MAX_ENTRIES = 512
    private const val REQ_PICK_THEME_ZIP = 0x4E46
    private val resultHookInstalled = AtomicBoolean(false)
    @Volatile private var pendingKeyBorder = false
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun launchSystemZipBrowser(activity: Activity, keyBorder: Boolean = false) {
        ensureResultHook()
        pendingKeyBorder = keyBorder
        runCatching {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
                )
            }
            activity.startActivityForResult(intent, REQ_PICK_THEME_ZIP)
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
                        if (req != REQ_PICK_THEME_ZIP) return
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
        Toast.makeText(activity, "Loading selected theme ZIP...", Toast.LENGTH_SHORT).show()
        executor.execute {
            var temp: File? = null
            runCatching {
                temp = File(activity.cacheDir, ".nf_picked_${UUID.randomUUID()}.zip")
                val input = activity.contentResolver.openInputStream(uri)
                    ?: throw IOException("Cannot read selected file")
                copyBounded(input, temp!!, MAX_TOTAL_BYTES)
                val info = inspectArchive(temp!!)
                if (info.isDirectTheme) {
                    val installed = installThemeArchive(activity, temp!!, keyBorder)
                    mainHandler.post {
                        Toast.makeText(
                            activity,
                            "Theme installed (${installed.name}) — restart Gboard to apply",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                } else if (info.innerThemeEntries.isNotEmpty()) {
                    val pack = temp!!
                    temp = null
                    mainHandler.post {
                        showInnerThemeChooser(activity, pack, info.innerThemeEntries, keyBorder)
                    }
                } else {
                    throw IOException("Selected ZIP does not contain Gboard theme metadata or inner theme ZIPs")
                }
            }.onFailure { err ->
                mainHandler.post {
                    Toast.makeText(activity, "Theme import failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }.also {
                runCatching { temp?.delete() }
            }
        }
    }

    fun showZipPicker(activity: Activity, keyBorder: Boolean = false) {
        val dirs = listOfNotNull(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NexFusion/Gboard/Themes"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NexFusion/Gboard"),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        ).distinct()

        val found = LinkedHashMap<String, File>()
        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            dir.listFiles { f -> f.isFile && f.name.endsWith(".zip", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { f -> found.putIfAbsent(f.absolutePath, f) }
        }

        val files = found.values.toList()
        val items = ArrayList<Pair<String, String>>()
        items.add("Browse device for .zip..." to "Open Android file picker to select any theme ZIP")
        files.forEach { f ->
            val kb = (f.length() / 1024L).coerceAtLeast(1L)
            items.add(f.name to "$kb KB · ${f.parentFile?.name.orEmpty()}")
        }
        val subtitle = if (files.isEmpty()) {
            "No ZIPs found in Download/ · Tap Browse to pick anywhere"
        } else {
            "${files.size} archive(s) found · Or browse device"
        }
        showThemedListDialog(
            activity = activity,
            title = "Import Theme ZIP [Beta]",
            subtitle = subtitle,
            items = items,
        ) { idx ->
            if (idx == 0) {
                launchSystemZipBrowser(activity, keyBorder)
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
                val info = inspectArchive(sourceFile)
                if (info.isDirectTheme) {
                    val installed = installThemeArchive(activity, sourceFile, keyBorder)
                    mainHandler.post {
                        Toast.makeText(
                            activity,
                            "Theme installed (${installed.name}) — restart Gboard to apply",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                } else if (info.innerThemeEntries.isNotEmpty()) {
                    mainHandler.post {
                        showInnerThemeChooser(activity, sourceFile, info.innerThemeEntries, keyBorder)
                    }
                } else {
                    throw IOException("No Gboard theme metadata or inner theme ZIPs found in ${sourceFile.name}")
                }
            }.onFailure { err ->
                mainHandler.post {
                    Toast.makeText(activity, "Theme import failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showInnerThemeChooser(
        activity: Activity,
        packFile: File,
        entries: List<String>,
        keyBorder: Boolean,
    ) {
        val items = entries.map { path ->
            val label = path.substringAfterLast('/').removeSuffix(".zip").replace('_', ' ')
            label to path
        }
        showThemedListDialog(
            activity = activity,
            title = "Choose Theme from Pack",
            subtitle = "${entries.size} theme(s) inside ${packFile.name}",
            items = items,
        ) { idx ->
            val chosenEntry = entries[idx]
            val displayName = items[idx].first
            executor.execute {
                var temp: File? = null
                runCatching {
                    temp = File(activity.cacheDir, ".nf_theme_${UUID.randomUUID()}.zip")
                    ZipFile(packFile).use { zip ->
                        val entry = zip.getEntry(chosenEntry)
                            ?: throw IOException("Selected theme missing from pack")
                        copyBounded(zip.getInputStream(entry), temp!!, MAX_ENTRY_BYTES)
                    }
                    val installed = installThemeArchive(activity, temp!!, keyBorder)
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
                }
            }
        }
    }

    // =========================================================================
    // NexFusion-themed Dialogs (matches GboardSettingsUi & GboardStudios)
    // =========================================================================
    private fun showThemedMessageDialog(
        activity: Activity,
        title: String,
        subtitle: String,
        body: String,
    ) {
        val isDark = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val bg = if (isDark) Color.parseColor("#181A1F") else Color.parseColor("#FFFFFF")
        val cardBg = if (isDark) Color.parseColor("#23262E") else Color.parseColor("#F2F4F7")
        val titleColor = if (isDark) Color.WHITE else Color.parseColor("#111318")
        val subColor = if (isDark) Color.parseColor("#9DA4B0") else Color.parseColor("#5F6673")
        val accent = Color.parseColor("#4C8DFF")
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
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
        root.addView(TextView(activity).apply {
            text = body
            setTextColor(titleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(cardBg)
                cornerRadius = dp(14).toFloat()
            }
        })

        val dialog = AlertDialog.Builder(activity).setView(root).create()
        val btnBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(14), 0, 0)
        }
        btnBar.addView(TextView(activity).apply {
            text = "OK"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(22), dp(10), dp(22), dp(10))
            background = GradientDrawable().apply {
                setColor(accent)
                cornerRadius = dp(18).toFloat()
            }
            setOnClickListener { dialog.dismiss() }
        })
        root.addView(btnBar)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.CENTER)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        val dm = activity.resources.displayMetrics
        dialog.show()
        dialog.window?.setLayout((dm.widthPixels * 0.90f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun showThemedListDialog(
        activity: Activity,
        title: String,
        subtitle: String,
        items: List<Pair<String, String>>,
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

        val dialog = android.app.Dialog(activity).apply {
            requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
            setContentView(root)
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
    // ZIP Inspection & Atomic Install
    // =========================================================================
    private data class ArchiveInfo(val isDirectTheme: Boolean, val innerThemeEntries: List<String>)

    private fun inspectArchive(file: File): ArchiveInfo {
        var direct = false
        val inner = ArrayList<String>()
        var count = 0
        ZipFile(file).use { zip ->
            val en = zip.entries()
            while (en.hasMoreElements()) {
                val e = en.nextElement()
                count++
                if (count > MAX_ENTRIES) throw IOException("ZIP has too many entries")
                val name = e.name
                if (!isSafeEntryName(name)) throw IOException("Unsafe path in ZIP: $name")
                if (e.isDirectory) continue
                if (isRootMetadata(name)) {
                    direct = true
                } else if (name.endsWith(".zip", ignoreCase = true)) {
                    inner.add(name)
                }
            }
        }
        return ArchiveInfo(direct, inner.sorted())
    }

    private fun installThemeArchive(context: Context, source: File, keyBorder: Boolean): File {
        val info = inspectArchive(source)
        if (!info.isDirectTheme) throw IOException("Archive is missing theme metadata.json")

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

    private fun isRootMetadata(name: String): Boolean {
        val n = name.replace('\\', '/')
        if ('/' in n) return false
        return n.equals("metadata.json", ignoreCase = true) ||
            n.equals("theme_package_metadata.json", ignoreCase = true) ||
            n.equals("metadata.binarypb", ignoreCase = true)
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
                    if (total > limit) throw IOException("Theme ZIP exceeds size limit")
                    out.write(buf, 0, n)
                }
            }
        }
    }
}
