"""Hemoglobina y anemia según altitud en niños de 6 a 59 meses del Perú (SIEN-HIS, INS/CENAN).

Datos abiertos oficiales (licencia Open Data Commons Attribution):
https://www.datosabiertos.gob.pe/dataset/sien-sistema-de-informaci%C3%B3n-del-estado-nutricional-de-ni%C3%B1os-y-gestantes-per%C3%BA-inscenan
Archivo: "BD SIEN-HIS Niños menores de 5 años 2025" (carpeta Hb, un CSV por DIRESA).

Calcula, por banda de altitud del establecimiento (AlturaREN), la Hb observada y la prevalencia
de anemia con cuatro criterios: sin ajuste, ajuste CDC 1989, ajuste OMS 2024 (NTS N.º 213) y el
diagnóstico que trae el propio SIEN. Sirve para el contexto altitudinal del estudio y para la app.

Uso:  .venv/Scripts/python analizar_sien.py
      (descarga previa: descargar_datos.py sien)
Salidas: ml/salidas/sien/ (tablas CSV, resumen.json, gráfico) y
         app/src/main/assets/contexto/altitud_sien.json
"""

import json
from pathlib import Path

import numpy as np
import pandas as pd

RAIZ = Path(__file__).parent
DATOS = RAIZ / "datos" / "sien" / "ninos_2025"
SALIDAS = RAIZ / "salidas" / "sien"
ASSET = RAIZ.parent / "app" / "src" / "main" / "assets" / "contexto" / "altitud_sien.json"

BANDAS = [0, 1000, 2500, 3200, 3700, 4000, 6000]
ETIQUETAS = ["< 1000", "1000–2499", "2500–3199", "3200–3699", "3700–3999", "≥ 4000"]


def ajuste_oms_2024(altitud):
    """g/dL. OMS 2024 (aplicable desde 500 m): ΔHb(g/L) = 0,0056384·A + 0,0000003·A²."""
    a = np.asarray(altitud, dtype=float)
    return np.where(a >= 500, (0.0056384 * a + 0.0000003 * a ** 2) / 10, 0.0)


def ajuste_cdc_1989(altitud):
    """g/dL. CDC 1989 (aplicable desde 1000 m): −0,032·x + 0,022·x², x = A·0,0033."""
    x = np.asarray(altitud, dtype=float) * 0.0033
    return np.where(np.asarray(altitud) >= 1000, np.maximum(0, -0.032 * x + 0.022 * x ** 2), 0.0)


def con_anemia(hb, edad_meses):
    """Puntos de corte OMS 2024 por edad, sobre la Hb ya ajustada."""
    corte = np.where(np.asarray(edad_meses) < 24, 10.5, 11.0)
    return np.asarray(hb) < corte


def severidad(hb, edad_meses):
    """Grado OMS 2024 sobre la Hb ajustada: sin anemia, leve, moderada, severa."""
    hb = np.asarray(hb)
    menor = np.asarray(edad_meses) < 24
    corte_leve = np.where(menor, 10.5, 11.0)
    corte_moderada = np.where(menor, 9.5, 10.0)
    return np.select([hb >= corte_leve, hb >= corte_moderada, hb >= 7.0], ["sin anemia", "leve", "moderada"],
                     default="severa")


def cargar():
    columnas = ["EdadMeses", "Sexo", "Hemoglobina", "AlturaREN", "Hbc", "Dx_anemia", "DepartamentoREN"]
    partes = []
    for archivo in sorted(DATOS.glob("*/Hb/*.csv")):
        df = pd.read_csv(archivo, encoding="utf-8-sig", usecols=lambda c: c in columnas, low_memory=False)
        df.columns = [c if c != "Dx_Anemia" else "Dx_anemia" for c in df.columns]
        partes.append(df)
    df = pd.concat(partes, ignore_index=True)
    for c in ("EdadMeses", "Hemoglobina", "AlturaREN", "Hbc"):
        df[c] = pd.to_numeric(df[c], errors="coerce")
    total = len(df)
    df = df[df.EdadMeses.between(6, 60, inclusive="left") & df.Hemoglobina.between(4, 20)
            & df.AlturaREN.between(0, 5200)].copy()
    return df, total


def resumir(df):
    df["banda"] = pd.cut(df.AlturaREN, BANDAS, labels=ETIQUETAS, right=False)
    df["anemia_sin_ajuste"] = con_anemia(df.Hemoglobina, df.EdadMeses)
    df["anemia_cdc"] = con_anemia(df.Hemoglobina - ajuste_cdc_1989(df.AlturaREN), df.EdadMeses)
    df["anemia_oms"] = con_anemia(df.Hemoglobina - ajuste_oms_2024(df.AlturaREN), df.EdadMeses)
    df["anemia_sien"] = df.Dx_anemia.astype(str).str.lower().str.contains("anemia")
    g = df.groupby("banda", observed=True)
    tabla = pd.DataFrame({
        "n": g.size(),
        "hb_mediana": g.Hemoglobina.median().round(2),
        "hb_p25": g.Hemoglobina.quantile(0.25).round(2),
        "hb_p75": g.Hemoglobina.quantile(0.75).round(2),
        "prev_sin_ajuste_%": (g.anemia_sin_ajuste.mean() * 100).round(1),
        "prev_cdc_1989_%": (g.anemia_cdc.mean() * 100).round(1),
        "prev_oms_2024_%": (g.anemia_oms.mean() * 100).round(1),
        "prev_dx_sien_%": (g.anemia_sien.mean() * 100).round(1),
    })
    # Severidad con el criterio oficial (OMS 2024 / NTS 213).
    df["severidad_oms"] = severidad(df.Hemoglobina - ajuste_oms_2024(df.AlturaREN), df.EdadMeses)
    sev = pd.crosstab(df.banda, df.severidad_oms, normalize="index").mul(100).round(1)
    for grado in ("leve", "moderada", "severa"):
        tabla[f"oms_{grado}_%"] = sev.get(grado, 0.0)
    return tabla


def comparar_3700(df):
    """Prevalencia (OMS 2024) e IC 95 % por aproximación normal: < 3700 vs. ≥ 3700 m."""
    filas = {}
    for nombre, sub in (("< 3700 m", df[df.AlturaREN < 3700]), ("≥ 3700 m", df[df.AlturaREN >= 3700])):
        p = sub.anemia_oms.mean()
        e = 1.96 * np.sqrt(p * (1 - p) / len(sub))
        filas[nombre] = {"n": len(sub), "prev_oms_2024_%": round(p * 100, 1),
                         "ic95_%": f"{(p - e) * 100:.1f}–{(p + e) * 100:.1f}",
                         "prev_cdc_1989_%": round(sub.anemia_cdc.mean() * 100, 1),
                         "hb_mediana": round(sub.Hemoglobina.median(), 2)}
    return pd.DataFrame(filas).T


def curva(df):
    """Mediana de Hb observada por tramos de 250 m (solo tramos con ≥ 500 registros)."""
    tramos = (df.AlturaREN // 250 * 250).astype(int)
    c = df.groupby(tramos).Hemoglobina.agg(["size", "median"]).rename(columns={"size": "n", "median": "hb_mediana"})
    return c[c.n >= 500]


def main():
    SALIDAS.mkdir(parents=True, exist_ok=True)
    df, total = cargar()
    print(f"Registros leídos: {total:,} · válidos 6–59 meses: {len(df):,}")

    nacional = resumir(df)
    puno_df = df[df.DepartamentoREN.astype(str).str.upper() == "PUNO"].copy()
    puno = resumir(puno_df)
    corte = comparar_3700(df)
    corte_puno = comparar_3700(puno_df)
    nacional.to_csv(SALIDAS / "bandas_altitud_peru.csv", encoding="utf-8-sig")
    puno.to_csv(SALIDAS / "bandas_altitud_puno.csv", encoding="utf-8-sig")
    corte.to_csv(SALIDAS / "comparacion_3700m_peru.csv", encoding="utf-8-sig")
    corte_puno.to_csv(SALIDAS / "comparacion_3700m_puno.csv", encoding="utf-8-sig")
    tramos = curva(df)
    tramos.to_csv(SALIDAS / "hb_por_tramo_250m.csv", encoding="utf-8-sig")
    print("\nPerú\n", nacional.to_string(), "\n\nPuno\n", puno.to_string())
    print("\n< 3700 vs ≥ 3700 m · Perú\n", corte.to_string(), "\n\nPuno\n", corte_puno.to_string())

    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    fig, ax = plt.subplots(1, 2, figsize=(12, 4.5))
    ax[0].plot(tramos.index, tramos.hb_mediana, marker="o", color="#9C2C3D")
    ax[0].axvline(3700, ls="--", color="gray")
    ax[0].set(xlabel="Altitud del establecimiento (m s. n. m.)", ylabel="Hb observada, mediana (g/dL)",
              title="Hb observada según altitud (6–59 meses)")
    x = np.arange(len(nacional))
    for i, (col, nombre) in enumerate([("prev_sin_ajuste_%", "Sin ajuste"), ("prev_cdc_1989_%", "CDC 1989"),
                                       ("prev_oms_2024_%", "OMS 2024")]):
        ax[1].bar(x + (i - 1) * 0.27, nacional[col], width=0.27, label=nombre)
    ax[1].set_xticks(x, nacional.index, rotation=20)
    ax[1].set(ylabel="Prevalencia de anemia (%)", title="Anemia según criterio de ajuste")
    ax[1].legend()
    fig.suptitle("SIEN-HIS 2025, INS/CENAN (datos abiertos)")
    fig.tight_layout()
    fig.savefig(SALIDAS / "hb_y_anemia_por_altitud.png", dpi=150)

    contexto = {
        "fuente": "SIEN-HIS 2025, INS/CENAN, datos abiertos (Open Data Commons Attribution)",
        "poblacion": "Niños de 6 a 59 meses atendidos en establecimientos del MINSA",
        "criterio": "Ajuste OMS 2024 (NTS N.º 213-MINSA/DGIESP-2024) y cortes OMS por edad",
        "bandas": [
            {"desde": BANDAS[i], "hasta": BANDAS[i + 1], "etiqueta": ETIQUETAS[i],
             "n": int(nacional.loc[ETIQUETAS[i], "n"]),
             "hb_mediana": float(nacional.loc[ETIQUETAS[i], "hb_mediana"]),
             "prevalencia_oms_2024": float(nacional.loc[ETIQUETAS[i], "prev_oms_2024_%"]),
             "prevalencia_sin_ajuste": float(nacional.loc[ETIQUETAS[i], "prev_sin_ajuste_%"])}
            for i in range(len(ETIQUETAS)) if ETIQUETAS[i] in nacional.index
        ],
    }
    (SALIDAS / "resumen.json").write_text(json.dumps(contexto, indent=2, ensure_ascii=False), encoding="utf-8")
    ASSET.parent.mkdir(parents=True, exist_ok=True)
    ASSET.write_text(json.dumps(contexto, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"\nListo: {SALIDAS} y {ASSET}")


if __name__ == "__main__":
    main()
