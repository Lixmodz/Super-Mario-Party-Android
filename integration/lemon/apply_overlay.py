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
