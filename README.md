# Kaiju · Inventario y trazabilidad

App Android para el caso **Kaiju** (DSY1105 · Desarrollo de Aplicaciones Móviles · Duoc UC 2026-2).

## Entrega final (EFT)

| Recurso | Enlace |
|---|---|
| Documentación técnica (PDF) | [DSY1105_002D_Equipo05_Documentacion_Tecnica.pdf](docs/eft/DSY1105_002D_Equipo05_Documentacion_Tecnica.pdf) |
| Informe de pruebas y cobertura (PDF) | [DSY1105_002D_Equipo05_Informe_Testing.pdf](docs/eft/DSY1105_002D_Equipo05_Informe_Testing.pdf) |
| Backend | [github.com/vicenteehueichapan-boop/BackendStackll](https://github.com/vicenteehueichapan-boop/BackendStackll) |
| APK firmado | [entrega/Kaiju-EA3.apk](entrega/Kaiju-EA3.apk) |
| Planificación | [Tablero de Trello](https://trello.com/b/c2KIi6VL/kaiju-dsy1105-vicente-hueichapan) |

Sección 002D · Equipo 5.

## Descripción

Kaiju controla hoy su inventario con registros manuales y planillas, lo que genera diferencias de stock, movimientos sin registrar y reposiciones tardías. Esta app lo resuelve en tres frentes:

- **Stock al día:** cada entrada, venta, consumo o ajuste actualiza la cantidad disponible al instante.
- **Trazabilidad:** cada movimiento queda registrado con fecha, tipo, cantidad, usuario y motivo, y no se edita ni se borra.
- **Alertas de reposición:** un producto entra en alerta cuando su disponible llega a su stock mínimo; la app lo marca, lo lista en Alertas y avisa al teléfono.

Cada perfil ve las opciones de su trabajo. La app usa Kotlin, Jetpack Compose, Material 3 y MVVM. Las cuentas se guardan en PostgreSQL y el inventario en Room. Para la demostración se utilizan cuentas ficticias.

## Integrantes participantes

| Nombre completo | Correo |
| --- | --- |
| Vicente Hueichapan Poblete | vi.hueichapan@duocuc.cl |
| Diego Burgos Lopez | di.burgosl@duocuc.cl |

Aporte de cada integrante:

- **Vicente Hueichapan** ([@vicenteehueichapan-boop](https://github.com/vicenteehueichapan-boop)): análisis del caso y base de la app (pantallas, ViewModel, validaciones, Room y recursos nativos). En la EA3: backend de usuarios BackendStackll (el mismo de Fullstack II), inicio de sesión contra el backend, navegación según el perfil, APK firmado y su llave.
- **Diego Burgos** ([@DiegoBurgosL](https://github.com/DiegoBurgosL)): control de stock en las entradas, diseño negro con bordes blancos, colores por sección y capturas. Calendario de reposición con la API Nager.Date (requerimiento propio) y la firma del Hito 2. En la EA3: adaptación del backend a Kaiju (tabla `kaiju_usuario`, rutas, servicio y pruebas de integración), pantalla y ViewModel del CRUD de usuarios, inventario sin datos sembrados y sus pruebas. En la EFT: separación de los ViewModels por pantalla y reglas de dominio compartidas (`ReglasInventario`), con sus pruebas.

## Funcionalidades implementadas

| Requerimiento | Funcionalidad | Pantalla |
|---|---|---|
| RF-01 | Iniciar sesión con una cuenta del backend y abrir las opciones de su perfil | Login |
| RF-02 | Catálogo con nombre, categoría, precio y cantidad disponible | Catálogo |
| RF-03 | Búsqueda por nombre o código y filtro por categoría | Catálogo |
| RF-04 | Detalle del producto con su historial, del más reciente al más antiguo | Detalle |
| RF-05 | Crear y editar productos con formulario validado (solo administrador) | Formulario |
| RF-06 | Registrar entradas | Movimiento |
| RF-07 | Registrar salidas por venta o por consumo | Movimiento |
| RF-08 | Registrar ajustes por conteo físico, con motivo y confirmación | Movimiento |
| RF-09 | Marca de stock bajo, pantalla de alertas y notificación al teléfono | Catálogo, Movimiento, Alertas |
| RF-10 | Los datos se conservan al cerrar y volver a abrir la app (Room) | Toda la app |
| RF-11 (propio del equipo) | Calendario de reposición: feriados de Chile por año, el próximo feriado y cuántos productos en alerta hay que reponer antes de esa fecha (API externa Nager.Date, Guía 12) | Feriados |
| CRUD de usuarios | Listar, crear, editar y eliminar cuentas de Kaiju con persistencia en PostgreSQL | Gestión de usuarios |

**Reglas de negocio:** se validan en el ViewModel de cada pantalla (`FormularioProductoViewModel`, `MovimientoViewModel`) antes de guardar, con las reglas compartidas en `domain/ReglasInventario`: una salida nunca deja el stock bajo cero (RN-01); el precio es mayor que cero y el mínimo mayor o igual a cero (RN-02); el código es obligatorio y único (RN-03); todo ajuste exige motivo (RN-04); y un producto está en alerta cuando su disponible es igual o menor a su mínimo (RN-06). RN-05 se cumple en la base de datos: cada movimiento guarda fecha, tipo, cantidad y usuario, no existen operaciones para editarlo ni borrarlo, y el stock y su movimiento se guardan juntos en una sola transacción.

**Permisos por perfil:**

| Perfil | Puede |
|---|---|
| Administrador | Gestionar usuarios, crear y editar productos, registrar entradas y ajustes, ver alertas |
| Personal de venta | Consultar y registrar salidas por venta |
| Encargado de inventario | Registrar entradas, salidas por venta o consumo y ajustes, ver alertas |

**Stock inicial y ajuste:** un producto nuevo se crea con 0 unidades y su stock entra con una Entrada (la app la ofrece al guardarlo), para que toda unidad tenga historial. El ajuste funciona como un conteo físico: se ingresa lo contado, la app muestra la diferencia, pide confirmar y guarda esa diferencia con su motivo.

## Pasos para ejecutar

**Requisitos:** Android Studio 2026.1 o superior, Android SDK 36, un emulador o teléfono Android 8.0 o superior y el backend en ejecución. La primera sincronización de Gradle necesita internet.

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/vicenteehueichapan-boop/AplicacionKaiju.git
   ```
2. Abre el código del backend de la entrega y sigue la sección **Aplicación móvil Kaiju** de su README. Ejecuta las migraciones, crea la cuenta de administrador de demostración y arranca el servicio en el puerto 3000. [Repositorio del backend: BackendStackll](https://github.com/vicenteehueichapan-boop/BackendStackll)
3. En **File → Open**, abre `android/` y espera la sincronización de Gradle. Inicia el emulador desde **Device Manager** o conecta el teléfono por USB con depuración habilitada.
4. Ejecuta `adb reverse tcp:3000 tcp:3000` en el computador del backend. El APK de entrega se conecta a `http://127.0.0.1:3000/api/v1/kaiju/` en el dispositivo, a través de ADB. Si hay varios equipos conectados, indica el dispositivo con `adb -s <serie> reverse tcp:3000 tcp:3000`.
5. Presiona **Run ▶** para ejecutar la app de desarrollo, o instala el [APK firmado](entrega/Kaiju-EA3.apk) con `adb install entrega/Kaiju-EA3.apk` desde la raíz del repositorio.
6. Abre **Kaiju EA3** e ingresa con el correo y la contraseña que configuraste en el backend. El botón **Gestionar usuarios** de la barra superior permite dar de alta a Vendedor y Encargado. En una instalación nueva, crea los productos y sus entradas desde la app.

Para compilar con un servidor remoto, usa `-PkaijuBackendUrl=https://<host>/api/v1/kaiju/`. La app admite HTTP para el loopback del dispositivo. Para una URL en la red, usa HTTPS.

### Endpoints

Backend propio: [github.com/vicenteehueichapan-boop/BackendStackll](https://github.com/vicenteehueichapan-boop/BackendStackll). API externa: [Nager.Date](https://date.nager.at/Api).

| Servicio | Método y ruta | Uso |
|---|---|---|
| BackendStackll | `POST /api/v1/kaiju/auth/login` | Credenciales, token y perfil |
| BackendStackll | `POST /api/v1/kaiju/auth/logout` | Revocar sesión |
| BackendStackll | `GET /api/v1/kaiju/usuarios` | Listar cuentas como administrador |
| BackendStackll | `POST /api/v1/kaiju/usuarios` | Crear cuenta |
| BackendStackll | `PATCH /api/v1/kaiju/usuarios/{id}` | Editar cuenta |
| BackendStackll | `DELETE /api/v1/kaiju/usuarios/{id}` | Eliminar una cuenta |
| Nager.Date | `GET https://date.nager.at/api/v3/PublicHolidays/{anio}/CL` | Mostrar el calendario de reposición |

El cliente de usuarios es `UsuariosApiService` y el de feriados es `FeriadosApiService`. Cada inventario vive en el dispositivo que lo registró. El historial guarda el nombre y perfil del autor al momento del movimiento.

### Pruebas de la entrega

Desde `android/` (en Windows, usa `gradlew.bat`):

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Las unitarias usan JUnit y un dispatcher de prueba para corrutinas. Las de emulación cubren login y navegación según perfil, gestión de usuarios con una API doble y transacciones contra Room. `RecorridoKaijuTest` usa el backend y Nager.Date reales si recibe las opciones de instrumentación `kaijuAdminCorreo` y `kaijuAdminContrasena` de una cuenta ficticia, con ADB conectado a la base de demostración.

**Cobertura:** `./gradlew createDebugUnitTestCoverageReport` genera el informe JaCoCo en `app/build/reports/coverage/test/debug/`. El código lógico (dominio, modelos, ViewModels, repositorios y acceso a datos) tiene **93,1 %** de líneas cubiertas (593 de 637); las pantallas de Compose quedan fuera del cálculo. El detalle está en el [informe de pruebas](docs/eft/DSY1105_002D_Equipo05_Informe_Testing.pdf).

**Resultado (11-12-2026):** pasan las 140 pruebas unitarias y las 7 de emulación, incluido `RecorridoKaijuTest` contra el backend local y Nager.Date.

## Decisiones del proyecto

### Recursos nativos · ficha de decisión

Los dos recursos salen del caso: "notificaciones asociadas a niveles mínimos de stock" y "uso de la cámara para lectura de códigos QR o códigos de barras".

| Necesidad del caso | Recurso y API | Permiso y tipo | RF | Si el usuario dice que no |
|---|---|---|---|---|
| El encargado de inventario y el administrador necesitan enterarse cuando un producto llega a su mínimo | Notificaciones · `NotificationCompat` con canal propio | `POST_NOTIFICATIONS`, de tiempo de ejecución (Android 13+) | RF-09 | La pantalla Alertas sigue mostrando los productos y ofrece activarlo en Ajustes |
| Quien registra un movimiento necesita elegir el producto rápido y sin equivocarse de código | Cámara · Google code scanner (ML Kit) | Ninguno: Google Play services abre el lector y devuelve solo el código | RF-06, RF-07 | Elegir el producto de la lista |

- **Permiso en contexto:** se pide al tocar "Activar avisos" en Alertas, nunca al abrir la app. Si el usuario ya lo rechazó, la app explica antes de volver a pedirlo, con opción de decir "Ahora no". Al volver a la app se verifica otra vez (`LifecycleResumeEffect`).
- **Manifiesto:** declara `POST_NOTIFICATIONS` y la cámara como opcional (`uses-feature camera.any`, `required="false"`); antes de abrir el lector se revisa que el equipo tenga cámara.
- **MVVM:** el permiso se pide en la pantalla; el código leído y la decisión de avisar quedan en el ViewModel. La notificación se envía una vez, cuando un movimiento hace entrar un producto en alerta.
- **Emulador:** el lector necesita Google Play services con Play Store; si no está disponible, la app lo informa y ofrece elegir el producto de la lista.

### Animaciones

- **Marca "Stock bajo":** aparece y desaparece con `AnimatedVisibility` cuando un movimiento cruza el mínimo; se ve en la misma pantalla de Movimiento al registrar.
- **Color del disponible:** cambia de forma gradual con `animateColorAsState` al entrar o salir de alerta.
- **Navegación:** la pantalla nueva entra deslizándose; avanzar entra por la derecha y volver, por la izquierda.
- **Confirmación:** un Snackbar indica lo que se guardó y el disponible resultante.

### Identidad visual

Tema oscuro de Material 3 en negro, con acentos blancos y tarjetas con borde blanco suave, definido en `ui/theme/Theme.kt`. Cada sección del menú inferior tiene su color (Catálogo azul, Movimiento cian y Alertas rojo) para reconocerla de un vistazo. El rojo se reserva para stock bajo y errores; el verde, para el disponible normal y las entradas; el naranja, para las salidas. Cada pantalla tiene título, bajada e indicadores grandes, y la app tiene un ícono propio.

### Requerimiento propio del equipo: calendario de reposición (RF-11)

El caso de Kaiju reclama por las reposiciones tardías. Antes de un feriado los proveedores y los despachos se detienen, así que el equipo agregó el **calendario de reposición**: cruza los feriados de Chile (API externa Nager.Date) con los productos que ya están en alerta y muestra cuántos hay que reponer antes del próximo feriado. Solo lo ven el Administrador y el Encargado de inventario. El detalle está en [Integración con API REST](#integración-con-api-rest-calendario-de-reposición-guía-12-opción-b).

Las otras opciones del caso (productos más y menos vendidos, tendencias de venta) quedan fuera: requieren que el cliente defina cómo se miden y en qué período.

## Integración con API REST: calendario de reposición (Guía 12, Opción B)

Funcionalidad complementaria que consume una API externa con **Retrofit** y corrutinas, organizada en MVVM. Responde al problema de las reposiciones tardías: antes de un feriado, proveedores y despachos se detienen, por lo que conviene reponer con anticipación los productos que ya están en alerta de stock.

### API elegida

**Nager.Date** (<https://date.nager.at/Api>): API pública y gratuita de feriados, sin API Key ni registro. Es de solo lectura (GET) y responde en JSON.

| Concepto | Valor |
|---|---|
| URL base | `https://date.nager.at/api/v3/` |
| Endpoint | `GET PublicHolidays/{anio}/{pais}`; la app usa `pais = CL`, por ejemplo `https://date.nager.at/api/v3/PublicHolidays/2026/CL` |
| Convertidor | Gson, hacia la data class `FeriadoDto` |
| Código de estado | `200` éxito; `400` o `404` el año no está disponible |

Extracto de la respuesta (cada feriado es un objeto de la lista):

```json
[{ "date": "2026-12-08", "localName": "Inmaculada Concepción", "name": "Immaculate Conception",
   "countryCode": "CL", "global": true, "types": ["Public"] }]
```

### Qué muestra la pantalla

- Un campo **Año** (por defecto el año actual) y el botón **Buscar**.
- Tarjeta con el **próximo feriado**, su fecha y los días que faltan (solo cuando se consulta el año en curso).
- Tarjeta de **stock**: cuántos productos están hoy en alerta y un aviso para reponerlos antes de esa fecha. Usa los datos de Alertas que la app ya tiene.
- Lista de todos los feriados del año, con el próximo destacado.
- Tres estados claros: **carga** (`CircularProgressIndicator`), **éxito** (datos en pantalla) y **error** (mensaje claro y botón **Reintentar**).

### Cómo acceder a la función

1. Ejecutar la app con internet e ingresar como **Administrador** o **Encargado de inventario**.
2. Tocar la pestaña **Feriados** del menú inferior (a la derecha de Alertas).

El perfil **Vendedor** no ve la pestaña, igual que Alertas: la reposición no es parte de sus tareas.

### Cómo probar los casos

| Caso | Pasos | Resultado esperado |
|---|---|---|
| Consulta exitosa | Abrir Feriados (carga el año actual) o escribir `2027` y tocar **Buscar** | Se ve el indicador de carga y luego el resumen y la lista de feriados. |
| Mismo año otra vez | Buscar de nuevo un año ya consultado | Aparece "Datos reutilizados de una consulta anterior": no hay nueva llamada a la API. |
| Entrada inválida | Dejar el campo vacío, o escribir `abcd`, `26` o `1800`, y tocar **Buscar** | Mensaje de error bajo el campo; no se hace ninguna petición y se mantiene lo que había en pantalla. |
| Fallo de conexión | Activar el modo avión y buscar un año que no se haya consultado | Mensaje "No hay conexión a internet" con botón **Reintentar**. |
| Recuperación | Desactivar el modo avión y tocar **Reintentar** | Se carga la lista y desaparece el error. |
| Rotación | Girar el teléfono | El ViewModel conserva el estado, sin nueva consulta. |

Pruebas unitarias (sin red, con una API falsa), desde la carpeta `android/`:

```bash
./gradlew testDebugUnitTest
```

`FeriadosViewModelTest` cubre: consulta exitosa con el cálculo del próximo feriado, uso de la caché, entradas inválidas sin llamada a la API, fallo de conexión con recuperación al reintentar, tiempo agotado y respuesta sin feriados.

### Recorrido de los datos por capa MVVM

```text
Usuario toca "Buscar"
  → Pantalla       PantallaFeriados envía la acción al ViewModel
  → ViewModel      FeriadosViewModel.consultar() valida el año (4 dígitos, entre 2000 y 2100)
  → Repository     FeriadosRepository.obtenerFeriados(anio): ¿está en la caché de memoria?
  → ApiService     FeriadosApiService (Retrofit): GET PublicHolidays/{anio}/CL
  → Modelo / DTO   Gson crea List<FeriadoDto>; aModelo() la convierte en List<Feriado>
  → Repository     devuelve ResultadoFeriados (Exito o Fallo) y guarda el año en la caché
  → ViewModel      arma ContenidoFeriados (Cargando, Exito o Error) y lo publica en el StateFlow
  → Pantalla       collectAsStateWithLifecycle() y la dibuja: carga, datos o error con Reintentar
```

| Capa | Archivo (`feriados/`) | Responsabilidad |
|---|---|---|
| Modelo / DTO | `model/FeriadoDto.kt`, `model/Feriado.kt` | El DTO copia el JSON; `Feriado` es el dato ya validado (con `LocalDate`). También define `ResultadoFeriados` y `TipoFallo`. |
| ApiService | `data/FeriadosApiService.kt` | Contrato HTTP de Retrofit (`suspend`) y creación única del cliente. |
| Repository | `data/FeriadosRepository.kt` | Único que conoce la API: llama, convierte, traduce excepciones a mensajes y mantiene la caché por año. No lanza excepciones hacia el ViewModel. |
| ViewModel | `viewmodel/FeriadosViewModel.kt` | Valida la entrada, controla la consulta en curso y expone un `StateFlow` de solo lectura. Calcula el próximo feriado. |
| Pantalla | `ui/PantallaFeriados.kt` | Compose y Material 3. No tiene lógica: solo dibuja el estado y envía eventos. |

**Sin llamadas repetidas:** la primera consulta se hace en el `init` del ViewModel, una sola vez, y no dentro de un composable, así que recomponer o rotar no vuelve a llamar a la API. Además, un único Repository (`FeriadosModulo`) mantiene la caché aunque cambies de pestaña, y el botón **Buscar** se desactiva mientras carga.

**Errores contemplados:** sin conexión, tiempo agotado, año sin datos (`400`/`404`), error del servidor y respuesta que no se puede interpretar.

### Archivos existentes que se tocaron

Todo el código está en archivos nuevos (`feriados/` y su prueba). En los archivos existentes solo se agregaron líneas, sin modificar ni borrar ninguna:

| Archivo | Líneas agregadas |
|---|---|
| `app/build.gradle.kts` | Dependencias `retrofit` y `converter-gson` (2.11.0). |
| `AndroidManifest.xml` | Permiso `INTERNET`. |
| `navigation/Rutas.kt` | La ruta `Feriados`. |
| `navigation/AppNavHost.kt` | 2 imports, el destino `composable(Rutas.Feriados.ruta)` y la pestaña "Feriados" del menú inferior. |

### Captura del resultado

![Pantalla Feriados](docs/capturas/10-feriados.png)

## APK firmado de la EA3 (Guía 13)

El APK académico se compila en modo **release** con una llave de práctica de EA3. Se instala como **Kaiju EA3** (`cl.academico.kaiju.ea3`) para poder abrirlo junto a una instalación anterior de Kaiju.

| Archivo | Para qué | Dónde queda al compilar |
|---|---|---|
| [Kaiju-EA3.apk](entrega/Kaiju-EA3.apk) | APK firmado de la entrega | `entrega/` |
| `practica-ea3.jks` | Llave de práctica creada solo para el curso, alias `kaiju-ea3`. No se publica: se entrega al docente por el buzón del AVA | `android/llaves/` |
| [build.gradle.kts](android/app/build.gradle.kts) | Configuración de firma (`signingConfigs.release`) | `android/app/` |

Gradle lee las contraseñas de `android/keystore.properties` y las aplica en `signingConfigs.release`. Ni ese archivo ni la llave se suben a GitHub: el repositorio solo trae la plantilla `keystore.properties.example`, sin contraseñas.

**Cómo generar el APK firmado**

1. Copia la llave recibida en `android/llaves/practica-ea3.jks`, y `android/keystore.properties.example` como `android/keystore.properties` con los datos de la llave.
2. Desde `android/`, ejecuta `./gradlew assembleRelease -PkaijuEntrega=true` (en Windows, `gradlew.bat`).
3. Comprueba la firma con `apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk`.

Sin `keystore.properties`, el proyecto igual compila, pero el APK sale como `app-release-unsigned.apk`: ese nombre indica que falta la configuración de firma.

![APK y llave de práctica verificados](docs/capturas/14-firma-ea3.png)

## Capturas de la versión final

Tomadas el 11-12-2026 en el emulador (Android, API 37) con la versión de esta rama y cuentas ficticias. Están en [`docs/capturas`](docs/capturas).

| Inicio de sesión | Catálogo (administrador) | Detalle e historial |
|---|---|---|
| <img src="docs/capturas/01-login.png" width="220"> | <img src="docs/capturas/02-catalogo-admin.png" width="220"> | <img src="docs/capturas/03-detalle-historial.png" width="220"> |
| **Validación por campo** | **Confirmación del ajuste** | **Alertas** |
| <img src="docs/capturas/05-formulario-errores.png" width="220"> | <img src="docs/capturas/06b-confirmar-ajuste.png" width="220"> | <img src="docs/capturas/07-alertas.png" width="220"> |
| **Permiso de avisos** | **Notificación de stock bajo** | **Calendario de reposición** |
| <img src="docs/capturas/08-permiso-notificaciones.png" width="220"> | <img src="docs/capturas/09-notificacion-stock.png" width="220"> | <img src="docs/capturas/10-feriados.png" width="220"> |
| **Gestión de usuarios** | **Error del backend por campo** | **Vista del personal de venta** |
| <img src="docs/capturas/04-usuarios.png" width="220"> | <img src="docs/capturas/04b-usuario-validacion.png" width="220"> | <img src="docs/capturas/11-vendedor-catalogo.png" width="220"> |
| **Venta que supera el stock** | **Tipos del encargado de inventario** | |
| <img src="docs/capturas/12-vendedor-salida-error.png" width="220"> | <img src="docs/capturas/14-encargado-tipos.png" width="220"> | |

## Video de respaldo

[`docs/video/recorrido-app.mp4`](docs/video/recorrido-app.mp4) (5 min): recorrido de la app en el emulador, por si el equipo de la defensa no puede ejecutarla. Muestra el ingreso por perfil, el formulario con validación por campo, el alta de un producto con su entrada inicial, el permiso de notificaciones, una salida rechazada por superar el stock, la marca "Stock bajo", la notificación, la validación del ajuste, el lector de códigos, la persistencia al cerrar y abrir la app, y la vista del vendedor.

## Video del Hito 2 (Guía 13, sección 12)

[`docs/video/hito2-equipo5.mp4`](docs/video/hito2-equipo5.mp4): video de 1:26 (MP4, 720 px, 27,8 MB) con la propuesta de solución, los avances y la app funcionando. Se entregó el 17-11-2026 a las 13:01 con AzCopy en la ruta institucional `san-bernardo/desarrollo-aplicaciones-moviles/002D`, como `Videoequipo5.mp4`. Esta copia queda como respaldo; el registro de la subida está en [`docs/video/comprobante-hito2.txt`](docs/video/comprobante-hito2.txt) (AzCopy: `UPLOADSUCCESSFUL`, `Final Job Status: Completed`).

## Estructura

```text
android/app/src/main/java/cl/academico/kaiju/
├── model/         datos: Producto, Movimiento, Usuario y estado de los formularios
├── database/      Room: BaseDeDatosKaiju (singleton) e InventarioDao
├── domain/       ReglasInventario: reglas compartidas (alerta, permisos y tipos por perfil)
├── repository/    InventarioRepository sobre Room
├── viewmodel/     un ViewModel por pantalla (Login, Catalogo, DetalleProducto, FormularioProducto, Movimiento, Alertas) y su Factory
├── navigation/    rutas, NavHost y menú inferior
├── feriados/      Guía 12: API Nager.Date con Retrofit (model, data, viewmodel y ui)
├── usuarios/      Backend de Kaiju con Retrofit, repositorio, ViewModel y pantalla
└── ui/            pantallas, componentes, recursos nativos y tema
```

## Organización del equipo

- **Planificación:** tablero de Trello [Kaiju · DSY1105 · Vicente Hueichapan y Diego Burgos](https://trello.com/b/c2KIi6VL/kaiju-dsy1105-vicente-hueichapan), con las tareas por estado y fecha.
- **Código:** este repositorio, con commits de cada integrante que describen el cambio realizado. El aporte de cada uno está en [Integrantes participantes](#integrantes-participantes).
