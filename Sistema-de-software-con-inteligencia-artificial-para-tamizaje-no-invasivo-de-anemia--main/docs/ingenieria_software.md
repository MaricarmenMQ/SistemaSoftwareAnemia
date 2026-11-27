# Ingeniería de software del prototipo (versión 0.7)

Documento técnico del sistema de información: requisitos, casos de uso, arquitectura, modelo de
datos, navegación, calidad y decisiones de diseño. Sirve como anexo del informe y como base del
prototipo en Figma.

## 1. Alcance

Aplicación Android **sin conexión** para el personal de salud del primer nivel de atención de Puno.
Registra niños de 6 a 59 meses con un código anónimo, guía la captura de tres fotografías
(conjuntiva palpebral, palma y lecho ungueal), estima con IA la palidez compatible con anemia,
interpreta la hemoglobina medida con ajuste por altitud, y exporta el dataset del estudio.

**Actores**

| Actor | Descripción |
|---|---|
| Personal de salud (enfermera, técnico, promotor) | Usuario principal: registra y fotografía. |
| Investigador del semillero | Configura la jornada, revisa estadísticas, exporta y reentrena modelos. |
| Padre, madre o tutor | No usa la app: firma el consentimiento. |

## 2. Requisitos funcionales

| ID | Requisito | Dónde se implementa |
|---|---|---|
| RF-01 | Registrar al niño con código anónimo, edad (6–59 m), sexo y altitud | `ui/nuevo/PantallaDatos`, `dominio/ValidacionTamizaje` |
| RF-02 | Exigir consentimiento informado y bloquear por criterios de exclusión | `dominio/ValidacionTamizaje` |
| RF-03 | Guiar la captura con una guía ilustrada por zona | `ui/guia/GuiaCaptura` |
| RF-04 | Capturar 3 fotos con recuadro guía, linterna y repetición | `camara/VistaCamara`, `ui/nuevo/PantallaCaptura` |
| RF-05 | Avisar si una foto es oscura, sobreexpuesta o borrosa | `ia/CalidadFoto` |
| RF-06 | Estimar la probabilidad de anemia sin conexión (binario) | `ia/ClasificadorTflite` |
| RF-07 | Corregir la Hb por altitud (OMS 2024 y CDC 1989) y clasificar severidad | `clinico/Hemoglobina` |
| RF-08 | Registrar o corregir la Hb después del tamizaje | `ui/ResultadoViewModel` |
| RF-09 | Mostrar el contexto poblacional por altitud (SIEN-HIS) | `clinico/ContextoAltitud` |
| RF-10 | Calcular colorimetría por zona | `ia/Colorimetria` |
| RF-11 | Historial con búsqueda; eliminar con confirmación | `ui/inicio`, `ui/resultado` |
| RF-12 | Estadísticas del piloto: concordancia, Kappa, tiempos, SUS | `dominio/ResumenPiloto`, `clinico/Piloto` |
| RF-13 | Aplicar la encuesta SUS | `ui/piloto/PantallaEncuestaSus` |
| RF-14 | Exportar ZIP (CSV + fotos) con etiqueta binaria y severidad | `datos/Exportador` |
| RF-15 | Ajustes de la jornada precargados; activar o desactivar guías | `ui/ajustes`, `datos/Preferencias` |
| RF-16 | Introducción en la primera apertura | `ui/introduccion` |

## 3. Requisitos no funcionales

| ID | Atributo | Criterio | Cómo se cumple |
|---|---|---|---|
| RNF-01 | Disponibilidad | Funciona sin internet | No pide permiso de Internet; modelos TFLite locales |
| RNF-02 | Privacidad | Sin datos identificables; fotos no visibles en la galería | Código anónimo, almacenamiento privado, `allowBackup=false` |
| RNF-03 | Rendimiento | Inferencia < 3 s en gama media | MobileNetV3Small, 3 modelos de ~3,8 MB |
| RNF-04 | Usabilidad | SUS ≥ 68 en el piloto | Guías ilustradas, formulario por secciones, semáforo |
| RNF-05 | Mantenibilidad | Lógica de negocio probada sin Android | Capa de dominio con 21 pruebas unitarias |
| RNF-06 | Portabilidad | Android 8.0 (API 26) o superior | `minSdk = 26` |
| RNF-07 | Integridad de datos | Las actualizaciones no borran registros | Migraciones automáticas de Room (v1 → v4) |
| RNF-08 | Seguridad clínica | Nunca presentarse como diagnóstico | Avisos en el resultado; severidad solo con Hb medida |

## 4. Casos de uso

```mermaid
flowchart LR
  P([Personal de salud]) --> CU1[CU-01 Registrar tamizaje]
  P --> CU2[CU-02 Consultar resultado]
  P --> CU3[CU-03 Registrar Hb posterior]
  I([Investigador]) --> CU4[CU-04 Configurar jornada]
  I --> CU5[CU-05 Ver estadísticas del piloto]
  I --> CU6[CU-06 Aplicar encuesta SUS]
  I --> CU7[CU-07 Exportar dataset]
  CU1 -. incluye .-> G[Ver guía de captura]
  CU1 -. incluye .-> V[Validar protocolo]
```

**CU-01 Registrar tamizaje** (principal)

1. El usuario toca «Nuevo tamizaje»; el sistema precarga establecimiento, responsable, altitud y método de Hb.
2. Marca el consentimiento y revisa los criterios de exclusión.
3. Ingresa el código, la edad, el sexo y, opcionalmente, la Hb; el sistema muestra en vivo la Hb corregida.
4. Para cada zona, el sistema muestra la guía ilustrada; el usuario toca «Entendido, abrir cámara» y toma la foto.
5. En la revisión, el sistema marca las fotos con problemas de calidad; el usuario puede repetirlas.
6. El usuario toca «Analizar y guardar»; el sistema clasifica, calcula la colorimetría, guarda y muestra el resultado.

**Flujos alternativos:** (2a) sin consentimiento o con exclusión → no permite continuar; (4a) sin
permiso de cámara → pantalla para concederlo; (6a) error de análisis → mensaje y reintento.

## 5. Arquitectura

Arquitectura en capas con **MVVM** y una **capa de dominio** independiente de Android.

```mermaid
flowchart TB
  subgraph UI["Presentación (Jetpack Compose)"]
    P1[Pantallas] --> VM[ViewModels]
  end
  subgraph DOM["Dominio (Kotlin puro, probado)"]
    UC1[RegistrarTamizaje]
    UC2[ValidacionTamizaje]
    UC3[ResumenPiloto]
    REPO{{TamizajeRepositorio}}
    CLIN[clinico: Hemoglobina, Piloto, ContextoAltitud]
  end
  subgraph DAT["Datos"]
    IMPL[RepositorioTamizajes] --> ROOM[(Room / SQLite)]
    IMPL --> FILES[(Fotos privadas)]
    PREF[(Preferencias)]
    EXP[Exportador ZIP]
  end
  subgraph IA["IA en el dispositivo"]
    TFL[ClasificadorTflite + 3 modelos]
    COL[Colorimetria]
    CAL[CalidadFoto]
  end
  VM --> UC1 & UC2 & UC3
  UC1 --> REPO
  UC1 --> TFL & COL
  IMPL -. implementa .-> REPO
  CONT[[Contenedor: raíz de composición]] -. crea .-> IMPL & UC1 & TFL
```

**Principios aplicados**

- **Separación de responsabilidades:** las pantallas solo dibujan; los ViewModels guardan estado; las reglas viven en el dominio.
- **Inversión de dependencias:** el dominio depende de la interfaz `TamizajeRepositorio`, no de Room. En las pruebas se usa un repositorio falso en memoria.
- **Inyección de dependencias manual:** todas las dependencias concretas se crean en `Contenedor`.
- **Una sola fuente de verdad:** Room expone `Flow`; los ViewModels lo convierten en `StateFlow` y la UI se actualiza sola.
- **Rutas centralizadas:** `ui/Rutas` evita cadenas sueltas en la navegación.

**Paquetes**

| Paquete | Responsabilidad |
|---|---|
| `dominio` | Casos de uso, validación, resumen del piloto, interfaz del repositorio |
| `clinico` | Reglas clínicas: ajuste por altitud, severidad, concordancia, SUS, contexto SIEN |
| `datos` | Room, repositorio, preferencias, exportación |
| `ia` | Clasificación TFLite, colorimetría, calidad de foto |
| `camara` | Vista previa y captura (CameraX) |
| `ui` | Pantallas, ViewModels, tema, componentes, guías, navegación |

## 6. Modelo de datos (Room v4)

```mermaid
erDiagram
  TAMIZAJE {
    long id PK
    long fechaMillis
    string codigoParticipante
    int edadMeses
    string sexo
    int altitudMsnm
    double hbObservada "nullable"
    string rutaConjuntiva
    string rutaPalma
    string rutaUna
    float probabilidadIa
    float probConjuntiva
    float probPalma
    float probUna
    string modeloIa
    bool iaSimulada
    bool consentimiento
    string establecimiento
    string responsable
    string metodoHb "nullable"
    int duracionSegundos "nullable"
    string colorConjuntiva "L;a;b;eritema;r"
    string colorPalma
    string colorUna
  }
  ENCUESTA_SUS {
    long id PK
    long fechaMillis
    string responsable
    string respuestas "10 valores 1-5"
    double puntaje
  }
```

La Hb corregida, la severidad y la etiqueta binaria **no se guardan**: se calculan a partir de la
Hb observada, la edad y la altitud. Así un cambio de criterio no deja datos inconsistentes.

## 7. Navegación

```mermaid
flowchart LR
  INTRO[Introducción<br/>solo 1.ª vez] --> INICIO
  INICIO[Inicio / historial] --> DATOS[Datos del niño]
  DATOS --> GUIA[Guía de la foto] --> CAM[Cámara] --> GUIA
  CAM --> REV[Revisar fotos] --> RES[Resultado]
  INICIO --> RES
  INICIO --> AJ[Ajustes] --> INTRO
  INICIO --> EST[Estadísticas del piloto] --> SUS[Encuesta SUS]
  RES --> DATOS
```

## 8. Calidad y pruebas

| Suite | Pruebas | Qué verifica |
|---|---|---|
| `HemoglobinaTest` | 6 | Ajuste OMS 2024 y CDC 1989 (Cuadro 6 del artículo y SIEN), severidad por edad |
| `PilotoTest` | 4 | Matriz de confusión, Kappa de Cohen, puntaje SUS |
| `DominioTest` | 5 | Validación del protocolo, caso de uso de registro, resumen del piloto |
| `ColorimetriaTest` | 3 | Conversión a CIELAB, eritema, codificación |
| `CalidadFotoTest` | 3 | Detección de foto oscura, sobreexpuesta o borrosa |

Además: comprobación manual en el emulador de cada versión, y verificación de que un clon limpio
del repositorio compila.

## 9. Decisiones de diseño (resumen)

| # | Decisión | Motivo |
|---|---|---|
| D1 | Kotlin nativo + Compose en lugar de Flutter | Acceso directo a CameraX y TFLite; menos capas |
| D2 | Sin internet | Conectividad limitada en zonas rurales; privacidad |
| D3 | Un modelo por zona y fusión ponderada | Datasets públicos no pareados; reemplazable por un modelo multimodal |
| D4 | Severidad solo por Hb, IA binaria | La imagen no permite graduar ni identificar la causa |
| D5 | OMS 2024 como criterio principal | Es el oficial (NTS 213) y reproduce el SIEN |
| D6 | Ilustraciones dibujadas con código | Sin peso extra, nítidas en cualquier pantalla, funcionan sin conexión |
| D7 | Datos derivados no se guardan | Evita inconsistencias si cambia el criterio clínico |
