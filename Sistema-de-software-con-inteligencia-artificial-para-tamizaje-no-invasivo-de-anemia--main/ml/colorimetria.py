"""Línea base de colorimetría por zona (conjuntiva, palma, uña).

Calcula los mismos índices de color que la app (Colorimetria.kt): CIELAB L*, a*, b*, índice de
eritema ln(R/G)·100 y cromaticidad r, más percentiles, y entrena regresión logística y
gradient boosting con la MISMA partición por participante que entrenar.py. Inspirado en la
colorimetría con smartphone de Wemyss et al. (2023, PLoS ONE), aplicada a nuestras tres zonas
(sin fotografiar el rostro).

Uso:  .venv/Scripts/python colorimetria.py
Salida: ml/salidas/colorimetria/metricas.json
"""

import json
from pathlib import Path

import numpy as np
from PIL import Image
from sklearn.ensemble import GradientBoostingClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import roc_auc_score
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

import entrenar as e

SALIDAS = Path(__file__).parent / "salidas" / "colorimetria"


def rgb_a_lab(rgb):
    """sRGB (N×3, 0–255) → CIELAB D65, igual que Colorimetria.rgbALab en la app."""
    v = rgb / 255.0
    lineal = np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4)
    m = np.array([[0.4124, 0.3576, 0.1805], [0.2126, 0.7152, 0.0722], [0.0193, 0.1192, 0.9505]])
    xyz = lineal @ m.T / np.array([0.95047, 1.0, 1.08883])
    f = np.where(xyz > 216 / 24389, np.cbrt(xyz), (24389 / 27 * xyz + 16) / 116)
    return np.stack([116 * f[:, 1] - 16, 500 * (f[:, 0] - f[:, 1]), 200 * (f[:, 1] - f[:, 2])], axis=1)


def indices(ruta):
    """Índices de color sobre los píxeles visibles (alfa > 128) de la imagen recortada."""
    x = np.asarray(Image.open(ruta).convert("RGBA"), dtype=np.float64)
    px = x[x[..., 3] > 128][:, :3]
    if len(px) < 10:
        px = x[..., :3].reshape(-1, 3)
    r, g, b = px.mean(axis=0)
    lab_medio = rgb_a_lab(np.array([[r, g, b]]))[0]
    lab = rgb_a_lab(px)
    return [
        *lab_medio,                                   # L*, a*, b* del color medio (como la app)
        100 * np.log((r + 1) / (g + 1)),              # índice de eritema
        r / max(r + g + b, 1e-9),                     # cromaticidad r
        *np.percentile(lab[:, 1], [25, 50, 75]),      # dispersión de a*
        lab[:, 0].std(),
    ]


def main():
    SALIDAS.mkdir(parents=True, exist_ok=True)
    reporte = {}
    for nombre, config in e.MODALIDADES.items():
        rutas, y, grupos = e.cargar_indice(e.RAIZ / "datos" / config["datos"])
        ent, val, pru = e.particionar(y, grupos)
        X = np.array([indices(p) for p in rutas])
        ent_total = np.concatenate([ent, val])  # sin búsqueda de hiperparámetros: se usa todo
        resultados = {}
        for etiqueta, modelo in (
            ("logistica", make_pipeline(StandardScaler(), LogisticRegression(max_iter=2000))),
            ("gradient_boosting", make_pipeline(StandardScaler(), GradientBoostingClassifier(random_state=e.SEMILLA))),
        ):
            modelo.fit(X[ent_total], y[ent_total])
            resultados[etiqueta] = round(float(roc_auc_score(y[pru], modelo.predict_proba(X[pru])[:, 1])), 3)
        # Solo índice de eritema y a* (los dos que muestra la app), con regresión logística.
        solo = make_pipeline(StandardScaler(), LogisticRegression(max_iter=2000)).fit(X[ent_total][:, [1, 3]], y[ent_total])
        resultados["logistica_a_y_eritema"] = round(float(roc_auc_score(y[pru], solo.predict_proba(X[pru][:, [1, 3]])[:, 1])), 3)
        reporte[nombre] = {"imagenes_prueba": int(len(pru)), "auc_prueba": resultados}
        print(nombre, resultados)
    (SALIDAS / "metricas.json").write_text(json.dumps(reporte, indent=2, ensure_ascii=False), encoding="utf-8")


if __name__ == "__main__":
    main()
