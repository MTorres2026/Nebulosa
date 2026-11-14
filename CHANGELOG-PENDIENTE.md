# Lote v168 (versionCode 168) — PENDIENTE DE PROBAR

## v168 · Mapas simplificados para el coche

- El menú Mapas ya no ofrece «Mapa 3D de Nebulosa + instrucciones» (el mapa
  integrado que no te gustaba). Ahora la opción 1 abre directamente tu app
  de GPS del coche (Magic Earth, Google Maps, Waze…), la que elijas en
  «Elegir la app de GPS del coche».
- Quitada la segunda opción «GPS del coche a pantalla completa».
- En la pantalla de navegación (si se abre desde otro sitio), el panel
  izquierdo con destino, ancho, lado, cancelar, trabajo y casa queda
  oculto: el mapa ocupa toda la pantalla.

# Lote v167 (versionCode 167) — PENDIENTE DE PROBAR

## v167 · GPS: destruir el mapa 3D fuera del ciclo de dibujo

El error de arranque (NullPointerException en ViewGroup) ocurría porque
`cerrarMapa3d()` destruía el MapView **durante** `onDraw()`, el ciclo de
dibujo de Android. Eso dejaba el árbol de vistas en un estado inconsistente
y la app no arrancaba.

Ahora la destrucción del mapa 3D se **difería** con un `Handler.post()`:
se ejecuta en el siguiente frame de UI, fuera del ciclo de dibujo, así que
no interrumpe el renderizado.

También se arregló un bug en `MiniMapa3D.visible()`: al ocultar el mapa
(`ver = false`) ahora pone correctamente `View.GONE` en lugar de
`View.VISIBLE`.

# Lote v166 (versionCode 166) — PENDIENTE DE PROBAR

## v166 · GPS: ocultar y destruir el mapa 3D al apagar

El archivo `PantallaConduccionView.java` que me enviaste tiene un bloque
crítico en `actualizarMapa3d()` que faltaba en mi código:

Cuando el GPS está apagado, el mapa 3D se oculta (`visible(false)`),
se destruye (`cerrarMapa3d()` → `destruir()` → pone `mapa3d = null`) y
se hace `return` para no dibujar nada más. Cuando se enciende, `mapa3d`
es null y se recrea desde cero usando el rectángulo de la escena.

Sin ese bloque, el mapa 3D seguía intentando pintar aunque el panel
estuviera oculto, por eso el cuadro del GPS seguía apareciendo.

# Lote v165 (versionCode 165) — PENDIENTE DE PROBAR

## v165 · GPS: vaciar rectMapaVisible al apagar

El archivo que me enviaste tiene una línea clave que faltaba en mi código:
en `dibujarApagado()`, además de vaciar `mapR`, hay que vaciar
`rectMapaVisible`. Ese rect es el que usa `PantallaConduccionView` para saber
dónde pintar el mapa 3D de MapLibre. Si no se vacía, el mapa sigue pintado en
su última posición aunque el panel esté oculto.

Ahora, al apagar el GPS, `rectMapaVisible.setEmpty()` vacía la caja del mapa
para que `PantallaConduccionView` no dibuje nada encima.

# Lote v164 (versionCode 164) — PENDIENTE DE PROBAR

## v164 · GPS: cerradura setApagado() para que el cuadro no reaparezca

El arreglo definitivo: el método `setApagado()` de `MapaNav3D` actúa como
cerradura. Cuando el GPS se apaga, destruye el MapView, oculta la caja y
marca `apagado = true`. Mientras tanto, `reanudar()` (que llama `onResume`
desde `onResume()` de la actividad) no hace nada, así que el mapa no puede
volver a crearse por accidente. Al encender, `setApagado(false)` desbloquea
la recreación y el mapa vuelve con la ruta y la posición del coche.

Además, al apagar el GPS ya no se llama a `mapa3d.actualizar()`, así que el
mapa no intenta pintar nada mientras está apagado.

# Lote v163 (versionCode 163) — PENDIENTE DE PROBAR

## v163 · GPS: al apagar, oculta el frame interior del mapa

Ninguna aproximación anterior funcionó: el MapView de MapLibre seguía
dibujando aunque se ocultara el contenedor o se destruyera la vista.
Ahora el contenido del mapa (MapaRutaView, MapView de MapLibre y botones
de zoom) vive dentro de un FrameLayout interior (`contenedor_mapa_interno`)
dentro del contenedor del mapa. Al apagar el GPS, ese frame interior se
pone en GONE de golpe, así no queda ninguna superficie dibujando. Al
encender, vuelve a VISIBLE y el mapa se recrea si hace falta.

# Lote v162 (versionCode 162) — PENDIENTE DE PROBAR

## v162 · GPS: al apagar, destruye el MapView de MapLibre

En la v161 se eliminaba el MapView del contenedor pero seguía renderizando.
Ahora, al apagar el GPS, el MapView se **destruye por completo** (onDestroy +
se quita del contenedor) y al encender se **vuelve a crear desde cero**.
Así no queda ninguna superficie dibujando el cuadro del mapa.

# Lote v161 (versionCode 161) — PENDIENTE DE PROBAR

## v161 · GPS: al apagar, elimina el MapView del contenedor

En la v160 se ocultaba el contenedor del mapa pero el MapView de MapLibre
seguía dibujando en su superficie propia (SurfaceView) aunque el padre
estuviera en GONE. Ahora:

- Al apagar el GPS: el MapView se **elimina físicamente** del contenedor
  (`removeView`) además de ocultar el contenedor y llamar `onPause()`.
- Al encender el GPS: el MapView se **vuelve a añadir** al contenedor y se
  llama `onResume()`, volviendo a mostrarse el mapa con la ruta.

# Lote v160 (versionCode 160) — PENDIENTE DE PROBAR

## v160 · GPS: al apagar, oculta el contenedor del mapa por completo

En la v159 se pausaba el MapView pero el cuadro del mapa seguía visible.
Ahora, al apagar el GPS, se busca el contenedor del mapa directamente
(`contenedor_mapa_nav`) y se pone en GONE, además de pausar el MapView y
ocultar el mapa propio. Al encender, se vuelve a poner en VISIBLE.

# Lote v159 (versionCode 159) — PENDIENTE DE PROBAR

## v159 · GPS: al apagar, detiene el mapa MapLibre por completo

Los métodos `pausar()`/`reanudar()` de `MapaNav3D` ya existían (paraban
la animación de chevrones y llamaban `onPause()`/`onResume()` del MapView)
pero no ocultaban el contenedor. Ahora:

- Al apagar el GPS: `pausar()` oculta el contenedor del mapa y llama
  `onPause()` del MapView, deteniendo el renderizado por completo.
- Al encender el GPS: `reanudar()` muestra el contenedor y llama
  `onResume()` del MapView.

# Lote v158 (versionCode 158) — PENDIENTE DE PROBAR

## v158 · GPS: al apagar, detiene el mapa MapLibre por completo

En la v157 se ocultaba el panel pero el MapView de MapLibre seguía
renderizando en segundo plano, así el cuadro del mapa seguía visible.
Ahora:

- Al apagar el GPS: se llama `onPause()` del MapView y se oculta el contenedor,
  deteniendo el renderizado por completo.
- Al encender el GPS: se llama `onResume()` y el mapa vuelve a dibujarse.

# Lote v157 (versionCode 157) — PENDIENTE DE PROBAR

## v157 · GPS: al apagar, desaparece el cuadro del mapa (v2)

En la v156 se ocultaba el panel 3D pero el mapa propio (MapaRutaView)
seguía visible con la última posición. Ahora:

- Al apagar el GPS: se oculta **tanto** el mapa 3D como el mapa propio,
  así el cuadro del mapa desaparece por completo.
- Al encender el GPS: se muestran de nuevo ambos mapas con la ruta y la
  posición del coche.

# Lote v156 (versionCode 156) — PENDIENTE DE PROBAR

## v156 · GPS: al apagar, desaparece el cuadro del mapa

- Cuando se apaga el GPS, el panel de mapa (cuadro con la calle y la flecha)
  se oculta completamente en vez de quedarse visible con la última posición.
- Al volver a encender el GPS, el panel vuelve a mostrarse con la ruta y la
  posición del coche.

# Lote v155 (versionCode 155) — PENDIENTE DE PROBAR

## v155 · Música: solo abrir la app, sin reproductor integrado

A petición del usuario, la pantalla de Música ya no tiene reproductor
integrado ni caratula:

- Un unico boton grande **Abrir** lanza la app de musica predeterminada
  (la que elijas con Cambiar reproductor / + Elegir).
- Un boton **Cambiar reproductor** abre el selector de apps instaladas.
- Si no hay ninguno elegido, se muestra Ninguno elegido y al pulsar Abrir
  se abre el selector.
- La musica suena dentro de la aplicacion abierta; Nebulosa solo la lanza.

# Lote v154 (versionCode 154) — PENDIENTE DE PROBAR

## v154 · Música: abrir el reproductor elegido, sin más historias

A petición del usuario, la derecha de la pantalla ya no tiene buscador de
canciones ni historial:

- Un botón grande **Abrir** lanza directamente el reproductor predeterminado
  (el que elijas con «+ Elegir»: Meld, Metrolist, Musicolet, YouTube Music,
  Spotify…). Tú buscas la canción dentro de la aplicación.
- Un botón **Cambiar** abre el selector de reproductores otra vez.
- Si no hay ninguno elegido, se muestra «Ninguno elegido» y pulsando Abrir se
  abre el selector.
- Las sesiones que están sonando siguen apareciendo en la fila de reproductores.

# Lote v153 (versionCode 153) — PENDIENTE DE PROBAR

## v153 · Música: abrir el reproductor elegido de verdad

- Al pedir una canción se usaba la app que sonaba en ese momento; si no sonaba
  nada, saltaba el selector del sistema (YouTube, Spotify…). Ahora usa el
  **reproductor habitual** que fijaste con «+ Elegir**; si no hay ninguno,
  avisa antes de lanzar nada.
- «Abrir» del habitual ya no falla en silencio: si la app no se puede lanzar
  desde el coche (muchos reproductores son solo servicio), avisa de que la
  abras en el móvil y le des al play.
- «+ Elegir» encuentra también Meld, Metrolist, Musicolet y similares aunque
  no se declaren como apps de música.

# Lote v151 (versionCode 151) — PENDIENTE DE PROBAR

## v151 · Música: la tarjeta se salía y el «+ Elegir» no aparecía
Con la captura del usuario a la vista:

- La tarjeta del reproductor **no cabía**: carátula de 196 dp + botones de 78 dp
  en una pantalla de 429 dp de alto. Se veía «Sin reproducción» y nada más.
  Ahora la **carátula ocupa el hueco sobrante** (peso 1, 120 dp máximo centrada)
  y mandos de 48/64 dp, así entra siempre.
- El chip **«+ Elegir»** no se pintaba si no había ninguna sesión: había un
  `return` antes. Ahora el aviso «Ninguna app está sonando» y el botón conviven.
- `BarraProgreso`: la `ProgressBar` del sistema salía como una **barra vertical**
  suelta en el borde derecho. Se sustituye por una barra dibujada a mano.

# Lote v150 (versionCode 150) — PENDIENTE DE PROBAR

## v150 · Reproductor habitual
En la fila **Reproductores** de la pantalla de Música hay un chip **«+ Elegir»**.
Abre la lista de apps de música del equipo, sacada de tres sitios para no dejarse
ninguna: sesiones activas, apps con categoría de música y apps con servicio de
navegación de medios (`MediaBrowserService`). Al elegir una:

- se guarda como habitual (`Tema.K_APP_MUSICA`);
- si tiene sesión, pasa a mandar en el acto;
- si no la tiene, se abre para que le des al play y a partir de ahí se controla.

El habitual tiene prioridad en `ServicioMusica`: aunque haya varias sesiones,
manda la suya. Si no está sonando, su chip sale atenuado con «(abrir)».

### Por qué solo salían algunas apps
`MediaSessionManager` **solo devuelve apps que tengan una sesión activa** (sonando
o con sesión viva). Un reproductor cerrado no aparece, aunque esté instalado. Por
eso se veían YouTube Music/Android y no Musicolet o Metrolist si no estaban
sonando.

# Lote v148 (versionCode 148) — PENDIENTE DE PROBAR

## v148 · Pantalla de Música propia
El botón **Música** del inicio (y el de la pantalla de conducción) abre ahora
`MusicaActivity` en vez de lanzar la app externa a secas.

- **Izquierda (300 dp)**: reproductor con carátula de 196 dp (tamaño medio),
  título, artista, barra de progreso con tiempos y botones atrás / play-pausa /
  siguiente. Todo sale de la sesión real del móvil (`ServicioMusica`).
- **Derecha**: buscador (abre un cuadro para escribir la canción y manda
  `MEDIA_PLAY_FROM_SEARCH`), chips de **reproductores activos** (se puede cambiar
  de sesión con `ServicioMusica.controlar(paquete)`) y rejilla de 6 columnas con
  el **historial real** de lo escuchado.
- `HistorialMusica`: guarda los últimos 12 títulos/artistas (solo texto).
- `BotonTransporte`: botones ⏮ ⏯ ⏭ dibujados a mano con `Path`, sin depender de
  caracteres que no todos los equipos tienen.
- Arriba a la izquierda, **←** para volver al inicio; hora y batería.

## Límites (dichos antes de hacerlo)
- Buscar dentro del catálogo de Spotify (playlists, álbumes) **no** es posible sin
  cuenta y SDK de Spotify. No se simula.
- Pulsar una canción del historial pide al reproductor que la ponga; depende de
  que ese reproductor acepte `MEDIA_PLAY_FROM_SEARCH`.

# Lote v147 (versionCode 147) — PENDIENTE DE PROBAR

## v147 · El mapa 3D del panel ya funciona
Confirmado con captura: mapa vectorial oscuro inclinado (65°) dentro de la caja
del panel derecho, con `3D: ok`. Cadena de fallos que lo impedían, ya cerrada:
`GONE` al nacer (v140/v141) → ciclo `onResume` antes de `onCreate` (v142/v143) →
caja creada con la pantalla oculta (v144) → caja por debajo de la escena por
`bringToFront` (v145/v146, resuelto colgándola de `android.R.id.content`).

- Fuera el rótulo `3D: …` (el del lienzo y el de dentro de la caja).
- `MapaNav3D.escalaIconos(0.55)`: flecha, chinchetas y chevrones al 55 % en la
  caja del panel, que antes salían a tamaño de pantalla completa.
- Las **flechas que avanzan** (chevrones cada 26 m, fase cada 280 ms) ya estaban
  implementadas: solo se dibujan **con ruta activa**. Sin ruta no hay nada por
  donde avanzar.

# Lote v146 (versionCode 146) — PENDIENTE DE PROBAR

## v146 · La caja no puede colgar de `raiz`
`MainActivity` llama a `pantallaConduccionView.bringToFront()` **en cada
fotograma** del bucle de demo, así que cualquier caja hermana suya queda debajo
siempre. `bringToFront()` desde la propia caja no sirve: al fotograma siguiente
la escena vuelve a subir.

- La caja del mapa 3D cuelga ahora del **contenedor de la ventana**
  (`android.R.id.content`), hermana de `raiz`, con el mismo origen de
  coordenadas. Nada la tapa.
- El rótulo de estado se queda **siempre visible** dentro de la caja mientras
  se depura (antes se ocultaba al llegar a `ok`, que es justo el caso ambiguo).

# Lote v145 (versionCode 145) — PENDIENTE DE PROBAR

## v145 · La caja del mapa se quedaba detrás de la pantalla de conducción
Síntoma (captura): caja del panel **vacía** con ruta activa. Con `mapaExternoActivo`
a `true` (por eso no se pintaban las teselas) pero sin ver el mapa: `MainActivity`
hace `pantallaConduccionView.bringToFront()`, que la sube al último hijo de `raiz`,
por encima de la caja del mapa.

- `MiniMapa3D.visible(true)` y cada `aplicarSitio()`: **`caja.bringToFront()`**.
- `MapaNav3D.refrescar()`: `requestLayout` + `invalidate` + `moverCamara(true)` al
  estirar la caja (los mapas a veces no se recomponen al cambiar de tamaño).
- Rótulo de estado **dentro de la caja** (TextView 8sp, encima del mapa): se ve
  aunque la escena tape el resto; se oculta solo cuando el estado es `ok` y la
  caja está a tamaño completo.

## Cómo se lee el rótulo
`3D: ok` · `3D: esperando-mapa` · `3D: estilo(n)` · `3D: estilo-ok/sin-pos` ·
`3D: sin-3d` · `3D: error-init`

# Lote v144 (versionCode 144) — PENDIENTE DE PROBAR

## v144 · El 3D aparecía en la esquina de la pantalla de inicio
Síntoma (captura del usuario): un globo terráqueo MapLibre arriba a la izquierda
del inicio. Causa: `PantallaConduccionView.onAttachedToWindow` creaba la caja
**siempre**, aunque esa pantalla estuviera oculta, y la caja nacía en (0,0).

- La caja se crea ahora en el **primer `onDraw`** de la pantalla de conducción
  (solo ocurre si está visible) y con la caja del panel ya medida; nace
  directamente sobre esa caja (miniatura 140×90), nunca en (0,0).
- `onVisibilityChanged`: si la pantalla deja de verse, se destruye el mapa y su
  caja, para que no quede flotando encima del inicio.
- `MiniMapa3D.iniciar(ViewGroup, RectF)`: recibe el sitio desde el principio.

# Lote v143 (versionCode 143) — PENDIENTE DE PROBAR

## v143 · El ciclo de vida del MapView estaba al revés
En v142 se llamaba a `reanudar()` **antes** de `iniciar()`: el `MapView` todavía
no existía, así que `onStart()`/`onResume()` se quedaban sin llamar y el motor
gráfico no llegaba a arrancar. Ahora el orden es `iniciar()` (onCreate) →
`reanudar()` (onStart+onResume).

## v143 · La caja nace pequeña y visible, no escondida
Esconderla (`GONE`), sacarla de pantalla o dejarla transparente hace que el
`MapView` **no cree superficie** y el estilo no cargue nunca (panel negro v140 /
sin 3D v141-v142). Ahora la caja es una **miniatura de 140×90** colocada dentro
de la caja del panel; cuando el mapa tiene estilo + posición se estira a toda la
caja. 30 s de margen antes de darse por vencida (sin avisos molestos).

## v143 · Posición de reserva y diagnóstico en pantalla
- Si no hay GPS pero sí destino, el mapa se centra en el destino en vez de
  quedarse sin cámara.
- Mientras el 3D no pinta, en la esquina de la caja del mapa sale en pequeño
  **`3D: <paso>`**: `esperando-mapa`, `estilo(n)`, `estilo-ok/sin-pos`, `ok`,
  `sin-3d`. Es temporal: sirve para saber si falla el motor o la posición.

# Lote v142 (versionCode 142) — PENDIENTE DE PROBAR

## v142 · El mapa 3D del panel arranca de verdad
Causa probable del panel sin 3D: la caja nacía `GONE`, así que el `MapView` **no
creaba superficie** y `getMapAsync`/estilo no llegaban nunca → `listo()` siempre
falso → se quedaba el mapa dibujado a mano (v141) o el rectángulo negro (v140).

- `MiniMapa3D.iniciar()`: la caja arranca **VISIBLE con alpha 0 y en (−4000,−4000)**,
  tamaño 260×170 dp; así el mapa carga sin tapar ni comer toques.
- `MiniMapa3D.aplicarSitio()`: si no se enseña, se queda fuera de pantalla; al
  enseñarse, salta a `rectMapaVisible` con alpha 1.
- `MapaNav3D.reanudar()`: ahora llama también a **`onStart()`** (faltaba; se hace
  una sola vez por ciclo). Afecta igual al GPS grande.
- Alimentación (ruta + posición) cada 700 ms **antes** de decidir si se enseña.
- Si en 20 s no hay estilo+posición: se destruye y sale un aviso único
  («El mapa 3D no arrancó aquí…»).

# Lote v141 (versionCode 141) — PENDIENTE DE PROBAR

## v141 · El panel ya no se queda en negro
Reportado con captura: el hueco del mapa salía como rectángulo oscuro vacío.

- `MapaNav3D.conPosicion()`: estilo cargado **y** posición conocida.
- `MiniMapa3D.listo()`: solo entonces se enseña; y **si en 12 s no llega**
  (sin red, sin GL para un segundo mapa, demo sin GPS) se rinde, oculta la caja y
  destruye el MapView → el panel vuelve al mapa dibujado a mano.
- `PantallaConduccionView`: ahora **primero alimenta** (ruta + posición) y
  **después** hace visible; antes se hacía visible con la cámara sin destino, que
  es lo que pintaba el rectángulo vacío.
- `mapaExternoActivo` solo es `true` cuando el 3D se ve de verdad, así que el mapa
  de teselas sigue dibujándose mientras tanto.

# Lote v140 (versionCode 140) — PENDIENTE DE PROBAR

## v140 · Mapa 3D en el panel y flechas que avanzan (opción A)
Pedido: *«el GPS en 3D en primera persona con las flechas avanzando»* → eligió A.

- **`MiniMapa3D`** (nuevo): caja `FrameLayout` con un **`MapaNav3D`** dentro, colocada
  exactamente encima de la caja que la escena usa para el mapa
  (`NavegacionEscena3741.rectMapaVisible`), con esquinas redondeadas y recorte.
- `NavegacionEscena3741`: guarda su caja de mapa y, si el mapa externo está
  activo, **deja de pintar las teselas** a mano (ni descarga).
- `PantallaConduccionView`: crea el mapa al engancharse, lo coloca y lo alimenta
  (ruta + posición, cada 700 ms), lo oculta cuando la pantalla no se ve y lo
  destruye al desengancharse. Sin MapLibre, se queda el mapa de siempre.
- **`MapaNav3D`: capa de chevrones** (`nebulosa-chevrones`) sobre la ruta: puntos
  cada 26 m desde el coche, con el rumbo de cada tramo, y un `tick` cada 280 ms
  que desplaza la fase → las flechas **avanzan hacia el coche**. También salen en
  el GPS grande.
- Riesgo asumido: dos superficies OpenGL a la vez (mapa grande + panel).

# Lote v139 (versionCode 139) — PENDIENTE DE PROBAR

## v139 · Pista cian y ala izquierda útil
- `dibujarAlasCluster()`: la pista del aro pasa a **cian translúcido**
  (`0x4619E3FF`) en vez del gris del tema. Se guarda y se restaura el color
  anterior para no contaminar los otros estilos, que comparten el `Paint`.
- Ala izquierda sin OBD: ya **no repite la batería del móvil** (está arriba a la
  derecha). Ahora muestra **altitud del GPS** (`Location.hasAltitude()`) y, si no
  la hay, **distancia del viaje** (`Tema.fmtDistancia`).
- Con OBD sigue mandando la autonomía y el nivel de energía.

# Lote v138 (versionCode 138) — PENDIENTE DE PROBAR

## v138 · Las alas salen siempre (con datos de verdad)
Sugerencia aceptada: *«aliméntalas con datos que no dependan del OBD (batería del
móvil y satélites del GPS)»*. Se descarta forzar `hayAlas()` con los títulos
porque dejaría alas con rótulo y sin dato.

`alimentarAlasGauge()` ahora:
- **Izquierda**: autonomía + nivel de energía (OBD). Si no hay OBD, **batería del
  móvil** (`bateriaTxt`, «Bat. 59 %» → «59 %» con rótulo «BATERÍA · Móvil»).
- **Derecha**: límite de la vía + radar (OSM). Si no hay, **GPS**: «11 sat» con
  «Fijado» cuando `ultimaUbicacion` existe, o «0 sat · Buscando».
- Se siguen descartando los «--» (`limpioDato`), así que nunca sale un hueco falso.

# Lote v137 (versionCode 137) — PENDIENTE DE PROBAR

## v137 · Sexto velocímetro: «Cluster con alas»
El usuario pasó `SpeedGaugeView.java` + `INTEGRACION.md`: un cuadro con aro de
neón y dos alas laterales (Autonomía / Marcha / Modo).

- No se ha copiado la clase tal cual (usaba lambdas, package ajeno y datos fijos
  tipo «Eco», «D»): se ha **integrado como sexto estilo** en `GaugeView`
  (`ESTILO_ALAS`), compartiendo la API de siempre.
- Dibujo: pista, progreso con halo, aro exterior, 36 marcas, marcador blanco,
  número y unidad; a los lados, **alas curvas con degradado del color del tema**.
- **Solo datos reales**: izquierda autonomía + nivel de energía (OBD), derecha
  límite de la vía (OSM) y radar si está cerca. Lo que no se sabe **no se pinta**
  (no hay «--» ni marchas inventadas).
- Sin datos, las alas desaparecen y se dibuja el cluster estirado.
- En la pantalla principal, este estilo pide **todo el ancho** de la tarjeta
  (los demás siguen cuadrados); en Ajustes su miniatura es apaisada.

# Lote v136 (versionCode 136) — PENDIENTE DE PROBAR

## v136 · Patas del galope sin manchas blanquecinas
Reportado: *«las patas de los caballos, esas manchas blanquecinas, no están bien
recortadas; parado sí, en la animación se ven mal»*.

Los seis `carroza_oblicua_galope_*.webp` venían con el casco y parte del pelo
claros (restos del recorte), y al ir sobre fondo oscuro se veían como manchas.

Procesado aplicado a los seis (nada de código Java, solo los assets):
- **Zona de patas** (46–99 % de alto, 0–52 % de ancho) con máscara suavizada
  (desenfoque 10 px para que no haya costura):
  - color × (1 − 0,62 · máscara) → las patas y cascos se oscurecen;
  - alfa × (1 + 1,1 · máscara) → se refuerzan las partes que el recorte había
    dejado casi transparentes (el menudillo que unía pata y casco).
- Guardado en WebP calidad 90: **de ~615 KB a ~125 KB por fotograma**.

Comprobado: la carrocería está pixel a pixel en el mismo sitio en los seis
fotogramas (`x[668,1289] y[66,767]`), así que el galope no salta.

# Lote v135 (versionCode 135) — PENDIENTE DE PROBAR

## v135 · Accesos directos de arriba abajo
Pedido: *«que en vez de rellenarse de izquierda a derecha se rellene de arriba a
abajo, tres iconos hacia abajo y luego otros tres a la derecha»*.

- `fav_grid_der` pasa a **horizontal**: cada hijo es una **columna vertical**.
- `anadirCeldaFavorito()` calcula la columna como `total / 3`: tres iconos por
  columna, de arriba abajo, y al llenarse empieza otra columna a la derecha.
- El botón **+** (añadir) cae en la siguiente casilla libre, abajo.

# Lote v134 (versionCode 134) — PENDIENTE DE PROBAR

## v134 · Accesos directos arriba, no en el medio
Pedido: *«una fila más arriba o una fila más abajo, pero en el medio no»*.
`panel_fav_der` cambia `layout_gravity` de `center_vertical` a **`top`**: la
primera fila de iconos queda a la altura del encabezado de la tarjeta.

# Lote v133 (versionCode 133) — PENDIENTE DE PROBAR

## v133 · Accesos directos junto al velocímetro
Petición: *«ahora que hay sitio a la izquierda, que vayan al lado del velocímetro,
en columnas a la derecha de la tarjeta»*.

- `panel_fav_der` sale de la zona derecha (donde estaba a 120 dp del borde y se
  ocultaba al cambiar de página) y entra en `col_izq`, en una **fila horizontal**
  junto a `tarjeta_estado`.
- `fav_grid_der` pasa a **vertical**: los iconos se colocan en **columnas de 3**
  (`anadirCeldaFavorito()` crea filas de 3), así con 6 accesos son 2 filas + el
  botón de añadir.
- Ya no se ocultan al pasar a Widgets o Viaje: son parte de la columna izquierda.

# Lote v132 (versionCode 132) — PENDIENTE DE PROBAR

## v132 · La tarjeta se ajusta al círculo
Reportado (desde el móvil): *«la anchura de la tarjeta un poco desproporcionada
con el tamaño del círculo»*.

- `tarjeta_estado` pasa a `wrap_content` y `gauge_vel` a **cuadrado** (el ancho
  se iguala a la altura calculada, 126–190 dp).
- Resultado: la tarjeta mide lo que el reloj + 10 dp de relleno; se acaban los
  dos huecos laterales.
- Se mantiene el cluster estirado de la v131 para cuando la tarjeta sí sea
  apaisada (pantallas del coche, que son más anchas que altas).

# Lote v131 (versionCode 131) — PENDIENTE DE PROBAR

## v131 · El velocímetro ocupa la tarjeta
Reportado: *«si van a ese tamaño, sobra mucha tarjeta»*.

- El `gauge_vel` va a `match_parent × 180dp`, así que en una tarjeta apaisada el
  círculo dejaba dos huecos a los lados. Nuevo **`dibujarClusterAncho`**: si el
  ancho supera 1,22 × el alto, el cluster se dibuja **estirado (arco elíptico)**
  con el mismo bisel, halo, filo y escala, y el número más grande (56 % del alto).
- **La fila de autonomía/batería se oculta** cuando los tres valores son «--»
  (`ajustarFilaDatosTarjeta()`), así la tarjeta encoje en vez de dejar hueco.

# Lote v130 (versionCode 130) — PENDIENTE DE PROBAR

## v130 · Velocímetros con detalle (bisel, halo, escala, aguja)
Reportado: *«es todo muy básico, ¿no puedes hacerlo con los detalles de las imágenes?»*.

`GaugeView` reescrito con piezas de dibujo nuevas:
- **`fondoRadial`**: fondo de cristal con `RadialGradient` (#13202C → #04080C).
- **`biselMetalico`**: tres aros concéntricos (oscuro, gris acero, claro) + filo
  blanco exterior → aspecto cromado del cuadro.
- **`arcoDetallado`**: halo con `BlurMaskFilter` (alfa 0x66), arco nítido del color
  del estado y **filo interior casi blanco** que da el brillo de arriba.
  Para que el desenfoque funcione, la vista usa `LAYER_TYPE_SOFTWARE`.
- **`escala`**: 17 marcas (mayores y menores) + números alrededor del arco.
- **Aguja analógica**: triángulo afilado con halo difuminado y **eje metálico**
  (`RadialGradient` blanco→gris).
- **Barras lineales** con `LinearGradient` y marcas internas.
- Número con sombra suave para que se lea sobre el cristal.

Los cinco estilos y el selector no cambian.

# Lote v129 (versionCode 129) — PENDIENTE DE PROBAR

## v129 · Cinco velocímetros y selector
Reportado: *«el velocímetro seco, solo un arco y un número»* (cierto: en la v128 se
quitó todo) y pedido: *«varias opciones para elegir, con diseños»*.

`GaugeView` pasa a tener **cinco estilos** dibujados a mano y `setEstilo(int)`:
1. **Cluster completo** (por defecto): arco con halo, **escala de 5 números**
   alrededor, número grande dentro, unidad y modo.
2. **Minimalista lineal**: dos barras verticales (carril + relleno) y número enorme.
3. **Sobrio digital**: aro fino con halo y número limpio.
4. **Analógico clásico**: esfera oscura, 17 marcas, 9 números, **aguja** y unidad.
5. **Compacto**: aro de 300° pequeño, para widgets.

- `arcoBrillo()`: dibuja el arco ancho y tenue (halo) y luego el fino brillante.
- Colores por estado intactos (`setEstado`).

### Selector
- Clase nueva `SelectorVelocimetro`: botón **«🔵 Velocímetro: <nombre>»** el primero
  de Ajustes, que abre un diálogo con **una miniatura GaugeView real por estilo**
  (96 dp, valor 78) y sus nombres, más **«Aleatorio»** (pref `gauge_estilo = −1`,
  sortea uno cada vez que se abre la pantalla).
- `MainActivity.configurarGaugePrincipal()` aplica `SelectorVelocimetro.estiloActual()`
  en cada `onResume`, así que el cambio se ve al volver del diálogo.

# Lote v128 (versionCode 128) — PENDIENTE DE PROBAR

## v128 · Velocímetro nuevo, estilo cuadro del coche
Pedido: *«muy saturado, muchas rayas, los colores no combinan… me gustaría como el
velocímetro que trae el coche, con el texto dentro en curva»*.

`GaugeView.onDraw` reescrito:
- **Un solo arco de 240°** (de 150° a 390°) con grosor `max(3 dp, 4,5 % del lado)`.
  Fuera las 10 marcas, la escala, el arco ECO y el arco rojo de zona.
- **Número grande dentro** del arco (40 % del lado), unidad pequeña debajo.
- **La etiqueta «Velocidad» ya no se dibuja** (era redundante); si la etiqueta es
  otra cosa, sale en una sola palabra debajo del número, del color del estado.
- **Color por estado** con `setEstado(...)`: `ESTADO_NORMAL` (acento del tema),
  `ESTADO_ECO` (verde), `ESTADO_SPORT` (rojo), `ESTADO_REGEN` (azul claro + flecha
  circular dibujada arriba). Por ahora se queda en NORMAL hasta saber el modo real
  del coche; el mecanismo ya está.
- `setZonasVelocidad`, `setRango` y el resto de la API siguen igual, así que nada
  más del código se rompe.

## v128 · Resto del lote
- Accesos directos de arriba a la derecha: celda 48→38 dp, icono 40→30 dp; con 5 o
  6 se aprieta a 33/26 dp. **Límite de 4 a 6**.
- Chip **⚡ Cargadores** en el panel de inicio (`chipCargadores`, rayo dibujado a
  mano) y botón en el panel de vistas.
- Cargadores: búsqueda **escalonada 5 → 10 → 20 → 40 km** en el chip, y 5 → 10 → 20
  en el botón de ayudas. El radio máximo de `buscarCercanos` pasa de **6 a 60 km**
  y la consulta a OSM lleva tope de resultados (`out tags center 150`).
- Iconos de las pastillas del buscador: 7 → **4,6 dp**, chips algo más estrechos.
- Demo: **dos rivales**, rojo (`#C0392B`) y negro (`#26262B`).

# Lote v127 (versionCode 127) — PENDIENTE DE PROBAR

## v127 · Menos tráfico en la demo de conducción
Pedido: *«aparecen demasiados coches… que queden solo dos coches, el mío y otro;
la moto incluso puedes quitarla»*.

- `PantallaConduccionView.trafico()` pintaba **tres coches rivales y una moto**.
  Ahora queda **uno solo** (`rival` del carril 0.25, que se acerca de frente y
  pasa de largo), y **fuera la moto**.
- Las funciones `moto()` y `VehiculosDetallados3732.moto()` siguen en el código
  (no se borran), simplemente ya no se llaman.

# Lote v126 (versionCode 126) — PENDIENTE DE PROBAR

## v126 · Manchas claras en las patas de los caballos
- `dibujarPolvoCarroza` se llamaba **después** de `dibujarCoche` → el polvo caía
  encima del sprite. Ahora va antes, y `destinoSprite` se calcula antes para que
  el polvo sepa dónde va.
- Fuera las dos posiciones de las **patas** (`0.105` y `0.205`): quedan las cuatro
  del carro.
- Color de día → noche: `argb(alfa/2, 96, 88, 78)`, alfa máximo **70** (antes 136),
  y el brillo secundario `argb(min(90), 118, 108, 94)`.
- Con la pared 12 (espejo) la fracción se invierte (`1 - fracción`), así el polvo
  aparece del lado correcto.

## v126 · Botones de la pantalla de conducción
Decisión del usuario: *opción 1* + fuera Neumáticos.
- Fuera **«♪» (play/pausa)**; queda **«⏭» (siguiente canción)**.
- Fuera **«Neumáticos»** (no servía para nada).
- Nuevo `botonVisible(int)`: los índices 3 y 9 se conservan en los arrays pero no
  se dibujan ni se tocan, para no remapear el resto del `switch`.
- La fila de abajo pasa de **6 a 5 botones** y se centra sola contando los
  visibles (`SALIR · Split · Apps · Ajustes · ⏭`).

# Lote v125 (versionCode 125) — PENDIENTE DE PROBAR

## v125 · Pared «Drácula III» en espejo
- `fondo_dracula_iii_carretera.jpg` volteado en horizontal: **el castillo queda a
  la derecha** y libre el lado del velocímetro.
- La carroza se pinta **en espejo** (`canvas.scale(-1,1,…)`) solo con el fondo 12,
  así mira hacia el castillo, y se coloca al **44 %** del ancho.

## v125 · Botón «Inicio» (⌂) en todas las pantallas
Pedido: *«cualquier pantalla de Nebulosa tenga un botón de regresar al inicio
limpiamente, sin malabarismos»*.
- Clase nueva `InicioGlobal` (implements `Application.ActivityLifecycleCallbacks`),
  instalada una sola vez desde `CrashApp3721.onCreate`.
- En `onActivityResumed` añade un botón redondo **⌂ 46 dp** arriba a la derecha al
  `decorView` de cada pantalla, **menos MainActivity** (el inicio) y la pantalla
  de error. Se identifica por tag, así no se duplica al volver a la pantalla.
- Un toque: `MainActivity` con `CLEAR_TOP|SINGLE_TOP` + extra `volver_inicio`, y
  `finish()` de la pantalla actual.
- `MainActivity.onNewIntent` con ese extra: `navegacionEscena3741.cancelarDestino()`
  (borra la ruta y para la voz), `cambiarPagina(0)` y se limpia el extra.
  **No** se usa `apagarGps()`, que además deja el GPS apagado para siempre.

# Lote v124 (versionCode 124) — PENDIENTE DE PROBAR

## v124 · Pared nueva «Drácula III» con la carroza sobre el asfalto
Idea del usuario: *«¿y si haces un fondo nuevo y solo mantienes el carro?»*.

- Fondo nuevo `fondo_dracula_iii_carretera.jpg` (1600×900, 202 KB): castillo al
  fondo, luna, puerta y puente, y **carretera de asfalto en el primer plano**.
- Registrado como fondo **12**: `Tema.recursoFondo`, paleta en `Tema.FONDOS`,
  nombre «Drácula III» en `NOMBRES_FONDO`, y `Tema.esDracula(12) = true`
  (**no** `esDraculaCamino`, así que va la carroza de perfil, no la trasera).
- `CarreteraAnimadaView.setFondo(int)` nuevo, llamado desde `MainActivity`:
  con el fondo 12 la carroza se coloca en el centro (0,50 del ancho), con el
  suelo al **96,2 %** del alto y tamaño **60 %** del alto de la vista, para que
  las ruedas apoyen en el asfalto y no tape el castillo.
- La carroza y su galope son **los mismos sprites** de siempre (no se toca nada).

**Pendiente de gustos:** si se ve pequeña o grande con esta pared, es
`height * 0.60f`; y si hay que subirla o bajarla, `f2 = 0.962f`.

# Lote v123 (versionCode 123) — PENDIENTE DE PROBAR

## v123 · La carretera animada dibuja las curvas de la ruta
Pedido: *«en vez de que sea la carretera recta, si hay una curva que se reproduzca
la curva»*. Opción 1 (curvatura simulada a partir de la ruta), la elegida.

- `NavegacionEscena3741.curvatura()`: busca el punto de ruta más cercano al
  coche, avanza **300 m** por delante y compara el rumbo de allí con el de ahora.
  Devuelve **−1 (izquierda) … +1 (derecha)**; 70° de giro = curvatura máxima.
  Se recalcula cada 400 ms y la búsqueda del punto cercano va acotada alrededor
  del último índice, sin recorrer la ruta entera.
- `CarreteraAnimadaView`: `curvaSuave` se acerca a la curvatura real con un
  filtro (7 % por fotograma) para que no tiemble, y `desvioCurva(d)` desplaza en
  horizontal la calzada según la profundidad (`d^1.5`, 34 % del ancho como
  máximo): abajo no se mueve nada, arriba se abre la curva.
- Se aplica a las **cuatro series de rayas** de la calzada y a la raya central.
- Sin ruta o sin GPS: curvatura 0 y calzada recta, como hasta ahora.

# Lote v122 (versionCode 122) — PENDIENTE DE PROBAR

## v122 · Fuera los botones de Gasolineras, Señales y Radares
Reportado: *«un botón de radares no lo entiendo… lo que quiero es que me
aparezcan mientras conduzco»*.

- Se quitan las pastillas **Gasolineras**, **Señales** y **Radares**. Quedan
  **Cargadores**, **Parking**, **Dónde estoy** y **Radar aquí**.
- Los `TIPOS` siguen en la tabla (se usan para pintar y para los nombres), pero
  en la botonera solo entran los de `CON_PASTILLA = {cargador, parking}`.
- **Automáticos** (`AUTOS`): señales **500 m**, radares **2 km**, cargadores
  **900 m**. Se pintan solos cada 20 s o cada 400 m de avance.
- Primera apertura de esta versión: los tres automáticos se ponen a **true** de
  una vez (pref `nav_ayudas/autos_v122`), aunque en v120 se hubiera apagado
  alguno con la pulsación larga.

# Lote v121 (versionCode 121) — PENDIENTE DE PROBAR

## v121 · «Buscando…» eterno en cargadores
Con la captura del usuario: el panel se quedaba en «Buscando…» sin lista.

- **Causa**: la v120 probaba los tres servidores de Overpass **en fila**, con 30 s de
  espera cada uno (hasta 90 s) y Photon detrás. El panel solo decía «Buscando…».
- **Arreglo**: `buscarCercanos` lanza **en paralelo** los tres Overpass y Photon, con
  **tope total de 12 s**, y se queda con lo que llegue. En cuanto un Overpass
  responde con resultados se cancelan los demás (Overpass es el completo).
- **Sin duplicados**: `sinDuplicados()` une por coordenadas redondeadas a 4
  decimales, porque el mismo cargador puede venir de Overpass y de Photon.
- Si no hay nada: «Cargadores: ninguno a menos de 5 km en OpenStreetMap».
- Timeout por servidor 30 → **11 s**.

# Lote v120 (versionCode 120) — PENDIENTE DE PROBAR

## v120 · Cargadores cercanos: aparecen los del parking
Reportado: *«los cargadores que están al lado del Carrefour, a 0,5 km, no los
encuentra y me manda a dos kilómetros»*.

- **Causa**: la búsqueda iba primero a **Photon**, que es un buscador de *sitios con
  nombre*; un cargador sin nombre (un nodo suelto dentro del parking) no entra en su
  índice y por eso no salía, y la lista solo traía los lejanos que sí tenían nombre.
- **Arreglo**: `buscarCercanos` hace **Overpass primero** (consulta geométrica:
  `around:radio` devuelve todo lo que hay, con nombre o sin él) y Photon solo de
  respaldo para radares/gasolineras/parking.
- Se añaden al filtro de cargadores `man_made=charge_point` y
  `amenity=fuel + fuel:electricity=yes`.
- **Tres servidores Overpass** por si uno está saturado: `overpass-api.de`,
  `overpass.kumi.systems`, `overpass.private.coffee`.
- Radio de cargadores de 3 → **5 km** y lista de 12 → **15** resultados.
- **Cargadores automáticos**: los de 900 m se pintan solos en el mapa mientras
  conduces (pref `cargador_auto`, por defecto sí). Mantener pulsado *Cargadores*
  para apagarlos. Mismo mecanismo que las señales (`AUTOS` + `autoPintar`).

# Lote v119 (versionCode 119) — PENDIENTE DE PROBAR

## v119 · Al abrir la app no debe arrancar la ruta ni hablar solo
El usuario (dictado por voz): *«hay un fallo, vas a abrir la aplicación y hasta
dictándome órdenes y activa el GPS y va a no sé dónde»*.

- **Causa**: el constructor de `NavegacionEscena3741` hacía
  `destinos.activo()` → `gps.setDestino(...)`: restauraba el último destino al
  arrancar, calculaba la ruta y el bucle `tick()` llamaba a `voz.procesar(...)`, que
  se ponía a dar indicaciones hacia un sitio que el usuario no había elegido.
- **Arreglo 1**: el último destino se guarda en `ultimoDestino` y **no se arranca**.
  Se retoma solo desde el botón **«Iniciar la marcha»**
  (`retomarUltimoDestino()`), y el panel lo ofrece: «Último: X · toca Iniciar la
  marcha para volver».
- **Arreglo 2**: la voz **solo habla si hay ruta** (`gps.tieneDestino()`); sin ruta
  se resetea y se queda callada (antes avisaba de límites y radares igualmente).

# Lote v118 (versionCode 118) — PENDIENTE DE PROBAR

## v118 · Botón «Iniciar la marcha» y voz menos robótica
Petición del usuario: *«le añadiría un botón de iniciar la marcha, y la voz del GPS
parece un robot malo»*.

- **Iniciar la marcha**: el botón grande del panel pasa de «Vamos» a **«Iniciar la
  marcha»** cuando hay ruta y el mapa no sigue al coche. Al pulsarlo: centra y sigue
  al coche, **enciende la voz** si estaba silenciada y **cierra las listas de ayudas**
  (`AyudasConduccion.ocultarTodo()`), con aviso «En marcha». Sin destino sigue
  abriendo la búsqueda; con el GPS apagado sigue encendiéndolo.
- **Voz** (`VozNavegacion3742.configurarVoz()`):
  - elige la **mejor voz en español** instalada: prioriza `es-ES`, calidad alta
    (`Voice.QUALITY_HIGH`), que no necesite red y que esté instalada (descarta
    `notInstalled`);
  - `setPitch(1.0)`, `setSpeechRate(0.94)` (antes 1.0, sonaba atropellada);
  - `AudioAttributes` con `USAGE_ASSISTANCE_NAVIGATION_GUIDANCE` y
    `CONTENT_TYPE_SPEECH`, para que el coche la trate como navegación (volumen y
    mezcla correctos);
  - si el motor del sistema no tiene español, se reintenta una vez con
    `com.google.android.tts`.

# Lote v117 (versionCode 117) — PENDIENTE DE PROBAR

## v117 · Edificios oscuros y fuera el cuadro de maniobra sin ruta
Con la captura del usuario del 08/11 a las 21:15: los edificios seguían en beige y el
cuadro grande de «Sin destino» con la flecha ocupaba media pantalla.

- **Edificios**: el estilo Liberty ya trae su propia capa `building-3d`, y es una
  **fill-extrusion**, no un relleno. `paleta()` y `paletaGenerica()` solo tocaban
  FillLayer/LineLayer/Background/Raster, así que la extrusión se quedaba con el color
  del estilo (beige claro). Ahora también se tratan las **FillExtrusionLayer**
  (`fillExtrusionColor #33404F`, opacidad 0,95).
- **Sin ruta**: `hueco_maniobra` se oculta, así que desaparece la caja con la flecha y
  la barra azul. Quedan «Sin destino», «¿A dónde vamos?» y el botón grande de elegir
  destino. También se oculta con el GPS apagado.

# Lote v116 (versionCode 116) — PENDIENTE DE PROBAR

## v116 · La maniobra grande solo cuando queda poco
El usuario: *«¿no será mejor que el cuadro de la rotonda / girar a la derecha solo se
muestre cuando falten 200 o 300 metros, y no todo el tiempo, para ahorrar pantalla?»*.

- **Umbral por defecto 300 m**. Si la maniobra está más lejos, el hueco de 140 dp se
  oculta (`hueco_maniobra` GONE) y también «Después: …» y el resumen; la instrucción
  queda en una línea: **«Sigue por <calle>»**. La distancia grande sigue siempre.
- Al llegar a menos de 300 m vuelve el cuadro completo con la flecha, el giro y el
  «Después: …», y lo mismo en el **panel flotante** (`flotManiobra`, `flotSig`,
  `flotResumen`).
- **Pulsación larga en la distancia** para elegir: 300 m → 200 m → 500 m → siempre
  visible (pref `nav_panel/maniobra_umbral`).
- Se restaura solo cuando has llegado, cuando no hay ruta y en el aviso de GPS apagado.

# Lote v115 (versionCode 115) — PENDIENTE DE PROBAR

## v115 · «Buscando la calle…» eterno en la ficha «Dónde estoy»
Con la captura del usuario del 08/11 a las 20:53: coordenadas, precisión y altitud
bien, pero la calle se quedaba en «Buscando la calle…» para siempre.

- Causa: la consulta iba a Photon con `lang=es`; si esa petición falla, no se
  pintaba nada y no había reintento visible.
- **Nominatim primero** (`/reverse?format=jsonv2&zoom=18&addressdetails=1`) que es el
  que ya funciona en la búsqueda de la app, y **Photon como respaldo sin `lang`**.
- Si fallan los dos, la ficha dice **«No he podido leer la calle (motivo)»** (con el
  error de verdad, para poder diagnosticarlo) y añade un botón **Reintentar**.
- Se reintenta como mucho una vez cada 10 s; el hilo nunca se queda «pillado»
  (`catch Throwable`), que era lo que dejaba el aviso fijo.
- La ficha repinta el error también en el refresco periódico.

# Lote v114 (versionCode 114) — PENDIENTE DE PROBAR

## v114 · Botón «Dónde estoy» (posición real, no una ciudad supuesta)
El usuario: *«¿no sería conveniente un botón de localización de dónde estoy, y no dar
por hecho que estoy en una ciudad… el GPS que calcula dónde estoy en el punto exacto
para salir de ruta?»*.

- Botón **«Dónde estoy»** en la fila del mapa 3D (se queda azul mientras está abierto).
- Ficha con: **coordenadas** a 6 decimales, **precisión ±X m**, velocidad y altitud,
  **dirección legible** (calle y número, código postal y ciudad) sacada de Photon en
  español, y el aviso de que la ruta se calcula **desde ese punto del GPS**, no desde
  una ciudad.
- Si aún no hay fix: lo dice claro («todavía no tengo posición del GPS»), en vez de
  inventarse un sitio.
- Se actualiza sola al moverte (más de 15 m) o cada 4 s, sin parpadear, y la
  dirección se vuelve a pedir solo si te alejas más de 40 m.
- `RutaEvApi.direccion(lat, lon)`: Photon `/reverse?limit=1&lang=es`.

# Lote v113 (versionCode 113) — PENDIENTE DE PROBAR

## v113 · Las señales se ven en el mapa (iconos) y salen solas al conducir
El usuario: *«me aparece una lista de señales escrita, pero yo quiero verlas en el
mapa mientras conduzco, no ir a una señal»*.

- **Iconos dibujados a mano** (nada que descargar): STOP (octógono rojo), ceda el
  paso (triángulo), semáforo, badén (triángulo amarillo), señal genérica (disco
  azul), radar (cámara), cargador (rayo verde), gasolinera (surtidor) y
  aparcamiento (P azul). `MapaNav3D.senalBitmap()` / `iconoPoi()`.
- **Capa de símbolos** por tipo: las señales usan `iconImage = Expression.get("sub")`,
  así cada una lleva su icono según `PuntoCercano.sub` (stop, ceda, semaforo,
  baden, senal) rellenado en `RutaEvApi.rellenarPunto`.
- **Señales automáticas**: al conducir se pintan solas las señales de 500 m sin
  pulsar nada, refrescando cada 400 m recorridos o 20 s. **Mantener pulsado** el
  botón *Señales* las activa o desactiva (pref `senales_auto`, por defecto sí).
- Al apagar el botón *Señales* ya no se borran si el modo automático está activo.

# Lote v112 (versionCode 112) — PENDIENTE DE PROBAR

## v112 · Arreglo del mapa en claro y de la búsqueda de sitios
Con la captura del usuario del 08/11 a las 20:14: los botones salían bien, pero
1) el mapa seguía **claro** (mi paleta no se aplicaba) y 2) el panel decía
**«Sin conexión para buscar (OSM) Exception»**.

- **Paleta**: el aviso `onStyleLoaded` llega en algunos equipos antes de que las
  capas se puedan consultar (`getLayer()` devolvía null y se perdía el recoloreado
  entero). Ahora se **reintenta** cada 300 ms hasta que existe `background`/`water`
  y se repite tres pasadas. Además se añade `paletaGenerica()`, que recolorea por
  **palabras del id de la capa** (building, water, park, motorway, primary…), así
  funciona aunque el estilo use otros nombres o cargue en tandas.
- **Búsqueda de sitios**: primero **Photon** (`osm_tag=amenity:charging_station`,
  `highway:speed_camera`, etc., el mismo servicio que ya usa la app) y **Overpass
  solo de respaldo**. Antes solo Overpass: cuando está saturado (HTTP 429/504) no
  devolvía nada y el panel enseñaba «Exception».
- **Caché de 2 minutos** por tipo y zona (si no te has movido más de 800 m): al
  volver a encender un botón se pinta al instante sin consultar.
- **Mensajes legibles**: «OpenStreetMap no contesta (HTTP 429). Toca el botón otra
  vez» en lugar del nombre de la excepción.

# Lote v111 (versionCode 111) — PENDIENTE DE PROBAR

## v111 · Ayudas a la conducción en el mapa 3D (opción 1)
Petición del usuario: *«que tuviera los radares, señales, el límite de velocidad, que
te avisara de cosas, cargadores cercanos con un botón… y colores en el mapa, marcar
bien la ruta»*.

- **Botonera encima del mapa**: `Cargadores · Radares · Señales · Gasolineras ·
  Parking · Radar aquí`. Se enciende y se apaga; el botón activo se pinta en azul.
- **Chinchetas en el 3D** (`MapaNav3D.ponerPuntos`): una fuente GeoJSON por tipo,
  capa de halo + punto con borde blanco. Verde cargadores, rojo radares, ámbar
  gasolineras, azul aparcamientos, blanco señales. Van por debajo de la ruta.
- **Lista de los más cercanos** (panel sobre el mapa): nombre, distancia y detalle
  (potencia/conectores/nº de puntos en cargadores; límite y si es de tramo en
  radares; plazas y tarifa en parkings). Botón **«Ir»** → `escena.elegirDestino`.
- **Datos**: `RutaEvApi.buscarCercanos(lat, lon, tipo, radio)` con Overpass
  (`amenity=charging_station|fuel|parking`, `highway=speed_camera`,
  `highway=stop|give_way|traffic_signals`, `traffic_sign`, `traffic_calming`),
  distancia haversine, orden por cercanía y tope de 25.
- **Radar aquí**: guarda la posición en `nav_radares` y se suma a la lista de
  radares (los de OSM en España son pocos; los tuyos no fallan).
- **Mapa con más color**: edificios `#33404F` (más claros que las calzadas),
  autovías `#4A5A6E`, primarias `#425165`, calles `#323E4D`, agua `#0B2440`.
  Ruta: halo azul translúcido, borde azul marino, línea `#38B6FF` y **filo claro
  `#BFE9FF`** para que se lea de un vistazo.
- Caché: se vuelve a consultar al moverse más de 600 m y, como mucho, cada 45 s.

# Lote v110 (versionCode 110) — PENDIENTE DE PROBAR

## v110 · Un solo botón de Ajustes (se queda el del dock)
El usuario: *«El botón de ajustes está repetido en la pantalla inicial»* y después
*«Que se quede el dock de abajo del todo»*.

- Se quita el chip **«Ajustes»** de la fila de chips del layout (junto a *Vehículo*
  y *3D OFF*) y también su enganche en `MainActivity`, que si no se quedaba con un
  `findViewById` a null.
- El acceso a Ajustes queda solo en el **dock de abajo**, junto a *OBD*, *Viajes*,
  *Noche* y *Split*.
- La fila de arriba se acorta y gana sitio. Nada más cambia.

# Lote v109 (versionCode 109) — PENDIENTE DE PROBAR

## v109 · Avisos del móvil dentro de Nebulosa (lado receptor del Ticker)
El ZIP que pasó el usuario traía la app del móvil (`com.nebulosa.ticker`) pero no el
lado que recibe: su propio LEEME lo decía («falta el lado receptor dentro de
Nebulosa»). Esa parte es la que se ha hecho aquí.

- **Núcleo reutilizado tal cual**: `core/` (Cripto HKDF-SHA256 + AES-256-GCM, Canal,
  MiniJson, Mensaje, ClienteTicker, ColaTicker, Horario) movido a
  `com.nebulosa.carlauncher.ticker.core`, sin tocar nada de la lógica.
- **`TickerReceptor`**: conexión única para toda la app (sobrevive al cambio de
  pantalla), reintentos con espera creciente, pausa, silencio horario e historial de
  los últimos 40 avisos.
- **Búsqueda automática del móvil**: si no se escribe la IP, recorre la Wi-Fi
  (254 equipos, 32 hilos, 400 ms por intento) buscando el puerto 48765. Basta el
  código: no hay que mirar la IP del móvil.
- **`BarraTicker`**: barra oscura que baja desde arriba, con el nombre de la app en
  azul, el título en negrita y el texto; se esconde sola y se encola si llegan varios
  avisos seguidos. Encima de la pantalla de inicio **y** de la de navegación.
- **Chip AVISOS** en la cabecera del inicio (con punto verde/ámbar/rojo según la
  conexión) que abre los ajustes del ticker.
- **`TickerAjustesActivity`**: activar/pausar, código de 16 caracteres, IP opcional,
  botón *Buscar el móvil en esta Wi-Fi*, duración de cada aviso e historial.

# Lote v108 (versionCode 108) — PENDIENTE DE PROBAR

## v108 · Ideas aprovechadas del MainActivity de Claude
Revisado el fichero que pasó el usuario. Se ha traído lo que aporta de verdad a
nuestro panel:

- **Casa y Trabajo**: dos botones en el panel flotante. Un toque → pone el
  destino guardado y arranca la ruta; **pulsación larga** → guarda la posición
  actual como Casa o Trabajo (`DestinosNavegacion3742.setFavorito`). Si no hay
  guardado, lo dice en vez de no hacer nada.
- **Cancelar ruta**: botón en el mismo renglón (`escena.cancelarDestino()` →
  `borrarRuta`), con aviso y refresco del panel.
- **Aviso sonoro de velocidad**: si vas más de 5 km/h por encima del límite de
  la vía (el del OSM que ya usa el HUD), suena un pitido corto
  (`ToneGenerator.TONE_PROP_BEEP2`), con espera de 10 s. Se activa y desactiva
  **manteniendo pulsada la pastilla de velocidad** (`nav_aviso_limite`).
- **Búsqueda a prueba de respuestas viejas**: contador `busquedaId`, como en el
  fichero de Claude, para que una búsqueda lenta no pise a la siguiente.
# Lote v107 (versionCode 107) — PENDIENTE DE PROBAR

## v107 · Menú de Mapas más corto y señales en el mapa 3D
Petición del usuario: *«la opción 2 de los GPS sobra completamente; la 1 está
bastante chula… no parecen las señales, ni la velocidad, ni los límites, ni los
radares»*, y dejar las demás para elegir otro navegador.

- **Menú de Mapas**: ahora es 1 · *Mapa 3D de Nebulosa + instrucciones*, 2 · *GPS
  del coche a pantalla completa*, con la casilla **«Con el panel de
  instrucciones encima»** (por defecto activada, se guarda en `nav_gps_panel`) y
  el botón *Elegir la app de GPS del coche…* + *Recordar elección*. La opción
  «al lado» desaparece.
- **HUD en el mapa 3D** (esquina inferior derecha):
  - **Velocidad** en una pastilla (`62 km/h`).
  - **Límite de la vía** en un disco blanco con anillo rojo; el anillo se pone
    **rojo intenso** si vas más de 5 km/h por encima.
  - **Aviso de radar** (`RADAR · 300 m`) en rojo cuando hay uno delante.
  Los datos los sigue calculando el motor de OSM del inicio
  (`limiteViaKmh`/`distanciaRadarM`) y se publican en prefs
  (`nav_limite_kmh`, `nav_radar_m`) para que esta pantalla los pinte.
- Nuevo `res/values/ids.xml` con los ids del HUD.
# Lote v106 (versionCode 106) — PENDIENTE DE PROBAR

## v106 · Panel flotante translúcido
Petición del usuario: *«haz la tarjeta de opciones del GPS con el fondo negro
mucho más transparente, para ver también más parte del mapa; no la hagas tan
opaca»*.

- Fondo de la columna: `0xF20E1620` (95 %) → **`0xB30E1620` (70 %)**. Se ve el
  mapa del GPS por debajo en toda la columna.
- Tarjeta de maniobra: `0xE6…` (90 %) → **`0xC4…` (77 %)**, algo más clara que el
  resto para que la distancia y la instrucción sigan mandando.
- Todos los textos del panel flotante llevan ahora **sombra** (radio 4, negro al
  80 %): con el fondo translúcido y un mapa claro debajo se leen igual.
# Lote v105 (versionCode 105) — PENDIENTE DE PROBAR

## v105 · Drácula: carroza en el camino y música que cabe
Reporte del usuario (foto): *«en la pantalla de Drácula el carro con los caballos
está desplazado muy a la derecha, el camino marcado por piedras está vacío… y lo
de la música está demasiado grande, abajo queda entrecortado y no hay scroll;
deberían verse las dos cosas: velocímetro y barra de música»*.

- **Carroza sobre el camino**: la posición horizontal ya no se calcula sobre el
  ancho del `CarreteraAnimadaView` (que va con márgenes y por eso caía a la
  derecha), sino sobre el **ancho de pantalla** con `xSegunPantalla(0.46)`
  (0,50 en la vista trasera). Se limita al 18 %–82 % de la vista para que nunca
  se salga. `fondo_dracula_ii_camino_seal` tiene el camino con piedras centrado
  hacia el 38–52 % del ancho: la carroza queda encima.
- **Música compacta**: tarjeta con 10 dp de relleno, carátula 46 dp, botones
  50×46 dp, barra de progreso de 6 dp y menos márgenes. La columna ya no lleva
  `paddingBottom` de 58 dp.
- **Velocímetro más bajo**: por XML 180 dp y el cálculo automático tope 190 dp
  (mínimo 126 dp), de modo que estado + música caben juntos en la pantalla sin
  tener que desplazar.
# Lote v104 (versionCode 104) — PENDIENTE DE PROBAR

## v104 · Nada del GPS del coche sale recortado
Reporte del usuario (foto con el GPS nativo del BYD): *«fíjate que está
recortada la palabra «proyecto»… habría que redimensionar esa pantalla para que
no queden cortadas las cosas»*.

Ese GPS dibuja su interfaz a **todo lo ancho** y no se recoloca cuando se le da
media pantalla (por eso también se veía cortado al partir). Lo que sí podemos
hacer es que nuestra columna no le tape nada:

- **Columna estrecha por defecto en pantalla ancha: 26 %** (antes 34 %). Con esa
  anchura, el buscador y el micrófono del GPS quedan enteros a la vista.
- **Modo compacto automático**: si la columna baja del 30 % del ancho, se oculta
  el dibujo grande de la maniobra y quedan la distancia (24 sp), la instrucción
  (15 sp, hasta 4 líneas) y los botones. Con «Ancho ＋» vuelve el dibujo grande.
- Se mantienen «Ancho −/＋» (20 %–62 %), «◧ Lado» (izquierda/derecha) y el
  recuerdo de lo elegido.
# Lote v103 (versionCode 103) — PENDIENTE DE PROBAR

## v103 · El panel se ajusta a lo que hace falta y «Crear par» sin opciones inútiles
Reporte del usuario (captura en el coche, BYD + GPS nativo): *«sigue viéndose
cortado»*, y en Split: *«quita la segunda opción de crear par con la app Split,
la primera (propia de Nebulosa) funciona»*.

- **Ancho regulable**: en la cabecera del panel flotante hay **«Ancho −»** y
  **«Ancho ＋»** (4 % cada pulsación, entre 20 % y 62 %). Se guarda en
  `nav_panel_ancho` y se recuerda.
- **Lado**: botón **«◧ Lado»** para poner la columna a la **derecha**
  (`nav_panel_derecha`), útil cuando el GPS del coche tiene sus controles a la
  izquierda (buscador, micrófono).
- Por defecto la columna es más estrecha: **34 %** en horizontal (antes 38 %) y
  40 % en vertical.
- Tope de ancho 640 dp (antes 560 dp) para pantallas de coche grandes.
- **«Crear par»** ya no pregunta nada: va directo a **elegir las dos apps**
  (par propio de Nebulosa). La opción de la app Split de terceros se ha quitado.
# Lote v102 (versionCode 102) — PENDIENTE DE PROBAR

## v102 · Opción 2 sin pantalla dividida impuesta y salida clara del GPS
Reporte del usuario (captura con **Magic Earth**): *«no me lo ajusta bien a la
pantalla, corta cosas… y tampoco tiene el botón de salir del GPS»*.

En la captura se ve el problema: Android le dio a Nebulosa casi todo el ancho y
Magic Earth quedó en una franja con su interfaz recortada.

- **`abrirGpsConPanel()` ya no pide pantalla dividida** (`SplitGps.abrirPanelDividido`).
  Va directo al **panel flotante**: el GPS del coche se abre a **pantalla
  completa, sin reajustar**, y Nebulosa ocupa solo una **columna** encima. Nada
  del GPS sale cortado porque su ventana no se toca.
- `comprobarPantallaDividida()` queda neutralizado (ya no lanza el GPS «al
  lado»), y el modo «solo panel» se convierte automáticamente en flotante.
- Columna algo más estrecha en vertical (**42 %**; 38 % en horizontal).
- **Salida clara**: el panel flotante tiene ahora tres botones —
  **Destino**, **Nebulosa** (quita el panel y vuelve al inicio) y
  **Salir** (quita el panel, deja el GPS abierto y cierra la pantalla).
# Lote v101 (versionCode 101) — PENDIENTE DE PROBAR

## v101 · Pares propios de Nebulosa («Crear par» que sí funciona)
Reporte del usuario: *«no me deja crear un nuevo par; al pulsar «Crear par» sale
una lista de los pares que tengo y no funciona»*.

La creación dependía de la app Split de terceros: si no expone su pantalla de
configuración de accesos, `abrirCreador()` solo abría la app y ahí se acababa
todo. Ahora:

- **`ParesNebulosa`** (clase nueva): guarda pares `{nombre, paquete A, paquete
  B}` en `split_pares_nebulosa` y los lanza con las dos mitades de Android
  (`ActivityOptions.setLaunchBounds` + `FLAG_ACTIVITY_LAUNCH_ADJACENT`); si el
  equipo no admite ventanas, abre la primera app y luego la segunda.
- El botón **«Crear par»** pregunta en claro: **«Par propio de Nebulosa (elige
  2 apps)»** o **«Con la app Split…»**. El primero pide *app de la izquierda* y
  *app de la derecha* con la lista de apps instaladas y guarda el par al
  instante; no depende de nadie.
- Los pares propios salen **los primeros** en el panel de Split, con el icono
  de la primera app; tocarlos abre el par y mantener pulsado permite abrirlo o
  **quitarlo**.
- Si no hay ni accesos de la app Split ni pares propios, «Split» va directo a
  «Crear un par» en vez de quedarse en un aviso.
# Lote v100 (versionCode 100) — PENDIENTE DE PROBAR

## v100 · El botón «Split» vuelve a enseñar los accesos directos
Reporte del usuario: *«al pulsar en Split me aparece una serie de opciones y lo
que tiene que aparecer son los accesos directos como me aparecían antes… y no
funciona nada»*.

`SplitDock3726` mostraba un `AlertDialog` con `setItems` → una **lista de texto**
con los nombres de los accesos. Ahora:

- Se abre un panel con los **accesos directos tal cual** (icono de la app + nombre)
  en una fila horizontal desplazable, igual que la tarjeta Split de la pantalla
  principal. Tocar uno lanza el par y cierra el panel.
- **Mantener pulsado** un acceso abre la hoja de siempre (abrir / ocultar /
  abrir la app Split), ahora accesible también desde aquí
  (`AccesosSplit.mostrarOpcionesPublico`).
- Si **no hay accesos guardados**, va directo al creador de pares.
- Si al tocar Android **no deja abrir** el acceso, ya no se queda en un aviso:
  se abre el **diagnóstico** (HOME resuelto, rol HOME de Nebulosa, permiso de
  accesos, app Split instalada y accesos guardados).
- Si **Nebulosa no es la pantalla de inicio**, el panel lo dice y ofrece
  **«Hacer HOME»** (`pedirNebulosaComoHome`): sin ese rol Android no permite
  abrir accesos de otra app y por eso «no funcionaba nada».
# Lote v99 (versionCode 99) — PENDIENTE DE PROBAR EN EL COCHE

## v99 · Panel y buscador, más cómodos en el coche
- **Tarjeta de maniobra**: la flecha, la distancia y la instrucción van en una
  tarjeta negra redondeada con borde azul tenue, así se separan del mapa del GPS
  que hay detrás (antes flotaban sobre el mapa y se mezclaban).
- Distancia más grande y legible, instrucción a 17 sp.
- **Buscador**: al abrirlo con el campo vacío enseña los **últimos destinos**
  (si los hay) y cada resultado muestra la **distancia** (`· 2,3 km`).
# Lote v98 (versionCode 98) — PENDIENTE DE PROBAR EN EL COCHE

## v98 · Pulido general (mapa, panel y voz)
- **Ruta**: halo ancho translúcido bajo el borde y la línea azul → se lee sobre
  asfalto claro y oscuro.
- **Destino**: chincheta roja con punta (bitmap propio, sin depender de fuentes
  ni de imágenes del estilo) además del punto.
- **Cámara**: no se relanza la animación si el coche no se ha movido más de 4 m
  y la vista ya es la correcta → se acabó el temblor; el rumbo del GPS solo se
  acepta con el coche en movimiento (parado el mapa ya no gira solo).
- **Velocidad y llegada**: el renglón de resumen del panel añade `· 63 km/h`, y
  el panel flotante lleva cabecera con la velocidad en grande.
- **Voz**: botón nuevo en la pantalla de navegación («Voz sí» / «Voz no») y en
  la cabecera del panel flotante (🔊/🔇); usa `toggleSilencio()` de la voz y se
  refresca solo.
# Lote v97 (versionCode 97) — PENDIENTE DE PROBAR EN EL COCHE

## v97 · El botón «Destino» funciona con el panel flotante
Reporte del usuario (v96): *«el botón de destino no funciona, lo pulsas y no te
abre el teclado ni nada»*.

Causa: con el panel flotante, la pantalla de Nebulosa está **detrás** del GPS y
el buscador era un `Dialog` de esa actividad (`NavegacionEscena3741.buscarDestino`)
→ se abría en una ventana que no se ve, y la ventana del panel llevaba
`FLAG_NOT_FOCUSABLE`, así que nunca podía coger el teclado.

- **Buscador dentro del panel**: al pulsar «Destino» (o «Vamos» sin destino) se
  despliega en la propia columna un campo «Dirección o lugar», botón «Buscar» y
  la lista de resultados. Hasta 6 resultados; al tocar uno se fija el destino y
  el panel cambia a la maniobra.
- **Teclado**: mientras se busca, la ventana flotante se pone enfocable
  (`focoFlotante(true)`, se le quita `FLAG_NOT_FOCUSABLE`) y se pide el teclado
  al `InputMethodManager`; al cerrar (✕) vuelve a ser no enfocable para no
  molestar al GPS.
- Búsqueda con `RutaEvApi.buscarLugares` (Photon y, si falla, Nominatim) en un
  hilo aparte, usando la última posición conocida como centro.
- Puerta nueva `NavegacionEscena3741.elegirDestino(Lugar)` para fijar destino
  sin pasar por el diálogo.
# Lote v96 (versionCode 96) — PENDIENTE DE PROBAR EN EL COCHE

## v96 · En pantallas estrechas no se parte la pantalla
Reporte del usuario (v95, probando en el **teléfono**, no en el coche): *«al
darle a la última opción parece que nos lleva a dividir, luego se consigue
dividir, pero se gira y se pone en vertical; una cosa rara»*.

- `SplitGps.abrirPanelDividido()` comprueba el ancho en dp: **por debajo de
  560 dp** (un teléfono, sobre todo en vertical) no pide pantalla dividida y
  devuelve `false`, así que Nebulosa va **directo al panel flotante** (columna
  oscura del 46 % en vertical). En la pantalla ancha del coche se sigue
  intentando la dividida de verdad.
- Las activities del launcher llevan `configChanges` (orientación, tamaño,
  `smallestScreenSize`…): al girar el teléfono o al volver del GPS ya no se
  recrean, con lo que desaparecen los parpadeos y la media pantalla girada.
# Lote v95 (versionCode 95) — PENDIENTE DE PROBAR EN EL COCHE

## v95 · El panel flotante se recoloca al girar la pantalla
Reporte del usuario (v94): *«al darle a la última opción, en el teléfono se pone
en vertical, no se cambia, y se ve en una posición rara; creo que era por estar
en vertical en vez de horizontal»*.

- **Ancho recalculado con la pantalla actual**: el panel flotante se creaba con
  el ancho de la pantalla en ese instante y una ventana flotante **no** se
  redimensiona sola. Ahora `ajustarAnchoFlotante()` lee el tamaño real de la
  pantalla (`getCurrentWindowMetrics` en Android 11+ y `getRealMetrics` antes) y
  recoloca la columna con `updateViewLayout` si cambia; se llama en cada refresco
  (700 ms) y en `onConfigurationChanged`.
- En vertical usa el **46 %** del ancho y en horizontal el **38 %**, con tope de
  560 dp, así en el teléfono en vertical entra todo.
- El contenido del panel va dentro de un **ScrollView**: si la pantalla es baja
  (o hay mucho texto de maniobra) se puede desplazar y no se cortan los botones.
# Lote v94 (versionCode 94) — PENDIENTE DE PROBAR EN EL COCHE

## v94 · Menú de Mapas claro y «al lado» sin callejones sin salida
Reporte del usuario (v93): *«Al darle a la opción del navegador (Waze y todo
eso), lo primero que aparece es el navegador completo, la pantalla completa, no
la pantalla dividida»*.

- **Menú nuevo, 3 opciones en orden de utilidad**:
  1. **Mapa 3D de Nebulosa + instrucciones** (`nav_mapas_modo = 2`).
  2. **GPS real del coche (Waze, Maps, BYD…) al lado** (`nav_mapas_modo = 3`).
  3. **GPS a pantalla completa** (`nav_mapas_modo = 1`).
  Debajo, «Elegir la app de GPS del coche…» y «Recordar elección».
- **La opción 2 ya no se queda en «GPS a pantalla completa»**: primero pide a
  Android la **pantalla dividida real** (panel como ventana primaria);
  - si la concede → el GPS del coche entra en la otra mitad;
  - si no → el panel **no pregunta nada**: se pasa solo al modo flotante, abre
    el GPS del coche a pantalla completa y deja el panel como **columna fija de
    la izquierda** (fondo opaco, ya no es una tarjeta translúcida).
- **Arreglado un resto de la v90**: el diálogo de respaldo aún llamaba a
  `abrirGpsEmbebido()` (ActivityView, que no existe en el SDK público) y podía
  dejar la pantalla sin hacer nada. Ahora ese camino está eliminado y, si el
  panel flotante falla, se ofrece abrir el GPS, reintentar el panel o volver al
  mapa 3D.
- La nota del permiso «Mostrar sobre otras apps» se muestra solo cuando hace
  falta.

# Lote v93 (versionCode 93) — PENDIENTE DE PROBAR EN EL COCHE

## v93 · Ruta visible, cámara más cerca y elegir el GPS del coche
Reporte del usuario (captura v92): *«Sigo viéndolo de lejos y no desde atrás.
¿No puedes usar el GPS nativo de BYD en esa pantalla?»*.

- **La ruta azul no se veía**: las capas de la ruta se añadían ANTES de crear
  los edificios en 3D, así que quedaban debajo. Ahora `paleta()` (edificios) se
  aplica primero y `crearCapasNebulosa()` después, con la ruta por encima;
  además cada fuente/capa se crea por separado y se reintenta si falta, y la
  línea es más gruesa (14 px de borde + 9 px azul).
- **Cámara más cerca**: zoom 18 e inclinación 65° (antes 17,3 y 60°), con el
  coche al 70 % de la altura (relleno superior del 40 %).
- **Flecha del coche más grande** (`iconSize` 0,72).
- **Elegir la app de GPS del coche** (nuevo botón en el diálogo de Mapas):
  lista todas las apps instaladas que responden a `geo:` o son
  `CATEGORY_APP_MAPS` (la de BYD, Amap/AutoNavi, Baidu, Maps, Waze, Magic
  Earth…) más las conocidas, guarda la elegida en `Tema.K_APP_NAV` y la abre
  con el panel de Nebulosa flotando encima. Así se puede usar el navegador
  nativo del coche con las instrucciones de Nebulosa a la izquierda.

# Lote v92 (versionCode 92) — PENDIENTE DE PROBAR EN EL COCHE

## v92 · Cámara trasera 3D de conducción y botón 3D/2D
Petición del usuario tras ver la v91: *«¿en el mapa no se puede ver la conducción y
la ruta desde perspectiva trasera en 3D?»*.

- **Inclinación 60°** (antes 55°) y **zoom 17,3**, con el rumbo del coche: la
  perspectiva es la de detrás del coche mirando a la carretera.
- **El coche va abajo**: relleno superior del 34 % del alto del mapa
  (`MapLibreMap.setPadding`), así el punto de mira queda en el tercio inferior y
  se ve más carretera por delante que a la espalda.
- **Flecha propia del coche** dibujada como imagen (chevron blanco con borde
  oscuro y halo azul) sobre el punto; en 3D apunta siempre hacia arriba.
- **Botón 3D / 2D** sobre el mapa: alterna la perspectiva trasera y la vista
  plana con el norte arriba (para mirar el mapa sin que gire).

# Lote v91 (versionCode 91) — PENDIENTE DE PROBAR EN EL COCHE

## v91 · Mapa de navegación 3D real (MapLibre) y vuelta al horizontal
Reporte del usuario (v90, capturas): *«En el teléfono no aparece en horizontal,
solo vertical. Y el gps sigue siendo de juguete. ¿No puede ser algo parecido a
esto?»* (fotos del navegador del BYD: mapa inclinado con edificios 3D y lista de
indicaciones a la izquierda).

- **Horizontal otra vez**: `NavegacionGeneralActivity` vuelve a declarar
  `screenOrientation="landscape"`. En la v90 se quitó para probar la pantalla
  dividida y en el teléfono se abría en vertical.
- **Mapa 3D vectorial (MapLibre Native 11.11)**: nueva clase `MapaNav3D`.
  - Estilo vectorial sin clave de API: `tiles.openfreemap.org/styles/liberty`
    (datos de OpenStreetMap; incluye extrusión de edificios), con
    `…/styles/bright` como segundo intento y, si no hay red o el equipo no
    soporta MapLibre, un estilo raster de OSM generado en el propio código.
  - Cámara de navegación: **zoom 17, inclinación 55°, rumbo del coche** → la
    carretera queda hacia arriba y el horizonte al fondo, como en los navegadores
    del coche (la referencia que mandó el usuario).
  - **Ruta** dibujada como `LineLayer` azul con borde oscuro encima del mapa
    vectorial; **coche** como punto azul con halo y borde blanco; **destino** en
    rojo.
  - Gesto del usuario → suelta el seguimiento (igual que en el mapa propio);
    «Vamos» y «Centrar» lo recuperan.
  - Ciclo de vida del `MapView` enganchado a la actividad; si algo falla, se
    destruye y se sigue usando el `MapaRutaView` de siempre (nunca negro).
- Dependencias: `org.maplibre.gl:android-sdk:11.11.0` y `android.useAndroidX=true`
  (el proyecto no usaba ninguna librería de soporte, así que el cambio es directo).
- **Aspecto de navegador de coche**: paleta nocturna sobre el estilo vectorial
  (fondo azul noche, agua azulada, calles grises, etiquetas claras con halo) y
  **edificios en 3D** por `fill-extrusion` (`render_height`) cuando el estilo no
  los trae. Es el look de las capturas de referencia del BYD.
- El panel de instrucciones de la izquierda y la opción «GPS real + panel
  flotante encima» de la v90 se mantienen.
- CI: Gradle se toma del runner (la acción `setup-gradle` fallaba por el servicio
  de caché) y, si algo falla, el registro de compilación se publica en la
  etiqueta git `log-vNN` para poder leerlo desde aquí.

# Lote v90 (versionCode 90) — PENDIENTE DE PROBAR EN EL COCHE

## v90 · El GPS de verdad (Waze/Maps/Magic Earth) con el panel de Nebulosa al lado
Reporte del usuario (v89): *«No es lo que quiero. Pensaba que podría tener el GPS
(Waze o el que sea) en la derecha, el de todas la vida, no uno del juguete»*.

El diálogo del botón **Mapas** pasa a tener cuatro opciones:

1. **GPS pantalla completa** (lo de antes).
2. **GPS real + panel de Nebulosa encima** (`nav_mapas_modo = 3`, la recomendada):
   abre **la app de siempre** —la de Ajustes → App de navegación, o Google Maps,
   Waze, Magic Earth, OsmAnd, Sygic— **a pantalla completa** y pone el panel de
   instrucciones de Nebulosa como **ventana flotante** en la izquierda (36 % del
   ancho). El mapa es el de verdad, con su zoom, su flecha y su voz; las
   instrucciones de Nebulosa se ven al lado. No depende de que el equipo sepa
   partir la pantalla: solo pide una vez el permiso «Mostrar sobre otras apps».
   - El panel flotante lleva destino, dibujo de la maniobra, distancia,
     instrucción, siguiente calle y resumen (hora de llegada), más los botones
     **Destino** (búsqueda) y **Nebulosa** (volver al panel grande).
   - Mientras el GPS está delante, la pantalla no se pausa: `onPause` mantiene el
     bucle de GPS/ruta/voz y el panel se sigue actualizando cada 700 ms.
3. **GPS real al lado (pantalla dividida de Android)** (`nav_mapas_modo = 4`):
   intenta la pantalla dividida nativa (`SplitGps`): panel como ventana primaria
   y la app de mapas con `FLAG_ACTIVITY_LAUNCH_ADJACENT` (y, si falla, ventanas
   con límites `setLaunchBounds`). Si Android no parte la pantalla, el panel lo
   detecta y ofrece el modo 2.
4. **Nebulosa dividido: mapa propio + instrucciones** (`nav_mapas_modo = 2`), el
   mapa propio con la cámara tipo navegador de la v89.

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
