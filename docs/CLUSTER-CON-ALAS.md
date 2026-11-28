# Cluster con alas: dónde está el código (v137)

Integrado en el proyecto (rama `arena/203e4db6-nebulosa`). No se ha añadido
`SpeedGaugeView.java` como fichero aparte: el diseño vive dentro de
`GaugeView.java` como un sexto estilo, para que funcione igual en la pantalla
principal, en los widgets y en la demo, y para que el selector de Ajustes lo
trate como uno más.

## 1. `GaugeView.java` — constante del estilo

```java
    public static final int ESTILO_ALAS = 5;
```

## 2. `GaugeView.java` — campos de las alas

```java
    private int estado;
    private int estilo = ESTILO_CLUSTER;
    private String alaIzqTitulo = "";
    private String alaIzqValor = "";
    private String alaIzqExtra = "";
    private String alaDerTitulo = "";
    private String alaDerValor = "";
    private String alaDerExtra = "";
```

## 3. `GaugeView.java` — API pública

```java

    /** Datos de las dos alas del cluster ancho. Cadena vacía = línea que no se pinta. */
    public void setAlas(String izqTitulo, String izqValor, String izqExtra,
                        String derTitulo, String derValor, String derExtra) {
        this.alaIzqTitulo = limpio(izqTitulo);
        this.alaIzqValor = limpio(izqValor);
        this.alaIzqExtra = limpio(izqExtra);
        this.alaDerTitulo = limpio(derTitulo);
        this.alaDerValor = limpio(derValor);
        this.alaDerExtra = limpio(derExtra);
        invalidate();
    }

    private String limpio(String texto) {
        if (texto == null) {
            return "";
        }
        String t = texto.trim();
        if (t.length() == 0 || t.startsWith("--") || "null".equals(t)) {
            return "";
        }
        return t;
    }

    private boolean hayAlas() {
        return this.alaIzqValor.length() > 0 || this.alaIzqExtra.length() > 0
                || this.alaDerValor.length() > 0 || this.alaDerExtra.length() > 0;
    }
```

## 4. `GaugeView.java` — rama del `onDraw`

```java
                break;
            case ESTILO_ALAS:
                dibujarAlasCluster(canvas);
                break;
```

## 5. `GaugeView.java` — el dibujo (aro, marcas, marcador y alas)

```java
    /* Cluster ancho con alas laterales (v137): aro de neón con progreso, marcas,
       marcador y dos alas con datos reales a los lados. Si no hay datos, se
       dibuja el cluster estirado para no dejar huecos con «--». */
    private void dibujarAlasCluster(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0.0f || h <= 0.0f) {
            return;
        }
        if (w < (h * 1.15f) || !hayAlas()) {
            dibujarClusterAncho(canvas);
            return;
        }
        float cx = w / 2.0f;
        float cy = h * 0.52f;
        float radio = Math.min(h * 0.44f, w * 0.26f);
        int color = colorEstado();
        float grosor = Math.max(3.5f * densidad(), radio * 0.13f);
        float margen = 6.0f * densidad();
        float alaAncho = (w * 0.5f) - (radio * 1.06f) - margen;

        RectF aro = new RectF(cx - radio, cy - radio, cx + radio, cy + radio);
        this.arcoFondo.setStrokeWidth(grosor);
        canvas.drawArc(aro, 150.0f, 240.0f, false, this.arcoFondo);
        arcoDetallado(canvas, cx, cy, aro, 150.0f, fraccion() * 240.0f, color, grosor);

        /* Aro exterior fino y marcas. */
        float exterior = radio + (grosor * 1.15f);
        RectF aroExterior = new RectF(cx - exterior, cy - exterior, cx + exterior, cy + exterior);
        this.marcas.setStrokeWidth(1.6f * densidad());
        this.marcas.setColor(0x66FFFFFF);
        canvas.drawArc(aroExterior, 150.0f, 240.0f, false, this.marcas);
        for (int i = 0; i <= 36; i++) {
            float ang = (float) Math.toRadians(150.0d + ((240.0d * i) / 36.0d));
            boolean mayor = i % 6 == 0;
            float r1 = exterior + (grosor * 0.25f);
            float r2 = r1 + (grosor * (mayor ? 0.6f : 0.3f));
            this.marcas.setStrokeWidth((mayor ? 2.4f : 1.2f) * densidad());
            this.marcas.setColor(mayor ? 0xE6FFFFFF : 0x66FFFFFF);
            canvas.drawLine((float) (cx + (Math.cos(ang) * r1)), (float) (cy + (Math.sin(ang) * r1)),
                    (float) (cx + (Math.cos(ang) * r2)), (float) (cy + (Math.sin(ang) * r2)), this.marcas);
        }

        /* Marcador blanco en la velocidad actual. */
        float ang = (float) Math.toRadians(150.0d + (fraccion() * 240.0d));
        this.marcas.setStrokeWidth(3.0f * densidad());
        this.marcas.setColor(0xFFFFFFFF);
        float m1 = radio - grosor;
        float m2 = radio + (grosor * 1.9f);
        canvas.drawLine((float) (cx + (Math.cos(ang) * m1)), (float) (cy + (Math.sin(ang) * m1)),
                (float) (cx + (Math.cos(ang) * m2)), (float) (cy + (Math.sin(ang) * m2)), this.marcas);

        /* Número y unidad. */
        this.textoGrande.setTextSize(radio * 0.78f);
        this.textoGrande.setColor(this.colorTextoGrande);
        canvas.drawText(this.textoValor, cx, cy + (radio * 0.22f), this.textoGrande);
        this.textoPequeno.setTextSize(radio * 0.20f);
        this.textoPequeno.setColor(this.colorTextoPequeno);
        String unidad = (this.unidad == null || this.unidad.isEmpty()) ? "km/h" : this.unidad;
        canvas.drawText(unidad, cx, cy + (radio * 0.54f), this.textoPequeno);

        if (alaAncho <= (12.0f * densidad())) {
            return;
        }
        alaCluster(canvas, cx - (radio * 1.06f), alaAncho, cy, radio, color, true);
        alaCluster(canvas, cx + (radio * 1.06f), alaAncho, cy, radio, color, false);
    }

    /** Una de las dos alas: forma curva con degradado y sus tres líneas de texto. */
    private void alaCluster(Canvas canvas, float borde, float ancho, float cy, float radio,
                            int color, boolean izquierda) {
        float fin = izquierda ? borde - ancho : borde + ancho;
        float arriba = cy - (radio * 0.72f);
        float abajo = cy + (radio * 0.62f);
        float signo = izquierda ? -1.0f : 1.0f;

        this.camino.reset();
        this.camino.moveTo(borde, arriba);
        this.camino.cubicTo(borde + (signo * ancho * 0.55f), arriba - (radio * 0.05f),
                fin, arriba + (radio * 0.25f), fin, cy);
        this.camino.cubicTo(fin, cy + (radio * 0.35f),
                borde + (signo * ancho * 0.55f), abajo, borde, abajo);
        this.camino.cubicTo(borde + (signo * ancho * 0.25f), cy + (radio * 0.25f),
                borde + (signo * ancho * 0.25f), cy - (radio * 0.25f), borde, arriba);
        this.camino.close();

        this.relleno.setShader(new LinearGradient(0.0f, arriba, 0.0f, abajo,
                (color & 0xFFFFFF) | 0x33000000, (color & 0xFFFFFF) | 0x0D000000, Shader.TileMode.CLAMP));
        canvas.drawPath(this.camino, this.relleno);
        this.relleno.setShader(null);
        this.bisel.setStyle(Paint.Style.STROKE);
        this.bisel.setMaskFilter(null);
        this.bisel.setStrokeWidth(1.6f * densidad());
        this.bisel.setColor((color & 0xFFFFFF) | 0xAA000000);
        canvas.drawPath(this.camino, this.bisel);

        float centro = izquierda ? borde - (ancho * 0.6f) : borde + (ancho * 0.6f);
        String titulo = izquierda ? this.alaIzqTitulo : this.alaDerTitulo;
        String valor = izquierda ? this.alaIzqValor : this.alaDerValor;
        String extra = izquierda ? this.alaIzqExtra : this.alaDerExtra;

        float tam = Math.max(8.0f * densidad(), radio * 0.155f);
        this.textoZona.setTextSize(tam);
        this.textoZona.setColor(this.colorTextoPequeno);
        if (titulo.length() > 0) {
            canvas.drawText(titulo, centro, cy - (radio * 0.40f), this.textoZona);
        }
        if (valor.length() > 0) {
            this.textoZona.setTextSize(tam * 1.55f);
            this.textoZona.setColor(this.colorTextoGrande);
            this.textoZona.setFakeBoldText(true);
            canvas.drawText(valor, centro, cy - (radio * 0.10f), this.textoZona);
            this.textoZona.setTextSize(tam);
            this.textoZona.setFakeBoldText(false);
        }
        if (extra.length() > 0) {
            this.textoZona.setColor(color);
            canvas.drawText(extra, centro, cy + (radio * 0.24f), this.textoZona);
        }
    }
```

## 6. `MainActivity.java` — alimentarla con datos reales

```java

    /* v137: las alas del cluster ancho solo llevan datos reales; lo que no se
       sabe va vacío y esa línea no se pinta (nada de «--» colgando). */
    private void alimentarAlasGauge() {
        try {
            if (this.gaugeVel == null) {
                return;
            }
            String autonomia = String.valueOf(this.valAutonomia.getText()).trim();
            if (autonomia.startsWith("--")) {
                autonomia = "";
            }
            String cantidad = String.valueOf(this.valCombustible.getText()).trim();
            if (cantidad.startsWith("--")) {
                cantidad = "";
            }
            String etiquetaEnergia = this.lblEnergia == null ? "" : String.valueOf(this.lblEnergia.getText()).trim();
            String extra = cantidad.isEmpty() ? "" : (etiquetaEnergia.isEmpty() ? cantidad : etiquetaEnergia + " " + cantidad);
            String limite = this.limiteViaKmh > 0 ? String.valueOf(this.limiteViaKmh) : "";
            String radar = "";
            if (this.distanciaRadarM > 0.0f && this.distanciaRadarM < 2000.0f) {
                radar = "Radar " + Math.round(this.distanciaRadarM / 10.0f) * 10 + " m";
            }
            boolean millas = Tema.usarMph(this);
            this.gaugeVel.setAlas(millas ? "AUTONOMÍA MI" : "AUTONOMÍA", autonomia, extra,
                    "LÍMITE", limite, radar);
        } catch (Throwable ignorado) {
            // sin datos, el dibujo cae al cluster sin alas
        }
    }
```

## 7. `MainActivity.java` — el ancho depende del estilo

```java
        }
        /* v105: tope más bajo para que velocidad y música quepan juntas sin scroll. */
        int iMax2 = Math.max(dp(126), Math.min(dp(190), height - iDp));
        ViewGroup.LayoutParams layoutParams = this.gaugeVel.getLayoutParams();
        /* v132: el velocímetro es cuadrado y la tarjeta se ajusta a él, así que el
           ancho acompaña a la altura (antes el círculo nadaba en una tarjeta ancha). */
        /* v137: el cluster con alas necesita todo el ancho de la tarjeta; el
           resto de estilos van cuadrados para que la tarjeta no sobre. */
        int ancho = this.gaugeVel.estilo() == GaugeView.ESTILO_ALAS
                ? ViewGroup.LayoutParams.MATCH_PARENT : iMax2;
        if (Math.abs(layoutParams.height - iMax2) > dp(4) || layoutParams.width != ancho) {
            layoutParams.height = iMax2;
            layoutParams.width = ancho;
            this.gaugeVel.setLayoutParams(layoutParams);
        }
        CarreteraAnimadaView carreteraAnimadaView = this.carreteraAnimada;
        if (carreteraAnimadaView == null || !(carreteraAnimadaView.getParent() instanceof View)) {
            return;
```

## 8. `SelectorVelocimetro.java` — el nombre en Ajustes

```java
    static final String[] NOMBRES = {
            "Cluster completo",
            "Minimalista lineal",
            "Sobrio digital",
            "Analógico clásico",
            "Compacto (widget)",
            "Cluster con alas",
            "Aleatorio"
    };

    private static final int ESTILOS = 6;
```

## Cómo usarlo desde fuera

```java
GaugeView cuadro = new GaugeView(contexto);
cuadro.setEstilo(GaugeView.ESTILO_ALAS);      // 5
cuadro.setRango(0f, 180f, 130f);
cuadro.setValor(78f);
cuadro.setEtiqueta("Velocidad", "km/h", 0);
cuadro.setAlas("AUTONOMÍA", "320 km", "Batería 80 %", "LÍMITE", "90", "Radar 500 m");
// cualquier cadena vacía = esa línea no se pinta
```

Con todo vacío, `dibujarAlasCluster()` cae en `dibujarClusterAncho()`: el cuadro
se estira sin alas y nunca aparecen «--».
