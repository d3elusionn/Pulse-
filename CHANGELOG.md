# Changelog / Historial de cambios

All notable changes are documented here in reverse chronological order.
Todos los cambios relevantes se documentan aquí, de la versión más reciente a la más antigua.

## v1.0-rc.9 — 2026-12-13

### English

- Advanced: movable floating FPS counter over the selected app with approximately one-second updates, a close button and an in-app stop control.
- Explicit overlay authorization and Shizuku required. Uses recent SurfaceFlinger presentation timestamps, not screen refresh rate or internal engine FPS. Shows unavailable when there is insufficient reliable data.
- User-started foreground service only during measurement; stops at screen-off, on request, or after 30 minutes. Separate session; no screen capture or accessibility permissions.
- Existing 15-second test remains available. Standard retains Android 6+ without the overlay permission or service. Physical testing pending.

### Español

- Advanced: contador flotante desplazable sobre la app seleccionada, actualizado aproximadamente cada segundo, con botón de cierre y detención desde Pulse.
- Requiere autorización de superposición y Shizuku. Usa timestamps recientes de presentación de SurfaceFlinger, no Hz ni FPS internos del motor. Indica datos no disponibles si no hay una medición fiable.
- Servicio en primer plano iniciado por el usuario solo durante la medición; termina al apagar pantalla, manualmente o a los 30 minutos. Sin captura de pantalla ni permisos de accesibilidad.
- Se conserva la prueba de 15 segundos. Standard mantiene Android 6+ sin servicio ni permiso de superposición. Pruebas físicas pendientes.

## v1.0-rc.8 — 2026-12-13

### English

- Advanced: reversible disabling of a small allowlist of optional installed system preloads, per-app background restriction (Android 9+), selective ART speed-profile compilation (Android 8+), conservative logical resolution test (85% dimensions), cold launch timings and local operation report.
- FPS Monitor: on-demand 15-second sampling of presentation timestamps for one unambiguous game surface after 5 seconds of preparation. Requires compatible SurfaceFlinger output. No overlay; incomplete samples are rejected. This estimates presented surface FPS, not game-engine FPS or screen refresh rate.
- Original settings backed up before reversible changes; restore readback required before removing backups. ART compilation cannot be restored exactly. No guaranteed speed gain; physical tests pending.
- Standard remains Android 6+ without Shizuku; Advanced remains Android 7+.

### Español

- Advanced: desactivación reversible de una lista reducida de preinstaladas opcionales, restricción de segundo plano por app (Android 9+), compilación ART speed-profile selectiva (Android 8+), prueba conservadora de resolución lógica (85% de dimensiones), medición de apertura en frío e historial local.
- FPS Monitor: muestreo bajo demanda durante 15 segundos de fotogramas presentados por una superficie inequívoca tras 5 segundos de preparación. Requiere salida compatible de SurfaceFlinger. Sin superposición flotante; descarta muestras incompletas. Estima FPS de la superficie, no del motor ni Hz de pantalla.
- Respaldo previo y verificación al restaurar cambios reversibles. La compilación ART no se puede restaurar exactamente. Sin garantía de aumento de velocidad; pruebas físicas pendientes.
- Standard conserva Android 6+ sin Shizuku; Advanced conserva Android 7+.

## v1.0-rc.7 — 2026-12-13

### English

- Standard edition supports Android 6.0 (API 23), including original Galaxy J2 Prime firmware. No Shizuku dependency, provider or privileged service.
- Advanced edition requires Android 7.0 (API 24) and retains optional Shizuku integration.
- Both editions include the same basic maintenance, diagnostics, device lab and CPU SHA-256 benchmark.
- Shared app ID: the editions replace each other when signatures match. Restore advanced settings before switching to Standard; do not clear app data before restoring.
- Builds and lint checks for both variants; verify SDK levels, manifest separation and matching signatures within the same build. Physical-device testing pending.

### Español

- Edición Standard compatible con Android 6.0 (API 23), incluido el firmware original del Galaxy J2 Prime. Sin dependencia, proveedor ni servicio privilegiado de Shizuku.
- Edición Advanced requiere Android 7.0 (API 24) y conserva Shizuku opcional.
- Ambas incluyen las mismas funciones básicas, diagnóstico, laboratorio y prueba de CPU SHA-256.
- Identificador compartido: las ediciones se sustituyen cuando coinciden las firmas. Restaura los ajustes avanzados antes de pasar a Standard; no borres los datos antes de restaurar.
- Compilación y lint de ambas variantes, comprobación de SDK, separación de manifiestos y firmas coincidentes dentro de una misma compilación. Pruebas físicas pendientes.

## v1.0-rc.6 — 2026-12-13

**Compatibility / Compatibilidad:** Android 7.0+ (API 24), required by the Shizuku library. Android 6.0 users can continue with RC 5. / Android 7.0+ (API 24), requerido por la biblioteca Shizuku. Los usuarios de Android 6.0 pueden continuar con RC 5.

### English

- Optional Advanced Mode (Shizuku v13+, primary user).
- Reversible system animation settings with original-value backup and readback.
- Explicit force-stop of eligible user apps, with protected app checks and confirmation.
- Native Game Mode query and supported mode changes with saved originals and readback.
- Advanced restoration for saved values.
- Short SHA-256 CPU throughput benchmark with median of three rounds, temperature checks and saved baseline.
- Shizuku API/provider dependency; scoped on-demand service, no permanent daemon or arbitrary commands. Physical testing pending. No guaranteed performance improvement. Restore settings before clearing app data or uninstalling.

### Español

- Modo avanzado opcional (Shizuku v13+, usuario principal).
- Animaciones del sistema reversibles con respaldo y lectura posterior.
- Detención explícita de apps de usuario elegibles, con protección y confirmación.
- Consulta y cambio de modos de juego nativos compatibles con respaldo y verificación.
- Centro de restauración avanzado.
- Prueba breve de rendimiento SHA-256 en CPU, mediana de tres rondas, comprobación térmica y referencia guardada.
- Dependencia de Shizuku API/provider; servicio bajo demanda con operaciones limitadas, sin demonio permanente ni comandos arbitrarios. Pruebas físicas pendientes. No se garantiza una mejora de rendimiento. Restaurar antes de borrar los datos o desinstalar Pulse.

## v1.0-rc.5 — 2026-12-13

### English

- Expanded camera metadata: normal and maximum-resolution sensor arrays, high-resolution JPEG outputs, physical sensor size, optical/electronic stabilization, ISO, exposure, zoom and RAW support.
- Video stream sizes with theoretical frame rates, auto-exposure FPS ranges and reported high-speed modes.
- Clarifies pixel binning and manufacturer restrictions; unavailable metadata is not fabricated. No camera capture, new permissions or dependencies.

### Español

- Especificaciones ampliadas de cámaras: matriz normal y de máxima resolución, JPEG de alta resolución, tamaño físico del sensor, estabilización óptica/electrónica, ISO, exposición, zoom y RAW.
- Tamaños de salida de video con FPS teóricos, rangos de exposición automática y modos de alta velocidad reportados.
- Aclara el agrupamiento de píxeles y las restricciones del fabricante. Sin captura de cámara, nuevos permisos ni dependencias.

Physical testing pending / Pruebas físicas pendientes.

## v1.0-rc.4 — 2026-12-12

### English

**Improved**
- Display: current refresh rate, all unique Android-reported supported refresh rates and maximum detected rate.
- Shows rates at the active resolution separately when they differ from the complete list.
- Device specifications overview shows maximum detected refresh rate; device-specific display facts include available rates.
- Detected from Android display modes without hardcoded model specifications. Adaptive rates not exposed by Android may be absent.

### Español

**Mejorado**
- Pantalla: frecuencia actual, todas las frecuencias compatibles únicas que informa Android y frecuencia máxima detectada.
- Frecuencias a la resolución activa por separado cuando difieren del listado completo.
- Resumen de especificaciones con la frecuencia máxima detectada y curiosidades basadas en los modos disponibles.
- Detección mediante los modos de pantalla de Android, sin valores fijos por modelo. Algunas frecuencias adaptativas no expuestas por Android pueden no aparecer.

No new permissions or dependencies / Sin permisos ni dependencias nuevos. Physical testing pending / Pruebas físicas pendientes.

## v1.0-rc.3 — 2026-12-12

### English

**Added**
- Smart Optimize: on-demand memory, storage, battery and thermal assessment with recommendations.
- Protected Apps: saved exclusions enforced in Pulse's manual, quick, widget and profile RAM cleanup paths.
- Restore Center: inspect and restore saved display and sync settings with confirmation.
- Charging Monitor: net battery current, average current, voltage, estimated battery power, battery temperature and Android thermal status where supported.
- Lite Mode: five-second monitor refresh, no live graph drawing or fun facts, simpler button feedback.

**Limitations**
- No new permissions, runtime dependencies or permanent background services. Sensor availability varies; net battery power is not charger power. Android controls actual process termination. Shizuku and other planned tools are not yet implemented. Physical tests pending.

### Español

**Añadido**
- Smart Optimize: análisis bajo demanda de RAM, almacenamiento, batería y estado térmico, con recomendaciones.
- Aplicaciones protegidas: exclusiones guardadas y comprobadas en las solicitudes de limpieza manual, rápida, del widget y de perfiles.
- Centro de restauración: consultar y restaurar ajustes guardados de pantalla y sincronización con confirmación.
- Monitor de carga: corriente neta y promedio, voltaje, potencia neta estimada, temperatura de batería y estado térmico de Android cuando están disponibles.
- Modo ligero: actualización cada cinco segundos, sin dibujo de gráficos en vivo ni curiosidades, con respuesta visual de botones simplificada.

**Limitaciones**
- Sin permisos, dependencias adicionales ni servicios permanentes nuevos. Los sensores dependen del dispositivo; la potencia neta de batería no equivale a la potencia del cargador. Android controla el cierre de procesos. Shizuku y las demás herramientas previstas siguen pendientes. Pruebas físicas pendientes.

## v1.0-rc.2 — 2026-12-12

### English

**Added**
- Current profile indicator in Home, Tools, Profiles, Custom Profile and profile results.
- Selected profile highlighting and quick access to change profiles.
- Last application attempt timestamp and actual Android brightness, timeout, sync and battery saver settings. Refresh status on reopening or manually in Profiles.
- Clearly distinguishes saved selection from actual system state.

### Español

**Añadido**
- Indicador del perfil actual en Inicio, Herramientas, Perfiles, Perfil personalizado y resultados.
- Perfil seleccionado destacado y acceso rápido para cambiarlo.
- Fecha y hora del último intento de aplicación, brillo, tiempo de pantalla, sincronización y ahorro de batería reales. Actualización al volver a abrir el apartado o manualmente en Perfiles.
- Distinción entre selección guardada y estado real de Android.

No new permissions / Sin permisos nuevos. Physical testing pending / Pruebas físicas pendientes.

## v1.0-rc.1 — 2026-12-12

### English

**Added**
- Pulse identity and minimalist waveform launcher icon, retaining the existing Android application ID.
- Live monitor with foreground RAM and battery temperature graphs, battery state and free storage.
- Manual color-area and touch-grid tests, test tone, haptic feedback request and sensor inventory.
- Gaming and editable custom profiles with reversible display settings and optional sync pause.
- Tools dashboard, Battery Lab shortcut and About/Privacy page.

**Limitations**
- RC 1 is a prerelease, not stable. Shizuku integration, permanent signing, persistent history, duplicate cleaner, benchmarks and network diagnostics remain pending. Android controls actual process termination; no CPU/FPS boost is guaranteed. Device tests pending.

### Español

**Añadido**
- Identidad Pulse e icono minimalista de onda, conservando el identificador de aplicación Android.
- Monitor en vivo con gráficos de RAM y temperatura de batería, carga y almacenamiento libre, solo en primer plano.
- Pruebas manuales de colores y cuadrícula táctil, tono de audio, respuesta háptica e inventario de sensores.
- Perfiles de juegos y personalizado con ajustes reversibles de pantalla y pausa opcional de sincronización.
- Menú Herramientas, acceso a Battery Lab y sección Acerca de/Privacidad.

**Limitaciones**
- RC 1 es una versión candidata, no estable. Pendientes Shizuku, firma permanente, historial persistente, limpieza de duplicados, benchmarks y diagnóstico de red. Android controla el cierre de procesos; no se promete mejorar FPS ni CPU. Pruebas físicas pendientes.

## v1.5-beta.11 — 2026-12-12

### English

**Improved**
- Offline commercial processor name resolution across multiple chipset manufacturers, with known aliases and selected verified device matches for ambiguous identifiers.
- MT6878 is resolved to Dimensity 7300 on confirmed Moto G86/G86 Power models; shared identifiers otherwise display a family rather than an invented exact variant.
- Raw chip codes are retained, duplicate identifiers removed, and CPU facts use the same resolver.
- Consistent spacing between cards, buttons and device summary rows; unified back button in device details.

### Español

**Mejorado**
- Identificación local de nombres comerciales de procesadores de distintos fabricantes, mediante equivalencias y coincidencias verificadas para determinados códigos compartidos.
- MT6878 se identifica como Dimensity 7300 en los modelos Moto G86/G86 Power correspondientes; en otros equipos con códigos compartidos se indica la familia en lugar de inventar la variante exacta.
- Se conservan los códigos originales, se eliminan identificadores duplicados y se usa el mismo resolvedor en las curiosidades de CPU.
- Separación uniforme entre tarjetas, botones y filas de resumen; botón de retroceso unificado en detalles del dispositivo.

**Limitations / Limitaciones**
- The offline chipset reference is not exhaustive. Unknown commercial names are explicitly unavailable. Physical testing pending.
- El catálogo local de chips no es exhaustivo. Los nombres comerciales desconocidos se indican como no disponibles. Pruebas físicas pendientes.

## v1.5-beta.10 — 2026-12-12

### English

**Changed**
- Universal device-specific facts generated from the installed device's detected hardware and software, without hardcoded model-specific facts.
- Prioritize randomly selected detected-device facts in each relevant section; contextual general facts are a fallback if a different personalized fact is unavailable.
- Camera facts are generated from the reported JPEG resolution, aperture and video output size.
- All brands and models use the same detection logic. Unknown specifications are not guessed. No additional permissions or internet access.

### Español

**Cambios**
- Curiosidades universales generadas automáticamente a partir del hardware y software detectados en el dispositivo donde se instala la aplicación, sin datos curiosos predefinidos por modelo.
- Se prioriza un dato aleatorio del equipo en cada apartado correspondiente; se usan datos generales del tema si no hay otra curiosidad personalizada disponible.
- Curiosidades de cámara generadas a partir de la resolución JPEG, apertura y tamaño de salida de video reportados.
- Todas las marcas y modelos utilizan la misma lógica de detección. Sin inventar especificaciones desconocidas, permisos adicionales ni acceso a internet.

Physical testing pending / Pruebas físicas pendientes.

## v1.5-beta.9 — 2026-12-12

### English

**Added**
- Initial device-specific facts generated from detected hardware on all supported models, plus manually written examples for two models. Superseded by universal generation in Beta 10.
- Personalized facts are prioritized in relevant sections and mixed with general facts, without consecutive repeats.
- Unknown or unavailable specifications are not guessed. No personal identifiers, network requests or new permissions.

**Fixed**
- Camera list sorting compatibility with Android 6 (API 23).

### Español

**Añadido**
- Primera implementación de curiosidades generadas por hardware detectado en todos los modelos compatibles, con ejemplos adicionales escritos para dos modelos. Sustituida por la generación universal de Beta 10.
- Se priorizan los datos del equipo y se combinan con curiosidades generales del apartado, sin repetir consecutivamente.
- No se inventan especificaciones desconocidas. Sin identificadores personales, consultas a internet ni nuevos permisos.

**Corregido**
- Compatibilidad de ordenación de cámaras con Android 6 (API 23).

Physical testing pending / Pruebas físicas pendientes.

## v1.5-beta.8 — 2026-12-12

### English

**Added**
- Device camera specifications for front, rear and additional exposed cameras: reported sensor and JPEG resolution, aperture, focal length, flash, focus and maximum video output size.
- Expanded contextual fact library to 67 bilingual facts, with a separate collection for each supported section including cameras and maintenance.
- No camera permission or image capture; unavailable metadata is explicitly labeled.

### Español

**Añadido**
- Especificaciones de cámaras frontales, traseras y adicionales expuestas por Android: resolución del sensor y JPEG, apertura, distancia focal, flash, enfoque y tamaño máximo de salida de video.
- Biblioteca de 67 datos curiosos bilingües, separados por apartado, incluidos cámaras y mantenimiento.
- Sin permiso de cámara ni captura de imágenes; se indica cuando un dato no está disponible.

**Limitations / Limitaciones**
- Some cameras and metadata may be hidden by the manufacturer. Video output size does not guarantee recording modes. Physical tests pending.
- El fabricante puede ocultar cámaras y metadatos. El tamaño de salida de video no garantiza los modos de grabación. Pruebas físicas pendientes.

## v1.5-beta.7 — 2026-12-12

### English

**Added**
- Contextual Useful tips cards with bulleted lists in six maintenance and settings sections.
- One random Did you know? fact on opening or refreshing Home or any device details category. No immediate repeat during the activity lifetime.
- 19 tips and 29 facts translated into Spanish and English.

### Español

**Añadido**
- Tarjetas de Consejos útiles con listas en seis apartados de mantenimiento y configuración.
- Un dato curioso aleatorio al abrir o actualizar Inicio o cualquier categoría de detalles del equipo, sin repetición inmediata mientras siga viva la actividad.
- 19 consejos y 29 datos curiosos en español e inglés.

No new permissions, internet requests or background services / Sin nuevos permisos, solicitudes de internet ni servicios en segundo plano. Physical tests pending / Pruebas físicas pendientes.

## v1.5-beta.6 — 2026-12-12

### English

**Added**
- Six-step Battery Health measurement guide in the app.
- Charge counter and charger availability, manual refresh, elapsed time and charge gain progress.
- Session readiness and explanations for missing requirements or inconsistent readings.

### Español

**Añadido**
- Guía de seis pasos para medir la salud de batería.
- Estado del contador y cargador, actualización manual, tiempo transcurrido y progreso de carga.
- Indicaciones de sesión lista, requisitos pendientes o lecturas inconsistentes.

No background monitoring or new permissions / Sin monitorización en segundo plano ni nuevos permisos. Physical tests pending / Pruebas físicas pendientes.

## v1.5-beta.5 — 2026-12-12

### English

**Added**
- Battery health percentage, original and estimated maximum capacity in mAh, remaining charge, estimation method and confidence.
- Driver readings, preliminary charge-counter estimate and median of up to 12 manually recorded charging sessions.
- Model-specific typical capacity lookup and manual override.
- Start/finish/cancel charging measurement and clear local measurement history.

**Limitations**
- Charge counter and driver data depend on device support. Session measurements require at least 20 percentage points of uninterrupted charging and 10 minutes, confirmed by the user. No background monitoring or new permissions. Estimates are not factory-calibrated. Physical tests pending.

### Español

**Añadido**
- Porcentaje de salud de batería, capacidad original y máxima estimada en mAh, carga restante, método y confianza.
- Lecturas del controlador, estimación preliminar con contador de carga y mediana de hasta 12 sesiones registradas manualmente.
- Capacidad típica de modelos conocidos y opción de editarla manualmente.
- Iniciar/finalizar/cancelar mediciones y borrar historial local.

**Limitaciones**
- Los datos dependen del dispositivo. Las sesiones requieren al menos 20 puntos porcentuales de carga continua y 10 minutos, confirmados por el usuario. Sin monitorización en segundo plano ni nuevos permisos. Estimaciones no calibradas de fábrica. Pruebas físicas pendientes.

## v1.5-beta.4 — 2026-12-12

### English

**Changed**
- Minimal two-tone launcher mark and silent widget refresh after RAM action; no popup or inline cleanup message.
- Back history for nested screens; rescans when returning to file results.
- Battery health condition and estimated capacity ratio only when full/design readings are accessible.
- Profiles report verified brightness, screen timeout and optional auto-sync changes, with restoration of saved values. Performance requests background cleanup and clears own cache. Display authorization continues the selected profile on return. Auto-sync pause is opt-in and may delay updates.

**Limitations**
- No guaranteed RAM/performance gain, no forced system battery saver or CPU clock changes; capacity health may be unavailable. Physical-device tests pending.

### Español

**Cambios**
- Icono de lanzamiento minimalista de dos tonos y widget silencioso tras liberar RAM; sin mensajes emergentes ni texto adicional.
- Historial de retroceso en pantallas anidadas; se vuelve a analizar la carpeta al regresar a resultados.
- Estado de salud de batería y relación de capacidad estimada solo cuando el controlador informa ambas capacidades.
- Perfiles con resultado verificable de brillo, tiempo de pantalla y sincronización opcional, con restauración de valores guardados. Rendimiento solicita cierre de procesos y limpia caché propia. El perfil continúa al volver de autorizar ajustes. Pausar sincronización es opcional y puede retrasar actualizaciones.

**Limitaciones**
- No se garantiza ganar RAM o rendimiento; no se fuerza el ahorro del sistema ni se cambia la frecuencia de CPU. La salud de capacidad puede no estar disponible. Pruebas físicas pendientes.

## v1.5-beta.3 — 2026-12-12

### English

**Changed**
- Minimal line icons and transparent icon-first widget; shorter metric labels and rounded translucent RAM action.
- Select all and clear all in RAM app selection, widget settings and displayed deletable files. Confirmation remains required for deletion.
- Decimal GB, MB and KB rather than GiB/MiB/KiB.
- Performance applies background cleanup and own-cache cleanup directly, with results. Optional brightness and screen timeout settings for Performance/Battery life; Balanced restores saved values. System settings require authorization.

- APK signature and minimum SDK checked by CI; downloadable SHA-256 checksum. Installation on J2 Core is not yet verified; debug-signature conflict is possible.

### Español

**Cambios**
- Iconos lineales minimalistas y widget transparente con menos texto y botón de RAM translúcido.
- Seleccionar todo y deseleccionar todo en selección de apps, configuración del widget y archivos eliminables visibles. Se conserva la confirmación antes de borrar.
- Unidades decimales GB, MB y KB.
- Rendimiento ejecuta limpieza de procesos y caché propia con resultados. Brillo y tiempo de pantalla opcionales en Rendimiento/Autonomía; Equilibrio restaura valores guardados. Requiere autorización para ajustes del sistema.

- Verificación de firma y SDK mínimo en CI, con suma SHA-256 descargable. Instalación física en J2 Core pendiente; posible conflicto de firma de desarrollo.

## v1.5-beta.2 — 2026-12-12

### English

**Changed**
- Fixed bottom navigation with native line icons for Home, Clean, Device and Settings.
- Circular RAM usage indicator, clearer primary action and quick-action rows.
- Rounded cards, improved typography, spacing, touch feedback and grouped settings.
- Refined hardware detail rows and widget typography.
- Retained previous functionality, accent colors and language choices, light/dark themes and profiles. No new runtime dependencies or permissions.

### Español

**Cambios**
- Navegación inferior fija con iconos lineales nativos para Inicio, Limpieza, Equipo y Ajustes.
- Indicador circular de uso de RAM, acción principal destacada y accesos rápidos.
- Tarjetas redondeadas, mejor tipografía, espaciado, respuesta táctil y ajustes agrupados.
- Detalles de hardware y tipografía del widget más claros.
- Se conservan las funciones, colores e idiomas anteriores, temas claro/oscuro y perfiles. Sin nuevas dependencias ni permisos.

Physical device testing pending / Pruebas físicas pendientes.

## v1.5-beta.1 — 2026-12-12

### English

**Changed**
- Reorganized Home, Clean, Device and Settings navigation with direct RAM cleanup.
- Smaller resizable widget, centered content, rounded button and height-adaptive extra readings.
- One-tap requests to close eligible background processes on Android 6–13, with optional custom app selection. Automatic exclusions are best-effort; Android decides which processes close.
- Actual before/after free RAM and request count; visible failure status.
- Friendly SoC names including Qualcomm Snapdragon 450 (SDM450) and Samsung Exynos 7570; raw chip identifier, OS ABIs and explicit binary memory units.
- Performance profile requests RAM cleanup; battery-life profile optionally reduces system brightness with permission; balanced restores the saved brightness. No CPU clock or battery-saver override.

**Known limitations**
- Closing background processes may interrupt work and notifications, and does not guarantee increased free RAM. Android 14+ opens management. Widget dimensions depend on the launcher. Physical tests of this beta are pending.

### Español

**Cambios**
- Navegación Inicio, Limpieza, Equipo y Ajustes, con acción directa de RAM.
- Widget más pequeño y redimensionable, contenido centrado, botón redondeado y métricas adicionales adaptadas a su altura.
- Solicitudes de cierre de procesos secundarios con un toque en Android 6–13, con lista personalizada opcional. Exclusiones automáticas aproximadas; Android decide qué procesos cierra.
- RAM disponible antes y después, número de solicitudes y aviso si falla.
- Nombres comerciales de SoC conocidos, incluido Qualcomm Snapdragon 450 (SDM450) y Samsung Exynos 7570; identificador original, ABI del sistema y unidades binarias explícitas.
- Rendimiento solicita liberar RAM; Autonomía reduce el brillo con permiso; Equilibrio restaura el brillo guardado. No se altera la frecuencia de CPU ni se fuerza ahorro de batería.

**Limitaciones**
- El cierre de procesos puede interrumpir tareas y notificaciones, y no garantiza liberar RAM. Android 14+ abre gestión. Las dimensiones dependen del launcher. Pruebas físicas pendientes.

## v1.4-beta.2 — 2026-12-12

### English

**Changed**
- Replaced the lightning bolt launcher icon with a rounded blue performance gauge.
- Adaptive launcher icon for Android 8.0+ with a rounded vector fallback for older supported launchers.
- Existing functionality and Android requirements are unchanged.

### Español

**Cambios**
- Se reemplazó el icono de rayo por un indicador de rendimiento azul y redondeado.
- Icono adaptativo desde Android 8.0 y alternativa vectorial redondeada para launchers antiguos compatibles.
- Se mantienen las funciones y los requisitos de Android.

## v1.4-beta.1 — 2026-12-12

### English

**Added**
- Eight accent colors (blue, green, red, purple, pink, orange, yellow and gray) and restore-original option.
- Persistent local color preference applied to buttons, indicators, checkboxes and widget text/action.
- Accent variants for light and dark themes.

**Changed**
- Widget progress uses the selected accent on Android 12+ and a neutral fallback on older versions.
- Bilingual README now lists intended device models and minimum Android requirements, distinguishing intended compatibility from verified testing.

### Español

**Añadido**
- Ocho colores de acento (azul, verde, rojo, morado, rosa, naranja, amarillo y gris) y restauración del color original.
- Preferencia local persistente para botones, indicadores, casillas de selección y texto/acción del widget.
- Variantes de acento para los temas claro y oscuro.

**Cambios**
- La barra del widget usa el acento en Android 12 o superior y un color neutro en versiones anteriores.
- README bilingüe con modelos objetivo y versiones mínimas de Android, distinguiendo compatibilidad prevista de pruebas verificadas.

## v1.3-beta.1 — 2026-12-12

### English

**Added**
- Home-screen widget showing used RAM, usage percentage, a refresh button and a RAM action.
- Widget also shows battery level, temperature and used internal storage.
- Optional saved selection of non-system apps for one-tap background-process cleanup on Android 6–13.
- Interactive My device dashboard: six summary cards open separate CPU/GPU, RAM, storage, battery, display and system details.
- Direct maintenance shortcuts from RAM, storage and battery details.

**Changed**
- Widget text follows the app's language preference.
- Widget readings refresh manually, on app entry and approximately every 30 minutes when Android schedules an update; no permanent service.
- On Android 14+, the RAM action opens management rather than closing other apps.

### Español

**Añadido**
- Widget de inicio con RAM utilizada, porcentaje, botón de actualización y acción de RAM.
- El widget también muestra batería, temperatura y almacenamiento interno ocupado.
- Selección guardada opcional de aplicaciones no pertenecientes al sistema para solicitar el cierre de procesos en segundo plano con un toque, en Android 6–13.
- Panel Mi dispositivo con seis tarjetas interactivas que abren detalles de CPU/GPU, RAM, almacenamiento, batería, pantalla y sistema.
- Accesos a mantenimiento desde los detalles de RAM, almacenamiento y batería.

**Cambios**
- El texto del widget sigue el idioma de la aplicación.
- Actualización manual, al abrir la app y aproximadamente cada 30 minutos según la programación de Android; sin servicio permanente.
- En Android 14 o superior, la acción de RAM abre la gestión en vez de cerrar otras aplicaciones.

## v1.2-beta.1 — 2026-12-12

### English

**Added**
- Spanish and English interface, with system-language mode and a locally saved manual preference.
- My device hardware and system dashboard: CPU/SoC, GPU renderer, OpenGL ES, available CPU cores and readable maximum frequencies, supported architectures, RAM, storage, battery, display, Android version and security patch.
- Battery current, voltage and reported charge cycles where supported.

**Changed**
- Unavailable or restricted hardware readings are labeled instead of estimated or invented. Values are snapshots.

### Español

**Añadido**
- Interfaz en español e inglés, con opción de seguir el idioma del sistema y guardar una preferencia manual.
- Panel Mi dispositivo: CPU/SoC, renderizador GPU, OpenGL ES, núcleos disponibles, frecuencias máximas legibles, arquitecturas, RAM, almacenamiento, batería, pantalla, versión de Android y parche de seguridad.
- Corriente, voltaje y ciclos de batería cuando el equipo los informa.

**Cambios**
- Se indican los datos de hardware no disponibles o restringidos. Las lecturas son instantáneas.

## v1.1-beta.1 — 2026-12-12

### English

**Added**
- Select non-system apps to request background-process cleanup on Android 6–13, with available RAM readings before and after.
- Scan selected folders for APK installers, possible temporary files and large files; preview and confirm bulk deletion.
- Optional local usage access to measure other apps' cache on Android 8+, with links to manual cache clearing in system settings.
- Clear the optimizer's own cache and report deleted file sizes.

**Changed**
- Added active maintenance tools alongside diagnostics. Android can ignore cleanup requests or restart apps; RAM changes do not prove better performance.
- Android 6–7 uses manual cache management; Android 14+ uses manual RAM management.

### Español

**Añadido**
- Selección de apps no pertenecientes al sistema para solicitar el cierre de procesos secundarios en Android 6–13, con mediciones de RAM disponible antes y después.
- Búsqueda en carpetas seleccionadas de APK, posibles temporales y archivos pesados, con revisión y eliminación múltiple confirmada.
- Acceso de uso opcional para medir caché de otras apps desde Android 8 y abrir los ajustes para limpiarla manualmente.
- Limpieza de caché propia y reporte del tamaño de los archivos eliminados.

**Cambios**
- Herramientas de mantenimiento activo junto con el diagnóstico. Android puede ignorar solicitudes o reiniciar apps; la variación de RAM no demuestra una mejora de rendimiento.
- Android 6–7 ofrece gestión manual de caché; Android 14+ ofrece gestión manual de RAM.

## v1.0-beta.1 — 2026-12-12

### English

**Added**
- Initial public test APK for Android 6.0 or newer.
- RAM, storage, battery level and battery temperature diagnostics.
- Installed app list with APK sizes and links to system settings.
- Large-file scanning and confirmed individual deletion in selected folders.
- Guided storage, battery and animation settings.
- Automatic device identification, adaptive recommendations, performance/balanced/battery-life profiles and light/dark themes.
- No root, ads, mandatory Internet or persistent background services.

### Español

**Añadido**
- Primer APK público de prueba para Android 6.0 o superior.
- Diagnóstico de RAM, almacenamiento, carga y temperatura de batería.
- Lista de aplicaciones con tamaño del APK y enlaces a los ajustes del sistema.
- Búsqueda de archivos grandes y eliminación individual confirmada en carpetas seleccionadas.
- Ajustes guiados de almacenamiento, batería y animaciones.
- Detección automática del dispositivo, recomendaciones adaptativas, perfiles de rendimiento/equilibrio/autonomía y temas claro/oscuro.
- Sin root, publicidad, internet obligatorio ni servicios permanentes.

## Notes / Notas

These are debug-signed test builds. Device compatibility and performance require physical testing. A different signing key may require uninstalling the previous beta. The optimizer cannot directly erase other apps' cache or change CPU settings without privileged access.

Son versiones de prueba con firma de desarrollo. La compatibilidad y el rendimiento requieren pruebas físicas. Si cambia la firma, puede ser necesario desinstalar la beta anterior. El optimizador no puede borrar directamente la caché de otras apps ni cambiar ajustes de CPU sin acceso privilegiado.

Developed with ChatGPT (GPT-6.2 by OpenAI).
