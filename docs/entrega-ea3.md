# Experiencia 3 · Kaiju · Equipo 5

La rúbrica exige un solo backend de usuarios para DSY1104 y DSY1105. El Encargo usa dos repositorios públicos, AplicacionKaiju y BackendStackll. BackendStackll ofrece los endpoints de Kaiju en el servicio Express de Gas El Volcán y aplica una migración adicional en PostgreSQL. La tabla `kaiju_usuario` mantiene los perfiles propios de inventario. El APK usa Retrofit para acceder a esas cuentas. Room conserva productos, existencias y movimientos en el teléfono, y Nager.Date aporta el calendario de feriados de Chile.

## Criterios del Encargo

| Peso | Criterio | Evidencia en la entrega |
|---:|---|---|
| 15% | Pantallas, formularios y navegación | Login real, gestión de usuarios y recorrido de inventario RF-01 a RF-10, con lector de códigos y avisos de stock bajo. |
| 15% | CRUD de usuarios con base de datos | Tabla `kaiju_usuario`, migración SQL, cuatro operaciones en Swagger y pruebas de integración en PostgreSQL. |
| 15% | CRUD desde la app | Administrador lista, crea, edita y elimina usuarios con Retrofit. El vendedor inicia sesión con la cuenta recién creada y recibe su perfil. |
| 15% | API externa visible | Pantalla Feriados y cliente Retrofit de Nager.Date con consulta al calendario de Chile. Es el requerimiento propio del equipo (RF-11, calendario de reposición). |
| 15% | Pruebas de código y de emulación | `testDebugUnitTest` y `connectedDebugAndroidTest`. JUnit, dobles de la API y una base Room de prueba para el emulador. |
| 10% | APK firmado y llave | [APK](../entrega/Kaiju-EA3.apk), [llave de práctica](../android/llaves/practica-ea3.jks), [configuración Gradle](../android/app/build.gradle.kts) y [captura](capturas/14-firma-ea3.png). |
| 15% | Dos repositorios, README y commits de los integrantes | Los dos integrantes tienen commits propios en AplicacionKaiju y en BackendStackll. En el backend, Diego Burgos firma la adaptación a Kaiju (migración, repositorio, rutas, esquema, servicio, tokens y pruebas de integración). |

La Guía 14 enseña Kotest, MockK y corrutinas con la Pokédex. Su ejercicio de 17 pruebas de ejemplo y 6 adicionales pertenece a esa actividad. La rúbrica del Encargo admite JUnit, MockK o Kotest y exige al menos 5 unitarias y 2 pruebas de pantalla en el emulador.

## Recorrido de comprobación

Antes de ensayar, inicia BackendStackll con su base de demostración, ejecuta `adb reverse tcp:3000 tcp:3000` y prepara desde Kaiju un producto con código `KA-001`, categoría Papelería, precio 1.500, mínimo 2 y una entrada de 3 unidades. Así el catálogo ya tiene un producto e historial al llegar a los pasos 4 y 5. Puedes usar `KA-002` en los pasos siguientes.

| Paso | Acción | Resultado esperado |
|---:|---|---|
| 1 | Abrir Kaiju EA3 | Se muestra el inicio de sesión. |
| 2 | Probar una cuenta inexistente e ingresar como administrador | Rechazo con mensaje de credenciales. El administrador abre el catálogo y ve **Gestionar usuarios**. |
| 3 | Crear un Vendedor, editar su nombre y crear otra cuenta para eliminarla | El listado refleja las operaciones y el vendedor conserva el cambio al volver a iniciar sesión. |
| 4 | Buscar `KA-001` por código o nombre y filtrar Papelería | Catálogo con nombre, categoría, precio y cantidad. Los productos al mínimo o por debajo aparecen marcados. |
| 5 | Abrir `KA-001` | Detalle e historial ordenado del movimiento más reciente al más antiguo. |
| 6 | Crear y editar `KA-002`. Intentar precio cero y código repetido | Los campos muestran sus errores y el catálogo conserva una sola ficha por código. |
| 7 | Registrar una entrada de 5 unidades para `KA-002` | Stock 5 e historial con fecha, tipo, cantidad y usuario. |
| 8 | Ajustar el conteo a 4, primero sin motivo y luego con motivo | Se exige motivo y confirmación. El stock queda en 4. |
| 9 | Ingresar como el Vendedor recién creado. Intentar una salida de 5 y luego una de 3 | La primera se rechaza y la segunda deja stock 1. El Vendedor tiene Catálogo y Movimiento. |
| 10 | Volver como Administrador y abrir Alertas | `KA-002` aparece si su mínimo es 1 o más. Al tocarlo se abre su detalle. |
| 11 | Abrir Feriados | Se muestran feriados de Chile y un resumen para planificación de reposición. |
| 12 | Forzar cierre, reabrir, ingresar y ver el detalle | Los productos y su historial permanecen. Revisa también los usuarios desde Gestión. |

Las dos pruebas Compose incluidas usan una API doble para seleccionar estados repetibles. Cuatro pruebas de Room usan SQLite en el emulador, incluida una que comprueba el stock y el historial al reabrir un archivo de base de datos. El recorrido opcional `RecorridoKaijuTest` prueba una instalación de desarrollo contra la API real y Nager.Date. Usa una base de demostración, ya que el recorrido crea un vendedor y un producto de prueba.

**Verificación del 26 de noviembre de 2026.** Pasaron 54 pruebas unitarias de Android, 6 pruebas de emulación de Compose y Room, el recorrido opcional con BackendStackll y Nager.Date, y 47 pruebas del backend con PostgreSQL 18. El APK se verificó con `apksigner` y se instaló y abrió en el emulador Android 17.

**Verificación del 29 de noviembre de 2026.** Sobre esta misma rama: 54 pruebas unitarias, las 7 pruebas de emulación (incluido `RecorridoKaijuTest` contra BackendStackll local y Nager.Date) y 47 pruebas del backend con PostgreSQL. La llave `practica-ea3.jks` del repositorio tiene el mismo certificado SHA-256 que firma el APK (`03:20:92:…:08:F0`).

## Preparación del video y del AVA

- Encargo (Parcial 4, 6%) y Presentación (Parcial 5, 24%) van a buzones distintos del AVA. Cada integrante sube ambos antes del domingo **29 de noviembre de 2026 a las 23:59**, hora de Santiago, y verifica que figuren enviados. El Encargo incluye ambos códigos fuente, APK y JKS.
- La presentación es un MP4 del equipo. Cada integrante dispone de hasta 10 minutos, con cámara y audio. Para el Equipo 5, con dos integrantes, el total puede llegar a 20 minutos.
- Cada integrante muestra el entorno, la arquitectura, el backend, la API externa, la persistencia, las pruebas, la firma y sus aportes de GitHub. El cambio funcional hecho en vivo debe tocar Android y el backend o la base. Debe ser distinto para cada integrante y su grabación debe ser continua. Equivale al 40% de la nota del video.
- Para ensayar, se puede planificar un cambio pequeño, como agregar un dato opcional a la cuenta y mostrarlo en Gestión de usuarios. En la grabación cada integrante explica y programa con sus propias palabras. La pauta permite anotar pasos y ensayar.
- Si un archivo supera el límite del AVA, la pauta permite presentar un documento con un enlace de Drive accesible para el docente. Cualquier cambio en GitHub después del plazo activa la penalización indicada en la rúbrica.
