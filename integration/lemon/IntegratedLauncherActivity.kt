package dev.lemon.lemon_emu.launcher

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import dev.lemon.lemon_emu.R
import dev.lemon.lemon_emu.activities.EmulationActivity
import dev.lemon.lemon_emu.ui.main.MainActivity

/** NUBECITA launcher embedded in the same APK as the Lemon emulation runtime. */
class IntegratedLauncherActivity : Activity() {
    private var selectedUri: Uri? = null
    private lateinit var selectedLabel: TextView
    private lateinit var playButton: Button
    private lateinit var driverStatus: TextView
    private val prefs by lazy { getSharedPreferences("integrated_launcher", MODE_PRIVATE) }

    private val bg = Color.rgb(22, 15, 39)
    private val panel = Color.rgb(39, 28, 62)
    private val panelStroke = Color.rgb(105, 78, 151)
    private val purple = Color.rgb(183, 154, 255)
    private val purpleDark = Color.rgb(118, 86, 200)
    private val textMain = Color.rgb(250, 246, 255)
    private val textSoft = Color.rgb(207, 192, 231)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
        restoreSelection()
    }

    private fun buildScreen() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(24), dp(22), dp(28))
            setBackgroundColor(bg)
        }

        val cloud = ImageView(this).apply {
            setImageResource(R.drawable.ic_nubecita_cloud)
            contentDescription = "Nube morada de NUBECITA"
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }
        content.addView(cloud, LinearLayout.LayoutParams(dp(112), dp(100)).apply {
            bottomMargin = dp(8)
        })

        content.addView(TextView(this).apply {
            text = "NUBECITA"
            textSize = 29f
            setTextColor(textMain)
            gravity = Gravity.CENTER
            letterSpacing = 0.08f
            typeface = Typeface.DEFAULT_BOLD
        }, matchWrap())

        content.addView(TextView(this).apply {
            text = "Emulador Nintendo Switch para Android"
            textSize = 14f
            setTextColor(textSoft)
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(26))
        }, matchWrap())

        val gamePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(panel, dp(20), panelStroke, dp(1))
        }
        gamePanel.addView(TextView(this).apply {
            text = "TU JUEGO"
            textSize = 12f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(purple)
            gravity = Gravity.CENTER
        }, matchWrap())

        selectedLabel = TextView(this).apply {
            text = "Pulsa JUGAR para seleccionar un archivo NSP o XCI."
            textSize = 14f
            setTextColor(textMain)
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(16), dp(6), dp(12))
        }
        gamePanel.addView(selectedLabel, matchWrap())
        content.addView(gamePanel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(16) })

        playButton = makeButton("JUGAR", true) { onPlayPressed() }
        content.addView(playButton, buttonLayout())

        val changeButton = makeButton("CAMBIAR ARCHIVO", false) { chooseGame() }
        content.addView(changeButton, buttonLayout())

        content.addView(makeButton("AJUSTES DEL MOTOR", false) {
            startActivity(Intent(this, MainActivity::class.java))
        }, buttonLayout())

        val driverPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel, dp(18), panelStroke, dp(1))
        }
        driverPanel.addView(TextView(this).apply {
            text = "CONTROLADOR GRÁFICO"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(purple)
            gravity = Gravity.CENTER
        }, matchWrap())
        driverStatus = TextView(this).apply {
            text = prefs.getString(KEY_DRIVER_NAME, "No has importado un driver")
            textSize = 12f
            setTextColor(textSoft)
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(10))
        }
        driverPanel.addView(driverStatus, matchWrap())
        driverPanel.addView(makeButton("IMPORTAR DRIVER (ZIP / .SO)", false) { chooseDriver() }, buttonLayout())
        content.addView(driverPanel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) })

        content.addView(TextView(this).apply {
            text = "Lemon permanece como motor de emulación. NUBECITA Native es un motor independiente en desarrollo."
            textSize = 11f
            setTextColor(Color.rgb(166, 149, 193))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(20), dp(8), 0)
        }, matchWrap())

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            addView(content)
        }
        setContentView(scroll)
    }

    private fun onPlayPressed() {
        if (selectedUri == null) chooseGame() else launchSelectedGame()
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
            renderSelectedGame(uri)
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
            Toast.makeText(this, "Solo se admiten archivos NSP o XCI.", Toast.LENGTH_LONG).show()
            return
        }
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        selectedUri = uri
        prefs.edit().putString(KEY_URI, uri.toString()).apply()
        renderSelectedGame(uri)
    }

    private fun renderSelectedGame(uri: Uri) {
        val name = displayName(uri)
        val size = formatSize(fileSize(uri))
        selectedLabel.text = "$name\n\nTamaño: $size\nVersión: no disponible antes de analizar el juego\n\nPulsa JUGAR para iniciar."
        playButton.text = "JUGAR"
    }

    private fun fileSize(uri: Uri): Long {
        var size = -1L
        runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) size = cursor.getLong(index)
                }
            }
        }
        if (size < 0L) {
            size = runCatching { contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L }
                .getOrDefault(-1L)
        }
        return size
    }

    private fun formatSize(bytes: Long): String {
        if (bytes < 0L) return "no disponible"
        if (bytes == 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024.0 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return String.format(Locale.US, "%.2f %s", value, units[unit])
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
                prefs.edit().putString(KEY_DRIVER_NAME, "Guardado: $name").putString(KEY_DRIVER_PATH, destination.absolutePath).apply()
                "Driver guardado: $name. Debes seleccionarlo desde el administrador de drivers del motor si es compatible."
            }.getOrElse { "Error al importar: ${it.message ?: "archivo inválido"}" }
            runOnUiThread {
                driverStatus.text = prefs.getString(KEY_DRIVER_NAME, result)
                Toast.makeText(this, result, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun launchSelectedGame() {
        val uri = selectedUri ?: run {
            chooseGame()
            return
        }
        val name = displayName(uri)
        if (!name.endsWith(".nsp", true) && !name.endsWith(".xci", true)) {
            selectedUri = null
            prefs.edit().remove(KEY_URI).apply()
            selectedLabel.text = "Pulsa JUGAR para seleccionar un archivo NSP o XCI."
            chooseGame()
            return
        }
        // Match Lemon's own Game.launchIntent contract: ACTION_VIEW + the SAF URI.
        // EmulationFragment resolves this URI through GameHelper.getGame(); without the
        // VIEW action the Activity opens but its game argument remains null ("no game").
        val launch = Intent(Intent.ACTION_VIEW).apply {
            setClass(this@IntegratedLauncherActivity, EmulationActivity::class.java)
            data = uri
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

    private fun makeButton(label: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        background = rounded(if (primary) purple else panel, dp(15), if (primary) purple else panelStroke, dp(1))
        setTextColor(if (primary) Color.rgb(38, 24, 58) else textMain)
        backgroundTintList = null
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int, stroke: Int, strokeWidth: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            setStroke(strokeWidth, stroke)
        }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun buttonLayout() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, dp(54)
    ).apply { bottomMargin = dp(9) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_GAME = 7401
        private const val REQUEST_DRIVER = 7402
        private const val KEY_URI = "selected_game_uri"
        private const val KEY_DRIVER_NAME = "imported_driver_label"
        private const val KEY_DRIVER_PATH = "imported_driver_path"
    }
}
