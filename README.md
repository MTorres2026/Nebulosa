# Nebulosa

**v87 (versionCode 87 / 3.8.0-gps24):** pantalla principal dividida: accesos directos 3×2 + cuadro de batería manual con registro (izquierda arriba), música debajo, coche a la derecha. Ver `CHANGELOG-v87.md`.

**v86 (versionCode 86 / 3.7.43-gps23):** favoritas en barra superior, botón Mapas con elección completo/dividido, navegación general dividida con maniobras grandes y anillo ECO/HIGH. — Código fuente recuperado

> **Estado (7-nov-2026):** el proyecto **compila** y genera un APK firmado
> (v3.7.42-gps22, versionCode 85). Ver `CHANGELOG-P0.md` (recuperación + fix
> carroza), `CHANGELOG-v80.md` (Drácula II + borrado manual de recientes +
> limpieza de red/privacidad) y `CHANGELOG-PENDIENTE.md` (v85: planificador EV
> calibrable, incertidumbre y plan B; v84: P3 eficiencia —
> bucle de dibujo limitado, HUD cacheado, GPS por contexto — + coche centrado
> en su carril; v83: P2 seguridad en marcha — bloqueo por movimiento, dictado
> por voz, tráfico decorativo — sobre v82 que restauró Drácula II/B5/P4 +
> sprites sin halo + P1 datos EV reales). Pendiente de probar en el coche.

Código fuente de **Nebulosa** (launcher para coche), recuperado del APK
`Nebulosa-gps20.APK.zip` mediante descompilación con **jadx 1.5.6**.

- **Paquete:** `com.nebulosa.carlauncher`
- **Versión:** `3.7.40-gps20` (versionCode 77)
- **SDK:** mínimo 24 (Android 7.0), objetivo 34 (Android 14)
- **Dependencias externas:** ninguna (solo SDK de Android)
- **Contenido:** 48 clases Java (~22.000 líneas), 52 archivos de recursos, AndroidManifest

## ⚠️ Importante: es código descompilado, no el proyecto original

El APK no contiene el proyecto original, así que ten en cuenta:

1. **Los comentarios se perdieron** (no se guardan en el APK).
2. Los nombres de clases, métodos y campos son los originales (el código no
   estaba ofuscado), pero algunos nombres de **variables locales** pueden
   haber sido regenerados por el descompilador.
3. Las clases con nombres como `MainActivity$$ExternalSyntheticLambda0` son
   artefactos del compilador (lambdas); se incluyen porque el código las usa.
4. `R.java` no se incluye: Android lo regenera automáticamente al compilar.
5. Puede necesitar **pequeños ajustes** para volver a compilar (es raro que
   código descompilado compile al 100% sin tocar nada).
6. **Firma:** el keystore original NO se puede recuperar del APK. Para
   publicar una actualización sobre la app ya instalada necesitas el
   `.keystore`/`.jks` original; si no lo tienes, habrá que desinstalar y
   reinstalar (se pierden los datos de la app).

## Estructura

```
Nebulosa-fuente/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/nebulosa/carlauncher/   ← 48 clases Java
│       └── res/                             ← layouts, drawables, fondos, valores
├── build.gradle
├── settings.gradle
└── gradle.properties
```

## Cómo abrirlo

1. Abre **Android Studio** → *Open* → selecciona la carpeta `Nebulosa-fuente`.
2. Deja que Gradle sincronice (Android Studio descarga Gradle y el plugin
   AGP 8.5.2 automáticamente; requiere JDK 17, incluido en Android Studio).
3. Compila con *Build → Make Project*.

## Clases principales

| Clase | Función |
|---|---|
| `MainActivity` | Pantalla principal del launcher |
| `ObdActivity` / `ObdManager` | Diagnóstico OBD-II por Bluetooth |
| `RutaEvActivity` / `RutaEvPlanner` / `RutaEvApi` | Planificación de rutas EV |
| `NavegacionEscena3741` / `VozNavegacion3742` / `DestinosNavegacion3742` | Navegación GPS y voz |
| `GpsConduccion3718` / `PantallaConduccionView` / `CarreteraAnimadaView` | Pantalla de conducción |
| `RepostajesActivity` / `ViajesActivity` | Registro de repostajes y viajes |
| `AppsActivity` / `WidgetsActivity` / `AjustesActivity` | Apps, widgets y ajustes |
| `Telefono` / `LlamadasTelegram` / `ControlMusica` / `ServicioMusica` | Teléfono y multimedia |
| `Tema` / `FondoNebulosaView` / `FondosUsuario` | Temas y fondos |
