# Aterrizar CO

Aplicación Android para explorar destinos turísticos, cotizar viajes y administrar reservas. Está desarrollada en Kotlin con Jetpack Compose, arquitectura MVVM, Room y Retrofit. La interfaz usa una paleta inspirada en el mar y la arena, y permite organizar cada viaje desde la reserva hasta su checklist.

> Proyecto académico de Desarrollo de Aplicaciones Móviles. Aplicación de demostración; no procesa pagos ni constituye un servicio de reservas comercial.

## Funcionalidades

- Explorar ocho destinos, buscar por nombre o país sin distinguir tildes y filtrar por categoría.
- Guardar destinos favoritos de forma local.
- Cotizar viajes con fecha elegida en calendario, número de adultos y niños, plan y notas.
- Crear, consultar, editar y cancelar reservas. Al crear una reserva, se guarda en Room y en MockAPI; las operaciones remotas requieren internet.
- Iniciar sesión o crear cuentas desde la aplicación. Favoritos, reservas y fotos pertenecen a la cuenta local activa.
- Consultar clima actual del destino en el detalle del viaje.
- Mantener un checklist independiente por reserva.
- Sacudir el teléfono en **Mis viajes** para mostrar temporalmente el avance de los checklists en las tarjetas.
- Tomar o reemplazar una foto del equipaje desde el detalle de una reserva. La fotografía se guarda en el dispositivo y no se envía a la nube.

## Tecnologías y arquitectura

- Kotlin, Jetpack Compose y Material 3.
- MVVM, Navigation Compose, Coroutines y Flow.
- Room (SQLite) con KSP. La base local `aterrizar_database` está en versión 6 e incluye migraciones para conservar los datos de versiones anteriores.
- Retrofit y Gson para los servicios HTTP.
- CameraX para la vista previa y captura de fotografías.
- SensorManager y acelerómetro para detectar la sacudida.

La interfaz se conecta al ViewModel; el ViewModel delega las operaciones de datos en repositories, y el repository local trabaja con el DAO de Room. Las pantallas no consultan la base de datos directamente.

## APIs

### Reservas: MockAPI

La API propia del proyecto usa el recurso `reservas`:

```text
Base URL: https://6b11c364346a7b14ea74720a.mockapi.io/
Recurso:  https://6b11c364346a7b14ea74720a.mockapi.io/reservas
```

Retrofit implementa las operaciones:

| Operación | Método y ruta | Uso |
|---|---|---|
| Consultar | `GET /reservas` | Sincronizar las reservas de la cuenta activa. |
| Crear | `POST /reservas` | Guardar una nueva reserva en la nube. |
| Editar | `PUT /reservas/{id}` | Actualizar una reserva existente. |
| Eliminar | `DELETE /reservas/{id}` | Cancelar la reserva remota. |

El objeto de reserva enviado contiene estos campos:

| Campo | Tipo en JSON | Descripción |
|---|---|---|
| `id` | texto | Identificador remoto asignado por MockAPI. |
| `destinoId` | número | Identificador del destino del catálogo. |
| `nombre`, `correo` | texto | Titular y correo de la reserva. |
| `adultos`, `ninos`, `total` | número | Viajeros y precio total en COP. |
| `plan`, `fechaViaje`, `notas`, `usuarioId` | texto | Plan, fecha, notas y usuario local propietario. |

La aplicación consulta el recurso y filtra en el dispositivo las reservas cuyo `usuarioId` coincide con la sesión, para guardar las propias en Room. La foto del equipaje no forma parte de este JSON.

**Importante:** MockAPI es un backend de demostración. El endpoint es público y `usuarioId` sirve para separar los registros que muestra la aplicación, pero no equivale a autenticación o control de acceso del servidor. No se deben guardar datos personales reales ni usar esta configuración como backend de producción.

### Clima: Open-Meteo

La segunda API es Open-Meteo, consultada desde el detalle del viaje:

```text
https://api.open-meteo.com/v1/forecast
```

La app envía las coordenadas asociadas al destino y solicita condiciones actuales, incluyendo temperatura, humedad, sensación térmica, código meteorológico y velocidad del viento. Esta integración no requiere API key. El clima depende de internet; durante la carga se muestra su estado y, si ocurre un error, la interfaz ofrece reintentar.

## Usuarios de prueba

No hay cuentas precargadas ni credenciales compartidas por defecto. Cada evaluador puede registrar sus propias cuentas desde la pantalla inicial de acceso; las cuentas se almacenan en Room en ese dispositivo y la sesión activa se recuerda con preferencias locales. El registro valida el correo, exige una contraseña de al menos seis caracteres y rechaza un correo que ya exista. Las contraseñas se guardan como hash con sal, no como texto legible.

Para comprobar la separación de datos, crea dos cuentas distintas (por ejemplo, **Usuario 1** y **Usuario 2**) con correos y contraseñas de prueba que elijas:

1. Registra la primera cuenta, guarda un favorito y crea una reserva.
2. Cierra sesión desde la esquina superior derecha de Inicio.
3. Registra otra cuenta con un correo diferente y crea datos distintos.
4. Cambia entre las cuentas: cada una debe ver solo sus favoritos y reservas.

Si la entrega necesita credenciales compartidas para el docente, usa cuentas desechables de evaluación y añade sus correos y contraseñas aquí antes de publicar el repositorio. No publiques contraseñas personales.

## Persistencia local

Room conserva favoritos, cuentas, reservas y elementos del checklist. Al crear una reserva, la aplicación requiere que la operación remota termine correctamente y luego guarda la reserva localmente; por eso no se puede crear una reserva nueva sin conexión. La información ya guardada en Room permanece en el dispositivo aunque temporalmente no haya red.

La foto del equipaje se guarda en el directorio privado de archivos de la aplicación; Room almacena la ruta asociada a la reserva. No se añade la imagen al JSON de MockAPI. La migración Room de la versión 5 a la 6 agrega una columna opcional para esa ruta, sin borrar las reservas existentes.

## Estados y manejo de situaciones habituales

- Las pantallas informan cuando están cargando datos y cuando una lista está vacía; los filtros también indican cuando no hay coincidencias.
- Los fallos de red se muestran en la interfaz y las consultas de clima y sincronización permiten reintentar.
- Los formularios validan sus campos antes de enviar. Durante el guardado de una reserva se muestra el estado de carga y se deshabilita el botón para evitar envíos repetidos.
- Al cerrar sesión se limpian los datos visibles. Al cambiar de cuenta, Room y la sincronización remota consultan los datos asociados al usuario activo.
- La cámara maneja permiso denegado, cámara no disponible y errores al guardar; el acelerómetro se verifica antes de activar el gesto.
- El listener del acelerómetro se registra y libera con el ciclo de vida de Mis viajes. CameraX se vincula al ciclo de vida del detalle y se libera al cerrar la captura.
- La aplicación requiere internet para las reservas nuevas y para el clima. Room conserva los datos que ya se guardaron localmente; la guía no requiere que la aplicación funcione completamente sin conexión.

## Sensor

Se utiliza el **acelerómetro** integrado del teléfono. En **Mis viajes**, una sacudida muestra durante unos segundos el progreso del checklist dentro de cada tarjeta y un mensaje para completar las tareas pendientes. La sacudida es un acceso rápido de consulta: no marca tareas automáticamente ni reemplaza el detalle del viaje.

La pantalla verifica si existe un acelerómetro. Si no está disponible, informa al usuario y deja que consulte cada checklist manualmente desde la tarjeta del viaje. El listener se registra mientras la pantalla está activa y se libera al pausarla, salir de ella o quitar el composable.

## Cámara

En el detalle de cada reserva, la sección **Foto de tu equipaje** permite tomar o reemplazar una fotografía. La app solicita el permiso de cámara cuando se toca el botón; si se deniega, informa cómo habilitarlo en los ajustes. También contempla errores al iniciar la cámara o guardar el archivo.

Se admite una foto por reserva. Se conserva en el almacenamiento privado de la aplicación y se puede consultar al volver a abrir el viaje, incluso después de cerrar y reiniciar la app. Si se reemplaza, se actualiza la ruta local; al cancelar la reserva se elimina la foto asociada. La imagen no se sube a MockAPI. La cámara debe probarse en un dispositivo físico con cámara disponible.

## Cómo ejecutar

### Requisitos

- Android Studio con soporte para Android Gradle Plugin 9.4.1 y Kotlin 2.0.21.
- Android SDK 37 instalado (el módulo usa `minSdk = 24` y `targetSdk = 36`).
- Emulador o teléfono Android con API 24 o superior.
- Conexión a internet para sincronizar Gradle, consultar MockAPI y obtener el clima.

### Pasos

1. Clona el repositorio y abre la carpeta raíz en Android Studio:

   ```bash
   git clone https://github.com/Helly1903/Aterrizar-App.git
   ```

2. Espera a que termine **Gradle Sync**. La primera sincronización puede descargar Gradle y dependencias.
3. Selecciona un emulador o conecta un teléfono con depuración USB activada.
4. Ejecuta la configuración **app** con **Run**.
5. En la pantalla de acceso, registra una cuenta o inicia sesión con una cuenta creada previamente en ese mismo dispositivo.

### Guía rápida de pruebas

| Función | Pasos y resultado esperado |
|---|---|
| Catálogo, búsqueda y filtros | En Inicio, busca un destino o país, prueba una búsqueda sin tildes y cambia de categoría. |
| Favoritos | Marca un destino, abre Favoritos y comprueba que aparece. Cierra y abre la app para comprobar persistencia. |
| Reserva local y remota | Con internet, abre un destino, completa el formulario y selecciona la fecha desde el calendario. Confirma: debe aparecer en Mis viajes y crearse en el recurso `reservas` de MockAPI. |
| Edición y cancelación | Edita una reserva y revisa los cambios en la tarjeta y en MockAPI. Cancélala y confirma que desaparece de ambos. |
| Clima | Abre el detalle de un viaje con internet. Se muestra la carga y luego las condiciones actuales del destino. Si falla la conexión, usa **Reintentar**. |
| Checklist | En el detalle, agrega una tarea, márcala y revisa la barra de progreso. Cierra y abre el detalle para comprobar que sigue guardada. |
| Sensor | En Mis viajes, sacude el teléfono. Cada tarjeta muestra temporalmente el progreso y un mensaje según las tareas pendientes. Si el teléfono no tiene acelerómetro, la app informa que el checklist se consulta manualmente. |
| Cámara | En el detalle, toca **Tomar foto**, concede el permiso y captura el equipaje. La imagen debe aparecer en la reserva. Sal de la app y vuelve a abrirla para comprobar que se conserva. Prueba también denegar el permiso. |
| Separación por usuario | Crea reservas y favoritos con una cuenta, cierra sesión, entra con otra y verifica que sus datos son distintos. |
| Datos sin red | Desactiva internet para observar el error y la opción de reintento en el clima o sincronización. Crear reservas nuevas sí requiere conexión; los datos ya guardados en Room permanecen en el dispositivo. |

## Estructura del proyecto

```text
Aterrizar-App/
├── capturas/                                  Capturas existentes para documentación
├── app/
│   ├── build.gradle.kts                       Configuración y dependencias del módulo Android
│   └── src/main/
│       ├── AndroidManifest.xml                 Permisos de internet y cámara
│       ├── java/com/example/aterrizar_app/
│       │   ├── MainActivity.kt                 Inicializa Room, repositories y ViewModel
│       │   ├── Util/                           El paquete Kotlin declarado es util
│       │   │   ├── Cotizador.kt                Cálculo de subtotal, plan, descuento y total
│       │   │   └── Formato.kt                  Formatos de moneda, viajeros y búsqueda
│       │   ├── camera/
│       │   │   ├── CapturaFotoEquipajeDialog.kt Vista previa y captura con CameraX
│       │   │   └── FotoEquipajeStorage.kt      Almacenamiento privado de fotos
│       │   ├── data/
│       │   │   ├── DestinosData.kt             Catálogo de destinos
│       │   │   ├── local/
│       │   │   │   ├── AterrizarDao.kt         Consultas Room para reservas, favoritos y checklist
│       │   │   │   ├── AterrizarDatabase.kt    Base local y migraciones Room
│       │   │   │   ├── ChecklistItemEntity.kt  Entidad de tareas relacionadas con una reserva
│       │   │   │   ├── FavoritoEntity.kt       Entidad de favoritos por usuario
│       │   │   │   ├── ReservaEntity.kt        Entidad de reserva y ruta local de foto
│       │   │   │   ├── UsuarioDao.kt           Consultas y registro local de usuarios
│       │   │   │   ├── UsuarioEntity.kt        Entidad de usuario
│       │   │   │   └── repository/
│       │   │   │       └── AterrizarRepository.kt Mapeo de Room a modelos
│       │   │   ├── remote/
│       │   │   │   ├── ReservaRemotaDto.kt     Modelo de transferencia para MockAPI
│       │   │   │   ├── ReservasApiService.kt   Endpoints REST de reservas
│       │   │   │   ├── RetrofitClient.kt       Configuración Retrofit de ambas APIs
│       │   │   │   ├── repository/
│       │   │   │   │   └── ReservasRemotasRepository.kt Operaciones remotas de reservas
│       │   │   │   └── weather/
│       │   │   │       ├── ClimaApiService.kt  Endpoint de Open-Meteo
│       │   │   │       ├── ClimaRepository.kt  Consulta y mapeo del clima
│       │   │   │       ├── ClimaRespuestaDto.kt Respuesta de clima
│       │   │   │       └── CoordenadasDestino.kt Coordenadas por destino
│       │   │   └── session/
│       │   │       ├── SessionRepository.kt    Registro, login y logout local
│       │   │       └── UsuarioSesion.kt        Modelo de sesión
│       │   ├── model/                          Modelos de dominio
│       │   ├── sensors/
│       │   │   └── ShakeGestureDetector.kt     Acelerómetro y ciclo de vida del listener
│       │   └── ui/
│       │       ├── AterrizarApp.kt             Integra sesión, navegación y ViewModel
│       │       ├── components/
│       │       │   ├── Buscador.kt
│       │       │   ├── CamposTexto.kt
│       │       │   ├── CategoriaChip.kt
│       │       │   ├── ClimaDestinoCard.kt
│       │       │   ├── ContadorViajeros.kt
│       │       │   ├── DestinoCard.kt
│       │       │   ├── EstadisticasViajesCard.kt
│       │       │   ├── EstadoVacio.kt
│       │       │   ├── FilaResumen.kt
│       │       │   ├── Header.kt
│       │       │   ├── ReservarCard.kt
│       │       │   ├── ReservasRemotasSection.kt
│       │       │   ├── SelectorFechaViaje.kt
│       │       │   └── TituloSeccion.kt
│       │       ├── navigation/
│       │       │   ├── AterrizarNavHost.kt
│       │       │   ├── BarraInferior.kt
│       │       │   └── Rutas.kt
│       │       ├── screens/
│       │       │   ├── DetalleViajeScreen.kt
│       │       │   ├── EditarReservaScreen.kt
│       │       │   ├── FavoritosScreen.kt
│       │       │   ├── InicioScreen.kt
│       │       │   ├── LoginScreen.kt
│       │       │   ├── MisViajesScreen.kt
│       │       │   └── ReservarScreen.kt
│       │       ├── theme/
│       │       │   ├── Color.kt
│       │       │   ├── Theme.kt
│       │       │   └── Type.kt
│       │       └── viewmodel/
│       │           ├── AterrizarViewModel.kt
│       │           ├── AuthUiState.kt
│       │           ├── ClimaUiState.kt
│       │           └── ReservasRemotasUiState.kt
│       ├── model/
│       │   ├── Categoria.kt
│       │   ├── ChecklistItem.kt
│       │   ├── ClimaActual.kt
│       │   ├── Cotizacion.kt
│       │   ├── Destino.kt
│       │   ├── Plan.kt
│       │   ├── Reserva.kt
│       │   └── ReservaRemota.kt
│       └── res/                                Imágenes de destinos, fuentes e identidad visual
├── gradle/
│   ├── libs.versions.toml                      Catálogo de versiones y dependencias
│   └── wrapper/                                Gradle Wrapper
├── build.gradle.kts                            Configuración Gradle raíz
├── settings.gradle.kts                         Módulos y repositorios
└── README.md
```

El repositorio local está físicamente en `data/local/repository/AterrizarRepository.kt` y declara el paquete Kotlin `com.example.aterrizar_app.data.repository`. Los archivos de la carpeta `Util/` declaran el paquete `com.example.aterrizar_app.util`.

## Capturas actuales

Estas capturas ya están en la carpeta `capturas/` y se muestran en el README:

| Inicio | Búsqueda y filtro | Favoritos |
|:---:|:---:|:---:|
| <img src="capturas/01-inicio.png" width="210" alt="Inicio"> | <img src="capturas/02-busqueda-filtro.png" width="210" alt="Búsqueda y filtro"> | <img src="capturas/03-favoritos.png" width="210" alt="Favoritos"> |

| Formulario de reserva | Resumen de cotización | Mis viajes |
|:---:|:---:|:---:|
| <img src="capturas/04-reservar-formulario.png" width="210" alt="Formulario de reserva"> | <img src="capturas/05-reservar-resumen.png" width="210" alt="Resumen de reserva"> | <img src="capturas/06-mis-viajes.png" width="210" alt="Mis viajes"> |

| Filtros de viajes | Editar reserva | Detalle y checklist |
|:---:|:---:|:---:|
| <img src="capturas/07-mis-viajes-filtro.png" width="210" alt="Filtros en Mis viajes"> | <img src="capturas/08-editar-reserva.png" width="210" alt="Editar reserva"> | <img src="capturas/09-detalle-checklist.png" width="210" alt="Detalle del viaje y checklist"> |

## Capturas adicionales recomendadas

El repositorio ya incluye capturas del catálogo, búsqueda, favoritos, formularios, Mis viajes, edición y checklist en `capturas/`. Para documentar las funciones añadidas, recomiendo tomar también estas imágenes desde el teléfono:

- `10-inicio-sesion.png`: pantalla de acceso o registro.
- `11-clima-destino.png`: detalle mostrando el clima cargado.
- `12-sacudida-checklist.png`: Mis viajes después de sacudir, con barras/mensajes en las tarjetas.
- `13-foto-equipaje.png`: detalle con la foto guardada.
- `14-dos-usuarios.png`: opcional; dos capturas separadas mostrando que cada usuario ve sus propios viajes. Oculta correos y datos personales antes de compartir.

Para agregarlas, guarda cada captura PNG dentro de la carpeta `capturas/` con esos nombres. Luego puedes incrustarla en Markdown con:

```markdown
![Detalle del viaje con clima](capturas/11-clima-destino.png)
```

Para mostrar varias imágenes en una tabla, usa una celda por captura y ajusta `width`, como en la sección de capturas que ya existe arriba. Las imágenes nuevas no se incluyen hasta que se tomen y se copien al repositorio.

## Guion breve para el pitch (5 minutos)

1. **0:00–0:40 — Problema y propuesta:** Aterrizar reúne descubrimiento de destinos, cotización y organización del viaje.
2. **0:40–1:40 — Explorar y reservar:** mostrar búsqueda/filtros y crear una reserva con fecha, viajeros y plan.
3. **1:40–2:40 — Datos y usuarios:** explicar Room, sincronización CRUD con MockAPI y separación por cuenta.
4. **2:40–3:40 — Preparar el viaje:** mostrar detalle, clima de Open-Meteo y checklist; sacudir para consultar su avance.
5. **3:40–4:30 — Cámara y persistencia:** capturar el equipaje y volver a abrir la reserva para mostrar la fotografía guardada.
6. **4:30–5:00 — Cierre:** resumir las tecnologías y mostrar el manejo de estados de carga, errores, reintentos y permisos.

## Autor

Proyecto académico de **Santiago Mejía** — Desarrollo de Aplicaciones Móviles.
