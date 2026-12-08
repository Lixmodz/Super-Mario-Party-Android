package com.lixmodz.supermarioparty

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private external fun nativeStatus(): String
    private external fun nativeArchitecture(): String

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
            text = "Developer build • Milestone 2"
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

        content.addView(TextView(this).apply {
            textSize = 13f
            text = "Important: this APK is a diagnostic shell. It does not run or contain the game, an emulator, or a Nintendo Switch runtime."
            setPadding(0, 24, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun buildReport(): String = """
        Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
        Manufacturer: ${Build.MANUFACTURER}
        Model: ${Build.MODEL}
        Supported ABIs: ${Build.SUPPORTED_ABIS.joinToString()}
        Native library: ${nativeStatus()}
        Native build architecture: ${nativeArchitecture()}
        Game runtime: NOT IMPLEMENTED
        NSP loading: NOT IMPLEMENTED
    """.trimIndent()
}
