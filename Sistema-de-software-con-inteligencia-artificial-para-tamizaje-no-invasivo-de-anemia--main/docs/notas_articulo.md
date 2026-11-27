# Notas para el artículo y el informe (actualizado el 27/11/2026)

Material de apoyo para la siguiente versión del artículo *Sistema de software con inteligencia
artificial para el tamizaje no invasivo de anemia infantil en el altiplano puneño*. Las decisiones
fueron acordadas por el equipo el 27/11/2026, a propuesta de Maricarmen Monroy Quispe.

## 1. Decisiones de alcance

1. **Enfoque en anemia ferropénica.** El estudio se orienta a la anemia por deficiencia de hierro,
   la causa más frecuente entre los 6 y 59 meses y el objeto de la NTS N.º 213-MINSA/DGIESP-2024.
2. **El modelo sigue siendo binario** (anemia sí/no). Las imágenes detectan palidez, no la causa
   ni el grado.
3. **La severidad sale de la Hb ingresada**, no de la IA: Hb observada → ajuste por altitud →
   leve, moderada o severa según los cortes OMS por edad.
4. **Diagnóstico diferencial en la Discusión** (sección 4), no en la app.
5. **Cada caso lleva las dos etiquetas** (binaria y severidad) con cada criterio de ajuste, para
   entrenar el modelo binario y reportar el rendimiento por grado (`ml/entrenar_local.py`).
6. **Colorimetría de las tres zonas del estudio** (conjuntiva, palma, uña). No se fotografía el
   rostro: se toma la técnica de colorimetría facial con smartphone (Wemyss et al., 2023) y se
   aplica a las zonas ya definidas, sin salir del horizonte del proyecto.

## 2. Criterio de ajuste por altitud (cambio en la app)

- La app pasó a usar como criterio principal la **ecuación de la OMS 2024**, la oficial en el
  Perú (NTS 213). Se verificó que reproduce exactamente el `Hbc` del SIEN-HIS 2025 (Hb 15,0 a
  3912 m → 12,335 g/dL). El CDC 1989 se mantiene para comparar.
- Esto resuelve la limitación (4) de la versión anterior del artículo ("la app usa CDC").
- A 3825 m, OMS 2024 resta 2,60 g/dL y CDC 1989, 3,10 g/dL (Cuadro 6 del artículo).

## 3. Datos poblacionales: Hb y anemia según altitud (SIEN-HIS 2025)

**Fuente:** Sistema de Información del Estado Nutricional (SIEN-HIS), INS/CENAN, base 2025 de
niños menores de 5 años, datos abiertos con licencia Open Data Commons Attribution. Incluye Hb
observada, altitud del establecimiento (RENIPRESS), Hb ajustada y diagnóstico.
[datosabiertos.gob.pe](https://www.datosabiertos.gob.pe/dataset/sien-sistema-de-informaci%C3%B3n-del-estado-nutricional-de-ni%C3%B1os-y-gestantes-per%C3%BA-inscenan).
Script: `ml/analizar_sien.py`. Se analizaron **1 241 981 registros de 6 a 59 meses**.

![Hb y anemia según altitud](hb_y_anemia_por_altitud.png)

| Altitud (m) | n | Hb mediana | Sin ajuste | CDC 1989 | OMS 2024 | Leve | Moderada | Severa |
|---|---|---|---|---|---|---|---|---|
| < 1000 | 764 428 | 11,6 | 7,7 % | 7,7 % | 10,0 % | 8,3 % | 1,7 % | 0,0 % |
| 1000–2499 | 130 379 | 12,7 | 2,0 % | 7,4 % | 19,0 % | 16,0 % | 3,0 % | 0,1 % |
| 2500–3199 | 165 942 | 13,5 | 0,8 % | 10,0 % | 14,2 % | 10,9 % | 3,3 % | 0,1 % |
| 3200–3699 | 116 153 | 13,8 | 0,7 % | 25,7 % | 18,8 % | 13,7 % | 5,1 % | 0,1 % |
| 3700–3999 | 55 274 | 14,2 | 0,5 % | 39,8 % | 17,5 % | 14,2 % | 3,2 % | 0,1 % |
| ≥ 4000 | 9 805 | 14,7 | 0,3 % | 49,2 % | 12,0 % | 8,9 % | 3,0 % | 0,1 % |

Severidad con OMS 2024 (NTS 213). Puno (44 052 registros, 92 % a 3700 m o más) sigue el mismo
patrón: 15,9 % de anemia (OMS) a 3700–3999 m.

**Sobre la hipótesis "vivir a más de 3700 m aumenta la anemia":**

| Grupo | n | Hb mediana | Anemia OMS 2024 (IC 95 %) | Anemia CDC 1989 |
|---|---|---|---|---|
| Perú < 3700 m | 1 176 902 | 12,0 | 12,5 % (12,4–12,5) | 9,8 % |
| Perú ≥ 3700 m | 65 079 | 14,3 | 16,7 % (16,4–17,0) | 41,2 % |
| Puno < 3700 m | 3 770 | 13,0 | 17,4 % (16,2–18,6) | 11,4 % |
| Puno ≥ 3700 m | 40 282 | 14,3 | 15,5 % (15,2–15,9) | 39,6 % |

Cómo leerlo, sin forzar la hipótesis:

- La **Hb observada sube de forma sostenida con la altitud** (de 11,6 a 14,7 g/dL), como
  respuesta fisiológica a la menor presión de oxígeno. Por eso la Hb debe ajustarse antes de
  compararla con un corte, y casi nadie sale anémico sin ajuste en altura.
- **La prevalencia en altura depende del criterio de ajuste**: con OMS 2024, los niños a ≥ 3700 m
  del Perú tienen algo más de anemia que los de menor altitud (16,7 % frente a 12,5 %); con CDC
  1989 la diferencia se vuelve enorme (41,2 % frente a 9,8 %). Dentro de Puno, con OMS 2024, la
  prevalencia a ≥ 3700 m no es mayor (15,5 % frente a 17,4 %).
- Por tanto, los datos sostienen que **la altitud modifica la interpretación de la Hb**, y que la
  afirmación "a más de 3700 m hay más anemia" **es cierta o no según el ajuste que se use**. Este
  es justamente el aporte del proyecto (fase 5): comparar los criterios. Conviene citar el artículo
  que respalda el mayor riesgo en altura y discutirlo junto a Gonzales et al. (2025), que sostienen
  que el ajuste puede sobreestimar la anemia ferropénica en altura.
- Limitaciones de estos datos: es un registro de atenciones (no una muestra aleatoria), la altitud
  es la del establecimiento y no la de residencia, y la Hb se mide con hemoglobinómetro en campo.

## 4. Borrador para la Discusión: diagnóstico diferencial

> El prototipo estima palidez compatible con anemia, pero no identifica su causa. En niños de 6 a
> 59 meses del altiplano la causa más frecuente es la deficiencia de hierro, por lo que el estudio
> se orienta a la anemia ferropénica y la ruta de atención es la que define la NTS N.º 213. Sin
> embargo, una imagen pálida y una Hb baja también pueden deberse a otras causas que el sistema no
> distingue: anemia por deficiencia de vitamina B12 o folato, anemia de la inflamación o de
> enfermedades crónicas, infecciones e infestaciones parasitarias, hemoglobinopatías o pérdidas
> de sangre. Distinguirlas requiere marcadores que no se obtienen con una fotografía (ferritina
> sérica ajustada por inflamación con PCR o AGP, volumen corpuscular medio, reticulocitos, frotis),
> y la ferritina, el marcador habitual del déficit de hierro, también debe interpretarse en el
> contexto de la altura. Además, a gran altitud una Hb normal puede ocultar un déficit de hierro y
> el ajuste por altitud puede clasificar como anémicos a niños sin déficit (Gonzales et al., 2025;
> Aparco et al., 2023). Por eso el sistema se plantea como apoyo al tamizaje que prioriza a quién
> medir la Hb, y no como herramienta diagnóstica; la confirmación y el tipo de anemia corresponden
> a la evaluación clínica y de laboratorio.

## 5. Colorimetría (línea base con los datasets de Ghana)

Mismos índices que calcula la app (CIELAB L\*, a\*, b\*, índice de eritema, cromaticidad r) y la
misma partición por participante. AUC-ROC en prueba (`ml/colorimetria.py`):

| Zona | Logística | Gradient boosting | Solo a\* + eritema | Red MobileNetV3 (referencia) |
|---|---|---|---|---|
| Conjuntiva | 0,61 | 0,75 | 0,57 | 0,88 |
| Palma | 0,61 | 0,74 | 0,62 | 0,80 |
| Uña | 0,67 | 0,63 | 0,54 | 0,68 |

Los índices de color solos no igualan a la red en conjuntiva y palma, pero sirven como línea base
interpretable y como variables para el análisis del dataset propio. Por eso la app los calcula,
guarda y exporta, sin usarlos en la estimación.

## 6. Datasets revisados

| Dataset | Contenido | Uso |
|---|---|---|
| Ghana conjuntiva/palma/uña (Mendeley, CC BY 4.0) | Niños < 6 años, etiqueta anémico/no anémico | Modelos actuales |
| SIEN-HIS 2025 (INS/CENAN, ODC-By) | Hb, altitud, diagnóstico; 1,24 M niños | Contexto altitudinal (sección 3) |
| Eyes-Defy-Anemia (IEEE DataPort, doi:10.21227/t5s2-4j73) | 218 conjuntivas, Italia e India, con Hb | Candidato para validación externa; licencia por confirmar, requiere cuenta |
| Multimodal conjuntiva/palma/uña (IEEE DataPort, 2026) | 1485 participantes con Hb de laboratorio | Candidato; requiere cuenta IEEE |
| CP-AnemiC (Mendeley) | 710 niños, Ghana | Retirado por sus autores |
| UNSM (Valles-Coral et al., 2025) | Adultos jóvenes, Tarapoto | Descarga aún no habilitada |
| UPCH (Saldivar-Espinoza et al., 2019) | Conjuntiva de niños peruanos | No público |

No se encontró ningún dataset público de **imágenes** de niños de la sierra peruana: el dataset
propio sigue siendo indispensable.

## 7. Referencias que aportó el equipo

- **NEXUS** (Shahabul87, Kaggle MedGemma Impact Challenge): tamizaje de anemia materna por
  conjuntiva con MedSigLIP en cero disparos, regresión con cabezas pequeñas sobre embeddings
  congelados y cuantización INT8 para el celular. Ideas útiles: regresión de Hb con una cabeza
  pequeña y cuantización para reducir el tamaño de los modelos.
- **HemaGemma** (Kaggle): notebook de triaje de anemia con HAI-DEF sobre Eyes-Defy-Anemia.

## 8. Referencias nuevas para citar

- Instituto Nacional de Salud – CENAN. (2026). *SIEN-HIS: base de datos de niños menores de 5 años 2025* [conjunto de datos]. Plataforma Nacional de Datos Abiertos.
- Wemyss, T. A., et al. (2023). Feasibility of smartphone colorimetry of the face as an anaemia screening tool for infants and young children in Ghana. *PLoS ONE*. https://www.ncbi.nlm.nih.gov/pmc/articles/PMC9983831/ (completar volumen y número).
- Dimauro, G., & Maglietta, R. (s. f.). *Eyes-defy-anemia* [conjunto de datos]. IEEE DataPort. https://doi.org/10.21227/t5s2-4j73
