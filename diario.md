# Diario de desarrollo

Una entrada por paso. Cada paso tiene su commit con el número en el mensaje (`Paso 1` … `Paso 8`).

---

## Paso 1 · Esqueleto de la app

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Crear el proyecto con Compose y MVVM, y una pantalla con datos de ejemplo y sus cuatro estados. | Proyecto con Compose y Material 3, tema claro y oscuro. MVVM: `WeatherViewModel` expone un `StateFlow<WeatherUiState>` con cuatro estados (`Loading`, `Empty`, `Error`, `Success`). Modelo `Forecast` con el tiempo actual y los próximos días, datos de ejemplo en `SampleData` y `@Preview` de los cuatro estados. | Lint avisaba (*PluralsCandidate*) de que el texto «%d percent» debería ser un plural. Había además un string (`temperatura`) que no se usaba. | El porcentaje pasa a «%1$d%%», que no necesita plural, y se borra el string sin usar. El estado del cielo es un enum propio (`WeatherCondition`) con su texto e icono, calculado desde el código WMO que devuelve la API. |

**Revisa antes de seguir**
- Textos en los composables: ninguno; todos están en `strings.xml` (inglés en `values` y español en `values-es`).
- Dependencias añadidas:
  - Compose (BOM, ui, material3, iconos) y `activity-compose`.
  - Lifecycle: `viewmodel-compose` para el ViewModel y `runtime-compose` para `collectAsStateWithLifecycle`.
  - Las de test son las de la plantilla del proyecto.
  - Todas se usan.

**Funciona si:** el estado vive en el ViewModel, que sobrevive al giro de pantalla. Al cambiar el idioma del sistema, los textos salen de `values` o de `values-es`.

---

## Paso 2 · Datos reales con Retrofit

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Pedir la previsión a Open-Meteo con Retrofit y mostrarla para unas coordenadas fijas. | Retrofit con OkHttp y kotlinx.serialization. `OpenMeteoApi`, DTOs de la respuesta y `WeatherRepository`, que convierte el DTO en el modelo propio. `AppContainer` con una factory para el ViewModel, sin Hilt. Permiso `INTERNET` y la atribución «Datos: Open-Meteo.com». | Nada que corregir en este paso. | Se comprobó que los datos del repositorio coincidían con los de la API consultada directamente para las mismas coordenadas. |

**Revisa antes de seguir**
- `INTERNET` es un permiso *normal*: se concede al instalar y no se pide al usuario.
- La URL base es `https://api.open-meteo.com/`.
- El ViewModel solo conoce `WeatherRepository`; Retrofit queda dentro de la capa `data`.

---

## Paso 3 · Cuando la red falla

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Que la app explique qué ha fallado (sin conexión, tiempo agotado, servidor, respuesta mal formada) y deje reintentar. | `WeatherError`, con un caso por tipo de fallo, y `safeApiCall`, que traduce cada excepción a su caso. Mensajes en `strings.xml`, botón Reintentar, *timeouts* en OkHttp y log de red. | El orden de los `catch` importa: `SocketTimeoutException` y `UnknownHostException` también son `IOException`. Si `IOException` va primero, todo acaba con el mismo mensaje. | `IOException` se captura en último lugar. El log de red solo se activa con `BuildConfig.DEBUG`. Hay tests con MockWebServer para estos casos: 503, JSON roto, campo que falta, servidor que no contesta, host inexistente y conexión rechazada. |

**Revisa antes de seguir**
- No hay ningún `catch (e: Exception)` genérico: cada excepción tiene su caso.
- Reintentar vuelve a pasar por el estado «cargando».
- El interceptor de logs no está activo en *release*.
- Con una URL `http:`, Android 9 o superior bloquea el tráfico sin cifrar («Cleartext HTTP traffic not permitted») y la petición falla.

---

## Paso 4 · El tiempo donde estoy

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Usar mi ubicación con el permiso justo, pedido al pulsar el botón, y poder buscar una ciudad. | Fused Location Provider: `getCurrentLocation` y, si no hay resultado, `lastLocation`. Geocoder para el nombre del sitio. Diálogo que explica para qué se usa la ubicación antes de pedir el permiso. Búsqueda de ciudad con la API de geocodificación. | Para el tiempo no hace falta la ubicación exacta. Además había que saber cuándo el permiso queda bloqueado. | Se usa **`ACCESS_COARSE_LOCATION`**, porque la ubicación aproximada basta para la previsión de una zona. Se pide al pulsar «Usar mi ubicación», no al abrir la app. `LocationSource` es una interfaz para poder probar el ViewModel sin móvil. |

**Revisa antes de seguir**
- **COARSE o FINE:** COARSE, por lo explicado arriba. En el emulador, el sistema ofrece solo «aproximada».
- **Si el usuario lo deniega dos veces**, Android deja de mostrar el diálogo. La app lo detecta porque `shouldShowRequestPermissionRationale` devuelve `false` y ofrece ir a los ajustes de la app.
- El texto de búsqueda se valida antes de llamar a la API: no puede estar vacío y debe tener entre 2 y 60 caracteres.
- La ubicación no aparece en Logcat; el log de red oculta las coordenadas.

---

## Paso 5 · Compartir y abrir en el mapa

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Compartir la previsión, abrirla en el mapa e ir a los ajustes si el permiso está bloqueado. | Compartir con `ACTION_SEND` y el selector de apps del sistema. Ver en el mapa con una URI `geo:`. Botón a los ajustes de la app (`ACTION_APPLICATION_DETAILS_SETTINGS`) cuando el permiso está bloqueado. | `String.format("%.2f")` con el móvil en español escribe «40,42» con coma, y la URI `geo:` deja de ser válida. | Las coordenadas se formatean con `Locale.US`, y un test lo comprueba. |

**Revisa antes de seguir**
- Si no hay app de mapas, se captura `ActivityNotFoundException`, se muestra un aviso y la app no se cierra.
- El texto compartido sale de `strings.xml` con argumentos.
- Al compartir solo van la ciudad y la previsión, sin coordenadas. El mapa sí las necesita para abrir el sitio.

---

## Paso 6 · Agitar para actualizar

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Recargar la previsión al agitar el móvil, con un umbral y un tiempo mínimo entre sacudidas. | `ShakeDetector` con el acelerómetro: umbral de 2,7 g y un mínimo de 1 s entre sacudidas. Va como lógica aparte para poder probarlo. El listener se registra al mostrarse la pantalla y se quita al salir (`LifecycleResumeEffect`). Al agitar, el móvil vibra y sale un mensaje. | Nada que corregir. El barómetro (opcional) no está hecho. | Se probó en el emulador con los sensores virtuales: una sacudida de unos 0,6 s produjo exactamente una recarga. |

**Revisa antes de seguir**
- **Sin el tiempo mínimo, una sacudida lanza varias recargas.** Una sacudida son varias lecturas seguidas por encima del umbral; con `SENSOR_DELAY_UI` llegan unas 15 por segundo, y cada una dispararía una recarga.
- El test `variasLecturasFuertesSeguidas_cuentanComoUnaSola` lo comprueba.

---

## Paso 7 · Aviso de lluvia

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Guardar la última previsión para verla sin conexión y avisar si mañana va a llover, aunque la app esté cerrada. | Room guarda la última previsión, que se muestra al abrir sin esperar a la red. Sin conexión, aparece el aviso «Se muestra la última previsión guardada». `RainCheckWorker` con WorkManager, cada 6 h y solo con conexión. Notificación si la probabilidad de lluvia de mañana llega al 60 %. | Nada que corregir. | `POST_NOTIFICATIONS` se pide al activar el interruptor «Aviso de lluvia», no al abrir la app. |

**Revisa antes de seguir**
- El intervalo es de 6 h, por encima del mínimo de 15 minutos.
- El trabajo es único (`enqueueUniquePeriodicWork` con `KEEP`). Al activarlo 3 veces queda una sola tarea con el mismo id.
- El intent de la notificación es explícito (`MainActivity`), con `FLAG_IMMUTABLE`.

**Funciona si:** en modo avión se ve la última previsión. Se comprobó en el emulador. También se comprobó que el Worker lanza la notificación y que al tocarla se abre la app.

---

## Paso 8 · Revisión de seguridad

| Qué pedí | Qué generó | Qué estaba mal o no entendía | Qué cambié y por qué |
|---|---|---|---|
| Guardar las preferencias (°C/°F y última ciudad) y repasar permisos, claves y logs. | DataStore para la unidad (°C o °F, que se envía a la API como `temperature_unit`) y para la última ciudad, que aparece en el buscador al abrir. La caché guarda la unidad, con la versión 2 de la base de datos y su migración. | El diálogo del permiso decía que la ubicación «no se guarda», pero desde el paso 7 la caché guarda las coordenadas. | Se corrigió el texto para que diga la verdad. Se añadió `usesCleartextTraffic="false"`, porque en Android 8 (minSdk 26) el `http` sin cifrar todavía estaba permitido por defecto. |

**Revisa antes de seguir**
- **Permisos:** solo `INTERNET`, `ACCESS_COARSE_LOCATION` y `POST_NOTIFICATIONS`. Los que añade WorkManager están explicados en el manifiesto.
- **Claves:** no hay claves ni secretos; Open-Meteo no los necesita.
- **Logcat:** no muestra coordenadas ni datos personales. El log de red oculta `latitude`, `longitude` y `name`, y en el emulador no apareció ninguna coordenada.

---

## Pendiente de probar

- En un móvil real.
- Denegar el permiso de ubicación dos veces y usar el botón de Ajustes.
- Que la notificación aparezca sola pasadas las 6 h.
