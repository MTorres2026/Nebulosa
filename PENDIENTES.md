# Pendientes pedidos por el usuario

> **Regla de trabajo (2026-11-08):** NO compilar ni publicar hasta que el usuario
> lo pida. Antes se compilaba en cuanto había un cambio y se le cortaban las
> ideas a medias («te precipitas al compilar»). Se acumulan los cambios y se
> compila cuando lo diga.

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

## 3. Bajar la carroza de Drácula de la primera pared (anotado 2026-11-08, v123)

> «El carro de Drácula de la primera wall, hay que bajarla casi 1 centímetro.»

**Dónde está.** `CarreteraAnimadaView.onDraw`, rama `integradaDracula` sin
`modoTrasero` (fondo Drácula **7**; el 11 es Drácula II y va aparte):

```java
f3 = xSegunPantalla(0.46f, f4);
fMin2 = Math.min(0.93f * f4, height * 0.82f * width2);
f2 = 0.995f;                 // línea del suelo (fracción del alto)
...
float f10 = (f2 * f9) - f8;  // f9 = alto, f8 = traqueteo del carro
```

**Qué hacer.** Bajar la carroza ≈ **1 cm** de pantalla. En Android 1 cm ≈ **63 dp**,
y «casi 1 cm» ≈ **55–60 dp**. Añadir una constante `DESCENSO_CARROZA_DP = 56f`
y aplicarla **solo** a esa rama:

```java
float f10 = (f2 * f9) - f8 + (this.integradaDracula && !this.modoTrasero
        ? dp(DESCENSO_CARROZA_DP) : 0.0f);
```

**Ojo:** `f2 = 0.995f` ya está casi al borde inferior; si con 56 dp se cortan las
ruedas o el sprite sale por abajo, bajar el valor (40, 30…) hasta que apoye
sobre el camino de piedras sin recortarse. **No tocar** la rama no-Drácula (BYD) ni
la de Drácula II (`modoTrasero`), que el usuario no ha pedido cambiar.

**Cómo comprobarlo:** con el fondo Drácula 7 en horizontal, la carroza debe
apoyar sobre el camino del fondo y no flotar. Si el usuario vuelve a decir
«un poco más», es solo ese número.

### 3-bis. Alternativa propuesta por el usuario: mover el FONDO, no el carro

> «Otra solución es cambiar el fondo para adaptarlo a la posición actual del carro.»

**Vale, y es más limpio de lo que parece**, porque el fondo ya se dibuja con
recorte de sobra. En `FondoNebulosaView.onDraw`, la pared normal (`this.foto`):

```java
float fMax2 = Math.max(ancho / foto.ancho, alto / foto.alto);   // cubrir
float alto3 = foto.alto * fMax2;                                 // ≥ alto
float f8 = (alto - alto3) / 2.0f;                                // centrada en vertical
destinoFoto.set(f7, f8, ancho3 + f7, alto3 + f8);
```

Es decir: la foto se escala hasta **cubrir** y se centra; normalmente **sobra
alto por arriba y por abajo**, y ese sobrante (`(alto3 - alto) / 2` por cada
lado) es margen gratis para desplazarla sin que aparezcan huecos.

**Cómo hacerlo (si se elige esta vía).** No bajar el carro, sino **subir el fondo**
≈ 56 dp:

```java
float f8 = ((alto - alto3) / 2.0f) + desplazamientoFondo;   // desplazamientoFondo < 0 sube
```

con `desplazamientoFondo` **acotado** a `±((alto3 - alto) / 2)` para no dejar
ver el hueco. Si el sobrante es pequeño (foto con la misma proporción que la
pantalla), hay que **escalar un poco más** (×1.06–1.10) y así siempre hay
margen: `fMax2 * 1.08f`.

**Ojo con la pared de carretera** (`modoCarretera`, `fotoCarretera`): esa está
anclada **abajo** (`f4 = alto - alto2`), sin margen inferior, así que ahí hay que
escalar antes de desplazar, o no se puede.

**Comparación:**
- **A (bajar el carro, 56 dp):** un número, cero riesgo de huecos. Puede recortar
  las ruedas si ya está al borde.
- **B (subir el fondo):** mueve también el castillo y el cielo (a veces mejor,
  porque el camino es lo que está mal colocado), pero hay que vigilar el recorte
  y el escalado.
- Las dos juntas no: se sumarían.

**Decisión:** el usuario solo lo ha propuesto como alternativa; no ha elegido.
Si dice «hazlo así», hacer B con `desplazamientoFondo` acotado + escala 1.08 solo
si falta margen.

## 4. Sombras blancas en las patas de los caballos (reportado 2026-11-08, v125)

> «En la animación del carro se ven sombras blancas en las patas de los caballos.
> Eso para cuando haya más cambios.»

**No es una sombra: es el polvo.** `CarreteraAnimadaView.dibujarPolvoCarroza()`,
rama `integradaDracula`, pinta 24 círculos con color **`argb(alfa, 154, 137, 112)`**
(un beige claro) y alfa hasta ~136. En una escena nocturna eso se lee como manchas
blancuzcas.

Tres causas, las tres en el mismo sitio:

1. **Se dibuja DESPUÉS del sprite** (`onDraw` llama a `dibujarCoche` y luego a
   `dibujarPolvoCarroza`), así que el polvo cae **encima** de las patas y del carro.
2. Las dos primeras posiciones del array (`0.105f`, `0.205f` del ancho del sprite)
   están justo **sobre las patas de los caballos**, que es la parte izquierda del
   sprite.
3. El color es **claro** (154,137,112) para una escena de noche.

**Arreglo propuesto (siguiente compilación):**
- Llamar a `dibujarPolvoCarroza` **antes** de `dibujarCoche` → el polvo queda detrás.
- Quitar las posiciones `0.105` y `0.205` (patas) y dejar solo las del carro
  (`0.355`, `0.465`, `0.605`, `0.745`).
- Oscurecer a algo tipo `argb(alfa/2, 96, 88, 78)` y bajar el alfa máximo a ~70.

**Ojo con el espejo (fondo 12):** el polvo se calcula con
`destinoSprite.left + width * fracción`, sin tener en cuenta el
`canvas.scale(-1,1)` del sprite, así que en la pared Drácula III sale **al lado
contrario**. Al arreglarlo, invertir la fracción (`1 - fracción`) cuando
`fondo == 12`.

**Nota del usuario:** ya puede borrar el fondo Drácula (7) desde Ajustes; no hace
falta tocarlo en el código.

## 5. Poder elegir el velocímetro (pedido 2026-11-08, v128)

> «Quiero que tengas pendiente una opción nueva para cambiar de velocímetro, para
> que haya varias opciones para elegir y poner en la pantalla principal. Te voy a
> pasar unos diseños para que valores y me digas si lo puedes hacer. Es como
> opción dentro del CAR launcher.»

**Sí se puede.** Es un desplegable de estilos y una clase que sepa pintar cada uno.
Cada estilo es dibujo a mano (Canvas), así que cada uno cuesta su rato; no es
cosmética gratis. El usuario pasará diseños de referencia.

### Plan

1. **Preferencia** `nebulosa_prefs/gauge_estilo` (entero). Por defecto el que se
   elija como principal (hoy: el minimalista de la v128).
2. **`GaugeView.setEstilo(int)`** con métodos separados:
   `dibujarSobrio` (el de la v128), `dibujarCluster` (arco + número + laterales),
   `dibujarLineal` (barra vertical izquierda/derecha + número grande),
   `dibujarAnalogo` (aguja clásica con escala), `dibujarCompacto` (pequeño).
   La API (`setValor`, `setEtiqueta`, `setEstado`, `setColorAcento`) se mantiene.
3. **Selector dentro de la app**: en Ajustes una fila «Velocímetro» que abre un
   diálogo con **minivistas de verdad** (un `GaugeView` pequeño por estilo, con el
   valor 78 de muestra y su nombre debajo), como en la captura que pasó el usuario
   («Selecciona tu Velocímetro», 5 opciones). Al tocar, se guarda y se repinta la
   pantalla principal sin reiniciar.
4. **Los laterales** (Autonomía GOM, Marcha, Modo) hoy son parte del bloque del
   cuadro: en los estilos minimalistas se ocultan; en «Cluster completo» se quedan.

### Cuidados

- El velocímetro se usa en **tres sitios**: pantalla principal, demo de conducción
  (`PantallaConduccionView`) y widgets. Un estilo muy ancho puede descuadrar el
  widget pequeño: cada estilo debe aguantar tamaños pequeños.
- El acento del tema y el modo claro/oscuro tienen que seguir funcionando en todos
  los estilos (`setColorAcento`, `setColoresTexto`).
- **No compilar** al añadirlo hasta que el usuario lo pida (regla de la casa).
