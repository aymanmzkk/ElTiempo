ElTiempo: notas técnicas por paso
Material de apoyo para escribir diario.md. No va dentro del repositorio. Las columnas «Qué pedí» y «Qué no entendía» solo las puedes escribir tú. Aquí tienes lo que contiene cada commit, las decisiones tomadas, los problemas reales que salieron y cómo se comprobó cada cosa.

Paso 1: esqueleto (commit dcb510d)
Contenido: Compose + Material 3 con tema claro y oscuro propio (sin colores dinámicos). MVVM: WeatherViewModel expone un StateFlow<WeatherUiState> con 4 estados (Loading, Empty, Error, Success). Datos de ejemplo en SampleData. Textos en values (inglés) y values-es. @Preview de los 4 estados.
Decisiones: el estado del cielo es un enum propio (WeatherCondition) con texto e icono, que se calcula desde el código WMO (la API devuelve números).
Problema real: lint avisó (PluralsCandidate) de que «%d percent» debería ser un plural. Se cambió a «%1$d%%».

Paso 2: red (commit fdbd38c)
Contenido: Retrofit + OkHttp + kotlinx.serialization. DTOs de la respuesta. WeatherRepository convierte el DTO en el modelo propio, así que el ViewModel no sabe nada de Retrofit. AppContainer + ViewModelProvider.Factory (sin Hilt). Permiso INTERNET y atribución «Datos: Open-Meteo.com».
Comprobado: los datos que devolvía el repositorio coincidían con los de la API consultada directamente con curl.

Paso 3: errores (commit fc3b4a1)
Contenido: WeatherError con un caso por tipo de fallo y safeApiCall, que traduce cada excepción a su caso. Mensajes en strings, botón Reintentar que vuelve a pasar por «cargando», timeouts en OkHttp y log de red solo en BuildConfig.DEBUG.
Detalle importante: el orden de los catch. SocketTimeoutException y UnknownHostException también son IOException; si IOException fuera primero, se las tragaría todas con el mismo mensaje.
Tests: MockWebServer simula 503, JSON roto, campo que falta, servidor que no contesta, host inexistente y conexión rechazada.

Paso 4: ubicación (commit 11a7932)
Contenido: solo ACCESS_COARSE_LOCATION. El permiso se pide al pulsar «Usar mi ubicación», después de un diálogo que explica para qué se usa. Fused Location Provider (getCurrentLocation y, si no hay, lastLocation). Geocoder para el nombre del sitio, con «Tu ubicación» si no lo da. Búsqueda de ciudad con la API de geocodificación y validación previa del texto. La app arranca en estado vacío.
Permiso bloqueado: se detecta cuando, tras denegar, shouldShowRequestPermissionRationale devuelve false.
Decisión: LocationSource es una interfaz para poder probar el ViewModel sin móvil.

Paso 5: intents (commit 09ab07a)
Contenido: compartir (ACTION_SEND + chooser, sin coordenadas en el texto), ver en el mapa (geo:) y abrir los ajustes de la app (ACTION_APPLICATION_DETAILS_SETTINGS, desde el aviso de permiso bloqueado). Se captura ActivityNotFoundException.
Problema real: String.format("%.2f") con el idioma en español escribe «40,42» con coma, y el URI geo: deja de ser válido. Se formatea con Locale.US (hay un test que lo comprueba).

Paso 6: sensores (commit 6592aee)
Contenido: ShakeDetector (umbral 2,7 g y mínimo 1 s entre sacudidas) como lógica pura con tests. El listener se registra en onResume y se quita en onPause con LifecycleResumeEffect. Al agitar: vibración corta y mensaje.
Barómetro (opcional): no está hecho.
Respuesta a «Sin el tiempo mínimo, ¿cuántas recargas lanza una sacudida?»: varias. Una sacudida son varias lecturas seguidas por encima del umbral (con SENSOR_DELAY_UI llegan unas 15 por segundo), y cada una lanzaría una recarga. El test variasLecturasFuertesSeguidas_cuentanComoUnaSola lo muestra.
Comprobado en el emulador: una sacudida de 0,6 s produjo exactamente 1 recarga. Una «sacudida» de más de 1 s cuenta como dos, que es lo previsto.

Paso 7: segundo plano (commit 7747f8a)
Contenido: Room guarda la última previsión y se muestra al abrir sin esperar a la red; luego se intenta actualizar y, sin conexión, se avisa con «Se muestra la última previsión guardada». RainCheckWorker con WorkManager: cada 6 h, solo con conexión, trabajo único con KEEP. Notificación si mañana la lluvia llega al 60 %, con PendingIntent explícito a MainActivity (FLAG_IMMUTABLE). POST_NOTIFICATIONS se pide al activar el interruptor «Aviso de lluvia».
«Revisa antes de seguir»: el intervalo es de 6 h (≥ 15 min). Con KEEP, programarlo 3 veces deja 1 sola tarea (comprobado, mismo id). El intent de la notificación es explícito.
Comprobado: el Worker real lanzó la notificación («Mañana va a llover… 100 %») y al tocarla abre MainActivity. En el emulador, en modo avión, se ve la última previsión.

Paso 8: seguridad (commit 6485a64)
Contenido: DataStore para la unidad (°C/°F, se manda a la API como temperature_unit) y la última ciudad (aparece en el buscador al abrir). La caché guarda la unidad: versión 2 de la base de datos con su migración (probada con una base de datos de la versión 1).

Repaso:
Permisos propios: INTERNET, ACCESS_COARSE_LOCATION y POST_NOTIFICATIONS. Los que añade WorkManager están explicados en el manifiesto.
usesCleartextTraffic="false": en Android 8 (minSdk 26) el http sin cifrar todavía estaba permitido por defecto.
Sin claves: Open-Meteo no necesita.
Logcat: el log de red oculta latitude, longitude y name. Comprobado en el emulador, donde no aparece ninguna coordenada.
Problema real: el diálogo de permiso decía que la ubicación «no se guarda», pero desde el paso 7 la caché guarda las coordenadas. Se corrigió el texto.
Cómo se ha comprobado todo
46 tests de JVM (ViewModel, repositorio con MockWebServer, validador, detector de sacudidas, umbral de lluvia, URI geo, ocultación de logs). Lint sin errores.
Prueba temporal con la API real (no está en el repo): búsqueda, validación, compartir, mapa, °F, aviso de lluvia, error de ciudad inexistente, modo oscuro, inglés, Worker con notificación y migración de Room.
Emulador (API 37): permiso de ubicación (el sistema ofrece solo «aproximada»), ubicación, sacudida y modo avión.
Pendiente de probar
Un móvil real.
Denegar el permiso de ubicación dos veces y usar el botón «Ajustes».
Que la notificación aparezca sola a las 6 h.
Truco para el emulador: adb emu geo fix no le dio posición al emulador sin ventana. Funciona poner la ubicación desde Extended controls → Location del emulador con ventana.
