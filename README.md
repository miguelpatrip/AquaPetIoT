# 🐾 AquaPet IoT — Monitor Inteligente de Fuente de Agua para Mascotas

> ⚠️ **AVISO IMPORTANTE — MODO SIMULACIÓN**  
> Esta aplicación corresponde a una etapa funcional en Android **sin hardware físico conectado ni comunicación Bluetooth real**. Todas las lecturas del sensor de nivel de agua y el control de la bomba son simulados mediante una capa desacoplada (`IoTMockService`), dejando preparada la arquitectura para su futura integración con un microcontrolador.  
> Asimismo, los recordatorios de recambio de agua y limpieza se basan **exclusivamente en el tiempo transcurrido (días)** y **no** representan mediciones de calidad, pH ni pureza del agua.

---

## 📋 Descripción del Proyecto

**AquaPet IoT** es una aplicación Android desarrollada en **Kotlin** con interfaz responsiva en **Bootstrap 5** (integrada vía `WebView` y `JavascriptInterface`) diseñada para monitorear el nivel de agua del tanque de una mascota, controlar la bomba de recirculación con mecanismos de seguridad, recibir alertas críticas en segundo plano y registrar recambios de agua.

* **Asignatura:** Aplicaciones IoT / Android
* **Fecha de control:** 04/12/2026
* **Documentación técnica detallada:** Ver [`docs/DOCUMENTACION_TECNICA.md`](docs/DOCUMENTACION_TECNICA.md)

---

## 👥 Integrantes y Responsabilidades Técnicas

| Integrante | Responsabilidad Técnica Principal | Rama de Trabajo |
| :--- | :--- | :--- |
| **Miguel Collado Morales** | Capa de comunicación simulada (`IoTMockService`), protocolo unificado (`IoTProtocol`), lógica de consumo de agua, control y temporización de la bomba, seguridad contra funcionamiento en seco, generación de alertas (`AlertManager`, `WaterMonitorService`) y documentación técnica. | `feature/iot-mock-logica` |
| **Mauricio Toro Herrera** | Interfaces de usuario en Android/Bootstrap (`index.html`), persistencia local mediante Room / SQLite, historial de eventos, configuración de parámetros y validaciones de seguridad en formularios. | `feature/ui-persistencia-room` |
| **Ambos integrantes** | Definición del microcontrolador futuro, estandarización del protocolo de comunicación, integración en `main`, pruebas funcionales y seguimiento en **GitHub Projects**. | `main` |

---

## ✨ Funcionalidades Principales

* **Monitor interactivo del tanque:** Visualización animada del nivel de agua (`%` y `ml` simulados) con cambio dinámico de colores y estado de la mascota según el nivel restante.
* **Protección de seguridad de la bomba:**
  * Bloquea el encendido (`PUMP_ON` / `PUMP_TIMER`) cuando el agua es igual o inferior al umbral crítico (`ERR_LOW_WATER`).
  * Apagado automático de emergencia si el nivel desciende al umbral crítico mientras la bomba está activa.
* **Temporizador de bomba:** Permite activar la bomba por un tiempo controlado (`5` a `300` segundos) con detención automática.
* **Validaciones de parámetros:** Rechaza valores negativos, vacíos o fuera de rango (umbral crítico `10%–50%`, mantenimiento `1–30` días, consumo `1%–100%`).
* **Alertas y recordatorios:** Notificaciones locales y en segundo plano (`WaterMonitorService`) ante nivel crítico, más recordatorios programados de recambio y limpieza de la fuente (`LOG_WATER_CHANGE`).
* **Persistencia local:** Conserva la configuración, estado del tanque e historial de eventos al cerrar y volver a abrir la aplicación.

---

## 🏗️ Estructura del Proyecto

```text
AquaPetIoT/
├── README.md
├── docs/
│   └── DOCUMENTACION_TECNICA.md        # Justificación de hardware y contrato JSON
└── app/src/main/
    ├── AndroidManifest.xml             # Permisos (Internet, Notificaciones, Foreground Service)
    ├── assets/
    │   └── index.html                  # Interfaz interactiva en HTML5 + Bootstrap 5 + JS
    ├── res/layout/
    │   └── activity_main.xml           # Contenedor WebView
    └── java/com/example/aquapetiot/
        ├── MainActivity.kt             # Puente AndroidBridge (WebView <-> Kotlin)
        ├── WaterMonitorService.kt      # Servicio en segundo plano y alertas críticas
        └── iot/
            ├── IoTProtocol.kt          # Comandos, códigos OK/ERROR y rangos de validación
            ├── IoTMockService.kt       # Simulador IoT, seguridad de bomba y temporizador
            ├── AlertManager.kt         # Evaluación de alertas críticas y mantenimiento
            └── WaterRepository.kt      # Persistencia local de estado y configuración
```

---

## 📡 Resumen del Protocolo Unificado (JSON)

Toda la comunicación entre la interfaz y la capa IoT utiliza un contrato estándar con bandera explícita de simulación (`"simulated": true`):

| Comando | Parámetros válidos | Descripción |
| :--- | :--- | :--- |
| `GET_STATUS` | — | Consulta estado actual, nivel, bomba y alertas activas. |
| `PUMP_ON` / `PUMP_OFF` | — | Enciende (con validación de nivel) o apaga la bomba. |
| `PUMP_TIMER:<seg>` | `5` a `300` | Enciende la bomba por `<seg>` segundos con apagado automático. |
| `CONSUME_WATER:<pct>` | `1` a `100` | Simula consumo de agua y evalúa parada de emergencia. |
| `LOG_WATER_CHANGE` | — | Registra recambio de agua (`100%`) y reinicia contador de días. |
| `SET_CONFIG:<umbral>,<dias>` | `10..50`, `1..30` | Actualiza umbral crítico y frecuencia de recordatorio. |

---

## 🔌 Proyección a Hardware Real (Etapa Futura)

* **Microcontrolador:** Arduino Uno R3 (ATmega328P).
* **Comunicación:** Módulo Bluetooth Classic **HC-05** (perfil SPP compatible con `BluetoothSocket` en Android).
* **Sensores y actuadores:** Sensor ultrasónico **HC-SR04** (medición de nivel sin contacto) + Módulo Relé 5V para minibomba sumergible.
* **Desacoplamiento:** Al incorporar hardware físico, solo se deberá reemplazar `IoTMockService.kt` por una implementación `BluetoothIoTService.kt` que utilice el mismo protocolo JSON, manteniendo intactas las pantallas, validaciones y persistencia.

---

## 🚀 Cómo Ejecutar el Proyecto

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/miguelpatrip/AquaPetIoT.git
   ```
2. Abrir la carpeta del proyecto en **Android Studio** (versión Rabbit o superior).
3. Esperar a que finalice la sincronización de **Gradle**.
4. Conectar un dispositivo Android con **Depuración USB** activada o iniciar un emulador (API 24+).
5. Presionar **Run (▶)** y conceder el permiso de notificaciones cuando la app lo solicite.

*(Para editar únicamente la interfaz visual, se puede abrir la carpeta `app/src/main/assets/` directamente en **Visual Studio Code**).*