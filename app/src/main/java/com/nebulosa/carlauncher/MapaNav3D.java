package com.nebulosa.carlauncher;

import android.app.Activity;
import android.content.Context;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.util.ArrayList;
import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.OnMapReadyCallback;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.sources.GeoJsonSource;

/* v91: mapa de navegación 3D de verdad (MapLibre, vectorial).
   Sustituye al mapa de teselas dibujado a mano: mapa con relieve, giro e
   inclinación como en los navegadores, edificios en 3D del estilo y la ruta
   pintada encima. Si no se puede (sin red, sin soporte), el llamante sigue
   usando MapaRutaView: nunca se queda en negro. */
final class MapaNav3D {

    private static final String FUENTE_RUTA = "nebulosa-ruta";
    private static final String FUENTE_COCHE = "nebulosa-coche";
    private static final String FUENTE_DESTINO = "nebulosa-destino";
    /* v140: flechas (chevrones) que avanzan por la ruta hacia el coche. */
    private static final String FUENTE_CHEVRONES = "nebulosa-chevrones";
    /* v111: chinchetas de ayuda a la conducción, una fuente por tipo (sin
       expresiones: más simple y no depende de la versión de MapLibre). */
    private static final String FUENTE_POI = "nebulosa-poi-";
    private static final String[][] POI = {
            {"cargador", "#3DDC84"},
            {"radar", "#FF4D5A"},
            {"gasolinera", "#FFB020"},
            {"parking", "#4FA8FF"},
            {"senal", "#E8EDF5"}
    };
    private final java.util.HashMap<String, String> poiPendientes = new java.util.HashMap<String, String>();

    /* Paleta oscura tipo navegador de coche (BYD): fondo azul noche, agua
       azulada, calles grises y edificios en 3D. */
    private static final String[][] PALETA = {
            {"background", "#0E1620"},
            {"natural_earth", "#0E1620"},
            {"park", "#14291F"},
            {"park_outline", "#1B3A2C"},
            {"landuse_residential", "#131C27"},
            {"landcover_wood", "#12231C"},
            {"landcover_grass", "#13241D"},
            {"landcover_sand", "#1E2430"},
            {"water", "#0B2440"},
            {"waterway_river", "#0A1F35"},
            {"waterway_other", "#0A1F35"},
            {"aeroway_fill", "#18202B"},
            {"landuse_hospital", "#1A2230"},
            {"landuse_school", "#1A2230"},
            {"landuse_cemetery", "#16202A"},
            {"building", "#232E3C"},
            {"building-3d", "#33404F"},
            {"building_top", "#3C4B5C"},
            {"road_mot", "#4A5A6E"},
            {"motorway", "#4A5A6E"},
            {"motorway_casing", "#0B1420"},
            {"trunk", "#48586B"},
            {"primary", "#425165"},
            {"secondary", "#3B4757"},
            {"tertiary", "#3B4757"},
            {"minor", "#323E4D"},
            {"service", "#2A3542"},
            {"street", "#323E4D"},
            {"path", "#242D38"},
            {"rail", "#2B3542"}
    };

    private static final String[] ESTILOS = {
            "https://tiles.openfreemap.org/styles/liberty",
            "https://tiles.openfreemap.org/styles/bright"
    };

    private static final String ESTILO_TESELAS = "{"
            + "\"version\":8,"
            + "\"sources\":{\"osm\":{\"type\":\"raster\","
            + "\"tiles\":[\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\"],"
            + "\"tileSize\":256,\"maxzoom\":19,"
            + "\"attribution\":\"© OpenStreetMap contributors\"}},"
            + "\"layers\":[{\"id\":\"osm\",\"type\":\"raster\",\"source\":\"osm\"}]}";

    private final Activity actividad;
    private final FrameLayout contenedor;
    private MapView mapa;
    private FrameLayout.LayoutParams mapaLp;
    private MapLibreMap control;
    private Style estilo;
    private boolean listo;
    private int intentoEstilo;
    private boolean siguiendo = true;
    /* v92: cámara trasera 3D (perspectiva de conducción) y su interruptor. */
    private boolean en3d = true;
    /* v147: factor de tamaño de los iconos. En la caja del panel (mucho más
       pequeña que la pantalla entera) los iconos a tamaño normal salen enormes. */
    private float escala = 1.0f;
    private boolean paddingPuesto;
    private float rumbo;
    private double lat = Double.NaN;
    private double lon = Double.NaN;
    private double destLat = Double.NaN;
    private double destLon = Double.NaN;
    private String ultimaRuta = "";
    private final ArrayList<double[]> rutaChevrones = new ArrayList<>();
    private int faseChevrones;
    private boolean animandoChevrones;
    private boolean cicloIniciado;
    private boolean apagado;
    private final Runnable tickChevrones = new Runnable() {
        @Override // java.lang.Runnable
        public void run() {
            if (!animandoChevrones) {
                return;
            }
            faseChevrones = (faseChevrones + 1) % 1000;
            pintarChevrones();
            try {
                if (mapa != null) {
                    mapa.postDelayed(this, 280L);
                }
            } catch (Throwable unused) {
            }
        }
    };

    /** Ajusta el tamaño de flecha, chinchetas y chevrones (1.0 = tamaño del GPS). */
    void escalaIconos(float factor) {
        if (factor > 0.1f && factor < 3.0f) {
            this.escala = factor;
        }
    }

    MapaNav3D(Activity actividad, FrameLayout contenedor) {
        this.actividad = actividad;
        this.contenedor = contenedor;
    }

    void setVisibilidad(int visibilidad) {
        if (contenedor != null) {
            contenedor.setVisibility(visibilidad);
        }
    }

    /* GPS apagado: el mapa se destruye Y la caja entera desaparece (antes
       quedaba el cuadro vacío). Mientras esté apagado, reanudar() no hace
       nada, así ningún onResume/refresco vuelve a crear el mapa por su cuenta.
       Al encender, la caja vuelve y el mapa se recrea. Llamarlo varias veces
       seguidas con el mismo valor no cuesta nada. */
    void setApagado(boolean apagado) {
        if (this.apagado == apagado) {
            return;
        }
        this.apagado = apagado;
        if (apagado) {
            pausar();
            setVisibilidad(View.GONE);
        } else {
            setVisibilidad(View.VISIBLE);
            reanudar();
        }
    }

    boolean apagado() {
        return apagado;
    }


    /* Crea el mapa. Todo va protegido: si MapLibre no arranca en este equipo,
       se devuelve false y el llamante se queda con el mapa propio. */
    boolean iniciar(Bundle estado) {
        try {
            MapLibre.getInstance(actividad);
            mapa = new MapView(actividad);
            mapa.onCreate(estado == null ? new Bundle() : estado);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            mapaLp = lp;
            contenedor.addView(mapa, lp);
            mapa.getMapAsync(new OnMapReadyCallback() {
                @Override
                public void onMapReady(MapLibreMap mapLibreMap) {
                    try {
                        control = mapLibreMap;
                        control.getUiSettings().setLogoEnabled(false);
                        control.getUiSettings().setCompassEnabled(false);
                        control.getUiSettings().setRotateGesturesEnabled(true);
                        control.getUiSettings().setTiltGesturesEnabled(true);
                        control.addOnCameraMoveStartedListener(new MapLibreMap.OnCameraMoveStartedListener() {
                            @Override
                            public void onCameraMoveStarted(int motivo) {
                                if (motivo == 1) {
                                    /* gesto del usuario: se suelta el seguimiento */
                                    siguiendo = false;
                                }
                            }
                        });
                        cargarEstilo();
                    } catch (Throwable unused) {
                    }
                }
            });
            return true;
        } catch (Throwable t) {
            if (mapa != null) {
                try {
                    mapa.onDestroy();
                } catch (Throwable unused) {
                }
                mapa = null;
            }
            return false;
        }
    }

    private void cargarEstilo() {
        try {
            if (intentoEstilo < ESTILOS.length) {
                final String url = ESTILOS[intentoEstilo];
                intentoEstilo++;
                control.setStyle(new Style.Builder().fromUri(url), new Style.OnStyleLoaded() {
                    @Override
                    public void onStyleLoaded(Style style) {
                        alCargarEstilo(style);
                    }
                });
            } else {
                control.setStyle(new Style.Builder().fromJson(ESTILO_TESELAS), new Style.OnStyleLoaded() {
                    @Override
                    public void onStyleLoaded(Style style) {
                        alCargarEstilo(style);
                    }
                });
            }
        } catch (Throwable t) {
            if (intentoEstilo < ESTILOS.length + 1) {
                cargarEstilo();
            }
        }
    }

    private static final String VACIO_LINEA = "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[]}}";
    private static final String VACIO_PUNTO = "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":[0,0]}}";

    private volatile int intentosPaleta;

    private void alCargarEstilo(Style style) {
        this.estilo = style;
        arrancarChevrones();
        this.intentosPaleta = 0;
        /* v112: en algunos equipos el estilo avisa de que está cargado ANTES de
           que las capas se puedan consultar, y entonces la paleta no se aplicaba
           (el mapa salía en claro). Ahora se reintenta hasta que la capa de fondo
           existe de verdad. */
        aplicarPaletaCuandoSePueda();
    }

    private void aplicarPaletaCuandoSePueda() {
        try {
            if (mapa == null) {
                return;
            }
            mapa.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (estilo == null || control == null || mapa == null) {
                            return;
                        }
                        boolean hayCapas = estilo.getLayer("background") != null
                                || estilo.getLayer("water") != null;
                        if (!hayCapas && intentosPaleta < 15) {
                            intentosPaleta++;
                            aplicarPaletaCuandoSePueda();
                            return;
                        }
                        intentosPaleta++;
                        paleta(estilo);
                        if (intentosPaleta < 3) {
                            /* Se repite dos veces más: hay estilos que cargan por
                               tandas (primero el fondo, luego calles y edificios). */
                            aplicarPaletaCuandoSePueda();
                            return;
                        }
                        crearCapasNebulosa(estilo);
                        ponerRelleno();
                        listo = true;
                        if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                            moverCamara(true);
                        }
                        if (!ultimaRuta.isEmpty()) {
                            pintarRuta(ultimaRuta);
                        }
                        for (java.util.Map.Entry<String, String> pendiente : poiPendientes.entrySet()) {
                            ponerPuntos(pendiente.getKey(), pendiente.getValue());
                        }
                        poiPendientes.clear();
                    } catch (Throwable unused) {
                    }
                }
            }, 300L);
        } catch (Throwable unused) {
        }
    }

    /* Fuentes y capas de Nebulosa, cada una protegida por si el estilo no las
       admite: así un fallo no deja sin ruta ni sin coche. */
    private void crearCapasNebulosa(Style style) {
        /* v111: primero las chinchetas, para que la ruta quede por encima. */
        for (String[] definicion : POI) {
            String tipo = definicion[0];
            String color = definicion[1];
            try {
                String fuente = FUENTE_POI + tipo;
                if (style.getSourceAs(fuente) == null) {
                    style.addSource(new GeoJsonSource(fuente, VACIO_PUNTO));
                }
                if (style.getLayer(fuente + "-halo") == null) {
                    style.addLayer(new CircleLayer(fuente + "-halo", fuente).withProperties(
                            PropertyFactory.circleRadius(14.0f),
                            PropertyFactory.circleColor(color),
                            PropertyFactory.circleOpacity(0.28f)));
                }
                if (style.getLayer(fuente + "-punto") == null) {
                    style.addLayer(new CircleLayer(fuente + "-punto", fuente).withProperties(
                            PropertyFactory.circleRadius(9.0f),
                            PropertyFactory.circleColor(color),
                            PropertyFactory.circleStrokeWidth(2.5f),
                            PropertyFactory.circleStrokeColor("#FFFFFF"),
                            PropertyFactory.circleOpacity(0.22f)));
                }
                /* v113: icono de verdad en lugar de un punto: señales, radares,
                   cargadores… se ven mientras se conduce sin leer nada. */
                if (style.getLayer(fuente + "-icono") == null) {
                    org.maplibre.android.style.expressions.Expression imagen =
                            "senal".equals(tipo)
                                    ? org.maplibre.android.style.expressions.Expression.get("sub")
                                    : org.maplibre.android.style.expressions.Expression.literal(tipo);
                    style.addLayer(new org.maplibre.android.style.layers.SymbolLayer(fuente + "-icono", fuente)
                            .withProperties(
                                    PropertyFactory.iconImage(imagen),
                                    PropertyFactory.iconSize(0.50f * escala),
                                    PropertyFactory.iconAllowOverlap(true),
                                    PropertyFactory.iconIgnorePlacement(true)));
                }
            } catch (Throwable unused) {
            }
        }
        try {
            if (style.getSourceAs(FUENTE_RUTA) == null) {
                style.addSource(new GeoJsonSource(FUENTE_RUTA, VACIO_LINEA));
            }
        } catch (Throwable unused) {
        }
        /* v140: capa de chevrones encima de la ruta. */
        try {
            if (style.getSourceAs(FUENTE_CHEVRONES) == null) {
                style.addSource(new GeoJsonSource(FUENTE_CHEVRONES,
                        "{\"type\":\"FeatureCollection\",\"features\":[]}"));
            }
            if (style.getImage("nebulosa-chevron") == null) {
                style.addImage("nebulosa-chevron", chevronBitmap());
            }
            if (style.getLayer("nebulosa-chevrones-capa") == null) {
                style.addLayer(new org.maplibre.android.style.layers.SymbolLayer(
                        "nebulosa-chevrones-capa", FUENTE_CHEVRONES).withProperties(
                        PropertyFactory.iconImage("nebulosa-chevron"),
                        PropertyFactory.iconRotate(org.maplibre.android.style.expressions.Expression.get("rumbo")),
                        PropertyFactory.iconSize(0.85f * escala),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true)));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getSourceAs(FUENTE_COCHE) == null) {
                style.addSource(new GeoJsonSource(FUENTE_COCHE, VACIO_PUNTO));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getSourceAs(FUENTE_DESTINO) == null) {
                style.addSource(new GeoJsonSource(FUENTE_DESTINO, VACIO_PUNTO));
            }
        } catch (Throwable unused) {
        }
        /* v98: halo ancho y translúcido por debajo, para que la ruta se lea
           sobre asfalto claro y oscuro. */
        try {
            if (style.getLayer("nebulosa-ruta-halo") == null) {
                style.addLayer(new LineLayer("nebulosa-ruta-halo", FUENTE_RUTA).withProperties(
                        PropertyFactory.lineColor("#552FA8FF"),
                        PropertyFactory.lineWidth(26.0f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-ruta-borde") == null) {
                style.addLayer(new LineLayer("nebulosa-ruta-borde", FUENTE_RUTA).withProperties(
                        PropertyFactory.lineColor("#062A5C"),
                        PropertyFactory.lineWidth(16.0f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-ruta-linea") == null) {
                style.addLayer(new LineLayer("nebulosa-ruta-linea", FUENTE_RUTA).withProperties(
                        PropertyFactory.lineColor("#E8E844"),
                        PropertyFactory.lineWidth(14.0f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-ruta-filo") == null) {
                style.addLayer(new LineLayer("nebulosa-ruta-filo", FUENTE_RUTA).withProperties(
                        PropertyFactory.lineColor("#BFE9FF"),
                        PropertyFactory.lineWidth(3.4f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-destino-punto") == null) {
                style.addLayer(new CircleLayer("nebulosa-destino-punto", FUENTE_DESTINO).withProperties(
                        PropertyFactory.circleRadius(9.0f),
                        PropertyFactory.circleColor("#E5484D"),
                        PropertyFactory.circleStrokeWidth(3.0f),
                        PropertyFactory.circleStrokeColor("#FFFFFF")));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-coche-halo") == null) {
                style.addLayer(new CircleLayer("nebulosa-coche-halo", FUENTE_COCHE).withProperties(
                        PropertyFactory.circleRadius(22.0f),
                        PropertyFactory.circleColor("#332E9BFF")));
            }
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-coche-punto") == null) {
                style.addLayer(new CircleLayer("nebulosa-coche-punto", FUENTE_COCHE).withProperties(
                        PropertyFactory.circleRadius(12.0f),
                        PropertyFactory.circleColor("#2E9BFF"),
                        PropertyFactory.circleStrokeWidth(4.0f),
                        PropertyFactory.circleStrokeColor("#FFFFFF")));
            }
        } catch (Throwable unused) {
        }
        try {
            style.addImage("nebulosa-pin", pinBitmap());
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-destino-pin") == null) {
                style.addLayer(new org.maplibre.android.style.layers.SymbolLayer("nebulosa-destino-pin", FUENTE_DESTINO)
                        .withProperties(
                                PropertyFactory.iconImage("nebulosa-pin"),
                                PropertyFactory.iconSize(0.62f * escala),
                                PropertyFactory.iconAnchor(org.maplibre.android.style.layers.Property.ICON_ANCHOR_BOTTOM),
                                PropertyFactory.iconAllowOverlap(true),
                                PropertyFactory.iconIgnorePlacement(true)));
            }
        } catch (Throwable unused) {
        }
        try {
            style.addImage("nebulosa-flecha", flechaBitmap());
        } catch (Throwable unused) {
        }
        /* v113: iconos de las ayudas a la conducción. */
        try {
            style.addImage("cargador", iconoPoi("cargador"));
            style.addImage("radar", iconoPoi("radar"));
            style.addImage("gasolinera", iconoPoi("gasolinera"));
            style.addImage("parking", iconoPoi("parking"));
            style.addImage("stop", senalBitmap("stop"));
            style.addImage("ceda", senalBitmap("ceda"));
            style.addImage("semaforo", senalBitmap("semaforo"));
            style.addImage("baden", senalBitmap("baden"));
            style.addImage("senal", senalBitmap("senal"));
        } catch (Throwable unused) {
        }
        try {
            if (style.getLayer("nebulosa-flecha-capa") == null) {
                style.addLayer(new org.maplibre.android.style.layers.SymbolLayer("nebulosa-flecha-capa", FUENTE_COCHE)
                        .withProperties(
                                PropertyFactory.iconImage("nebulosa-flecha"),
                                PropertyFactory.iconSize(0.72f * escala),
                                PropertyFactory.iconAllowOverlap(true),
                                PropertyFactory.iconIgnorePlacement(true),
                                PropertyFactory.iconRotate(en3d ? 0.0f : rumbo)));
            }
        } catch (Throwable unused) {
        }
    }

    /* v91: oscurece el estilo (noche) y, si el estilo no trae edificios en 3D,
       los añade con fill-extrusion sobre la capa `building` de OpenMapTiles. */
    private void paleta(Style style) {
        try {
            for (String[] pareja : PALETA) {
                try {
                    String capa = pareja[0];
                    String color = pareja[1];
                    org.maplibre.android.style.layers.Layer existente = style.getLayer(capa);
                    if (existente == null) {
                        continue;
                    }
                    if (existente instanceof org.maplibre.android.style.layers.FillLayer) {
                        existente.setProperties(PropertyFactory.fillColor(color));
                    } else if (existente instanceof org.maplibre.android.style.layers.LineLayer) {
                        existente.setProperties(PropertyFactory.lineColor(color));
                    } else if (existente instanceof org.maplibre.android.style.layers.BackgroundLayer) {
                        existente.setProperties(PropertyFactory.backgroundColor(color));
                    } else if (existente instanceof org.maplibre.android.style.layers.RasterLayer) {
                        existente.setProperties(PropertyFactory.rasterOpacity(0.0f));
                    } else if (existente instanceof org.maplibre.android.style.layers.FillExtrusionLayer) {
                        /* v117: el estilo Liberty YA trae su propia capa de edificios
                           en 3D (building-3d) y es una extrusión, no un relleno: por eso
                           seguían en beige. Aquí se oscurecen. */
                        existente.setProperties(
                                PropertyFactory.fillExtrusionColor(color),
                                PropertyFactory.fillExtrusionOpacity(0.95f));
                    }
                } catch (Throwable unused) {
                }
            }
            /* Textos y etiquetas en claro sobre el fondo oscuro. */
            try {
                for (org.maplibre.android.style.layers.Layer capa : style.getLayers()) {
                    if (capa instanceof org.maplibre.android.style.layers.SymbolLayer) {
                        try {
                            capa.setProperties(
                                    PropertyFactory.textColor("#C8D4E4"),
                                    PropertyFactory.textHaloColor("#0E1620"),
                                    PropertyFactory.textHaloWidth(1.4f));
                        } catch (Throwable unused) {
                        }
                    }
                }
            } catch (Throwable unused) {
            }
            paletaGenerica(style);
            if (style.getLayer("building-3d") == null) {
                try {
                    org.maplibre.android.style.layers.FillExtrusionLayer extrusion =
                            new org.maplibre.android.style.layers.FillExtrusionLayer("building-3d", "openmaptiles");
                    extrusion.setSourceLayer("building");
                    extrusion.setMinZoom(15.0f);
                    extrusion.withProperties(
                            PropertyFactory.fillExtrusionColor("#33404F"),
                            PropertyFactory.fillExtrusionOpacity(0.9f),
                            PropertyFactory.fillExtrusionHeight(
                                    org.maplibre.android.style.expressions.Expression.get("render_height")));
                    style.addLayer(extrusion);
                } catch (Throwable unused) {
                }
            }
        } catch (Throwable unused) {
        }
    }

    /* v112: repaso genérico por el nombre de la capa. Es el que arregla los
       estilos cuyas capas no se llaman como espera la PALETA. */
    private void paletaGenerica(Style style) {
        for (org.maplibre.android.style.layers.Layer capa : style.getLayers()) {
            try {
                String id = capa.getId() == null ? "" : capa.getId().toLowerCase(java.util.Locale.ROOT);
                if (id.startsWith("nebulosa-")) {
                    continue;
                }
                if (capa instanceof org.maplibre.android.style.layers.FillLayer) {
                    int color = colorRelleno(id);
                    if (color != 0) {
                        capa.setProperties(PropertyFactory.fillColor(colorTexto(color)));
                    }
                } else if (capa instanceof org.maplibre.android.style.layers.LineLayer) {
                    int color = colorLinea(id);
                    if (color != 0) {
                        capa.setProperties(PropertyFactory.lineColor(colorTexto(color)));
                    }
                } else if (capa instanceof org.maplibre.android.style.layers.FillExtrusionLayer) {
                    if (id.contains("building")) {
                        capa.setProperties(
                                PropertyFactory.fillExtrusionColor("#33404F"),
                                PropertyFactory.fillExtrusionOpacity(0.95f));
                    }
                } else if (capa instanceof org.maplibre.android.style.layers.BackgroundLayer) {
                    capa.setProperties(PropertyFactory.backgroundColor("#0E1620"));
                } else if (capa instanceof org.maplibre.android.style.layers.SymbolLayer) {
                    capa.setProperties(
                            PropertyFactory.textColor("#C8D4E4"),
                            PropertyFactory.textHaloColor("#0E1620"),
                            PropertyFactory.textHaloWidth(1.4f));
                }
            } catch (Throwable unused) {
            }
        }
    }

    private static String colorTexto(int color) {
        return String.format(java.util.Locale.US, "#%06X", color & 0xFFFFFF);
    }

    private static int colorRelleno(String id) {
        if (id.contains("water")) {
            return 0x0B2440;
        }
        if (id.contains("building")) {
            return 0x232E3C;
        }
        if (id.contains("park") || id.contains("grass") || id.contains("wood") || id.contains("forest")) {
            return 0x14291F;
        }
        if (id.contains("residential") || id.contains("landuse") || id.contains("landcover")) {
            return 0x131C27;
        }
        if (id.contains("sand") || id.contains("aeroway") || id.contains("cemetery") || id.contains("hospital")) {
            return 0x1A2230;
        }
        if (id.contains("pier") || id.contains("bridge_area")) {
            return 0x1A2230;
        }
        return 0;
    }

    private static int colorLinea(String id) {
        if (id.contains("casing") || id.contains("outline")) {
            return 0x0B1420;
        }
        if (id.contains("motorway") || id.contains("trunk")) {
            return 0x4A5A6E;
        }
        if (id.contains("primary")) {
            return 0x425165;
        }
        if (id.contains("secondary") || id.contains("tertiary")) {
            return 0x3B4757;
        }
        if (id.contains("minor") || id.contains("street") || id.contains("residential")) {
            return 0x323E4D;
        }
        if (id.contains("service")) {
            return 0x2A3542;
        }
        if (id.contains("path") || id.contains("track") || id.contains("rail") || id.contains("ferry")) {
            return 0x242D38;
        }
        if (id.contains("boundary") || id.contains("admin")) {
            return 0x2A3A4C;
        }
        return 0;
    }

    boolean listo() {
        return listo;
    }

    /* v141: ¿hay estilo cargado y una posición conocida? Sin esto, el mapa se
       quedaría en negro (cámara sin destino), que es lo que pasó en la demo. */
    boolean conPosicion() {
        return this.listo && !Double.isNaN(this.lat) && !Double.isNaN(this.lon);
    }

    /* v143: en qué punto está el mapa, en una palabra, para poder enseñarlo
       mientras arranca y saber qué falla. */
    String estado() {
        if (mapa == null) {
            return "sin-mapa";
        }
        if (control == null) {
            return "esperando-mapa";
        }
        if (!listo) {
            return "estilo(" + intentosPaleta + ")";
        }
        if (Double.isNaN(lat) || Double.isNaN(lon)) {
            return "estilo-ok/sin-pos";
        }
        return "ok";
    }

    /* v111: pinta (o borra, con cadena vacía) las chinchetas de un tipo. */
    void ponerPuntos(String tipo, String geoJson) {
        if (tipo == null || tipo.length() == 0) {
            return;
        }
        try {
            if (!listo || estilo == null) {
                poiPendientes.put(tipo, geoJson);
                return;
            }
            GeoJsonSource fuente = estilo.getSourceAs(FUENTE_POI + tipo);
            if (fuente != null) {
                fuente.setGeoJson(geoJson == null || geoJson.length() == 0 ? VACIO_PUNTO : geoJson);
            }
        } catch (Throwable unused) {
        }
    }

    boolean siguiendo() {
        return siguiendo;
    }

    void centrar() {
        siguiendo = true;
        moverCamara(true);
    }

    void iniciarNavegacion() {
        siguiendo = true;
        moverCamara(true);
    }

    void zoom(int delta) {
        try {
            if (control == null) {
                return;
            }
            CameraPosition actual = control.getCameraPosition();
            double z = Math.max(4.0d, Math.min(19.0d, actual.zoom + delta));
            control.animateCamera(CameraUpdateFactory.zoomTo((float) z), 400);
        } catch (Throwable unused) {
        }
    }

    /* Llamado desde el panel cada vez que cambian ruta/posición. */
    void actualizar(ArrayList<double[]> ruta, Location ubicacion, double dLat, double dLon, boolean seguir) {
        if (!listo) {
            return;
        }
        try {
            if (ubicacion != null) {
                lat = ubicacion.getLatitude();
                lon = ubicacion.getLongitude();
                /* v98: con el coche parado el rumbo del GPS tiembla y el mapa
                   gira solo; sólo se acepta el rumbo si hay movimiento. */
                if (ubicacion.hasBearing() && (!ubicacion.hasSpeed() || ubicacion.getSpeed() > 1.2f)) {
                    rumbo = ubicacion.getBearing();
                }
                actualizarPunto(FUENTE_COCHE, lon, lat);
            }
            destLat = dLat;
            destLon = dLon;
            /* v143: sin GPS todavía, el mapa se centra en el destino para no
               quedarse en negro esperando una posición que puede no llegar. */
            if (Double.isNaN(lat) && !Double.isNaN(dLat) && !Double.isNaN(dLon)) {
                lat = dLat;
                lon = dLon;
            }
            if (!Double.isNaN(dLat) && !Double.isNaN(dLon)) {
                actualizarPunto(FUENTE_DESTINO, dLon, dLat);
            }
            if (ruta != null && ruta.size() > 1) {
                rutaChevrones.clear();
                rutaChevrones.addAll(ruta);
                pintarChevrones();
                String json = rutaGeoJson(ruta);
                if (!json.equals(ultimaRuta)) {
                    ultimaRuta = json;
                    pintarRuta(json);
                }
            }
            ponerRelleno();
            if (seguir && !Double.isNaN(lat)) {
                siguiendo = true;
                moverCamara(false);
            }
        } catch (Throwable unused) {
        }
    }

    private void actualizarPunto(String fuente, double lonPunto, double latPunto) {
        try {
            GeoJsonSource origen = estilo.getSourceAs(FUENTE_COCHE);
            GeoJsonSource concreto = estilo.getSourceAs(fuente);
            if (concreto != null) {
                concreto.setGeoJson("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":["
                        + lonPunto + "," + latPunto + "]}}");
            }
            if (origen == null) {
                return;
            }
        } catch (Throwable unused) {
        }
    }

    /* v140: flechas que se van moviendo por la ruta hacia el coche. Se recalculan
       cada 280 ms desplazando la fase, así parece que el camino avanza. */
    private void arrancarChevrones() {
        if (animandoChevrones) {
            return;
        }
        animandoChevrones = true;
        try {
            if (mapa != null) {
                mapa.removeCallbacks(tickChevrones);
                mapa.postDelayed(tickChevrones, 280L);
            }
        } catch (Throwable unused) {
        }
    }

    private static final double SEPARACION_CHEVRON_M = 26.0d;

    private void pintarChevrones() {
        try {
            if (!listo || estilo == null || Double.isNaN(lat) || rutaChevrones.size() < 2) {
                return;
            }
            GeoJsonSource fuente = estilo.getSourceAs(FUENTE_CHEVRONES);
            if (fuente == null) {
                return;
            }
            int total = rutaChevrones.size();
            int indiceCoche = 0;
            double mejor = Double.MAX_VALUE;
            for (int i = 0; i < total; i++) {
                double[] p = rutaChevrones.get(i);
                if (p == null || p.length < 2) {
                    continue;
                }
                double d = metrosEntre(lat, lon, p[0], p[1]);
                if (d < mejor) {
                    mejor = d;
                    indiceCoche = i;
                }
            }
            double desfase = ((faseChevrones % 10) / 10.0d) * SEPARACION_CHEVRON_M;
            StringBuilder sb = new StringBuilder(1024);
            sb.append("{\"type\":\"FeatureCollection\",\"features\":[");
            double recorrido = 0.0d;
            double siguiente = desfase;
            boolean primero = true;
            int puestos = 0;
            for (int i = indiceCoche; i < total - 1 && puestos < 36; i++) {
                double[] a = rutaChevrones.get(i);
                double[] b = rutaChevrones.get(i + 1);
                if (a == null || b == null || a.length < 2 || b.length < 2) {
                    continue;
                }
                double tramo = metrosEntre(a[0], a[1], b[0], b[1]);
                if (tramo < 0.5d) {
                    continue;
                }
                float[] rumboTramo = new float[2];
                Location.distanceBetween(a[0], a[1], b[0], b[1], rumboTramo);
                while (siguiente <= (recorrido + tramo) && puestos < 36) {
                    double fraccion = (siguiente - recorrido) / tramo;
                    double la = a[0] + ((b[0] - a[0]) * fraccion);
                    double lo = a[1] + ((b[1] - a[1]) * fraccion);
                    if (!primero) {
                        sb.append(',');
                    }
                    primero = false;
                    sb.append("{\"type\":\"Feature\",\"properties\":{\"rumbo\":")
                            .append(Math.round(rumboTramo[1]))
                            .append("},\"geometry\":{\"type\":\"Point\",\"coordinates\":[")
                            .append(lo).append(',').append(la).append("]}}");
                    siguiente += SEPARACION_CHEVRON_M;
                    puestos++;
                }
                recorrido += tramo;
            }
            sb.append("]}");
            fuente.setGeoJson(sb.toString());
        } catch (Throwable unused) {
        }
    }

    /* Chevron blanco dibujado a mano (sin depender de fuentes ni iconos). */
    private android.graphics.Bitmap chevronBitmap() {
        float densidad = actividad.getResources().getDisplayMetrics().density;
        int tam = Math.max(16, Math.round(30.0f * densidad));
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(
                tam, tam, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        pincel.setStyle(android.graphics.Paint.Style.STROKE);
        pincel.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        pincel.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        pincel.setStrokeWidth(tam * 0.17f);
        pincel.setColor(0xFFFFFFFF);
        android.graphics.Path trazo = new android.graphics.Path();
        trazo.moveTo(tam * 0.22f, tam * 0.62f);
        trazo.lineTo(tam * 0.5f, tam * 0.34f);
        trazo.lineTo(tam * 0.78f, tam * 0.62f);
        canvas.drawPath(trazo, pincel);
        return bitmap;
    }

    private void pintarRuta(String json) {
        try {
            if (estilo != null && estilo.getSourceAs(FUENTE_RUTA) == null) {
                crearCapasNebulosa(estilo);
            }
            GeoJsonSource origen = estilo.getSourceAs(FUENTE_RUTA);
            if (origen != null) {
                origen.setGeoJson(json);
            }
        } catch (Throwable unused) {
        }
    }

    private static String rutaGeoJson(ArrayList<double[]> ruta) {
        int paso = Math.max(1, ruta.size() / 1500);
        StringBuilder sb = new StringBuilder(64 + (ruta.size() / paso) * 22);
        sb.append("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[");
        boolean primero = true;
        for (int i = 0; i < ruta.size(); i += paso) {
            double[] punto = ruta.get(i);
            if (punto == null || punto.length < 2) {
                continue;
            }
            if (!primero) {
                sb.append(',');
            }
            primero = false;
            sb.append('[').append(punto[1]).append(',').append(punto[0]).append(']');
        }
        double[] ultimo = ruta.get(ruta.size() - 1);
        if (ultimo != null && ultimo.length >= 2) {
            sb.append(",[").append(ultimo[1]).append(',').append(ultimo[0]).append(']');
        }
        sb.append("]}}");
        return sb.toString();
    }

    private void moverCamara(boolean inmediato) {
        try {
            if (control == null || Double.isNaN(lat)) {
                return;
            }
            CameraPosition posicion = new CameraPosition.Builder()
                    .target(new LatLng(lat, lon))
                    .zoom(en3d ? 18.0d : 17.0d)
                    .tilt(en3d ? 65.0d : 0.0d)
                    .bearing(en3d ? rumbo : 0.0f)
                    .build();
            if (inmediato) {
                control.moveCamera(CameraUpdateFactory.newCameraPosition(posicion));
                return;
            }
            /* v98: si apenas se ha movido (o está parado), no se relanza la
               animación: así el mapa no tiembla y la batería sufre menos. */
            CameraPosition actual = null;
            try {
                actual = control.getCameraPosition();
            } catch (Throwable unused) {
            }
            if (actual != null && actual.target != null) {
                double objetivoZoom = en3d ? 18.0d : 17.0d;
                double objetivoTilt = en3d ? 65.0d : 0.0d;
                float objetivoRumbo = en3d ? rumbo : 0.0f;
                boolean cerca = metrosEntre(actual.target.getLatitude(), actual.target.getLongitude(), lat, lon) < 4.0d;
                boolean mismaVista = diferenciaRumbo((float) actual.bearing, objetivoRumbo) < 4.0f
                        && Math.abs(actual.zoom - objetivoZoom) < 0.2d
                        && Math.abs(actual.tilt - objetivoTilt) < 2.5d;
                if (cerca && mismaVista) {
                    return;
                }
            }
            control.animateCamera(CameraUpdateFactory.newCameraPosition(posicion), 600);
        } catch (Throwable unused) {
        }
    }

    /* v92: el coche queda en el tercio inferior de la pantalla (como en un
       navegador) en vez de en el centro. Se hace con relleno superior: el
       centro del mapa es el punto al que se mira, y al añadir relleno arriba
       ese centro baja en la pantalla. */
    private void ponerRelleno() {
        try {
            if (paddingPuesto || mapa == null || control == null) {
                return;
            }
            int alto = mapa.getHeight();
            if (alto <= 0) {
                return;
            }
            control.setPadding(0, Math.round(alto * 0.40f), 0, 0);
            paddingPuesto = true;
        } catch (Throwable unused) {
        }
    }

    private static float diferenciaRumbo(float a, float b) {
        float d = ((a - b) % 360.0f + 360.0f) % 360.0f;
        return d > 180.0f ? 360.0f - d : d;
    }

    private static double metrosEntre(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1) * Math.cos(Math.toRadians((lat1 + lat2) / 2.0d));
        return 6371000.0d * Math.sqrt((dLat * dLat) + (dLon * dLon));
    }

    /* v98: chincheta roja con punta para marcar el destino (sin depender de
       imágenes del estilo). */
    /* v113: iconos dibujados a mano (no hay dependencias ni ficheros que
       descargar). Todos de 128 px y se pintan al 62 %. */
    private static android.graphics.Bitmap senalBitmap(String sub) {
        int lado = 128;
        android.graphics.Bitmap bits = android.graphics.Bitmap.createBitmap(
                lado, lado, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas lienzo = new android.graphics.Canvas(bits);
        android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        float c = lado / 2.0f;
        if ("stop".equals(sub)) {
            android.graphics.Path octogono = new android.graphics.Path();
            float r = lado * 0.46f;
            for (int i = 0; i < 8; i++) {
                double ang = Math.toRadians(22.5d + i * 45.0d);
                float x = c + (float) (Math.cos(ang) * r);
                float y = c + (float) (Math.sin(ang) * r);
                if (i == 0) {
                    octogono.moveTo(x, y);
                } else {
                    octogono.lineTo(x, y);
                }
            }
            octogono.close();
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawCircle(c, c, lado * 0.5f, pincel);
            pincel.setColor(0xFFD32029);
            lienzo.drawPath(octogono, pincel);
            pincel.setColor(0xFFFFFFFF);
            pincel.setTextSize(lado * 0.30f);
            pincel.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            pincel.setTextAlign(android.graphics.Paint.Align.CENTER);
            lienzo.drawText("STOP", c, c + lado * 0.11f, pincel);
        } else if ("ceda".equals(sub)) {
            android.graphics.Path triangulo = new android.graphics.Path();
            triangulo.moveTo(c, lado * 0.86f);
            triangulo.lineTo(lado * 0.08f, lado * 0.20f);
            triangulo.lineTo(lado * 0.92f, lado * 0.20f);
            triangulo.close();
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawCircle(c, c, lado * 0.5f, pincel);
            pincel.setColor(0xFFD32029);
            lienzo.drawPath(triangulo, pincel);
            android.graphics.Path interior = new android.graphics.Path();
            interior.moveTo(c, lado * 0.72f);
            interior.lineTo(lado * 0.27f, lado * 0.31f);
            interior.lineTo(lado * 0.73f, lado * 0.31f);
            interior.close();
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawPath(interior, pincel);
        } else if ("semaforo".equals(sub)) {
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawRoundRect(new android.graphics.RectF(lado * 0.30f, lado * 0.06f, lado * 0.70f, lado * 0.94f),
                    lado * 0.14f, lado * 0.14f, pincel);
            pincel.setColor(0xFF1B2430);
            lienzo.drawRoundRect(new android.graphics.RectF(lado * 0.34f, lado * 0.10f, lado * 0.66f, lado * 0.90f),
                    lado * 0.12f, lado * 0.12f, pincel);
            pincel.setColor(0xFFFF4D4D);
            lienzo.drawCircle(c, lado * 0.26f, lado * 0.09f, pincel);
            pincel.setColor(0xFFFFC857);
            lienzo.drawCircle(c, lado * 0.50f, lado * 0.09f, pincel);
            pincel.setColor(0xFF3DDC84);
            lienzo.drawCircle(c, lado * 0.74f, lado * 0.09f, pincel);
        } else if ("baden".equals(sub)) {
            android.graphics.Path triangulo = new android.graphics.Path();
            triangulo.moveTo(c, lado * 0.88f);
            triangulo.lineTo(lado * 0.06f, lado * 0.18f);
            triangulo.lineTo(lado * 0.94f, lado * 0.18f);
            triangulo.close();
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawCircle(c, c, lado * 0.5f, pincel);
            pincel.setColor(0xFFFFC400);
            lienzo.drawPath(triangulo, pincel);
            pincel.setStyle(android.graphics.Paint.Style.STROKE);
            pincel.setStrokeWidth(lado * 0.05f);
            pincel.setColor(0xFF1B2430);
            lienzo.drawPath(triangulo, pincel);
            pincel.setStyle(android.graphics.Paint.Style.FILL);
            android.graphics.Path lomo = new android.graphics.Path();
            lomo.moveTo(lado * 0.30f, lado * 0.68f);
            lomo.quadTo(c, lado * 0.42f, lado * 0.70f, lado * 0.68f);
            pincel.setStyle(android.graphics.Paint.Style.STROKE);
            pincel.setStrokeWidth(lado * 0.07f);
            lienzo.drawPath(lomo, pincel);
            pincel.setStyle(android.graphics.Paint.Style.FILL);
        } else {
            /* Señal genérica: disco azul con borde blanco. */
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawCircle(c, c, lado * 0.48f, pincel);
            pincel.setColor(0xFF1D6FD0);
            lienzo.drawCircle(c, c, lado * 0.39f, pincel);
            pincel.setColor(0xFFFFFFFF);
            pincel.setTextSize(lado * 0.34f);
            pincel.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            pincel.setTextAlign(android.graphics.Paint.Align.CENTER);
            lienzo.drawText("i", c, c + lado * 0.13f, pincel);
        }
        return bits;
    }

    private static android.graphics.Bitmap iconoPoi(String tipo) {
        int lado = 128;
        android.graphics.Bitmap bits = android.graphics.Bitmap.createBitmap(
                lado, lado, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas lienzo = new android.graphics.Canvas(bits);
        android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        float c = lado / 2.0f;
        int color;
        if ("cargador".equals(tipo)) {
            color = 0xFF17A558;
        } else if ("radar".equals(tipo)) {
            color = 0xFFC22B37;
        } else if ("gasolinera".equals(tipo)) {
            color = 0xFFC77C0A;
        } else {
            color = 0xFF1D6FD0;
        }
        pincel.setColor(0xFFFFFFFF);
        lienzo.drawCircle(c, c, lado * 0.5f, pincel);
        pincel.setColor(color);
        lienzo.drawCircle(c, c, lado * 0.42f, pincel);
        pincel.setColor(0xFFFFFFFF);
        if ("cargador".equals(tipo)) {
            android.graphics.Path rayo = new android.graphics.Path();
            rayo.moveTo(lado * 0.56f, lado * 0.18f);
            rayo.lineTo(lado * 0.32f, lado * 0.55f);
            rayo.lineTo(lado * 0.50f, lado * 0.55f);
            rayo.lineTo(lado * 0.44f, lado * 0.82f);
            rayo.lineTo(lado * 0.70f, lado * 0.44f);
            rayo.lineTo(lado * 0.52f, lado * 0.44f);
            rayo.close();
            lienzo.drawPath(rayo, pincel);
        } else if ("radar".equals(tipo)) {
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawRoundRect(new android.graphics.RectF(lado * 0.24f, lado * 0.36f, lado * 0.76f, lado * 0.62f),
                    lado * 0.08f, lado * 0.08f, pincel);
            pincel.setColor(0xFF1B2430);
            lienzo.drawCircle(lado * 0.50f, lado * 0.49f, lado * 0.09f, pincel);
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawRect(lado * 0.30f, lado * 0.24f, lado * 0.44f, lado * 0.34f, pincel);
        } else if ("gasolinera".equals(tipo)) {
            pincel.setColor(0xFFFFFFFF);
            lienzo.drawRoundRect(new android.graphics.RectF(lado * 0.30f, lado * 0.24f, lado * 0.56f, lado * 0.80f),
                    lado * 0.05f, lado * 0.05f, pincel);
            pincel.setColor(0xFF1B2430);
            lienzo.drawRoundRect(new android.graphics.RectF(lado * 0.35f, lado * 0.30f, lado * 0.51f, lado * 0.44f),
                    lado * 0.03f, lado * 0.03f, pincel);
            pincel.setColor(0xFFFFFFFF);
            pincel.setStyle(android.graphics.Paint.Style.STROKE);
            pincel.setStrokeWidth(lado * 0.05f);
            android.graphics.Path manguera = new android.graphics.Path();
            manguera.moveTo(lado * 0.56f, lado * 0.38f);
            manguera.lineTo(lado * 0.70f, lado * 0.38f);
            manguera.lineTo(lado * 0.70f, lado * 0.66f);
            lienzo.drawPath(manguera, pincel);
            pincel.setStyle(android.graphics.Paint.Style.FILL);
        } else {
            pincel.setTextSize(lado * 0.52f);
            pincel.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            pincel.setTextAlign(android.graphics.Paint.Align.CENTER);
            lienzo.drawText("P", c, c + lado * 0.19f, pincel);
        }
        return bits;
    }

    private android.graphics.Bitmap pinBitmap() {
        int lado = 128;
        android.graphics.Bitmap bits = android.graphics.Bitmap.createBitmap(
                lado, lado, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas lienzo = new android.graphics.Canvas(bits);
        android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        android.graphics.Path punta = new android.graphics.Path();
        float cx = lado / 2.0f;
        float radio = lado * 0.27f;
        float cy = lado * 0.34f;
        punta.moveTo(cx, lado * 0.96f);
        punta.lineTo(cx - radio * 0.72f, cy + radio * 0.72f);
        punta.lineTo(cx + radio * 0.72f, cy + radio * 0.72f);
        punta.close();
        pincel.setStyle(android.graphics.Paint.Style.FILL);
        pincel.setColor(0xFFE5484D);
        lienzo.drawPath(punta, pincel);
        lienzo.drawCircle(cx, cy, radio, pincel);
        pincel.setStyle(android.graphics.Paint.Style.STROKE);
        pincel.setStrokeWidth(lado * 0.055f);
        pincel.setColor(0xFFFFFFFF);
        lienzo.drawCircle(cx, cy, radio, pincel);
        pincel.setStyle(android.graphics.Paint.Style.FILL);
        pincel.setColor(0xFFFFFFFF);
        lienzo.drawCircle(cx, cy, radio * 0.36f, pincel);
        return bits;
    }

    /* v92: chevron del coche dibujado por nosotros (sin depender de fuentes). */
    private android.graphics.Bitmap flechaBitmap() {
        int lado = 128;
        android.graphics.Bitmap mapaBits = android.graphics.Bitmap.createBitmap(
                lado, lado, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas lienzo = new android.graphics.Canvas(mapaBits);
        android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        pincel.setStyle(android.graphics.Paint.Style.FILL);
        pincel.setColor(0x552E9BFF);
        lienzo.drawCircle(lado / 2.0f, lado / 2.0f, lado * 0.44f, pincel);
        android.graphics.Path cheuron = new android.graphics.Path();
        float alto = lado * 0.33f;
        float ancho = lado * 0.23f;
        cheuron.moveTo(lado / 2.0f, lado / 2.0f - alto);
        cheuron.lineTo(lado / 2.0f + ancho, lado / 2.0f + alto * 0.75f);
        cheuron.lineTo(lado / 2.0f, lado / 2.0f + alto * 0.3f);
        cheuron.lineTo(lado / 2.0f - ancho, lado / 2.0f + alto * 0.75f);
        cheuron.close();
        pincel.setStyle(android.graphics.Paint.Style.STROKE);
        pincel.setStrokeWidth(lado * 0.06f);
        pincel.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        pincel.setColor(0xFF0B2A5B);
        lienzo.drawPath(cheuron, pincel);
        pincel.setStyle(android.graphics.Paint.Style.FILL);
        pincel.setColor(0xFFFFFFFF);
        lienzo.drawPath(cheuron, pincel);
        return mapaBits;
    }

    boolean en3d() {
        return en3d;
    }

    /* v92: alterna perspectiva trasera 3D y plano (norte arriba). */
    void alternar2d3d() {
        en3d = !en3d;
        siguiendo = true;
        try {
            org.maplibre.android.style.layers.Layer flecha = estilo == null ? null : estilo.getLayer("nebulosa-flecha-capa");
            if (flecha != null) {
                flecha.setProperties(PropertyFactory.iconRotate(en3d ? 0.0f : rumbo));
            }
        } catch (Throwable unused) {
        }
        moverCamara(true);
    }

    /* v145: al cambiar de tamaño la caja, se fuerza al mapa a recomponerse. */
    void refrescar() {
        try {
            if (mapa != null) {
                mapa.requestLayout();
                mapa.invalidate();
            }
        } catch (Throwable unused) {
        }
        moverCamara(true);
    }

    void pausar() {
        animandoChevrones = false;
        /* Destruye el MapView completamente y lo saca del contenedor para que
           no siga dibujando aunque el contenedor esté oculto. */
        try {
            if (mapa != null) {
                mapa.removeCallbacks(tickChevrones);
            }
        } catch (Throwable unused) {}
        try {
            if (mapa != null) {
                mapa.onPause();
            }
        } catch (Throwable unused) {}
        try {
            if (mapa != null) {
                mapa.onDestroy();
            }
        } catch (Throwable unused) {}
        try {
            if (contenedor != null && mapa != null) {
                contenedor.removeView(mapa);
            }
        } catch (Throwable unused) {}
        mapa = null;
        control = null;
        listo = false;
        /* El MapView nuevo que cree reanudar() necesita su propio onStart(). */
        cicloIniciado = false;
    }

    void reanudar() {
        /* Con el GPS apagado no se recrea nada. */
        if (apagado) {
            return;
        }
        /* Si el MapView fue destruido al apagar, lo recreamos desde cero. */
        if (mapa == null) {
            try {
                mapa = new MapView(actividad);
                mapa.onCreate(new Bundle());
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT);
                mapaLp = lp;
                contenedor.addView(mapa, lp);
                mapa.getMapAsync(new OnMapReadyCallback() {
                    @Override
                    public void onMapReady(MapLibreMap mapLibreMap) {
                        try {
                            control = mapLibreMap;
                            control.getUiSettings().setLogoEnabled(false);
                            control.getUiSettings().setCompassEnabled(false);
                            control.getUiSettings().setRotateGesturesEnabled(true);
                            control.getUiSettings().setTiltGesturesEnabled(true);
                            cargarEstilo();
                        } catch (Throwable unused) {
                        }
                    }
                });
            } catch (Throwable t) {
                mapa = null;
            }
        }
        try {
            if (mapa != null) {
                /* v142: faltaba onStart(); sin él el mapa no siempre llega a
                   pintar (el panel se quedaba en negro). */
                if (!this.cicloIniciado) {
                    this.cicloIniciado = true;
                    mapa.onStart();
                }
                mapa.onResume();
            }
        } catch (Throwable unused) {}
    }

    void destruir() {
        try {
            if (mapa != null) {
                mapa.onPause();
                mapa.onStop();
                mapa.onDestroy();
            }
        } catch (Throwable unused) {
        }
        mapa = null;
        control = null;
        estilo = null;
        listo = false;
    }
}
