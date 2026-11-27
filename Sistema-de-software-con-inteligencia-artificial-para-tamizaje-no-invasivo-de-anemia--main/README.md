# Sistema de software con inteligencia artificial para tamizaje no invasivo de anemia infantil

Semillero de Investigación AXIS EPIS — Ingeniería de Sistemas, Universidad Nacional del Altiplano (Puno).

Prototipo Android **offline** que apoya al personal y promotores de salud en el tamizaje de anemia
en niños de 6 a 59 meses a partir de fotos de la **conjuntiva palpebral**, la **palma de la mano**
y el **lecho ungueal**, e interpreta la hemoglobina con **corrección por altitud**.

> Herramienta de apoyo. No reemplaza el diagnóstico clínico ni la medición oficial de hemoglobina.

## Estado: demo 0.8

- **Acceso con código y PIN como entrada principal** (sin internet). Varias personas pueden usar
  el mismo celular; el PIN se guarda solo como huella PBKDF2 con sal y se bloquea 30 s tras 5 intentos.
- **Perfiles de usuario:** coordinador del estudio (todo y gestión de usuarios), profesional de
  salud (registra Hb, ve severidad y datos técnicos) y promotor o agente comunitario (vista
  simple con indicación de derivar, solo sus registros, sin Hb). La primera cuenta es la del coordinador.
- **Reportes** por periodo, responsable y establecimiento: semáforo, severidad por Hb,
  pendientes de derivación y desglose; se guardan en CSV.
- **Manual de uso** dentro de la app, adaptado al perfil (botón «i» del inicio y Ajustes).

- **Guía ilustrada de captura** antes de cada foto (conjuntiva, palma, uña): ilustración con el
  recuadro, pasos y errores a evitar; se reabre con el botón «i» de la cámara y se puede desactivar
  en Ajustes.
- **Introducción** de tres páginas en la primera apertura.
- **Arquitectura remodelada** (MVVM + capa de dominio): casos de uso `RegistrarTamizaje`,
  `ValidacionTamizaje` y `ResumenPiloto`, interfaz `TamizajeRepositorio`, ViewModels por pantalla,
  rutas centralizadas. 21 pruebas unitarias. Detalle en
  [docs/ingenieria_software.md](docs/ingenieria_software.md).

- **Enfoque en anemia ferropénica**: el modelo sigue siendo binario (anemia sí/no); la
  **severidad** (leve, moderada, severa) sale de la Hb ingresada. La app aclara que la IA no
  identifica la causa; el diagnóstico diferencial va en la Discusión del artículo.
- **Ajuste por altitud OMS 2024 (NTS N.º 213)** como criterio principal (reproduce el SIEN), con
  comparación lado a lado con CDC 1989 en el resultado y en las estadísticas del piloto.
- **Contexto de altitud** con datos abiertos SIEN-HIS 2025 (1,24 millones de niños): prevalencia
  de anemia y Hb mediana de la banda de altitud del niño; marca de gran altitud (≥ 3700 m).
- **Colorimetría** de conjuntiva, palma y uña (CIELAB, índice de eritema, cromaticidad r),
  guardada y exportada para el análisis.
- Exportación con **etiqueta binaria y severidad por caso** con los tres criterios (OMS 2024,
  CDC 1989, sin ajuste) e índices de color; reentrenamiento con datos propios en
  `ml/entrenar_local.py`. Detalle en [docs/notas_articulo.md](docs/notas_articulo.md).

- **Estadísticas del piloto** (propuesta, fase 6): matriz de confusión IA vs. Hb, sensibilidad,
  especificidad, exactitud y Kappa de Cohen, calculadas **con Hb corregida por altitud y con Hb
  sin corregir** para comparar ambos criterios de etiquetado; tiempo por registro (mediana,
  promedio) y resumen de usabilidad.
- **Encuesta SUS** integrada (10 ítems, puntaje 0–100 e interpretación); se exporta en
  `encuestas_sus.csv`.
- Tiempo por registro medido automáticamente; la Hb de referencia se puede registrar o corregir
  después del tamizaje; búsqueda por código o establecimiento.

- **Protocolo del estudio integrado:** consentimiento informado obligatorio, criterios de exclusión
  de la propuesta (conjuntivitis, lesiones, ictericia, dermatitis) que impiden el registro,
  establecimiento, código del responsable y equipo con que se midió la Hb.
- **Ajustes de campo:** establecimiento, responsable, altitud y hemoglobinómetro se guardan una vez
  y se precargan en cada tamizaje.
- **Control de calidad de fotos:** aviso si la zona del recuadro sale oscura, sobreexpuesta o
  borrosa (umbrales provisionales, a ajustar con fotos reales).
- Eliminar un tamizaje (registro y fotos) con confirmación.
- Registro del niño con código anónimo (sin nombres ni DNI), edad (con equivalencia en años),
  sexo, altitud (atajos Puno/Juliaca) y Hb opcional con **vista previa de la Hb corregida**.
- Captura guiada de las 3 fotos con la cámara (CameraX): indicador de pasos, recuadro guía con
  el resto de la imagen oscurecido y linterna. Las fotos quedan solo en el almacenamiento privado de la app.
- **Tres modelos provisionales** (TensorFlow Lite, MobileNetV3Small) entrenados con datasets
  públicos de niños de Ghana, evaluados con participantes no vistos: conjuntiva AUC 0,88,
  palma 0,80, uña 0,68. Se combinan con un promedio ponderado por calidad. Detalles y
  limitaciones en [ml/README.md](ml/README.md). Sin modelos en `assets/modelo/`, la app usa un
  clasificador simulado marcado como DEMO.
- Resultado con **semáforo de riesgo** (bajo < 30 % ≤ intermedio < 50 % ≤ alto, cortes provisionales),
  detalle por zona con miniaturas y explicación de la Hb corregida.
- Hb observada → Hb corregida por altitud → grado de anemia (pendiente de validar con la
  NTS N° 213-MINSA/DGIESP-2024).
- Inicio con resumen (tamizajes, riesgo alto, con Hb), historial local con Room (SQLite) y botón
  **Exportar** (ZIP con `tamizajes.csv` y fotos) para armar el dataset propio. La app no pide
  permiso de Internet.

## Cómo abrirlo

1. Instalar Android Studio y abrir esta carpeta (`File > Open`). Si avisa que Gradle 8.13 no
   es compatible con su Java, elegir **Use JVM 21**.
2. Esperar la sincronización de Gradle y ejecutar en un emulador o celular con depuración USB.

Desde la terminal (con JDK 17 o 21, por ejemplo el que descarga Android Studio en `~/.jdks`):

```bash
./gradlew assembleDebug testDebugUnitTest
```

## Estructura

```
app/src/main/java/pe/edu/unap/tamizajeanemia/
├── clinico/   Corrección de Hb por altitud y puntos de corte por edad
├── datos/     Entidad Tamizaje, Room y repositorio (fotos en almacenamiento privado)
├── ia/        Interfaz ClasificadorAnemia, implementación TFLite y simulada
├── camara/    Vista previa y captura con CameraX
└── ui/        Pantallas Compose: inicio, datos, captura, resultado, tema y componentes
app/src/main/assets/modelo/   <modalidad>.tflite + <modalidad>.json (versión, recorte, AUC)
ml/                           Descarga de datos y entrenamiento en Python
```

## Integrantes

Flores Flores Emerson Aldair · Llanos Ticona Blanca Rosario · Monroy Quispe Maricarmen ·
Ramos Vilca Francy Jimena · Suaña Hancco Guido · Vargas Urpi Albino
