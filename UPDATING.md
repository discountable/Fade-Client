# Cómo actualizar Fade a una versión nueva de Minecraft

## Por qué Fade se queda en una versión vieja

Fade **no incluye Minecraft**. Al pulsar *Launch*:

1. `core/game/GameLoader.kt` extrae las librerías nativas (`libminecraftpe.so`, `libfmod.so`, …) del Minecraft
   **instalado en el móvil** y las carga dentro del proceso de Fade.
2. `core/game/FadeMinecraftActivity.kt` arranca el juego usando `com.mojang.minecraftpe.MainActivity`.

Esa `MainActivity` (y FMOD, Xbox Live, HttpClient, PlayFab…) **no viene del móvil**: es una copia del código Java
de Mojang que vive en el módulo `minecraft/` (sacada en su día de Xelo). `libminecraftpe.so` llama a ese código por
JNI. Cuando Mojang publica una versión nueva:

| Qué cambia en Minecraft | Qué pasa en Fade | Dónde se arregla |
|---|---|---|
| Añade una clase Java nueva | `ClassNotFoundException` / `NoClassDefFoundError` al iniciar | `minecraft/src/main/java` |
| Añade o cambia un método (sobre todo en `MainActivity`) | `NoSuchMethodError` o `JNI DETECTED ERROR` y cierre | `minecraft/src/main/java` |
| Cambia de versión de `games-activity` | Cierre en `GameActivity_onCreate` o pantalla negra | `minecraft/build.gradle.kts` |
| Añade una `.so` nueva | `dlopen failed: library "libX.so" not found` | Normalmente nada: `GameLoader` la carga sola; si no, añádela a `preload` |

El launcher (la interfaz) **no depende** de la versión de Minecraft: solo hay que actualizar la capa Java.

> Los hooks nativos de `app/src/main/cpp/pairipcore` (telemetría, timer, auto-sprint, zoom, logo) **hoy no están
> activos** (ver el final de este documento), así que tampoco bloquean la actualización.

## Paso a paso

### 1. Instala la versión nueva y saca sus APK

Instala la versión nueva de Minecraft desde la Play Store en tu móvil y, con depuración USB activada:

```bash
adb shell pm path com.mojang.minecraftpe
```

Saldrán varias rutas (`base.apk` y los `split_config.*.apk`). Descárgalas todas a una carpeta:

```bash
mkdir -p apks && for p in $(adb shell pm path com.mojang.minecraftpe | sed 's/package://'); do adb pull "$p" apks/; done
```

> Usa solo los APK de **tu** copia comprada de Minecraft y no los subas al repositorio (son de Mojang).

### 2. Ejecuta el comprobador

```bash
gradle :minecraft:compileReleaseJavaWithJavac
```

```bash
python3 tools/mc_update_check.py --apk-dir apks/ --out update-report.md
```

Necesita Java y el Android SDK (`ANDROID_HOME` o `sdk.dir` en `local.properties`). El informe dice:

- la versión de Minecraft del APK,
- si hay que cambiar `games-activity`,
- **qué clases faltan** en `minecraft/src/main/java`,
- **qué métodos y campos faltan** en las clases que ya existen (primero `MainActivity`, marcando los `native`),
- si las firmas nativas de `HookManager.cpp` siguen encontrándose en la `libminecraftpe.so` nueva.

### 3. Aplica los cambios

Hay dos caminos; el primero es el más rápido:

**A. Copiar de un proyecto que ya lo actualizó.** El módulo `minecraft/` salió de Xelo. Si Xelo (o otro launcher
de código abierto que cargue Minecraft en su propio proceso, como LeviLauncher, `LiteLDev/LeviLaunchroid`, LGPL-3.0)
ya publicó soporte para la versión nueva, compara sus archivos Java con los de `minecraft/`, cópialos respetando su
licencia y vuelve a ejecutar el comprobador hasta que no falte nada.

**B. Hacerlo tú con jadx.** Decompila el APK:

```bash
jadx -d mc_src apks/base.apk
```

y, guiándote por el informe:

1. **games-activity**: cambia la versión en `minecraft/build.gradle.kts`
   (`api("androidx.games:games-activity:X.Y.Z")`) por la que indica el informe.
2. **Clases nuevas**: copia cada clase de `mc_src/sources/<paquete>/` a `minecraft/src/main/java/<paquete>/`.
   Si importan librerías que el módulo no tiene, añade la dependencia en `minecraft/build.gradle.kts`.
3. **Métodos nuevos**: añádelos a la clase correspondiente copiándolos de `mc_src`. Los métodos `native` basta con
   declararlos (`native void nombre(...);`). No cambies `FadeMinecraftActivity`: hereda de `MainActivity` y sigue
   funcionando mientras la firma de `onCreate`, `onResume`, `tick` y `dispatchTouchEvent` no cambie.
4. Repite el comprobador hasta que el veredicto diga *Nothing to change on the Java side*.

### 4. Compila y prueba

```bash
gradle assembleDebug
```

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Lanza el juego desde Fade y mira el log si se cierra:

```bash
adb logcat -s FadeGameLoader FadeMinecraft AndroidRuntime DEBUG
```

Cuando el juego arranca, Fade guarda esa versión como verificada y la tarjeta **Compatibility** de *Overview* pasa
de "New version detected" (ámbar) a "Works with Fade" (verde).

### 5. Publica

Sube los cambios y crea un tag (`git tag v0.5.0 && git push --tags`): el workflow `.github/workflows/build.yml`
compila el APK y lo publica como Release.

## Errores típicos

| Log | Causa | Solución |
|---|---|---|
| `NoSuchMethodError: no non-static method "Lcom/mojang/minecraftpe/MainActivity;.xxx(...)"` | Falta un método Java | Paso 3B.3 |
| `ClassNotFoundException: com.mojang...` / `com.microsoft...` | Falta una clase | Paso 3B.2 |
| `No implementation found for native ...` | Fade declara un método `native` que el juego ya no registra con ese nombre | Renómbralo como en `mc_src` |
| `dlopen failed: library "libX.so" not found` | Dependencia nativa nueva | Añádela a `preload` en `GameLoader.kt` |
| `Minecraft X has no libminecraftpe.so for arm64-v8a` | La versión instalada no trae librerías para la ABI | Instala Minecraft desde la Play Store (no un APK de otra arquitectura) |

## Herramientas de compilación (opcional)

El proyecto usa AGP 8.7.3, Gradle 8.9–8.14, Kotlin 1.9.24 y Compose BOM 2024.06. Funcionan; actualizar a Kotlin 2.x
obliga a cambiar `composeOptions` por el plugin `org.jetbrains.kotlin.plugin.compose`. No es necesario para soportar
versiones nuevas de Minecraft.

## Estado de los hooks nativos

- `pl::hook::pl_hook` (`app/src/main/cpp/preloader/src/pl/Preloader.cpp`) es un *stub*: registra el hook en el log
  pero no modifica nada.
- `ExecuteProgram()` solo llama a `hookTimer()`, `setupHooks()` y `patchMinecraftLogo()` la **segunda** vez que se
  ejecuta `JNI_OnLoad`, y `libpairipcore.so` se carga una sola vez, así que no se llaman nunca.
- `pl_resolve_signature` solo entiende patrones de bytes. Los nombres de símbolo (`_ZN11LocalPlayer4tickEv`) se
  convierten en un comodín y devuelven el inicio de la librería, no la función. Las librerías de Minecraft vienen sin
  símbolos, así que esos hooks necesitarían patrones de bytes.

Para activarlos haría falta un backend real (el proyecto ya incluye ShadowHook: `shadowhook_hook_func_addr`) y
patrones de bytes nuevos para cada versión; el comprobador indica cuáles siguen encontrándose.
