# NUBECITA Native — integración de motor nativo

## Objetivo

NUBECITA tendrá dos motores seleccionables dentro de un solo APK:

- **Lemon:** emulación tradicional, sin cambiar su ciclo de vida actual.
- **NUBECITA Native:** ejecución nativa ARM64 por juego, con preparación del dump del usuario, reescritura de módulos, traducción de shaders a Vulkan, perfiles y paquetes/cachés persistentes.

No se debe presentar el segundo motor como funcional hasta que su rewriter, host, traductor y launcher estén realmente conectados y probados.

## Auditoría de la base actual

La rama principal integra Lemon 1.7.1 desde el workflow `.github/workflows/build-lemon-runtime.yml`. Su APK se construye desde el proyecto Android de Lemon al que se aplica `integration/lemon/apply_overlay.py`.

El proyecto raíz `app/` no es actualmente el proyecto que genera ese APK. Por tanto, añadir clases Kotlin o bibliotecas solo en `app/src/main` no las incluiría automáticamente en el APK Lemon integrado.

El repositorio upstream de Peanuts Native / nxnative contiene una arquitectura Android independiente:
- launcher Android en `android/app`;
- host nativo Android en `android/host`;
- empaquetador por juego en `scripts/pack_android.py`;
- rewriter ARM64 `patch_nso.py --target android`;
- perfiles en `dm/games/<title-id>`;
- preparación local y cachés de shaders.

La documentación upstream consultada describe limitaciones importantes: el port Android todavía tiene partes gráficas en desarrollo y la documentación de porting no acredita una validación completa de juegos en un teléfono físico. No se puede asumir que compilarlo produzca compatibilidad universal ni una experiencia lista para jugar.

## Arquitectura de destino

```
NUBECITA APK
├── Launcher NUBECITA
│   ├── selector de juego NSP/XCI
│   ├── selector de motor
│   └── estado de preparación / progreso / logs
├── Motor Lemon
│   └── actividad y JNI originales de Lemon
└── Motor NUBECITA Native
    ├── importador de contenido del usuario
    ├── lector de metadatos y title ID
    ├── comprobador de perfil compatible
    ├── rewriter ARM64 para Android
    ├── traductor de shaders → SPIR-V/Vulkan
    ├── gestor de paquetes por juego
    ├── caché incremental y huellas de entrada
    └── host ARM64 + Vulkan
```

## Contratos obligatorios

1. El importador debe trabajar sobre documentos que el usuario selecciona y tiene derecho a usar. No incluir juegos, claves ni firmware en el APK.
2. El importador debe identificar el juego y sus versiones/DLC, comprobar integridad y guardar un manifiesto de entrada.
3. La preparación requiere un perfil de juego válido. Sin perfil, Native debe indicar “no compatible” y ofrecer Lemon; nunca generar un paquete ficticio.
4. El rewriter debe generar módulos Android ARM64 y un manifiesto verificable. Un módulo incompleto no se puede ejecutar.
5. El pipeline gráfico debe generar y validar shaders Vulkan/SPIR-V para la versión de traductor correspondiente.
6. El paquete debe registrar title ID, versión del juego, versión de perfil, hash de entradas, versión del rewriter y versión del traductor.
7. Los builds repetidos deben reutilizar únicamente artefactos cuyos hashes coincidan; si cambia una entrada o herramienta, invalidar lo afectado.
8. El launcher Native debe abrir el host real con el paquete validado y gestionar superficie, audio, controles, pausa y cierre.
9. Si falta un perfil, una biblioteca o una función del host, mostrar un error real y no iniciar el juego como si estuviera preparado.

## Fases de integración

### Fase 0 — base técnica (esta rama)
- Separar la arquitectura y fijar las condiciones de aceptación.
- Mantener intacta la ruta Lemon.
- No declarar Native disponible todavía.

### Fase 1 — incorporar el proyecto upstream
- Fijar un commit exacto del upstream.
- Auditar el árbol de licencias por componente y preservar NOTICE/COPYING.
- Integrar Gradle, NDK/CMake, host, launcher y herramientas de preparación en el build de NUBECITA.
- Resolver conflictos de manifiesto, recursos, dependencias y ciclo de vida sin crear un segundo APK.

### Fase 2 — preparación en dispositivo
- Integrar importación y detección de title ID.
- Integrar rewriter y empaquetador on-device.
- Añadir perfiles iniciales solo para juegos que upstream soporte y cuyo perfil pueda redistribuirse.
- Añadir progreso, cancelación, reanudación, logs y caché.

### Fase 3 — ejecución Native
- Conectar el host ARM64 y Vulkan al selector de motor.
- Validar un juego compatible de extremo a extremo con contenido del usuario.
- Mantener Lemon como fallback para el resto.

### Fase 4 — publicación
- CI debe generar un único APK que contenga ambos motores.
- Inspeccionar bibliotecas `arm64-v8a`, recursos y manifiestos.
- Ejecutar pruebas en dispositivo físico Adreno.
- Publicar el código fuente correspondiente y los avisos de licencia exigidos.

## Criterios de aceptación antes de anunciar Native

- Un solo APK instalable.
- Lemon sigue iniciando como antes.
- NSP/XCI del usuario se importa y detecta correctamente.
- Un perfil compatible produce un paquete real, no vacío ni simulado.
- Una segunda preparación idéntica reutiliza caché.
- El host Native carga ese paquete y muestra un frame real del juego en dispositivo físico.
- Un juego sin perfil se rechaza con un mensaje claro y puede abrirse con Lemon.

## Licencias y contenido

El código upstream nxnative declara MIT, pero la documentación Android upstream identifica componentes GPL-3.0-or-later (incluidos elementos del traductor/host según la configuración). Antes de redistribuir un APK combinado se debe revisar cada componente, conservar sus avisos y publicar el código fuente correspondiente conforme a sus licencias.

NUBECITA no distribuirá NSP/XCI, prod.keys, firmware ni contenido protegido. La preparación usa exclusivamente archivos que aporte el usuario.


## Pinned upstream and current implementation status

The first upstream source pin is recorded in `upstream.lock`:
- Repository: `https://github.com/igawa6/peanuts-native.git`
- Version: `0.1.11`
- Commit: `663e598b3c9381410eae6ba66be1afe7dbf587ce`

Run `bash integration/native/fetch_and_audit.sh` to fetch that exact revision and verify that the Android launcher, host, on-device packer, ARM64 rewriter, Vulkan shader builder and game-profile tree are present. The `Audit NUBECITA Native upstream` workflow performs this source audit in CI.

**This audit is not an APK integration or a successful Native build.** It deliberately does not package a second app or present placeholder output as playable. The upstream Android project currently builds its own application; combining it with Lemon requires a deliberate Gradle/manifest/JNI merge. Its own Android README also says Vulkan draw calls are not yet implemented in that upstream revision. The remaining integration work is to merge the Native launcher and host into Lemon's application module, stage the on-device packer libraries into the same APK, connect the engine selector, and validate the resulting APK on a physical Adreno device.

## Objetivo inicial: Mario Party Superstars

La revisión del commit fijado de Peanuts Native (`663e598b3c9381410eae6ba66be1afe7dbf587ce`) confirma que **el perfil de Mario Party Superstars ya existe upstream**:

- Title ID: `01006FE013472000`
- Versión registrada: `1.1.1` (`v131072`)
- Motor: NintendoWare Bezel Engine 1.55; gráficos NVN.
- Perfil: `dm/games/01006FE013472000/game.tsv` y su documentación `README.md`.

**Estado real del perfil:** la documentación describe pruebas en macOS (Apple M6), incluyendo el menú, la plaza, un tablero y dos minijuegos. También indica que no se han probado los demás tableros/modos y que la ruta Android no está validada. Que el perfil esté listado no significa que Mario Party Superstars ya funcione en Android ni en NUBECITA.

### Trabajo específico para NUBECITA

1. Importar el perfil upstream exacto, conservando su versión y avisos, sin inventar tablas de shaders ni parches.
2. Verificar que el empaquetador Android acepte este perfil y el formato de dump que selecciona el usuario.
3. Compilar y conectar el host Android ARM64/Vulkan real; primero resolver cualquier limitación del backend de dibujo Android.
4. Ejecutar preparación y arranque en un dispositivo Adreno; recoger logs y comprobar imagen, audio, controles, plaza, tablero y minijuegos.
5. Solo después de esas pruebas cambiar el estado de Android a compatible. Mientras tanto, mostrarlo como **perfil disponible / Android sin validar**, y conservar Lemon como alternativa.

No se añaden juegos, claves, firmware ni archivos extraídos al repositorio. Los paquetes de preparación se generan localmente a partir de los archivos del propio usuario.