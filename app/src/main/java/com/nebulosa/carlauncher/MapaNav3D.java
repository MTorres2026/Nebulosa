package com.nebulosa.carlauncher;

import android.app.Activity;
import android.content.Context;
import android.location.Location;
import android.os.Bundle;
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

    /* Paleta oscura tipo navegador de coche (BYD): fondo azul noche, agua
       azulada, calles grises y edificios en 3D. */
    private static final String[][] PALETA = {
            {"background", "#0E1620"},
            {"natural_earth", "#0E1620"},
            {"park", "#12261E"},
            {"park_outline", "#1B3A2C"},
            {"landuse_residential", "#131C27"},
            {"landcover_wood", "#12231C"},
            {"landcover_grass", "#13241D"},
            {"landcover_sand", "#1E2430"},
            {"water", "#0A1F35"},
            {"waterway_river", "#0A1F35"},
            {"waterway_other", "#0A1F35"},
            {"aeroway_fill", "#18202B"},
            {"landuse_hospital", "#1A2230"},
            {"landuse_school", "#1A2230"},
            {"landuse_cemetery", "#16202A"},
            {"building", "#1B2634"},
            {"building-3d", "#243244"},
            {"building_top", "#243244"},
            {"road_mot", "#2A3646"},
            {"motorway", "#2A3646"},
            {"motorway_casing", "#0E1620"},
            {"trunk", "#2A3646"},
            {"primary", "#313E4E"},
            {"secondary", "#333F4F"},
            {"tertiary", "#333F4F"},
            {"minor", "#39465A"},
            {"service", "#2E3A48"},
            {"street", "#39465A"},
            {"path", "#2B3542"},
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
    private MapLibreMap control;
    private Style estilo;
    private boolean listo;
    private int intentoEstilo;
    private boolean siguiendo = true;
    private float rumbo;
    private double lat = Double.NaN;
    private double lon = Double.NaN;
    private double destLat = Double.NaN;
    private double destLon = Double.NaN;
    private String ultimaRuta = "";

    MapaNav3D(Activity actividad, FrameLayout contenedor) {
        this.actividad = actividad;
        this.contenedor = contenedor;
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

    private void alCargarEstilo(Style style) {
        try {
            this.estilo = style;
            style.addSource(new GeoJsonSource(FUENTE_RUTA, "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[]}}"));
            style.addSource(new GeoJsonSource(FUENTE_COCHE, "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":[0,0]}}"));
            style.addSource(new GeoJsonSource(FUENTE_DESTINO, "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":[0,0]}}"));
            style.addLayer(new LineLayer("nebulosa-ruta-borde", FUENTE_RUTA).withProperties(
                    PropertyFactory.lineColor("#0B2A5B"),
                    PropertyFactory.lineWidth(11.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)));
            style.addLayer(new LineLayer("nebulosa-ruta-linea", FUENTE_RUTA).withProperties(
                    PropertyFactory.lineColor("#37A6FF"),
                    PropertyFactory.lineWidth(7.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)));
            style.addLayer(new CircleLayer("nebulosa-destino-punto", FUENTE_DESTINO).withProperties(
                    PropertyFactory.circleRadius(9.0f),
                    PropertyFactory.circleColor("#E5484D"),
                    PropertyFactory.circleStrokeWidth(3.0f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")));
            style.addLayer(new CircleLayer("nebulosa-coche-halo", FUENTE_COCHE).withProperties(
                    PropertyFactory.circleRadius(18.0f),
                    PropertyFactory.circleColor("#332E9BFF")));
            style.addLayer(new CircleLayer("nebulosa-coche-punto", FUENTE_COCHE).withProperties(
                    PropertyFactory.circleRadius(11.0f),
                    PropertyFactory.circleColor("#2E9BFF"),
                    PropertyFactory.circleStrokeWidth(4.0f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")));
            paleta(style);
            listo = true;
            if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                moverCamara(true);
            }
            if (!ultimaRuta.isEmpty()) {
                pintarRuta(ultimaRuta);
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
            if (style.getLayer("building-3d") == null) {
                try {
                    org.maplibre.android.style.layers.FillExtrusionLayer extrusion =
                            new org.maplibre.android.style.layers.FillExtrusionLayer("building-3d", "openmaptiles");
                    extrusion.setSourceLayer("building");
                    extrusion.setMinZoom(15.0f);
                    extrusion.withProperties(
                            PropertyFactory.fillExtrusionColor("#243244"),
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

    boolean listo() {
        return listo;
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
                if (ubicacion.hasBearing()) {
                    rumbo = ubicacion.getBearing();
                }
                actualizarPunto(FUENTE_COCHE, lon, lat);
            }
            destLat = dLat;
            destLon = dLon;
            if (!Double.isNaN(dLat) && !Double.isNaN(dLon)) {
                actualizarPunto(FUENTE_DESTINO, dLon, dLat);
            }
            if (ruta != null && ruta.size() > 1) {
                String json = rutaGeoJson(ruta);
                if (!json.equals(ultimaRuta)) {
                    ultimaRuta = json;
                    pintarRuta(json);
                }
            }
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

    private void pintarRuta(String json) {
        try {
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
                    .zoom(17.0d)
                    .tilt(55.0d)
                    .bearing(rumbo)
                    .build();
            if (inmediato) {
                control.moveCamera(CameraUpdateFactory.newCameraPosition(posicion));
            } else {
                control.animateCamera(CameraUpdateFactory.newCameraPosition(posicion), 700);
            }
        } catch (Throwable unused) {
        }
    }

    void pausar() {
        try {
            if (mapa != null) {
                mapa.onPause();
            }
        } catch (Throwable unused) {
        }
    }

    void reanudar() {
        try {
            if (mapa != null) {
                mapa.onResume();
            }
        } catch (Throwable unused) {
        }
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
