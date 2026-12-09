#!/usr/bin/env python3
"""Apply the project-owned single-APK launcher overlay to the pinned Lemon source."""
from pathlib import Path
import re
import shutil

root = Path(__file__).resolve().parents[2]
lemon = Path("lemon-src")
app = lemon / "src/android/app"
manifest = app / "src/main/AndroidManifest.xml"
gradle = app / "build.gradle.kts"
strings = app / "src/main/res/values/strings.xml"
launcher_src = root / "integration/lemon/IntegratedLauncherActivity.kt"
launcher_dst = app / "src/main/java/dev/lemon/lemon_emu/launcher/IntegratedLauncherActivity.kt"

if not manifest.is_file() or not gradle.is_file() or not launcher_src.is_file():
    raise SystemExit("Pinned Lemon Android project or overlay inputs are missing.")

gradle_text = gradle.read_text()
gradle_text, count = re.subn(
    r'applicationId\s*=\s*"[^"]+"',
    'applicationId = "com.lixmodz.supermariaparty"',
    gradle_text,
    count=1,
)
if count != 1:
    raise SystemExit("Could not uniquely replace the upstream applicationId.")
gradle.write_text(gradle_text)

manifest_text = manifest.read_text()
activity_pattern = re.compile(
    r'(<activity\b(?=[^>]*android:name="dev\.lemon\.lemon_emu\.ui\.main\.MainActivity")[^>]*>)(.*?)(</activity>)',
    re.DOTALL,
)
match = activity_pattern.search(manifest_text)
if not match:
    raise SystemExit("Could not locate upstream MainActivity declaration.")
main_body = match.group(2)
main_body = main_body.replace('<action android:name="android.intent.action.MAIN" />', "")
main_body = main_body.replace('<category android:name="android.intent.category.LAUNCHER" />', "")
manifest_text = manifest_text[:match.start()] + match.group(1) + main_body + match.group(3) + manifest_text[match.end():]

launcher_activity = """
        <activity
            android:name="dev.lemon.lemon_emu.launcher.IntegratedLauncherActivity"
            android:exported="true"
            android:theme="@style/Theme.Lemon.Splash.Main">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
"""
if "IntegratedLauncherActivity" not in manifest_text:
    manifest_text = manifest_text.replace("</application>", launcher_activity + "    </application>")
manifest_text = manifest_text.replace(
    'android:label="${appNameBase}${appNameSuffix}"',
    'android:label="Super Mario Party Android"',
)
manifest.write_text(manifest_text)

if strings.is_file():
    strings_text = strings.read_text()
    strings_text = re.sub(
        r'(<string\s+name="app_name"[^>]*>).*?(</string>)',
        r'\1Super Mario Party Android\2',
        strings_text,
        count=1,
        flags=re.DOTALL,
    )
    strings.write_text(strings_text)

launcher_dst.parent.mkdir(parents=True, exist_ok=True)
shutil.copy2(launcher_src, launcher_dst)

if 'applicationId = "com.lixmodz.supermariaparty"' not in gradle.read_text():
    raise SystemExit("Overlay verification failed: applicationId was not changed.")
if "IntegratedLauncherActivity" not in manifest.read_text():
    raise SystemExit("Overlay verification failed: launcher activity is absent.")
if not launcher_dst.is_file():
    raise SystemExit("Overlay verification failed: Kotlin launcher was not copied.")
print("Integrated launcher overlay applied and verified.")


# Simplify Lemon's first-run welcome screen to the requested minimal greeting.
welcome_dst = app / "src/main/java/dev/lemon/lemon_emu/ui/modern/ModernWelcomeScreen.kt"
if not welcome_dst.is_file():
    raise SystemExit("Pinned Lemon ModernWelcomeScreen.kt was not found.")
welcome_dst.write_text("""// SPDX-License-Identifier: GPL-3.0-or-later
package dev.lemon.lemon_emu.ui.modern

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@androidx.compose.runtime.Composable
fun ModernWelcomeScreen(onStart: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(LemonColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BasicText(
                text = "Bienvenido",
                style = LemonType.Display.copy(fontSize = 34.sp, textAlign = TextAlign.Center)
            )
            Spacer(Modifier.height(36.dp))
            LemonButton(
                text = "Empezar",
                primary = true,
                height = 56.dp,
                modifier = Modifier.width(320.dp),
                onClick = onStart
            )
        }
    }
}
""", encoding="utf-8")
print("Minimal welcome screen overlay applied.")


# Nubecita visual and navigation customizations.
# The pinned upstream is patched at build time to keep the integration reproducible.
from xml.sax.saxutils import escape

# A soft lavender kawaii cloud replaces Lemon's citrus mark in welcome/library branding.
drawable_dir = app / "src/main/res/drawable"
drawable_dir.mkdir(parents=True, exist_ok=True)
cloud = drawable_dir / "ic_nubecita_cloud.xml"
cloud.write_text("""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="128dp" android:height="128dp" android:viewportWidth="128" android:viewportHeight="128">
    <path android:fillColor="#B79AFF" android:strokeColor="#7656C8" android:strokeWidth="3"
        android:pathData="M29,91 C14,91 7,80 7,67 C7,54 17,44 30,44 C34,25 50,14 68,18 C82,20 91,30 95,43 C111,42 121,53 121,68 C121,82 110,92 95,92 Z"/>
    <path android:fillColor="#FFFFFF" android:pathData="M39,58 C43,53 49,53 53,58 C49,64 43,64 39,58 Z M75,58 C79,53 85,53 89,58 C85,64 79,64 75,58 Z"/>
    <path android:fillColor="#49366F" android:pathData="M60,71 C63,67 67,67 70,71 C67,76 63,76 60,71 Z"/>
    <path android:fillColor="#F49BB8" android:pathData="M27,69 C32,66 36,68 38,72 C34,76 29,75 27,69 Z M90,72 C92,68 97,66 102,69 C100,75 95,76 90,72 Z"/>
</vector>
""", encoding="utf-8")

# Use the same smiling purple cloud for the Android launcher icon and round icon.
manifest_text = manifest.read_text(encoding="utf-8")
manifest_text = manifest_text.replace('android:icon="@mipmap/ic_launcher"', 'android:icon="@drawable/ic_nubecita_cloud"')
manifest_text = manifest_text.replace('android:roundIcon="@mipmap/ic_launcher_round"', 'android:roundIcon="@drawable/ic_nubecita_cloud"')
manifest.write_text(manifest_text, encoding="utf-8")

# Append localized UI labels for the three exposed settings categories.
strings_text = strings.read_text(encoding="utf-8")
if 'name="nubecita_advanced"' not in strings_text:
    strings_text = strings_text.replace("</resources>", """    <string name="nubecita_advanced">Avanzado</string>
    <string name="nubecita_advanced_desc">Ajustes gráficos avanzados</string>
    <string name="nubecita_debugging">Depuración</string>
    <string name="nubecita_debugging_desc">Opciones de diagnóstico y depuración</string>
</resources>""")
    strings.write_text(strings_text, encoding="utf-8")

# Keep only Graphics, Advanced and Debugging at the settings-category root.
categories = app / "src/main/java/dev/lemon/lemon_emu/features/settings/SettingsCategories.kt"
categories.write_text("""// SPDX-FileCopyrightText: Copyright 2026 Lemon Project
// SPDX-License-Identifier: GPL-3.0-or-later
package dev.lemon.lemon_emu.features.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.lemon.lemon_emu.R
import dev.lemon.lemon_emu.features.settings.model.Settings.MenuTag

data class SettingsCategory(
    @StringRes val titleId: Int,
    @StringRes val descriptionId: Int,
    @DrawableRes val iconId: Int,
    val menuTag: MenuTag,
    val perGame: Boolean,
    val inGame: Boolean = true
)

object SettingsCategories {
    val all = listOf(
        SettingsCategory(
            R.string.preferences_graphics,
            R.string.settings_graphics_description,
            R.drawable.ic_graphics,
            MenuTag.SECTION_RENDERER,
            perGame = true
        ),
        SettingsCategory(
            R.string.nubecita_advanced,
            R.string.nubecita_advanced_desc,
            R.drawable.ic_graphics,
            MenuTag.SECTION_GRAPHICS_ADVANCED,
            perGame = true
        ),
        SettingsCategory(
            R.string.nubecita_debugging,
            R.string.nubecita_debugging_desc,
            R.drawable.ic_code,
            MenuTag.SECTION_DEBUG,
            perGame = true
        )
    )
}
""", encoding="utf-8")

# Replace Lemon citrus artwork and name in the modern library header.
library = app / "src/main/java/dev/lemon/lemon_emu/ui/modern/ModernLibraryScreen.kt"
library_text = library.read_text(encoding="utf-8")
library_text = library_text.replace("painterResource(R.drawable.ic_launcher_foreground)", "painterResource(R.drawable.ic_nubecita_cloud)")
library_text = library_text.replace("text = stringResource(R.string.lemon_library)", 'text = "NUBECITA"')
old_buttons = """        LemonIconButton(R.drawable.ic_search, stringResource(R.string.home_search_games)) {
            onSearching(true)
        }
        LemonIconButton(R.drawable.ic_view_grid, stringResource(R.string.library_view), onClick = onViews)
        LemonIconButton(R.drawable.ic_filter, stringResource(R.string.statistics_sort_by), onClick = onSort)
        LemonIconButton(R.drawable.ic_bar_chart, stringResource(R.string.statistics), onClick = actions.onStatistics)
        LemonIconButton(R.drawable.ic_multiplayer, stringResource(R.string.online_title), onClick = actions.onOnline)
        LemonIconButton(R.drawable.ic_settings, stringResource(R.string.preferences_settings), onClick = actions.onSettings)"""
new_buttons = """        LemonIconButton(R.drawable.ic_settings, stringResource(R.string.preferences_settings), onClick = actions.onSettings)"""
if old_buttons not in library_text:
    raise SystemExit("Could not find modern-library action row to reduce to the settings gear.")
library_text = library_text.replace(old_buttons, new_buttons, 1)
library.write_text(library_text, encoding="utf-8")

# Replace welcome's citrus icon with the cloud while preserving the minimal Bienvenido/Empezar flow.
welcome = app / "src/main/java/dev/lemon/lemon_emu/ui/modern/ModernWelcomeScreen.kt"
welcome_text = welcome.read_text(encoding="utf-8")
welcome_text = welcome_text.replace("painterResource(R.drawable.ic_launcher_foreground)", "painterResource(R.drawable.ic_nubecita_cloud)")
welcome.write_text(welcome_text, encoding="utf-8")

# Disable automatic update checking and pending update prompts entirely.
main_activity = app / "src/main/java/dev/lemon/lemon_emu/ui/main/MainActivity.kt"
main_text = main_activity.read_text(encoding="utf-8")
main_text, n = re.subn(
    r'\s*if \(NativeLibrary\.isUpdateCheckerEnabled\(\) &&\s*BooleanSetting\.ENABLE_UPDATE_CHECKS\.getBoolean\(\)\s*\) \{\s*checkForUpdates\(\)\s*\}',
    '\n            // App update checks intentionally disabled in Nubecita.\n',
    main_text, count=1, flags=re.DOTALL
)
if n != 1:
    raise SystemExit("Could not disable the automatic app-update check.")
main_text = main_text.replace("        showPendingUpdate()\n", "")
main_activity.write_text(main_text, encoding="utf-8")

# Game HUD: display only Nubecita branding and the live FPS number; no frametime/RAM/battery/GPU extras.
emulation = app / "src/main/java/dev/lemon/lemon_emu/fragments/EmulationFragment.kt"
emulation_text = emulation.read_text(encoding="utf-8")
hud = """private fun updateShowStatsOverlay() {
        val showPerfOverlay = BooleanSetting.SHOW_PERFORMANCE_OVERLAY.getBoolean()
        binding.showStatsOverlayText.apply {
            setTextColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary))
        }
        binding.showStatsOverlayText.setVisible(showPerfOverlay)
        if (showPerfOverlay) {
            perfStatsUpdater = {
                if (emulationViewModel.emulationStarted.value &&
                    !emulationViewModel.isEmulationStopping.value
                ) {
                    val fps = NativeLibrary.getPerfStats().getOrElse(1) { 0.0 }
                    binding.showStatsOverlayText.text = String.format("NUBECITA • %.1f FPS", fps)
                    if (BooleanSetting.PERF_OVERLAY_BACKGROUND.getBoolean(NativeConfig.isPerGameConfigLoaded())) {
                        binding.showStatsOverlayText.setBackgroundResource(R.color.lemon_transparent_black)
                    } else {
                        binding.showStatsOverlayText.setBackgroundResource(0)
                    }
                }
                perfStatsUpdateHandler.postDelayed(perfStatsRunnable!!, 800)
            }
            perfStatsRunnable = Runnable { perfStatsUpdater?.invoke() }
            perfStatsUpdateHandler.post(perfStatsRunnable!!)
        } else {
            perfStatsRunnable?.let { perfStatsUpdateHandler.removeCallbacks(it) }
        }
    }

    """
emulation_text, n = re.subn(
    r'private fun updateShowStatsOverlay\(\) \{.*?(?=private fun updateStatsPosition\()',
    hud, emulation_text, count=1, flags=re.DOTALL
)
if n != 1:
    raise SystemExit("Could not replace the performance overlay renderer.")
soc = """private fun updateSocOverlay() {
        binding.showSocOverlayText.text = ""
        binding.showSocOverlayText.setVisible(false)
        socRunnable?.let { socUpdateHandler.removeCallbacks(it) }
    }

    """
emulation_text, n = re.subn(
    r'private fun updateSocOverlay\(\) \{.*?(?=@SuppressLint\("SourceLockedOrientationActivity"\))',
    soc, emulation_text, count=1, flags=re.DOTALL
)
if n != 1:
    raise SystemExit("Could not disable the extra SoC information overlay.")
emulation.write_text(emulation_text, encoding="utf-8")

print("Nubecita overlay applied: cloud branding, gear-only action row, 3 settings categories, FPS-only HUD, update checks disabled.")


# Purple Nubecita palette replaces citrus yellow accents in both day/night resource sets.
for palette_file in (
    app / "src/main/res/values/lemon_colors.xml",
    app / "src/main/res/values-night/lemon_colors.xml",
):
    if palette_file.is_file():
        palette_text = palette_file.read_text(encoding="utf-8")
        palette_values = {
            "lemon_primary": "#B79AFF",
            "lemon_primary_variant": "#8B68E8",
            "lemon_secondary": "#A78BFA",
            "lemon_secondary_variant": "#7656C8",
            "lemon_accent_purple": "#B79AFF",
            "lemon_glow_pink": "#80B79AFF",
            "lemon_button_primary_bg": "#B79AFF",
            "lemon_button_secondary_border": "#7656C8",
            "lemon_border_gradient_start": "#B79AFF",
            "lemon_border_gradient_end": "#7656C8",
            "lemon_primary_transparent": "#05B79AFF",
            "lemon_secondary_transparent": "#057656C8",
        }
        for color_name, color_value in palette_values.items():
            palette_text, replaced = re.subn(
                r'(<color\s+name=["\']' + re.escape(color_name) + r'["\'][^>]*>).*?(</color>)',
                lambda m, v=color_value: m.group(1) + v + m.group(2),
                palette_text, count=1
            )
        palette_file.write_text(palette_text, encoding="utf-8")

# Remove visible product branding "Lemon" from string values while preserving identifiers and legal notices.
strings_text = strings.read_text(encoding="utf-8")
strings_text = re.sub(
    r'(<string\b[^>]*>)(.*?)(</string>)',
    lambda m: m.group(1) + re.sub(r'(?i)\bLemon\b', 'Nubecita', m.group(2)) + m.group(3),
    strings_text, flags=re.DOTALL
)
strings.write_text(strings_text, encoding="utf-8")
print("Nubecita purple palette and visible branding applied.")


# Move the driver importer into the actual in-game side drawer (the yellow pause/menu panel).
menu_xml = app / "src/main/res/menu/menu_in_game.xml"
menu_text = menu_xml.read_text(encoding="utf-8")
if "menu_import_driver" not in menu_text:
    menu_text = menu_text.replace(
        '    <item\n        android:id="@+id/menu_exit"',
        '    <item\n        android:id="@+id/menu_import_driver"\n        android:icon="@drawable/ic_settings"\n        android:title="Importar driver (ZIP / .so)" />\n\n    <item\n        android:id="@+id/menu_exit"',
        1
    )
menu_xml.write_text(menu_text, encoding="utf-8")

fragment = app / "src/main/java/dev/lemon/lemon_emu/fragments/EmulationFragment.kt"
fragment_text = fragment.read_text(encoding="utf-8")
if "menu_import_driver" not in fragment_text:
    fragment_text = fragment_text.replace(
        "    private val loadAmiiboLauncher =",
        """    private val driverImportLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null || !isAdded) return@registerForActivityResult
            val displayName = runCatching {
                requireContext().contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty()
            if (!displayName.endsWith(".zip", true) && !displayName.endsWith(".so", true)) {
                Toast.makeText(requireContext(), "Selecciona un archivo ZIP o .so", Toast.LENGTH_LONG).show()
                return@registerForActivityResult
            }
            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val folder = File(requireContext().filesDir, "drivers/imported")
                    if (!folder.exists() && !folder.mkdirs()) error("No se pudo crear la carpeta")
                    val safe = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120)
                    val target = File(folder, "${System.currentTimeMillis()}_$safe")
                    var bytes = 0L
                    requireContext().contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output ->
                            val buffer = ByteArray(65536)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                bytes += n
                                require(bytes <= 128L * 1024L * 1024L) { "Límite de 128 MB" }
                                output.write(buffer, 0, n)
                            }
                        }
                    } ?: error("No se pudo abrir el archivo")
                    require(bytes > 0) { "Archivo vacío" }
                    "Driver guardado en almacenamiento privado: $displayName"
                }.getOrElse { "Importación fallida: ${it.message}" }
                withContext(Dispatchers.Main) {
                    if (isAdded) Toast.makeText(requireContext(), result, Toast.LENGTH_LONG).show()
                }
            }
        }

    private val loadAmiiboLauncher =""",
        1
    )
    fragment_text = fragment_text.replace(
        "                R.id.menu_pause_emulation -> {",
        """                R.id.menu_import_driver -> {
                    driverImportLauncher.launch(arrayOf("*/*"))
                    binding.inGameMenu.requestFocus()
                    true
                }

                R.id.menu_pause_emulation -> {""",
        1
    )
    fragment.write_text(fragment_text, encoding="utf-8")
    if "menu_import_driver ->" not in fragment_text:
        raise SystemExit("Could not wire driver import into in-game menu listener.")
print("Driver import is now exposed in the in-game drawer menu.")


# Requested Nubecita refinements: no bundled Lemon-Ade driver, purple yellow-theme palette,
# one-tap game picker from JUGAR, and no visible Lemon product labels.
bundled_driver_dir = app / "src/mainline/assets/bundled_driver"
if bundled_driver_dir.exists():
    shutil.rmtree(bundled_driver_dir)

bundled_driver = app / "src/main/java/dev/lemon/lemon_emu/utils/BundledDriver.kt"
bundled_driver.write_text("""// SPDX-License-Identifier: GPL-3.0-or-later
package dev.lemon.lemon_emu.utils

import android.content.Context
import dev.lemon.lemon_emu.LemonApplication
import dev.lemon.lemon_emu.features.settings.model.StringSetting
import java.io.File

/**
 * Nubecita does not ship or auto-select a bundled GPU driver.
 * Remove copies left by earlier versions so the GPU driver manager only shows user-installed drivers.
 */
object BundledDriver {
    fun installedPath(context: Context = LemonApplication.appContext): String? = null

    fun onAppStart(context: Context): Boolean {
        GpuDriverHelper.initializeDirectories()
        val selectedPath = StringSetting.DRIVER_PATH.getString(needsGlobal = true)
        var resetSelection = selectedPath.contains("Lemon-Ade", ignoreCase = true)
        File(GpuDriverHelper.driverStoragePath).listFiles()?.forEach { file ->
            val metadataName = runCatching {
                GpuDriverHelper.getMetadataFromZip(file).name.orEmpty()
            }.getOrDefault("")
            if (file.name.startsWith("Lemon-Ade", ignoreCase = true) ||
                metadataName.contains("Lemon-Ade", ignoreCase = true)
            ) {
                if (file.absolutePath == selectedPath || file.path == selectedPath) {
                    resetSelection = true
                }
                file.delete()
            }
        }
        if (resetSelection) {
            StringSetting.DRIVER_PATH.setString("")
            NativeConfig.saveGlobalConfig()
        }
        return false
    }

    fun onEmulationStarting() = Unit
    fun onFirstFrame() = Unit
    fun onEmulationStopped() = Unit
}
""", encoding="utf-8")

driver_fetcher = app / "src/main/java/dev/lemon/lemon_emu/fragments/DriverFetcherFragment.kt"
driver_text = driver_fetcher.read_text(encoding="utf-8")
driver_text, removed_repo = re.subn(
    r'\s*// Lemon.s own Turnip build - listed first\.\s*DriverRepo\("Lemon-Ade Turnip", "Ghael-V/Turnip-Lemon-Ade", 0, false, SortMode\.PublishTime\),',
    '',
    driver_text,
    count=1
)
driver_text, removed_recommendation = re.subn(
    r'\s*// Lemon-Ade is only tested on the Adreno 830 so far; other 8xx keep GameHub\.\s*IntRange\(830, 830\) to "Lemon-Ade Latest",',
    '',
    driver_text,
    count=1
)
if removed_repo != 1 or removed_recommendation != 1:
    raise SystemExit("Could not remove the bundled driver source and its Adreno recommendation.")
driver_fetcher.write_text(driver_text, encoding="utf-8")

# Make the classic Yellow theme use the same lavender/purple values as the Violet theme.
for palette_file in (
    app / "src/main/res/values/lemon_colors.xml",
    app / "src/main/res/values-night/lemon_colors.xml",
):
    if palette_file.is_file():
        palette_text = palette_file.read_text(encoding="utf-8")
        palette_values = {
            m.group(1): m.group(2)
            for m in re.finditer(r'<color\s+name="([^"]+)">([^<]+)</color>', palette_text)
        }
        for color_name, color_value in list(palette_values.items()):
            if color_name.endswith("_yellow"):
                violet_name = color_name[:-7] + "_violet"
                violet_value = palette_values.get(violet_name)
                if violet_value:
                    palette_text = re.sub(
                        r'(<color\s+name="' + re.escape(color_name) + r'">).*?(</color>)',
                        lambda m, value=violet_value: m.group(1) + value + m.group(2),
                        palette_text,
                        count=1
                    )
        # Legacy Lemon theme accents are purple too, including the older non-Material screens.
        legacy_values = {
            "lemon_primary": "#B79AFF",
            "lemon_primary_variant": "#7656C8",
            "lemon_secondary": "#A78BFA",
            "lemon_secondary_variant": "#7656C8",
        }
        for color_name, color_value in legacy_values.items():
            palette_text = re.sub(
                r'(<color\s+name="' + re.escape(color_name) + r'">).*?(</color>)',
                lambda m, value=color_value: m.group(1) + value + m.group(2),
                palette_text,
                count=1
            )
        palette_file.write_text(palette_text, encoding="utf-8")

# The modern Compose interface uses a separate hard-coded yellow accent.
modern_theme = app / "src/main/java/dev/lemon/lemon_emu/ui/modern/LemonTheme.kt"
modern_theme_text = modern_theme.read_text(encoding="utf-8")
modern_theme_text = modern_theme_text.replace(
    "val Lemon = Color(0xFFFFD43B)",
    "val Lemon = Color(0xFFB79AFF)"
).replace(
    "val OnLemon = Color(0xFF1A1814)",
    "val OnLemon = Color(0xFF241638)"
)
modern_theme.write_text(modern_theme_text, encoding="utf-8")

# Replace the product name only in user-visible string values, not source identifiers or URLs.
for user_strings in (
    app / "src/main/res/values/strings.xml",
    app / "src/main/res/values-es/strings.xml",
):
    if user_strings.is_file():
        text_value = user_strings.read_text(encoding="utf-8")
        text_value = re.sub(
            r'(<string\b[^>]*>)(.*?)(</string>)',
            lambda m: m.group(1) + re.sub(r'(?i)Lemon-Ade', 'controlador GPU', m.group(2)).replace("Lemon", "NUBECITA").replace("lemon", "NUBECITA") + m.group(3),
            text_value,
            flags=re.DOTALL
        )
        # This build does not bundle a GPU driver; make the welcome copy accurate.
        text_value = re.sub(
            r'(<string\s+name="lemon_welcome_feature_driver"[^>]*>).*?(</string>)',
            r'\1Importa tu propio controlador de GPU\2',
            text_value,
            count=1,
            flags=re.DOTALL
        )
        user_strings.write_text(text_value, encoding="utf-8")

# Remove stale bundled-driver references from the localized fallback dialog.
for user_strings in (
    app / "src/main/res/values/strings.xml",
    app / "src/main/res/values-es/strings.xml",
):
    if user_strings.is_file():
        text_value = user_strings.read_text(encoding="utf-8")
        text_value = re.sub(
            r'(<string\s+name="bundled_driver_reverted_description"[^>]*>).*?(</string>)',
            r'\1Se ha vuelto al controlador gráfico del sistema del dispositivo.\2',
            text_value,
            count=1,
            flags=re.DOTALL
        )
        user_strings.write_text(text_value, encoding="utf-8")

print("Nubecita refinements applied: bundled driver removed, yellow accents changed to purple, launcher picker moved to JUGAR, Lemon labels renamed.")


# Keep the launcher identity consistent and localize the driver-import welcome label.
for user_strings in (
    app / "src/main/res/values/strings.xml",
    app / "src/main/res/values-es/strings.xml",
):
    if user_strings.is_file():
        text_value = user_strings.read_text(encoding="utf-8")
        text_value = re.sub(
            r'(<string\s+name="app_name"[^>]*>).*?(</string>)',
            r'\1NUBECITA\2',
            text_value,
            count=1,
            flags=re.DOTALL
        )
        driver_label = (
            "Importa tu propio controlador de GPU"
            if user_strings.parent.name == "values-es"
            else "Import your own GPU driver"
        )
        text_value = re.sub(
            r'(<string\s+name="lemon_welcome_feature_driver"[^>]*>).*?(</string>)',
            lambda m, label=driver_label: m.group(1) + label + m.group(2),
            text_value,
            count=1,
            flags=re.DOTALL
        )
        user_strings.write_text(text_value, encoding="utf-8")
