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
