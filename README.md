# ElTiempo

App del tiempo para Android hecha con **Kotlin** y **Jetpack Compose** (Tarea del Tema 2, DAM2).
Muestra la previsión de tu ubicación o de la ciudad que busques usando datos reales de
[Open-Meteo](https://open-meteo.com/), se actualiza al agitar el móvil, avisa si mañana va a llover
aunque la app esté cerrada y deja compartir la previsión o abrir el sitio en el mapa.

## Capturas

<table>
  <tr>
    <td align="center"><img src="docs/capturas/01-inicio.png" width="200"><br>Inicio</td>
    <td align="center"><img src="docs/capturas/02-prevision.png" width="200"><br>Previsión de una ciudad</td>
    <td align="center"><img src="docs/capturas/03-fahrenheit.png" width="200"><br>En °F</td>
    <td align="center"><img src="docs/capturas/04-tema-oscuro.png" width="200"><br>Tema oscuro</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/05-error.png" width="200"><br>Error con Reintentar</td>
    <td align="center"><img src="docs/capturas/06-aviso-lluvia.png" width="200"><br>Próximos días y aviso de lluvia</td>
    <td align="center"><img src="docs/capturas/07-permiso-ubicacion.png" width="200"><br>Permiso de ubicación aproximada (emulador)</td>
    <td align="center"><img src="docs/capturas/08-sin-conexion.png" width="200"><br>Modo avión: última previsión guardada (emulador)</td>
  </tr>
</table>

Las dos últimas capturas son del emulador con el sistema en inglés, por eso la app sale en inglés.

## Funcionalidades

| Paso | Tema | Qué hace la app |
|------|------|-----------------|
| 1 | Base | Pantalla en Compose con MVVM y cuatro estados: cargando, vacío, error y datos. |
| 2 | Red | Previsión real de Open-Meteo con Retrofit + kotlinx.serialization (tiempo actual y 7 días). |
| 3 | Errores | Mensajes distintos para sin conexión, tiempo agotado, error del servidor y respuesta incorrecta, con botón **Reintentar**. |
| 4 | Ubicación | **Usar mi ubicación** con permiso de ubicación aproximada (`ACCESS_COARSE_LOCATION`), pedido solo al pulsar el botón y con explicación previa. Búsqueda de ciudad con validación (vacía, de 2 a 60 caracteres). Si el permiso se deniega dos veces, la app ofrece ir a Ajustes. |
| 5 | Intents | **Compartir** la previsión (`ACTION_SEND` con selector), **Ver en el mapa** (URI `geo:`) y abrir los ajustes de la app. |
| 6 | Sensores | Agitar el móvil recarga la previsión (acelerómetro, umbral de 2,7 g y 1 s mínimo entre sacudidas) con vibración como respuesta. El sensor solo está activo mientras se ve la pantalla. |
| 7 | Segundo plano | La última previsión se guarda en **Room** y se muestra al abrir, también sin conexión. Tarea periódica con **WorkManager** cada 6 h (solo con red) que notifica si la probabilidad de lluvia de mañana es del 60 % o más; al tocar la notificación se abre la app. |
| 8 | Seguridad | Preferencias (unidad °C/°F y última ciudad) en **DataStore**. Solo HTTPS, sin coordenadas en los logs y permisos mínimos. |

La interfaz está en español y en inglés (según el idioma del móvil) y tiene tema claro y oscuro.

## Requisitos

- Android Studio reciente (Narwhal o superior) con JDK 17 o 21.
- Android SDK 36.
- Emulador o móvil con **Android 8.0 (API 26)** o superior y conexión a internet.

## Cómo ejecutarla

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/aymanmzkk/ElTiempo.git
   ```
2. Abrir la carpeta `ElTiempo` en Android Studio (**File → Open**) y esperar a que termine la sincronización de Gradle.
3. Elegir un emulador o un móvil y pulsar **Run ▶**.

Desde la terminal:

```bash
./gradlew assembleDebug        # genera app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # ejecuta los tests unitarios
```

## Cómo probar cada parte en el emulador

- **Ubicación:** en *Extended controls → Location*, fijar una posición y pulsar **Usar mi ubicación**.
- **Errores de red:** activar el modo avión y buscar una ciudad, luego desactivarlo y pulsar **Reintentar**.
- **Sin conexión (Room):** cargar una previsión, activar el modo avión y volver a abrir la app; aparece la última previsión con un aviso de que puede no estar actualizada.
- **Agitar:** en *Extended controls → Virtual sensors*, mover el dispositivo con fuerza; recarga una sola vez.
- **Aviso de lluvia:** activar el interruptor del aviso y conceder el permiso de notificaciones (Android 13+). La tarea queda programada en *App Inspection → Background Task Inspector*.

## Arquitectura

```
app/src/main/java/com/example/eltiempo/
├── data/
│   ├── model/        Forecast, WeatherCondition (códigos WMO), TemperatureUnit
│   ├── remote/       Retrofit: OpenMeteoApi, GeocodingApi, DTOs, NetworkModule (OkHttp)
│   ├── local/        Room: entidad, DAO, base de datos y migración 1→2
│   ├── location/     Fused Location Provider + Geocoder
│   ├── preferences/  DataStore
│   ├── WeatherRepository.kt
│   └── WeatherResult.kt   errores tipados y safeApiCall
├── ui/
│   ├── WeatherViewModel.kt, WeatherUiState.kt
│   ├── CityQueryValidator.kt, Intents.kt
│   ├── components/ · screens/ · theme/
├── sensors/          ShakeDetector y su efecto en Compose
├── work/             RainAlerts (programación) y RainCheckWorker (notificación)
├── ElTiempoApplication.kt   contenedor de dependencias manual
└── MainActivity.kt
```

- **MVVM**: el `WeatherViewModel` expone un `StateFlow<WeatherUiState>` (sealed interface) que la pantalla recoge con `collectAsStateWithLifecycle`.
- **Repositorio** único que llama a la API, guarda en Room y convierte los DTO al modelo de la app.
- **Inyección de dependencias manual** con un `AppContainer` creado en `ElTiempoApplication`.

## Librerías

Compose (BOM 2025.06.01) y Material 3 · Lifecycle/ViewModel · Retrofit 2.11 · OkHttp 4.12 ·
kotlinx.serialization · Play Services Location · Room 2.7 (KSP) · WorkManager 2.10 · DataStore Preferences.
Para los tests: JUnit 4, kotlinx-coroutines-test, MockWebServer y Robolectric.

## Permisos

| Permiso | Para qué |
|---------|----------|
| `INTERNET` | Descargar la previsión y buscar ciudades. |
| `ACCESS_COARSE_LOCATION` | Saber la ciudad aproximada; para el tiempo no hace falta la ubicación exacta. |
| `POST_NOTIFICATIONS` | Aviso de lluvia en Android 13 o superior. Se pide al activar el aviso. |

## Tests

13 tests unitarios en `app/src/test`. Cubren:

- La traducción de códigos WMO y de la respuesta de la API.
- Cada tipo de error de red, usando MockWebServer.
- La validación de la búsqueda.
- El ViewModel: estados, reintentos, caché, unidad y alertas.
- La URI del mapa, el detector de sacudidas, el umbral de lluvia y que los logs no muestren coordenadas.

```bash
./gradlew testDebugUnitTest
```

## Diario de desarrollo

El proceso paso a paso (qué se pidió, qué salió, qué estaba mal y qué se cambió) está en
[diario.md](diario.md). Cada paso tiene su commit con el número en el mensaje (`Paso 1` … `Paso 8`).

## Créditos

Datos meteorológicos y de geocodificación de [Open-Meteo.com](https://open-meteo.com/) (licencia CC BY 4.0).
