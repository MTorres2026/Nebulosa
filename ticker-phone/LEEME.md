# Nebulosa Ticker (app de avisos para el móvil)

Muestra las notificaciones del móvil como una barra superior (estilo Drift) y las reenvía a Nebulosa por Wi-Fi (sin Bluetooth),
con cifrado AES-256-GCM y un código de 16 caracteres.

## Compilar (Android Studio o línea de comandos)
    ./gradlew assembleDebug        # APK en app/build/outputs/apk/debug/
Requisitos: JDK 17, Android SDK 34. Sin dependencias externas.

## Uso en el móvil
1. Instala el APK y ábrelo.
2. Concede "Acceso a notificaciones" y "Mostrar sobre otras apps".
3. En MIUI: desactiva el ahorro de batería y activa el inicio automático para esta app.
4. Pon el mismo código en el móvil y en Nebulosa (el móvil actúa de servidor en el puerto 48765).

## Estado honesto
- El protocolo y la lógica (carpeta core) tienen 150 comprobaciones que pasan.
- La capa Android solo se comprobó con piezas simuladas: nunca se compiló contra el SDK real.
- Falta el lado receptor dentro de Nebulosa (barra en la pantalla del coche y ajustes).
