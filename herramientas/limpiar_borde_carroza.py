#!/usr/bin/env python3
"""Elimina el matte blanco de los sprites oblicuos de la carroza (Drácula I).

El recorte original dejó un halo blanco (fondo blanco mezclado en el borde y en
hebras semitransparentes de cola/contorno). Este script:
  1. Deshace la mezcla con blanco en píxeles semitransparentes.
  2. Oscurece cualquier hebra/borde neutro claro cercano al fondo (cola, patas,
     contorno) para que no quede filo blanco; mantiene faroles cálidos y el
     interior del dibujo.
  3. Elimina la última línea opaca clara del contorno.

No redibuja ni cambia la geometría global; solo corrige color/alpha de borde.
Se aplica a carroza_oblicua_parada y a los 6 fotogramas de galope.
NO toca carroza_trasera_transparente (Drácula II, aprobado).

Los originales deben estar en nebulosa_src/sprites_oblicuos_originales/.
"""
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt, binary_erosion

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / 'Nebulosa-fuente/app/src/main/res/drawable-nodpi'
BAK = ROOT / 'nebulosa_src/sprites_oblicuos_originales'
NAMES = ['carroza_oblicua_parada.webp'] + [f'carroza_oblicua_galope_{i}.webp' for i in range(6)]

def lum(c):
    return c[..., 0] * .299 + c[..., 1] * .587 + c[..., 2] * .114

def sat(c):
    mx = c.max(-1); mn = c.min(-1)
    return np.where(mx > 0, (mx - mn) / np.maximum(mx, 1), 0)

def clean(p):
    a = np.array(Image.open(p).convert('RGBA')).astype(np.float64)
    rgb = a[..., :3]; al = a[..., 3]
    solid = al > 128
    dist_bg = distance_transform_edt(solid)
    out = rgb.copy()
    # 1) unmatte against white for partial alpha
    part = (al > 0) & (al < 250)
    af = (al / 255)[..., None]
    unm = np.clip((rgb - (1 - af) * 255) / np.maximum(af, 1e-6), 0, 255)
    out[part] = unm[part]
    L = lum(out); S = sat(out)
    # 2) darken neutral bright strands/edges near background
    edge = (dist_bg <= 12) & (S < 0.34) & (L > 70)
    target = np.minimum(L[edge], 40)
    scale = target / np.maximum(L[edge], 1)
    for c in range(3):
        out[..., c][edge] *= scale
    # 3) remove last opaque bright contour line
    boundary = (al > 128) & ~binary_erosion(al > 128, iterations=1)
    kill = boundary & (lum(out) > 90) & (sat(out) < 0.25)
    al[kill] = 0
    a[..., :3] = np.clip(out, 0, 255); a[..., 3] = al
    return Image.fromarray(a.astype(np.uint8), 'RGBA')

def main():
    for n in NAMES:
        src = BAK / n
        if not src.exists():
            src = RES / n
        clean(src).save(RES / n, 'WEBP', lossless=True, quality=100, method=6)
        print('limpio', n)

if __name__ == '__main__':
    main()
