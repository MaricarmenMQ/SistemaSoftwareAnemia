"""Reentrena los modelos con el dataset PROPIO exportado desde la app (botón «Exportar»).

Cada caso del ZIP trae dos etiquetas: la binaria (anemia 0/1, con la que se entrena el modelo)
y la severidad por Hb (sin anemia, leve, moderada, severa), con la que se reporta la sensibilidad
por grado. Ambas se calculan con tres criterios de ajuste por altitud: OMS 2024 (NTS 213, oficial),
CDC 1989 y sin ajuste; el script entrena y evalúa con cada uno para comparar cómo el criterio
cambia el rendimiento (fase 5 de la propuesta).

- Partición por participante (codigo_participante): nunca el mismo niño en entrenamiento y prueba.
- Recorte central igual que la app (recorte_central de app/src/main/assets/modelo/<zona>.json).
- Ajuste fino desde el modelo de Ghana (salidas/<zona>/<zona>.keras) si existe; si no, desde ImageNet.
- Solo usa registros con consentimiento, con Hb y analizados con modelo real o simulado (las fotos
  sirven igual).

Uso:  .venv/Scripts/python entrenar_local.py export1.zip [export2.zip ...] [--zonas conjuntiva palma una]
          [--criterios oms2024 cdc1989 sin_ajuste] [--exportar oms2024]
      --exportar copia a la app el modelo entrenado con ese criterio (por defecto no copia nada).
Salidas: ml/salidas/local/<criterio>/<zona>/ (métricas y modelo)
"""

import argparse
import io
import json
import shutil
import zipfile
from datetime import date
from pathlib import Path

import numpy as np
import pandas as pd
import tensorflow as tf
from PIL import Image, ImageOps
from sklearn.metrics import roc_auc_score
from sklearn.model_selection import StratifiedGroupKFold

import entrenar as e

SALIDAS = e.RAIZ / "salidas" / "local"
GRADOS = ["SIN_ANEMIA", "LEVE", "MODERADA", "SEVERA"]
CRITERIOS = {"oms2024": "oms2024", "cdc1989": "cdc1989", "sin_ajuste": "sin_ajuste"}


def leer_exportes(rutas_zip):
    """Une los CSV de varias exportaciones; las fotos se leen después desde su ZIP."""
    tablas = []
    for ruta in rutas_zip:
        with zipfile.ZipFile(ruta) as z:
            df = pd.read_csv(io.BytesIO(z.read("tamizajes.csv")), dtype={"codigo_participante": str})
        df["zip"] = str(ruta)
        tablas.append(df)
    df = pd.concat(tablas, ignore_index=True)
    df = df[(df.consentimiento.astype(str).str.lower() == "true") & df.hb_observada.notna()]
    # Un mismo niño exportado dos veces: se queda el registro más reciente.
    return df.sort_values("fecha").drop_duplicates(["codigo_participante", "fecha"], keep="last")


def cargar_foto(zip_ruta, entrada, recorte):
    with zipfile.ZipFile(zip_ruta) as z:
        imagen = ImageOps.exif_transpose(Image.open(io.BytesIO(z.read(entrada)))).convert("RGB")
    w, h = imagen.size
    fw, fh = recorte
    cw, ch = int(w * fw), int(h * fh)
    imagen = imagen.crop(((w - cw) // 2, (h - ch) // 2, (w + cw) // 2, (h + ch) // 2))
    return np.asarray(imagen.resize((e.TAM, e.TAM), Image.BILINEAR), dtype=np.float32) / 255.0


def particionar(y, grupos, pliegues):
    """Prueba = un pliegue, validación = otro, el resto entrenamiento (por participante)."""
    n = min(pliegues, len(set(grupos)))
    p = list(StratifiedGroupKFold(n_splits=n, shuffle=True, random_state=e.SEMILLA)
             .split(np.zeros(len(y)), y, grupos))
    prueba, validacion = p[0][1], p[1][1]
    resto = np.setdiff1d(np.arange(len(y)), np.concatenate([prueba, validacion]))
    return resto, validacion, prueba


def sensibilidad_por_grado(severidad, prob, umbral=0.5):
    """Proporción detectada por la IA dentro de cada grado de severidad (por Hb)."""
    salida = {}
    for grado in GRADOS:
        m = severidad == grado
        if m.any():
            clave = "especificidad_sin_anemia" if grado == "SIN_ANEMIA" else f"deteccion_{grado.lower()}"
            valor = (prob[m] < umbral).mean() if grado == "SIN_ANEMIA" else (prob[m] >= umbral).mean()
            salida[clave] = {"n": int(m.sum()), "proporcion": round(float(valor), 3)}
    return salida


def modelo_base(zona):
    ruta = e.SALIDAS / zona / f"{zona}.keras"
    if ruta.exists():
        return tf.keras.models.load_model(ruta), f"ajuste fino desde {ruta.name} (Ghana)"
    modelo, _ = e.construir_modelo()
    return modelo, "desde ImageNet (no se encontró el modelo de Ghana)"


def entrenar_zona(df, zona, criterio, pliegues, epocas):
    recorte = json.loads((e.ASSETS / f"{zona}.json").read_text(encoding="utf-8"))["recorte_central"]
    y = df[f"anemia_{criterio}"].astype(int).to_numpy()
    grupos = df.codigo_participante.to_numpy()
    if len(set(grupos)) < 10 or len(set(y)) < 2:
        return {"omitido": f"datos insuficientes ({len(set(grupos))} participantes, clases {sorted(set(y))})"}
    X = np.stack([cargar_foto(z, f, recorte) for z, f in zip(df.zip, df[f"foto_{zona}"])])
    ent, val, pru = particionar(y, grupos, pliegues)
    tf.keras.utils.set_random_seed(e.SEMILLA)
    modelo, origen = modelo_base(zona)
    modelo.compile(tf.keras.optimizers.Adam(1e-5), "binary_crossentropy", metrics=[tf.keras.metrics.AUC(name="auc")])
    pesos = {c: len(ent) / (2 * max(1, np.sum(y[ent] == c))) for c in (0, 1)}
    modelo.fit(X[ent], y[ent], validation_data=(X[val], y[val]), epochs=epocas, batch_size=16, class_weight=pesos,
               callbacks=[tf.keras.callbacks.EarlyStopping(monitor="val_auc", mode="max", patience=5,
                                                           restore_best_weights=True)], verbose=0)
    prob = modelo.predict(X[pru], verbose=0).ravel()
    reporte = {
        "origen": origen,
        "participantes": int(len(set(grupos))),
        "particion": {"entrenamiento": int(len(ent)), "validacion": int(len(val)), "prueba": int(len(pru))},
        "prevalencia": round(float(y.mean()), 3),
        "prueba_umbral_0_5": e.metricas(y[pru], prob, 0.5) if len(set(y[pru])) == 2 else "una sola clase en prueba",
        "por_severidad": sensibilidad_por_grado(df[f"severidad_{criterio}"].to_numpy()[pru], prob),
    }
    return reporte, modelo


def main():
    p = argparse.ArgumentParser()
    p.add_argument("zips", nargs="+", type=Path)
    p.add_argument("--zonas", nargs="+", default=list(e.MODALIDADES))
    p.add_argument("--criterios", nargs="+", default=list(CRITERIOS), choices=list(CRITERIOS))
    p.add_argument("--exportar", choices=list(CRITERIOS))
    p.add_argument("--pliegues", type=int, default=5)
    p.add_argument("--epocas", type=int, default=30)
    args = p.parse_args()

    df = leer_exportes(args.zips)
    print(f"Registros con consentimiento y Hb: {len(df)} · participantes: {df.codigo_participante.nunique()}")
    resumen = {}
    for criterio in args.criterios:
        for zona in args.zonas:
            resultado = entrenar_zona(df, zona, criterio, args.pliegues, args.epocas)
            reporte, modelo = resultado if isinstance(resultado, tuple) else (resultado, None)
            salida = SALIDAS / criterio / zona
            salida.mkdir(parents=True, exist_ok=True)
            (salida / "metricas.json").write_text(json.dumps(reporte, indent=2, ensure_ascii=False), encoding="utf-8")
            resumen.setdefault(criterio, {})[zona] = reporte
            print(criterio, zona, json.dumps(reporte, ensure_ascii=False)[:400])
            if modelo is not None:
                modelo.save(salida / f"{zona}.keras")
                if args.exportar == criterio:
                    tflite = tf.lite.TFLiteConverter.from_keras_model(modelo).convert()
                    (salida / f"{zona}.tflite").write_bytes(tflite)
                    shutil.copy(salida / f"{zona}.tflite", e.ASSETS / f"{zona}.tflite")
                    config = json.loads((e.ASSETS / f"{zona}.json").read_text(encoding="utf-8"))
                    config["version"] = f"{zona}-local-{criterio}-{date.today().isoformat()}"
                    if isinstance(reporte.get("prueba_umbral_0_5"), dict):
                        config["auc_prueba"] = reporte["prueba_umbral_0_5"]["auc_roc"]
                    (e.ASSETS / f"{zona}.json").write_text(json.dumps(config, indent=2), encoding="utf-8")
                    print(f"  → copiado a la app: {zona}.tflite")
    (SALIDAS / "resumen.json").write_text(json.dumps(resumen, indent=2, ensure_ascii=False), encoding="utf-8")


if __name__ == "__main__":
    main()
