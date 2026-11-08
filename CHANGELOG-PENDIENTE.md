# Lote v90 (versionCode 90) — PENDIENTE DE PROBAR EN EL COCHE

## v90 · El GPS de verdad (Waze/Maps/Magic Earth) a la derecha
Reporte del usuario (v89): *«No es lo que quiero. Pensaba que podría tener el GPS
(Waze o el que sea) en la derecha, el de todas la vida, no uno del juguete»*.
El mapa propio de Nebulosa no vale: tiene que ser la app de navegación real.

- **Nuevo modo «Nebulosa + GPS real a la derecha»** en el diálogo del botón
  Mapas (y en `nav_mapas_modo = 3`). Ya no dibuja nuestro mapa: pide a Android
  una **ventana dividida de verdad** (`SplitGps`): el panel de instrucciones de
  Nebulosa como ventana primaria (izquierda) y la app de mapas del coche en la
  otra mitad, con su mapa, su zoom, su voz y sus botones.
  - Intento 1: `ActivityOptions.setLaunchWindowingMode` (API oculta, por
    reflexión) con `FLAG_ACTIVITY_LAUNCH_ADJACENT`.
  - Intento 2: ventanas libres con `setLaunchBounds` (42 % izquierda / 58 %
    derecha de la pantalla).
- **La app de mapas es la de siempre**: la elegida en Ajustes → App de
  navegación; si no hay ninguna, Google Maps, Waze, Magic Earth, OsmAnd o Sygic.
- **Si el equipo no permite dos ventanas**, el panel no se queda a medias ni en
  negro: detecta `isInMultiWindowMode() == false` a los 800 ms y ofrece
  - abrir esa app a pantalla completa,
  - **meterla dentro de Nebulosa** con `ActivityView` (Android 11 o superior,
    experimental: la app se dibuja en la mitad derecha de esta pantalla),
  - volver al mapa propio,
  - o seguir solo con las instrucciones.
- `NavegacionGeneralActivity` admite ahora `solo_panel` (sin mapa propio, panel a
  todo el ancho de su ventana) y `gps_embebido` (`ActivityView`). Se quita
  `screenOrientation="landscape"` de esa actividad para que Android la deje
  redimensionar en pantalla dividida.
- El mapa propio sigue disponible como tercera opción del diálogo, con la cámara
  tipo navegador de la v89.

# Lote v89 (versionCode 89) — PENDIENTE DE PROBAR EN EL COCHE

## v89 · Cámara de navegación tipo Waze/Google Maps
Reporte del usuario con captura (v88): *«Pensaba que el GPS sería como Maps o
Waze, con la flecha de cerca en la carretera, no tan lejos»*. La vista seguía
mostrando demasiado mapa alrededor del coche y una flecha pequeña.

- **Mapa girado al rumbo** (`MapaRutaView.rotarMapa`): el mapa se dibuja en un
  `Canvas` rotado `-rumbo` alrededor del coche, así la carretera por la que se
  circula queda **hacia arriba**, como en un navegador. Al arrastrar/pellizcar
  (o fuera de la navegación) vuelve a verse con el norte arriba.
- **Coche abajo**: la cámara lo coloca al **72 %** de la altura (antes 66 %), de
  modo que se ve más carretera por delante que a la espalda.
- **Zoom de navegación real**: `ZOOM_NAV = 17` (calle). Antes se usaba
  `max(zoom, 16)`, que dejaba el mapa en una vista casi general. Ahora, mientras
  se sigue al coche y el usuario no haya hecho zoom a mano, **cada actualización
  del GPS vuelve a fijar el zoom 17** (antes se quedaba corto).
- **Flecha más grande y quieta**: chevron de 27dp (antes 18dp) con halo; si el
  mapa va girado, apunta siempre hacia arriba.
- **Brújula «N»** en la esquina del mapa para saber dónde queda el norte.
- **Botones «+» / «−»** sobre el mapa (48dp) para cambiar el zoom con el dedo
  gordo; el zoom manual se respeta hasta que se pulsa «Vamos» o «Centrar», que
  devuelven la cámara de navegación (`iniciarNavegacion`/`centrarEnCoche`).
- **Teselas extra al girar**: `dibujarTeselas` pide un margen igual a la mitad de
  la diferencia entre la diagonal y el lado corto, para que no aparezcan huecos
  en las esquinas al rotar.

# Firma estable (a partir de la v88 de este lote)

- El APK ya **no se firma con la clave de depuración**: se firma con un keystore
  propio (`nebulosa`) que el CI guarda en la etiqueta git `nebulosa-signing` y
  reutiliza en cada compilación (`keystore.properties` → `signingConfigs.release`
  en `app/build.gradle`). Consecuencia: a partir de esta versión, **las
  actualizaciones se instalan encima** sin desinstalar; solo hay que desinstalar
  **una vez** si se venía de un APK firmado con debug.
- El CI compila `assembleRelease` (sin `debuggable`) y publica el APK en la
  Release `vNN` y en la etiqueta `apk-vNN`.

# Lote v88 (versionCode 88) — PENDIENTE DE PROBAR EN EL COCHE

## v88 · El mapa de la vista dividida sigue al coche con flecha y botón «Vamos»
Reporte del usuario con captura: *«No veo el GPS cercano con la flecha, solo esa
línea en el mapa. Tampoco hay un botón de inicio de navegación o de "vamos"»*.

- **El mapa ya no se queda en vista general.** Causa raíz: cualquier toque en el
  mapa generaba `ACTION_MOVE` y `seguirCoche` pasaba a `false` para siempre, así
  que el mapa se quedaba con la ruta completa (343 km) y el coche era un punto
  diminuto. Ahora solo un **arrastre real** (`onScroll`) o un **pinch**
  (`onScale`) sueltan el seguimiento; un toque normal no lo desengancha.
- **Seguimiento real de navegación:** al aparecer una ruta (o al cambiar de
  destino) el mapa se pega al coche a **zoom 16**, con el coche en el tercio
  inferior de la pantalla para ver más carretera por delante.
- **Flecha de rumbo** en lugar del punto: chevron blanco con relleno del color de
  acento, halo y sombra, girado según el rumbo del `Location` (o calculado entre
  dos posiciones si el GPS no da `bearing`). `MapaRutaView.dibujarFlechaCoche()`.
- **Botón «Vamos»** (`btn_nav_vamos`, grande y siempre visible):
  - sin destino → abre la búsqueda («Elegir destino»);
  - con destino y mapa suelto → arranca el seguimiento a zoom de navegación;
  - en ruta → «En ruta · centrar» (reengancha el mapa);
  - GPS apagado → «Encender GPS».
- **Botonera fija abajo** (ya no hay que desplazar el panel para encontrarla):
  `Vamos` / `Destino` / `Centrar` / `Salir` / `Abrir GPS completo` (+ `Encender
  GPS` cuando procede). El panel superior se reduce (maniobra 140 dp) para que
  todo entre en pantallas de coche de 714 px.
- Nuevos métodos en `MapaRutaView`: `iniciarNavegacion()`, `siguiendo()`.
- Versión: versionCode 88 / 3.7.45-gps25. Release `v88` con el APK adjunto.

# Lote v87 (versionCode 87) — PENDIENTE DE COMPILAR

## v87 · «Pantalla dividida / Compartir pantalla con el GPS» ya no se queda en negro
Reporte del usuario: *«El botón de GPS, después de elegir pantalla compartida no
hace nada, se queda en negro»* (probado en móvil con Google Maps; en el coche
tiene Waze, Google Maps y Magic Earth).

- **Vista dividida rehecha con la técnica del planificador EV** (petición del
  usuario: *«¿por qué no utilizas la técnica del planificador EV? Ahí se ve un
  mapa a la derecha y instrucciones a la izquierda sin problema»*). Antes todo
  se dibujaba con `Canvas` dentro de la escena y, si la escena no llegaba a
  pintar (excepción, GPS apagado, mapa en «Oculto»…), la ventana se quedaba en
  negro. Ahora:
  - **Nuevo layout `activity_navegacion_general.xml`**, gemelo de
    `activity_ruta_ev.xml`: `ScrollView` con tarjeta a la izquierda y
    `MapaRutaView` (el mapa OSM real del planificador, con arrastre, zoom y
    teselas cacheadas) a la derecha.
  - **Panel izquierdo nativo**: nombre del destino, diagrama grande de maniobra
    (`ManiobraGrande3746` en una vista propia), distancia en grande, instrucción,
    «Después: …», resumen (restante · minutos · hora de llegada) y estado del
    GPS. Nada de eso puede “no dibujarse”.
  - **`MapaRutaView` gana un modo navegación**: `setRutaNavegacion(ruta, mi
    posición, destino)`, `setAcento()` y `centrarEnCoche()`. Sigue al coche a
    zoom 15; si el usuario arrastra el mapa deja de seguirlo y el botón
    **«Centrar coche»** lo vuelve a enganchar. Si aún no hay posición, encaja la
    ruta completa como el planificador. Dibuja la ruta activa y el destino «B».
  - **La escena (`NavegacionEscena3741`) se sigue usando, pero solo como motor**:
    GPS, cálculo/recalculo de ruta, voz y búsqueda de destino (`buscarDestino()`).
    Se engancha a una vista ancla invisible de 1×1 px para que su bucle siga
    vivo; no se dibuja nada de ella.
  - **Botones**: Destino, Centrar coche, **GPS/Encender GPS** (aparece solo si el
    GPS está apagado), Abrir GPS completo y Salir.
  - Refresco del panel cada 700 ms y en cada fix de posición; `onDestroy` cierra
    la escena sin propagar errores.
- **«Abrir GPS completo» nunca falla en silencio.** Prueba la app de navegación
  elegida en Ajustes y, si no, Google Maps, Waze, **Magic Earth**, OsmAnd y
  Sygic; luego `geo:` y finalmente un selector. Si no hay nada, diálogo claro.
- **Botón general «Mapas».** Nuevo `MainActivity.abrirNavegacionDividida()` con
  `try/catch`: si el equipo no puede abrir la vista dividida, avisa y abre el
  GPS a pantalla completa en vez de no hacer nada.
- **Planificador EV → «Compartir pantalla con el GPS».** Ya no impone Waze:
  usa la app elegida en Ajustes y, si no está, Magic Earth o Google Maps
  (antes, sin Waze, abría un aviso de «instala Waze»). El diálogo de respaldo
  lista **todas** las apps de navegación instaladas y permite abrir OSM.
- **Lanzamiento externo blindado (`lanzarExterno`).** Solo añade
  `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_LAUNCH_ADJACENT` cuando se pide
  compartir pantalla; si Android no respeta el «al lado» se reintenta a pantalla
  completa y, si tampoco, se avisa con un Toast. Antes podía no ocurrir nada.
  Además se avisa cuando el equipo no está en pantalla dividida (Android ignora
  `LAUNCH_ADJACENT` fuera de multi-ventana).
- **Visibilidad de paquetes (Android 11+).** `<queries>` incluye ahora
  `com.generalmagic.magicearth`, `net.osmand(.plus)` y `com.sygic.aura`, para
  que `getLaunchIntentForPackage()` no devuelva `null` con esas apps.
- **APK v87 generado y verificado** (`Nebulosa-v87-gps24.apk`, 8,2 MB):
  package `com.nebulosa.carlauncher`, versionCode 87 / 3.7.44-gps24,
  minSdk 24 / target 34, firmado v2 (clave de depuración).
  Nuevo `.github/workflows/apk.yml`: compila con Gradle 8.7 + JDK 17 y publica
  el APK en la etiqueta `apk-v87` y como artefacto de Actions. Se lanza a mano
  (workflow_dispatch) para no recompilar en cada commit.
- Versión: versionCode 87 / 3.7.44-gps24. Sin cambios de datos.

# Lote v86 (versionCode 86) — COMPILADO (8-nov-2026)

## v86 · Favoritas arriba, Mapas completo/dividido, maniobras grandes y ECO/HIGH
- **Barra superior de favoritas:** fila horizontal arriba a la derecha-centro,
  máximo 4 apps + “+”, iconos 40 dp, sin título ni pista. Mantiene almacenamiento
  `Favoritos`, pulsación larga para quitar y “+” para añadir.
- **Botón general “Mapas”:** al pulsar pregunta “GPS pantalla completa” o
  “Nebulosa dividido: mapa + instrucciones”. Opción “Recordar elección”; mantener
  pulsado el botón Mapas borra la preferencia. No toca el botón EV/ABRP.
- **Navegación general dividida:** nueva `NavegacionGeneralActivity` reutiliza
  `NavegacionEscena3741`: panel izquierdo con maniobra grande, distancia,
  instrucciones y progreso; mapa a la derecha. Botones “Abrir GPS completo” y
  “Salir”. GPS propio en la actividad, voz y búsqueda de destino heredadas.
- **Maniobras grandes tipo iGO/Here WeGo:** `ManiobraGrande3746` dibuja rotondas
  con salida, bifurcaciones/desvíos, giros, cambio de sentido, llegada y recto.
  Usa códigos OSRM y `maniobraExit`; fallback genérico si faltan datos.
- **Anillo de velocidad:** `GaugeView` colorea el primer tercio como **ECO** y
  etiqueta la zona roja como **HIGH**, compatible km/h/mph y temas.
- APK: `Nebulosa-v86-gps23.apk`, versionCode 86 / 3.7.43-gps23, firma v2+v3 con
  el mismo certificado de v85. Imágenes fuente 25/25 sin cambios.

# Lote v86 — COMPILADO (8-nov-2026) · histórico de peticiones

## Anillo de velocidad: ECO / HIGH (IMPLEMENTADO en v86)
- En `GaugeView` / `gauge_vel`: colorear el **primer tercio** del anillo y
  etiquetarlo **“ECO”**; en la **zona roja** existente etiquetar **“HIGH”**.
- ECO = primer tercio del rango (km/h o mph). HIGH = desde `zonaRoja` actual.
- No tapar valor central/unidad; compatible claro/Drácula/noche. No compilar ahora.
- Nota: `/home/user/Nebulosa-PENDIENTE-v86-anillo-velocidad-eco-high.md`.

## Botón GENERAL “Mapas”/GPS + vista de cruces/maniobras grandes (IMPLEMENTADO en v86)
- **No es el botón EV/ABRP.** Es el primer botón del dock: “Mapas”, que llama
  a `abrirMapas()` y abre la app GPS/mapas a pantalla completa.
- Confirmado: al pulsar “Mapas” debe **dejar elegir** entre “GPS pantalla
  completa” y “Nebulosa dividido” (mapa derecha + panel izquierdo). Opcional:
  recordar elección / ajuste. Dentro de dividido, botón “Abrir GPS completo”.
- Maniobras tipo **iGO/Here WeGo**: dibujo grande y anticipado de rotondas con
  salida correcta, bifurcaciones/desvíos con carretera principal y rama,
  carriles si hay datos, incorporaciones/salidas, giros, cambio de sentido.
  Reutilizar códigos OSRM de `GpsConduccion3718`; aprovechar intersections/
  bearings/lanes si existen; fallback genérico si faltan datos.
- No compilar ahora. Nota completa:
  `/home/user/Nebulosa-PENDIENTE-v86-navegador-split.md`.

## Barra superior de apps favoritas (IMPLEMENTADO en v86)
- El usuario pidió mover los accesos directos de apps favoritas desde la
  tarjeta cuadrada derecha (`panel_fav_der` / `fav_grid_der`) a una **fila
  horizontal alargada arriba**, centrada pero tirando hacia la derecha.
- Diseño acordado: **máximo 5 huecos = 4 apps + botón “+”**, iconos 40–44 dp,
  altura 56–64 dp, sin título ni pista, fondo redondeado suave. Mantener
  pulsado para editar/quitar; “+” abre añadir favorita. No cambiar datos de
  `Favoritos`. Evitar solape con la pastilla de giro/navegación activa.
- **No hacer ahora ni compilar.** Esperar a acumular más cambios.
- Nota completa: `/home/user/Nebulosa-PENDIENTE-v86-favoritas.md`.

# Lote v85 (versionCode 85) — COMPILADO y entregado (7-nov-2026)

## v85 · Planificador EV: calibración real, incertidumbre y plan B
- **Calibración con viaje real.** Nuevo botón «Calibrar consumo con un viaje
  real». Pide consumo medio (kWh/100 km), velocidad media y temperatura, y
  convierte ese dato en consumo de referencia a 100 km/h usando el modelo de
  velocidad/temperatura. No toma una media mixta como si fuera autopista.
- **Consumo observado visible.** Se muestra el dato reciente del usuario
  (18 kWh/100 km, mixto) y el acumulado (20,8 kWh/100 km) como contexto; la
  referencia solo cambia cuando se calibra con un viaje representativo.
- **Banda de incertidumbre ±15%.** El resumen muestra energía central y rango.
  Nuevo ajuste «Plan conservador» (ON por defecto): calcula las paradas con
  +15% de energía, sin ocultar la estimación central.
- **Plan B por parada.** Cada parada muestra hasta 2 cargadores alternativos
  cercanos (nombre, potencia y distancia a la parada). Se recuerda que OSM no
  confirma estado en vivo: verificar en app del operador/Electromaps.
- **Sin regresiones.** Se restauró la base v84 tras detectar otra reversión del
  workspace; v84 (P3 + centrado), P2, Drácula II, P1 y los 25 recursos de
  imagen originales quedan verificados. Firma v2+v3, versionCode 85.
- APK: `Nebulosa-v85-gps22.apk`.

# Lote v84 (versionCode 84) — COMPILADO y entregado (7-nov-2026)

## v84 · P3 — Eficiencia (C1, C2, C3) + coche centrado en su carril
- **Coche centrado en su carril (petición del usuario).** En
  `PantallaConduccionView.onDraw` el coche ya no va a un 0.60 fijo del ancho
  (que lo pegaba al borde derecho de la calzada); ahora se sitúa en
  `roadX(0.75, t, ancho)`, el centro del carril derecho a la altura del coche.
  Sigue centrado también en las curvas.
- **C1 · Bucle de dibujo limitado.** `doFrame` ya no repinta a 60 fps siempre:
  ~30 fps en marcha, ~2 fps parado (y ~10 fps si hubo un toque reciente, para
  que la transición de botones se vea fluida). Los eventos (setDatos, toques,
  temporizadores de la navegación) siguen repintando al instante vía
  `invalidate()`. Nuevo campo `ultimoDibujo3743`. Menos CPU con el coche parado.
- **C2 · Textos del HUD cacheados.** La velocidad y el límite solo se
  reformatean en `setDatos` cuando cambia el valor, no en cada fotograma
  (`txtVelocidadHud`, `txtLimiteHud`). Se eliminan llamadas `dp()` huérfanas y
  el cálculo de temperatura del HUD que nunca se dibujaba (resto del
  descompilador).
- **C3 · GPS por contexto.** Nuevo `ajustarRitmoGps()`: el GPS va a 250 ms solo
  cuando la pantalla de conducción está visible y el coche se mueve; en la
  pantalla principal o parado baja a 1000 ms / 5 m. El listener solo se
  re-registra cuando cambia el contexto (campo `gpsRapidoActivo`).
- **C4 omitido** (recomprimir imágenes: arriesga los sprites ya aprobados).
- **No se toca** el ocultado de botones por debajo de 15 km/h (intencional).
- Sin regresiones: P2 (B1/B2/B4), Drácula II, B5, P4, P1 y las 25 imágenes
  idénticas byte a byte a v83 (CRC). Firma v2+v3, versionCode 84.
- APK: `Nebulosa-v84-gps22.apk`.

# Lote v83 (versionCode 83) — COMPILADO y entregado (7-nov-2026)

## v83 · P2 — Seguridad y usabilidad en marcha (B1, B2, B4)
- **B1 · Bloqueo por movimiento.** Nuevo punto único `enMarcha()` en
  `NavegacionEscena3741` (umbral ~5 km/h con histéresis: entra ≥6, sale ≤4).
  `buscarDestino()` en marcha abre un diálogo simplificado SIN teclado ni
  EditText: Casa y Trabajo grandes (64 dp, 18 sp), hasta 4 recientes grandes y
  botón de micrófono. Con el coche parado, el diálogo completo de siempre.
  `MainActivity.actualizarInterfaz` mantiene la velocidad de la escena al día.
- **B2 · Dictado por voz.** `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` en
  español (es-ES). Se comprueba con `resolveActivity` que exista reconocedor;
  si no lo hay, se oculta el micrófono y se muestra «Detén el coche para
  escribir». El resultado se reenvía vía `MainActivity.onActivityResult`
  (código 7416) → busca el lugar y muestra resultados en botones grandes.
- **B4 · Tráfico decorativo.** Nuevo interruptor en Ajustes «Tráfico decorativo
  en la pantalla de conducción», **ON por defecto** (decisión del usuario).
  Si se desactiva, `trafico()` no se dibuja; el resto de la escena no cambia.
  Clave nueva `trafico_decorativo_v1`.
- **B3 omitido** (el usuario rechazó el rediseño de botones). **B5 ya estaba.**
- **No se toca** el ocultado de botones por debajo de 15 km/h (intencional).
- Sin regresiones: Drácula II, B5, P4, P1 y los 7 sprites limpios verificados
  en el DEX/recursos. Firma v2+v3, versionCode 83.
- APK: `Nebulosa-v83-gps22.apk`.

## v82 · (incluido en v83) Corrección: restaurado el contenido de v80 que se había perdido
- Al compilar v81 se detectó que el fuente de trabajo había retrocedido a una
  base anterior a v80: faltaban **Drácula II (fondo 11)**, **B5 (borrado manual
  de recientes)** y **P4 (User-Agent único)**. El usuario lo reportó
  («no implementaste Drácula 2»).
- Restaurado desde `Nebulosa-fuente-v80.zip` (fuente authoritative de v80):
  - `Tema`: FONDO_DRACULA_II=11, FONDOS/NOMBRES_FONDO con «Drácula II»,
    esDracula/esDraculaCamino, USER_AGENT, mapeo del fondo 11.
  - `MainActivity`: wiring Drácula II (setModoTrasero, geometría trasera
    560×554, gravity 81, bottomMargin −20) + escena integrada.
  - `CarreteraAnimadaView`: modo trasero + sprite carroza_trasera_transparente.
  - `NavegacionEscena3741`: B5 (✕ por fila, Borrar todo, Deshacer 4 s).
  - `AjustesActivity`: esDracula + Acerca de v80.
  - `GpsConduccion3718`, `MapaRutaView`, `MiniMapaRuta3741`, `RutaEvApi`,
    `DestinosNavegacion3742`, `Principal3718`: USER_AGENT (P4).
  - Recurso `fondo_dracula_ii_camino_seal.jpg`.
- P1 (A1–A8) y los 7 sprites limpios se reaplicaron/conservaron intactos.
- Verificado en el DEX: esDraculaCamino/setModoTrasero, borrarReciente,
  USER_AGENT, EstadoBateriaEv, tipo_vehiculo_v1, escanearPidsSoportados,
  neumaticosDisponibles, modoTrasero. 16 jpgs (fondo Drácula II presente),
  7 sprites limpios (CRC coincide), firma v2+v3, versionCode 82.
- APK: `Nebulosa-v82-gps22.apk`. Instala encima de v80/v81 sin perder datos.

## v81 · (incluido en v82) arreglo de sprites + P1 datos EV reales
APK previo: `Nebulosa-v81-gps22.apk` (le faltaba el contenido v80; usar v82).

## P1 — Datos reales de vehículo eléctrico (A1–A8)

### A1 · Batería y autonomía reales en pantalla principal
- Prioridad: SOC real por OBD (PID 015B válido, no demo) → estimación por ancla
  manual persistida (prefijo "~") → "--" si no hay ningún dato.
- El ancla manual del planificador EV («Batería actual») ahora se persiste en
  claves nuevas (`ev_soc_ancla_pct`, `ev_soc_ancla_m_total`, `ev_soc_ancla_ts`);
  la estimación descuenta los km recorridos desde el ancla con la capacidad y
  el consumo de referencia configurados. Antes el ancla era solo memoria RAM.
- Autonomía = SOC × capacidad / consumo; respeta km/mi. Etiquetas «Batería» /
  «Autonomía». En combustión la etiqueta pasa a «Combustible» (antes decía
  «Batería EV» incluso para litros, corregido).
- Nueva clase `EstadoBateriaEv.java`; nunca usa datos de demo.

### A2 · Tipo de vehículo en Ajustes
- Nuevo ajuste «Tipo de vehículo»: Eléctrico (por defecto) / Combustión
  (clave nueva `tipo_vehiculo_v1`).
- En eléctrico: fuera widgets RPM y Refrigerante, fuera gauges térmicos de la
  pantalla OBD, fuera carga/mariposa/MAP/MAF/admisión del widget Voltaje (se
  sustituyen por batería/autonomía/capacidad/consumo), fuera PIDs térmicos y de
  combustible en la rotación OBD, y oculto el ajuste de Depósito (litros).
- En combustión: comportamiento anterior intacto.

### A3 · Diagnóstico de PIDs soportados
- Al conectar: escaneo de máscaras 0100/0120/0140/0160; solo se piden PIDs
  soportados (si el adaptador no responde al escaneo, comportamiento anterior).
- Resultado guardado en `obd_pids_soportados_v1` y visible en OBD →
  «Diagnóstico de PIDs soportados» (✓/✗ por PID).
- Lista de extensión configurable (`obd_pids_extra_v1`, CSV de códigos 01XX):
  se piden en rotación y se muestra la respuesta cruda, sin decodificar.
- NO se inventa ningún PID propietario de BYD.

### A4 · Neumáticos solo con datos reales
- La fila de presiones y el botón «Neumáticos» de la pantalla de conducción se
  ocultan si no hay presión real por OBD (conectado y no demo). El resto de
  botones ocupa el hueco; la escena no cambia en nada más.

### A5 · Marchas simuladas eliminadas
- Fuera el indicador P/R/N/D que encendía D por velocidad: no hay dato real.

### A6 · Repostajes → Cargas (EV)
- En eléctrico la pantalla es «Cargas»: kWh, €/kWh, tipo (Casa AC / Público AC /
  Rápida DC) y odómetro; resumen con coste del mes, total y kWh/100 km entre
  cargas con odómetro.
- Formato nuevo aditivo con prefijo `E;`; los registros antiguos de litros se
  conservan intactos y se muestran como «Histórico de combustible». En modo
  combustión la pantalla funciona exactamente como antes.

### A7 · Consumo del viaje
- Panel Viaje: «Consumo: X Wh/km · Últ. 5 km: Y Wh/km» (n/d sin batería).
- Los viajes guardados añaden SOC inicio/fin (campos 7–8, aditivos; -1 = n/d) y
  el Historial muestra «· X Wh/km» en los viajes nuevos. Viajes antiguos intactos.

### A8 · Demo siempre visible
- Chip «⚠ OBD · DEMO» en color de aviso; aviso también en la pantalla OBD.
  Los datos de demo nunca alimentan batería/autonomía ni neumáticos.

### Verificación offline (criterios de aceptación del encargo)
- EV sin OBD: sin widgets/gauges térmicos, presiones ocultas, batería "-- %",
  autonomía "--" (nada de "-- bar" ni datos inventados).
- Ancla + capacidad + consumo → número de autonomía en km (o mi).
- Preferencias nuevas cargan con valores por defecto seguros; ninguna clave
  existente cambia de nombre ni de formato.

## Sprites (incluido en v81, aprobado por el usuario)

### Sprite de la carroza oblicua — eliminar halo blanco de recorte
- Afecta a `carroza_oblicua_parada.webp` y a los 6 fotogramas
  `carroza_oblicua_galope_0..5.webp` (tema Drácula original).
- Problema: el recorte original arrastraba un borde blanco (matte) alrededor de
  patas, cascos, cola y contorno; se veía como un filo blanco sobre el fondo.
- Solución: descontaminación de borde en `herramientas/limpiar_borde_carroza.py`
  (varias pasadas hasta dejar el contorno limpio):
  1. Deshace la mezcla con blanco en píxeles semitransparentes.
  2. Oscurece hebras/bordes neutros claros cercanos al fondo (cola, patas,
     contorno) para eliminar el filo blanco sin borrar riendas/tirantes.
  3. Elimina la última línea opaca clara del contorno (retoque mínimo de alpha
     en el borde, sin cambiar la silueta global ni las dimensiones).
- No toca `carroza_trasera_transparente.webp` (Drácula II, aprobado).
- Originales respaldados en `nebulosa_src/sprites_oblicuos_originales/`.
- Verificación offline: píxeles brillantes (>150) en el anillo de borde:
  parada 2731 → 12; galope_0 3721 → 8. WebP sin pérdida.
- Vistas previas en `conceptos/carroza_borde_antes_despues.png`,
  `conceptos/carroza_limpia_detalle_patas.png` y `conceptos/carroza_limpia_sola.png`.
- Estado: **aplicado al fuente, pendiente de compilar** con el próximo lote.
