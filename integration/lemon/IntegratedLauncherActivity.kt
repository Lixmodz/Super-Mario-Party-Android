package dev.lemon.lemon_emu.launcher

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Toast
import android.graphics.Typeface
import android.content.res.ColorStateList
import java.io.File
import java.io.FileOutputStream
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.lemon.lemon_emu.activities.EmulationActivity
import dev.lemon.lemon_emu.ui.main.MainActivity

/** Project-owned launcher embedded in the same APK as the Switch runtime. */
class IntegratedLauncherActivity : Activity() {
    private var selectedUri: Uri? = null
    private lateinit var selectedLabel: TextView
    private lateinit var playButton: Button
    private lateinit var driverStatus: TextView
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
            text = "NUBECITA"
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            letterSpacing = 0.06f
            typeface = Typeface.DEFAULT_BOLD
        }, matchWrap())
        root.addView(TextView(this).apply {
            text = "Emulador Nintendo Switch para Android"
            textSize = 14f
            setTextColor(Color.rgb(190, 175, 230))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(28))
        }, matchWrap())
        selectedLabel = TextView(this).apply {
            text = "Pulsa JUGAR para elegir un archivo NSP o XCI"
            textSize = 13f
            setTextColor(Color.rgb(210, 202, 230))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(18), dp(8), dp(18))
        }
        root.addView(selectedLabel, matchWrap())
        playButton = makeButton("JUGAR") { launchSelectedGame() }
        playButton.isEnabled = true
        root.addView(playButton, buttonLayout())
        root.addView(makeButton("AJUSTES DEL MOTOR") {
            startActivity(Intent(this, MainActivity::class.java))
        }, buttonLayout())
        root.addView(TextView(this).apply {
            text = "Selecciona tu propio archivo del juego. Los ajustes del motor se administran dentro de esta aplicación.\\n\\nMotor de código abierto basado en yuzu · GPL-3.0-or-later."
            textSize = 12f
            setTextColor(Color.rgb(128, 148, 177))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(28), dp(8), 0)
        }, matchWrap())
        driverStatus = TextView(this).apply {
            text = prefs.getString(KEY_DRIVER_NAME, "Sin driver importado")
            textSize = 12f
            setTextColor(Color.rgb(190, 180, 220))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(6))
        }
        root.addView(driverStatus, matchWrap())
        val driverButton = makeButton("IMPORTAR DRIVER (ZIP / .SO)") { chooseDriver() }
        driverButton.backgroundTintList = ColorStateList.valueOf(Color.rgb(183, 154, 255))
        driverButton.setTextColor(Color.rgb(25, 15, 40))
        driverButton.typeface = Typeface.DEFAULT_BOLD
        val driverLayout = buttonLayout().apply { topMargin = dp(22) }
        root.addView(driverButton, driverLayout)
        setContentView(root)
    }

    private fun chooseGame() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQUEST_GAME)
    }

    private fun restoreSelection() {
        val saved = prefs.getString(KEY_URI, null) ?: return
        runCatching { Uri.parse(saved) }.onSuccess { uri ->
            selectedUri = uri
            selectedLabel.text = "Archivo seleccionado:\\n" + displayName(uri)
            playButton.isEnabled = true
        }
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        if (requestCode == REQUEST_DRIVER) {
            importDriver(data.data!!)
            return
        }
        if (requestCode != REQUEST_GAME) return
        val uri = data.data ?: return
        val name = displayName(uri)
        if (!name.endsWith(".nsp", true) && !name.endsWith(".xci", true)) {
            selectedLabel.text = "Formato no válido. Elige un archivo NSP o XCI."
            selectedUri = null
            prefs.edit().remove(KEY_URI).apply()
            playButton.isEnabled = true
            Toast.makeText(this, "Solo se admiten archivos NSP o XCI.", Toast.LENGTH_LONG).show()
            return
        }
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        selectedUri = uri
        prefs.edit().putString(KEY_URI, uri.toString()).apply()
        selectedLabel.text = "Juego listo:\\n$name\\nPulsa JUGAR para iniciar."
        playButton.isEnabled = true
    }

    private fun chooseDriver() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQUEST_DRIVER)
    }

    private fun importDriver(uri: Uri) {
        val name = displayName(uri)
        if (!name.endsWith(".zip", true) && !name.endsWith(".so", true)) {
            Toast.makeText(this, "Elige un driver ZIP o una biblioteca .so", Toast.LENGTH_LONG).show()
            return
        }
        Thread {
            val result = runCatching {
                val dir = File(filesDir, "drivers/imported")
                if (!dir.exists() && !dir.mkdirs()) error("No se pudo crear la carpeta privada.")
                val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120)
                val destination = File(dir, "${System.currentTimeMillis()}_$safeName")
                var total = 0L
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 128L * 1024L * 1024L) { "Máximo permitido: 128 MB." }
                            output.write(buffer, 0, count)
                        }
                    }
                } ?: error("Android no pudo abrir el documento.")
                require(total > 0L) { "El archivo está vacío." }
                prefs.edit().putString(KEY_DRIVER_NAME, "Driver guardado: $name").putString(KEY_DRIVER_PATH, destination.absolutePath).apply()
                "Driver guardado: $name"
            }.getOrElse { "Error al importar: ${it.message ?: "archivo inválido"}" }
            runOnUiThread {
                driverStatus.text = result
                Toast.makeText(this, result, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun launchSelectedGame() {
        val uri = selectedUri
        if (uri == null) {
            chooseGame()
            return
        }
        val name = displayName(uri)
        if (!name.endsWith(".nsp", true) && !name.endsWith(".xci", true)) {
            selectedUri = null
            prefs.edit().remove(KEY_URI).apply()
            selectedLabel.text = "Pulsa JUGAR para elegir un archivo NSP o XCI."
            chooseGame()
            return
        }
        val launch = Intent(Intent.ACTION_VIEW).apply {
            setClass(this@IntegratedLauncherActivity, EmulationActivity::class.java)
            setDataAndType(uri, "application/octet-stream")
            clipData = ClipData.newUri(contentResolver, name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(launch) }
            .onFailure {
                Toast.makeText(this, "No se pudo iniciar el juego: ${it.message}", Toast.LENGTH_LONG).show()
            }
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
        backgroundTintList = ColorStateList.valueOf(Color.rgb(183, 154, 255))
        setTextColor(Color.rgb(25, 15, 40))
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
        private const val REQUEST_DRIVER = 7402
        private const val KEY_URI = "selected_game_uri"
        private const val KEY_DRIVER_NAME = "imported_driver_label"
        private const val KEY_DRIVER_PATH = "imported_driver_path"
    }
}
