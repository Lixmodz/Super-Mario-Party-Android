package dev.lemon.lemon_emu.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.lemon.lemon_emu.activities.EmulationActivity
import dev.lemon.lemon_emu.ui.main.MainActivity

/** Project-owned launcher embedded in the same APK as the GPL Switch runtime. */
class IntegratedLauncherActivity : Activity() {
    private var selectedUri: Uri? = null
    private lateinit var selectedLabel: TextView
    private lateinit var playButton: Button
    private val prefs by lazy { getSharedPreferences("integrated_launcher", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 15, 27)
        window.navigationBarColor = Color.rgb(9, 15, 27)
        buildScreen()
        restoreSelection()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(Color.rgb(9, 15, 27))
        }
        root.addView(TextView(this).apply {
            text = "SUPER MARIO PARTY"
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            letterSpacing = 0.06f
        }, matchWrap())
        root.addView(TextView(this).apply {
            text = "Android · Motor de ejecución integrado"
            textSize = 14f
            setTextColor(Color.rgb(166, 184, 210))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(28))
        }, matchWrap())
        root.addView(makeButton("SELECCIONAR ARCHIVO NSP") { chooseGame() }, buttonLayout())
        selectedLabel = TextView(this).apply {
            text = "Ningún juego seleccionado"
            textSize = 13f
            setTextColor(Color.rgb(190, 202, 220))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(18), dp(8), dp(18))
        }
        root.addView(selectedLabel, matchWrap())
        playButton = makeButton("JUGAR") { launchSelectedGame() }
        playButton.isEnabled = false
        root.addView(playButton, buttonLayout())
        root.addView(makeButton("AJUSTES DEL MOTOR") {
            startActivity(Intent(this, MainActivity::class.java))
        }, buttonLayout())
        root.addView(TextView(this).apply {
            text = "Selecciona tu propio archivo del juego. Los ajustes del motor se administran dentro de esta aplicación.\n\nMotor de código abierto basado en Lemon / yuzu · GPL-3.0-or-later."
            textSize = 12f
            setTextColor(Color.rgb(128, 148, 177))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(28), dp(8), 0)
        }, matchWrap())
        setContentView(root)
    }

    private fun chooseGame() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQUEST_GAME)
    }

    private fun restoreSelection() {
        val saved = prefs.getString(KEY_URI, null) ?: return
        runCatching { Uri.parse(saved) }.onSuccess {
            selectedUri = it
            selectedLabel.text = "Archivo seleccionado:\n" + displayName(it)
            playButton.isEnabled = true
        }
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_GAME || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val name = displayName(uri)
        if (!name.endsWith(".nsp", true) && !name.endsWith(".xci", true)) {
            selectedLabel.text = "Selecciona un archivo NSP o XCI."
            selectedUri = null
            playButton.isEnabled = false
            return
        }
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        selectedUri = uri
        prefs.edit().putString(KEY_URI, uri.toString()).apply()
        selectedLabel.text = "Archivo seleccionado:\n$name"
        playButton.isEnabled = true
    }

    private fun launchSelectedGame() {
        val uri = selectedUri ?: return
        val launch = Intent(Intent.ACTION_VIEW).apply {
            setClass(this@IntegratedLauncherActivity, EmulationActivity::class.java)
            setDataAndType(uri, "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(launch)
    }

    private fun displayName(uri: Uri): String {
        var result = uri.lastPathSegment ?: "archivo"
        runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) result = cursor.getString(index) ?: result
                    }
                }
        }
        return result
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        setOnClickListener { action() }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun buttonLayout() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, dp(56)
    ).apply { bottomMargin = dp(10) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_GAME = 7401
        private const val KEY_URI = "selected_game_uri"
    }
}
