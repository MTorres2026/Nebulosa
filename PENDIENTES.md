# Pendientes pedidos por el usuario

Ordenados por la última petición. No están hechos: están apuntados a propósito.

## 1. Botón «Inicio» en TODAS las pantallas (pedido 2026-11-08, v122)

> «En cualquier parte que entro me gustaría tener un botón de salida siempre,
> un botón que te ayude a cerrar el GPS, a salir, a ir a la pantalla de inicio…
> de cualquier manera que esté abierto, tanto si es nativo como si es el otro o
> el nuestro. Necesito que cualquier pantalla de Nebulosa tenga un botón de
> regresar al inicio limpiamente, sin necesidad de pasar por malabarismos.»

### Qué tiene que cumplir

- **Un botón visible, siempre, en el mismo sitio** (misma esquina y mismo color
  en todas las pantallas): un «Inicio» que se vea sin buscarlo.
- **Cubre todas las pantallas**, sin excepción:
  - nativas: Ajustes, ayuda, buscador, dictado, listas de ayudas, ticker;
  - el GPS propio (mapa 3D MapLibre a pantalla completa);
  - las vistas de navegador externo / web embebida (prefs `nav_mapas_modo` 1/2/3);
  - cualquier diálogo o panel que se abra encima del mapa.
- **Salir es limpiar, no solo cerrar**: parar la ruta, callar la voz y el TTS,
  soltar el GPS si no hay nada más que lo use, cerrar el mapa 3D y volver al
  inicio. Al volver al inicio **no debe quedar ruta ni voz en marcha** (esto ya
  se decidió en v119: al abrir, ni ruta ni voz).
- **Un solo toque.** Nada de mantener pulsado, deslizar, dos toques ni atrás dos
  veces.

### Lo que ya existe (reutilizar, no reinventar)

- `NavegacionGeneralActivity.cerrarPanelYSalir()` — el botón «Salir» del panel
  de navegación (línea ~661). Hace la limpieza buena: es el candidato a
  convertirse en el «Inicio» global.
- `NavegacionGeneralActivity` `R.id.btn_nav_salir` — hace `finish()` a secas.
- `AyudasConduccion.ocultarTodo()` y `NavegacionEscena3741` (`voz.reset()`,
  `gps` sin destino) — las piezas para el apagado ordenado.
- `VozNavegacion3742.cerrar()` y `reset()`.

### Idea de implementación (a revisar al hacerlo)

Un botón flotante «⌂ Inicio» que se añada a la raíz de cada `Activity` y al
`FrameLayout` del mapa 3D desde un único sitio (una clase pequeña tipo
`BotonInicio`), para que no haya que repetir el código en cada pantalla, y que
llame siempre al mismo método de limpieza. Comprobar también las pantallas
estrechas (no tapar controles ni el velocímetro) y que en horizontal quede
donde no estorbe.

## 2. Curvas de verdad en la animación de la carretera (preguntado 2026-11-08, v122)

> «En la animación 3D que tenemos de los coches y los edificios… en vez de que
> sea la carretera recta, si hay una curva que se reproduzca la curva; si es a
> la derecha, que haya una curva de verdad dibujada… manteniendo los edificios
> al lado.»

**Se puede.** La animación es `CarreteraAnimadaView` (882 líneas, dibujada a
mano con `onDraw`/`Path`): hoy pinta una calzada recta con perspectiva falsa y
sprites encima. No usa ningún dato de la ruta, por eso siempre es recta.

### Tres caminos, de menos a más

1. **Curvatura simulada desde la ruta (recomendado, lo más barato).**
   Coger el trozo de ruta que hay por delante (150–300 m) de `NavegacionEscena3741`,
   calcular el **cambio de rumbo** acumulado (`Location.bearingTo` entre puntos) y
   usarlo para: desplazar el punto de fuga a izquierda/derecha, dibujar la
   calzada como una franja que se tuerce, y mover el paisaje y los edificios en
   sentido contrario. Resultado: se ve la curva a derecha o izquierda de verdad,
   sin motor 3D. Riesgo: hay que rehacer el dibujo de la calzada, que es lo que
   da el aspecto actual.
2. **Geometría real en perspectiva.** Proyectar la polilínea real (lat/lon) con
   una cámara, con ancho de calzada y edificios sacados de las huellas de OSM.
   Es escribir un motor 3D pequeño: semanas, y es justo lo que ya hace MapLibre.
3. **Usar el mapa 3D que ya tenemos.** El GPS a pantalla completa (MapLibre) ya
   enseña las curvas reales, los edificios reales y la ruta azul inclinada. La
   carretera animada es un adorno; para conducir, el mapa es el que sirve.

**DECIDIDO (2026-11-08): opción 1.** El usuario pide las curvas simuladas a
partir de la ruta. La 2 y la 3 quedan descartadas como trabajo.

### Cómo hacerlo (plan concreto)

1. `NavegacionEscena3741` ya tiene la ruta y la posición: exponer un método que
   devuelva los puntos de la ruta **entre los próximos 0 y 300 m**
   (`puntosPorDelante(desdeM, hastaM)`), con su rumbo.
2. Calcular `curva` = rumbo(300 m) − rumbo(ahora), normalizado a −180…180.
   Suavizarlo (media de los últimos fotogramas) para que no tiemble.
3. En `CarreteraAnimadaView.onDraw`: mover el **punto de fuga** en X con
   `curva` (p. ej. `curva/180 * 0.35 * ancho`), dibujar los bordes de la calzada
   como dos curvas (no dos rectas) hasta ese punto de fuga, y desplazar el
   paisaje y los edificios de fondo en sentido contrario.
4. Lo de siempre: mismo cochecito, misma paleta, mismos edificios; sin ruta
   (o sin GPS) la calzada vuelve a ser recta y no se rompe nada.
5. Probar a 90 km/h y en horizontal, y comprobar que no baja el rendimiento
   (se dibuja cada 33 ms).
