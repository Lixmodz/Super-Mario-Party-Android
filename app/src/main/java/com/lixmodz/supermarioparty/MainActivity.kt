package com.lixmodz.supermarioparty

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private external fun nativeStatus(): String

    companion object {
        init {
            System.loadLibrary("smp_native")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Super Mario Party — Android"
            textSize = 24f
        }

        val status = TextView(this).apply {
            textSize = 16f
            text = "Project foundation loaded.\n\n" + nativeStatus()
            setPadding(0, 24, 0, 24)
        }

        val diagnostic = Button(this).apply {
            text = "Run device check"
            setOnClickListener {
                val details = """
                    ABI: ${android.os.Build.SUPPORTED_ABIS.joinToString()}
                    Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})
                    Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}
                    Native: ${nativeStatus()}
                """.trimIndent()
                Toast.makeText(this@MainActivity, details, Toast.LENGTH_LONG).show()
            }
        }

        root.addView(title)
        root.addView(status)
        root.addView(diagnostic)
        setContentView(root)
    }
}
