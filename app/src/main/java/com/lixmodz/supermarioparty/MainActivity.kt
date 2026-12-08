package com.lixmodz.supermarioparty

import android.app.Activity
import android.app.ActivityManager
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
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private external fun nativeStatus(): String
    private external fun nativeArchitecture(): String
    private external fun nativeVulkanProbe(): String
    private external fun nativeRenderFrame(surface: android.view.Surface): String

    private lateinit var selectedNspView: TextView
    private lateinit var reportView: TextView
    private lateinit var renderStatusView: TextView

    companion object {
        private const val REQUEST_OPEN_NSP = 4101
        private const val PREFS_NAME = "game_selection"
        private const val KEY_NSP_URI = "selected_nsp_uri"
        private const val KEY_NSP_NAME = "selected_nsp_name"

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
            text = "Developer build • Milestone 5 — title profile and compatibility research"
            setPadding(0, 8, 0, 20)
        })

        content.addView(TextView(this).apply {
            textSize = 14f
            text = "Target: Mario Party Superstars (Nintendo Switch)\nTitle ID: 01006FE013472000\nEngine: NintendoWare Bezel Engine 1.55 • Graphics: NVN"
            setPadding(0, 0, 0, 18)
        })

        content.addView(Button(this).apply {
            text = "Select game NSP"
            setOnClickListener { openNspPicker() }
        })

        selectedNspView = TextView(this).apply {
            textSize = 14f
            setPadding(0, 12, 0, 16)
            text = savedNspDescription()
        }
        content.addView(selectedNspView)

        content.addView(TextView(this).apply {
            textSize = 13f
            text = "File selection only: this build remembers the selected document. It does not parse, decrypt, load, or execute the game. The Switch runtime and NVN graphics backend are not implemented."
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
                renderStatusView.text = "Creating Vulkan swapchain and drawing test frame…"
                renderStatusView.text = nativeRenderFrame(holder.surface)
            }
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                renderStatusView.text = "Render surface: ${width} × ${height}px"
            }
            override fun surfaceDestroyed(holder: SurfaceHolder) {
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
            text = "Experimental compatibility project — not a playable game build."
            setPadding(0, 24, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(content) })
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
        if (requestCode != REQUEST_OPEN_NSP || resultCode != RESULT_OK) return

        val uri = data?.data ?: return
        val name = queryDisplayName(uri) ?: uri.lastPathSegment ?: "selected-file.nsp"
        if (!name.lowercase().endsWith(".nsp")) {
            android.widget.Toast.makeText(this, "Select a file with the .nsp extension.", android.widget.Toast.LENGTH_LONG).show()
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
        refreshReport()
        android.widget.Toast.makeText(this, "NSP document selected.", android.widget.Toast.LENGTH_SHORT).show()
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
            return "No NSP selected."
        }
        return try {
            val uri = Uri.parse(uriText)
            formatNspDescription(name, queryFileSize(uri))
        } catch (_: Exception) {
            "A saved NSP selection is no longer available. Select it again."
        }
    }

    private fun formatNspDescription(name: String, size: Long?): String {
        val sizeText = size?.let { String.format("%.2f GB", it / 1_000_000_000.0) } ?: "size unavailable"
        return "Selected NSP: $name\nFile size: $sizeText\nAccess: Android document permission saved when supported."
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
            NSP parsing: NOT IMPLEMENTED
            Game runtime/execution: NOT IMPLEMENTED
            NVN translation: NOT IMPLEMENTED
        """.trimIndent()
    }
}
