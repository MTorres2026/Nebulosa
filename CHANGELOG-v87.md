# v87 (versionCode 87 / 3.8.0-gps24) — Pantalla principal dividida

Pendiente de compilar en Android Studio (hecho sin SDK de Android a mano).

## Pantalla principal
- **Derecha:** coche animado / escena, sin cambios.
- **Izquierda arriba:** cuadro **ACCESOS** con 6 accesos directos (3 × 2).
  - Toca un hueco «+» para elegir app de la lista.
  - Mantén pulsado un acceso para **Cambiar** o **Quitar**.
  - Se guardan en `nebulosa_prefs` → `accesos_inicio_v1`.
- **Izquierda arriba, a la derecha de los accesos:** cuadro **BATERÍA**
  (algo más estrecho): % (con barra de color), km de autonomía y estado.
  - **Tocar:** «Ajustar batería»: pones el % real que marca el coche y,
    opcionalmente, los km que marca el coche (calibra el consumo kWh/100 km).
  - **Mantener pulsado:** ver el registro.
  - Con OBD real usa el dato del OBD; sin OBD, estima descontando los km
    recorridos por GPS (capacidad y consumo de Ajustes / planificador EV).
- **Izquierda abajo:** música, del mismo ancho que los dos cuadros. El alto de
  la fila superior se adapta para que la música se vea entera.
- Se oculta el velocímetro de la columna izquierda (la pantalla de conducción
  sigue saliendo en marcha). Dock inferior sin cambios.

## Registro de batería (`files/bateria_log.csv`)
- Formato: `fecha;evento;pct;km;metros_totales;timestamp`.
- Se escribe: cada 5 min o al cambiar el %, al pausar, al apagar
  (`ACTION_SHUTDOWN`, `QUICKBOOT_POWEROFF`, pantalla apagada), al cerrar y al
  ajustar. La distancia se guarda también en cada escritura, por si el
  Carlinkit se queda sin corriente de golpe.
- Al arrancar se lee la última línea y se restaura ese % como punto de partida
  (aviso «Batería restaurada: ~78 % · 412 km»).
- Se recorta solo (máx. ~400 líneas).

## Archivos
- Nuevo: `PanelInicio3800.java`.
- Cambiados: `activity_main.xml`, `MainActivity.java`, `app/build.gradle`.
