package com.lixmodz.supermarioparty

import android.app.Activity
import android.app.ActivityManager
import android.content.pm.ConfigurationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import android.util.DisplayMetrics
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private external fun nativeStatus(): String
    private external fun nativeArchitecture(): String
    private external fun nativeVulkanProbe(): String

    companion object {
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
            text = "Super Mario Party — Android"
            textSize = 24f
        })

        content.addView(TextView(this).apply {
            textSize = 15f
            text = "Developer build • Milestone 3 — Vulkan probe"
            setPadding(0, 8, 0, 20)
        })

        val report = TextView(this).apply {
            textSize = 14f
            text = buildReport()
            setTextIsSelectable(true)
        }
        content.addView(report, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        content.addView(Button(this).apply {
            text = "Refresh device diagnostics"
            setOnClickListener { report.text = buildReport() }
        })

        content.addView(Button(this).apply {
            text = "Copy diagnostics"
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Device diagnostics", report.text))
                android.widget.Toast.makeText(this@MainActivity, "Diagnostics copied", android.widget.Toast.LENGTH_SHORT).show()
            }
        })

        content.addView(TextView(this).apply {
            textSize = 13f
            text = "Important: this APK is a diagnostic shell. It does not run or contain the game, an emulator, or a Nintendo Switch runtime."
            setPadding(0, 24, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(content) })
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

        return """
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
            Vulkan probe:\n${nativeVulkanProbe()}\n            Native library: ${nativeStatus()}
            Native build architecture: ${nativeArchitecture()}
            Game runtime: NOT IMPLEMENTED\n            NVN translation: NOT IMPLEMENTED
            NSP loading: NOT IMPLEMENTED
        """.trimIndent()
    }
}
