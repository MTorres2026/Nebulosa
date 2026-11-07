# P0 — v3.7.41-gps21 (versionCode 79; el 78 fue el primer build)

> **Build 79 = fix carroza.** Corrige la deformación de la carroza del tema
> Drácula (división entera de jadx). Actualiza por encima del 78 sin perder datos
> (mismo keystore). Ver la sección "Bug de jadx corregido".

**Objetivo:** que el proyecto recuperado con jadx compile y se comporte **igual**
que el APK `gps20`. No se ha añadido ninguna función nueva ni cambiado el aspecto.

Fecha: 6-nov-2026. Compilado con AGP 8.5.2 / Gradle 8.7 / JDK 17, compileSdk 34.
Firmado v2+v3 (igual que el original) con un keystore **nuevo** (ver más abajo).

## Correcciones para que compile (todas verificadas contra el bytecode original)

### Métodos que jadx no pudo decompilar (reconstruidos desde el smali)
- `DestinosNavegacion3742.activo()` — estaba como texto sin convertir y lanzaba
  `UnsupportedOperationException`. Reconstruido: enMemoria → prefs `nav5_activo`
  con caducidad de 10 min → limpiar si caducó; null ante error.
- `RutaEvApi.leerUrl()` — el catch había quedado sin convertir. Reconstruido con
  la misma lógica (GET, timeouts, UA, Accept, cuerpo UTF-8, 2xx→devuelve,
  si no `Exception("HTTP …")`, finally desconecta y relanza).
- `RutaEvApi.buscarLugares()` — reconstruido: Photon primero; si vacío o falla,
  Nominatim; si ambos vacíos relanza la excepción de Photon si la hubo.
- `RutaEvActivity.recalcularDesdeAqui()` — jadx había duplicado la cola y dejado
  `jRound` sin asignar en la rama NaN. Reconstruido: con plan viable usa el SOC
  proyectado; si no, el SOC del OBD (si no es NaN); en caso NaN conserva el valor
  actual del seekbar. La cola se ejecuta una sola vez.

### ⚠️ Bug de jadx corregido (restaura el comportamiento original)
- `CarreteraAnimadaView.onDraw()` — **(build 79, fix carroza)** jadx perdió los
  casts a float en `getWidth() / getHeight()`, convirtiéndolo en división entera
  (= 1 en vez de ~1.73). La carroza del tema Drácula salía **estrechada/deformada**.
  Restaurado `(float) getWidth() / (float) getHeight()`; verificado en el bytecode
  final (`int-to-float` + `div-float`, igual que gps20). Barrido del resto del
  código: no hay más divisiones enteras indebidas (las de muestreo en mapas son
  intencionadas).
- `RutaEvApi.buscarCargadoresRuta()` — jadx había **invertido** la condición del
  respaldo Overpass (`!linkedHashMap.isEmpty()` cuando el bytecode exige
  `linkedHashMap.isEmpty()`). Sin corregirlo, el respaldo a Overpass saltaría
  cuando SÍ hay cargadores en vez de cuando no los hay. Corregido según el smali.
  También eliminado un bloque duplicado inalcanzable tras un `break`.

### Artefactos del descompilador (sin cambio de comportamiento)
- `this.f$0.` → referencia a la clase externa (`NavegacionEscena3741.this`,
  `CrashView3721.this`): 20 casos en clases anónimas.
- Variables acarreadas sin inicializar, inicializadas al valor de su registro en
  el bytecode: `RutaEvPlanner.optimizar` (d2=0.0), `MiniMapaRuta3741.dibujar`
  (rumbo de reserva), `AccesosSplit.entradas` (z=false), `RepostajesActivity.pintar`
  (c/arrayList), `ViajesActivity.pintar` (f=0.0, str="").
- `RutaEvApi`: `objArr = 0` → `null`; casts explícitos en bucles sobre colecciones
  raw (`Map.Entry`, `ViaCandidata`); `RutaEvPlanner` (List), `AccesosSplit`
  (Entrada, ArrayList<String>).
- `Runnable` que jadx marcaba con `throws` (no permitido por la interfaz):
  `MiniMapaRuta3741`, `FondosUsuario`, `RutaEvActivity`. Se relanza la excepción
  original sin envolverla (helper `sneaky`), como hacía el bytecode.
- `FondosUsuario`: el catch borraba el archivo parcial con el id encontrado
  (`if (id >= 0)`), no con `-1` como dejó jadx.
- `RutaEvActivity`: `resultadoPlanificar` se captura en un Runnable; se asigna
  una sola vez (variable temporal) para que sea efectivamente final.
- `AjustesActivity`: contador del bucle capturado → copia final por iteración.
- `Telefono`: multi-catch `SecurityException | RuntimeException` → `RuntimeException`
  (SecurityException ya es subclase).
- `break;` duplicados/inalcanzables eliminados: `MainActivity` (2), `ObdManager` (1).
- `RutaEvActivity`: `hora(r21)` → `hora(jRound)` (registro sin renombrar por jadx).
- `RutaEvActivity`: variable `strTrim` reasignada y capturada → copia local.
- `res/values/ids.xml`: añadido `tarjeta_split_principal` (presente en el R
  original; jadx no lo exportó). Lo usa `Principal3718.actualizarSplit`.
- `res/values/styles.xml`: valores numéricos de jadx → nombres equivalentes
  (`0x11`→center, `-2`→wrap_content, `1`→vertical, `0x1`→bold). Mismo aspecto.

## Verificaciones realizadas
- ✅ Compila (BUILD SUCCESSFUL).
- ✅ Manifest idéntico al original: 10 activities, 3 services, mismos permisos,
  mismos intent-filters (HOME/LAUNCHER), Application `CrashApp3721`.
- ✅ 47 recursos y 24 imágenes (fondos/carroza), igual que el original.
- ✅ Firma v2+v3 verificada.
- ⚠️ **Pendiente: probar en el coche/Carlinkit.** No se ha probado en dispositivo real.

## Firma (IMPORTANTE)
- El keystore original de gps20 (`CN=Nebulosa GPS Test`) **no se conservó**.
- Se generó uno nuevo: `app/keystore/nebulosa.keystore`
  - alias: `nebulosa` · contraseña (store y key): ver `keystore.properties`
    (archivo local que **no se sube al repositorio**; usar `keystore.properties.example`
    como plantilla).
  - **Guardar este archivo y la contraseña.** Sin él no se pueden publicar
    actualizaciones encima de esta v78.
- Para instalar v78 sobre gps20 hay que **desinstalar antes** la app (se pierden
  favoritos, Casa/Trabajo, recientes y ajustes). A partir de v78, las
  actualizaciones con este keystore conservan los datos.
