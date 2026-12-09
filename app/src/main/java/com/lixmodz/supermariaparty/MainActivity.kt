package com.lixmodz.supermarioparty

import android.app.Activity
import android.app.ActivityManager
import android.content.ClipData
import android.content.Intent
import android.content.pm.ConfigurationInfo
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.OpenableColumns
import android.util.DisplayMetrics
import android.view.ViewGroup
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream
import dev.peanuts.importer.Native as NupImporter

class MainActivity : Activity() {
    private external fun nativeStatus(): String
    private external fun nativeArchitecture(): String
    private external fun nativeVulkanProbe(): String
    private external fun nativeRenderFrame(surface: android.view.Surface): String
    private external fun nativeRuntimeStatus(): String
    private external fun nativeRuntimeLaunch(contentUri: String, surface: android.view.Surface): String
    private external fun nativeRuntimeStop()
    // NUBECITA Native host bridge: used only with a validated pack and ARM64 host.
    private external fun nativeHostStart(hostLibraryPath: String, preparedPackDirectory: String, surface: android.view.Surface?): String
    private external fun nativeHostSetWindow(surface: android.view.Surface?): String
    private external fun nativeHostLifecycle(event: Int): String
    private var runtimeSurface: android.view.Surface? = null

    private lateinit var selectedNspView: TextView
    private lateinit var reportView: TextView
    private lateinit var renderStatusView: TextView
    private lateinit var nspAnalysisView: TextView
    private lateinit var driverStatusView: TextView
    private lateinit var playButton: Button
    private lateinit var gameRuntimeStatusView: TextView

    companion object {
        private const val REQUEST_OPEN_NSP = 4101
        private const val REQUEST_OPEN_DRIVER_ZIP = 4102
        private const val REQUEST_OPEN_DRIVER_SO = 4103
        private const val REQUEST_OPEN_PROD_KEYS = 4104
        private const val PREFS_NAME = "game_selection"
        private const val KEY_NSP_URI = "selected_nsp_uri"
        private const val KEY_NSP_NAME = "selected_nsp_name"
        private const val KEY_NSP_STAGED_PATH = "selected_nsp_staged_path"
        private const val KEY_PROD_KEYS_PATH = "prod_keys_private_path"
        private const val DRIVER_PREFS = "driver_imports"
        private const val MAX_DRIVER_BYTES = 128L * 1024L * 1024L
        private const val MAX_ZIP_BYTES = 256L * 1024L * 1024L

        init {
            System.loadLibrary("smp_native")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 40)
        }

        content.addView(TextView(this).apply {
            text = "Mario Party Superstars — Android"
            textSize = 24f
        })

        content.addView(TextView(this).apply {
            textSize = 15f
            text = "NUBECITA Native • Stage 14 — host gate and preparation integration status"
            setPadding(0, 8, 0, 20)
        })

        content.addView(TextView(this).apply {
            textSize = 14f
            text = "Target: Mario Party Superstars (Nintendo Switch)\nTitle ID: 01006FE013472000\nEngine: NintendoWare Bezel Engine 1.55 • Graphics: NVN\nJUGAR accepts only a validated Android pack and the matching ARM64 host."
            setPadding(0, 0, 0, 18)
        })

        content.addView(Button(this).apply {
            text = "Select game NSP / XCI"
            setOnClickListener { openNspPicker() }
        })

        selectedNspView = TextView(this).apply {
            textSize = 14f
            setPadding(0, 12, 0, 16)
            text = savedNspDescription()
        }
        content.addView(selectedNspView)

        content.addView(ImageView(this).apply {
            setImageResource(R.drawable.game_cover)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Original placeholder artwork for Mario Party Superstars launcher"
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (180 * resources.displayMetrics.density).toInt()
        ))
        content.addView(TextView(this).apply {
            text = "GAME LAUNCHER"
            textSize = 18f
            setPadding(0, 12, 0, 4)
        })
        playButton = Button(this).apply {
            text = "JUGAR"
            isEnabled = hasSelectedNsp()
            setOnClickListener { requestGameLaunch() }
        }
        content.addView(playButton)
        gameRuntimeStatusView = TextView(this).apply {
            textSize = 13f
            setPadding(0, 6, 0, 16)
            text = if (hasSelectedNsp()) nativeRuntimeStatus() else "Select an NSP or XCI to enable JUGAR"
            setTextIsSelectable(true)
        }
        content.addView(gameRuntimeStatusView)

        content.addView(Button(this).apply {
            text = "Analyze NSP / XCI container"
            setOnClickListener { analyzeSelectedNsp() }
        })

        content.addView(Button(this).apply {
            text = "Copy game to private storage"
            setOnClickListener { stageSelectedGameDocument() }
        })

        content.addView(Button(this).apply {
            text = "Verify staged game copy"
            setOnClickListener { verifyStagedGameCopy() }
        })

        content.addView(Button(this).apply {
            text = "Import my own prod.keys"
            setOnClickListener { openProdKeysPicker() }
        })
        content.addView(Button(this).apply {
            text = "Build NUBECITA .nup package"
            setOnClickListener { buildNupPackage() }
        })
        nspAnalysisView = TextView(this).apply {
            textSize = 13f
            text = "Game container has not been analyzed."
            setPadding(0, 8, 0, 16)
            setTextIsSelectable(true)
        }
        content.addView(nspAnalysisView)

        content.addView(TextView(this).apply {
            text = "Graphics drivers"
            textSize = 18f
            setPadding(0, 8, 0, 6)
        })
        content.addView(Button(this).apply {
            text = "Import driver ZIP"
            setOnClickListener { openDriverPicker(true) }
        })
        content.addView(Button(this).apply {
            text = "Import ARM64 .so driver"
            setOnClickListener { openDriverPicker(false) }
        })
        driverStatusView = TextView(this).apply {
            textSize = 13f
            setPadding(0, 8, 0, 16)
            text = savedDriverDescription()
            setTextIsSelectable(true)
        }
        content.addView(driverStatusView)

        content.addView(TextView(this).apply {
            textSize = 13f
            text = "Driver files are validated and staged in private storage only. They are not loaded or activated. The upstream pack-preparation engine and the title-specific ARM64 host are not bundled in this APK yet."
            setPadding(0, 0, 0, 20)
        })

        content.addView(TextView(this).apply {
            text = "Vulkan render test"
            textSize = 18f
            setPadding(0, 8, 0, 4)
        })
        renderStatusView = TextView(this).apply {
            text = "Waiting for render surface…"
            textSize = 13f
            setPadding(0, 4, 0, 8)
        }
        content.addView(renderStatusView)
        val renderSurface = SurfaceView(this)
        renderSurface.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                runtimeSurface = holder.surface
                nativeHostSetWindow(holder.surface)
                renderStatusView.text = "Creating Vulkan swapchain and drawing test frame…"
                renderStatusView.text = nativeRenderFrame(holder.surface)
            }
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                renderStatusView.text = renderStatusView.text.toString() +
                    "\nSurface dimensions: ${width} × ${height}px"
            }
            override fun surfaceDestroyed(holder: SurfaceHolder) {
                nativeHostSetWindow(null)
                runtimeSurface = null
                renderStatusView.text = "Render surface released."
            }
        })
        content.addView(renderSurface, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            360
        ))

        reportView = TextView(this).apply {
            textSize = 14f
            text = buildReport()
            setTextIsSelectable(true)
        }
        content.addView(reportView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        content.addView(Button(this).apply {
            text = "Refresh device diagnostics"
            setOnClickListener { refreshReport() }
        })

        content.addView(Button(this).apply {
            text = "Copy diagnostics"
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Device diagnostics", reportView.text))
                android.widget.Toast.makeText(this@MainActivity, "Diagnostics copied", android.widget.Toast.LENGTH_SHORT).show()
            }
        })

        content.addView(TextView(this).apply {
            textSize = 13f
            text = "Experimental compatibility frontend. This APK is not yet a playable game build; native host and on-device pack preparation remain integration blockers."
            setPadding(0, 24, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun hasSelectedNsp(): Boolean {
        return !getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getString(KEY_NSP_URI, null).isNullOrBlank()
    }

    override fun onStart() {
        super.onStart()
        nativeHostLifecycle(2)
    }

    override fun onResume() {
        super.onResume()
        nativeHostLifecycle(3)
    }

    override fun onPause() {
        nativeHostLifecycle(0)
        super.onPause()
    }

    override fun onStop() {
        nativeHostLifecycle(1)
        super.onStop()
    }

    override fun onDestroy() {
        nativeHostSetWindow(null)
        nativeRuntimeStop()
        runtimeSurface = null
        super.onDestroy()
    }

    private fun requestGameLaunch() {
        if (!hasSelectedNsp()) {
            playButton.isEnabled = false
            gameRuntimeStatusView.text = "Select an NSP or XCI first."
            return
        }
        val surface = runtimeSurface
        if (surface == null || !surface.isValid) {
            gameRuntimeStatusView.text = "In-app render surface is not ready."
            return
        }

        // JUGAR now targets the real ARM64 host only. A raw NSP/XCI or .nup is
        // never passed as if it were the host's prepared Android pack.
        val preparedDir = File(filesDir, "prepared/01006FE013472000")
        val hostLibrary = File(applicationInfo.nativeLibraryDir, "libnxhost_01006FE013472000.so")
        val validation = validatePreparedPack(preparedDir)
        if (validation != null) {
            gameRuntimeStatusView.text = validation
            return
        }
        if (!hostLibrary.isFile) {
            gameRuntimeStatusView.text =
                "Prepared pack found, but the ARM64 host library is not packaged in this APK yet."
            return
        }

        playButton.isEnabled = false
        gameRuntimeStatusView.text = "Starting NUBECITA Native host…"
        Thread {
            val result = try {
                nativeHostStart(hostLibrary.absolutePath, preparedDir.absolutePath, surface)
            } catch (e: Throwable) {
                "Native host start failed safely: ${e.message ?: e.javaClass.simpleName}"
            }
            runOnUiThread {
                gameRuntimeStatusView.text = result
                playButton.isEnabled = hasSelectedNsp()
            }
        }.start()
    }

    /**
     * Checks the on-device pack contract used by Nube-native's Pack reader.
     * This validates structure only; it does not rewrite code or build shaders.
     */
    private fun validatePreparedPack(dir: File): String? {
        return try {
            val root = dir.canonicalFile
            val expectedRoot = File(filesDir, "prepared/01006FE013472000").canonicalFile
            require(root == expectedRoot && root.isDirectory) {
                "No prepared native pack exists yet. Importing an NSP/XCI into .nup is not the same as preparing it for execution."
            }
            val manifest = File(root, "pack.tsv")
            require(manifest.isFile) { "Prepared pack is missing pack.tsv." }
            val rows = mutableMapOf<String, String>()
            manifest.readLines(Charsets.UTF_8).forEach { line ->
                val split = line.split('\t', limit = 2)
                if (split.size == 2) rows.putIfAbsent(split[0], split[1])
            }
            require(rows["format"] == "1" && rows["target"] == "android") {
                "Pack format or target is not supported by this Android host."
            }
            require(rows["title_id"]?.equals("01006FE013472000", ignoreCase = true) == true) {
                "Prepared pack belongs to a different game."
            }
            val modules = rows["modules"]?.trim()?.split(Regex("\\s+"))?.filter { it.isNotBlank() }
                ?: emptyList()
            val expectedModules = listOf("main", "subsdk0", "subsdk1", "sdk")
            require(modules == expectedModules) {
                "Prepared pack module order does not match the Mario Party Superstars Android profile."
            }

            // The host pack must carry the exact profile used to rewrite its modules.
            val profile = File(root, "game.tsv")
            require(profile.isFile) { "Prepared pack is missing its game.tsv profile." }
            val profileRows = mutableMapOf<String, String>()
            profile.readLines(Charsets.UTF_8).forEach { line ->
                if (line.isBlank() || line.startsWith("#")) return@forEach
                val split = line.split('\t', limit = 2)
                if (split.size == 2) profileRows.putIfAbsent(split[0], split[1])
            }
            require(profileRows["title_id"]?.equals("01006FE013472000", ignoreCase = true) == true) {
                "Prepared pack profile title ID does not match."
            }
            require(profileRows["modules"]?.trim()?.split(Regex("\\s+")) == expectedModules) {
                "Prepared pack profile module order does not match this game."
            }

            for (module in modules) {
                val patched = File(root, "$module.patched.bin").canonicalFile
                val key = File(root, "$module.android.key").canonicalFile
                require(patched.parentFile == root && patched.isFile) {
                    "Prepared pack is incomplete or contains an unsafe module path: $module.patched.bin."
                }
                require(key.parentFile == root && key.isFile) {
                    "Prepared pack rewrite is incomplete or contains an unsafe key path: $module.android.key."
                }
            }
            null
        } catch (e: Throwable) {
            "NUBECITA Native is not ready: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    // Copies the SAF document into app-private storage for a later native import step.
    private fun stageSelectedGameDocument() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val uriText = prefs.getString(KEY_NSP_URI, null)
        val name = prefs.getString(KEY_NSP_NAME, null) ?: "selected-game.nsp"
        if (uriText.isNullOrBlank() || !uriText.startsWith("content://")) {
            gameRuntimeStatusView.text = "Select an NSP or XCI document first."
            return
        }
        val uri = Uri.parse(uriText)
        gameRuntimeStatusView.text = "Copying game document into private storage…"
        playButton.isEnabled = false
        Thread {
            var temporary: File? = null
            var stagedTarget: File? = null
            val status = try {
                val importDir = File(filesDir, "imports")
                if (!importDir.exists() && !importDir.mkdirs()) throw IllegalStateException("Could not create private import storage.")
                val expectedSize = queryFileSize(uri) ?: -1L
                val available = android.os.StatFs(importDir.absolutePath).availableBytes
                if (expectedSize > 0L && available < expectedSize + 64L * 1024L * 1024L)
                    throw IllegalStateException("Not enough free storage for a safe copy.")
                val extension = if (name.lowercase().endsWith(".xci")) ".xci" else ".nsp"
                val target = File(importDir, "game_${System.currentTimeMillis()}$extension")
                stagedTarget = target
                temporary = File(importDir, target.name + ".partial")
                val digest = MessageDigest.getInstance("SHA-256")
                var copied = 0L
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(temporary!!).use { output ->
                        val buffer = ByteArray(1024 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            digest.update(buffer, 0, count)
                            copied += count
                        }
                        output.fd.sync()
                    }
                } ?: throw IllegalStateException("Android could not open the selected document.")
                if (copied == 0L || (expectedSize > 0L && copied != expectedSize))
                    throw IllegalStateException("Copied size does not match the selected document.")
                if (!temporary!!.renameTo(target)) throw IllegalStateException("Could not finalize the private game copy.")
                val sha256 = digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
                val manifest = org.json.JSONObject().apply {
                    put("schema", "nubecita.staged-game.v1")
                    put("file", target.name)
                    put("size_bytes", copied)
                    put("sha256", sha256)
                    put("source_name", name)
                    put("container", extension.removePrefix("."))
                    put("target_title_id", "01006FE013472000")
                    put("state", "copied_pending_import")
                }
                val manifestTemp = File(importDir, target.name + ".json.partial")
                val manifestFile = File(importDir, target.name + ".json")
                FileOutputStream(manifestTemp).use { stream ->
                    stream.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                    stream.fd.sync()
                }
                if (!manifestTemp.renameTo(manifestFile)) throw IllegalStateException("Could not finalize the import manifest.")
                prefs.edit().putString(KEY_NSP_STAGED_PATH, target.absolutePath).apply()
                "Private copy verified: ${target.name} (${copied / (1024 * 1024)} MiB)\nSHA-256: $sha256\nManifest saved. Native import/preparation is still required."
            } catch (e: Exception) {
                temporary?.delete()
                stagedTarget?.delete()
                stagedTarget?.let {
                    File(it.parentFile, it.name + ".json").delete()
                    File(it.parentFile, it.name + ".json.partial").delete()
                }
                "Private copy failed: ${e.message ?: e.javaClass.simpleName}"
            }
            runOnUiThread {
                gameRuntimeStatusView.text = status
                playButton.isEnabled = hasSelectedNsp()
            }
        }.start()
    }

    // Rechecks the staged file against its manifest before any native importer can consume it.
    private fun verifyStagedGameCopy() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val stagedPath = prefs.getString(KEY_NSP_STAGED_PATH, null)
        if (stagedPath.isNullOrBlank()) {
            gameRuntimeStatusView.text = "No staged game copy is registered."
            return
        }
        gameRuntimeStatusView.text = "Verifying staged game file and SHA-256…"
        Thread {
            val status = try {
                val importDir = File(filesDir, "imports").canonicalFile
                val gameFile = File(stagedPath).canonicalFile
                require(gameFile.parentFile == importDir && gameFile.isFile) {
                    "Staged file is missing or outside private import storage."
                }
                val manifestFile = File(importDir, gameFile.name + ".json")
                require(manifestFile.isFile) { "Staged import manifest is missing." }
                val manifest = org.json.JSONObject(manifestFile.readText(Charsets.UTF_8))
                require(manifest.optString("schema") == "nubecita.staged-game.v1") { "Unsupported manifest schema." }
                require(manifest.optString("file") == gameFile.name) { "Manifest filename does not match." }
                require(manifest.optString("target_title_id") == "01006FE013472000") { "Manifest title ID does not match this project." }
                require(manifest.optString("state") == "copied_pending_import") { "Unexpected staged-file state." }
                val expectedSize = manifest.getLong("size_bytes")
                require(expectedSize > 0L && gameFile.length() == expectedSize) { "Staged file size changed." }
                val digest = MessageDigest.getInstance("SHA-256")
                FileInputStream(gameFile).use { input ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        digest.update(buffer, 0, count)
                    }
                }
                val actualHash = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                require(actualHash.equals(manifest.getString("sha256"), ignoreCase = true)) { "SHA-256 mismatch: staged file changed or is damaged." }
                "Staged file verified\nSize: $expectedSize bytes\nSHA-256: $actualHash\nState: copied; native import is still pending."
            } catch (e: Exception) {
                "Staged-file verification failed: ${e.message ?: e.javaClass.simpleName}"
            }
            runOnUiThread { gameRuntimeStatusView.text = status }
        }.start()
    }

    private fun openProdKeysPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQUEST_OPEN_PROD_KEYS)
    }

    // Stores only the user's own key file in app-private storage; it is never bundled in the APK.
    private fun importProdKeysDocument(uri: Uri) {
        gameRuntimeStatusView.text = "Copying user-provided prod.keys into private storage…"
        Thread {
            val status = try {
                val name = queryDisplayName(uri) ?: "prod.keys"
                require(name.equals("prod.keys", ignoreCase = true)) { "Choose the file named prod.keys." }
                val dir = File(filesDir, "keys")
                if (!dir.exists() && !dir.mkdirs()) throw IllegalStateException("Could not create private key storage.")
                val temp = File(dir, "prod.keys.partial")
                val target = File(dir, "prod.keys")
                var count = 0L
                try {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(temp).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                count += n
                                require(count <= 8L * 1024L * 1024L) { "prod.keys exceeds the 8 MB safety limit." }
                                output.write(buffer, 0, n)
                            }
                            output.fd.sync()
                        }
                    } ?: throw IllegalStateException("Android could not open prod.keys.")
                    require(count > 0L) { "prod.keys is empty." }
                    if (target.exists() && !target.delete()) throw IllegalStateException("Could not replace the previous private key file.")
                    if (!temp.renameTo(target)) throw IllegalStateException("Could not finalize the private key copy.")
                } catch (e: Exception) {
                    temp.delete()
                    throw e
                }
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                    .putString(KEY_PROD_KEYS_PATH, target.absolutePath).apply()
                "User key file copied privately ($count bytes). It is not included in the APK."
            } catch (e: Exception) {
                "Key import failed: ${e.message ?: e.javaClass.simpleName}"
            }
            runOnUiThread { gameRuntimeStatusView.text = status }
        }.start()
    }

    private fun buildNupPackage() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val stagedPath = prefs.getString(KEY_NSP_STAGED_PATH, null)
        val keysPath = prefs.getString(KEY_PROD_KEYS_PATH, null)
        if (stagedPath.isNullOrBlank() || keysPath.isNullOrBlank()) {
            gameRuntimeStatusView.text = "First copy the game privately and import your own prod.keys."
            return
        }
        playButton.isEnabled = false
        gameRuntimeStatusView.text = "Validating staged game and user keys…"
        Thread {
            val status = try {
                val importDir = File(filesDir, "imports").canonicalFile
                val game = File(stagedPath).canonicalFile
                require(game.parentFile == importDir && game.isFile) { "Staged game file is missing or outside private storage." }
                val manifestFile = File(importDir, game.name + ".json")
                require(manifestFile.isFile) { "Staged game manifest is missing." }
                val manifest = org.json.JSONObject(manifestFile.readText(Charsets.UTF_8))
                require(manifest.optString("schema") == "nubecita.staged-game.v1" &&
                    manifest.optString("file") == game.name &&
                    manifest.optString("target_title_id") == "01006FE013472000" &&
                    manifest.optString("state") == "copied_pending_import") { "Staged game manifest is invalid." }
                val expectedSize = manifest.getLong("size_bytes")
                require(game.length() == expectedSize && expectedSize > 0L) { "Staged game size changed." }
                val digest = MessageDigest.getInstance("SHA-256")
                FileInputStream(game).use { input ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        digest.update(buffer, 0, n)
                    }
                }
                val actualHash = digest.digest().joinToString("") { b -> "%02x".format(b.toInt() and 0xff) }
                require(actualHash.equals(manifest.getString("sha256"), true)) { "Staged game SHA-256 does not match." }
                val keyFile = File(keysPath).canonicalFile
                require(keyFile.parentFile == File(filesDir, "keys").canonicalFile && keyFile.isFile && keyFile.length() in 1..(8L * 1024L * 1024L)) {
                    "Private prod.keys file is missing or invalid."
                }
                val keyResult = NupImporter.keys(keyFile.absolutePath)
                require(keyResult == 0) { NupImporter.lastError().ifBlank { "The importer rejected prod.keys (code $keyResult)." } }
                val probeText = NupImporter.probe(game.absolutePath)
                val probe = org.json.JSONArray(probeText ?: "[]")
                var matchingTitle = false
                for (i in 0 until probe.length()) {
                    val item = probe.getJSONObject(i)
                    if (item.optString("app_id").equals("01006FE013472000", true) ||
                        item.optString("title_id").equals("01006FE013472000", true)) matchingTitle = true
                }
                require(matchingTitle) { "The selected container does not expose the target title ID 01006FE013472000 with these keys." }
                val packageDir = File(filesDir, "packages")
                if (!packageDir.exists() && !packageDir.mkdirs()) throw IllegalStateException("Could not create private package storage.")
                val output = File(packageDir, "01006FE013472000_${System.currentTimeMillis()}.nup")
                runOnUiThread { gameRuntimeStatusView.text = "Preparing .nup package…"; }
                NupImporter.cancel(false)
                val code = NupImporter.writeNup(
                    output.absolutePath,
                    arrayOf(game.absolutePath),
                    "01006FE013472000",
                    -1L,
                    emptyArray(),
                    NupImporter.Progress { step, done, total ->
                        runOnUiThread {
                            val progress = if (total > 0L) " ${(done * 100L / total).coerceIn(0L, 100L)}%" else ""
                            gameRuntimeStatusView.text = "NUBECITA import: $step$progress"
                        }
                    }
                )
                require(code == 0 && output.isFile && output.length() > 0L) {
                    output.delete()
                    NupImporter.lastError().ifBlank { "Native importer failed with code $code." }
                }
                val verifyCode = NupImporter.verifyNup(output.absolutePath)
                require(verifyCode == 0) {
                    output.delete()
                    NupImporter.lastError().ifBlank { "NUP integrity verification failed with code $verifyCode." }
                }
                "NUBECITA package created and verified: ${output.name} (${output.length() / (1024 * 1024)} MiB). It is an import package, not yet a playable prepared pack."
            } catch (e: Throwable) {
                "NUBECITA import failed safely: ${e.message ?: e.javaClass.simpleName}"
            }
            runOnUiThread {
                gameRuntimeStatusView.text = status
                playButton.isEnabled = hasSelectedNsp()
            }
        }.start()
    }

    private fun openDriverPicker(zip: Boolean) {
        val request = if (zip) REQUEST_OPEN_DRIVER_ZIP else REQUEST_OPEN_DRIVER_SO
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (zip) "application/zip" else "application/octet-stream"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, request)
    }

    private fun openNspPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQUEST_OPEN_NSP)
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return

        if (requestCode == REQUEST_OPEN_PROD_KEYS) {
            val keyUri = data?.data ?: return
            importProdKeysDocument(keyUri)
            return
        }
        if (requestCode == REQUEST_OPEN_DRIVER_ZIP || requestCode == REQUEST_OPEN_DRIVER_SO) {
            val driverUri = data?.data ?: return
            importDriverDocument(driverUri, requestCode == REQUEST_OPEN_DRIVER_ZIP)
            return
        }
        if (requestCode != REQUEST_OPEN_NSP) return

        val uri = data?.data ?: return
        val name = queryDisplayName(uri) ?: uri.lastPathSegment ?: "selected-game.nsp"
        if (!name.lowercase().endsWith(".nsp") && !name.lowercase().endsWith(".xci")) {
            android.widget.Toast.makeText(this, "Select a file with .nsp or .xci extension.", android.widget.Toast.LENGTH_LONG).show()
            return
        }

        val size = queryFileSize(uri)
        if (size == 0L) {
            android.widget.Toast.makeText(this, "The selected file is empty or unavailable.", android.widget.Toast.LENGTH_LONG).show()
            return
        }

        try {
            val grantedFlags = data?.flags?.and(Intent.FLAG_GRANT_READ_URI_PERMISSION) ?: 0
            contentResolver.takePersistableUriPermission(uri, if (grantedFlags != 0) grantedFlags else Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Some document providers grant only a temporary read permission.
        }

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
            .putString(KEY_NSP_URI, uri.toString())
            .putString(KEY_NSP_NAME, name)
            .apply()

        selectedNspView.text = formatNspDescription(name, size)
        playButton.isEnabled = true
        gameRuntimeStatusView.text = "Game container selected • Runtime not installed"
        refreshReport()
        android.widget.Toast.makeText(this, "Game document selected.", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun importDriverDocument(uri: Uri, zip: Boolean) {
        driverStatusView.text = "Validating selected driver…"
        Thread {
            val result = try {
                val driverDir = File(filesDir, "drivers/imported")
                if (!driverDir.exists() && !driverDir.mkdirs()) {
                    throw IllegalStateException("Could not create private driver storage.")
                }
                val imported = ArrayList<String>()
                if (zip) {
                    var expandedTotal = 0L
                    var entryCount = 0
                    contentResolver.openInputStream(uri)?.use { input ->
                        ZipInputStream(input).use { zipInput ->
                            while (true) {
                                val entry = zipInput.nextEntry ?: break
                                entryCount++
                                require(entryCount <= 128) { "ZIP contains too many entries." }
                                if (!entry.isDirectory && entry.name.lowercase().endsWith(".so")) {
                                    val baseName = entry.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._+-]"), "_")
                                    val safeName = if (baseName.endsWith(".so") && baseName.length > 3) baseName else "driver_" + entryCount + ".so"
                                    val output = File(driverDir, "zip_" + System.currentTimeMillis() + "_" + entryCount + "_" + safeName)
                                    var written = 0L
                                    try {
                                        FileOutputStream(output).use { stream ->
                                            val buffer = ByteArray(64 * 1024)
                                            while (true) {
                                                val count = zipInput.read(buffer)
                                                if (count < 0) break
                                                written += count
                                                expandedTotal += count
                                                require(written <= MAX_DRIVER_BYTES && expandedTotal <= MAX_ZIP_BYTES) {
                                                    "ZIP expanded size exceeds the safety limit."
                                                }
                                                stream.write(buffer, 0, count)
                                            }
                                        }
                                        if (isArm64Elf(output)) imported.add(output.name) else output.delete()
                                    } catch (e: Exception) {
                                        output.delete()
                                        throw e
                                    }
                                }
                                zipInput.closeEntry()
                            }
                        }
                    } ?: throw IllegalArgumentException("Android could not open the ZIP.")
                    require(imported.isNotEmpty()) { "ZIP contains no valid ARM64 ELF .so driver." }
                } else {
                    val output = File(driverDir, "single_" + System.currentTimeMillis() + "_driver.so")
                    try {
                        contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(output).use { stream ->
                                val buffer = ByteArray(64 * 1024)
                                var total = 0L
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    require(total <= MAX_DRIVER_BYTES) { "Driver exceeds the 128 MB import limit." }
                                    stream.write(buffer, 0, count)
                                }
                            }
                        } ?: throw IllegalArgumentException("Android could not open the selected .so.")
                        require(isArm64Elf(output)) { "The file is not a valid 64-bit little-endian ARM64 ELF library." }
                        imported.add(output.name)
                    } catch (e: Exception) {
                        output.delete()
                        throw e
                    }
                }
                val prefs = getSharedPreferences(DRIVER_PREFS, MODE_PRIVATE)
                val names = prefs.getStringSet("imported_names", emptySet())?.toMutableSet() ?: mutableSetOf()
                names.addAll(imported)
                prefs.edit().putStringSet("imported_names", names).apply()
                "Imported " + imported.size + " ARM64 driver file(s):\n" +
                    imported.joinToString("\n") + "\nStored in app-private storage. Not loaded or activated."
            } catch (e: Exception) {
                "Driver import failed: " + (e.message ?: e.javaClass.simpleName)
            }
            runOnUiThread { driverStatusView.text = result }
        }.start()
    }

    private fun isArm64Elf(file: File): Boolean {
        if (!file.isFile || file.length() < 20L) return false
        val header = ByteArray(20)
        FileInputStream(file).use { input ->
            if (input.read(header) != header.size) return false
        }
        val elfMagic = header[0] == 0x7f.toByte() &&
            header[1] == 'E'.code.toByte() &&
            header[2] == 'L'.code.toByte() &&
            header[3] == 'F'.code.toByte()
        val is64Bit = header[4] == 2.toByte()
        val isLittleEndian = header[5] == 1.toByte()
        val machine = (header[18].toInt() and 0xff) or ((header[19].toInt() and 0xff) shl 8)
        return elfMagic && is64Bit && isLittleEndian && machine == 183
    }

    private fun savedDriverDescription(): String {
        val names = getSharedPreferences(DRIVER_PREFS, MODE_PRIVATE)
            .getStringSet("imported_names", emptySet()) ?: emptySet()
        return if (names.isEmpty()) {
            "No drivers imported. ZIP and ARM64 .so files can be staged here."
        } else {
            "Imported driver files (" + names.size + "):\n" +
                names.sorted().joinToString("\n") + "\nStatus: staged only; not active."
        }
    }

    private fun readAt(channel: java.nio.channels.FileChannel, offset: Long, length: Int): ByteArray {
        require(offset >= 0 && length >= 0 && offset <= channel.size() && length.toLong() <= channel.size() - offset) {
            "Requested package data is outside the file."
        }
        val buffer = ByteBuffer.allocate(length)
        channel.position(offset)
        while (buffer.hasRemaining()) {
            if (channel.read(buffer) < 0) throw IllegalArgumentException("Unexpected end of NSP file.")
        }
        return buffer.array()
    }

    private fun analyzeSelectedNsp() {
        val uriText = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(KEY_NSP_URI, null)
        if (uriText.isNullOrBlank()) {
            nspAnalysisView.text = "Select an NSP or XCI first."
            return
        }
        nspAnalysisView.text = "Validating game container…"
        Thread {
            val result = try {
                val uri = Uri.parse(uriText)
                val pfd = contentResolver.openFileDescriptor(uri, "r")
                    ?: throw IllegalArgumentException("Android could not open the selected document.")
                pfd.use { descriptor ->
                    FileInputStream(descriptor.fileDescriptor).channel.use { channel ->
                        val fileSize = channel.size()
                        val selectedName = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                            .getString(KEY_NSP_NAME, "")?.lowercase().orEmpty()
                        if (selectedName.endsWith(".xci")) {
                            require(fileSize >= 0x104L) { "File is too small to contain an XCI header." }
                            val xciMagic = String(readAt(channel, 0x100L, 4), Charsets.US_ASCII)
                            require(xciMagic == "HEAD") { "XCI header signature HEAD was not found at offset 0x100." }
                            "XCI container header: VALID\nFile size: " + String.format("%.2f GB", fileSize / 1_000_000_000.0) + "\nMetadata check only: partitions are not decrypted, prepared, or launched."
                        } else {
                        require(fileSize >= 16L) { "File is too small to contain a PFS0 header." }
                        val header = ByteBuffer.wrap(readAt(channel, 0L, 16)).order(ByteOrder.LITTLE_ENDIAN)
                        val magic = ByteArray(4)
                        header.get(magic)
                        require(String(magic, Charsets.US_ASCII) == "PFS0") {
                            "The selected file does not start with a standard PFS0 package header."
                        }
                        val count = header.int.toLong() and 0xffffffffL
                        val stringSize = header.int.toLong() and 0xffffffffL
                        header.int // reserved
                        require(count in 1..100000L) { "Unreasonable PFS0 entry count: $count" }
                        require(stringSize in 1..(64L * 1024L * 1024L)) { "Invalid PFS0 string table size." }
                        val entriesBytes = count * 0x18L
                        val dataStart = 16L + entriesBytes + stringSize
                        require(dataStart >= 16L && dataStart <= fileSize) { "PFS0 tables extend beyond the selected file." }
                        val table = ByteBuffer.wrap(readAt(channel, 16L, entriesBytes.toInt())).order(ByteOrder.LITTLE_ENDIAN)
                        val names = readAt(channel, 16L + entriesBytes, stringSize.toInt())
                        val lines = ArrayList<String>()
                        for (i in 0 until count.toInt()) {
                            val relativeOffset = table.long
                            val entrySize = table.long
                            val nameOffset = table.int.toLong() and 0xffffffffL
                            table.int // reserved
                            require(relativeOffset >= 0L && entrySize >= 0L &&
                                relativeOffset <= fileSize - dataStart &&
                                entrySize <= fileSize - dataStart - relativeOffset) {
                                "PFS0 entry $i points outside the package."
                            }
                            require(nameOffset < names.size.toLong()) { "PFS0 entry $i has an invalid filename offset." }
                            var end = nameOffset.toInt()
                            while (end < names.size && names[end].toInt() != 0) end++
                            require(end < names.size) { "PFS0 entry $i has an unterminated filename." }
                            val name = String(names, nameOffset.toInt(), end - nameOffset.toInt(), Charsets.UTF_8)
                            if (i < 40) {
                                lines.add("$name  •  ${"%.2f".format(entrySize / 1_000_000.0)} MB")
                            }
                        }
                        buildString {
                            appendLine("PFS0 package table: VALID")
                            appendLine("Entries: $count")
                            appendLine("Package size: ${"%.2f".format(fileSize / 1_000_000_000.0)} GB")
                            appendLine("Showing up to 40 filenames:")
                            lines.forEach { appendLine(it) }
                            if (count > 40) append("…and ${count - 40} more entries.")
                            appendLine()
                            append("Metadata only: no NCA decryption, game loading, or execution is performed.")
                        }
                        }
                    }
                }
            } catch (e: Exception) {
                "Container analysis failed: ${e.message ?: e.javaClass.simpleName}"
            }
            runOnUiThread { nspAnalysisView.text = result }
        }.start()
    }

    private fun queryDisplayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        } catch (_: Exception) {
            null
        } finally {
            cursor?.close()
        }
    }

    private fun queryFileSize(uri: Uri): Long? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
            } else null
        } catch (_: Exception) {
            null
        } finally {
            cursor?.close()
        }
    }

    private fun savedNspDescription(): String {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val uriText = prefs.getString(KEY_NSP_URI, null)
        val name = prefs.getString(KEY_NSP_NAME, null)
        if (uriText.isNullOrBlank() || name.isNullOrBlank()) {
            return "No game container selected."
        }
        return try {
            val uri = Uri.parse(uriText)
            formatNspDescription(name, queryFileSize(uri))
        } catch (_: Exception) {
            "Saved game selection is unavailable. Select it again."
        }
    }

    private fun formatNspDescription(name: String, size: Long?): String {
        val sizeText = size?.let { String.format("%.2f GB", it / 1_000_000_000.0) } ?: "size unavailable"
        return "Selected game: $name\nFile size: $sizeText\nAccess: Android document permission saved when supported."
    }

    private fun refreshReport() {
        reportView.text = buildReport()
    }

    private fun buildReport(): String {
        val pm = packageManager
        val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)
        val display = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(display)
        val glInfo: ConfigurationInfo? = activityManager.deviceConfigurationInfo
        val vulkanLevel = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val vulkanVersion = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val selectedNsp = prefs.getString(KEY_NSP_NAME, "none") ?: "none"

        return """
            Target game: Mario Party Superstars
            Target title ID: 01006FE013472000
            Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
            Manufacturer: ${Build.MANUFACTURER}
            Model: ${Build.MODEL}
            Supported ABIs: ${Build.SUPPORTED_ABIS.joinToString()}
            Screen: ${display.widthPixels} x ${display.heightPixels} px
            OpenGL ES: ${glInfo?.reqGlEsVersion?.let { " ${it shr 16}.${it and 0xffff}" } ?: "unknown"}
            Vulkan hardware level feature: ${if (vulkanLevel) "present" else "not reported"}
            Vulkan hardware version feature: ${if (vulkanVersion) "present" else "not reported"}
            Total RAM: ${memory.totalMem / (1024L * 1024L)} MB
            Available RAM: ${memory.availMem / (1024L * 1024L)} MB
            Low memory state: ${memory.lowMemory}
            Vulkan probe:\n${nativeVulkanProbe()}\n
            Native library: ${nativeStatus()}
            Native build architecture: ${nativeArchitecture()}
            Selected NSP: $selectedNsp
            NSP parsing: PFS0 package-table metadata only
            Game runtime/execution: NOT IMPLEMENTED
            NVN translation: NOT IMPLEMENTED
        """.trimIndent()
    }
}
