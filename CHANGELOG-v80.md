# v80 — v3.7.42-gps22 (versionCode 80)

Lote único (regla de sesión: no compilar por cambios pequeños; se acumulan y se
compila una sola vez). Instalable **encima** de v78/v79 sin perder datos (mismo
keystore, firma v2+v3).

Fecha: 7-nov-2026. AGP 8.5.2 / Gradle 8.7 / JDK 17, compileSdk 34.

## Novedades

### 1. Tema/fondo nuevo: «Drácula II — tras la carroza» (fondo 11)
- Fondo nuevo `fondo_dracula_ii_camino_seal.jpg` (concepto aprobado: camino de
  tierra irregular hacia un castillo lejano, niebla, luna, murciélagos; paleta
  casi monocroma inspirada en *Drácula* de 1931).
- Reutiliza el sprite trasero existente `carroza_trasera_transparente.webp`,
  ahora **centrado** en el camino (vista desde detrás, como si la siguiéramos).
- `CarreteraAnimadaView.setModoTrasero(boolean)`: en Drácula II usa el sprite
  trasero (sin galope lateral ni rayas de suelo ni polvo), centrado y a tamaño
  medio; el murciélago sigue animado por encima.
- `Tema.esDracula(int)` / `Tema.esDraculaCamino(int)`; el fondo 11 se comporta
  como Drácula a efectos de carruaje integrado (MainActivity, Principal3718,
  AjustesActivity). El Drácula original (fondo 7) **no cambia**.
- Seleccionable en Ajustes → Fondo → «Drácula II».

### 2. B5 — Borrado MANUAL de recientes (nunca automático)
- En «¿A dónde vamos?», cada reciente lleva una **✕** para quitarlo.
- Tras quitar uno (o «Borrar todo») aparece **«… · Deshacer»** durante ~4 s.
- «Borrar todo» pide confirmación; **Casa y Trabajo no se tocan**.
- Estado vacío con mensaje cuando no hay recientes.
- El autoguardado y el tope de 8 siguen **exactamente igual** que antes
  (`DestinosNavegacion3742.guardarReciente` sin cambios); solo se añaden
  `borrarReciente`, `borrarTodosRecientes`, `snapshotRecientes`,
  `restaurarRecientes` que usa la UI cuando el usuario lo pide.

### 3. P4 — Limpieza de red / privacidad
- **User-Agent único y actualizado** (`Tema.USER_AGENT =
  NebulosaCarLauncher/3.7.42-gps22 …`) en las 4 llamadas de red que antes usaban
  UAs obsoletos distintos (GpsConduccion3718, MapaRutaView, MiniMapaRuta3741,
  RutaEvApi).
- «Acerca de» ahora dice la versión real (3.7.42-gps22) y es honesto con la red:
  «sin anuncios y sin rastreo; solo usa internet para mapas, búsqueda de
  destinos y cargadores EV» (antes decía «sin conexión a internet», falso).

## Verificación
- `assembleRelease` BUILD SUCCESSFUL.
- `apksigner verify`: v2 + v3 true.
- `aapt dump badging`: versionCode 80, versionName 3.7.42-gps22.
- Recurso `drawable/fondo_dracula_ii_camino_seal` presente en el APK.
- Bytecode: `onDraw` conserva `div-float` (fix de proporción de la carroza de
  v79 intacto); `setModoTrasero` y `Tema.esDraculaCamino` presentes.

## Sin cambios (reglas de oro)
- `applicationId`, prefs `nebulosa_prefs` y claves existentes intactas.
- Clases declaradas en el manifest sin renombrar.
- Escena de conducción y ocultación de botones <15 km/h sin tocar.
- Tráfico decorativo sigue ON por defecto (el toggle llegará en P2).
